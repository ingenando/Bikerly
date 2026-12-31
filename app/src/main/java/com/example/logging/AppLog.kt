package com.example.logging

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Registro local privado y exportable para diagnosticar fallos.
 * Nunca guarda coordenadas, placas, correos, tokens ni contraseñas.
 */
object AppLog {
    enum class Level { INFO, WARN, ERROR }

    private const val MAX_BYTES = 512 * 1024
    private const val KEEP_BYTES = 256 * 1024
    @Volatile private var logFile: File? = null
    @Volatile private var headerWrittenForProcess = false
    private val lastThrottledAt = ConcurrentHashMap<String, Long>()

    fun init(context: Context) {
        val appContext = context.applicationContext
        synchronized(this) {
            if (logFile == null) {
                val dir = File(appContext.filesDir, "logs").apply { mkdirs() }
                logFile = File(dir, "copiloto-nx.log").apply {
                    // Create on app start so export is never a 0-byte surprise.
                    if (!exists()) createNewFile()
                }
            }
        }
        if (!headerWrittenForProcess) {
            headerWrittenForProcess = true
            log("app", "inicio proceso")
            logEnvironment(appContext)
        }
    }

    private fun header(context: Context, detailed: Boolean = false): String {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())
        return buildString {
            appendLine("===== Copiloto NX · registro de diagnóstico =====")
            appendLine("fecha=$now")
            appendLine("app=${BuildConfig.APPLICATION_ID} version=${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("android=${Build.VERSION.RELEASE} sdk=${Build.VERSION.SDK_INT}")
            appendLine("dispositivo=${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine(
                if (detailed) "privacidad=detallado activado por el usuario (puede incluir coordenadas); sin placas, correos, tokens ni contraseñas"
                else "privacidad=sin coordenadas, placas, correos, tokens ni contraseñas"
            )
            appendLine("================================================")
        }
    }

