package com.example.brain

import com.example.brain.offline.OfflineIntentParser
import com.example.brain.schema.ExecutionPlan
import com.example.brain.schema.PlanSource
import com.example.brain.schema.ToolCall
import com.example.brain.schema.ToolName
import com.example.core.config.RiyaPersona
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline-first + placeholder implementation used while Firebase AI Logic is
 * not enabled. Runs [OfflineIntentParser] first for instant deterministic
 * Bangla/English commands; otherwise returns a clearly labeled placeholder
 * response without making external calls or embedding any API key.
 */
@Singleton
class PlaceholderAiRepository @Inject constructor(
    private val offlineIntentParser: OfflineIntentParser,
) : AiRepository {

    override val isLiveCloudAiEnabled: Boolean = false

    override suspend fun generateReply(userPrompt: String): AiResponse {
        val sampleText = "[Placeholder Response] ${RiyaPersona.OWNER_ADDRESS_BN}, " +
            "আমি এখন লোকাল অফলাইন মোডে আছি। আপনার কথা শুনেছি: \"$userPrompt\"।"
        return AiResponse(
            textBnEn = sampleText,
            isPlaceholder = true,
            statusNotice = "Cloud AI requires Firebase setup. Unmatched queries return local placeholders.",
        )
    }

    override suspend fun planCommands(rawInput: String): ExecutionPlan {
        offlineIntentParser.tryParse(rawInput)?.let { return it }

        val placeholderReply = "[Placeholder Response] ${RiyaPersona.OWNER_ADDRESS_BN}, " +
            "\"$rawInput\" কমান্ডটি অফলাইন রুলে মেলেনি। লাইভ Gemini AI পেতে Firebase চালু করুন।"
        return ExecutionPlan(
            originalCommand = rawInput,
            steps = listOf(
                ToolCall(
                    id = UUID.randomUUID().toString().take(8),
                    toolName = ToolName.CHAT_REPLY,
                    arguments = mapOf("reply" to placeholderReply),
                    humanPreviewBn = placeholderReply,
                    dryRunDetail = "Placeholder AI response (no cloud LLM connected).",
                ),
            ),
            spokenSummaryBn = placeholderReply,
            source = PlanSource.AI_PLACEHOLDER,
        )
    }
}
