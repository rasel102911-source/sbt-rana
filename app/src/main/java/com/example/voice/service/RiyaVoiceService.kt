package com.example.voice.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.example.capability.PrivilegeManager
import com.example.data.preferences.RiyaPreferencesRepository
import com.example.voice.notification.RiyaNotificationHelper
import com.example.voice.wakeword.WakeWordEngine
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Phase 2 ForegroundService hosting Riya's local wake-word standby skeleton.
 *
 * Android 14+ compliance:
 * - Includes [ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE] ONLY when
 *   RECORD_AUDIO permission is actually granted (prevents SecurityException).
 * - Always exposes one-tap Pause/Resume and Stop notification actions.
 * - Automatically pauses during cellular/VoIP calls via [WakeWordEngine].
 */
@AndroidEntryPoint
class RiyaVoiceService : Service() {

    @Inject lateinit var wakeWordEngine: WakeWordEngine
    @Inject lateinit var privilegeManager: PrivilegeManager
    @Inject lateinit var preferencesRepository: RiyaPreferencesRepository
    @Inject lateinit var notificationHelper: RiyaNotificationHelper
    @Inject lateinit var voiceEngineController: VoiceEngineController

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var isObservingState = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        voiceEngineController.markServiceRunning(true)
        observeEngineState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> {
                promoteToForeground()
                wakeWordEngine.pauseByUser()
            }
            ACTION_RESUME -> {
                promoteToForeground()
                serviceScope.launch {
                    val report = privilegeManager.refresh()
                    val dutyCycle = preferencesRepository.preferences.first().batteryDutyCycleEnabled
                    wakeWordEngine.resume(
                        micGranted = report.normal.microphoneGranted,
                        allowDutyCycle = dutyCycle,
                    )
                }
            }
            ACTION_STOP -> {
                wakeWordEngine.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                promoteToForeground()
                serviceScope.launch {
                    val report = privilegeManager.refresh()
                    val dutyCycle = preferencesRepository.preferences.first().batteryDutyCycleEnabled
                    wakeWordEngine.start(
                        micGranted = report.normal.microphoneGranted,
                        allowDutyCycle = dutyCycle,
                    )
                }
            }
        }
        return START_STICKY
    }

    private fun promoteToForeground() {
        val report = privilegeManager.refresh()
        val notification = notificationHelper.buildStandbyNotification(wakeWordEngine.state.value)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (report.normal.microphoneGranted) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
        } else {
            0
        }

        ServiceCompat.startForeground(
            this,
            RiyaNotificationHelper.NOTIFICATION_ID_STANDBY,
            notification,
            fgsType,
        )
    }

    private fun observeEngineState() {
        if (isObservingState) return
        isObservingState = true
        serviceScope.launch {
            wakeWordEngine.state.collect { state ->
                notificationHelper.updateStandbyNotification(state)
            }
        }
    }

    override fun onDestroy() {
        voiceEngineController.markServiceRunning(false)
        wakeWordEngine.stop()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.riya.ACTION_START_STANDBY"
        const val ACTION_PAUSE = "com.example.riya.ACTION_PAUSE_STANDBY"
        const val ACTION_RESUME = "com.example.riya.ACTION_RESUME_STANDBY"
        const val ACTION_STOP = "com.example.riya.ACTION_STOP_STANDBY"
    }
}
