package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class PlantPhotoStorage(private val context: Context) {

    private val photosDir: File
        get() = File(context.filesDir, "plant_photos").apply {
            if (!exists()) mkdirs()
        }

    private val historyPhotosDir: File
        get() = File(context.filesDir, "history_photos").apply {
            if (!exists()) mkdirs()
        }

    suspend fun savePhotoFromUri(uri: Uri): String? = saveScaledPhoto(uri, photosDir, "plant")

    suspend fun saveHistoryPhotoFromUri(uri: Uri): String? = saveScaledPhoto(uri, historyPhotosDir, "hist")

    private suspend fun saveScaledPhoto(uri: Uri, targetDir: File, prefix: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext null

                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOptions)

                val maxDimension = 1024
                var sampleSize = 1
                while (
                    boundsOptions.outWidth / sampleSize > maxDimension ||
                    boundsOptions.outHeight / sampleSize > maxDimension
                ) {
                    sampleSize *= 2
                }

                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
                    ?: return@withContext null

                val targetFile = File(targetDir, "${prefix}_${UUID.randomUUID()}.jpg")
                FileOutputStream(targetFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
                bitmap.recycle()
                targetFile.absolutePath
            }.getOrNull()
        }

    suspend fun readPhotoAsBase64(path: String?): String? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        runCatching {
            val file = File(path)
            if (!file.exists() || !file.isFile) return@withContext null
            Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        }.getOrNull()
    }

    suspend fun savePlantPhotoFromBase64(base64: String?): String? =
        saveBase64Photo(base64, photosDir, "plant")

    suspend fun saveHistoryPhotoFromBase64(base64: String?): String? =
        saveBase64Photo(base64, historyPhotosDir, "hist")

    private suspend fun saveBase64Photo(base64: String?, targetDir: File, prefix: String): String? =
        withContext(Dispatchers.IO) {
            if (base64.isNullOrBlank()) return@withContext null
            runCatching {
                val decoded = Base64.decode(base64, Base64.DEFAULT)
                if (decoded.isEmpty()) return@withContext null
                val targetFile = File(targetDir, "${prefix}_${UUID.randomUUID()}.jpg")
                FileOutputStream(targetFile).use { out ->
                    out.write(decoded)
                }
                targetFile.absolutePath
            }.getOrNull()
        }

    suspend fun deletePhoto(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.absolutePath == photosDir.absolutePath) {
                file.delete()
            }
        }
    }

    suspend fun deleteHistoryPhoto(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.absolutePath == historyPhotosDir.absolutePath) {
                file.delete()
            }
        }
    }

    suspend fun clearAllPlantPhotos() = withContext(Dispatchers.IO) {
        runCatching {
            photosDir.listFiles()?.forEach { it.delete() }
        }
    }

    suspend fun clearAllHistoryPhotos() = withContext(Dispatchers.IO) {
        runCatching {
            historyPhotosDir.listFiles()?.forEach { it.delete() }
        }
    }
}
