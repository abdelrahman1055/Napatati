package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.i18n.AppStrings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt

enum class AiExecutionStage {
    TRYING_LIGHT_MODEL,
    FALLBACK_STRONGER_MODEL
}

data class EncodedImageData(
    val base64Jpeg: String,
    val sha256: String
)

class UnreadableImageException : IllegalArgumentException()
class EmptyAiResponseException : IllegalStateException()
class MissingApiKeyException : IllegalStateException()
class GeminiHttpException(val statusCode: Int, message: String) : IOException(message)

object GeminiRetryHelper {

    private const val TAG = "GeminiDirectClient"
    // The Gemini key is NOT in the app. Requests go to a Cloudflare Worker proxy that holds it.
    private const val PROXY_BASE_URL = "https://napatati-proxy.abdelrahman1055.workers.dev"
    // Random id per app process, used by the proxy for per-device rate limiting. Not a secret.
    private val deviceId: String = java.util.UUID.randomUUID().toString()
    private val requestMutex = Mutex()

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
     * Executes [block] sequentially over [modelOrder] (lightest to strongest).
     * Guarantees:
     * - No parallel duplicate calls (serialized via [requestMutex]).
     * - Never retries the same model.
     * - At most ONE attempt on the first model (timeout [perModelTimeoutMs]), and if it fails
     *   or times out, falls back ONCE to the second model.
     */
    suspend fun <T> executeWithSingleFallback(
        modelOrder: List<String> = GeminiModelConfig.MODEL_FALLBACK_ORDER,
        perModelTimeoutMs: Long = GeminiModelConfig.PER_MODEL_TIMEOUT_MS,
        onStageChange: (stage: AiExecutionStage, attemptIndex: Int) -> Unit = { _, _ -> },
        block: suspend (modelName: String) -> T
    ): T = requestMutex.withLock {
        require(modelOrder.isNotEmpty()) { "MODEL_FALLBACK_ORDER must not be empty" }

        var lastError: Throwable? = null
        for (index in modelOrder.indices) {
            val modelName = modelOrder[index]
            val stage = if (index == 0) {
                AiExecutionStage.TRYING_LIGHT_MODEL
            } else {
                AiExecutionStage.FALLBACK_STRONGER_MODEL
            }
            onStageChange(stage, index)

            try {
                return@withLock withTimeout(perModelTimeoutMs) {
                    block(modelName)
                }
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                lastError = e
                runCatching { Log.w(TAG, "Model $modelName timed out after ${perModelTimeoutMs}ms") }
            } catch (e: Throwable) {
                if (e is MissingApiKeyException || e is UnreadableImageException) {
                    throw e
                }
                lastError = e
                runCatching { Log.w(TAG, "Model $modelName failed: ${e.message}") }
            }
        }

        throw (lastError ?: EmptyAiResponseException())
    }

    fun calculateScaledDimensions(
        width: Int,
        height: Int,
        maxDimension: Int = GeminiModelConfig.MAX_IMAGE_DIMENSION_PX
    ): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return maxDimension to maxDimension
        val longest = max(width, height)
        if (longest <= maxDimension) return width to height
        val scale = maxDimension.toFloat() / longest.toFloat()
        val targetW = (width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (height * scale).roundToInt().coerceAtLeast(1)
        return targetW to targetH
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun compressionLadder(
        initialMaxDim: Int = GeminiModelConfig.MAX_IMAGE_DIMENSION_PX,
        initialQuality: Int = GeminiModelConfig.JPEG_QUALITY
    ): List<Pair<Int, Int>> = listOf(
        initialMaxDim to initialQuality,
        initialMaxDim to 70,
        initialMaxDim to 60,
        initialMaxDim to 50,
        initialMaxDim to 40,
        768 to 65,
        768 to 50,
        512 to 60,
        512 to 45
    )

    fun compressBitmapUnderMaxBytes(
        source: Bitmap,
        maxBytes: Int = GeminiModelConfig.MAX_UPLOAD_IMAGE_BYTES,
        initialMaxDim: Int = GeminiModelConfig.MAX_IMAGE_DIMENSION_PX,
        initialQuality: Int = GeminiModelConfig.JPEG_QUALITY
    ): ByteArray {
        var smallestBytes: ByteArray? = null
        for ((targetMaxDim, quality) in compressionLadder(initialMaxDim, initialQuality)) {
            val (targetW, targetH) = calculateScaledDimensions(source.width, source.height, targetMaxDim)
            val candidate = if (source.width != targetW || source.height != targetH) {
                Bitmap.createScaledBitmap(source, targetW, targetH, true)
            } else {
                source
            }
            val output = ByteArrayOutputStream()
            candidate.compress(Bitmap.CompressFormat.JPEG, quality, output)
            if (candidate !== source && !candidate.isRecycled) {
                candidate.recycle()
            }
            val bytes = output.toByteArray()
            if (smallestBytes == null || bytes.size < smallestBytes.size) {
                smallestBytes = bytes
            }
            if (bytes.size < maxBytes) {
                return bytes
            }
        }
        return smallestBytes ?: ByteArray(0)
    }

    suspend fun encodeImageWithHash(
        context: Context,
        uri: Uri,
        maxDimension: Int = GeminiModelConfig.MAX_IMAGE_DIMENSION_PX
    ): EncodedImageData = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw UnreadableImageException()

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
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
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
            ?: throw UnreadableImageException()

        try {
            val compressedBytes = compressBitmapUnderMaxBytes(
                source = decoded,
                maxBytes = GeminiModelConfig.MAX_UPLOAD_IMAGE_BYTES,
                initialMaxDim = maxDimension,
                initialQuality = GeminiModelConfig.JPEG_QUALITY
            )
            EncodedImageData(
                base64Jpeg = Base64.encodeToString(compressedBytes, Base64.NO_WRAP),
                sha256 = sha256Hex(compressedBytes)
            )
        } finally {
            if (!decoded.isRecycled) {
                decoded.recycle()
            }
        }
    }

    suspend fun generateJsonWithImage(
        modelName: String,
        prompt: String,
        imageBase64Jpeg: String,
        responseSchema: JSONObject
    ): String = withContext(Dispatchers.IO) {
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
                                .put(JSONObject().put("text", prompt))
                        )
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("responseSchema", responseSchema)
                    put("temperature", 0.25)
                    if (modelName.contains("lite")) {
                        put("thinkingConfig", JSONObject().put("thinkingLevel", "minimal"))
                    }
                }
            )
        }

        val connection = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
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
