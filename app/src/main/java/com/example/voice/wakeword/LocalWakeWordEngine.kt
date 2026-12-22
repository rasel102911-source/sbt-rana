package com.example.voice.wakeword

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.BatteryManager
import android.os.PowerManager
import com.example.core.config.RiyaPersona
import com.example.core.dispatchers.ApplicationScope
import com.example.voice.audio.AudioFocusCoordinator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

/**
 * Local wake-word engine with:
 * - REAL battery telemetry, power-save duty cycling, and call/VoIP audio guards
 * - REAL 16kHz mono PCM [AudioRecord] energy / VAD capture loop exposing
 *   [micEnergyLevel] for live waveform reactivity (never fakes wake triggers)
 * - Clean [WakeWordModelAdapter] hook ready for Porcupine / Sherpa-ONNX / TFLite
 */
@Singleton
class LocalWakeWordEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val audioFocusCoordinator: AudioFocusCoordinator,
    @ApplicationScope private val appScope: CoroutineScope,
) : WakeWordEngine {

    private val _state = MutableStateFlow<WakeWordState>(WakeWordState.Stopped)
    override val state: StateFlow<WakeWordState> = _state.asStateFlow()

    private val _detections = MutableSharedFlow<WakeWordDetection>(extraBufferCapacity = 4)
    override val detections: SharedFlow<WakeWordDetection> = _detections.asSharedFlow()

    private val _dutyCycleMode = MutableStateFlow(DutyCycleMode.PAUSED)
    override val dutyCycleMode: StateFlow<DutyCycleMode> = _dutyCycleMode.asStateFlow()

    private val _batteryPercent = MutableStateFlow(readBatteryPercent())
    override val batteryPercent: StateFlow<Int> = _batteryPercent.asStateFlow()

    private val _isPowerSaveMode = MutableStateFlow(readPowerSaveMode())
    override val isPowerSaveMode: StateFlow<Boolean> = _isPowerSaveMode.asStateFlow()

    private val _micEnergyLevel = MutableStateFlow(0f)
    override val micEnergyLevel: StateFlow<Float> = _micEnergyLevel.asStateFlow()

    @Volatile
    private var modelAdapter: WakeWordModelAdapter? = null

    private var monitorJob: Job? = null
    private var audioLoopJob: Job? = null
    private var pausedByUserFlag: Boolean = false
    private var micPermissionGranted: Boolean = false
    private var dutyCycleEnabled: Boolean = true

    fun attachModelAdapter(adapter: WakeWordModelAdapter?) {
        modelAdapter = adapter
    }

    override fun start(micGranted: Boolean, allowDutyCycle: Boolean) {
        micPermissionGranted = micGranted
        dutyCycleEnabled = allowDutyCycle
        pausedByUserFlag = false
        updateTelemetryAndState()
        launchMonitorLoopIfNeeded()
        launchAudioLoopIfPermitted()
    }

    override fun pauseByUser() {
        pausedByUserFlag = true
        _dutyCycleMode.value = DutyCycleMode.PAUSED
        _state.value = WakeWordState.PausedByUser
        _micEnergyLevel.value = 0f
        audioFocusCoordinator.abandonFocus()
        cancelJobs()
    }

    override fun resume(micGranted: Boolean, allowDutyCycle: Boolean) {
        micPermissionGranted = micGranted
        dutyCycleEnabled = allowDutyCycle
        pausedByUserFlag = false
        updateTelemetryAndState()
        launchMonitorLoopIfNeeded()
        launchAudioLoopIfPermitted()
    }

    override fun stop() {
        pausedByUserFlag = false
        cancelJobs()
        audioFocusCoordinator.abandonFocus()
        _micEnergyLevel.value = 0f
        _dutyCycleMode.value = DutyCycleMode.PAUSED
        _state.value = WakeWordState.Stopped
    }

    override fun triggerManualWakeTest() {
        if (pausedByUserFlag) return
        appScope.launch {
            audioFocusCoordinator.requestCommandAudioFocus()
            _detections.emit(
                WakeWordDetection(
                    wakePhrase = RiyaPersona.WAKE_PHRASE,
                    confidence = 1.0f,
                    isManualTest = true,
                ),
            )
        }
    }

    private fun cancelJobs() {
        monitorJob?.cancel()
        monitorJob = null
        audioLoopJob?.cancel()
        audioLoopJob = null
    }

    private fun launchMonitorLoopIfNeeded() {
        if (monitorJob?.isActive == true) return
        monitorJob = appScope.launch {
            while (isActive && !pausedByUserFlag) {
                updateTelemetryAndState()
                delay(MONITOR_HEARTBEAT_MS)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun launchAudioLoopIfPermitted() {
        if (!micPermissionGranted || pausedByUserFlag || audioLoopJob?.isActive == true) return
        audioLoopJob = appScope.launch(Dispatchers.IO) {
            val minBuf = runCatching {
                AudioRecord.getMinBufferSize(
                    SAMPLE_RATE_HZ,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
            }.getOrDefault(AudioRecord.ERROR_BAD_VALUE)
            if (minBuf <= 0) return@launch

            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE_HZ,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minBuf, FRAME_SAMPLES * 2),
                )
            }.getOrNull() ?: return@launch

            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { recorder.release() }
                return@launch
            }

            val buffer = ShortArray(FRAME_SAMPLES)
            try {
                runCatching { recorder.startRecording() }.onFailure { return@launch }
                while (isActive && !pausedByUserFlag) {
                    val stateNow = _state.value
                    if (stateNow is WakeWordState.PausedForCall || stateNow is WakeWordState.PausedByUser) {
                        _micEnergyLevel.value = 0f
                        delay(CALL_BACKOFF_MS)
                        continue
                    }

                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        _micEnergyLevel.value = computeNormalizedRms(buffer, read)
                        val confidence = modelAdapter?.processPcmFrame(buffer, read) ?: 0f
                        if (confidence >= WAKE_CONFIDENCE_THRESHOLD) {
                            audioFocusCoordinator.requestCommandAudioFocus()
                            _detections.emit(
                                WakeWordDetection(
                                    wakePhrase = RiyaPersona.WAKE_PHRASE,
                                    confidence = confidence,
                                    isManualTest = false,
                                ),
                            )
                        }
                    }

                    val sleepMs = _dutyCycleMode.value.pollIntervalMs
                    if (sleepMs > 0L) delay(sleepMs)
                }
            } finally {
                _micEnergyLevel.value = 0f
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
            }
        }
    }

    private fun updateTelemetryAndState() {
        val battery = readBatteryPercent()
        val powerSave = readPowerSaveMode()
        _batteryPercent.value = battery
        _isPowerSaveMode.value = powerSave

        val audioEnv = audioFocusCoordinator.refreshAudioMode()

        if (pausedByUserFlag) {
            _dutyCycleMode.value = DutyCycleMode.PAUSED
            _state.value = WakeWordState.PausedByUser
            return
        }
        if (!micPermissionGranted) {
            _dutyCycleMode.value = DutyCycleMode.PAUSED
            _state.value = WakeWordState.MicPermissionMissing
            return
        }
        if (audioEnv.isCallOrVoipActive) {
            _dutyCycleMode.value = DutyCycleMode.PAUSED
            _state.value = WakeWordState.PausedForCall
            return
        }

        val cycle = when {
            !dutyCycleEnabled -> DutyCycleMode.BALANCED
            powerSave -> DutyCycleMode.POWER_SAVER
            battery in 1..20 -> DutyCycleMode.LOW_BATTERY
            else -> DutyCycleMode.BALANCED
        }
        _dutyCycleMode.value = cycle
        _state.value = WakeWordState.Listening(cycle)
    }

    private fun readBatteryPercent(): Int {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else -1
    }

    private fun readPowerSaveMode(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return pm?.isPowerSaveMode == true
    }

    companion object {
        const val SAMPLE_RATE_HZ = 16_000
        const val FRAME_SAMPLES = 512
        const val WAKE_CONFIDENCE_THRESHOLD = 0.85f
        private const val MONITOR_HEARTBEAT_MS = 5_000L
        private const val CALL_BACKOFF_MS = 600L

        fun computeNormalizedRms(samples: ShortArray, count: Int): Float {
            if (count <= 0) return 0f
            var sumSq = 0.0
            for (i in 0 until count.coerceAtMost(samples.size)) {
                val n = samples[i] / 32768.0
                sumSq += n * n
            }
            val rms = sqrt(sumSq / count)
            return (rms * 4.5).toFloat().coerceIn(0f, 1f)
        }
    }
}
