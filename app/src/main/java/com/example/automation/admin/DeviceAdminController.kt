package com.example.automation.admin

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import com.example.automation.device.DeviceActionOutcome
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tier 3 safe wrapper for DevicePolicyManager controls.
 *
 * Explicitly honors Android OS boundaries:
 * - Screen lock requires user-activated Device Admin.
 * - Device Owner policies cannot be self-granted by a normal APK (ADB/DPC required).
 */
@Singleton
class DeviceAdminController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
    private val adminComponent = ComponentName(context, RiyaDeviceAdminReceiver::class.java)

    fun isAdminActive(): Boolean = dpm?.isAdminActive(adminComponent) == true
    fun isDeviceOwner(): Boolean = dpm?.isDeviceOwnerApp(context.packageName) == true

    fun lockScreen(): DeviceActionOutcome {
        val manager = dpm ?: return DeviceActionOutcome(false, "DevicePolicyManager পাওয়া যায়নি।")
        if (!isAdminActive()) {
            return DeviceActionOutcome(false, "স্ক্রিন লক করতে Device Admin চালু করুন।")
        }
        return runCatching {
            manager.lockNow()
            DeviceActionOutcome(true, "স্ক্রিন লক করা হয়েছে, রানা ভাই।")
        }.getOrElse { err ->
            DeviceActionOutcome(false, "স্ক্রিন লক করা যায়নি: ${err.localizedMessage ?: "error"}")
        }
    }
}