    fun logEnvironment(context: Context) {
        runCatching {
            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val background = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
            } else true
            val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
            val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val batteryUnrestricted = power?.isIgnoringBatteryOptimizations(context.packageName) ?: false
            log(
                "entorno",
                "ubicacionPrecisa=$fine ubicacionAproximada=$coarse ubicacionSiempre=$background " +
                    "notificaciones=$notifications bateriaSinRestriccion=$batteryUnrestricted"
            )
        }
    }

    fun log(event: String, detail: String = "", level: Level = Level.INFO) {
        val file = logFile ?: return
        runCatching {
            synchronized(this) {
                rotateIfNeeded(file)
                val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                // Write + flush + sync per event: a freeze/kill right after
                // the event must not lose it (scroll bug left no trace).
                java.io.FileOutputStream(file, true).use { out ->
                    out.write("$time ${level.name} [$event] ${sanitize(detail)}\n".toByteArray(Charsets.UTF_8))
                    out.flush()
                    runCatching { out.fd.sync() }
                }
            }
        }
    }

    fun warn(event: String, detail: String = "") = log(event, detail, Level.WARN)
    fun error(event: String, detail: String = "") = log(event, detail, Level.ERROR)

    fun logThrottled(key: String, intervalMs: Long, event: String, detail: String = "", level: Level = Level.INFO) {
        val now = System.currentTimeMillis()
        val last = lastThrottledAt[key] ?: 0L
        if (now - last < intervalMs) return
        lastThrottledAt[key] = now
        log(event, detail, level)
    }

    fun crash(error: Throwable) {
        val sw = StringWriter()
        error.printStackTrace(PrintWriter(sw))
        val stack = sw.toString().lineSequence().take(28).joinToString(" | ")
        log("crash", stack, Level.ERROR)
    }

    private fun appendRaw(text: String) {
        val file = logFile ?: return
        runCatching {
            synchronized(this) {
                rotateIfNeeded(file)
                file.appendText(sanitize(text, Int.MAX_VALUE))
                if (!text.endsWith("\n")) file.appendText("\n")
            }
        }
    }

    private fun rotateIfNeeded(file: File) {
        if (file.exists() && file.length() > MAX_BYTES) {
            val tail = file.readText().takeLast(KEEP_BYTES)
            file.writeText("[registro rotado: se conserva la parte reciente]\n$tail")
        }
    }

    fun isDetailedEnabled(context: Context): Boolean =
        context.getSharedPreferences("copiloto_nx", Context.MODE_PRIVATE)
            .getBoolean("diagnostic_detailed", false)

    fun exportText(context: Context, detailedOverride: Boolean? = null): String {
        init(context)
        log("diagnostico", "exportación solicitada detallado=${detailedOverride ?: isDetailedEnabled(context)}")
        logEnvironment(context)
        val detailed = detailedOverride ?: isDetailedEnabled(context)
        val raw = logFile?.takeIf { it.exists() }?.readText().orEmpty()
        // Un solo encabezado: se quitan encabezados viejos por proceso.
        val body = raw.replace(Regex("(?m)^===== Copiloto NX.*?(^=+$\n)?", RegexOption.DOT_MATCHES_ALL), "")
            .replace(Regex("(?m)^(fecha|app|android|dispositivo|privacidad)=.*\n"), "")
            .trim().ifBlank { "Sin registros todavía." }
        val text = header(context, detailed) + body + "\n"
        return if (detailed) sanitizeSecretsOnly(text) else sanitize(text, Int.MAX_VALUE)
    }

    fun exportTo(context: Context, uri: Uri): Boolean = runCatching {
        val bytes = exportText(context).toByteArray(Charsets.UTF_8)
        check(bytes.isNotEmpty()) { "registro vacío" }
        // "wt" trunca destinos existentes; sin esto algunos proveedores
        // dejaban el archivo en 0 bytes al compartir/exportar.
        context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
            out.write(bytes); out.flush()
        } ?: return false
        log("diagnostico", "registro exportado bytes=${bytes.size}")
        true
    }.onFailure { log("diagnostico", "exportación falló tipo=${it.javaClass.simpleName}", Level.WARN) }.getOrDefault(false)

    /** Archivo temporal para compartir; nunca meter el log completo en EXTRA_TEXT. */
    fun exportShareFile(context: Context): File {
        val dir = File(context.cacheDir, "diagnostics").apply { mkdirs() }
        val now = System.currentTimeMillis()
        // Nombre único: un correo/app que lea el adjunto con pereza no debe
        // terminar leyendo el registro de un compartido posterior.
        val file = File(dir, "copiloto-nx-registro-$now.txt")
        val tmp = File(dir, ".copiloto-nx-registro-$now.tmp")
        val bytes = exportText(context).toByteArray(Charsets.UTF_8)
        check(bytes.isNotEmpty()) { "registro vacío" }
        tmp.writeBytes(bytes)
        check(tmp.renameTo(file)) { "no se pudo preparar el registro" }
        // Solo se limpian adjuntos viejos; borrar el anterior de inmediato
        // podría dejar sin archivo a un destino que aún no lo leyó.
        dir.listFiles()
            ?.filter { it != file && it.name.startsWith("copiloto-nx-registro") && now - it.lastModified() > 24L * 60L * 60L * 1000L }
            ?.forEach { runCatching { it.delete() } }
        log("diagnostico", "archivo para compartir listo bytes=${bytes.size}")
        return file
    }

    fun sanitizeSecretsOnly(raw: String): String = raw
        .replace(Regex("""(?i)\b(lat|lon|lng)\s*=\s*-?\d{1,3}\.\d+"""), "$1=[omitido]")
        .replace(Regex("""-?\d{1,3}\.\d{4,}\s*,\s*-?\d{1,3}\.\d{4,}"""), "[coordenadas omitidas]")
        .replace(Regex("""\b\d{1,3}\.\d{4,}°[NSEO]\b"""), "[coordenada omitida]")
        .replace(Regex("""[\w.+-]+@[\w-]+\.[\w.-]+"""), "[correo omitido]")
        .replace(Regex("""(?i)(token|password|contraseña|secret|authorization)\s*[:=]\s*\S+"""), "$1=[omitido]")
        .replace(Regex("""\b[A-Za-z0-9+/=_-]{64,}\b"""), "[valor largo omitido]")

    fun sanitize(raw: String, limit: Int = 900): String = raw
        .replace(Regex("""-?\d{1,3}\.\d{4,}\s*,\s*-?\d{1,3}\.\d{4,}"""), "[coordenadas omitidas]")
        .replace(Regex("""\b\d{1,3}\.\d{4,}°[NSEO]\b"""), "[coordenada omitida]")
        .replace(Regex("""[\w.+-]+@[\w-]+\.[\w.-]+"""), "[correo omitido]")
        .replace(Regex("""\b[A-Z]{3}-?\d{3,4}-?[A-Z0-9]?\b"""), "[placa omitida]")
        .replace(Regex("""(?i)(token|password|contraseña|secret|authorization)\s*[:=]\s*\S+"""), "$1=[omitido]")
        .replace(Regex("""\b[A-Za-z0-9+/=_-]{48,}\b"""), "[valor largo omitido]")
        .take(limit)
}
