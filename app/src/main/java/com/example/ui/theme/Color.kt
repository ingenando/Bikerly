package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Cloud NX / Passly Material Expressive surfaces on pure OLED black. Cards and sheets are opaque
// so text behind them never shows through; only the floating tab bar is
// translucent, and even there the fill is dense enough to stay legible.
val OledBlack = Color(0xFF000000)
val IosCard = Color(0xFF14181F)
val IosField = Color(0xFF202633)
val IosSheet = Color(0xFF0B0E14)
val GlassSurface = IosCard
val GlassSurfaceElevated = IosSheet
val GlassSurfaceSubtle = IosField
val GlassBarFill = Color(0xE6141820)         // Floating translucent bottom bar
val GlassHairline = Color(0xFF2A3342)
val GlassHairlineStrong = Color(0xFF3A465C)
val GroupDivider = Color(0xFF2A3342)

// Primary Accent & Cool Semantic Tones (NO ORANGE)
val IosBlue = Color(0xFFA8C7FA)
val IosBlueSoft = Color(0x332563EB)
val IosBlueBright = Color(0xFFD3E3FD)
val NxBlueSoft = Color(0xFFA8C7FA) // Cloud NX / Pixel blue

val IosMint = Color(0xFF30D158)              // Confirmed / Resolved / Optimal
val IosMintSoft = Color(0x2630D158)

val IosCyan = Color(0xFF64D2FF)              // Estimated / Approximate / Reserve info
val IosCyanSoft = Color(0x2464D2FF)

val IosIndigo = Color(0xFF7D7AFF)            // Insufficient / Pending / Secondary category
val IosIndigoSoft = Color(0x267D7AFF)

val IosTeal = Color(0xFF40CBE0)              // Secondary chart accent
val IosPurple = Color(0xFFBF5AF2)            // Expense category accent

val IosRed = Color(0xFFFF453A)               // Destructive / Overdue / High severity
val IosRedSoft = Color(0x26FF453A)

// Label Hierarchy
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0x99EBEBF5)        // 60% iOS secondary label
val TextTertiary = Color(0x8CEBEBF5)         // ~55% tertiary, readable outdoors
val TextQuaternary = Color(0x73EBEBF5)       // ~45% subtle captions

// Motorcycle color swatches (NO orange)
val BikeSwatchPresets = listOf(
    "Verde oscuro" to "#2D6A4F",
    "Verde esmeralda" to "#1F8A70",
    "Negro mate" to "#2C2C2E",
    "Azul noche" to "#0A84FF",
    "Gris titanio" to "#636366",
    "Rojo cereza" to "#FF453A",
    "Blanco perla" to "#E5E5EA",
    "Azul cobalto" to "#5E5CE6"
)

fun parseHexColor(hex: String, fallback: Color = IosMint): Color {
    return try {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
