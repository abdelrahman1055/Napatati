package com.example.ai

import android.content.Context
import android.net.Uri
import com.example.data.AiAnalysisCacheDao
import com.example.data.AiAnalysisCacheEntity
import com.example.data.ClimateSettings
import com.example.i18n.AppLanguage
import org.json.JSONArray
import org.json.JSONObject

data class PlantDiagnosisResult(
    val isPlantVisible: Boolean,
    val issueTitle: String,
    val severityLevel: String,
    val probableCause: String,
    val treatmentSteps: List<String>,
    val preventionTip: String,
    val fromCache: Boolean = false
)

class PlantDiseaseService(
    private val context: Context,
    private val cacheDao: AiAnalysisCacheDao? = null
) {

    private fun buildDiagnosisSchema(): JSONObject = JSONObject().apply {
        put("type", "OBJECT")
        put(
            "properties",
            JSONObject().apply {
                put("isPlantVisible", JSONObject().put("type", "BOOLEAN"))
                put("issueTitle", JSONObject().put("type", "STRING"))
                put("severityLevel", JSONObject().put("type", "STRING"))
                put("probableCause", JSONObject().put("type", "STRING"))
                put(
                    "treatmentSteps",
                    JSONObject().apply {
                        put("type", "ARRAY")
                        put("items", JSONObject().put("type", "STRING"))
                    }
                )
                put("preventionTip", JSONObject().put("type", "STRING"))
            }
        )
        put(
            "required",
            JSONArray(
                listOf(
                    "isPlantVisible",
                    "issueTitle",
                    "severityLevel",
                    "probableCause",
                    "treatmentSteps",
                    "preventionTip"
                )
            )
        )
    }

    suspend fun diagnosePlant(
        imageUri: Uri,
        climate: ClimateSettings,
        language: AppLanguage = AppLanguage.EGYPTIAN_ARABIC,
        onStageChange: (AiExecutionStage, Int) -> Unit = { _, _ -> }
    ): PlantDiagnosisResult {
        val encoded = GeminiRetryHelper.encodeImageWithHash(context, imageUri)
        val cacheKey = "diagnose_${encoded.sha256}_${language.code}"

        // Check SHA-256 local Room cache first (0 API calls)
        val cached = cacheDao?.getByKey(cacheKey)
        if (cached != null) {
            val parsedCached = runCatching { parseDiagnosis(cached.jsonPayload, fromCache = true) }.getOrNull()
            if (parsedCached != null) {
                return parsedCached
            }
        }

        val season = climate.activeSeason
        val weather = climate.weatherCondition
        val schema = buildDiagnosisSchema()

        val prompt = """
            أنت مهندس زراعي خبير في أمراض النباتات المنزلية. افحص هذه الصورة بعناية
            (مثل اصفرار الأوراق، البقع البنية أو السوداء، الذبول، الحشرات مثل المن أو البق الدقيقي، أو الفطريات).
            الفصل الحالي: (${season.arabicName}) وحالة الجو: (${weather.arabicName}).
            قدّم التشخيص التقريبي وجميع الحقول النصية ${language.geminiInstruction}.
            في حقل severityLevel اختر كلمة قصيرة مناسبة باللغة المطلوبة.
            اكتب 3 إلى 5 خطوات علاجية عملية واضحة في treatmentSteps.
            إذا لم تكن هناك نبتة واضحة في الصورة اجعل isPlantVisible = false.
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

        val result = parseDiagnosis(jsonText, fromCache = false)
        if (result.isPlantVisible) {
            cacheDao?.upsert(
                AiAnalysisCacheEntity(
                    cacheKey = cacheKey,
                    analysisType = "diagnose",
                    imageHash = encoded.sha256,
                    languageCode = language.code,
                    jsonPayload = jsonText
                )
            )
        }
        return result
    }

    private fun parseDiagnosis(jsonString: String, fromCache: Boolean): PlantDiagnosisResult {
        val json = JSONObject(jsonString)
        val stepsArray = json.optJSONArray("treatmentSteps")
        val steps = buildList {
            if (stepsArray != null) {
                for (i in 0 until stepsArray.length()) {
                    val step = stepsArray.optString(i).trim()
                    if (step.isNotEmpty()) add(step)
                }
            }
        }
        return PlantDiagnosisResult(
            isPlantVisible = json.optBoolean("isPlantVisible", true),
            issueTitle = json.optString("issueTitle", "").trim(),
            severityLevel = json.optString("severityLevel", "").trim(),
            probableCause = json.optString("probableCause", "").trim(),
            treatmentSteps = steps,
            preventionTip = json.optString("preventionTip", "").trim(),
            fromCache = fromCache
        )
    }
}
