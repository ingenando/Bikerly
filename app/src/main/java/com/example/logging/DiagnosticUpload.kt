package com.example.logging

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.BuildConfig
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Envío explícito del registro de diagnóstico a Cloud NX.
 *
 * Nada se sube solo: la UI pide confirmación y un código privado que el
 * usuario escribe en la app. No hay ningún secreto compartido dentro del APK;
 * el servidor solo guarda el hash SHA-256 del código. Si el usuario decide
 * recordar el código, se guarda cifrado con una llave del Android Keystore.
 * Exportar/compartir el registro local sigue disponible como alternativa.
 */
object DiagnosticUpload {
    private const val ENDPOINT = "https://cloud-nx.com/api/copiloto-nx/diagnostics"
    private const val MAX_BYTES = 512 * 1024

    data class Receipt(
        val receipt: String,
        val receivedAt: String,
        val bytes: Int,
        val detailed: Boolean
    )

    class UploadException(message: String) : Exception(message)

    /**
     * Sube el registro actual. Por defecto va sanitizado (sin coordenadas);
     * [detailed] solo debe ser true si el usuario lo activó aparte.
     */
    suspend fun upload(context: Context, code: String, detailed: Boolean): Receipt =
        withContext(Dispatchers.IO) {
            val trimmedCode = code.trim()
            if (trimmedCode.isEmpty()) throw UploadException("Escribe tu código de envío.")
            val payload = truncateToLimit(AppLog.exportText(context, detailedOverride = detailed))
            val bytes = payload.toByteArray(Charsets.UTF_8)

            val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                instanceFollowRedirects = false
                setRequestProperty("Authorization", "Bearer $trimmedCode")
                setRequestProperty("Content-Type", "text/plain; charset=utf-8")
                setRequestProperty("X-Copiloto-Version", BuildConfig.VERSION_NAME)
                setRequestProperty("X-Copiloto-Detailed", if (detailed) "1" else "0")
                setFixedLengthStreamingMode(bytes.size)
            }
            try {
                connection.outputStream.use { it.write(bytes) }
                val status = connection.responseCode
                val responseText = runCatching {
                    val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                    stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                }.getOrDefault("")
                if (status !in 200..299) {
                    AppLog.warn("diagnostico", "envío rechazado http=$status detallado=$detailed")
                    throw UploadException(friendlyError(status))
                }
                val json = runCatching { JSONObject(responseText) }.getOrNull()
                val receipt = Receipt(
                    receipt = json?.optString("receipt").orEmpty().ifBlank { "sin folio" },
                    receivedAt = json?.optString("receivedAt").orEmpty(),
                    bytes = json?.optInt("bytes", bytes.size) ?: bytes.size,
                    detailed = json?.optBoolean("detailed", detailed) ?: detailed
                )
                // Nunca se registra el código, solo el folio de recepción.
                AppLog.log(
                    "diagnostico",
                    "registro enviado folio=${receipt.receipt} bytes=${receipt.bytes} detallado=${receipt.detailed}"
                )
                receipt
            } catch (e: UploadException) {
                throw e
            } catch (e: IOException) {
                AppLog.warn("diagnostico", "envío falló tipo=${e.javaClass.simpleName}")
                throw UploadException(
                    "No se pudo enviar. Revisa tu conexión e inténtalo de nuevo; " +
                        "también puedes exportar o compartir el registro."
                )
            } finally {
                connection.disconnect()
            }
        }

    private fun friendlyError(status: Int): String = when (status) {
        401 -> "Ese código no es correcto. Revísalo e inténtalo otra vez."
        413 -> "El registro es demasiado grande para enviarlo. Exporta o comparte el archivo."
        429 -> "Hubo demasiados intentos seguidos. Espera un rato e inténtalo de nuevo."
        503 -> "El envío de diagnóstico todavía no está disponible. Por ahora exporta o comparte el registro."
        else -> "No se pudo enviar (error $status). Puedes exportar o compartir el registro."
    }

    /** Conserva el encabezado (marcador) y la parte reciente si pasa el límite. */
    private fun truncateToLimit(text: String): String {
        val bytes = text.toByteArray(Charsets.UTF_8)
        if (bytes.size <= MAX_BYTES) return text
        val headerEnd = text.indexOf("================================================\n")
        val header = if (headerEnd >= 0) text.substring(0, headerEnd + 49) else text.take(512)
        val note = "[registro recortado para el envío: se conserva la parte reciente]\n"
        val budget = MAX_BYTES - header.toByteArray(Charsets.UTF_8).size - note.toByteArray(Charsets.UTF_8).size
        var tail = text.takeLast(budget.coerceAtLeast(0))
        // Evita partir un carácter multibyte al recortar por bytes.
        while (tail.toByteArray(Charsets.UTF_8).size > budget && tail.isNotEmpty()) {
            tail = tail.drop(256)
        }
        return header + note + tail
    }
}

/**
 * Guarda el código de envío solo si el usuario pide recordarlo, cifrado con
 * AES-GCM y una llave que vive en el Android Keystore (nunca sale del
 * teléfono). En preferencias solo quedan el IV y el texto cifrado.
 */
object DiagnosticCodeStore {
    private const val PREFS = "copiloto_nx_diag"
    private const val KEY_ALIAS = "copiloto_nx_diagnostic_code"
    private const val KEY_IV = "code_iv"
    private const val KEY_CIPHERTEXT = "code_ciphertext"

    fun hasStoredCode(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(KEY_CIPHERTEXT)

    fun save(context: Context, code: String) {
        runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey())
            val ciphertext = cipher.doFinal(code.trim().toByteArray(Charsets.UTF_8))
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .putString(KEY_CIPHERTEXT, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
                .apply()
        }.onFailure {
            AppLog.warn("diagnostico", "no se pudo recordar el código tipo=${it.javaClass.simpleName}")
        }
    }

    fun load(context: Context): String? = runCatching {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val iv = prefs.getString(KEY_IV, null) ?: return null
        val ciphertext = prefs.getString(KEY_CIPHERTEXT, null) ?: return null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey(),
            GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP))
        )
        String(cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)), Charsets.UTF_8)
    }.getOrElse {
        clear(context)
        null
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_IV).remove(KEY_CIPHERTEXT).apply()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}
