package com.example.brain.offline

import com.example.brain.schema.ExecutionPlan
import com.example.brain.schema.PlanSource
import com.example.brain.schema.ToolCall
import com.example.brain.schema.ToolName
import com.example.core.config.RiyaPersona
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Deterministic Bangla & English code-switching offline intent parser.
 *
 * Handles chained multi-step commands (e.g., "open YouTube and set volume to 70%"),
 * Bangla numerals (০-৯), wake-phrase stripping ("Hey Riya, টর্চ জ্বালাও।"),
 * stop/barge-in phrases, and companion persona greetings — with zero cloud dependency.
 */
@Singleton
class OfflineIntentParser @Inject constructor() {

    private val banglaDigits = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9',
    )

    private val wakePrefixRegex = Regex(
        pattern = "^\\s*(?:hey\\s+riya|hi\\s+riya|riya|হে\\s+রিয়া|রিয়া)[,\\s:।!-]*",
        options = setOf(RegexOption.IGNORE_CASE),
    )

    private val connectorSplitRegex = Regex(
        pattern = "\\s+(?:and|then|এবং|আর|তারপর)\\s+|[,;।]+\\s*",
        options = setOf(RegexOption.IGNORE_CASE),
    )

    private val numberRegex = Regex("(\\d{1,3})")

    fun tryParse(rawInput: String): ExecutionPlan? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        val withoutWake = trimmed.replaceFirst(wakePrefixRegex, "").trim()

        // Wake phrase alone -> exact persona response
        if (withoutWake.isEmpty() && wakePrefixRegex.containsMatchIn(trimmed)) {
            return ExecutionPlan(
                originalCommand = trimmed,
                steps = listOf(
                    chatStep(RiyaPersona.WAKE_ACK_BN, "Wake greeting without chained command."),
                ),
                spokenSummaryBn = RiyaPersona.WAKE_ACK_BN,
                source = PlanSource.OFFLINE_RULE,
            )
        }

        val effectiveText = withoutWake.ifEmpty { trimmed }
        val clauses = effectiveText.split(connectorSplitRegex)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val parsedSteps = clauses.mapNotNull { parseSingleClause(it) }
        if (parsedSteps.isEmpty()) return null

        val summary = if (parsedSteps.size == 1) {
            parsedSteps.first().humanPreviewBn
        } else {
            "${RiyaPersona.OWNER_ADDRESS_BN}, ${parsedSteps.size}টি ধাপ প্রস্তুত করেছি।"
        }

        return ExecutionPlan(
            originalCommand = trimmed,
            steps = parsedSteps,
            spokenSummaryBn = summary,
            source = PlanSource.OFFLINE_RULE,
        )
    }

    private fun parseSingleClause(clause: String): ToolCall? {
        val normalized = normalizeBanglaDigits(clause).lowercase()

        // 1. Immediate stop / barge-in commands
        if (RiyaPersona.STOP_COMMANDS.any { normalized.contains(it) }) {
            return ToolCall(
                id = newId(),
                toolName = ToolName.STOP_LISTENING,
                humanPreviewBn = RiyaPersona.STOP_ACK_BN,
                dryRunDetail = "Stop TTS immediately and pause Riya foreground standby.",
            )
        }

        // 2. High-impact Confirmation-Gated actions
        if (containsAny(normalized, "reboot", "restart phone", "রিবুট", "রিস্টার্ট")) {
            return ToolCall(
                id = newId(),
                toolName = ToolName.REBOOT_DEVICE,
                humanPreviewBn = "রানা ভাই, ফোন রিবুট করার আগে আপনার অনুমতি নিচ্ছি।",
                dryRunDetail = "Would trigger OS reboot (Tier 4 Root/Shizuku required).",
            )
        }
        if (containsAny(normalized, "shutdown", "power off", "ফোন বন্ধ")) {
            return ToolCall(
                id = newId(),
                toolName = ToolName.SHUTDOWN_DEVICE,
                humanPreviewBn = "রানা ভাই, ফোন বন্ধ করার আগে নিশ্চিত করুন।",
                dryRunDetail = "Would trigger OS shutdown (Tier 4 Root/Shizuku required).",
            )
        }
        if (containsAny(normalized, "uninstall", "আনইনস্টল")) {
            val target = clause.replace(Regex("(?i)(uninstall|আনইনস্টল|করো)"), "").trim().ifEmpty { "selected app" }
            return ToolCall(
                id = newId(),
                toolName = ToolName.UNINSTALL_APP,
                arguments = mapOf("app" to target),
                humanPreviewBn = "$target আনইনস্টল করার আগে আপনার সম্মতি দরকার।",
                dryRunDetail = "Would request uninstall of '$target'.",
            )
        }
        if (containsAny(normalized, "call ", "কল করো", "ফোন দাও")) {
            val target = clause.replace(Regex("(?i)(call|কল করো|ফোন দাও)"), "").trim().ifEmpty { "contact" }
            return ToolCall(
                id = newId(),
                toolName = ToolName.DIAL_CONTACT,
                arguments = mapOf("target" to target),
                humanPreviewBn = "$target নম্বরে কল করার আগে নিশ্চিত করুন।",
                dryRunDetail = "Would open dialer / call '$target'.",
            )
        }
        if (containsAny(normalized, "sms ", "send message", "মেসেজ পাঠাও")) {
            val target = clause.replace(Regex("(?i)(sms|send message|মেসেজ পাঠাও)"), "").trim().ifEmpty { "draft" }
            return ToolCall(
                id = newId(),
                toolName = ToolName.SEND_SMS_DRAFT,
                arguments = mapOf("draft" to target),
                humanPreviewBn = "মেসেজ পাঠানোর আগে ড্রাফট দেখে নিন, রানা ভাই।",
                dryRunDetail = "Would prepare SMS intent: '$target'.",
            )
        }

        // 3. Torch / Flashlight
        if (containsAny(normalized, "torch", "flashlight", "টর্চ", "ফ্ল্যাশলাইট")) {
            val turnOff = containsAny(normalized, "off", "বন্ধ", "নিভাও")
            val enabled = !turnOff
            return ToolCall(
                id = newId(),
                toolName = ToolName.TOGGLE_TORCH,
                arguments = mapOf("enabled" to enabled.toString()),
                humanPreviewBn = if (enabled) "টর্চ জ্বালিয়ে দিচ্ছি।" else "টর্চ বন্ধ করে দিচ্ছি।",
                dryRunDetail = "CameraManager.setTorchMode(enabled=$enabled)",
            )
        }

        // 4. Volume control
        if (containsAny(normalized, "volume", "ভলিউম", "সাউন্ড")) {
            val level = numberRegex.find(normalized)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 100)
            val direction = when {
                level != null -> "set"
                containsAny(normalized, "up", "বাড়াও", "বাড়াও", "increase") -> "up"
                containsAny(normalized, "down", "কমাও", "decrease") -> "down"
                containsAny(normalized, "mute", "সাইলেন্ট") -> "mute"
                else -> "set"
            }
            val finalLevel = level ?: if (direction == "mute") 0 else 70
            return ToolCall(
                id = newId(),
                toolName = ToolName.SET_VOLUME,
                arguments = mapOf("direction" to direction, "percent" to finalLevel.toString()),
                humanPreviewBn = if (direction == "set") {
                    "ভলিউম $finalLevel% করে দিচ্ছি।"
                } else {
                    "ভলিউম সমন্বয় করছি ($direction)।"
                },
                dryRunDetail = "AudioManager.STREAM_MUSIC -> $direction ($finalLevel%)",
            )
        }

        // 5. Brightness control
        if (containsAny(normalized, "brightness", "ব্রাইটনেস", "আলো")) {
            val level = numberRegex.find(normalized)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(5, 100) ?: 50
            return ToolCall(
                id = newId(),
                toolName = ToolName.SET_BRIGHTNESS,
                arguments = mapOf("percent" to level.toString()),
                humanPreviewBn = "ব্রাইটনেস $level% সেট করছি।",
                dryRunDetail = "Set screen brightness to $level%",
            )
        }

        // 6. Battery stats
        if (containsAny(normalized, "battery", "ব্যাটারি", "চার্জ কত")) {
            return ToolCall(
                id = newId(),
                toolName = ToolName.GET_BATTERY_STATUS,
                humanPreviewBn = "ব্যাটারির অবস্থা দেখছি, রানা ভাই।",
                dryRunDetail = "Read live BatteryManager percentage and charging status.",
            )
        }

        // 7. Open Apps
        val appMatch = matchKnownApp(normalized)
        if (appMatch != null && containsAny(normalized, "open", "launch", "খোলো", "ওপেন", "চালাও")) {
            val (label, pkg) = appMatch
            return ToolCall(
                id = newId(),
                toolName = ToolName.OPEN_APP,
                arguments = mapOf("appName" to label, "package" to pkg),
                humanPreviewBn = "$label খুলে দিচ্ছি।",
                dryRunDetail = "PackageManager launch intent for $label ($pkg)",
            )
        }

        // 8. System Settings intents
        val settingsTarget = when {
            containsAny(normalized, "wifi", "wi-fi", "ওয়াইফাই") -> "wifi"
            containsAny(normalized, "bluetooth", "ব্লুটুথ") -> "bluetooth"
            containsAny(normalized, "dnd", "do not disturb", "ডু নট ডিস্টার্ব") -> "dnd"
            containsAny(normalized, "battery settings", "ব্যাটারি সেটিংস") -> "battery"
            containsAny(normalized, "settings", "সেটিংস") -> "main"
            else -> null
        }
        if (settingsTarget != null) {
            return ToolCall(
                id = newId(),
                toolName = ToolName.OPEN_SETTINGS,
                arguments = mapOf("panel" to settingsTarget),
                humanPreviewBn = "${settingsTarget.uppercase()} সেটিংস খুলছি।",
                dryRunDetail = "Launch Android Settings intent for '$settingsTarget'.",
            )
        }

        // 9. Alarm
        if (containsAny(normalized, "alarm", "অ্যালার্ম")) {
            val hour = numberRegex.find(normalized)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 23) ?: 7
            return ToolCall(
                id = newId(),
                toolName = ToolName.SET_ALARM,
                arguments = mapOf("hour" to hour.toString(), "minute" to "0"),
                humanPreviewBn = "${hour}:00 টার জন্য অ্যালার্ম সেট করছি।",
                dryRunDetail = "AlarmClock.ACTION_SET_ALARM -> $hour:00",
            )
        }

        // 10. Lock screen / Screenshot (Tier 3 / Tier 2)
        if (containsAny(normalized, "lock screen", "স্ক্রিন লক")) {
            return ToolCall(
                id = newId(),
                toolName = ToolName.LOCK_SCREEN,
                humanPreviewBn = "স্ক্রিন লক করার চেষ্টা করছি (Device Admin প্রয়োজন)।",
                dryRunDetail = "DevicePolicyManager.lockNow()",
            )
        }
        if (containsAny(normalized, "screenshot", "স্ক্রিনশট")) {
            return ToolCall(
                id = newId(),
                toolName = ToolName.TAKE_SCREENSHOT,
                humanPreviewBn = "স্ক্রিনশট নিচ্ছি (AccessibilityService প্রয়োজন)।",
                dryRunDetail = "AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT",
            )
        }

        // 11. Friendly companion offline replies
        if (containsAny(normalized, "good morning", "সুপ্রভাত")) {
            return chatStep(
                "সুপ্রভাত রানা ভাই! আজকের দিনটা দারুণ কাটুক। কী সাহায্য করতে পারি?",
                "Offline companion morning greeting.",
            )
        }
        if (containsAny(normalized, "good night", "শুভ রাত্রি")) {
            return chatStep(
                "শুভ রাত্রি রানা ভাই! ভালো ঘুম হোক, সকালে আবার দেখা হবে।",
                "Offline companion night greeting.",
            )
        }
        if (containsAny(normalized, "joke", "জোক", "মজা")) {
            return chatStep(
                "রানা ভাই, প্রোগ্রামার কেন অন্ধকার পছন্দ করে? কারণ আলোতে বাগ দেখা যায়!",
                "Offline companion joke.",
            )
        }
        if (containsAny(normalized, "মন খারাপ", "sad", "কষ্ট")) {
            return chatStep(
                "মন খারাপ করবেন না রানা ভাই, আমি আছি তো! একটু বিশ্রাম নিন, সব ঠিক হয়ে যাবে।",
                "Offline companion comfort reply.",
            )
        }
        if (containsAny(normalized, "who are you", "তুমি কে", "তোমার নাম")) {
            return chatStep(
                "আমি রিয়া — রানা ভাইয়ের পার্সোনাল ভয়েস অ্যাসিস্ট্যান্ট।",
                "Offline identity reply.",
            )
        }

        return null
    }

    private fun matchKnownApp(normalized: String): Pair<String, String>? = when {
        containsAny(normalized, "youtube", "ইউটিউব") -> "YouTube" to "com.google.android.youtube"
        containsAny(normalized, "whatsapp", "হোয়াটসঅ্যাপ") -> "WhatsApp" to "com.whatsapp"
        containsAny(normalized, "facebook", "ফেসবুক") -> "Facebook" to "com.facebook.katana"
        else -> null
    }

    private fun normalizeBanglaDigits(input: String): String = buildString {
        input.forEach { ch -> append(banglaDigits[ch] ?: ch) }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean =
        keywords.any { text.contains(it) }

    private fun chatStep(replyBn: String, detail: String): ToolCall = ToolCall(
        id = newId(),
        toolName = ToolName.CHAT_REPLY,
        arguments = mapOf("reply" to replyBn),
        humanPreviewBn = replyBn,
        dryRunDetail = detail,
    )

    private fun newId(): String = UUID.randomUUID().toString().take(8)
}
