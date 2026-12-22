package com.example.brain.executor

import com.example.automation.accessibility.AccessibilityController
import com.example.automation.admin.DeviceAdminController
import com.example.automation.device.DeviceControlManager
import com.example.automation.privileged.PrivilegedActionRunner
import com.example.brain.schema.ToolCall
import com.example.brain.schema.ToolName
import com.example.capability.PrivilegeManager
import com.example.comms.AndroidCommsController
import com.example.core.model.PrivilegeTier
import com.example.voice.service.VoiceEngineController
import com.example.voice.tts.RiyaTtsEngine
import javax.inject.Inject
import javax.inject.Singleton

enum class ToolExecutionStatus(val label: String) {
    SUCCEEDED("DONE"),
    BLOCKED_PRIVILEGE("BLOCKED"),
    DEFERRED_TO_PHASE_4("PENDING"),
    CANCELLED("CANCELLED"),
    FAILED("FAILED"),
}

data class ToolExecutionResult(
    val step: ToolCall,
    val status: ToolExecutionStatus,
    val messageBnEn: String,
    val confirmedByUser: Boolean = false,
)

interface ToolHandler {
    suspend fun execute(step: ToolCall, confirmedByUser: Boolean): ToolExecutionResult
}

/**
 * Full Phase 4 tool dispatcher routing canonical tools to real Android
 * controllers while strictly enforcing OS privilege boundaries.
 */
