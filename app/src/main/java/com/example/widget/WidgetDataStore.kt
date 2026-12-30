package com.example.widget

import android.content.Context
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

data class WidgetSnapshot(
    val odometerKm: Double?,
    val autonomyKm: Double?
) {
    val odometerText: String
        get() = WidgetDataStore.formatOdometer(odometerKm)

    val autonomyText: String
        get() = WidgetDataStore.formatAutonomy(autonomyKm)
}

/**
 * Almacén liviano para los widgets 2x1 y 2x2 de Copiloto NX.
 * Nunca siembra valores ficticios: si falta lectura devuelve "—" o "Sin datos".
 */
object WidgetDataStore {
    private const val PREFS_NAME = "copiloto_nx_widget"
    private const val KEY_HAS_ODOMETER = "has_odometer"
    private const val KEY_ODOMETER_BITS = "odometer_bits"
    private const val KEY_HAS_AUTONOMY = "has_autonomy"
    private const val KEY_AUTONOMY_BITS = "autonomy_bits"

    fun update(context: Context, odometerKm: Double?, autonomyKm: Double?) {
        val validOdo = odometerKm?.takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }
        val validAuto = autonomyKm?.takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (validOdo != null) {
            editor.putBoolean(KEY_HAS_ODOMETER, true)
                .putLong(KEY_ODOMETER_BITS, validOdo.toRawBits())
        } else {
            editor.putBoolean(KEY_HAS_ODOMETER, false).remove(KEY_ODOMETER_BITS)
        }
        if (validAuto != null) {
            editor.putBoolean(KEY_HAS_AUTONOMY, true)
                .putLong(KEY_AUTONOMY_BITS, validAuto.toRawBits())
        } else {
            editor.putBoolean(KEY_HAS_AUTONOMY, false).remove(KEY_AUTONOMY_BITS)
        }
        editor.apply()
        CopilotoWidgets.updateAll(context)
    }

    fun read(context: Context): WidgetSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val odo = if (prefs.getBoolean(KEY_HAS_ODOMETER, false)) {
            Double.fromBits(prefs.getLong(KEY_ODOMETER_BITS, 0L))
        } else {
            null
        }
        val auto = if (prefs.getBoolean(KEY_HAS_AUTONOMY, false)) {
            Double.fromBits(prefs.getLong(KEY_AUTONOMY_BITS, 0L))
        } else {
            null
        }
        return WidgetSnapshot(odometerKm = odo, autonomyKm = auto)
    }

    fun formatOdometer(odometerKm: Double?): String {
        val valid = odometerKm?.takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 } ?: return "—"
        val nf = NumberFormat.getIntegerInstance(Locale("es", "MX"))
        return "${nf.format(valid.roundToInt())} km"
    }

    fun formatAutonomy(autonomyKm: Double?): String {
        val valid = autonomyKm?.takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 } ?: return "Sin datos"
        val nf = NumberFormat.getIntegerInstance(Locale("es", "MX"))
        return "${nf.format(valid.roundToInt())} km"
    }
}
