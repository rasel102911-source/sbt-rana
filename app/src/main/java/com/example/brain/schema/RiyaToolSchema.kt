package com.example.brain.schema

import com.example.core.model.PrivilegeTier
import com.example.core.model.RiskLevel
import org.json.JSONArray
import org.json.JSONObject

/**
 * Canonical set of tools Riya (রিয়া) can invoke across Android privilege tiers.
 */
enum class ToolName(
    val wireName: String,
    val description: String,
    val requiredTier: PrivilegeTier,
    val riskLevel: RiskLevel,
    val requiresConfirmation: Boolean,
) {
    TOGGLE_TORCH(
        wireName = "toggle_torch",
        description = "Turn device flashlight on or off.",
        requiredTier = PrivilegeTier.NORMAL,
        riskLevel = RiskLevel.LOW,
        requiresConfirmation = false,
    ),
    SET_VOLUME(
        wireName = "set_volume",
        description = "Set media or system volume percentage (0-100).",
        requiredTier = PrivilegeTier.NORMAL,
        riskLevel = RiskLevel.LOW,
        requiresConfirmation = false,
    ),
    SET_BRIGHTNESS(
        wireName = "set_brightness",
        description = "Adjust screen brightness percentage (0-100).",
        requiredTier = PrivilegeTier.NORMAL,
        riskLevel = RiskLevel.LOW,
        requiresConfirmation = false,
    ),
    OPEN_APP(
        wireName = "open_app",
        description = "Launch an installed app by friendly name or package.",
        requiredTier = PrivilegeTier.NORMAL,
        riskLevel = RiskLevel.LOW,
        requiresConfirmation = false,
    ),
    OPEN_SETTINGS(
        wireName = "open_settings",
        description = "Open Android system settings screen (wifi, bluetooth, dnd, battery, display).",
        requiredTier = PrivilegeTier.NORMAL,
        riskLevel = RiskLevel.LOW,
        requiresConfirmation = false,
    ),
    GET_BATTERY_STATUS(
        wireName = "get_battery_status",
        description = "Read current battery percentage and charging state.",
        requiredTier = PrivilegeTier.NORMAL,
        riskLevel = RiskLevel.LOW,
        requiresConfirmation = false,
    ),
    SET_ALARM(
        wireName = "set_alarm",
        description = "Create an alarm clock entry for a given hour and minute.",
        requiredTier = PrivilegeTier.NORMAL,
        riskLevel = RiskLevel.LOW,
        requiresConfirmation = false,
    ),
    LOCK_SCREEN(
        wireName = "lock_screen",
        description = "Lock the device screen via Device Admin.",
        requiredTier = PrivilegeTier.DEVICE_ADMIN,
        riskLevel = RiskLevel.MEDIUM,
        requiresConfirmation = false,
    ),
    TAKE_SCREENSHOT(
        wireName = "take_screenshot",
        description = "Capture a screenshot via consented AccessibilityService.",
        requiredTier = PrivilegeTier.ACCESSIBILITY,
        riskLevel = RiskLevel.MEDIUM,
        requiresConfirmation = false,
    ),
    DIAL_CONTACT(
        wireName = "dial_contact",
        description = "Initiate a phone call to a contact or number (requires Confirmation Gate).",
        requiredTier = PrivilegeTier.NORMAL,
        riskLevel = RiskLevel.HIGH,
        requiresConfirmation = true,
    ),
    SEND_SMS_DRAFT(
        wireName = "send_sms_draft",
        description = "Prepare or send an SMS message (requires Confirmation Gate).",
        requiredTier = PrivilegeTier.NORMAL,
        riskLevel = RiskLevel.HIGH,
        requiresConfirmation = true,
    ),
    UNINSTALL_APP(
        wireName = "uninstall_app",
        description = "Uninstall an application (requires Confirmation Gate).",
        requiredTier = PrivilegeTier.PRIVILEGED,
        riskLevel = RiskLevel.CRITICAL,
        requiresConfirmation = true,
    ),
    REBOOT_DEVICE(
        wireName = "reboot_device",
        description = "Reboot the device via Root/Shizuku (requires Confirmation Gate).",
        requiredTier = PrivilegeTier.PRIVILEGED,
        riskLevel = RiskLevel.CRITICAL,
        requiresConfirmation = true,
    ),
    SHUTDOWN_DEVICE(
        wireName = "shutdown_device",
        description = "Shut down the device via Root/Shizuku (requires Confirmation Gate).",
        requiredTier = PrivilegeTier.PRIVILEGED,
        riskLevel = RiskLevel.CRITICAL,
        requiresConfirmation = true,
    ),
    STOP_LISTENING(
        wireName = "stop_listening",
        description = "Stop TTS immediately and pause microphone standby.",
        requiredTier = PrivilegeTier.NORMAL,
        riskLevel = RiskLevel.LOW,
        requiresConfirmation = false,
    ),
    CHAT_REPLY(
        wireName = "chat_reply",
        description = "Speak a friendly bilingual conversational response without device mutation.",
        requiredTier = PrivilegeTier.NORMAL,
        riskLevel = RiskLevel.LOW,
        requiresConfirmation = false,
    ),
}

