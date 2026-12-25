package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import android.graphics.Bitmap
import android.graphics.BitmapFactory

class PrivateImageStorage(private val context: Context) {
    suspend fun savePickedImage(uri: Uri, folder: String): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, folder).apply {
                if (!exists()) mkdirs()
            }
            val file = File(dir, "${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    /** Recorte guiado 16:9 para el hero: centro, zoom elegido por el usuario. */
    suspend fun saveCroppedBikePhoto(uri: Uri, zoom: Float): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: return@withContext null
            val targetRatio = 16f / 9f
            var cropW = bitmap.width
            var cropH = (cropW / targetRatio).toInt()
            if (cropH > bitmap.height) { cropH = bitmap.height; cropW = (cropH * targetRatio).toInt() }
            val z = zoom.coerceIn(1f, 2.5f)
            cropW = (cropW / z).toInt().coerceAtLeast(1)
            cropH = (cropH / z).toInt().coerceAtLeast(1)
            val x = ((bitmap.width - cropW) / 2).coerceAtLeast(0)
            val y = ((bitmap.height - cropH) / 2).coerceAtLeast(0)
            val cropped = Bitmap.createBitmap(bitmap, x, y, cropW, cropH)
            val dir = File(context.filesDir, "bike").apply { mkdirs() }
            val file = File(dir, "hero-${UUID.randomUUID()}.jpg")
            file.outputStream().use { cropped.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            file.absolutePath
        }.getOrNull()
    }

    suspend fun deleteImage(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        try {
            val file = File(path)
            if (file.exists() && file.absolutePath.startsWith(context.filesDir.absolutePath)) {
                file.delete()
            }
        } catch (_: Exception) {
            // Ignore cleanup failure
        }
    }
}