@Singleton
class DefaultToolHandler @Inject constructor(
    private val privilegeManager: PrivilegeManager,
    private val deviceControlManager: DeviceControlManager,
    private val deviceAdminController: DeviceAdminController,
    private val accessibilityController: AccessibilityController,
    private val privilegedActionRunner: PrivilegedActionRunner,
    private val commsController: AndroidCommsController,
    private val voiceEngineController: VoiceEngineController,
    private val ttsEngine: RiyaTtsEngine,
) : ToolHandler {

    override suspend fun execute(step: ToolCall, confirmedByUser: Boolean): ToolExecutionResult {
        val report = privilegeManager.refresh()

        // Enforce OS privilege tier boundaries before running Tier 2+ actions.
        when (step.toolName.requiredTier) {
            PrivilegeTier.ACCESSIBILITY -> if (!report.accessibilityEnabled) {
                return blocked(step, "AccessibilityService বন্ধ আছে — Settings থেকে চালু করুন।", confirmedByUser)
            }
            PrivilegeTier.DEVICE_ADMIN -> if (!report.deviceAdminActive && !report.deviceOwnerActive) {
                // Fallback: allow lock if AccessibilityService is active on API 28+.
                if (step.toolName == ToolName.LOCK_SCREEN && report.accessibilityEnabled) {
                    val outcome = accessibilityController.lockScreenViaGlobalAction()
                    return fromOutcome(step, outcome.succeeded, outcome.messageBnEn, confirmedByUser)
                }
                return blocked(step, "Device Admin চালু নেই — আগে অনুমতি দিন।", confirmedByUser)
            }
            PrivilegeTier.PRIVILEGED -> if (!report.suBinaryDetected && !report.shizukuInstalled) {
                return blocked(
                    step,
                    "এই কাজের জন্য Root বা Shizuku প্রয়োজন (সাধারণ APK নীরবে করতে পারে না)।",
                    confirmedByUser,
                )
            }
            PrivilegeTier.NORMAL -> Unit
        }

        return when (step.toolName) {
            ToolName.CHAT_REPLY -> {
                val reply = step.arguments["reply"] ?: step.humanPreviewBn
                fromOutcome(step, true, reply, confirmedByUser)
            }

            ToolName.STOP_LISTENING -> {
                ttsEngine.stopImmediately()
                voiceEngineController.pauseStandby()
                fromOutcome(step, true, step.humanPreviewBn, confirmedByUser)
            }

            ToolName.TOGGLE_TORCH -> {
                val enabled = step.arguments["enabled"]?.toBooleanStrictOrNull() ?: true
                val out = deviceControlManager.setTorch(enabled)
                fromOutcome(step, out.succeeded, out.messageBnEn, confirmedByUser)
            }

            ToolName.SET_VOLUME -> {
                val direction = step.arguments["direction"] ?: "set"
                val percent = step.arguments["percent"]?.toIntOrNull() ?: 70
                val out = deviceControlManager.setVolume(direction, percent)
                fromOutcome(step, out.succeeded, out.messageBnEn, confirmedByUser)
            }

            ToolName.SET_BRIGHTNESS -> {
                val percent = step.arguments["percent"]?.toIntOrNull() ?: 50
                val out = deviceControlManager.setBrightness(percent)
                fromOutcome(step, out.succeeded, out.messageBnEn, confirmedByUser)
            }

            ToolName.OPEN_APP -> {
                val label = step.arguments["appName"] ?: "App"
                val pkg = step.arguments["package"]
                val out = deviceControlManager.launchApp(label, pkg)
                fromOutcome(step, out.succeeded, out.messageBnEn, confirmedByUser)
            }

            ToolName.OPEN_SETTINGS -> {
                val panel = step.arguments["panel"].orEmpty()
                val out = deviceControlManager.openSettingsPanel(panel)
                fromOutcome(step, out.succeeded, out.messageBnEn, confirmedByUser)
            }

            ToolName.GET_BATTERY_STATUS -> {
                val snap = deviceControlManager.readBatterySnapshot()
                if (snap.percent >= 0) {
                    val tempNote = snap.temperatureC?.let { " · ${it}°C" }.orEmpty()
                    val msg = "রানা ভাই, ব্যাটারি এখন ${snap.percent}% (${if (snap.isCharging) "চার্জিং চলছে" else "ব্যাটারিতে চলছে"}$tempNote)।"
                    fromOutcome(step, true, msg, confirmedByUser)
                } else {
                    fromOutcome(step, false, "ব্যাটারি তথ্য পড়া যায়নি।", confirmedByUser)
                }
            }

            ToolName.SET_ALARM -> {
                val hour = step.arguments["hour"]?.toIntOrNull() ?: 7
                val minute = step.arguments["minute"]?.toIntOrNull() ?: 0
                val out = deviceControlManager.setAlarm(hour, minute)
                fromOutcome(step, out.succeeded, out.messageBnEn, confirmedByUser)
            }

            ToolName.LOCK_SCREEN -> {
                val out = deviceAdminController.lockScreen()
                fromOutcome(step, out.succeeded, out.messageBnEn, confirmedByUser)
            }

            ToolName.TAKE_SCREENSHOT -> {
                val out = accessibilityController.takeScreenshot()
                fromOutcome(step, out.succeeded, out.messageBnEn, confirmedByUser)
            }

            ToolName.DIAL_CONTACT -> {
                val target = step.arguments["target"].orEmpty()
                val ok = commsController.prepareDialIntent(target)
                fromOutcome(
                    step,
                    ok,
                    if (ok) "ডায়ালার খুলে দিয়েছি: $target" else "ডায়ালার খোলা যায়নি।",
                    confirmedByUser,
                )
            }

            ToolName.SEND_SMS_DRAFT -> {
                val draft = step.arguments["draft"].orEmpty()
                val ok = commsController.prepareSmsDraft(body = draft)
                fromOutcome(
                    step,
                    ok,
                    if (ok) "SMS ড্রাফট প্রস্তুত করে মেসেজ অ্যাপ খুলেছি।" else "SMS অ্যাপ খোলা যায়নি।",
                    confirmedByUser,
                )
            }

            ToolName.UNINSTALL_APP -> {
                val target = step.arguments["app"].orEmpty()
                val out = privilegedActionRunner.runUninstall(target, confirmedByUser)
                fromOutcome(step, out.succeeded, out.messageBnEn, confirmedByUser)
            }

            ToolName.REBOOT_DEVICE -> {
                val out = privilegedActionRunner.runReboot(confirmedByUser)
                fromOutcome(step, out.succeeded, out.messageBnEn, confirmedByUser)
            }

            ToolName.SHUTDOWN_DEVICE -> {
                val out = privilegedActionRunner.runShutdown(confirmedByUser)
                fromOutcome(step, out.succeeded, out.messageBnEn, confirmedByUser)
            }
        }
    }

    private fun blocked(step: ToolCall, msg: String, confirmed: Boolean) = ToolExecutionResult(
        step = step,
        status = ToolExecutionStatus.BLOCKED_PRIVILEGE,
        messageBnEn = msg,
        confirmedByUser = confirmed,
    )

    private fun fromOutcome(step: ToolCall, ok: Boolean, msg: String, confirmed: Boolean) = ToolExecutionResult(
        step = step,
        status = if (ok) ToolExecutionStatus.SUCCEEDED else ToolExecutionStatus.FAILED,
        messageBnEn = msg,
        confirmedByUser = confirmed,
    )
}
