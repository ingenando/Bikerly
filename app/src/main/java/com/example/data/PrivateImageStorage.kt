package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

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
