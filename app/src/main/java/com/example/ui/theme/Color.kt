package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Semantic confirmation & alert tones that stay harmonious with both Material You
 * dynamic palettes and the dark/OLED fallback theme.
 */
@Immutable
data class NxSemanticColors(
    val successContainer: Color = Color(0xFF183A2A),
    val onSuccessContainer: Color = Color(0xFF8CE6AF),
    val errorBannerContainer: Color = Color(0xFF2B1519),
    val errorPillContainer: Color = Color(0xFF531B1C),
    val onErrorSoft: Color = Color(0xFFFFB4AB),
    val errorBadgeFill: Color = Color(0xFFF2B8B5),
    val onErrorBadge: Color = Color(0xFF491216)
)

val DarkNxSemanticColors = NxSemanticColors()
val LightNxSemanticColors = NxSemanticColors(
    successContainer = Color(0xFFD8F5E3),
    onSuccessContainer = Color(0xFF0D5229),
    errorBannerContainer = Color(0xFFFFE5E2),
    errorPillContainer = Color(0xFFFFDAD6),
    onErrorSoft = Color(0xFF8C1D18),
    errorBadgeFill = Color(0xFFFFB4AB),
    onErrorBadge = Color(0xFF5F1412)
)

val LocalNxSemanticColors = staticCompositionLocalOf { DarkNxSemanticColors }

// Reactive compatibility tokens synced from MaterialTheme.colorScheme in BikerlyTheme.
// Redesigned screens read MaterialTheme.colorScheme directly; auxiliary screens and
// sheets inherit the exact same dynamic/OLED palette automatically through these tokens.
var OledBlack by mutableStateOf(Color(0xFF000000))
var NxCard by mutableStateOf(Color(0xFF181C26))
var NxField by mutableStateOf(Color(0xFF202533))
var NxSheet by mutableStateOf(Color(0xFF000000))
var NxElevated by mutableStateOf(Color(0xFF202533))
val NxSurface: Color get() = NxCard
val NxSurfaceElevated: Color get() = NxElevated
val NxSurfaceSubtle: Color get() = NxField
var NxBarFill by mutableStateOf(Color(0xFF181C26))
var NxOutline by mutableStateOf(Color(0x14FFFFFF))
var NxOutlineStrong by mutableStateOf(Color(0x1FFFFFFF))
var GroupDivider by mutableStateOf(Color(0x14FFFFFF))

// Primary Accent & Cool Semantic Tones (NO ORANGE)
var NxBlue by mutableStateOf(Color(0xFFB4C5FF))
var NxBlueSoft by mutableStateOf(Color(0xFF27314D))
var NxBlueBright by mutableStateOf(Color(0xFFDCE4FF))

var NxMint by mutableStateOf(Color(0xFF8CE6AF))
var NxMintSoft by mutableStateOf(Color(0xFF183A2A))

var NxCyan by mutableStateOf(Color(0xFF7FD7FF))
var NxCyanSoft by mutableStateOf(Color(0xFF162C38))

var NxIndigo by mutableStateOf(Color(0xFFA9A6FF))
var NxIndigoSoft by mutableStateOf(Color(0xFF22213B))

val NxTeal = Color(0xFF40CBE0)
val NxPurple = Color(0xFFBF5AF2)

var NxRed by mutableStateOf(Color(0xFFFFB4AB))
var NxRedSoft by mutableStateOf(Color(0xFF531B1C))

// Label Hierarchy
var TextPrimary by mutableStateOf(Color(0xFFECEEF5))
var TextSecondary by mutableStateOf(Color(0xFFA8AEC0))
var TextTertiary by mutableStateOf(Color(0xFF858C9E))
var TextQuaternary by mutableStateOf(Color(0xFF6B7285))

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

/** Synchronizes legacy mutable tokens with the active Material 3 ColorScheme. */
fun syncThemeTokens(scheme: ColorScheme, dark: Boolean, semantic: NxSemanticColors) {
    OledBlack = scheme.background
    NxCard = scheme.surfaceContainer
    NxField = scheme.surfaceContainerHigh
    NxSheet = scheme.background
    NxElevated = scheme.surfaceContainerHigh
    NxBarFill = scheme.surfaceContainerHigh

    // Very subtle accessibility-only outlines (5-8% alpha, never wireframe borders)
    NxOutline = scheme.onSurface.copy(alpha = 0.06f)
    NxOutlineStrong = scheme.onSurface.copy(alpha = 0.10f)
    GroupDivider = scheme.onSurface.copy(alpha = 0.06f)

    NxBlue = scheme.primary
    NxBlueSoft = scheme.primaryContainer
    NxBlueBright = scheme.onPrimaryContainer

    NxMint = semantic.onSuccessContainer
    NxMintSoft = semantic.successContainer
    NxRed = semantic.onErrorSoft
    NxRedSoft = semantic.errorPillContainer

    if (dark) {
        NxCyan = Color(0xFF7FD7FF)
        NxCyanSoft = lerp(scheme.surfaceContainer, NxCyan, 0.15f)
        NxIndigo = Color(0xFFA9A6FF)
        NxIndigoSoft = lerp(scheme.surfaceContainer, NxIndigo, 0.16f)
    } else {
        NxCyan = Color(0xFF0077B6)
        NxCyanSoft = lerp(scheme.surfaceContainer, NxCyan, 0.13f)
        NxIndigo = Color(0xFF524FD6)
        NxIndigoSoft = lerp(scheme.surfaceContainer, NxIndigo, 0.13f)
    }

    TextPrimary = scheme.onSurface
    TextSecondary = scheme.onSurfaceVariant
    TextTertiary = scheme.onSurfaceVariant.copy(alpha = 0.78f)
    TextQuaternary = scheme.onSurfaceVariant.copy(alpha = 0.60f)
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
