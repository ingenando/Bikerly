package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val BikerlyDarkScheme = darkColorScheme(
    primary = NxBlueSoft,
    onPrimary = Color(0xFF0B1B33),
    primaryContainer = IosBlueSoft,
    onPrimaryContainer = IosBlueBright,
    secondary = IosCyan,
    onSecondary = OledBlack,
    secondaryContainer = IosCyanSoft,
    onSecondaryContainer = IosCyan,
    tertiary = IosMint,
    onTertiary = OledBlack,
    tertiaryContainer = IosMintSoft,
    onTertiaryContainer = IosMint,
    background = OledBlack,
    onBackground = TextPrimary,
    surface = GlassSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = GlassSurfaceSubtle,
    surfaceContainer = GlassSurface,
    surfaceContainerHigh = GlassSurfaceElevated,
    surfaceContainerHighest = GlassSurfaceElevated,
    outline = GlassHairlineStrong,
    outlineVariant = GroupDivider,
    error = IosRed,
    onError = TextPrimary,
    errorContainer = IosRedSoft,
    onErrorContainer = IosRed
)

val BikerlyShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BikerlyTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    applyAppearance(darkTheme)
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

    MaterialTheme(
        colorScheme = if (darkTheme) BikerlyDarkScheme else lightColorScheme(
            primary = Color(0xFF2563EB),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD3E3FD),
            onPrimaryContainer = Color(0xFF0B1B33),
            background = OledBlack,
            onBackground = TextPrimary,
            surface = GlassSurface,
            onSurface = TextPrimary,
            surfaceVariant = GlassSurfaceElevated,
            onSurfaceVariant = TextSecondary,
            surfaceContainerLowest = OledBlack,
            surfaceContainerLow = GlassSurfaceSubtle,
            surfaceContainer = GlassSurface,
            surfaceContainerHigh = GlassSurfaceElevated,
            surfaceContainerHighest = GlassSurfaceElevated,
            outline = GlassHairlineStrong,
            outlineVariant = GroupDivider,
            error = IosRed,
            onError = Color.White
        ),
        typography = BikerlyTypography,
        shapes = BikerlyShapes,
        content = content
    )
}
