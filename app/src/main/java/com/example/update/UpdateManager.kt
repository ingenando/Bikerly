package com.example.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.logging.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(val version: String, val apkUrl: String, val notes: String, val sizeBytes: Long = 0L)

data class DownloadProgress(val percent: Int?, val downloadedBytes: Long, val totalBytes: Long)

/**
 * Actualizaciones internas desde GitHub Releases.
 * El repo ingenando/Bikerly es público: la API sin token lee la última
 * Release. Nunca metas un token de GitHub en la app. Sin Release con APK
 * firmado, GitHub responde 404 y la app lo dice tal cual.
 */
object UpdateManager {
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/ingenando/Bikerly/releases/latest"

    suspend fun check(): Result<UpdateInfo?> = withContext(Dispatchers.IO) {
        AppLog.log("actualizaciones", "buscando última Release (actual ${BuildConfig.VERSION_NAME})")
        runCatching {
            val conn = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12000; readTimeout = 12000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "CopilotoNX/${BuildConfig.VERSION_NAME}")
            }
            if (conn.responseCode == 404) {
                throw IllegalStateException(
                    "Todavía no hay una Release pública con APK publicado."
                )
            }
            if (conn.responseCode !in 200..299) throw IllegalStateException("GitHub respondió ${conn.responseCode}")
            val json = JSONObject(conn.inputStream.bufferedReader().readText())
            val tag = json.optString("tag_name").removePrefix("v")
            val assets = json.optJSONArray("assets")
            var apkUrl: String? = null
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name")
                    if (name.equals("Copiloto-NX.apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url")
                        apkSize = a.optLong("size", 0L)
                        break
                    }
                    if (apkUrl.isNullOrBlank() && name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url")
                        apkSize = a.optLong("size", 0L)
                    }
                }
            }
            if (tag.isBlank() || apkUrl.isNullOrBlank()) {
                AppLog.warn("actualizaciones", "Release sin APK utilizable")
                return@runCatching null
            }
            if (!isNewer(tag, BuildConfig.VERSION_NAME)) {
                AppLog.log("actualizaciones", "sin novedad: última=$tag actual=${BuildConfig.VERSION_NAME}")
                return@runCatching null
            }
            AppLog.log("actualizaciones", "nueva versión disponible=$tag")
            UpdateInfo(tag, apkUrl, json.optString("body"), apkSize)
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        info: UpdateInfo,
        onProgress: (DownloadProgress) -> Unit = {}
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                val apk = File(dir, "copiloto-nx-${info.version}.apk")
                val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20000; readTimeout = 60000
                    setRequestProperty("User-Agent", "CopilotoNX/${BuildConfig.VERSION_NAME}")
                }
                if (conn.responseCode !in 200..299) throw IllegalStateException("Descarga falló: ${conn.responseCode}")
                val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.sizeBytes
                var downloaded = 0L
                var lastPercent = -1
                AppLog.log("actualizaciones", "descarga iniciada versión=${info.version}")
                onProgress(DownloadProgress(if (total > 0) 0 else null, 0L, total))
                conn.inputStream.use { input ->
                    apk.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val percent = if (total > 0) {
                                ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                            } else null
                            if (percent == null || percent != lastPercent) {
                                lastPercent = percent ?: -1
                                onProgress(DownloadProgress(percent, downloaded, total))
                            }
                        }
                    }
                }
                onProgress(DownloadProgress(100, downloaded, if (total > 0) total else downloaded))
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                AppLog.log("actualizaciones", "APK ${info.version} descargado; abriendo instalador")
                context.startActivity(intent)
            }
        }

    private fun isNewer(candidate: String, current: String): Boolean {
        fun parts(v: String) = v.split(".").map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val a = parts(candidate); val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
