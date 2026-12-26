package com.example.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.logging.AppLog
import java.util.concurrent.TimeUnit

/** Revisión diaria y discreta de actualizaciones desde GitHub Releases. */
object UpdateCheckScheduler {
    private const val WORK_NAME = "copiloto_nx_update_check_daily"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(30, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .build()
        // KEEP evita reiniciar el ciclo diario cada vez que se abre la app.
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        AppLog.log("actualizaciones", "revisión diaria en segundo plano programada")
    }
}

class UpdateCheckWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        AppLog.init(ctx)
        AppLog.log("actualizaciones", "revisión automática iniciada")
        val result = UpdateManager.check()
        val info = result.getOrElse { error ->
            AppLog.warn(
                "actualizaciones",
                "revisión automática falló tipo=${error.javaClass.simpleName}"
            )
            return Result.retry()
        }
        val prefs = ctx.getSharedPreferences("copiloto_nx", Context.MODE_PRIVATE)
        if (info == null) {
            prefs.edit().remove(KEY_LAST_NOTIFIED).apply()
            AppLog.log("actualizaciones", "revisión automática sin novedad")
            return Result.success()
        }
        if (prefs.getString(KEY_LAST_NOTIFIED, null) == info.version) {
            AppLog.log("actualizaciones", "versión ${info.version} ya notificada; sin repetir")
            return Result.success()
        }
        if (!canNotify(ctx)) {
            // No marcamos como notificada: si el usuario concede el permiso,
            // la siguiente revisión todavía puede avisarle.
            AppLog.warn("actualizaciones", "hay versión ${info.version}, pero notificaciones no permitidas")
            return Result.success()
        }
        showNotification(ctx, info.version)
        prefs.edit().putString(KEY_LAST_NOTIFIED, info.version).apply()
        AppLog.log("actualizaciones", "notificación de versión ${info.version} mostrada")
        return Result.success()
    }

    private fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun showNotification(context: Context, version: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Actualizaciones de Copiloto NX",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avisa cuando hay una versión nueva de Copiloto NX."
            }
            context.getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATES, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Actualización disponible")
            .setContentText("Copiloto NX $version ya está lista para descargar.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Copiloto NX $version ya está lista. Toca para abrir Actualizaciones.")
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val EXTRA_OPEN_UPDATES = "open_updates"
        private const val CHANNEL_ID = "copiloto_nx_updates"
        private const val NOTIFICATION_ID = 4096
        private const val KEY_LAST_NOTIFIED = "update_last_notified_version"
    }
}
