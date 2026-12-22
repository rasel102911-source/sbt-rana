package com.example.automation.admin

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Phase 1 Device Admin receiver skeleton (Tier 3).
 *
 * Allows safe screen-lock control once explicitly enabled by the user.
 * NOTE: Device Owner mode cannot be silently self-granted by a normal APK
 * and requires manual ADB / DPC provisioning.
 */
class RiyaDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        Log.d(TAG, "Riya Device Admin enabled.")
    }

    override fun onDisabled(context: Context, intent: Intent) {
        Log.d(TAG, "Riya Device Admin disabled.")
    }

    private companion object {
        const val TAG = "RiyaDeviceAdmin"
    }
}
