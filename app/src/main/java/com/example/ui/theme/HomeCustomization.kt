package com.example.ui.theme

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Tarjetas configurables de la pantalla Inicio. */
enum class HomeCardId(val key: String, val label: String) {
    BIKE_PHOTO("bike_photo", "Moto"),
    ODOMETER("odometer", "Odómetro"),
    AUTONOMY("autonomy", "Autonomía"),
    FUEL("fuel", "Gasolina"),
    TRIP_GPS("trip_gps", "Viaje GPS"),
    LAST_TRIP("last_trip", "Último viaje"),
    MONTHLY_EXPENSES("monthly_expenses", "Gastos del mes"),
    UPCOMING_SERVICES("upcoming_services", "Servicios próximos");

    companion object {
        fun fromKey(key: String?): HomeCardId? = entries.firstOrNull { it.key == key }
    }
}

/** Tamaño configurable de cada tarjeta de Inicio. */
enum class HomeCardSize(val key: String, val label: String) {
    SMALL("S", "Chico"),
    MEDIUM("M", "Mediano"),
    LARGE("L", "Grande");

    companion object {
        fun fromKey(key: String?): HomeCardSize = entries.firstOrNull { it.key == key } ?: MEDIUM
    }
}

data class HomeCardConfig(
    val id: HomeCardId,
    val size: HomeCardSize,
    val visible: Boolean = true
)

/**
 * Persistencia de orden, tamaño y visibilidad de las tarjetas de Inicio.
 * Los 3 estilos de [HomeLayoutStyle] actúan como plantillas iniciales.
 */
object HomeCustomizationStore {
    private const val PREFS_NAME = "copiloto_nx"
    private const val KEY_CUSTOM_CARDS = "home_custom_cards_json"

    fun defaultCardsFor(style: HomeLayoutStyle): List<HomeCardConfig> = when (style) {
        HomeLayoutStyle.DESTACADA -> listOf(
            HomeCardConfig(HomeCardId.BIKE_PHOTO, HomeCardSize.LARGE, true),
            HomeCardConfig(HomeCardId.FUEL, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.TRIP_GPS, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.UPCOMING_SERVICES, HomeCardSize.MEDIUM, true),
            HomeCardConfig(HomeCardId.ODOMETER, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.AUTONOMY, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.MONTHLY_EXPENSES, HomeCardSize.MEDIUM, true),
            HomeCardConfig(HomeCardId.LAST_TRIP, HomeCardSize.MEDIUM, true)
        )
        HomeLayoutStyle.COMPACTA -> listOf(
            HomeCardConfig(HomeCardId.BIKE_PHOTO, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.FUEL, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.TRIP_GPS, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.UPCOMING_SERVICES, HomeCardSize.MEDIUM, true),
            HomeCardConfig(HomeCardId.ODOMETER, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.AUTONOMY, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.MONTHLY_EXPENSES, HomeCardSize.MEDIUM, true),
            HomeCardConfig(HomeCardId.LAST_TRIP, HomeCardSize.MEDIUM, true)
        )
        HomeLayoutStyle.CLASICA -> listOf(
            HomeCardConfig(HomeCardId.BIKE_PHOTO, HomeCardSize.LARGE, true),
            HomeCardConfig(HomeCardId.ODOMETER, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.AUTONOMY, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.FUEL, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.TRIP_GPS, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.LAST_TRIP, HomeCardSize.MEDIUM, true),
            HomeCardConfig(HomeCardId.UPCOMING_SERVICES, HomeCardSize.MEDIUM, true),
            HomeCardConfig(HomeCardId.MONTHLY_EXPENSES, HomeCardSize.MEDIUM, true)
        )
    }

    fun load(context: Context, templateStyle: HomeLayoutStyle): List<HomeCardConfig> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_CARDS, null)
            ?: return defaultCardsFor(templateStyle)
        return parse(raw, templateStyle)
    }

    fun save(context: Context, cards: List<HomeCardConfig>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_CARDS, encode(cards))
            .apply()
    }

    fun applyTemplate(context: Context, templateStyle: HomeLayoutStyle): List<HomeCardConfig> {
        val defaults = defaultCardsFor(templateStyle)
        save(context, defaults)
        return defaults
    }

    fun encode(cards: List<HomeCardConfig>): String {
        val arr = JSONArray()
        cards.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id.key)
                    put("size", c.size.key)
                    put("visible", c.visible)
                }
            )
        }
        return arr.toString()
    }

    fun parse(raw: String, fallbackStyle: HomeLayoutStyle): List<HomeCardConfig> {
        val defaults = defaultCardsFor(fallbackStyle)
        return runCatching {
            val arr = JSONArray(raw)
            val seen = mutableSetOf<HomeCardId>()
            val list = mutableListOf<HomeCardConfig>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = HomeCardId.fromKey(obj.optString("id")) ?: continue
                if (!seen.add(id)) continue
                val size = HomeCardSize.fromKey(obj.optString("size"))
                val visible = obj.optBoolean("visible", true)
                list += HomeCardConfig(id = id, size = size, visible = visible)
            }
            // Append any newly added card types that weren't in an older saved config
            defaults.forEach { def ->
                if (def.id !in seen) list += def
            }
            list.ifEmpty { defaults }
        }.getOrDefault(defaults)
    }
}
