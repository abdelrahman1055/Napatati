package com.example.ai

/**
 * Central AI model and image configuration.
 *
 * Models are ordered from lightest / highest free-tier quota to strongest.
 * Each analysis executes at most ONE attempt on the first model and falls back
 * ONCE to the next model on error or timeout (> 25s). Never retry the same model.
 */
object GeminiModelConfig {
    val MODEL_FALLBACK_ORDER: List<String> = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.8-flash"
    )

    const val PER_MODEL_TIMEOUT_MS: Long = 25_000L
    const val MAX_IMAGE_DIMENSION_PX: Int = 1024
    const val JPEG_QUALITY: Int = 80
    const val MAX_UPLOAD_IMAGE_BYTES: Int = 500 * 1024
    const val THUMBNAIL_MAX_DIMENSION_PX: Int = 256
}
