package com.example.ai

import android.content.Context
import android.net.Uri
import com.example.data.ClimateSettings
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
    val tipsAndCommonProblems: List<String>
)

class PlantIdentifierService(private val context: Context) {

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
        val imageBase64 = GeminiRetryHelper.encodeImageToBase64Jpeg(context, imageUri)
        val activeSeason = climate.activeSeason
        val activeWeather = climate.weatherCondition
        val schema = buildPlantSchema()

        val prompt = """
            أنت خبير نباتات وبستنة. حلل صورة النبتة بدقة.
            يجب أن تكون جميع الحقول النصية (arabicName, wateringMethod, sunExposure, soilType, fertilizingInfo, temperatureRange, seasonalAdvice, tipsAndCommonProblems) مكتوبة ${language.geminiInstruction}.
            وفي حقل englishName اكتب الاسم الإنجليزي أو العلمي للنبتة.
            معلومات المناخ الحالية: الفصل هو (${activeSeason.arabicName}) وحالة الجو (${activeWeather.arabicName}).
            راعِ الفصل وحالة الجو في تحديد طريقة الري ومعدل الأيام (wateringIntervalDays) والتسميد الاختياري (fertilizingIntervalDays) واكتب نصيحة موسمية في seasonalAdvice.
            قيم مرجعية في الجو المعتدل: النعناع كل 2 يوم للسقي و21 للتسميد، والبوتس كل 5 أيام للسقي و30 للتسميد.
            إذا لم تكن الصورة لنبتة واضحة فاجعل isPlant = false.
        """.trimIndent()

        val jsonText = GeminiRetryHelper.executeWithRetryAndFallback(
            onStageChange = onStageChange
        ) { modelName ->
            GeminiRetryHelper.generateJsonWithImage(
                modelName = modelName,
                prompt = prompt,
                imageBase64Jpeg = imageBase64,
                responseSchema = schema
            )
        }

        val parsed = parseResult(jsonText)
        return alignKnownDefaultsIfApplicable(parsed, climate)
    }

    private fun alignKnownDefaultsIfApplicable(
        result: PlantIdentificationResult,
        climate: ClimateSettings
    ): PlantIdentificationResult {
        if (!result.isPlant) return result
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

    private fun parseResult(jsonString: String): PlantIdentificationResult {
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
            tipsAndCommonProblems = tips
        )
    }
}
