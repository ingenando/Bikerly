package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val BikerlyShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun BikerlyTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val dynamicScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null

    applyAppearance(
        dark = darkTheme,
        dynamicPrimary = dynamicScheme?.primary,
        dynamicPrimaryContainer = dynamicScheme?.primaryContainer
    )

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

    val colorScheme = if (darkTheme) {
        val base = darkColorScheme(
            primary = NxBlue,
            onPrimary = Color(0xFF0A192F),
            primaryContainer = NxBlueSoft,
            onPrimaryContainer = NxBlue,
            secondary = NxCyan,
            onSecondary = Color(0xFF041D29),
            secondaryContainer = NxBlueSoft,
            onSecondaryContainer = NxBlue,
            tertiary = NxMint,
            onTertiary = Color(0xFF05210E),
            tertiaryContainer = NxMintSoft,
            onTertiaryContainer = NxMint,
            background = OledBlack,
            onBackground = TextPrimary,
            surface = NxSurface,
            onSurface = TextPrimary,
            surfaceVariant = NxSurfaceElevated,
            onSurfaceVariant = TextSecondary,
            surfaceContainerLowest = OledBlack,
            surfaceContainerLow = Color(0xFF0D0D0F),
            surfaceContainer = NxCard,
            surfaceContainerHigh = NxField,
            surfaceContainerHighest = Color(0xFF26262C),
            outline = NxOutlineStrong,
            outlineVariant = NxOutline,
            error = NxRed,
            onError = Color(0xFF330608),
            errorContainer = NxRedSoft,
            onErrorContainer = NxRed
        )
        if (dynamicScheme != null) {
            base.copy(
                primary = dynamicScheme.primary,
                onPrimary = dynamicScheme.onPrimary,
                primaryContainer = dynamicScheme.primaryContainer,
                onPrimaryContainer = dynamicScheme.onPrimaryContainer,
                secondaryContainer = dynamicScheme.secondaryContainer,
                onSecondaryContainer = dynamicScheme.onSecondaryContainer
            )
        } else base
    } else {
        val base = lightColorScheme(
            primary = NxBlue,
            onPrimary = Color.White,
            primaryContainer = NxBlueSoft,
            onPrimaryContainer = TextPrimary,
            secondary = NxCyan,
            onSecondary = Color.White,
            secondaryContainer = NxBlueSoft,
            onSecondaryContainer = TextPrimary,
            tertiary = NxMint,
            onTertiary = Color.White,
            tertiaryContainer = NxMintSoft,
            onTertiaryContainer = TextPrimary,
            background = OledBlack,
            onBackground = TextPrimary,
            surface = NxCard,
            onSurface = TextPrimary,
            surfaceVariant = NxField,
            onSurfaceVariant = TextSecondary,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF9F9FC),
            surfaceContainer = NxCard,
            surfaceContainerHigh = NxField,
            surfaceContainerHighest = Color(0xFFE2E5ED),
            outline = NxOutlineStrong,
            outlineVariant = NxOutline,
            error = NxRed,
            onError = Color.White,
            errorContainer = NxRedSoft,
            onErrorContainer = NxRed
        )
        dynamicScheme ?: base
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BikerlyTypography,
        shapes = BikerlyShapes,
        content = content
    )
}
