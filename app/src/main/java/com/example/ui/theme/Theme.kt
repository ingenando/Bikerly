package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val BikerlyDarkScheme = darkColorScheme(
    primary = NxBlue,
    onPrimary = Color(0xFF0B1B33),
    primaryContainer = NxBlueSoft,
    onPrimaryContainer = NxBlueBright,
    secondary = NxCyan,
    onSecondary = OledBlack,
    secondaryContainer = NxCyanSoft,
    onSecondaryContainer = NxCyan,
    tertiary = NxMint,
    onTertiary = OledBlack,
    tertiaryContainer = NxMintSoft,
    onTertiaryContainer = NxMint,
    background = OledBlack,
    onBackground = TextPrimary,
    surface = NxSurface,
    onSurface = TextPrimary,
    surfaceVariant = NxSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = NxSurfaceSubtle,
    surfaceContainer = NxSurface,
    surfaceContainerHigh = NxSurfaceElevated,
    surfaceContainerHighest = NxSurfaceElevated,
    outline = NxOutlineStrong,
    outlineVariant = GroupDivider,
    error = NxRed,
    onError = TextPrimary,
    errorContainer = NxRedSoft,
    onErrorContainer = NxRed
)

val BikerlyShapes = Shapes(
    small = RoundedCornerShape(20.dp),
    medium = RoundedCornerShape(30.dp),
    large = RoundedCornerShape(36.dp),
    extraLarge = RoundedCornerShape(44.dp)
)

@Composable
fun BikerlyTheme(darkTheme: Boolean = true, dynamicColor: Boolean = false, content: @Composable () -> Unit) {
    applyAppearance(darkTheme)
    val context = LocalContext.current
    val dynamicScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null
    if (dynamicScheme != null) { NxBlue = dynamicScheme.primary }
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

    val expressiveScheme = dynamicScheme?.copy(
        background = if (darkTheme) OledBlack else dynamicScheme.background,
        surface = if (darkTheme) NxSurface else dynamicScheme.surface,
        surfaceContainerLowest = if (darkTheme) OledBlack else dynamicScheme.surfaceContainerLowest,
        surfaceContainerLow = if (darkTheme) NxSurfaceSubtle else dynamicScheme.surfaceContainerLow,
        surfaceContainer = if (darkTheme) NxSurface else dynamicScheme.surfaceContainer,
        surfaceContainerHigh = if (darkTheme) NxSurfaceElevated else dynamicScheme.surfaceContainerHigh
    )
    MaterialTheme(
        colorScheme = expressiveScheme ?: if (darkTheme) BikerlyDarkScheme else lightColorScheme(
            primary = Color(0xFF2563EB),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD3E3FD),
            onPrimaryContainer = Color(0xFF0B1B33),
            background = OledBlack,
            onBackground = TextPrimary,
            surface = NxSurface,
            onSurface = TextPrimary,
            surfaceVariant = NxSurfaceElevated,
            onSurfaceVariant = TextSecondary,
            surfaceContainerLowest = OledBlack,
            surfaceContainerLow = NxSurfaceSubtle,
            surfaceContainer = NxSurface,
            surfaceContainerHigh = NxSurfaceElevated,
            surfaceContainerHighest = NxSurfaceElevated,
            outline = NxOutlineStrong,
            outlineVariant = GroupDivider,
            error = NxRed,
            onError = Color.White
        ),
        typography = BikerlyTypography,
        shapes = BikerlyShapes,
        content = content
    )
}
