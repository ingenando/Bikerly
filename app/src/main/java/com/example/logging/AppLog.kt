package com.example.logging

import android.content.Context
import android.net.Uri
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Registro local privado para diagnosticar fallos. Nunca guarda coordenadas ni datos personales. */
object AppLog {
    private const val MAX_BYTES = 256 * 1024
    @Volatile private var logFile: File? = null

    fun init(context: Context) {
        if (logFile != null) return
        val dir = File(context.filesDir, "logs").apply { mkdirs() }
        logFile = File(dir, "copiloto-nx.log")
        log("app", "inicio")
    }

    fun log(event: String, detail: String = "") {
        val file = logFile ?: return
        runCatching {
            synchronized(this) {
                if (file.exists() && file.length() > MAX_BYTES) {
                    val tail = file.readText().takeLast(MAX_BYTES / 2)
                    file.writeText(tail)
                }
                val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                file.appendText("$time [$event] ${sanitize(detail)}\n")
            }
        }
    }

    fun exportTo(context: Context, uri: Uri): Boolean = runCatching {
        init(context)
        val text = logFile?.takeIf { it.exists() }?.readText().orEmpty()
            .ifBlank { "Sin registros todavía.\n" }
        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(sanitize(text, Int.MAX_VALUE)) }
            ?: return false
        true
    }.getOrDefault(false)

    fun sanitize(raw: String, limit: Int = 500): String = raw
        .replace(Regex("""-?\d{1,3}\.\d{4,}\s*,\s*-?\d{1,3}\.\d{4,}"""), "[coordenadas omitidas]")
        .replace(Regex("""\b\d{1,3}\.\d{4,}°[NSEO]\b"""), "[coordenada omitida]")
        .replace(Regex("""[\w.+-]+@[\w-]+\.[\w.-]+"""), "[correo omitido]")
        .replace(Regex("""\b[A-Z]{3}-?\d{3,4}-?[A-Z0-9]?\b"""), "[placa omitida]")
        .take(limit)
}
