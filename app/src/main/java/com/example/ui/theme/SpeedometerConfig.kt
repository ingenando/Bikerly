package com.example.ui.theme

/**
 * Estilos visuales para el velocímetro en la pantalla Grabando.
 * Predeterminado: [ARCO].
 */
enum class SpeedometerStyle(
    val storageKey: String,
    val label: String,
    val subtitle: String
) {
    ARCO(
        storageKey = "arc",
        label = "Arco",
        subtitle = "Arco circular luminoso con número central grande"
    ),
    AGUJA(
        storageKey = "needle",
        label = "Aguja",
        subtitle = "Semicírculo limpio cada 20 km/h con aguja azul Pixel"
    ),
    DIGITAL(
        storageKey = "digital",
        label = "Digital",
        subtitle = "Número gigante de tablero con barra fina inferior"
    );

    companion object {
        fun fromStorageKey(key: String?): SpeedometerStyle =
            entries.firstOrNull { it.storageKey == key } ?: ARCO
    }
}

object SpeedometerDefaults {
    const val DEFAULT_MAX_SPEED_KMH = 140
    val MAX_SPEED_OPTIONS = listOf(120, 140, 160, 200, 240)

    const val DEFAULT_SPEED_LIMIT_KMH = 70
    val SPEED_LIMIT_OPTIONS = listOf(50, 60, 70, 80, 90, 100, 110)

    fun sanitizeMaxSpeed(value: Int): Int =
        if (value in MAX_SPEED_OPTIONS) value else DEFAULT_MAX_SPEED_KMH

    fun sanitizeSpeedLimit(value: Int): Int =
        if (value in SPEED_LIMIT_OPTIONS) value else DEFAULT_SPEED_LIMIT_KMH

    /**
     * Tabla de sugerencia inicial según marca, modelo y cilindrada registrada.
     * Solo se aplica automáticamente si el usuario nunca tocó el ajuste; si ya eligió
     * un máximo manual, nunca se sobrescribe.
     */
    fun suggestedMaxSpeed(
        brand: String?,
        model: String? = null,
        displacementCc: Int?
    ): Int {
        val b = brand.orEmpty().trim().lowercase()
        val m = model.orEmpty().trim().lowercase()
        val combined = "$b $m".trim()
        val cc = displacementCc?.takeIf { it > 0 }

        if (b.isBlank() && m.isBlank() && cc == null) {
            return DEFAULT_MAX_SPEED_KMH
        }

        // Deportivas o más de 650 cc → 240 km/h
        val isSportbike = listOf(
            "panigale", "s1000rr", "gsx-r", "gsxr", "cbr600", "cbr1000",
            "zx-6", "zx6", "zx-10", "zx10", "yzf-r6", "yzf-r1", " r6", " r1",
            "ninja 650", "ninja 1000", "hayabusa", "superbike", "supersport", "deportiva"
        ).any { it in combined }
        if ((cc != null && cc > 650) || isSportbike) {
            return 240
        }

        // 400–650 cc → 200 km/h (excepto Ninja 400 que pertenece al segmento 300–400 → 160)
        val isMidPerformance =
            ("bajaj" in b && ("ns200" in m || "ns 200" in m || "dominar" in m || "rs200" in m || "rs 200" in m)) ||
                ("ktm" in b && (cc == null || cc in 200..399)) ||
                ("yamaha" in b && ("mt-03" in m || "mt03" in m || "r3" in m)) ||
                ("honda" in b && ("cb300" in m || "cb 300" in m || "cbr300" in m)) ||
                ("kawasaki" in b && ("ninja 300" in m || "ninja 400" in m || "z400" in m))
        if (isMidPerformance) {
            return 160
        }

        if (cc != null && cc in 400..650) {
            return 200
        }

        // Marcas económicas / de trabajo hasta 250 cc → 120 km/h
        val workBrands = listOf(
            "italika", "vento", "kurazai", "mb", "veloci",
            "carabela", "dinamo", "lifan", "zanella", "keeway", "islomoto", "hero", "tvs"
        )
        val isWorkBrand = workBrands.any { wb ->
            b == wb || b.startsWith("$wb ") || b.endsWith(" $wb") || " $wb " in " $b "
        }
        val isWorkModel = listOf("ft ", "dt ", "at ", "cargo", "trabajo", "boxer", "platina", "ct100", "gl150")
            .any { it in "$m " }
        if ((isWorkBrand || isWorkModel) && (cc == null || cc <= 250)) {
            return 120
        }

        // Sin marca o cilindrada clara → 140 km/h
        return DEFAULT_MAX_SPEED_KMH
    }
}
