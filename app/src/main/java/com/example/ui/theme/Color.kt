package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// Cloud NX / Lector NX Material 3 Expressive surfaces on pure OLED black.
// Neutral dark surfaces on #000000 so the app never reads blue-graphite.
var OledBlack by mutableStateOf(Color(0xFF000000))
var NxCard by mutableStateOf(Color(0xFF121214))
var NxField by mutableStateOf(Color(0xFF1B1B1F))
var NxSheet by mutableStateOf(Color(0xFF000000))
var NxElevated by mutableStateOf(Color(0xFF1B1B1F))
val NxSurface: Color get() = NxCard
val NxSurfaceElevated: Color get() = NxElevated
val NxSurfaceSubtle: Color get() = NxField
var NxBarFill by mutableStateOf(Color(0xF0121214))         // Floating translucent pill bar
var NxOutline by mutableStateOf(Color(0xFF25252B))
var NxOutlineStrong by mutableStateOf(Color(0xFF383840))
var GroupDivider by mutableStateOf(Color(0xFF232329))

// Primary Pixel / Material Blue Accent & Cool Semantic Tones (NO ORANGE)
var NxBlue by mutableStateOf(Color(0xFFA8C7FA))
var NxBlueSoft by mutableStateOf(Color(0xFF1B2638))
var NxBlueBright by mutableStateOf(Color(0xFFD3E3FD))

var NxMint by mutableStateOf(Color(0xFF30D158))            // Confirmed / Resolved / Optimal
var NxMintSoft by mutableStateOf(Color(0xFF132619))

var NxCyan by mutableStateOf(Color(0xFF64D2FF))            // Estimated / Approximate / Reserve info
var NxCyanSoft by mutableStateOf(Color(0xFF122630))

var NxIndigo by mutableStateOf(Color(0xFF9E9BFF))          // Insufficient / Pending / Secondary category
var NxIndigoSoft by mutableStateOf(Color(0xFF1E1D33))

val NxTeal = Color(0xFF40CBE0)                             // Secondary chart accent
val NxPurple = Color(0xFFBF5AF2)                           // Expense category accent

var NxRed by mutableStateOf(Color(0xFFFF5449))             // Destructive / Overdue / High severity
var NxRedSoft by mutableStateOf(Color(0xFF2D1416))

// Label Hierarchy (high contrast in both OLED dark and light themes)
var TextPrimary by mutableStateOf(Color(0xFFF1F0F4))
var TextSecondary by mutableStateOf(Color(0xFFB9B8BF))
var TextTertiary by mutableStateOf(Color(0xFF8E8E96))
var TextQuaternary by mutableStateOf(Color(0xFF6F6F78))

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

/** Switches the whole token set. Default stays pure Negro OLED. */
fun applyAppearance(
    dark: Boolean,
    dynamicPrimary: Color? = null,
    dynamicPrimaryContainer: Color? = null
) {
    if (dark) {
        OledBlack = Color(0xFF000000)
        NxCard = Color(0xFF121214)
        NxField = Color(0xFF1B1B1F)
        NxSheet = Color(0xFF000000)
        NxElevated = Color(0xFF1B1B1F)
        NxBarFill = Color(0xF0121214)
        NxOutline = Color(0xFF25252B)
        NxOutlineStrong = Color(0xFF383840)
        GroupDivider = Color(0xFF232329)

        val primary = dynamicPrimary ?: Color(0xFFA8C7FA)
        NxBlue = primary
        NxBlueSoft = dynamicPrimaryContainer ?: lerp(NxCard, primary, 0.16f)
        NxBlueBright = lerp(primary, Color.White, 0.35f)

        NxMint = Color(0xFF30D158)
        NxMintSoft = lerp(NxCard, NxMint, 0.15f)
        NxCyan = Color(0xFF64D2FF)
        NxCyanSoft = lerp(NxCard, NxCyan, 0.15f)
        NxIndigo = Color(0xFF9E9BFF)
        NxIndigoSoft = lerp(NxCard, NxIndigo, 0.16f)
        NxRed = Color(0xFFFF5449)
        NxRedSoft = lerp(NxCard, NxRed, 0.17f)

        TextPrimary = Color(0xFFF1F0F4)
        TextSecondary = Color(0xFFB9B8BF)
        TextTertiary = Color(0xFF8E8E96)
        TextQuaternary = Color(0xFF6F6F78)
    } else {
        OledBlack = Color(0xFFF4F4F6)
        NxCard = Color(0xFFFFFFFF)
        NxField = Color(0xFFECEEF3)
        NxSheet = Color(0xFFF4F4F6)
        NxElevated = Color(0xFFFFFFFF)
        NxBarFill = Color(0xF2FFFFFF)
        NxOutline = Color(0xFFDCDFE7)
        NxOutlineStrong = Color(0xFFC2C7D4)
        GroupDivider = Color(0xFFE5E7EE)

        val primary = dynamicPrimary ?: Color(0xFF2B5EA7)
        NxBlue = primary
        NxBlueSoft = dynamicPrimaryContainer ?: lerp(Color.White, primary, 0.14f)
        NxBlueBright = lerp(primary, Color.Black, 0.25f)

        NxMint = Color(0xFF1E8E3E)
        NxMintSoft = lerp(Color.White, NxMint, 0.13f)
        NxCyan = Color(0xFF0077B6)
        NxCyanSoft = lerp(Color.White, NxCyan, 0.13f)
        NxIndigo = Color(0xFF524FD6)
        NxIndigoSoft = lerp(Color.White, NxIndigo, 0.13f)
        NxRed = Color(0xFFD92D20)
        NxRedSoft = lerp(Color.White, NxRed, 0.12f)

        TextPrimary = Color(0xFF1B1C20)
        TextSecondary = Color(0xFF50545E)
        TextTertiary = Color(0xFF6B707C)
        TextQuaternary = Color(0xFF888D99)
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
