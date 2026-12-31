package com.example.backup

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.BuildConfig
import com.example.data.BikerlyDatabase
import com.example.data.BikerlyRepository
import com.example.data.PreferencesManager
import com.example.data.PrivateImageStorage
import com.example.logging.AppLog
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Respaldo real en Google Drive, carpeta privada de la app (appDataFolder).
 *
 * - Guarda respaldos por dispositivo con metadatos (`deviceName`, `deviceId`, `appVersion`)
 *   sin sobrescribir copias de otros dispositivos.
 * - Mantiene compatibilidad total con respaldos heredados (`copiloto-nx-respaldo.json`).
 * - Permite listar el historial en la nube y descargar cualquier respaldo (o el más reciente)
 *   para mostrar vista previa antes de reemplazar datos locales. Nunca restaura en silencio.
 */
object DriveBackup {
    const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val LEGACY_FILE_NAME = "copiloto-nx-respaldo.json"
    private const val FILE_PREFIX = "copiloto-nx-backup-"
    private const val PREFS = "drive_backup"
    private const val KEY_AUTO = "auto_daily"
    private const val KEY_CONNECTED = "connected"
    private const val KEY_EMAIL = "account_email"
    private const val KEY_LAST_BACKUP = "last_backup_at"
    private const val KEY_LAST_RESTORE = "last_restore_at"
    private const val KEY_LAST_STATUS = "last_status"
    private const val KEY_DEVICE_ID = "device_uuid"
    private const val WORK_NAME = "copiloto-drive-daily-backup"

    private val uploadInProgress = java.util.concurrent.atomic.AtomicBoolean(false)

    class AuthRequiredException : Exception("Conecta Google Drive para continuar")
    class DriveException(message: String) : Exception(message)

    const val ACCESS_BLOCKED_MESSAGE =
        "Google bloqueó el acceso (403). La app sigue en pruebas: agrega esta cuenta como usuario de prueba en Google Cloud o espera la verificación de Google. No es tu contraseña ni un secreto de la app."

    /** Mensaje claro y sin datos sensibles para errores de autorización/Drive. */
    fun friendlyError(error: Throwable): String {
        if (error is kotlinx.coroutines.CancellationException) {
            return "Subida cancelada. Tus respaldos previos siguen intactos."
        }
        val raw = (error.message ?: "").lowercase()
        val blocked = error is DriveException && (
            raw.contains("403") || raw.contains("access_denied") ||
                raw.contains("access blocked") || raw.contains("acceso bloqueado") ||
                raw.contains("test user") || raw.contains("usuario de prueba") ||
                raw.contains("verification") || raw.contains("verificación")
            )
        val authBlocked = raw.contains("access_denied") || raw.contains("403") ||
            raw.contains("developer_error") || raw.contains("not authorized") ||
            raw.contains("permission denied")
        return when {
            blocked || authBlocked -> ACCESS_BLOCKED_MESSAGE
            error is AuthRequiredException -> "Conecta Google Drive para continuar"
            error is DriveException -> error.message ?: "Drive no respondió"
            error is IOException -> "Sin conexión con Drive. Puedes reintentar cuando tengas red."
            else -> "No se pudo completar la acción en Drive. Tu historial sigue intacto."
        }
    }

    data class DriveState(
        val connected: Boolean,
        val email: String?,
        val autoEnabled: Boolean,
        val lastBackupAt: Long,
        val lastRestoreAt: Long,
        val lastStatus: String?
    )

    data class CloudBackupEntry(
        val fileId: String,
        val name: String,
        val modifiedTimeMillis: Long,
        val sizeBytes: Long,
        val deviceName: String,
        val deviceId: String,
        val appVersion: String,
        val isCurrentDevice: Boolean
    )

