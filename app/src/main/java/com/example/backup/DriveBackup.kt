package com.example.backup

import android.content.Context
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
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Respaldo automático diario en Google Drive.
 *
 * Estado: la estructura queda lista (WorkManager diario, UI de conexión y
 * generación del JSON), pero subir a Drive requiere OAuth de Google con un
 * cliente Android creado por Nando en Google Cloud Console:
 * 1) Crear proyecto en console.cloud.google.com y habilitar Google Drive API.
 * 2) Pantalla de consentimiento OAuth (externa, app "Copiloto NX").
 * 3) Credencial OAuth tipo Android con paquete com.cloudnx.copiloto y el
 *    SHA-1 de la llave de firma que se use para compilar.
 * 4) Alcance recomendado: drive.appdata (carpeta privada de la app).
 * Sin ese cliente no se inventa ningún client ID ni se piden contraseñas.
 * Mientras tanto, el trabajador genera el JSON diario en almacenamiento
 * privado y el respaldo manual con selector sigue siendo el fallback.
 * Las fotos de documentos/recibos no viajan en el JSON, solo metadatos.
 */
object DriveBackup {
    private const val PREFS = "drive_backup"
    private const val KEY_AUTO = "auto_daily"
    private const val KEY_CONNECTED = "connected"
    private const val WORK_NAME = "copiloto-drive-daily-backup"

    fun isAutoEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_AUTO, false)

    fun isConnected(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_CONNECTED, false)

    fun setAutoEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_AUTO, enabled).apply()
        val wm = WorkManager.getInstance(context)
        if (enabled) {
            val request = PeriodicWorkRequestBuilder<DriveBackupWorker>(1, TimeUnit.DAYS)
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .build()
            wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
        } else {
            wm.cancelUniqueWork(WORK_NAME)
        }
    }
}

class DriveBackupWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return runCatching {
            val ctx = applicationContext
            val db = BikerlyDatabase.getInstance(ctx)
            val repo = BikerlyRepository(db.bikerlyDao(), PreferencesManager(ctx), PrivateImageStorage(ctx))
            val json = repo.exportBackupJson()
            // Copia local diaria lista para subir cuando OAuth esté conectado.
            val dir = File(ctx.filesDir, "drive-backup").apply { mkdirs() }
            File(dir, "copiloto-nx-respaldo.json").writeText(json)
            // TODO(Nando/Google Cloud): con OAuth drive.appdata conectado,
            // subir este JSON a la carpeta privada de la app en Drive.
            Result.success()
        }.getOrElse { Result.retry() }
    }
}
