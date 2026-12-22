package com.example.voice.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.voice.wakeword.DutyCycleMode
import com.example.voice.wakeword.WakeWordDetection
import com.example.voice.wakeword.WakeWordEngine
import com.example.voice.wakeword.WakeWordState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * UI-safe singleton bridge controlling [RiyaVoiceService] and exposing its
 * live foreground running state without holding Activity references.
 */
@Singleton
class VoiceEngineController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val wakeWordEngine: WakeWordEngine,
) {
    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    val wakeWordState: StateFlow<WakeWordState> = wakeWordEngine.state
    val dutyCycleMode: StateFlow<DutyCycleMode> = wakeWordEngine.dutyCycleMode
    val batteryPercent: StateFlow<Int> = wakeWordEngine.batteryPercent
    val isPowerSaveMode: StateFlow<Boolean> = wakeWordEngine.isPowerSaveMode
    val micEnergyLevel: StateFlow<Float> = wakeWordEngine.micEnergyLevel
    val wakeDetections: SharedFlow<WakeWordDetection> = wakeWordEngine.detections

    internal fun markServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    /**
     * Starts [RiyaVoiceService] safely from a user-initiated foreground context.
     */
    fun startStandbyService() {
        _lastError.value = null
        runCatching {
            val intent = Intent(context, RiyaVoiceService::class.java).apply {
                action = RiyaVoiceService.ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }.onFailure { throwable ->
            _lastError.value = throwable.localizedMessage ?: "Unable to start foreground service."
        }
    }

    fun pauseStandby() {
        sendActionOrDirect(RiyaVoiceService.ACTION_PAUSE) {
            wakeWordEngine.pauseByUser()
        }
    }

    fun resumeStandby() {
        sendActionOrDirect(RiyaVoiceService.ACTION_RESUME) {
            // If service isn't running yet, start it cleanly from foreground.
            startStandbyService()
        }
    }

    fun stopStandby() {
        if (_isServiceRunning.value) {
            val intent = Intent(context, RiyaVoiceService::class.java).apply {
                action = RiyaVoiceService.ACTION_STOP
            }
            context.startService(intent)
        } else {
            wakeWordEngine.stop()
        }
    }

    fun triggerManualWakeTest() {
        wakeWordEngine.triggerManualWakeTest()
    }

    private fun sendActionOrDirect(action: String, fallback: () -> Unit) {
        if (_isServiceRunning.value) {
            val intent = Intent(context, RiyaVoiceService::class.java).apply {
                this.action = action
            }
            context.startService(intent)
        } else {
            fallback()
        }
    }
}
