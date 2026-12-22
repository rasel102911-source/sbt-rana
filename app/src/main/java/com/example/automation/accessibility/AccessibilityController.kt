package com.example.automation.accessibility

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import com.example.automation.device.DeviceActionOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Leak-safe singleton controller bridging [RiyaAccessibilityService] with the
 * command executor. Only executes reads/clicks on explicit user commands.
 */
@Singleton
class AccessibilityController @Inject constructor() {

    private var serviceRef: WeakReference<RiyaAccessibilityService>? = null

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    internal fun attach(service: RiyaAccessibilityService) {
        serviceRef = WeakReference(service)
        _isConnected.value = true
    }

    internal fun detach() {
        serviceRef?.clear()
        serviceRef = null
        _isConnected.value = false
    }

    fun readVisibleScreenText(maxChars: Int = 600): String {
        val root = serviceRef?.get()?.rootInActiveWindow ?: return ""
        val builder = StringBuilder()
        collectNodeText(root, builder, maxChars)
        return builder.toString().trim()
    }

    fun performClickByText(targetText: String): DeviceActionOutcome {
        val service = serviceRef?.get()
            ?: return DeviceActionOutcome(false, "AccessibilityService চালু নেই।")
        val root = service.rootInActiveWindow
            ?: return DeviceActionOutcome(false, "বর্তমান স্ক্রিন পড়া যায়নি।")

        val matches = root.findAccessibilityNodeInfosByText(targetText)
        val clickable = matches.firstOrNull { it.isClickable }
            ?: matches.firstOrNull()?.parent?.takeIf { it.isClickable }
        val clicked = clickable?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
        return if (clicked) {
            DeviceActionOutcome(true, "\"$targetText\" বাটনে ক্লিক করেছি।")
        } else {
            DeviceActionOutcome(false, "স্ক্রিনে \"$targetText\" পাওয়া যায়নি।")
        }
    }

    fun takeScreenshot(): DeviceActionOutcome {
        val service = serviceRef?.get()
            ?: return DeviceActionOutcome(false, "স্ক্রিনশট নিতে AccessibilityService চালু করুন।")
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val ok = service.performGlobalAction(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT
                } else {
                    return DeviceActionOutcome(false, "এই ফিচারটির জন্য Android 11+ প্রয়োজন।")
                },
            )
            DeviceActionOutcome(
                ok,
                if (ok) "স্ক্রিনশট নেওয়া হয়েছে, রানা ভাই।" else "স্ক্রিনশট নেওয়া যায়নি।",
            )
        } else {
            DeviceActionOutcome(false, "এই ফিচারটির জন্য Android 11+ প্রয়োজন।")
        }
    }

    fun lockScreenViaGlobalAction(): DeviceActionOutcome {
        val service = serviceRef?.get()
            ?: return DeviceActionOutcome(false, "AccessibilityService চালু নেই।")
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val ok = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            DeviceActionOutcome(ok, if (ok) "স্ক্রিন লক করা হয়েছে।" else "লক করা যায়নি।")
        } else {
            DeviceActionOutcome(false, "Android 9+ প্রয়োজন।")
        }
    }

    private fun collectNodeText(node: AccessibilityNodeInfo?, out: StringBuilder, maxChars: Int) {
        if (node == null || out.length >= maxChars) return
        val text = node.text?.toString()?.trim()
        val desc = node.contentDescription?.toString()?.trim()
        when {
            !text.isNullOrEmpty() -> out.append(text).append(" · ")
            !desc.isNullOrEmpty() -> out.append(desc).append(" · ")
        }
        for (i in 0 until node.childCount) {
            if (out.length >= maxChars) break
            collectNodeText(node.getChild(i), out, maxChars)
        }
    }
}
