package com.example.update

import android.content.Context
import com.example.BuildConfig
import com.example.logging.AppLog
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ReleaseEntry(
    val tagName: String,
    val version: String,
    val title: String,
    val body: String,
    val publishedAt: String,
    val htmlUrl: String,
    val isPrerelease: Boolean
)

data class ReleaseFeedResult(
    val releases: List<ReleaseEntry>,
    val fetchedAtMillis: Long,
    val fromCache: Boolean,
    val errorMessage: String? = null
)

/**
 * Consulta y caché offline del registro de cambios desde GitHub Releases:
 * `https://api.github.com/repos/ingenando/Bikerly/releases?per_page=20`
 *
 * Guarda un JSON ligero en almacenamiento interno (`github_releases_cache.json`)
 * con la marca de tiempo de última consulta para consultar sin conexión y
 * proteger contra el rate limit de GitHub (60 req/h sin token).
 */
object ReleaseNotesStore {
    const val RELEASES_LIST_URL =
        "https://api.github.com/repos/${UpdateManager.GITHUB_OWNER}/${UpdateManager.GITHUB_REPO}/releases?per_page=20"

    private const val CACHE_FILE_NAME = "github_releases_cache.json"
    private const val CACHE_TTL_MS = 30L * 60L * 1000L // 30 minutos

    fun loadCached(context: Context): ReleaseFeedResult? {
        val file = File(context.applicationContext.filesDir, CACHE_FILE_NAME)
        if (!file.exists()) return null
        return runCatching {
            val root = JSONObject(file.readText())
            val fetchedAt = root.optLong("fetched_at", 0L)
            val items = parseReleasesArray(root.optJSONArray("releases"))
            ReleaseFeedResult(
                releases = items,
                fetchedAtMillis = fetchedAt,
                fromCache = true
            )
        }.getOrNull()
    }

    suspend fun getReleases(
        context: Context,
        forceRefresh: Boolean = false
    ): ReleaseFeedResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val cached = loadCached(appCtx)
        val now = System.currentTimeMillis()
        if (!forceRefresh && cached != null && cached.releases.isNotEmpty() && (now - cached.fetchedAtMillis) < CACHE_TTL_MS) {
            return@withContext cached
        }

        val networkResult = runCatching {
            val conn = (URL(RELEASES_LIST_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12000
                readTimeout = 12000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "CopilotoNX/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            when (code) {
                403, 429 -> throw IllegalStateException(
                    "GitHub alcanzó el límite temporal de consultas. Intenta de nuevo en unos minutos."
                )
                404 -> throw IllegalStateException(
                    "Todavía no hay releases publicados en GitHub."
                )
            }
            if (code !in 200..299) {
                throw IllegalStateException("GitHub respondió con código $code.")
            }
            val rawArray = JSONArray(conn.inputStream.bufferedReader().readText())
            val parsed = parseReleasesArray(rawArray)
            saveCache(appCtx, parsed, now)
            ReleaseFeedResult(
                releases = parsed,
                fetchedAtMillis = now,
                fromCache = false
            )
        }

        networkResult.getOrElse { error ->
            val friendly = when (error) {
                is IOException -> "Sin conexión a internet. Mostrando la copia guardada si existe."
                else -> error.message ?: "No se pudo consultar el historial en GitHub."
            }
            AppLog.warn("changelog", "fallo al consultar releases tipo=${error.javaClass.simpleName}")
            if (cached != null) {
                cached.copy(errorMessage = friendly)
            } else {
                ReleaseFeedResult(
                    releases = emptyList(),
                    fetchedAtMillis = 0L,
                    fromCache = true,
                    errorMessage = friendly
                )
            }
        }
    }

    suspend fun findReleaseForVersion(context: Context, version: String): ReleaseEntry? {
        val feed = getReleases(context, forceRefresh = false)
        return feed.releases.firstOrNull { compareVersions(it.version, version) == 0 }
    }

    private fun saveCache(context: Context, releases: List<ReleaseEntry>, fetchedAt: Long) {
        runCatching {
            val arr = JSONArray()
            releases.forEach { entry ->
                arr.put(
                    JSONObject().apply {
                        put("tag_name", entry.tagName)
                        put("name", entry.title)
                        put("body", entry.body)
                        put("published_at", entry.publishedAt)
                        put("html_url", entry.htmlUrl)
                        put("prerelease", entry.isPrerelease)
                        put("draft", false)
                    }
                )
            }
            val root = JSONObject().apply {
                put("fetched_at", fetchedAt)
                put("releases", arr)
            }
            File(context.filesDir, CACHE_FILE_NAME).writeText(root.toString())
        }
    }

    private fun parseReleasesArray(array: JSONArray?): List<ReleaseEntry> {
        if (array == null) return emptyList()
        val list = mutableListOf<ReleaseEntry>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            if (item.optBoolean("draft", false)) continue
            val tag = item.optString("tag_name").trim()
            if (tag.isBlank()) continue
            val version = tag.removePrefix("v").removePrefix("V")
            val rawTitle = item.optString("name").trim()
            val cleanTitle = if (rawTitle.equals(tag, ignoreCase = true) || rawTitle.equals(version, ignoreCase = true)) {
                ""
            } else {
                rawTitle
            }
            list += ReleaseEntry(
                tagName = tag,
                version = version,
                title = cleanTitle,
                body = item.optString("body").trim(),
                publishedAt = item.optString("published_at").trim(),
                htmlUrl = item.optString("html_url").trim(),
                isPrerelease = item.optBoolean("prerelease", false)
            )
        }
        return list
    }

    /** Compara dos versiones semánticas (`> 0` si [candidate] es mayor, `0` si son iguales). */
    fun compareVersions(candidate: String, current: String): Int {
        fun parts(v: String) = v.removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .split(".")
            .map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    /** Formatea una fecha ISO-8601 de GitHub (`2026-12-28T23:45:00Z`) en español (`28 dic 2026`). */
    fun formatReleaseDateEs(isoDate: String): String {
        if (isoDate.isBlank()) return ""
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val parsed = parser.parse(isoDate.take(19)) ?: return ""
            SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("es-MX")).format(parsed)
        }.getOrDefault("")
    }

    fun formatCacheTimestampEs(millis: Long): String {
        if (millis <= 0L) return ""
        return SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("es-MX")).format(Date(millis))
    }
}
