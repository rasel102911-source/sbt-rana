package com.example.vision

/**
 * Phase 1 contract for Riya's Vision pipeline (CameraX capture + multimodal Q&A/OCR).
 * Full CameraX pipeline and screen understanding land in Phase 4.
 */
data class VisionAnalysisResult(
    val descriptionBnEn: String,
    val detectedText: String = "",
    val isPlaceholder: Boolean = false,
)

interface VisionAnalyzer {
    suspend fun describeScene(jpegBytes: ByteArray, question: String): VisionAnalysisResult
}
