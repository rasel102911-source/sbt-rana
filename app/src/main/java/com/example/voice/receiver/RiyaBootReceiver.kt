package com.example.voice.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.capability.PrivilegeManager
import com.example.data.preferences.RiyaPreferencesRepository
import com.example.voice.notification.RiyaNotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Post-reboot receiver respecting Android 14+ background microphone FGS rules.
 *
 * Instead of throwing ForegroundServiceStartNotAllowedException by starting a
 * microphone service directly from BOOT_COMPLETED, posts a one-tap notification
 * that launches Riya cleanly in the foreground to restore standby.
 */
@AndroidEntryPoint
class RiyaBootReceiver : BroadcastReceiver() {

    @Inject lateinit var preferencesRepository: RiyaPreferencesRepository
    @Inject lateinit var privilegeManager: PrivilegeManager
    @Inject lateinit var notificationHelper: RiyaNotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = preferencesRepository.preferences.first()
                val report = privilegeManager.refresh()
                if (prefs.hasCompletedOnboarding &&
                    prefs.autoPromptAfterBoot &&
                    report.normal.notificationsGranted
                ) {
                    notificationHelper.postBootResumeNotification()
                    Log.d(TAG, "Posted post-boot resume prompt after $action.")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed handling $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "RiyaBootReceiver"
    }
}
