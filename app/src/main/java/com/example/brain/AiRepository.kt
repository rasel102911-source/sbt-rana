package com.example.brain

import com.example.brain.schema.ExecutionPlan

/**
 * Single AI boundary for Riya (রিয়া).
 *
 * Every cloud LLM / multi-step planning / multimodal call routes through this
 * interface. Currently backed by [PlaceholderAiRepository] (offline intent rules
 * + clearly labeled placeholder replies) because Firebase setup was declined.
 *
 * Enable Firebase AI Logic in AI Studio to connect live Gemini tool calling
 * using [com.example.brain.schema.ToolSchemaRegistry.buildPlanJsonSchema].
 */
interface AiRepository {
    val isLiveCloudAiEnabled: Boolean
    suspend fun generateReply(userPrompt: String): AiResponse
    suspend fun planCommands(rawInput: String): ExecutionPlan
}

data class AiResponse(
    val textBnEn: String,
    val isPlaceholder: Boolean,
    val statusNotice: String? = null,
)
