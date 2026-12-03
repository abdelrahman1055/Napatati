package com.example.ai

import android.content.Context
import android.net.Uri
import com.example.data.AiAnalysisCacheDao
import com.example.data.AiAnalysisCacheEntity
import com.example.data.ClimateSettings
import com.example.data.PlantLibraryRepository
import com.example.data.PlantTipsCatalog
import com.example.data.WeatherSeasonAdvisor
import com.example.i18n.AppLanguage
import org.json.JSONArray
import org.json.JSONObject

data class PlantIdentificationResult(
    val isPlant: Boolean,
    val arabicName: String,
    val englishName: String,
    val wateringMethod: String,
    val wateringIntervalDays: Int,
    val sunExposure: String,
    val soilType: String,
    val fertilizingInfo: String,
    val fertilizingIntervalDays: Int,
    val temperatureRange: String,
    val seasonalAdvice: String,
    val tipsAndCommonProblems: List<String>,
    val fromCache: Boolean = false,
    val fromOfflineLibrary: Boolean = false,
    val matchedLibraryPlantId: String? = null
)

class PlantIdentifierService(
    private val context: Context,
    private val libraryRepository: PlantLibraryRepository? = null,
    private val cacheDao: AiAnalysisCacheDao? = null
) {

    private fun buildPlantSchema(): JSONObject = JSONObject().apply {
        put("type", "OBJECT")
        put(
            "properties",
            JSONObject().apply {
                put("isPlant", JSONObject().put("type", "BOOLEAN"))
                put("arabicName", JSONObject().put("type", "STRING"))
                put("englishName", JSONObject().put("type", "STRING"))
                put("wateringMethod", JSONObject().put("type", "STRING"))
                put("wateringIntervalDays", JSONObject().put("type", "INTEGER"))
                put("sunExposure", JSONObject().put("type", "STRING"))
                put("soilType", JSONObject().put("type", "STRING"))
                put("fertilizingInfo", JSONObject().put("type", "STRING"))
                put("fertilizingIntervalDays", JSONObject().put("type", "INTEGER"))
                put("temperatureRange", JSONObject().put("type", "STRING"))
                put("seasonalAdvice", JSONObject().put("type", "STRING"))
                put(
                    "tipsAndCommonProblems",
                    JSONObject().apply {
                        put("type", "ARRAY")
                        put("items", JSONObject().put("type", "STRING"))
                    }
                )
            }
        )
        put(
            "required",
            JSONArray(
                listOf(
                    "isPlant",
                    "arabicName",
                    "englishName",
                    "wateringMethod",
                    "wateringIntervalDays",
                    "sunExposure",
                    "soilType",
                    "fertilizingInfo",
                    "fertilizingIntervalDays",
                    "temperatureRange",
                    "seasonalAdvice",
                    "tipsAndCommonProblems"
                )
            )
        )
    }

    suspend fun identifyPlant(
        imageUri: Uri,
        climate: ClimateSettings,
        language: AppLanguage = AppLanguage.EGYPTIAN_ARABIC,
        onStageChange: (AiExecutionStage, Int) -> Unit = { _, _ -> }
    ): PlantIdentificationResult {
        val encoded = GeminiRetryHelper.encodeImageWithHash(context, imageUri)
        val cacheKey = "identify_${encoded.sha256}_${language.code}"

        // 1. Check SHA-256 local Room cache first (0 API calls)
        val cached = cacheDao?.getByKey(cacheKey)
        if (cached != null) {
            val parsedCached = runCatching { parseResult(cached.jsonPayload, fromCache = true) }.getOrNull()
            if (parsedCached != null) {
                return enrichFromOfflineLibrary(parsedCached, climate, language)
            }
        }

        // 2. Call Gemini once on lightest model -> single fallback on stronger model
        val activeSeason = climate.activeSeason
        val activeWeather = climate.weatherCondition
        val schema = buildPlantSchema()

        val prompt = """
            أنت خبير نباتات وبستنة. حلل صورة النبتة بدقة واختصار.
            يجب أن تكون جميع الحقول النصية مكتوبة ${language.geminiInstruction}.
            وفي حقل englishName اكتب الاسم الإنجليزي والعلمي للنبتة.
            الفصل الحالي: (${activeSeason.arabicName}) وحالة الجو (${activeWeather.arabicName}).
            إذا لم تكن الصورة لنبتة واضحة فاجعل isPlant = false.
        """.trimIndent()

        val jsonText = GeminiRetryHelper.executeWithSingleFallback(
            onStageChange = onStageChange
        ) { modelName ->
            GeminiRetryHelper.generateJsonWithImage(
                modelName = modelName,
                prompt = prompt,
                imageBase64Jpeg = encoded.base64Jpeg,
                responseSchema = schema
            )
        }

        val parsed = parseResult(jsonText, fromCache = false)
        if (parsed.isPlant) {
            cacheDao?.upsert(
                AiAnalysisCacheEntity(
                    cacheKey = cacheKey,
                    analysisType = "identify",
                    imageHash = encoded.sha256,
                    languageCode = language.code,
                    jsonPayload = jsonText
                )
            )
        }

        return enrichFromOfflineLibrary(parsed, climate, language)
    }

    /**
     * Immediately populates detailed care instructions from the 150-plant offline library
     * whenever the recognized plant matches an offline entry—with zero additional API calls.
     */
    private suspend fun enrichFromOfflineLibrary(
        result: PlantIdentificationResult,
        climate: ClimateSettings,
        language: AppLanguage
    ): PlantIdentificationResult {
        if (!result.isPlant) return result

        val libMatch = libraryRepository?.findBestMatch(
            arabicName = result.arabicName,
            englishName = result.englishName,
            scientificName = result.englishName
        )

        if (libMatch != null) {
            val seasonBaseWater = libMatch.wateringDays.forSeason(climate.activeSeason)
            val adjustedWater = WeatherSeasonAdvisor.adjustedWateringDays(
                baseDays = seasonBaseWater,
                season = climate.activeSeason,
                weather = climate.weatherCondition,
                autoAdjust = climate.autoAdjustSchedule
            )
            val adjustedFert = WeatherSeasonAdvisor.adjustedFertilizingDays(
                baseDays = libMatch.fertilizingDays,
                season = climate.activeSeason,
                autoAdjust = climate.autoAdjustSchedule
            )
            return result.copy(
                arabicName = libMatch.name.get(language),
                englishName = "${libMatch.name.en} (${libMatch.scientificName})",
                wateringMethod = libMatch.wateringGuide.get(language),
                wateringIntervalDays = adjustedWater,
                sunExposure = libMatch.sunGuide.get(language),
                soilType = libMatch.soil.get(language),
                fertilizingInfo = libMatch.fertilizing.get(language),
                fertilizingIntervalDays = adjustedFert,
                seasonalAdvice = "${libMatch.bestPlantingTime.get(language)} — ${libMatch.quickTip.get(language)}",
                tipsAndCommonProblems = listOf(
                    libMatch.pruning.get(language),
                    libMatch.pestsAndTreatment.get(language),
                    libMatch.quickTip.get(language)
                ).filter { it.isNotBlank() },
                fromOfflineLibrary = true,
                matchedLibraryPlantId = libMatch.id
            )
        }

        // Fallback to quick PlantTipsCatalog alignment if not in main library
        val catalogMatch = PlantTipsCatalog.findBestMatch(
            "${result.arabicName} ${result.englishName}",
            PlantTipsCatalog.defaultTips
        ) ?: return result

        val adjustedWater = WeatherSeasonAdvisor.adjustedWateringDays(
            baseDays = catalogMatch.suggestedWateringDays,
            season = climate.activeSeason,
            weather = climate.weatherCondition,
            autoAdjust = climate.autoAdjustSchedule
        )
        val adjustedFertilize = WeatherSeasonAdvisor.adjustedFertilizingDays(
            baseDays = catalogMatch.suggestedFertilizingDays,
            season = climate.activeSeason,
            autoAdjust = climate.autoAdjustSchedule
        )
        return result.copy(
            wateringIntervalDays = adjustedWater,
            fertilizingIntervalDays = adjustedFertilize
        )
    }

    private fun parseResult(jsonString: String, fromCache: Boolean): PlantIdentificationResult {
        val json = JSONObject(jsonString)
        val tipsArray = json.optJSONArray("tipsAndCommonProblems")
        val tips = buildList {
            if (tipsArray != null) {
                for (i in 0 until tipsArray.length()) {
                    val item = tipsArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }
        return PlantIdentificationResult(
            isPlant = json.optBoolean("isPlant", true),
            arabicName = json.optString("arabicName", "").trim(),
            englishName = json.optString("englishName", "").trim(),
            wateringMethod = json.optString("wateringMethod", "").trim(),
            wateringIntervalDays = json.optInt("wateringIntervalDays", 3).coerceIn(1, 365),
            sunExposure = json.optString("sunExposure", "").trim(),
            soilType = json.optString("soilType", "").trim(),
            fertilizingInfo = json.optString("fertilizingInfo", "").trim(),
            fertilizingIntervalDays = json.optInt("fertilizingIntervalDays", 14).coerceIn(1, 365),
            temperatureRange = json.optString("temperatureRange", "").trim(),
            seasonalAdvice = json.optString("seasonalAdvice", "").trim(),
            tipsAndCommonProblems = tips,
            fromCache = fromCache
        )
    }
}
