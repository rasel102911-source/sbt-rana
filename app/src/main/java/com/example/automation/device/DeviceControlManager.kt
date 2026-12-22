package com.example.automation.device

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class DeviceActionOutcome(
    val succeeded: Boolean,
    val messageBnEn: String,
)

data class BatterySnapshot(
    val percent: Int,
    val isCharging: Boolean,
    val temperatureC: Float?,
)

/**
 * Tier 1 Device Control Manager executing real Android hardware & system APIs:
 * Torch, Volume, Brightness (with WRITE_SETTINGS guard), App Launches via
 * scoped PackageManager, Alarms, Battery stats, DND, and Settings intents.
 */
@Singleton
class DeviceControlManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    fun setTorch(enabled: Boolean): DeviceActionOutcome {
        val cm = cameraManager ?: return DeviceActionOutcome(false, "ক্যামেরা সার্ভিস পাওয়া যায়নি।")
        return runCatching {
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return DeviceActionOutcome(false, "এই ডিভাইসে ফ্ল্যাশলাইট নেই।")
            cm.setTorchMode(cameraId, enabled)
            _isTorchOn.value = enabled
            DeviceActionOutcome(
                succeeded = true,
                messageBnEn = if (enabled) "রানা ভাই, টর্চ জ্বালিয়ে দিয়েছি।" else "রানা ভাই, টর্চ বন্ধ করেছি।",
            )
        }.getOrElse { err ->
            DeviceActionOutcome(false, "টর্চ পরিবর্তন করা যায়নি: ${err.localizedMessage ?: "error"}")
        }
    }

    fun setVolume(direction: String, percent: Int): DeviceActionOutcome {
        val am = audioManager ?: return DeviceActionOutcome(false, "অডিও ম্যানেজার পাওয়া যায়নি।")
        return runCatching {
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val target = when (direction.lowercase()) {
                "up" -> (current + (maxVol / 5).coerceAtLeast(1)).coerceAtMost(maxVol)
                "down" -> (current - (maxVol / 5).coerceAtLeast(1)).coerceAtLeast(0)
                "mute" -> 0
                else -> ((percent.coerceIn(0, 100) / 100f) * maxVol).toInt().coerceIn(0, maxVol)
            }
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            val actualPct = if (maxVol > 0) (target * 100) / maxVol else 0
            DeviceActionOutcome(true, "রানা ভাই, মিডিয়া ভলিউম $actualPct% করে দিয়েছি।")
        }.getOrElse { err ->
            DeviceActionOutcome(false, "ভলিউম পরিবর্তন করা যায়নি: ${err.localizedMessage ?: "error"}")
        }
    }

    fun setBrightness(percent: Int): DeviceActionOutcome {
        if (!Settings.System.canWrite(context)) {
            runCatching {
                val intent = Intent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
            return DeviceActionOutcome(
                succeeded = false,
                messageBnEn = "ব্রাইটনেস পরিবর্তনের জন্য Modify System Settings অনুমতি চালু করুন।",
            )
        }
        return runCatching {
            val clamped = percent.coerceIn(5, 100)
            val systemValue = ((clamped / 100f) * 255f).toInt().coerceIn(10, 255)
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                systemValue,
            )
            DeviceActionOutcome(true, "ব্রাইটনেস $clamped% সেট করা হয়েছে।")
        }.getOrElse { err ->
            DeviceActionOutcome(false, "ব্রাইটনেস পরিবর্তন ব্যর্থ: ${err.localizedMessage ?: "error"}")
        }
    }

    fun launchApp(appName: String, packageName: String?): DeviceActionOutcome {
        val pm = context.packageManager
        val intent = if (!packageName.isNullOrBlank()) {
            pm.getLaunchIntentForPackage(packageName)
        } else {
            null
        } ?: findLaunchIntentByLabel(appName)

        if (intent == null) {
            return DeviceActionOutcome(false, "$appName অ্যাপটি ডিভাইসে পাওয়া যায়নি।")
        }

        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            DeviceActionOutcome(true, "$appName খুলে দিয়েছি, রানা ভাই।")
        }.getOrElse { err ->
            DeviceActionOutcome(false, "$appName খোলা যায়নি: ${err.localizedMessage ?: "error"}")
        }
    }

    fun setAlarm(hour: Int, minute: Int, label: String = "Riya Alarm"): DeviceActionOutcome {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            DeviceActionOutcome(true, "${hour}:${minute.toString().padStart(2, '0')} টার অ্যালার্ম খোলা হয়েছে।")
        }.getOrElse {
            DeviceActionOutcome(false, "অ্যালার্ম অ্যাপ পাওয়া যায়নি।")
        }
    }

    fun openSettingsPanel(panel: String): DeviceActionOutcome {
        if (panel == "dnd" && notificationManager?.isNotificationPolicyAccessGranted == true) {
            val nextFilter = if (notificationManager.currentInterruptionFilter ==
                NotificationManager.INTERRUPTION_FILTER_ALL
            ) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            notificationManager.setInterruptionFilter(nextFilter)
            val enabled = nextFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            return DeviceActionOutcome(true, if (enabled) "DND চালু করেছি।" else "DND বন্ধ করেছি।")
        }

        val action = when (panel.lowercase()) {
            "wifi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "dnd" -> Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
            "battery" -> Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
            "display" -> Settings.ACTION_DISPLAY_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        return runCatching {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            DeviceActionOutcome(true, "${panel.uppercase().ifEmpty { "SYSTEM" }} সেটিংস খোলা হয়েছে।")
        }.getOrElse {
            DeviceActionOutcome(false, "সেটিংস খোলা যায়নি।")
        }
    }

    fun readBatterySnapshot(): BatterySnapshot {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val tenthsC = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val temp = if (tenthsC != Int.MIN_VALUE) tenthsC / 10f else null
        return BatterySnapshot(percent = pct, isCharging = charging, temperatureC = temp)
    }

    private fun findLaunchIntentByLabel(appName: String): Intent? {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val matches = pm.queryIntentActivities(mainIntent, 0)
        val resolved = matches.firstOrNull { info ->
            info.loadLabel(pm).toString().contains(appName, ignoreCase = true)
        } ?: return null
        return pm.getLaunchIntentForPackage(resolved.activityInfo.packageName)
    }
}
