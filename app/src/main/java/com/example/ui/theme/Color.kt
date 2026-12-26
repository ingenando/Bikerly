package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

// Cloud NX / Passly Material Expressive surfaces on pure OLED black. Cards and sheets are opaque
// so text behind them never shows through; only the floating tab bar is
// translucent, and even there the fill is dense enough to stay legible.
var OledBlack by mutableStateOf(Color(0xFF000000))
var NxCard by mutableStateOf(Color(0xFF14181F))
var NxField by mutableStateOf(Color(0xFF202633))
var NxSheet by mutableStateOf(Color(0xFF0B0E14))
val NxSurface: Color get() = NxCard
val NxSurfaceElevated: Color get() = NxSheet
val NxSurfaceSubtle: Color get() = NxField
var NxBarFill by mutableStateOf(Color(0xE6141820))         // Floating translucent bottom bar
var NxOutline by mutableStateOf(Color(0xFF2A3342))
var NxOutlineStrong by mutableStateOf(Color(0xFF3A465C))
var GroupDivider by mutableStateOf(Color(0xFF2A3342))

// Primary Accent & Cool Semantic Tones (NO ORANGE)
var NxBlue by mutableStateOf(Color(0xFFA8C7FA))
val NxBlueSoft = Color(0x332563EB)
val NxBlueBright = Color(0xFFD3E3FD)
val NxBlueSoft = Color(0xFFA8C7FA) // Cloud NX / Pixel blue

val NxMint = Color(0xFF30D158)              // Confirmed / Resolved / Optimal
val NxMintSoft = Color(0x2630D158)

val NxCyan = Color(0xFF64D2FF)              // Estimated / Approximate / Reserve info
val NxCyanSoft = Color(0x2464D2FF)

val NxIndigo = Color(0xFF7D7AFF)            // Insufficient / Pending / Secondary category
val NxIndigoSoft = Color(0x267D7AFF)

val NxTeal = Color(0xFF40CBE0)              // Secondary chart accent
val NxPurple = Color(0xFFBF5AF2)            // Expense category accent

val NxRed = Color(0xFFFF453A)               // Destructive / Overdue / High severity
val NxRedSoft = Color(0x26FF453A)

// Label Hierarchy
var TextPrimary by mutableStateOf(Color(0xFFFFFFFF))
var TextSecondary by mutableStateOf(Color(0x99EBEBF5))        // 60% iOS secondary label
var TextTertiary by mutableStateOf(Color(0x8CEBEBF5))         // ~55% tertiary, readable outdoors
var TextQuaternary by mutableStateOf(Color(0x73EBEBF5))       // ~45% subtle captions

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

/** Switches the whole token set. Default stays Negro OLED. */
fun applyAppearance(dark: Boolean) {
    if (dark) {
        OledBlack = Color(0xFF000000); NxCard = Color(0xFF14181F)
        NxField = Color(0xFF202633); NxSheet = Color(0xFF0B0E14)
        NxBarFill = Color(0xE6141820); NxOutline = Color(0xFF2A3342)
        NxOutlineStrong = Color(0xFF3A465C); GroupDivider = Color(0xFF2A3342)
        NxBlue = Color(0xFFA8C7FA); TextPrimary = Color(0xFFFFFFFF)
        TextSecondary = Color(0x99EBEBF5); TextTertiary = Color(0x8CEBEBF5)
        TextQuaternary = Color(0x73EBEBF5)
    } else {
        OledBlack = Color(0xFFF4F6FB); NxCard = Color(0xFFFFFFFF)
        NxField = Color(0xFFE8EDF6); NxSheet = Color(0xFFFFFFFF)
        NxBarFill = Color(0xE6FFFFFF); NxOutline = Color(0xFFD7DEEA)
        NxOutlineStrong = Color(0xFFB9C4D6); GroupDivider = Color(0xFFD7DEEA)
        NxBlue = Color(0xFF2563EB); TextPrimary = Color(0xFF101828)
        TextSecondary = Color(0xB3101828); TextTertiary = Color(0x99101828)
        TextQuaternary = Color(0x80101828)
    }
}

fun parseHexColor(hex: String, fallback: Color = NxMint): Color {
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
