package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.ai.PlantDiagnosisResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class DiagnosisHistoryItem(
    val id: String,
    val createdAtMillis: Long,
    val photoPath: String?,
    val issueTitle: String,
    val severityLevel: String,
    val probableCause: String,
    val treatmentSteps: List<String>,
    val preventionTip: String
)

/** Local history of disease diagnoses (image + result + date), kept on the phone only. */
class DiagnosisHistoryStore private constructor(private val context: Context) {

    private val file = File(context.filesDir, "diagnosis_history.json")
    private val photosDir: File
        get() = File(context.filesDir, "diagnosis_photos").apply { if (!exists()) mkdirs() }

    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<DiagnosisHistoryItem>> = _items.asStateFlow()

    suspend fun add(uri: Uri, result: PlantDiagnosisResult) = withContext(Dispatchers.IO) {
        val photoPath = savePhoto(uri)
        val item = DiagnosisHistoryItem(
            id = UUID.randomUUID().toString(),
            createdAtMillis = System.currentTimeMillis(),
            photoPath = photoPath,
            issueTitle = result.issueTitle.ifBlank { "تشخيص حالة النبتة" },
            severityLevel = result.severityLevel,
            probableCause = result.probableCause,
            treatmentSteps = result.treatmentSteps,
            preventionTip = result.preventionTip
        )
        synchronized(this@DiagnosisHistoryStore) {
            val updated = listOf(item) + _items.value
            persist(updated)
            _items.value = updated
        }
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        val removed: DiagnosisHistoryItem?
        synchronized(this@DiagnosisHistoryStore) {
            removed = _items.value.firstOrNull { it.id == id }
            val updated = _items.value.filterNot { it.id == id }
            persist(updated)
            _items.value = updated
        }
        removed?.photoPath?.let { runCatching { File(it).delete() } }
    }

    private fun savePhoto(uri: Uri): String? = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 800 || bounds.outHeight / sample > 800) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            ?: return@runCatching null
        val target = File(photosDir, "diag_${UUID.randomUUID()}.jpg")
        FileOutputStream(target).use { out -> bmp.compress(Bitmap.CompressFormat.JPEG, 80, out) }
        bmp.recycle()
        target.absolutePath
    }.getOrNull()

    private fun persist(list: List<DiagnosisHistoryItem>) {
        val arr = JSONArray()
        list.forEach { i ->
            arr.put(
                JSONObject()
                    .put("id", i.id)
                    .put("createdAtMillis", i.createdAtMillis)
                    .put("photoPath", i.photoPath ?: JSONObject.NULL)
                    .put("issueTitle", i.issueTitle)
                    .put("severityLevel", i.severityLevel)
                    .put("probableCause", i.probableCause)
                    .put("treatmentSteps", JSONArray(i.treatmentSteps))
                    .put("preventionTip", i.preventionTip)
            )
        }
        runCatching { file.writeText(arr.toString()) }
    }

    private fun load(): List<DiagnosisHistoryItem> = runCatching {
        if (!file.exists()) return@runCatching emptyList<DiagnosisHistoryItem>()
        val arr = JSONArray(file.readText())
        buildList {
            for (n in 0 until arr.length()) {
                val o = arr.getJSONObject(n)
                val stepsArr = o.optJSONArray("treatmentSteps")
                val steps = buildList {
                    if (stepsArr != null) for (k in 0 until stepsArr.length()) add(stepsArr.optString(k))
                }
                add(
                    DiagnosisHistoryItem(
                        id = o.getString("id"),
                        createdAtMillis = o.optLong("createdAtMillis"),
                        photoPath = if (o.isNull("photoPath")) null else o.optString("photoPath"),
                        issueTitle = o.optString("issueTitle"),
                        severityLevel = o.optString("severityLevel"),
                        probableCause = o.optString("probableCause"),
                        treatmentSteps = steps,
                        preventionTip = o.optString("preventionTip")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    companion object {
        @Volatile
        private var instance: DiagnosisHistoryStore? = null

        fun get(context: Context): DiagnosisHistoryStore =
            instance ?: synchronized(this) {
                instance ?: DiagnosisHistoryStore(context.applicationContext).also { instance = it }
            }
    }
}
