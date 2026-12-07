package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import com.example.ai.GeminiModelConfig
import com.example.ai.GeminiRetryHelper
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

    private val thumbsDir: File
        get() = File(context.filesDir, "photo_thumbs").apply {
            if (!exists()) mkdirs()
        }

    suspend fun savePhotoFromUri(uri: Uri): String? = saveScaledPhoto(uri, photosDir, "plant")

    /**
     * Preserves the exact original image bytes for History without resizing or re-compressing.
     */
    suspend fun saveHistoryPhotoFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase()
            val extension = when {
                mimeType.contains("png") -> "png"
                mimeType.contains("webp") -> "webp"
                else -> "jpg"
            }
            val targetFile = File(historyPhotosDir, "hist_${UUID.randomUUID()}.$extension")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            if (!targetFile.exists() || targetFile.length() <= 0L) {
                targetFile.delete()
                return@withContext null
            }
            targetFile.absolutePath
        }.getOrNull()
    }

    private suspend fun saveScaledPhoto(uri: Uri, targetDir: File, prefix: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                val readBounds = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                    true
                } ?: false
                if (!readBounds || boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                    return@withContext null
                }

                val maxDimension = GeminiModelConfig.MAX_IMAGE_DIMENSION_PX
                val sampleSize = GeminiRetryHelper.computeInSampleSize(
                    outWidth = boundsOptions.outWidth,
                    outHeight = boundsOptions.outHeight,
                    maxDimension = maxDimension
                )
                val orientation = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    } ?: ExifInterface.ORIENTATION_NORMAL
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                } ?: return@withContext null

                val rotated = applyExifRotation(decoded, orientation)
                val (targetW, targetH) = GeminiRetryHelper.calculateScaledDimensions(
                    rotated.width,
                    rotated.height,
                    maxDimension
                )
                val finalBitmap = if (rotated.width != targetW || rotated.height != targetH) {
                    Bitmap.createScaledBitmap(rotated, targetW, targetH, true).also {
                        if (it !== rotated && !rotated.isRecycled) rotated.recycle()
                    }
                } else {
                    rotated
                }

                try {
                    val targetFile = File(targetDir, "${prefix}_${UUID.randomUUID()}.jpg")
                    FileOutputStream(targetFile).use { out ->
                        finalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                    targetFile.absolutePath
                } finally {
                    if (!finalBitmap.isRecycled) {
                        finalBitmap.recycle()
                    }
                }
            }.getOrNull()
        }

    private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return runCatching {
            val out = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (out !== bitmap && !bitmap.isRecycled) bitmap.recycle()
            out
        }.getOrDefault(bitmap)
    }

    suspend fun cleanupOldCameraTempFiles(maxAgeMillis: Long = 24L * 60L * 60L * 1000L) =
        withContext(Dispatchers.IO) {
            runCatching {
                val cameraDir = File(context.cacheDir, "camera")
                if (!cameraDir.exists() || !cameraDir.isDirectory) return@runCatching
                val cutoff = System.currentTimeMillis() - maxAgeMillis
                cameraDir.listFiles()?.forEach { file ->
                    if (file.isFile && file.lastModified() < cutoff) {
                        file.delete()
                    }
                }
            }
        }

    /**
     * Generates (or returns cached) lightweight <=256px JPEG thumbnail for list cards,
     * leaving the original file untouched.
     */
    suspend fun getOrCreateThumbnailPath(originalPath: String?): String? =
        withContext(Dispatchers.IO) {
            if (originalPath.isNullOrBlank()) return@withContext null
            runCatching {
                val original = File(originalPath)
                if (!original.exists() || !original.isFile) return@withContext null

                val thumbName = "thumb_${original.nameWithoutExtension}_${original.length()}.jpg"
                val thumbFile = File(thumbsDir, thumbName)
                if (thumbFile.exists() && thumbFile.length() > 0L) {
                    return@withContext thumbFile.absolutePath
                }

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(original.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    return@withContext originalPath
                }

                val thumbMax = GeminiModelConfig.THUMBNAIL_MAX_DIMENSION_PX
                var sampleSize = 1
                while (
                    bounds.outWidth / sampleSize > thumbMax * 2 ||
                    bounds.outHeight / sampleSize > thumbMax * 2
                ) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = BitmapFactory.decodeFile(original.absolutePath, decodeOpts)
                    ?: return@withContext originalPath

                val (targetW, targetH) = GeminiRetryHelper.calculateScaledDimensions(
                    decoded.width,
                    decoded.height,
                    thumbMax
                )
                val scaled = if (decoded.width != targetW || decoded.height != targetH) {
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it !== decoded && !decoded.isRecycled) decoded.recycle()
                    }
                } else {
                    decoded
                }

                try {
                    FileOutputStream(thumbFile).use { out ->
                        scaled.compress(
                            Bitmap.CompressFormat.JPEG,
                            GeminiModelConfig.JPEG_QUALITY,
                            out
                        )
                    }
                } finally {
                    if (!scaled.isRecycled) scaled.recycle()
                }
                thumbFile.absolutePath
            }.getOrDefault(originalPath)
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
            deleteMatchingThumbnails(file)
            if (file.exists() && file.parentFile?.absolutePath == photosDir.absolutePath) {
                file.delete()
            }
        }
    }

    suspend fun deleteHistoryPhoto(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(path)
            deleteMatchingThumbnails(file)
            if (file.exists() && file.parentFile?.absolutePath == historyPhotosDir.absolutePath) {
                file.delete()
            }
        }
    }

    suspend fun clearAllPlantPhotos() = withContext(Dispatchers.IO) {
        runCatching {
            photosDir.listFiles()?.forEach { it.delete() }
            thumbsDir.listFiles()?.filter { it.name.startsWith("thumb_plant_") }?.forEach { it.delete() }
        }
    }

    suspend fun clearAllHistoryPhotos() = withContext(Dispatchers.IO) {
        runCatching {
            historyPhotosDir.listFiles()?.forEach { it.delete() }
            thumbsDir.listFiles()?.filter { it.name.startsWith("thumb_hist_") }?.forEach { it.delete() }
        }
    }

    private fun deleteMatchingThumbnails(originalFile: File) {
        val prefix = "thumb_${originalFile.nameWithoutExtension}_"
        thumbsDir.listFiles()?.filter { it.name.startsWith(prefix) }?.forEach { it.delete() }
    }
}
