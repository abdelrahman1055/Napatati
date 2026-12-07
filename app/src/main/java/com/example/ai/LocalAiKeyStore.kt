package com.example.ai

import android.content.Context
import com.example.BuildConfig

enum class AiKeySource {
    NONE,
    PERSONAL_LOCAL,
    BUILD_SECRETS
}

/**
 * Stores an optional personal Gemini API key locally in private app preferences
 * so offline features never depend on it, and cloud backup rules exclude this file.
 *
 * Security note: Any key bundled into an APK via BuildConfig or stored locally on
 * device can be inspected on a compromised device or via APK decompilation; this
 * configuration is intended only for personal/development usage without paid backends.
 */
object LocalAiKeyStore {
    private const val PREFS_NAME = "nabatati_ai_local_key"
    private const val KEY_API = "personal_gemini_api_key"
    private const val PLACEHOLDER_KEY = "MY_GEMINI_API_KEY"

    fun sanitizeCandidateKey(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank() || trimmed == PLACEHOLDER_KEY) return null
        return trimmed
    }

    fun resolveEffectiveApiKey(buildConfigKey: String, localKey: String?): String? {
        return sanitizeCandidateKey(localKey) ?: sanitizeCandidateKey(buildConfigKey)
    }

    fun getLocalApiKey(context: Context): String? {
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            sanitizeCandidateKey(prefs.getString(KEY_API, null))
        }.getOrNull()
    }

    fun setLocalApiKey(context: Context, rawKey: String) {
        val cleaned = sanitizeCandidateKey(rawKey)
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().apply {
                if (cleaned == null) remove(KEY_API) else putString(KEY_API, cleaned)
            }.apply()
        }
    }

    fun clearLocalApiKey(context: Context) {
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().remove(KEY_API).apply()
        }
    }

    fun getEffectiveApiKey(context: Context?): String? {
        val local = context?.let { getLocalApiKey(it) }
        return resolveEffectiveApiKey(BuildConfig.GEMINI_API_KEY, local)
    }

    fun getKeySource(context: Context): AiKeySource {
        if (getLocalApiKey(context) != null) return AiKeySource.PERSONAL_LOCAL
        if (sanitizeCandidateKey(BuildConfig.GEMINI_API_KEY) != null) return AiKeySource.BUILD_SECRETS
        return AiKeySource.NONE
    }

    fun isAiConfigured(context: Context): Boolean = getKeySource(context) != AiKeySource.NONE
}
