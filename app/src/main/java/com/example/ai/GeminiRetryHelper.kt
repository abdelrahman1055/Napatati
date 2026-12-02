package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.i18n.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import kotlin.math.max
import kotlin.math.roundToInt

const val PRIMARY_GEMINI_MODEL = "gemini-3.5-flash-lite"
const val FALLBACK_GEMINI_MODEL = "gemini-3.8-flash"
const val PROXY_BASE_URL = "https://napatati-proxy.abdelrahman1055.workers.dev"
const val PER_ATTEMPT_TIMEOUT_MS = 25_000L
const val HEDGE_DELAY_MS = 7_000L
const val MAX_AI_IMAGE_DIMENSION_PX = 1024

enum class AiExecutionStage {
    PRIMARY_INITIAL,
    RETRYING_HIGH_DEMAND,
    FALLBACK_LIGHTER_MODEL
}

class UnreadableImageException : IllegalArgumentException()
class EmptyAiResponseException : IllegalStateException()
class MissingApiKeyException : IllegalStateException()
class GeminiHttpException(val statusCode: Int, message: String) : IOException(message)

object GeminiRetryHelper {

    private const val TAG = "GeminiDirectClient"

    // Random id per app process, used by the proxy for per-device rate limiting. Not a secret.
    private val deviceId: String = java.util.UUID.randomUUID().toString()

    private val highDemandKeywords = listOf(
        "503",
        "429",
        "high demand",
        "overloaded",
        "service unavailable",
        "unavailable",
        "resource exhausted",
        "resource_exhausted",
        "too many requests",
        "spikes in demand",
        "try again later",
        "model is overloaded",
        "rate limit",
        "capacity",
        "busy"
    )

