package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.ClimateSettings
import com.example.data.PlantTipsCatalog
import com.example.data.WeatherSeasonAdvisor
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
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

    private val plantSchema = Schema.obj(
        properties = mapOf(
            "isPlant" to Schema.boolean(
                description = "True if the image clearly depicts a plant, flower, herb, tree, or succulent; false otherwise."
            ),
            "arabicName" to Schema.string(
                description = "Common name of the plant in Arabic (e.g., نعناع، بوتس، ريحان، مونستيرا، صبار ألوفيرا)."
            ),
            "englishName" to Schema.string(
                description = "Common and/or scientific name of the plant in English (e.g., Sweet Basil - Ocimum basilicum)."
            ),
            "wateringMethod" to Schema.string(
                description = "Detailed practical watering method in Arabic including signs of when to water and current season considerations."
            ),
            "wateringIntervalDays" to Schema.integer(
                description = "Recommended average interval between waterings in days as a positive integer (minimum 1), adjusted for the current season and weather."
            ),
            "sunExposure" to Schema.string(
                description = "Required sunlight/light exposure in Arabic (e.g., شمس مباشرة، إضاءة ساطعة غير مباشرة)."
            ),
            "soilType" to Schema.string(
                description = "Recommended soil mix and drainage requirements in Arabic."
            ),
            "fertilizingInfo" to Schema.string(
                description = "Fertilizer type, method, and seasonal advice in Arabic."
            ),
            "fertilizingIntervalDays" to Schema.integer(
                description = "Recommended interval between fertilizations in days as a positive integer (minimum 7)."
            ),
            "temperatureRange" to Schema.string(
                description = "Ideal temperature range in Arabic with Celsius degrees (e.g., 18° - 26° مئوية)."
            ),
            "seasonalAdvice" to Schema.string(
                description = "Specific care advice in Arabic tailored to the active season (summer/winter/spring/autumn) and current weather condition."
            ),
            "tipsAndCommonProblems" to Schema.array(
                items = Schema.string(),
                description = "List of 3 to 5 practical care tips and common problems (pests, yellowing leaves, overwatering) in Arabic."
            )
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = plantSchema
            }
        )
    }

    suspend fun identifyPlant(
        imageUri: Uri,
        climate: ClimateSettings
    ): PlantIdentificationResult {
        val bitmap = decodeScaledBitmap(imageUri)
            ?: throw IllegalArgumentException("تعذر قراءة الصورة المختارة.")

        val activeSeason = climate.activeSeason
        val activeWeather = climate.weatherCondition

        return try {
            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        image(bitmap)
                        text(
                            "أنت خبير نباتات وبستنة. حلل هذه الصورة بدقة وأجب باللغة العربية الواضحة " +
                                "(مع الاسم الإنجليزي في حقل englishName).\n" +
                                "معلومات المناخ الحالية: الفصل الحالي هو (${activeSeason.arabicName}) وحالة الجو (${activeWeather.arabicName}).\n" +
                                "راعِ الفصل وحالة الجو في تحديد طريقة الري ومعدل الأيام (wateringIntervalDays) والتسميد (fertilizingIntervalDays) واكتب توصية مخصصة في حقل seasonalAdvice.\n" +
                                "كقيم مرجعية في الجو المعتدل: النعناع كل 2 يوم للسقي و21 يوم للتسميد، والبوتس كل 5 أيام للسقي و30 يوم للتسميد (وعدّلها إذا كان الفصل شتاءً أو صيفاً حاراً حسب حاجة النبتة).\n" +
                                "إذا كانت الصورة لا تحتوي على نبتة واضحة فاجعل isPlant = false."
                        )
                    }
                )
            }
            val jsonText = response.text
                ?: throw IllegalStateException("لم يُرجع النموذج أي نتيجة.")
            val parsed = parseResult(jsonText)
            alignKnownDefaultsIfApplicable(parsed, climate)
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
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

    private suspend fun decodeScaledBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

            val maxDimension = 1024
            var sampleSize = 1
            while (
                bounds.outWidth / sampleSize > maxDimension ||
                bounds.outHeight / sampleSize > maxDimension
            ) {
                sampleSize *= 2
            }

            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        }.getOrNull()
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
