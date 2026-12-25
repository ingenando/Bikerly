package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val BikerlyDarkScheme = darkColorScheme(
    primary = IosBlue,
    onPrimary = TextPrimary,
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
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BikerlyTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = BikerlyDarkScheme,
        typography = BikerlyTypography,
        shapes = BikerlyShapes,
        content = content
    )
}
