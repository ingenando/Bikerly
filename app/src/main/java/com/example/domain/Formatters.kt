package com.example.domain

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {
    private val esMx = Locale("es", "MX")

    private val currencyFmt: NumberFormat
        get() = NumberFormat.getCurrencyInstance(esMx).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }

    private val currencyWholeFmt: NumberFormat
        get() = NumberFormat.getCurrencyInstance(esMx).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }

    private val numberFmt1: NumberFormat
        get() = NumberFormat.getNumberInstance(esMx).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 1
        }

    private val numberFmt2: NumberFormat
        get() = NumberFormat.getNumberInstance(esMx).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }

    private val numberFmt2Fixed: NumberFormat
        get() = NumberFormat.getNumberInstance(esMx).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }

    private val numberFmt3: NumberFormat
        get() = NumberFormat.getNumberInstance(esMx).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 3
        }

    private val monthNamesShort = listOf(
        "Ene", "Feb", "Mar", "Abr", "May", "Jun",
        "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
    )

    private val monthNamesFull = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    fun currency(amount: Double): String = currencyFmt.format(amount)

    fun currencyWhole(amount: Double): String = currencyWholeFmt.format(amount)

    fun km(value: Double): String = "${numberFmt1.format(value)} km"

    /** Distancia con dos decimales fijos (ej. `2.13 km`, `27.50 km`). */
    fun kmPrecise(value: Double): String = "${numberFmt2Fixed.format(value)} km"

    /** Diferencia con signo y dos decimales fijos (ej. `+0.80 km`, `-0.35 km`). */
    fun signedKmPrecise(value: Double): String {
        val sign = when {
            value > 0.004 -> "+"
            value < -0.004 -> "-"
            else -> ""
        }
        return "$sign${numberFmt2Fixed.format(kotlin.math.abs(value))} km"
    }

    /** Tiempo de audio compacto `m:ss` (o `h:mm:ss` si excede 1 hora). */
    fun mediaDuration(millis: Long): String {
        val totalSec = (millis / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%d:%02d", m, s)
        }
    }

    fun kmInt(value: Double): String = "${NumberFormat.getIntegerInstance(esMx).format(value.toLong())} km"

    fun liters(value: Double): String = "${numberFmt2.format(value)} L"

    fun litersPrecise(value: Double): String = "${numberFmt3.format(value)} L"

    fun efficiency(value: Double): String = "${numberFmt1.format(value)} km/L"

    fun date(millis: Long): String {
        val sdf = SimpleDateFormat("d MMM yyyy", esMx)
        return sdf.format(Date(millis)).replace(".", "")
    }

    fun shortDayMonth(millis: Long): String {
        val sdf = SimpleDateFormat("d MMM", esMx)
        return sdf.format(Date(millis)).replace(".", "")
    }

    fun timeOnly(millis: Long): String {
        val sdf = SimpleDateFormat("HH:mm", esMx)
        return sdf.format(Date(millis))
    }

    fun durationShort(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val mins = (safe % 3600L) / 60L
        val secs = safe % 60L
        return when {
            hours > 0 -> "${hours} h ${mins} min"
            mins > 0 -> String.format(Locale.US, "%02d:%02d", mins, secs)
            else -> String.format(Locale.US, "00:%02d", secs)
        }
    }

    fun durationHoursMinutes(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val mins = (safe % 3600L) / 60L
        return if (hours > 0) "${hours} h ${mins} m" else "${mins} min"
    }

    fun speed(kmh: Double): String = "${numberFmt1.format(kmh)} km/h"

    fun altitude(meters: Double): String = "${meters.toInt()} m"

    fun shortMonthName(monthZeroIndexed: Int): String =
        monthNamesShort.getOrElse(monthZeroIndexed) { "" }

    fun fullMonthYear(year: Int, monthZeroIndexed: Int): String =
        "${monthNamesFull.getOrElse(monthZeroIndexed) { "" }} $year"

    fun todayMillis(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun parseNumber(raw: String): Double? {
        val cleaned = raw.trim().replace(",", "").replace("$", "").replace(" ", "")
        return cleaned.toDoubleOrNull()
    }

    fun plainNumber(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }
}
