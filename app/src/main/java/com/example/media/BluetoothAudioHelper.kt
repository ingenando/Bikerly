package com.example.media

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

data class BluetoothDeviceSummary(
    val name: String,
    val address: String
)

/**
 * Gestión limpia de salida de audio Bluetooth y dispositivo favorito
 * usando únicamente APIs públicas de Android (sin reflexión ni APIs ocultas).
 */
object BluetoothAudioHelper {
    private const val PREFS_NAME = "copiloto_nx"
    private const val KEY_FAV_BT_NAME = "favorite_bt_name"
    private const val KEY_FAV_BT_ADDR = "favorite_bt_address"

    fun hasConnectPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun getFavoriteDevice(context: Context): BluetoothDeviceSummary? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val name = prefs.getString(KEY_FAV_BT_NAME, null)?.trim().orEmpty()
        if (name.isBlank()) return null
        val address = prefs.getString(KEY_FAV_BT_ADDR, null)?.trim().orEmpty()
        return BluetoothDeviceSummary(name = name, address = address)
    }

    fun setFavoriteDevice(context: Context, device: BluetoothDeviceSummary?) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (device == null) {
            editor.remove(KEY_FAV_BT_NAME).remove(KEY_FAV_BT_ADDR)
        } else {
            editor.putString(KEY_FAV_BT_NAME, device.name.trim())
                .putString(KEY_FAV_BT_ADDR, device.address.trim())
        }
        editor.apply()
    }

    /**
     * Devuelve el nombre real del dispositivo de audio Bluetooth conectado actualmente
     * vía `AudioManager.getDevices(GET_DEVICES_OUTPUTS)` (sin reflexión).
     */
    fun getConnectedBluetoothAudioName(context: Context): String? {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return null
        val outputs = runCatching { audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull()
            ?: return null
        val btTypes = buildSet {
            add(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
            add(AudioDeviceInfo.TYPE_BLUETOOTH_SCO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(AudioDeviceInfo.TYPE_BLE_HEADSET)
                add(AudioDeviceInfo.TYPE_BLE_SPEAKER)
            }
        }
        val match = outputs.firstOrNull { it.type in btTypes } ?: return null
        val name = match.productName?.toString()?.trim()
        return if (!name.isNullOrBlank()) name else "Bluetooth"
    }

    /** Lista los dispositivos Bluetooth emparejados si el permiso BLUETOOTH_CONNECT está concedido. */
    @SuppressLint("MissingPermission")
    fun getPairedDevices(context: Context): List<BluetoothDeviceSummary> {
        if (!hasConnectPermission(context)) return emptyList()
        return runCatching {
            val adapter: BluetoothAdapter? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
            } else {
                @Suppress("DEPRECATION")
                BluetoothAdapter.getDefaultAdapter()
            }
            adapter?.bondedDevices
                ?.mapNotNull { device ->
                    val name = device.name?.trim().orEmpty()
                    val addr = device.address?.trim().orEmpty()
                    if (name.isBlank()) null else BluetoothDeviceSummary(name = name, address = addr)
                }
                ?.distinctBy { it.address.ifBlank { it.name.lowercase() } }
                ?.sortedBy { it.name.lowercase() }
                .orEmpty()
        }.getOrDefault(emptyList())
    }

    /**
     * Abre el selector nativo de salida de audio / Bluetooth del sistema sin usar APIs privadas.
     * Prioriza el panel de salida multimedia del sistema si existe y cae de forma limpia
     * a Ajustes de Bluetooth.
     */
    fun openSystemAudioOutputPicker(context: Context) {
        val intents = buildList {
            // En Android 11+ algunos OEMs exponen el selector nativo de salida multimedia;
            // si no está disponible, se abre el panel de volumen/salida o Ajustes de Bluetooth.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(
                    Intent("com.android.settings.panel.action.MEDIA_OUTPUT").apply {
                        putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
                    }
                )
            }
            add(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Intent(Settings.Panel.ACTION_VOLUME))
            }
            add(Intent(Settings.ACTION_SETTINGS))
        }
        for (intent in intents) {
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