    fun isHighDemandOrOverloadedError(error: Throwable): Boolean {
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 8) {
            if (current is GeminiHttpException && (current.statusCode == 503 || current.statusCode == 429)) {
                return true
            }
            val msg = current.message.orEmpty().lowercase()
            if (highDemandKeywords.any { keyword -> msg.contains(keyword) }) {
                return true
            }
            current = current.cause
            depth++
        }
        return false
    }

    /**
     * Fast path: lightest model first. If it is slow (no answer after [hedgeDelayMs]) or fails,
     * start the next attempt in parallel (second light attempt, then the heavier model) and
     * return whichever succeeds first. No long waits between retries.
     */
    suspend fun <T> executeWithRetryAndFallback(
        primaryModelName: String = PRIMARY_GEMINI_MODEL,
        fallbackModelName: String = FALLBACK_GEMINI_MODEL,
        hedgeDelayMs: Long = HEDGE_DELAY_MS,
        attemptTimeoutMs: Long = PER_ATTEMPT_TIMEOUT_MS,
        onStageChange: (stage: AiExecutionStage, retryAttempt: Int) -> Unit = { _, _ -> },
        block: suspend (modelName: String) -> T
    ): T = coroutineScope {
        val plan = listOf(primaryModelName, primaryModelName, fallbackModelName)
        val results = Channel<Result<T>>(Channel.UNLIMITED)
        val jobs = mutableListOf<Job>()
        var launched = 0
        var finished = 0
        var lastError: Throwable = EmptyAiResponseException()

        fun launchNext() {
            val index = launched
            launched++
            when (index) {
                0 -> onStageChange(AiExecutionStage.PRIMARY_INITIAL, 0)
                1 -> onStageChange(AiExecutionStage.RETRYING_HIGH_DEMAND, 1)
                else -> onStageChange(AiExecutionStage.FALLBACK_LIGHTER_MODEL, 0)
            }
            val model = plan[index]
            jobs += launch {
                val r = runCatching { withTimeout(attemptTimeoutMs) { block(model) } }
                results.send(r)
            }
        }

        launchNext()
        while (true) {
            val waitMs = if (launched < plan.size) hedgeDelayMs else Long.MAX_VALUE
            val r = withTimeoutOrNull(waitMs) { results.receive() }
            if (r == null) {
                // Slow, not failed: start the next attempt in parallel.
                if (launched < plan.size) launchNext()
                continue
            }
            finished++
            val value = r.getOrNull()
            if (r.isSuccess) {
                jobs.forEach { it.cancel() }
                return@coroutineScope value as T
            }
            val err = r.exceptionOrNull()!!
            if (err is MissingApiKeyException || err is UnreadableImageException) {
                jobs.forEach { it.cancel() }
                throw err
            }
            lastError = err
            if (launched < plan.size) {
                launchNext()
            } else if (finished >= launched) {
                throw lastError
            }
        }
        @Suppress("UNREACHABLE_CODE")
        throw lastError
    }

    private fun shouldTryFallbackModel(error: Throwable): Boolean {
        if (error is MissingApiKeyException || error is UnreadableImageException) return false
        if (isHighDemandOrOverloadedError(error)) return true
        if (error is GeminiHttpException && error.statusCode in listOf(404, 500, 502, 503, 504)) return true
        return false
    }

    fun calculateScaledDimensions(
        width: Int,
        height: Int,
        maxDimension: Int = MAX_AI_IMAGE_DIMENSION_PX
    ): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return maxDimension to maxDimension
        val longest = max(width, height)
        if (longest <= maxDimension) return width to height
        val scale = maxDimension.toFloat() / longest.toFloat()
        val targetW = (width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (height * scale).roundToInt().coerceAtLeast(1)
        return targetW to targetH
    }

    suspend fun encodeImageToBase64Jpeg(
        context: Context,
        uri: Uri,
        maxDimension: Int = MAX_AI_IMAGE_DIMENSION_PX
    ): String = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw UnreadableImageException()

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw UnreadableImageException()
        }

        var sampleSize = 1
        while (
            bounds.outWidth / sampleSize > maxDimension * 2 ||
            bounds.outHeight / sampleSize > maxDimension * 2
        ) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
            ?: throw UnreadableImageException()

        val (targetW, targetH) = calculateScaledDimensions(decoded.width, decoded.height, maxDimension)
        val scaledBitmap = if (decoded.width != targetW || decoded.height != targetH) {
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded && !decoded.isRecycled) {
                    decoded.recycle()
                }
            }
        } else {
            decoded
        }

        try {
            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 82, outputStream)
            Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
        } finally {
            if (!scaledBitmap.isRecycled) {
                scaledBitmap.recycle()
            }
        }
    }

    suspend fun generateJsonWithImage(
        modelName: String,
        prompt: String,
        imageBase64Jpeg: String,
        responseSchema: JSONObject
    ): String = withContext(Dispatchers.IO) {
        // The Gemini key is NOT in the app. Requests go to a Cloudflare Worker proxy that holds it.
        val endpoint = URL("$PROXY_BASE_URL/v1beta/models/$modelName:generateContent")

        val requestPayload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put(
                            "parts",
                            JSONArray()
                                .put(
                                    JSONObject().put(
                                        "inline_data",
                                        JSONObject().apply {
                                            put("mime_type", "image/jpeg")
                                            put("data", imageBase64Jpeg)
                                        }
                                    )
                                )
                                .put(
                                    JSONObject().put("text", prompt)
                                )
                        )
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("responseSchema", responseSchema)
                    put("temperature", 0.3)
                    if (modelName.contains("lite")) {
                        put("thinkingConfig", JSONObject().put("thinkingLevel", "minimal"))
                    }
                }
            )
        }

        val connection = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("X-Device-Id", deviceId)
        }

        try {
            connection.outputStream.use { os ->
                os.write(requestPayload.toString().toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val responseText = if (code in 200..299) {
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                val errBody = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    .orEmpty()
                val extractedMsg = runCatching {
                    JSONObject(errBody).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                throw GeminiHttpException(code, "HTTP $code: $extractedMsg")
            }

            val root = JSONObject(responseText)
            val candidates = root.optJSONArray("candidates")
                ?: throw EmptyAiResponseException()
            val firstCandidate = candidates.optJSONObject(0)
                ?: throw EmptyAiResponseException()
            val parts = firstCandidate.optJSONObject("content")?.optJSONArray("parts")
                ?: throw EmptyAiResponseException()
            val text = parts.optJSONObject(0)?.optString("text")?.trim()
            if (text.isNullOrBlank()) {
                throw EmptyAiResponseException()
            }
            text
        } finally {
            connection.disconnect()
        }
    }

    fun toLocalizedErrorMessage(strings: AppStrings, error: Throwable): String {
        if (hasCause<MissingApiKeyException>(error)) {
            return strings.aiErrorMissingKey
        }
        if (hasCause<UnreadableImageException>(error)) {
            return strings.aiErrorUnreadableImage
        }
        if (isHighDemandOrOverloadedError(error)) {
            return strings.aiErrorHighDemand
        }
        if (hasCause<TimeoutCancellationException>(error) ||
            hasCause<SocketTimeoutException>(error) ||
            containsMessageToken(error, "timed out", "timeout")
        ) {
            return strings.aiErrorTimeout
        }
        if (hasCause<UnknownHostException>(error) ||
            hasCause<ConnectException>(error) ||
            hasCause<NoRouteToHostException>(error) ||
            (hasCause<IOException>(error) && !hasCause<GeminiHttpException>(error)) ||
            containsMessageToken(
                error,
                "unable to resolve host",
                "failed to connect",
                "network",
                "internet",
                "offline",
                "connection"
            )
        ) {
            return strings.aiErrorNetwork
        }
        if (hasCause<JSONException>(error) || hasCause<EmptyAiResponseException>(error)) {
            return strings.aiErrorBadResponse
        }
        return strings.aiErrorGeneric
    }

    private inline fun <reified T : Throwable> hasCause(error: Throwable): Boolean {
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 8) {
            if (current is T) return true
            current = current.cause
            depth++
        }
        return false
    }

    private fun containsMessageToken(error: Throwable, vararg tokens: String): Boolean {
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 8) {
            val msg = current.message.orEmpty().lowercase()
            if (tokens.any { msg.contains(it) }) return true
            current = current.cause
            depth++
        }
        return false
    }
}


