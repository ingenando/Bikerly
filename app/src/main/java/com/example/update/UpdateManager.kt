package com.example.update

import android.app.DownloadManager
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Environment
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.logging.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val version: String,
    val apkUrl: String,
    val notes: String,
    val sizeBytes: Long = 0L,
    val title: String = "",
    val publishedAt: String = "",
    val htmlUrl: String = "",
    val isPrerelease: Boolean = false
)

data class DownloadProgress(val percent: Int?, val downloadedBytes: Long, val totalBytes: Long)
data class DownloadedUpdate(val version: String, val filePath: String, val sizeBytes: Long)
data class UpdateDownloadUiState(
    val downloading: Boolean = false,
    val version: String? = null,
    val progress: DownloadProgress? = null,
    val downloaded: DownloadedUpdate? = null,
    val error: String? = null
)

/**
 * Actualizaciones internas desde GitHub Releases.
 * El repo ingenando/Bikerly es público: la API sin token lee la última
 * Release. Nunca metas un token de GitHub en la app. Sin Release con APK
 * firmado, GitHub responde 404 y la app lo dice tal cual.
 */
object UpdateManager {
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null
    private val _downloadState = MutableStateFlow(UpdateDownloadUiState())
    val downloadState: StateFlow<UpdateDownloadUiState> = _downloadState.asStateFlow()

