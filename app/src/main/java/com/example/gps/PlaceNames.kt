package com.example.gps

import android.content.Context
import android.location.Geocoder
import java.util.Locale

object PlaceNames {
    fun label(context: Context, point: TripPoint?, fallback: String): String {
        if (point == null) return fallback
        return runCatching {
            @Suppress("DEPRECATION")
            val address = Geocoder(context, Locale("es", "MX"))
                .getFromLocation(point.latitude, point.longitude, 1)?.firstOrNull()
            val place = listOfNotNull(
                address?.subLocality,
                address?.locality,
                address?.subAdminArea,
                address?.adminArea
            ).firstOrNull { it.isNotBlank() }
            val street = address?.thoroughfare?.takeIf { it.isNotBlank() }
            when {
                place != null && street != null && !place.equals(street, ignoreCase = true) -> "$place · $street"
                place != null -> place
                street != null -> street
                else -> fallback
            }
        }.getOrDefault(fallback)
    }

    fun display(raw: String, fallback: String): String {
        val looksLikeCoordinates = raw.contains("°") || Regex("""-?\d+\.\d+\s*,\s*-?\d+\.\d+""").containsMatchIn(raw)
        return if (raw.isBlank() || looksLikeCoordinates) fallback else raw
    }
}
