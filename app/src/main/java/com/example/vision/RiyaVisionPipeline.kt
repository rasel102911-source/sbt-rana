package com.example.vision

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.automation.accessibility.AccessibilityController
import com.example.core.config.RiyaPersona
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

private const val TAG = "RiyaVision"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
)

/**
 * Live multimodal vision pipeline combining:
 * 1. Gemini Vision (`gemini-4-hydrogen` LOW -> `gemini-3.5-flash-lite` MINIMAL)
 *    via Firebase AI Logic for Bangla scene descriptions
 * 2. Bundled on-device ML Kit Latin OCR
 * 3. AccessibilityService screen text reading for Bangla & English apps
 */
@Singleton
class PlaceholderVisionAnalyzer @Inject constructor(
    private val accessibilityController: AccessibilityController,
) : VisionAnalyzer {

    private val latinRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private fun createVisionModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are Riya (রিয়া), a warm, caring female assistant for SBT Rana (রানা ভাই). " +
                        "Describe images briefly in natural Bangla with friendly tone so it sounds great spoken aloud.",
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryVisionModel by lazy { createVisionModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackVisionModel by lazy { createVisionModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    override suspend fun describeScene(jpegBytes: ByteArray, question: String): VisionAnalysisResult {
        val bitmap = runCatching { BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size) }.getOrNull()
            ?: return VisionAnalysisResult(
                descriptionBnEn = "ছবিটি পড়া যায়নি, রানা ভাই। আবার চেষ্টা করুন।",
                detectedText = "",
                isPlaceholder = false,
            )

        val ocrText = runCatching { recognizeLatinText(bitmap) }.getOrDefault("")
        val prompt = content {
            image(bitmap)
            text(
                "User asked: \"$question\". Describe what you see in 2 short sweet Bangla sentences " +
                    "addressing ${RiyaPersona.OWNER_ADDRESS_BN}.",
            )
        }

        return try {
            val description = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) buffer.append(delta)
                }
                buffer.toString().trim()
            }
            val finalText = buildString {
                append(description.ifBlank { "ছবিটি বিশ্লেষণ করা যায়নি।" })
                if (ocrText.isNotBlank()) {
                    append("\n[OCR] ")
                    append(ocrText)
                }
            }
            VisionAnalysisResult(
                descriptionBnEn = finalText,
                detectedText = ocrText,
                isPlaceholder = false,
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Vision timed out after fallback", e)
            VisionAnalysisResult(
                descriptionBnEn = "ছবি বিশ্লেষণে সময় বেশি লেগেছে, রানা ভাই।" +
                    if (ocrText.isNotBlank()) "\n[OCR] $ocrText" else "",
                detectedText = ocrText,
                isPlaceholder = false,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini vision call failed", e)
            VisionAnalysisResult(
                descriptionBnEn = "Gemini ভিশন ত্রুটি: ${e.localizedMessage ?: "error"}" +
                    if (ocrText.isNotBlank()) "\n[OCR] $ocrText" else "",
                detectedText = ocrText,
                isPlaceholder = false,
            )
        }
    }

    fun inspectActiveScreen(): VisionAnalysisResult {
        val text = accessibilityController.readVisibleScreenText()
        return if (text.isNotBlank()) {
            VisionAnalysisResult(
                descriptionBnEn = "স্ক্রিনে যা দেখা যাচ্ছে: $text",
                detectedText = text,
                isPlaceholder = false,
            )
        } else {
            VisionAnalysisResult(
                descriptionBnEn = "স্ক্রিন পড়তে AccessibilityService চালু থাকা প্রয়োজন।",
                detectedText = "",
                isPlaceholder = false,
            )
        }
    }

    private suspend fun recognizeLatinText(bitmap: Bitmap): String =
        suspendCancellableCoroutine { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            latinRecognizer.process(image)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.text.trim())
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume("")
                }
        }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryVisionModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary vision model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val transient = e is RequestTimeoutException || e is QuotaExceededException || (
                e is ServerException &&
                    "app check" !in e.message.orEmpty().lowercase() &&
                    !NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(e.message.orEmpty()) &&
                    (TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(e.message.orEmpty()) ||
                        TRANSIENT_PHRASES.any { it in e.message.orEmpty().lowercase() })
                )
            if (!transient) throw e
            Log.w(TAG, "Primary vision model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackVisionModel) }
    }
}
