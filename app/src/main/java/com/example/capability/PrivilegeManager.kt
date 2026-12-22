package com.example.capability

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import com.example.R
import com.example.automation.accessibility.RiyaAccessibilityService
import com.example.automation.admin.RiyaDeviceAdminReceiver
import com.example.core.model.PrivilegeTier
import com.example.core.model.PrivilegeTierHealth
import com.example.core.model.TierStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class NormalPermissionState(
    val microphoneGranted: Boolean = false,
    val cameraGranted: Boolean = false,
    val notificationsGranted: Boolean = true,
    val callPhoneGranted: Boolean = false,
    val dndPolicyGranted: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false,
) {
    val canRunWakeServiceWithMic: Boolean get() = microphoneGranted
}

data class CapabilityReport(
    val normal: NormalPermissionState = NormalPermissionState(),
    val accessibilityEnabled: Boolean = false,
    val deviceAdminActive: Boolean = false,
    val deviceOwnerActive: Boolean = false,
    val suBinaryDetected: Boolean = false,
    val shizukuInstalled: Boolean = false,
    val tierHealthList: List<PrivilegeTierHealth> = emptyList(),
    val lastInspectedAtMs: Long = 0L,
)

/**
 * Reactive Privilege & Capability Manager for Riya (রিয়া).
 *
 * Strictly separates OS capability tiers and provides safe, user-consent
 * Settings intents instead of inventing unsupported silent bypasses.
 */
@Singleton
class PrivilegeManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _report = MutableStateFlow(buildReport())
    val report: StateFlow<CapabilityReport> = _report.asStateFlow()

    fun refresh(): CapabilityReport {
        val fresh = buildReport()
        _report.value = fresh
        return fresh
    }

    private fun buildReport(): CapabilityReport {
        val mic = hasPermission(Manifest.permission.RECORD_AUDIO)
        val cam = hasPermission(Manifest.permission.CAMERA)
        val call = hasPermission(Manifest.permission.CALL_PHONE)
        val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPermission(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val dnd = nm?.isNotificationPolicyAccessGranted == true
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryExempt = pm?.isIgnoringBatteryOptimizations(context.packageName) == true

        val normalState = NormalPermissionState(
            microphoneGranted = mic,
            cameraGranted = cam,
            notificationsGranted = notifications,
            callPhoneGranted = call,
            dndPolicyGranted = dnd,
            ignoringBatteryOptimizations = batteryExempt,
        )

        val accessibility = isAccessibilityServiceEnabled()
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val adminComponent = ComponentName(context, RiyaDeviceAdminReceiver::class.java)
        val isAdmin = dpm?.isAdminActive(adminComponent) == true
        val isOwner = dpm?.isDeviceOwnerApp(context.packageName) == true
        val suFound = detectSuBinary()
        val shizukuInstalled = isPackageInstalled(SHIZUKU_PACKAGE)

        val tierHealth = listOf(
            buildNormalTierHealth(normalState),
            PrivilegeTierHealth(
                tier = PrivilegeTier.ACCESSIBILITY,
                status = if (accessibility) TierStatus.GRANTED else TierStatus.NOT_GRANTED,
                detail = if (accessibility) {
                    "Enabled by user consent"
                } else {
                    "Disabled · Manual toggle in Accessibility Settings"
                },
            ),
            PrivilegeTierHealth(
                tier = PrivilegeTier.DEVICE_ADMIN,
                status = if (isOwner || isAdmin) TierStatus.GRANTED else TierStatus.NOT_GRANTED,
                detail = when {
                    isOwner -> "Device Owner provisioned (ADB/DPC)"
                    isAdmin -> "Device Admin active (lock screen ready)"
                    else -> "Not active · Device Owner requires ADB"
                },
            ),
            PrivilegeTierHealth(
                tier = PrivilegeTier.PRIVILEGED,
                status = if (suFound || shizukuInstalled) TierStatus.PARTIAL else TierStatus.UNAVAILABLE,
                detail = when {
                    suFound && shizukuInstalled -> "Root binary & Shizuku detected (consent required)"
                    shizukuInstalled -> "Shizuku installed · binder permission required"
                    suFound -> "su binary detected (explicit confirmation required)"
                    else -> "Standard unrooted device · Shizuku optional"
                },
            ),
        )

        return CapabilityReport(
            normal = normalState,
            accessibilityEnabled = accessibility,
            deviceAdminActive = isAdmin,
            deviceOwnerActive = isOwner,
            suBinaryDetected = suFound,
            shizukuInstalled = shizukuInstalled,
            tierHealthList = tierHealth,
            lastInspectedAtMs = System.currentTimeMillis(),
        )
    }

    private fun buildNormalTierHealth(state: NormalPermissionState): PrivilegeTierHealth {
        val coreGranted = listOf(state.microphoneGranted, state.notificationsGranted, state.cameraGranted)
        val grantedCount = coreGranted.count { it }
        val status = when {
            grantedCount == coreGranted.size -> TierStatus.GRANTED
            grantedCount > 0 -> TierStatus.PARTIAL
            else -> TierStatus.NOT_GRANTED
        }
        val detail = "Mic: ${yn(state.microphoneGranted)} · Notif: ${yn(state.notificationsGranted)} · " +
            "Cam: ${yn(state.cameraGranted)} · BatteryOpt: ${if (state.ignoringBatteryOptimizations) "Exempt" else "Standard"}"
        return PrivilegeTierHealth(PrivilegeTier.NORMAL, status, detail)
    }

    private fun yn(granted: Boolean): String = if (granted) "OK" else "Pending"

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun isAccessibilityServiceEnabled(): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val enabledServices = am?.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK,
        ).orEmpty()
        return enabledServices.any {
            it.resolveInfo.serviceInfo.packageName == context.packageName &&
                it.resolveInfo.serviceInfo.name == RiyaAccessibilityService::class.java.name
        }
    }

    private fun detectSuBinary(): Boolean = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/system/sd/xbin/su",
        "/data/local/su",
    ).any { path ->
        try {
            File(path).exists()
        } catch (_: SecurityException) {
            false
        }
    }

    private fun isPackageInstalled(pkg: String): Boolean = try {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    // --- Safe User-Consent System Settings Intents ---

    fun createAccessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun createDeviceAdminIntent(): Intent {
        val component = ComponentName(context, RiyaDeviceAdminReceiver::class.java)
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                context.getString(R.string.device_admin_description),
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createBatteryOptimizationSettingsIntent(): Intent =
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun createDndPolicySettingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun createAppDetailsSettingsIntent(): Intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    }
}
