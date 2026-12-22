package com.example.voice.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.voice.service.RiyaVoiceService
import com.example.voice.wakeword.DutyCycleMode
import com.example.voice.wakeword.WakeWordState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Central notification builder for Riya's standby ForegroundService and
 * Android 14+ compliant post-reboot resume prompt.
 */
@Singleton
class RiyaNotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_VOICE_STANDBY,
                context.getString(R.string.fgs_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.fgs_channel_description)
                setShowBadge(false)
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    fun buildStandbyNotification(state: WakeWordState): Notification {
        ensureChannels()

        val (title, body) = when (state) {
            is WakeWordState.Listening -> {
                val desc = if (state.dutyCycle == DutyCycleMode.LOW_BATTERY ||
                    state.dutyCycle == DutyCycleMode.POWER_SAVER
                ) {
                    context.getString(R.string.fgs_notification_battery_body)
                } else {
                    context.getString(R.string.fgs_notification_body)
                }
                context.getString(R.string.fgs_notification_title) to desc
            }
            WakeWordState.PausedByUser -> {
                context.getString(R.string.fgs_notification_paused_title) to
                    context.getString(R.string.fgs_notification_paused_body)
            }
            WakeWordState.PausedForCall -> {
                context.getString(R.string.fgs_notification_call_title) to
                    context.getString(R.string.fgs_notification_call_body)
            }
            WakeWordState.MicPermissionMissing -> {
                context.getString(R.string.fgs_notification_paused_title) to
                    "Grant Microphone permission in Riya to enable wake standby."
            }
            WakeWordState.Stopped -> {
                context.getString(R.string.fgs_notification_paused_title) to
                    context.getString(R.string.fgs_notification_paused_body)
            }
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            REQ_OPEN_APP,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val isPaused = state is WakeWordState.PausedByUser || state is WakeWordState.Stopped
        val toggleActionIntent = PendingIntent.getService(
            context,
            REQ_TOGGLE_PAUSE,
            Intent(context, RiyaVoiceService::class.java).apply {
                action = if (isPaused) RiyaVoiceService.ACTION_RESUME else RiyaVoiceService.ACTION_PAUSE
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val stopIntent = PendingIntent.getService(
            context,
            REQ_STOP,
            Intent(context, RiyaVoiceService::class.java).apply {
                action = RiyaVoiceService.ACTION_STOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(context, CHANNEL_VOICE_STANDBY)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                0,
                context.getString(if (isPaused) R.string.fgs_action_resume else R.string.fgs_action_pause),
                toggleActionIntent,
            )
            .addAction(
                0,
                context.getString(R.string.fgs_action_stop),
                stopIntent,
            )
            .build()
    }

    fun updateStandbyNotification(state: WakeWordState) {
        notificationManager?.notify(NOTIFICATION_ID_STANDBY, buildStandbyNotification(state))
    }

    fun postBootResumeNotification() {
        ensureChannels()
        val resumeAppIntent = PendingIntent.getActivity(
            context,
            REQ_BOOT_RESUME,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_AUTO_START_VOICE, true)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_VOICE_STANDBY)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.boot_notification_title))
            .setContentText(context.getString(R.string.boot_notification_body))
            .setContentIntent(resumeAppIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notificationManager?.notify(NOTIFICATION_ID_BOOT, notification)
    }

    fun postRoutineNotification(notificationId: Int, title: String, body: String) {
        ensureChannels()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val routineChannel = NotificationChannel(
                CHANNEL_ROUTINES,
                "Riya Daily Routines",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Morning briefings, night wind-down, and hydration reminders from Riya."
            }
            notificationManager?.createNotificationChannel(routineChannel)
        }
        val openAppIntent = PendingIntent.getActivity(
            context,
            REQ_ROUTINE_OPEN,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ROUTINES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        notificationManager?.notify(notificationId, notification)
    }

    companion object {
        const val CHANNEL_VOICE_STANDBY = "riya_voice_standby"
        const val CHANNEL_ROUTINES = "riya_daily_routines"
        const val NOTIFICATION_ID_STANDBY = 1001
        const val NOTIFICATION_ID_BOOT = 1002
        const val NOTIFICATION_ID_MORNING = 2001
        const val NOTIFICATION_ID_NIGHT = 2002
        const val NOTIFICATION_ID_HYDRATION = 2003
        const val EXTRA_AUTO_START_VOICE = "extra_auto_start_voice"

        private const val REQ_OPEN_APP = 10
        private const val REQ_TOGGLE_PAUSE = 11
        private const val REQ_STOP = 12
        private const val REQ_BOOT_RESUME = 13
        private const val REQ_ROUTINE_OPEN = 14
    }
}
