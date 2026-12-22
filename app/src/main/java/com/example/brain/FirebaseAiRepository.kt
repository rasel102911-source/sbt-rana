package com.example.brain

import android.util.Log
import com.example.brain.offline.OfflineIntentParser
import com.example.brain.schema.ExecutionPlan
import com.example.brain.schema.PlanSource
import com.example.brain.schema.ToolCall
import com.example.brain.schema.ToolName
import com.example.core.config.RiyaPersona
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "FirebaseAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * Live Gemini implementation of [AiRepository] powered by Firebase AI Logic
 * (`Firebase.ai`) and App Check attestation (no client API key required).
 *
 * - Runs [OfflineIntentParser] first for instant deterministic device controls.
 * - Uses `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic split-timeout
 *   failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`).
 * - Speaks in Riya's warm, friendly feminine Bangla & English persona for রানা ভাই.
 * - Surfaces real errors transparently without substituting mock placeholders.
 */
@Singleton
class FirebaseAiRepository @Inject constructor(
    private val offlineIntentParser: OfflineIntentParser,
) : AiRepository {

    override val isLiveCloudAiEnabled: Boolean = true

    private val riyaSystemInstruction by lazy {
        content {
            text(
                "You are Riya (রিয়া), a warm, caring, cheerful female personal AI voice assistant " +
                    "for SBT Rana (রানা ভাই). Speak in natural, sweet, conversational Bangla with " +
                    "smooth English code-switching where helpful. Keep replies concise and easy to speak aloud.",
            )
        }
    }

    private val planSchema: Schema by lazy {
        val toolEnum = ToolName.entries.map { it.wireName }
        Schema.obj(
            properties = mapOf(
                "spokenSummaryBn" to Schema.string(
                    description = "Friendly warm female Bangla/English response addressing রানা ভাই.",
                ),
                "steps" to Schema.array(
                    description = "Ordered list of tool calls to execute.",
                    items = Schema.obj(
                        properties = mapOf(
                            "toolName" to Schema.enumeration(
                                values = toolEnum,
                                description = "Canonical Riya tool wire name.",
                            ),
                            "argumentsJson" to Schema.string(
                                description = "JSON object string of string key-value arguments, e.g. {\"percent\":\"70\"} or {}.",
                            ),
                            "humanPreviewBn" to Schema.string(
                                description = "Short friendly female Bangla explanation of this step.",
                            ),
                            "dryRunDetail" to Schema.string(
                                description = "Exact dry-run impact preview shown before Confirmation Gate.",
                            ),
                        ),
                    ),
                ),
            ),
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = riyaSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private fun createPlanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = riyaSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = planSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryChatModel by lazy { createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackChatModel by lazy { createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val primaryPlanModel by lazy { createPlanModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackPlanModel by lazy { createPlanModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    override suspend fun generateReply(userPrompt: String): AiResponse {
        return try {
            val text = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(userPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString().trim()
            }
            if (text.isNotBlank()) {
                AiResponse(textBnEn = text, isPlaceholder = false)
            } else {
                AiResponse(
                    textBnEn = "মডেল থেকে কোনো উত্তর আসেনি, রানা ভাই। আবার চেষ্টা করুন।",
                    isPlaceholder = false,
                    statusNotice = "Empty response from Gemini.",
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chat timed out after fallback", e)
            AiResponse(
                textBnEn = "উত্তর আসতে সময় বেশি লেগেছে, রানা ভাই। একটু পর আবার চেষ্টা করুন।",
                isPlaceholder = false,
                statusNotice = "Generation timed out.",
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini chat reply failed", e)
            AiResponse(
                textBnEn = "Gemini সংযোগে সমস্যা হয়েছে: ${e.localizedMessage ?: "unknown error"}",
                isPlaceholder = false,
                statusNotice = e.localizedMessage ?: "AI request failed.",
            )
        }
    }

    override suspend fun planCommands(rawInput: String): ExecutionPlan {
        // Offline deterministic rules stay instant & zero-latency.
        offlineIntentParser.tryParse(rawInput)?.let { return it }

        val prompt = """
            Parse the user's request for Riya (রিয়া) into a structured ExecutionPlan JSON.
            User (${RiyaPersona.OWNER_ADDRESS_BN}) said: "$rawInput"
            Rules:
            - If no device mutation is needed (question, advice, chat, joke, comfort), return a single step with toolName="chat_reply" and argumentsJson={"reply":"<sweet female Bangla/English answer>"}.
            - Keep destructive actions (reboot_device, shutdown_device, uninstall_app, dial_contact, send_sms_draft) explicit with accurate dryRunDetail so Riya's Confirmation Gate prompts the user first.
        """.trimIndent()

        return try {
            val rawJson = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString().trim()
            }
            if (rawJson.isBlank()) {
                return errorPlan(rawInput, "Gemini থেকে খালি উত্তর এসেছে, রানা ভাই। আবার বলবেন?")
            }
            parseExecutionPlanJson(rawInput, rawJson)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Command planning timed out after fallback", e)
            errorPlan(rawInput, "নেটওয়ার্ক টাইমআউট হয়েছে, রানা ভাই। একটু পর আবার চেষ্টা করুন।")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini structured planning failed", e)
            errorPlan(rawInput, "Gemini ত্রুটি: ${e.localizedMessage ?: "অনুরোধটি সম্পন্ন করা যায়নি।"}")
        }
    }

    private fun parseExecutionPlanJson(rawInput: String, jsonString: String): ExecutionPlan {
        val root = JSONObject(jsonString)
        val summary = root.optString("spokenSummaryBn").ifBlank {
            "${RiyaPersona.OWNER_ADDRESS_BN}, আপনার কথা শুনেছি।"
        }
        val stepsArray = root.optJSONArray("steps")
        val steps = mutableListOf<ToolCall>()

        if (stepsArray != null) {
            for (i in 0 until stepsArray.length()) {
                val obj = stepsArray.optJSONObject(i) ?: continue
                val wireName = obj.optString("toolName")
                val tool = ToolName.entries.firstOrNull { it.wireName == wireName } ?: ToolName.CHAT_REPLY
                val argsMap = parseArgsMap(obj.optString("argumentsJson", "{}"))
                val preview = obj.optString("humanPreviewBn").ifBlank { summary }
                val dryRun = obj.optString("dryRunDetail").ifBlank { tool.description }
                steps.add(
                    ToolCall(
                        id = UUID.randomUUID().toString().take(8),
                        toolName = tool,
                        arguments = argsMap,
                        humanPreviewBn = preview,
                        dryRunDetail = dryRun,
                    ),
                )
            }
        }

        if (steps.isEmpty()) {
            steps.add(
                ToolCall(
                    id = UUID.randomUUID().toString().take(8),
                    toolName = ToolName.CHAT_REPLY,
                    arguments = mapOf("reply" to summary),
                    humanPreviewBn = summary,
                    dryRunDetail = "Live Gemini conversational reply.",
                ),
            )
        }

        return ExecutionPlan(
            originalCommand = rawInput,
            steps = steps,
            spokenSummaryBn = summary,
            source = PlanSource.AI_CLOUD,
        )
    }

    private fun parseArgsMap(argumentsJson: String): Map<String, String> = runCatching {
        val json = JSONObject(argumentsJson.ifBlank { "{}" })
        buildMap {
            json.keys().forEach { key ->
                put(key, json.optString(key))
            }
        }
    }.getOrDefault(emptyMap())

    private fun errorPlan(rawInput: String, message: String): ExecutionPlan = ExecutionPlan(
        originalCommand = rawInput,
        steps = listOf(
            ToolCall(
                id = UUID.randomUUID().toString().take(8),
                toolName = ToolName.CHAT_REPLY,
                arguments = mapOf("reply" to message),
                humanPreviewBn = message,
                dryRunDetail = "Firebase AI error surfaced transparently.",
            ),
        ),
        spokenSummaryBn = message,
        source = PlanSource.AI_CLOUD,
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
}
