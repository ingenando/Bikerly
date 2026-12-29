package com.example.ui.theme

import android.content.Context
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Tipografía global de Copiloto NX preparada para Google Sans.
 *
 * Para activar los archivos reales de Google Sans sin tocar código, coloca estos
 * archivos `.ttf` dentro de `app/src/main/res/font/`:
 * - `google_sans_regular.ttf` (400 / Normal)
 * - `google_sans_medium.ttf` (500 / Medium)
 * - `google_sans_semibold.ttf` (600 / SemiBold — opcional, usa medium/bold si falta)
 * - `google_sans_bold.ttf` (700 / Bold)
 *
 * Mientras no estén presentes en `res/font/`, la app usa `FontFamily.SansSerif`
 * (Roboto / fuente sans del sistema) como fallback limpio y compilable.
 */
fun resolveGoogleSansFontFamily(context: Context): FontFamily {
    val pkg = context.packageName
    val res = context.resources
    val regularId = res.getIdentifier("google_sans_regular", "font", pkg)
    val mediumId = res.getIdentifier("google_sans_medium", "font", pkg)
    val semiBoldId = res.getIdentifier("google_sans_semibold", "font", pkg)
    val boldId = res.getIdentifier("google_sans_bold", "font", pkg)

    val fallbackId = listOf(regularId, mediumId, boldId).firstOrNull { it != 0 }
        ?: return FontFamily.SansSerif

    val normalRes = if (regularId != 0) regularId else fallbackId
    val mediumRes = if (mediumId != 0) mediumId else normalRes
    val boldRes = if (boldId != 0) boldId else mediumRes
    val semiBoldRes = when {
        semiBoldId != 0 -> semiBoldId
        mediumId != 0 -> mediumId
        else -> boldRes
    }

    return FontFamily(
        Font(resId = normalRes, weight = FontWeight.Normal),
        Font(resId = mediumRes, weight = FontWeight.Medium),
        Font(resId = semiBoldRes, weight = FontWeight.SemiBold),
        Font(resId = boldRes, weight = FontWeight.Bold)
    )
}

/** Construye la escala Material 3 completa con la familia tipográfica activa. */
fun bikerlyTypography(fontFamily: FontFamily = FontFamily.SansSerif): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.7).sp
    ),
    displayMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp
    ),
    displaySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.45).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.45).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp
    )
)

// No hardcoded colors in Typography so LocalContentColor adapts cleanly across
// Negro OLED, Blanco, Sistema, and Material You dynamic themes.
val BikerlyTypography = bikerlyTypography(FontFamily.SansSerif)

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
