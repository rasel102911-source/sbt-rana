package com.example.voice.wakeword

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Battery-aware duty cycle profile for lightweight local wake-word detection.
 */
enum class DutyCycleMode(val label: String, val pollIntervalMs: Long) {
    BALANCED("Balanced", 80L),
    LOW_BATTERY("Low-Battery", 250L),
    POWER_SAVER("Power-Saver", 500L),
    PAUSED("Paused", 0L),
}

sealed interface WakeWordState {
    data object Stopped : WakeWordState
    data class Listening(val dutyCycle: DutyCycleMode) : WakeWordState
    data object PausedByUser : WakeWordState
    data object PausedForCall : WakeWordState
    data object MicPermissionMissing : WakeWordState
}

data class WakeWordDetection(
    val wakePhrase: String,
    val confidence: Float,
    val timestampMs: Long = System.currentTimeMillis(),
    val isManualTest: Boolean = false,
)

/**
 * Pluggable on-device keyword-spotting adapter (Porcupine `.ppn`, Sherpa-ONNX
 * `.onnx`, or custom TFLite KWS). Receives 16 kHz mono 16-bit PCM frames from
 * [LocalWakeWordEngine]'s audio loop when a model file is bundled.
 */
fun interface WakeWordModelAdapter {
    fun processPcmFrame(frame: ShortArray, readCount: Int): Float
}

/**
 * Contract for Riya's local "Hey Riya" wake-word engine.
 */
interface WakeWordEngine {
    val state: StateFlow<WakeWordState>
    val detections: SharedFlow<WakeWordDetection>
    val dutyCycleMode: StateFlow<DutyCycleMode>
    val batteryPercent: StateFlow<Int>
    val isPowerSaveMode: StateFlow<Boolean>
    val micEnergyLevel: StateFlow<Float>

    fun start(micGranted: Boolean, allowDutyCycle: Boolean)
    fun pauseByUser()
    fun resume(micGranted: Boolean, allowDutyCycle: Boolean)
    fun stop()
    fun triggerManualWakeTest()
}