enum class PlanSource(val label: String) {
    OFFLINE_RULE("OFFLINE RULE"),
    AI_PLACEHOLDER("AI PLACEHOLDER"),
    AI_CLOUD("CLOUD GEMINI"),
}

data class ToolCall(
    val id: String,
    val toolName: ToolName,
    val arguments: Map<String, String> = emptyMap(),
    val humanPreviewBn: String,
    val dryRunDetail: String,
)

data class ExecutionPlan(
    val originalCommand: String,
    val steps: List<ToolCall>,
    val spokenSummaryBn: String,
    val source: PlanSource,
)

/**
 * Generates the provider-agnostic JSON Schema describing Riya's multi-step
 * tool-calling plan output. Ready to plug directly into Gemini / Firebase AI
 * Logic `responseSchema` once cloud AI is enabled.
 */
object ToolSchemaRegistry {

    fun buildPlanJsonSchema(): JSONObject {
        val toolNamesArray = JSONArray().apply {
            ToolName.entries.forEach { put(it.wireName) }
        }
        val stepSchema = JSONObject().apply {
            put("type", "object")
            put("required", JSONArray(listOf("toolName", "arguments", "humanPreviewBn", "dryRunDetail")))
            put(
                "properties",
                JSONObject().apply {
                    put(
                        "toolName",
                        JSONObject().apply {
                            put("type", "string")
                            put("enum", toolNamesArray)
                            put("description", "Canonical Riya tool identifier.")
                        },
                    )
                    put(
                        "arguments",
                        JSONObject().apply {
                            put("type", "object")
                            put("description", "Key-value string parameters for the tool.")
                        },
                    )
                    put(
                        "humanPreviewBn",
                        JSONObject().apply {
                            put("type", "string")
                            put("description", "Short friendly Bangla explanation of this step.")
                        },
                    )
                    put(
                        "dryRunDetail",
                        JSONObject().apply {
                            put("type", "string")
                            put("description", "Exact dry-run impact shown before Confirmation Gate.")
                        },
                    )
                },
            )
        }

        return JSONObject().apply {
            put("title", "RiyaExecutionPlan")
            put("type", "object")
            put("required", JSONArray(listOf("spokenSummaryBn", "steps")))
            put(
                "properties",
                JSONObject().apply {
                    put(
                        "spokenSummaryBn",
                        JSONObject().apply {
                            put("type", "string")
                            put("description", "Friendly female Bangla/English reply addressing Rana ভাই.")
                        },
                    )
                    put(
                        "steps",
                        JSONObject().apply {
                            put("type", "array")
                            put("items", stepSchema)
                        },
                    )
                },
            )
        }
    }

    fun buildPrettySchemaString(): String = buildPlanJsonSchema().toString(2)
}