    fun startDownload(context: Context, info: UpdateInfo) {
        if (downloadJob?.isActive == true) return
        val appContext = context.applicationContext
        _downloadState.value = UpdateDownloadUiState(
            downloading = true,
            version = info.version,
            progress = DownloadProgress(if (info.sizeBytes > 0) 0 else null, 0L, info.sizeBytes)
        )
        downloadJob = downloadScope.launch {
            download(appContext, info) { progress ->
                _downloadState.value = _downloadState.value.copy(downloading = true, progress = progress)
            }.onSuccess { downloaded ->
                _downloadState.value = UpdateDownloadUiState(
                    downloading = false,
                    version = info.version,
                    progress = DownloadProgress(100, downloaded.sizeBytes, downloaded.sizeBytes),
                    downloaded = downloaded
                )
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _downloadState.value = UpdateDownloadUiState(
                    downloading = false,
                    version = info.version,
                    error = e.message ?: "No se pudo descargar la actualización"
                )
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _downloadState.value = UpdateDownloadUiState(error = "Descarga cancelada. Puedes intentarlo cuando quieras.")
    }

    const val GITHUB_OWNER = "ingenando"
    const val GITHUB_REPO = "Bikerly"
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    suspend fun check(): Result<UpdateInfo?> = withContext(Dispatchers.IO) {
        AppLog.log("actualizaciones", "buscando última Release (actual ${BuildConfig.VERSION_NAME})")
        runCatching {
            val conn = try {
                (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12000; readTimeout = 12000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "CopilotoNX/${BuildConfig.VERSION_NAME}")
                }
            } catch (e: java.io.IOException) {
                throw IllegalStateException("Sin conexión a internet. Conéctate para buscar actualizaciones.", e)
            }
            val code = try {
                conn.responseCode
            } catch (e: java.io.IOException) {
                throw IllegalStateException("Sin conexión a internet. Revisa tu red e inténtalo de nuevo.", e)
            }
            when (code) {
                404 -> throw IllegalStateException(
                    "Todavía no hay una Release pública con APK publicado."
                )
                403, 429 -> throw IllegalStateException(
                    "GitHub alcanzó el límite temporal de consultas. Intenta de nuevo en unos minutos."
                )
            }
            if (code !in 200..299) throw IllegalStateException("GitHub respondió $code")
            val body = conn.inputStream.bufferedReader().readText()
            parseLatestReleaseJson(body, BuildConfig.VERSION_NAME)
        }
    }

    /**
     * Parsea la respuesta de GitHub `/releases/latest` comparando primero contra `currentVersion`.
     * Así se evitan falsos avisos "Release sin APK utilizable" cuando ya estás en la última versión.
     */
    internal fun parseLatestReleaseJson(rawJson: String, currentVersion: String): UpdateInfo? {
        val json = JSONObject(rawJson)
        val tag = json.optString("tag_name").removePrefix("v").trim()
        if (tag.isBlank()) return null

        if (!isNewer(tag, currentVersion)) {
            AppLog.log("actualizaciones", "sin novedad: última=$tag actual=$currentVersion")
            return null
        }

        val releaseTitle = json.optString("name").trim()
        val releaseBody = json.optString("body").trim()
        val publishedAt = json.optString("published_at").trim()
        val htmlUrl = json.optString("html_url").trim()
        val isPrerelease = json.optBoolean("prerelease", false)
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
        if (apkUrl.isNullOrBlank()) {
            AppLog.log("actualizaciones", "versión nueva=$tag aún preparando APK")
            return null
        }
        AppLog.log("actualizaciones", "nueva versión disponible=$tag")
        return UpdateInfo(
            version = tag,
            apkUrl = apkUrl,
            notes = releaseBody,
            sizeBytes = apkSize,
            title = releaseTitle,
            publishedAt = publishedAt,
            htmlUrl = htmlUrl,
            isPrerelease = isPrerelease
        )
    }

    /**
     * DownloadManager owns the transfer: Android shows it in Descargas/status
     * bar, retries across network changes and keeps working if the user leaves
     * this screen. Cancelling the coroutine removes the system download.
     */
    suspend fun download(
        context: Context,
        info: UpdateInfo,
        onProgress: (DownloadProgress) -> Unit = {}
    ): Result<DownloadedUpdate> = withContext(Dispatchers.IO) {
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "updates").apply { mkdirs() }
        val apk = File(dir, "copiloto-nx-${info.version}.apk")
        if (apk.exists()) apk.delete()
        var downloadId = -1L
        try {
            val request = DownloadManager.Request(Uri.parse(info.apkUrl)).apply {
                setTitle("Copiloto NX ${info.version}")
                setDescription("Descargando actualización")
                setMimeType("application/vnd.android.package-archive")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
                setDestinationUri(Uri.fromFile(apk))
                addRequestHeader("User-Agent", "CopilotoNX/${BuildConfig.VERSION_NAME}")
            }
            downloadId = manager.enqueue(request)
            AppLog.log("actualizaciones", "descarga del sistema iniciada versión=${info.version}")
            onProgress(DownloadProgress(if (info.sizeBytes > 0) 0 else null, 0L, info.sizeBytes))
            while (true) {
                currentCoroutineContext().ensureActive()
                var cursor: Cursor? = null
                try {
                    cursor = manager.query(DownloadManager.Query().setFilterById(downloadId))
                    if (cursor == null || !cursor.moveToFirst()) {
                        throw IllegalStateException("Android perdió la descarga. Inténtalo de nuevo.")
                    }
                    val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    val downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)).coerceAtLeast(0L)
                    val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        .takeIf { it > 0 } ?: info.sizeBytes
                    val percent = if (total > 0) ((downloaded * 100) / total).toInt().coerceIn(0, 100) else null
                    onProgress(DownloadProgress(percent, downloaded, total))
                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            if (!apk.exists() || apk.length() <= 0L) {
                                throw IllegalStateException("La descarga terminó sin archivo. Inténtalo de nuevo.")
                            }
                            if (info.sizeBytes > 0 && apk.length() != info.sizeBytes) {
                                AppLog.warn("actualizaciones", "tamaño descargado distinto al publicado")
                            }
                            onProgress(DownloadProgress(100, apk.length(), apk.length()))
                            AppLog.log("actualizaciones", "APK ${info.version} descargado y confirmado")
                            return@withContext Result.success(DownloadedUpdate(info.version, apk.absolutePath, apk.length()))
                        }
                        DownloadManager.STATUS_FAILED -> {
                            val reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                            throw IllegalStateException("Android no pudo descargar la actualización (código $reason). Revisa tu conexión e inténtalo de nuevo.")
                        }
                        else -> delay(450)
                    }
                } finally {
                    cursor?.close()
                }
            }
            @Suppress("UNREACHABLE_CODE") Result.failure(IllegalStateException("Descarga interrumpida"))
        } catch (e: CancellationException) {
            if (downloadId != -1L) runCatching { manager.remove(downloadId) }
            if (apk.exists()) apk.delete()
            AppLog.log("actualizaciones", "descarga cancelada por el usuario")
            throw e
        } catch (e: Throwable) {
            if (downloadId != -1L) runCatching { manager.remove(downloadId) }
            AppLog.warn("actualizaciones", "descarga falló tipo=${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }

    fun install(context: Context, downloaded: DownloadedUpdate): Result<Unit> = runCatching {
        val apk = File(downloaded.filePath)
        check(apk.exists() && apk.length() > 0L) { "El APK descargado ya no está. Descárgalo de nuevo." }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        AppLog.log("actualizaciones", "abriendo instalador ${downloaded.version}")
        context.startActivity(intent)
    }

    suspend fun downloadAndInstall(
        context: Context,
        info: UpdateInfo,
        onProgress: (DownloadProgress) -> Unit = {}
    ): Result<Unit> = download(context, info, onProgress).mapCatching { install(context, it).getOrThrow() }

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
