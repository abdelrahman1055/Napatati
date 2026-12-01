package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

/**
 * Calls Gemini through Firebase AI with the lightest free-tier model first.
 * If a model is busy it retries after a short wait, then falls back to the next model.
 */
object AiModelFallback {
    private const val TAG = "AiModelFallback"

    // Lightest and fastest first, then heavier fallbacks.
    private val MODELS = listOf(
        "gemini-2.5-flash-lite",
        "gemini-2.5-flash",
        "gemini-3.8-flash"
    )
    private const val ATTEMPTS_PER_MODEL = 2
    private const val ATTEMPT_TIMEOUT_MS = 30_000L

    suspend fun generateText(
        schema: Schema,
        block: suspend (GenerativeModel) -> GenerateContentResponse
    ): String {
        var last: Exception? = null
        for (modelName in MODELS) {
            var attempt = 0
            while (attempt < ATTEMPTS_PER_MODEL) {
                attempt++
                try {
                    val model = Firebase.ai.generativeModel(
                        modelName = modelName,
                        generationConfig = generationConfig {
                            responseMimeType = "application/json"
                            responseSchema = schema
                        }
                    )
                    val response = withTimeout(ATTEMPT_TIMEOUT_MS) { block(model) }
                    val text = response.text
                    if (!text.isNullOrBlank()) return text
                    last = IllegalStateException("empty response")
                    break
                } catch (e: TimeoutCancellationException) {
                    Log.w(TAG, "$modelName timed out", e)
                    last = e
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "$modelName failed (attempt $attempt)", e)
                    last = e
                    if (isBusy(e) && attempt < ATTEMPTS_PER_MODEL) {
                        delay(2_500L * attempt)
                        continue
                    }
                    break
                }
            }
        }
        throw last ?: IllegalStateException("no model available")
    }

    private fun isBusy(e: Throwable): Boolean {
        val m = (e.javaClass.simpleName + " " + (e.message ?: "")).lowercase()
        return listOf(
            "overload", "unavailable", "503", "429", "quota", "busy",
            "high demand", "exhaust", "rate", "resource", "500", "internal"
        ).any { m.contains(it) }
    }
}

/** Clear Arabic message for the user instead of a raw error. */
fun friendlyAiError(e: Throwable): String {
    val m = (e.javaClass.simpleName + " " + (e.message ?: "")).lowercase()
    return when {
        listOf("overload", "unavailable", "503", "429", "quota", "busy", "high demand", "exhaust", "rate")
            .any { m.contains(it) } ->
            "الخادم مزدحم دلوقتي، وجرّبنا أكتر من نموذج تلقائياً. استنى دقيقة وجرّب تاني. الاستخدام المجاني ليه حد، وممكن يزحم في أوقات الذروة."
        m.contains("timeout") || m.contains("deadline") || m.contains("timed out") ->
            "الطلب أخد وقت أطول من اللازم. اتأكد إن الإنترنت كويس وجرّب تاني."
        m.contains("unknownhost") || m.contains("unable to resolve") || m.contains("network") || m.contains("connect") ->
            "مفيش اتصال بالإنترنت. اتأكد من الشبكة وجرّب تاني."
        else -> "حصل خطأ غير متوقع أثناء التحليل. جرّب تاني بعد شوية."
    }
}
