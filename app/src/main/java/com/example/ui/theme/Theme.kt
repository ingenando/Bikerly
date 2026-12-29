package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val BikerlyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private fun fallbackDarkColorScheme(oledBlack: Boolean): ColorScheme = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF1F3760),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFFBEC6DC),
    onSecondary = Color(0xFF283041),
    secondaryContainer = Color(0xFF272D3D),
    onSecondaryContainer = Color(0xFFDAE2F9),
    tertiary = Color(0xFF8CE6AF),
    onTertiary = Color(0xFF08331B),
    tertiaryContainer = Color(0xFF183A2A),
    onTertiaryContainer = Color(0xFF8CE6AF),
    background = if (oledBlack) Color.Black else Color(0xFF0C0E14),
    onBackground = Color(0xFFECEEF5),
    surface = if (oledBlack) Color.Black else Color(0xFF0C0E14),
    onSurface = Color(0xFFECEEF5),
    surfaceVariant = Color(0xFF202533),
    onSurfaceVariant = Color(0xFFA4ABBD),
    surfaceContainerLowest = if (oledBlack) Color.Black else Color(0xFF07090D),
    surfaceContainerLow = Color(0xFF131720),
    surfaceContainer = Color(0xFF181C26),
    surfaceContainerHigh = Color(0xFF202533),
    surfaceContainerHighest = Color(0xFF2A3042),
    outline = Color(0xFF424756),
    outlineVariant = Color(0xFF2A2F3D),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF531B1C),
    onErrorContainer = Color(0xFFFFB4AB)
)

private fun fallbackLightColorScheme(): ColorScheme = lightColorScheme(
    primary = Color(0xFF2D59A8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE5FF),
    onPrimaryContainer = Color(0xFF0E1E40),
    secondary = Color(0xFF545E72),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE3F6),
    onSecondaryContainer = Color(0xFF151C2B),
    tertiary = Color(0xFF1E7E46),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD8F5E3),
    onTertiaryContainer = Color(0xFF0D5229),
    background = Color(0xFFF5F6FA),
    onBackground = Color(0xFF171A21),
    surface = Color(0xFFF5F6FA),
    onSurface = Color(0xFF171A21),
    surfaceVariant = Color(0xFFE6E9F2),
    onSurfaceVariant = Color(0xFF4D5363),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FAFD),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFECEFF6),
    surfaceContainerHighest = Color(0xFFE1E5EF),
    outline = Color(0xFF767C8C),
    outlineVariant = Color(0xFFC8CDD9),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF8C1D18)
)

@Composable
fun BikerlyTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = true,
    oledBlack: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val semanticColors = if (darkTheme) DarkNxSemanticColors else LightNxSemanticColors

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) {
                val dynamic = dynamicDarkColorScheme(context)
                if (oledBlack) {
                    // Pure #000000 OLED background while keeping wallpaper-tinted tonal surfaces.
                    dynamic.copy(
                        background = Color.Black,
                        surface = Color.Black,
                        surfaceContainerLowest = Color.Black
                    )
                } else {
                    dynamic
                }
            } else {
                dynamicLightColorScheme(context)
            }
        }
        darkTheme -> fallbackDarkColorScheme(oledBlack = oledBlack)
        else -> fallbackLightColorScheme()
    }

    syncThemeTokens(scheme = colorScheme, dark = darkTheme, semantic = semanticColors)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    val typography = remember(context) {
        bikerlyTypography(resolveGoogleSansFontFamily(context))
    }

    CompositionLocalProvider(LocalNxSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = BikerlyShapes,
            content = content
        )
    }
}
