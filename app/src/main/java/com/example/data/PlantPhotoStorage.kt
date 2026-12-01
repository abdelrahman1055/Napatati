package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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

    suspend fun clearAllHistoryPhotos() = withContext(Dispatchers.IO) {
        runCatching {
            historyPhotosDir.listFiles()?.forEach { it.delete() }
        }
    }
}
