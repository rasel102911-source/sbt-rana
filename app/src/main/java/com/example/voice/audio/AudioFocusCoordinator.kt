package com.example.voice.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

data class AudioEnvironmentSnapshot(
    val hasAudioFocus: Boolean = false,
    val isDucking: Boolean = false,
    val isCallOrVoipActive: Boolean = false,
    val audioModeLabel: String = "NORMAL",
)

/**
 * Coordinates Android audio focus, transient ducking, and phone-call / VoIP
 * mic-concurrency detection so Riya never fights calls or media playback.
 */
@Singleton
class AudioFocusCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _snapshot = MutableStateFlow(AudioEnvironmentSnapshot())
    val snapshot: StateFlow<AudioEnvironmentSnapshot> = _snapshot.asStateFlow()

    private var focusRequest: AudioFocusRequest? = null

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                _snapshot.update { it.copy(hasAudioFocus = true, isDucking = false) }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                _snapshot.update { it.copy(hasAudioFocus = true, isDucking = true) }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS -> {
                _snapshot.update { it.copy(hasAudioFocus = false, isDucking = false) }
            }
        }
    }

    /**
     * Checks live [AudioManager.getMode] for cellular/VoIP calls where Android
     * throttles or blocks background microphone capture.
     */
    fun refreshAudioMode(): AudioEnvironmentSnapshot {
        val mode = audioManager?.mode ?: AudioManager.MODE_NORMAL
        val callActive = mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION ||
            mode == AudioManager.MODE_RINGTONE
        val label = when (mode) {
            AudioManager.MODE_IN_CALL -> "IN_CALL"
            AudioManager.MODE_IN_COMMUNICATION -> "IN_VOIP"
            AudioManager.MODE_RINGTONE -> "RINGING"
            else -> "NORMAL"
        }
        val updated = _snapshot.value.copy(
            isCallOrVoipActive = callActive,
            audioModeLabel = label,
        )
        _snapshot.value = updated
        return updated
    }

    fun requestCommandAudioFocus(): Boolean {
        val am = audioManager ?: return false
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setWillPauseWhenDucked(false)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            focusRequest = req
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
            )
        }
        val granted = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        _snapshot.update { it.copy(hasAudioFocus = granted, isDucking = false) }
        return granted
    }

    fun abandonFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { am.abandonAudioFocusRequest(it) }
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(focusChangeListener)
        }
        _snapshot.update { it.copy(hasAudioFocus = false, isDucking = false) }
    }
}
