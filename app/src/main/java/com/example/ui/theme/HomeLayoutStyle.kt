package com.example.ui.theme

/**
 * Diseños seleccionables para la pantalla principal (Inicio).
 * Por defecto se usa [DESTACADA] (Hero Expressive con foto grande de la moto).
 */
enum class HomeLayoutStyle(
    val storageKey: String,
    val label: String,
    val subtitle: String
) {
    DESTACADA(
        storageKey = "hero",
        label = "Destacada",
        subtitle = "Foto hero grande de tu moto y acciones Expressive"
    ),
    COMPACTA(
        storageKey = "compact",
        label = "Compacta",
        subtitle = "Tira horizontal compacta para ver más sin deslizar"
    ),
    CLASICA(
        storageKey = "classic",
        label = "Clásica",
        subtitle = "Diseño clásico con cuadrícula uniforme 2×2"
    );

    companion object {
        fun fromStorageKey(key: String?): HomeLayoutStyle =
            entries.firstOrNull { it.storageKey == key } ?: DESTACADA
    }
}
