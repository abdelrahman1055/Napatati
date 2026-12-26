package com.example.ai

import android.content.Context
import android.net.Uri
import com.example.data.AiAnalysisCacheDao
import com.example.data.AiAnalysisCacheEntity
import com.example.data.ClimateSettings
import com.example.i18n.AppLanguage
import org.json.JSONArray
import org.json.JSONObject

data class PossibleCauseItem(
    val cause: String,
    val likelihoodPercent: Int,
    val reason: String
)

data class PlantDiagnosisResult(
    val isPlantVisible: Boolean,
    val issueTitle: String,
    val severityLevel: String,
    val probableCause: String,
    val treatmentSteps: List<String>,
    val preventionTip: String,
    val fromCache: Boolean = false,
    val confidenceLevel: String = "",
    val possibleCauses: List<PossibleCauseItem> = emptyList(),
    val safetyPrecaution: String = "",
    val isImageBlurryOrUnclear: Boolean = false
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
                put("isImageBlurryOrUnclear", JSONObject().put("type", "BOOLEAN"))
                put("issueTitle", JSONObject().put("type", "STRING"))
                put("severityLevel", JSONObject().put("type", "STRING"))
                put("confidenceLevel", JSONObject().put("type", "STRING"))
                put("probableCause", JSONObject().put("type", "STRING"))
                put(
                    "possibleCauses",
                    JSONObject().apply {
                        put("type", "ARRAY")
                        put(
                            "items",
                            JSONObject().apply {
                                put("type", "OBJECT")
                                put(
                                    "properties",
                                    JSONObject().apply {
                                        put("cause", JSONObject().put("type", "STRING"))
                                        put("likelihoodPercent", JSONObject().put("type", "INTEGER"))
                                        put("reason", JSONObject().put("type", "STRING"))
                                    }
                                )
                                put("required", JSONArray(listOf("cause", "likelihoodPercent", "reason")))
                            }
                        )
                    }
                )
                put(
                    "treatmentSteps",
                    JSONObject().apply {
                        put("type", "ARRAY")
                        put("items", JSONObject().put("type", "STRING"))
                    }
                )
                put("preventionTip", JSONObject().put("type", "STRING"))
                put("safetyPrecaution", JSONObject().put("type", "STRING"))
            }
        )
        put(
            "required",
            JSONArray(
                listOf(
                    "isPlantVisible",
                    "isImageBlurryOrUnclear",
                    "issueTitle",
                    "severityLevel",
                    "confidenceLevel",
                    "probableCause",
                    "possibleCauses",
                    "treatmentSteps",
                    "preventionTip",
                    "safetyPrecaution"
                )
            )
        )
    }

    suspend fun diagnosePlant(
        imageUri: Uri,
        climate: ClimateSettings,
        language: AppLanguage = AppLanguage.EGYPTIAN_ARABIC,
        plantName: String = "",
        onStageChange: (AiExecutionStage, Int) -> Unit = { _, _ -> }
    ): PlantDiagnosisResult {
        val encoded = GeminiRetryHelper.encodeImageWithHash(context, imageUri)
        val season = climate.activeSeason
        val weather = climate.weatherCondition
        val cacheKey = AiCachePolicy.buildCacheKey(
            analysisType = "diagnose",
            imageSha256 = encoded.sha256,
            season = season,
            weather = weather,
            language = language,
            plantContext = plantName
        )

        val now = System.currentTimeMillis()
        val cached = runCatching { cacheDao?.getByKey(cacheKey) }.getOrNull()
        if (cached != null) {
            if (AiCachePolicy.isEntryExpired(cached.createdAtMillis, now, AiCachePolicy.DIAGNOSIS_TTL_MS)) {
                runCatching { cacheDao?.deleteByKey(cacheKey) }
            } else {
                val parsedCached = runCatching { parseDiagnosis(cached.jsonPayload, fromCache = true) }.getOrNull()
                if (parsedCached != null && AiCachePolicy.isValidDiagnosisForCache(parsedCached)) {
                    return parsedCached
                } else {
                    runCatching { cacheDao?.deleteByKey(cacheKey) }
                }
            }
        }

        val schema = buildDiagnosisSchema()
        val plantHintLine = plantName.trim().takeIf { it.isNotEmpty() }?.let {
            "اسم النبتة المعروف لدى المستخدم: ($it)."
        }.orEmpty()

        val prompt = """
            أنت مهندس زراعي حذر وموضوعي متخصص في أمراض النباتات المنزلية. افحص الصورة بعناية.
            $plantHintLine
            الفصل الحالي: (${season.arabicName}) وحالة الجو: (${weather.arabicName}).
            قدّم تشخيصاً مبدئياً واحتمالات مرجّحة — لا تجزم بسبب واحد بشكل قاطع إذا تشابهت الأعراض.
            اكتب جميع الحقول النصية ${language.geminiInstruction}.
            - إذا لم توجد نبتة واضحة في الصورة اجعل isPlantVisible = false.
            - إذا كانت الصورة مهزوزة جداً أو مظلمة ولا تسمح بفحص موثوق اجعل isImageBlurryOrUnclear = true.
            - في confidenceLevel اكتب تقييم الثقة بكلمة أو كلمتين (مثل: عالية / متوسطة / منخفضة).
            - في possibleCauses اذكر 2 إلى 3 احتمالات مرتبة من الأرجح للأقل ترجيحاً مع نسبة تقريبية (likelihoodPercent من 5 إلى 95) وسبب مختصر لكل احتمال.
            - في treatmentSteps اكتب 3 إلى 5 خطوات علاجية آمنة ومتدرجة (ابدأ بالعناية والري والتهوية قبل أي مبيد).
            - في safetyPrecaution اكتب تنبيه أمان عملي (مثل عزل النبتة المصابة، أو تجربة الرش على ورقة واحدة أولاً).
        """.trimIndent()

        // Same single-flight rule as identification: one diagnosis per image + context.
        val jsonText = SingleFlight.run("diagnose:$cacheKey") {
            GeminiRetryHelper.executeWithSingleFallback(
                onStageChange = onStageChange
            ) { modelName ->
                GeminiRetryHelper.generateJsonWithImage(
                    modelName = modelName,
                    prompt = prompt,
                    imageBase64Jpeg = encoded.base64Jpeg,
                    responseSchema = schema,
                    context = context
                )
            }
        }

        val result = parseDiagnosis(jsonText, fromCache = false)
        if (AiCachePolicy.isValidDiagnosisForCache(result)) {
            runCatching {
                cacheDao?.deleteOlderThan(now - AiCachePolicy.DIAGNOSIS_TTL_MS)
                cacheDao?.upsert(
                    AiAnalysisCacheEntity(
                        cacheKey = cacheKey,
                        analysisType = "diagnose",
                        imageHash = encoded.sha256,
                        languageCode = language.code,
                        jsonPayload = jsonText,
                        createdAtMillis = now
                    )
                )
                cacheDao?.trimToMaxEntries(AiCachePolicy.MAX_CACHE_ENTRIES)
            }
        }
        return result
    }

    companion object {
        fun parseDiagnosis(jsonString: String, fromCache: Boolean): PlantDiagnosisResult {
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

            val causesArray = json.optJSONArray("possibleCauses")
            val possibleCauses = buildList {
                if (causesArray != null) {
                    for (i in 0 until causesArray.length()) {
                        val obj = causesArray.optJSONObject(i) ?: continue
                        val cause = obj.optString("cause", "").trim()
                        val reason = obj.optString("reason", "").trim()
                        val likelihood = obj.optInt("likelihoodPercent", 0).coerceIn(1, 99)
                        if (cause.isNotEmpty()) {
                            add(
                                PossibleCauseItem(
                                    cause = cause,
                                    likelihoodPercent = likelihood,
                                    reason = reason
                                )
                            )
                        }
                    }
                }
            }.sortedByDescending { it.likelihoodPercent }

            return PlantDiagnosisResult(
                isPlantVisible = json.optBoolean("isPlantVisible", true),
                issueTitle = json.optString("issueTitle", "").trim(),
                severityLevel = json.optString("severityLevel", "").trim(),
                probableCause = json.optString("probableCause", "").trim(),
                treatmentSteps = steps,
                preventionTip = json.optString("preventionTip", "").trim(),
                fromCache = fromCache,
                confidenceLevel = json.optString("confidenceLevel", "").trim(),
                possibleCauses = possibleCauses,
                safetyPrecaution = json.optString("safetyPrecaution", "").trim(),
                isImageBlurryOrUnclear = json.optBoolean("isImageBlurryOrUnclear", false)
            )
        }
    }
}
