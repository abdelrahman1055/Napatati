package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.ClimateSettings
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class PlantDiagnosisResult(
    val isPlantVisible: Boolean,
    val issueTitle: String,
    val severityLevel: String,
    val probableCause: String,
    val treatmentSteps: List<String>,
    val preventionTip: String
)

class PlantDiseaseService(private val context: Context) {

    private val diagnosisSchema = Schema.obj(
        properties = mapOf(
            "isPlantVisible" to Schema.boolean(
                description = "True if the image shows a plant, leaf, stem, or soil issue; false if no plant is visible."
            ),
            "issueTitle" to Schema.string(
                description = "Short clear Arabic title of the probable issue (e.g., اصفرار بسبب زيادة الري، بياض دقيقي، نقص الحديد، ذبول عطش)."
            ),
            "severityLevel" to Schema.enumeration(
                values = listOf("خفيف", "متوسط", "يحتاج تدخل سريع"),
                description = "Severity level in Arabic."
            ),
            "probableCause" to Schema.string(
                description = "Detailed probable cause explanation in simple Arabic including how symptoms match."
            ),
            "treatmentSteps" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 clear sequential step-by-step treatment instructions in Arabic."
            ),
            "preventionTip" to Schema.string(
                description = "Short practical prevention tip in Arabic to avoid recurrence."
            )
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = diagnosisSchema
            }
        )
    }

    suspend fun diagnosePlant(
        imageUri: Uri,
        climate: ClimateSettings
    ): PlantDiagnosisResult {
        val bitmap = decodeScaledBitmap(imageUri)
            ?: throw IllegalArgumentException("تعذر قراءة الصورة المختارة.")

        val season = climate.activeSeason
        val weather = climate.weatherCondition

        return try {
            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        image(bitmap)
                        text(
                            "أنت مهندس زراعي خبير في أمراض النباتات المنزلية. افحص هذه الصورة بعناية " +
                                "(مثل اصفرار الأوراق، البقع البنية أو السوداء، الذبول، الحشرات مثل المن أو البق الدقيقي، أو الفطريات).\n" +
                                "الفصل الحالي: (${season.arabicName}) وحالة الجو: (${weather.arabicName}).\n" +
                                "قدّم التشخيص التقريبي باللغة العربية البسيطة مع السبب المحتمل، وخطوات العلاج العملية خطوة بخطوة، ونصيحة للوقاية.\n" +
                                "إذا لم تكن هناك نبتة واضحة في الصورة اجعل isPlantVisible = false."
                        )
                    }
                )
            }
            val jsonText = response.text
                ?: throw IllegalStateException("لم يُرجع النموذج أي نتيجة.")
            parseDiagnosis(jsonText)
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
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

    private fun parseDiagnosis(jsonString: String): PlantDiagnosisResult {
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
            severityLevel = json.optString("severityLevel", "متوسط").trim(),
            probableCause = json.optString("probableCause", "").trim(),
            treatmentSteps = steps,
            preventionTip = json.optString("preventionTip", "").trim()
        )
    }
}
