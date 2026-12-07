package com.example.ai

import com.example.data.PlantTipsCatalog
import com.example.data.Season
import com.example.data.WeatherCondition
import com.example.i18n.AppLanguage
import java.security.MessageDigest

/**
 * Deterministic cache key construction, TTL enforcement, and completeness rules
 * for AI plant identification and disease diagnosis.
 */
object AiCachePolicy {
    const val PROMPT_SCHEMA_VERSION = 2
    const val DIAGNOSIS_TTL_MS: Long = 3L * 24L * 60L * 60L * 1000L // 3 days
    const val IDENTIFY_TTL_MS: Long = 14L * 24L * 60L * 60L * 1000L // 14 days
    const val MAX_CACHE_ENTRIES: Int = 60
    private const val MAX_FUTURE_SKEW_MS: Long = 60_000L

    fun buildCacheKey(
        analysisType: String,
        imageSha256: String,
        season: Season,
        weather: WeatherCondition,
        language: AppLanguage,
        plantContext: String = "",
        schemaVersion: Int = PROMPT_SCHEMA_VERSION
    ): String {
        val normContext = PlantTipsCatalog.normalizeArabic(plantContext).ifBlank { "none" }
        val raw = buildString {
            append(analysisType.trim().lowercase())
            append("|v").append(schemaVersion)
            append("|").append(imageSha256.trim().lowercase())
            append("|").append(season.name)
            append("|").append(weather.name)
            append("|").append(language.code)
            append("|").append(normContext)
        }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "${analysisType.trim().lowercase()}_v${schemaVersion}_$digest"
    }

    fun isEntryExpired(
        createdAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        ttlMs: Long
    ): Boolean {
        if (createdAtMillis <= 0L) return true
        if (createdAtMillis > nowMillis + MAX_FUTURE_SKEW_MS) return true
        return (nowMillis - createdAtMillis) > ttlMs
    }

    fun isValidDiagnosisForCache(result: PlantDiagnosisResult): Boolean {
        return result.isPlantVisible &&
            !result.isImageBlurryOrUnclear &&
            result.issueTitle.isNotBlank() &&
            result.probableCause.isNotBlank() &&
            result.treatmentSteps.isNotEmpty()
    }

    fun isValidIdentificationForCache(result: PlantIdentificationResult): Boolean {
        return result.isPlant &&
            result.arabicName.isNotBlank() &&
            result.wateringIntervalDays > 0
    }
}
