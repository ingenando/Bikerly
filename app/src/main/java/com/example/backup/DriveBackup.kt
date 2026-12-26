package com.example.backup

import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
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
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Respaldo real en Google Drive, carpeta privada de la app (appDataFolder).
 *
 * Autorización moderna con AuthorizationClient y un solo alcance:
 * https://www.googleapis.com/auth/drive.appdata
 * El cliente OAuth Android se reconoce por paquete + SHA-1 de firma; no hay
 * client secret en la app ni en el repositorio. El JSON es el mismo formato
 * del respaldo manual. Las fotos de documentos/recibos no viajan en el JSON.
 */
object DriveBackup {
    const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val FILE_NAME = "copiloto-nx-respaldo.json"
    private const val PREFS = "drive_backup"
    private const val KEY_AUTO = "auto_daily"
    private const val KEY_CONNECTED = "connected"
    private const val KEY_EMAIL = "account_email"
    private const val KEY_LAST_BACKUP = "last_backup_at"
    private const val KEY_LAST_RESTORE = "last_restore_at"
    private const val KEY_LAST_STATUS = "last_status"
    private const val WORK_NAME = "copiloto-drive-daily-backup"

    class AuthRequiredException : Exception("Conecta Google Drive para continuar")
    class DriveException(message: String) : Exception(message)

    const val ACCESS_BLOCKED_MESSAGE =
        "Google bloqueó el acceso (403). La app sigue en pruebas: agrega esta cuenta como usuario de prueba en Google Cloud o espera la verificación de Google. No es tu contraseña ni un secreto de la app."

    /** Mensaje claro y sin datos sensibles para errores de autorización/Drive. */
    fun friendlyError(error: Throwable): String {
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
            error is IOException -> "Sin conexión con Drive"
            else -> "No se pudo completar la acción en Drive"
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

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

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
        // La versión de Play Services usada no expone una API de revocación
        // compatible en AuthorizationClient. Desconectar limpia el estado
        // local y cancela el respaldo diario; el permiso puede revocarse
        // manualmente desde la cuenta de Google si el usuario lo desea.
        setAutoEnabled(context, false)
        prefs(context).edit()
            .putBoolean(KEY_CONNECTED, false)
            .remove(KEY_EMAIL)
            .putString(KEY_LAST_STATUS, "Desconectado")
            .apply()
        AppLog.log("drive", "cuenta desconectada localmente; revocación manual disponible en cuenta Google")
        return state(context)
    }

    suspend fun backupNow(context: Context, json: String): DriveState {
        return try {
            val token = accessToken(context)
            upload(token, json)
            prefs(context).edit()
                .putLong(KEY_LAST_BACKUP, System.currentTimeMillis())
                .putString(KEY_LAST_STATUS, "Respaldo guardado en Drive")
                .apply()
            AppLog.log("drive", "respaldo subido bytes=${json.toByteArray(Charsets.UTF_8).size}")
            state(context)
        } catch (e: Exception) {
            recordError(context, "respaldo", e)
            throw e
        }
    }

    suspend fun downloadLatest(context: Context): String {
        return try {
            val token = accessToken(context)
            val file = findBackupFile(token)
                ?: throw DriveException("Todavía no hay respaldo en Drive")
            val text = download(token, file.id)
            prefs(context).edit()
                .putLong(KEY_LAST_RESTORE, System.currentTimeMillis())
                .putString(KEY_LAST_STATUS, "Último respaldo descargado")
                .apply()
            AppLog.log("drive", "respaldo descargado bytes=${text.toByteArray(Charsets.UTF_8).size}")
            text
        } catch (e: Exception) {
            recordError(context, "restauración", e)
            throw e
        }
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

    private data class DriveFile(val id: String)

    private suspend fun fetchAccountEmail(token: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val body = http(
                method = "GET",
                url = "https://www.googleapis.com/drive/v3/about?fields=user(emailAddress)",
                token = token
            )
            Regex("\"emailAddress\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.getOrNull(1)
        }.getOrNull()
    }

    private suspend fun findBackupFile(token: String): DriveFile? = withContext(Dispatchers.IO) {
        val query = URLEncoder.encode(
            "name = '$FILE_NAME' and 'appDataFolder' in parents and trashed = false",
            "UTF-8"
        )
        val body = http(
            method = "GET",
            url = "https://www.googleapis.com/drive/v3/files?q=$query&spaces=appDataFolder" +
                "&fields=files(id,name,modifiedTime,size)&orderBy=modifiedTime%20desc&pageSize=1",
            token = token
        )
        val id = Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.getOrNull(1)
        id?.let { DriveFile(it) }
    }

    private suspend fun upload(token: String, json: String) {
        val existing = findBackupFile(token)
        withContext(Dispatchers.IO) {
            if (existing != null) {
                http(
                    method = "PATCH",
                    url = "https://www.googleapis.com/upload/drive/v3/files/${existing.id}?uploadType=media",
                    token = token,
                    body = json.toByteArray(Charsets.UTF_8),
                    contentType = "application/json; charset=UTF-8"
                )
            } else {
                val boundary = "copiloto-nx-${System.currentTimeMillis()}"
                val metadata = "{\"name\":\"$FILE_NAME\",\"parents\":[\"appDataFolder\"],\"mimeType\":\"application/json\"}"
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
        }
    }

    private suspend fun download(token: String, fileId: String): String = withContext(Dispatchers.IO) {
        http(
            method = "GET",
            url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media",
            token = token
        )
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