    data class BackupPreview(
        val entry: CloudBackupEntry?,
        val rawJson: String,
        val bikeCount: Int,
        val primaryBikeName: String?,
        val odometerKm: Double?,
        val fuelCount: Int,
        val tripCount: Int,
        val serviceCount: Int,
        val reminderCount: Int,
        val expenseCount: Int,
        val documentCount: Int,
        val exportedAtMillis: Long
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun currentDeviceName(): String {
        val mfg = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val combined = when {
            model.startsWith(mfg, ignoreCase = true) -> model
            mfg.isNotBlank() && model.isNotBlank() -> "$mfg $model"
            else -> model.ifBlank { mfg }.ifBlank { "Dispositivo Android" }
        }
        return combined.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }

    fun deviceId(context: Context): String {
        val p = prefs(context)
        val existing = p.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString().take(12)
        p.edit().putString(KEY_DEVICE_ID, generated).apply()
        return generated
    }

    fun state(context: Context): DriveState {
        val p = prefs(context)
        return DriveState(
            connected = p.getBoolean(KEY_CONNECTED, false),
            email = p.getString(KEY_EMAIL, null),
            autoEnabled = p.getBoolean(KEY_AUTO, false),
            lastBackupAt = p.getLong(KEY_LAST_BACKUP, 0L),
            lastRestoreAt = p.getLong(KEY_LAST_RESTORE, 0L),
            lastStatus = p.getString(KEY_LAST_STATUS, null)
        )
    }

    fun isAutoEnabled(context: Context): Boolean = state(context).autoEnabled
    fun isConnected(context: Context): Boolean = state(context).connected

    fun setAutoEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO, enabled).apply()
        val wm = WorkManager.getInstance(context.applicationContext)
        if (enabled) {
            val request = PeriodicWorkRequestBuilder<DriveBackupWorker>(1, TimeUnit.DAYS)
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .build()
            wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
            AppLog.log("drive", "respaldo diario activado")
        } else {
            wm.cancelUniqueWork(WORK_NAME)
            AppLog.log("drive", "respaldo diario desactivado")
        }
    }

    fun authorizationRequest(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(SCOPE)))
            .build()

    suspend fun requestAuthorization(context: Context): AuthorizationResult =
        Identity.getAuthorizationClient(context).authorize(authorizationRequest()).awaitTask()

    fun resultFromIntent(context: Context, data: Intent?): AuthorizationResult =
        Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)

    /** Completa la conexión con un resultado ya autorizado y guarda la cuenta. */
    suspend fun completeConnection(context: Context, result: AuthorizationResult): DriveState {
        val token = result.accessToken?.takeIf { it.isNotBlank() }
            ?: throw AuthRequiredException()
        if (result.grantedScopes.isNotEmpty() && SCOPE !in result.grantedScopes) {
            throw DriveException("No se concedió el permiso privado de Drive")
        }
        val email = fetchAccountEmail(token)
        prefs(context).edit()
            .putBoolean(KEY_CONNECTED, true)
            .putString(KEY_EMAIL, email)
            .putString(KEY_LAST_STATUS, "Conectado")
            .apply()
        AppLog.log("drive", "cuenta conectada alcance=appdata")
        if (isAutoEnabled(context)) setAutoEnabled(context, true)
        return state(context)
    }

    suspend fun disconnect(context: Context): DriveState {
        setAutoEnabled(context, false)
        prefs(context).edit()
            .putBoolean(KEY_CONNECTED, false)
            .remove(KEY_EMAIL)
            .putString(KEY_LAST_STATUS, "Desconectado")
            .apply()
        AppLog.log("drive", "cuenta desconectada localmente; revocación manual disponible en cuenta Google")
        return state(context)
    }

    /**
     * Sube un respaldo nuevo identificado por dispositivo, fecha y versión de la app.
     * Evita subidas duplicadas simultáneas y maneja cancelaciones/reintentos sin perder historial.
     */
    suspend fun backupNow(context: Context, json: String): DriveState {
        if (!uploadInProgress.compareAndSet(false, true)) {
            throw DriveException("Ya hay una subida en curso; espera a que termine para evitar duplicados.")
        }
        return try {
            val token = accessToken(context)
            val devId = deviceId(context)
            val devName = currentDeviceName()
            uploadDeviceSnapshot(token, json, devId, devName, BuildConfig.VERSION_NAME)
            prefs(context).edit()
                .putLong(KEY_LAST_BACKUP, System.currentTimeMillis())
                .putString(KEY_LAST_STATUS, "Respaldo guardado en Drive ($devName)")
                .apply()
            AppLog.log("drive", "respaldo subido bytes=${json.toByteArray(Charsets.UTF_8).size}")
            state(context)
        } catch (e: kotlinx.coroutines.CancellationException) {
            prefs(context).edit()
                .putString(KEY_LAST_STATUS, "Subida cancelada. Tus respaldos previos siguen intactos.")
                .apply()
            AppLog.log("drive", "respaldo cancelado; historial previo intacto")
            throw e
        } catch (e: Exception) {
            recordError(context, "respaldo", e)
            throw e
        } finally {
            uploadInProgress.set(false)
        }
    }

    /** Lista el historial de respaldos en la nube (por dispositivo y heredados), más reciente primero. */
    suspend fun listCloudBackups(context: Context): List<CloudBackupEntry> {
        return try {
            val token = accessToken(context)
            val currentDevId = deviceId(context)
            fetchCloudBackups(token, currentDevId)
        } catch (e: Exception) {
            recordError(context, "historial", e)
            throw e
        }
    }

    /** Descarga un respaldo específico y construye su vista previa sin sobrescribir datos locales. */
    suspend fun downloadBackupForPreview(context: Context, entry: CloudBackupEntry): BackupPreview {
        return try {
            val token = accessToken(context)
            val text = download(token, entry.fileId)
            parseBackupPreview(text, entry)
        } catch (e: Exception) {
            recordError(context, "vista previa", e)
            throw e
        }
    }

    /** Descarga el respaldo más reciente disponible en Drive para mostrar vista previa antes de restaurar. */
    suspend fun downloadLatestForPreview(context: Context): BackupPreview {
        return try {
            val token = accessToken(context)
            val currentDevId = deviceId(context)
            val list = fetchCloudBackups(token, currentDevId)
            val latest = list.firstOrNull()
                ?: throw DriveException("Todavía no hay respaldos guardados en Drive")
            val text = download(token, latest.fileId)
            parseBackupPreview(text, latest)
        } catch (e: Exception) {
            recordError(context, "descarga", e)
            throw e
        }
    }

    /** Marca localmente la fecha de restauración tras confirmación explícita del usuario. */
    fun markRestored(context: Context, deviceLabel: String? = null) {
        prefs(context).edit()
            .putLong(KEY_LAST_RESTORE, System.currentTimeMillis())
            .putString(
                KEY_LAST_STATUS,
                if (!deviceLabel.isNullOrBlank()) "Restaurado desde $deviceLabel" else "Respaldo de Drive restaurado"
            )
            .apply()
    }

    /** Mantiene compatibilidad directa con llamadas anteriores. */
    suspend fun downloadLatest(context: Context): String {
        val preview = downloadLatestForPreview(context)
        markRestored(context, preview.entry?.deviceName)
        return preview.rawJson
    }

    /** Parsea un JSON de respaldo para construir una vista previa legible antes de restaurar. */
    fun parseBackupPreview(rawJson: String, entry: CloudBackupEntry? = null): BackupPreview {
        val root = JSONObject(rawJson)
        val bikesArr = root.optJSONArray("bikes")
        val primaryBike = root.optJSONObject("bike") ?: bikesArr?.optJSONObject(0)
        val bikeCount = when {
            bikesArr != null && bikesArr.length() > 0 -> bikesArr.length()
            primaryBike != null -> 1
            else -> 0
        }
        val bikeName = primaryBike?.let { b ->
            val nick = b.optString("nickname").trim()
            val brandModel = listOf(b.optString("brand"), b.optString("model"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
            nick.ifBlank { brandModel }.ifBlank { null }
        }
        val odometer = primaryBike?.optDouble("odometerKm")?.takeIf { !it.isNaN() && it >= 0.0 }
        return BackupPreview(
            entry = entry,
            rawJson = rawJson,
            bikeCount = bikeCount,
            primaryBikeName = bikeName,
            odometerKm = odometer,
            fuelCount = root.optJSONArray("fuelLogs")?.length() ?: 0,
            tripCount = root.optJSONArray("trips")?.length() ?: 0,
            serviceCount = root.optJSONArray("serviceLogs")?.length() ?: 0,
            reminderCount = root.optJSONArray("reminders")?.length() ?: 0,
            expenseCount = root.optJSONArray("expenses")?.length() ?: 0,
            documentCount = root.optJSONArray("documents")?.length() ?: 0,
            exportedAtMillis = root.optLong("exportedAtMillis", entry?.modifiedTimeMillis ?: 0L)
        )
    }

    private suspend fun accessToken(context: Context): String {
        val result = requestAuthorization(context)
        if (result.hasResolution()) {
            prefs(context).edit().putBoolean(KEY_CONNECTED, false).apply()
            throw AuthRequiredException()
        }
        return result.accessToken?.takeIf { it.isNotBlank() } ?: throw AuthRequiredException()
    }

    private fun recordError(context: Context, action: String, error: Throwable) {
        val message = friendlyError(error)
        prefs(context).edit().putString(KEY_LAST_STATUS, message).apply()
        val blocked = message == ACCESS_BLOCKED_MESSAGE
        AppLog.warn(
            "drive",
            "$action falló tipo=${error.javaClass.simpleName} accesoBloqueado=$blocked"
        )
    }

    private suspend fun fetchAccountEmail(token: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val body = http(
                method = "GET",
                url = "https://www.googleapis.com/drive/v3/about?fields=user(emailAddress)",
                token = token
            )
            JSONObject(body).optJSONObject("user")?.optString("emailAddress")?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private suspend fun fetchCloudBackups(
        token: String,
        currentDeviceId: String
    ): List<CloudBackupEntry> = withContext(Dispatchers.IO) {
        val query = URLEncoder.encode(
            "'appDataFolder' in parents and trashed = false",
            "UTF-8"
        )
        val body = http(
            method = "GET",
            url = "https://www.googleapis.com/drive/v3/files?q=$query&spaces=appDataFolder" +
                "&fields=files(id,name,modifiedTime,size,appProperties)&orderBy=modifiedTime%20desc&pageSize=20",
            token = token
        )
        val files = JSONObject(body).optJSONArray("files") ?: return@withContext emptyList()
        val list = mutableListOf<CloudBackupEntry>()
        for (i in 0 until files.length()) {
            val f = files.optJSONObject(i) ?: continue
            val id = f.optString("id").trim()
            val name = f.optString("name").trim()
            if (id.isBlank() || (!name.endsWith(".json", ignoreCase = true) && name != LEGACY_FILE_NAME)) continue
            val props = f.optJSONObject("appProperties")
            val devName = props?.optString("deviceName")?.takeIf { it.isNotBlank() }
                ?: if (name == LEGACY_FILE_NAME) "Respaldo anterior" else "Dispositivo Android"
            val devId = props?.optString("deviceId").orEmpty()
            val appVer = props?.optString("appVersion")?.takeIf { it.isNotBlank() } ?: "—"
            val modifiedMs = parseDriveIsoMillis(f.optString("modifiedTime"))
            val sizeBytes = f.optString("size").toLongOrNull() ?: f.optLong("size", 0L)
            list += CloudBackupEntry(
                fileId = id,
                name = name,
                modifiedTimeMillis = modifiedMs,
                sizeBytes = sizeBytes,
                deviceName = devName,
                deviceId = devId,
                appVersion = appVer,
                isCurrentDevice = devId.isNotBlank() && devId == currentDeviceId
            )
        }
        list
    }

    private suspend fun uploadDeviceSnapshot(
        token: String,
        json: String,
        deviceId: String,
        deviceName: String,
        appVersion: String
    ) = withContext(Dispatchers.IO) {
        val slug = deviceName.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(24)
            .ifBlank { "android" }
        val fileName = "${FILE_PREFIX}${slug}-${System.currentTimeMillis()}.json"
        val boundary = "copiloto-nx-${System.currentTimeMillis()}"
        val metadata = JSONObject().apply {
            put("name", fileName)
            put("parents", org.json.JSONArray().put("appDataFolder"))
            put("mimeType", "application/json")
            put(
                "appProperties",
                JSONObject().apply {
                    put("deviceId", deviceId)
                    put("deviceName", deviceName.take(64))
                    put("appVersion", appVersion.take(24))
                    put("backupFormat", "copiloto_nx_device")
                }
            )
        }.toString()
        val payload = buildString {
            append("--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadata)
            append("\r\n--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(json)
            append("\r\n--$boundary--\r\n")
        }
        http(
            method = "POST",
            url = "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,modifiedTime",
            token = token,
            body = payload.toByteArray(Charsets.UTF_8),
            contentType = "multipart/related; boundary=$boundary"
        )
    }

    private suspend fun download(token: String, fileId: String): String = withContext(Dispatchers.IO) {
        http(
            method = "GET",
            url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media",
            token = token
        )
    }

    private fun parseDriveIsoMillis(iso: String): Long {
        if (iso.isBlank()) return 0L
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            parser.parse(iso.take(19))?.time ?: 0L
        }.getOrDefault(0L)
    }

    private fun http(
        method: String,
        url: String,
        token: String,
        body: ByteArray? = null,
        contentType: String? = null
    ): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 20_000
            readTimeout = 30_000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
            if (contentType != null) setRequestProperty("Content-Type", contentType)
            if (body != null) {
                doOutput = true
                setFixedLengthStreamingMode(body.size)
            }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                AppLog.warn("drive", "http=$code")
                throw DriveException(
                    when (code) {
                        401 -> "Drive rechazó el permiso; vuelve a conectar"
                        403 -> ACCESS_BLOCKED_MESSAGE
                        404 -> "No se encontró el respaldo en Drive"
                        429 -> "Drive pidió esperar; inténtalo más tarde"
                        else -> "Drive respondió con error $code"
                    }
                )
            }
            return text
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { value -> if (cont.isActive) cont.resume(value) }
        addOnFailureListener { error -> if (cont.isActive) cont.resumeWithException(error) }
        addOnCanceledListener { cont.cancel() }
    }
}

class DriveBackupWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (!DriveBackup.isConnected(ctx) || !DriveBackup.isAutoEnabled(ctx)) {
            return Result.success()
        }
        return try {
            val db = BikerlyDatabase.getInstance(ctx)
            val repo = BikerlyRepository(db.bikerlyDao(), PreferencesManager(ctx), PrivateImageStorage(ctx))
            DriveBackup.backupNow(ctx, repo.exportBackupJson())
            Result.success()
        } catch (e: DriveBackup.AuthRequiredException) {
            AppLog.warn("drive", "respaldo diario requiere reconectar")
            Result.failure()
        } catch (e: IOException) {
            AppLog.warn("drive", "respaldo diario sin conexión; se reintentará")
            Result.retry()
        } catch (e: Exception) {
            AppLog.warn("drive", "respaldo diario falló tipo=${e.javaClass.simpleName}")
            Result.retry()
        }
    }
}
