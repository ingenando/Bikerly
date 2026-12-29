package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GroupDivider
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxBlueSoft
import com.example.ui.theme.NxCyan
import com.example.ui.theme.NxCyanSoft
import com.example.ui.theme.NxIndigo
import com.example.ui.theme.NxIndigoSoft
import com.example.ui.theme.NxMint
import com.example.ui.theme.NxMintSoft
import com.example.ui.theme.NxOutline
import com.example.ui.theme.NxOutlineStrong
import com.example.ui.theme.NxRed
import com.example.ui.theme.NxRedSoft
import com.example.ui.theme.NxSurface
import com.example.ui.theme.NxSurfaceSubtle
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.util.Locale

/** Pure OLED black canvas (or clean light surface in light mode) — zero blue-graphite wash. */
@Composable
fun AmbientOledBackdrop(
    modifier: Modifier = Modifier,
    accentGlow: Color = NxBlue,
    content: @Composable BoxScope.() -> Unit
) {
    @Suppress("UNUSED_EXPRESSION")
    accentGlow
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack),
        content = content
    )
}

/** Circular tonal icon button matching Lector NX's RoundAction (48dp touch target). */
@Composable
fun NxRoundAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    tint: Color? = null,
    containerColor: Color? = null,
    testTag: String? = null
) {
    val bg = containerColor ?: if (selected) NxBlueSoft else NxSurfaceSubtle
    val fg = tint ?: if (selected) NxBlue else TextPrimary
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = bg,
        modifier = modifier
            .size(48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .alpha(if (enabled) 1f else 0.45f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = fg,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** Circular soft-tinted icon badge matching Lector NX's IconBadge(round = true). */
@Composable
fun NxIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = NxBlue,
    backgroundColor: Color = NxBlueSoft,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = backgroundColor
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/** Top heading bar matching Lector NX's TopHeading with 48dp circular back button. */
@Composable
fun NxTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    backTestTag: String? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onBack != null) {
            NxRoundAction(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Volver",
                onClick = onBack,
                testTag = backTestTag
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing()
    }
}

@Composable
fun NxCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    containerColor: Color = NxSurface,
    borderColor: Color = Color.Transparent,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    testTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val baseMod = modifier
        .let { if (testTag != null) it.testTag(testTag) else it }
        .clip(shape)
        .background(containerColor)
        .let { if (borderColor != Color.Transparent) it.border(0.75.dp, borderColor, shape) else it }
        .alpha(if (enabled) 1f else 0.55f)
        .let { if (onClick != null) it.clickable(enabled = enabled, onClick = onClick) else it }

    Column(
        modifier = baseMod.padding(contentPadding),
        content = content
    )
}

/** Grouped tonal container matching Lector NX's SectionCard(outlined = false). */
@Composable
fun NxGroupedCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    containerColor: Color = NxSurface,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor
    ) {
        Column(content = content)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = NxBlueSoft,
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = NxBlue,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun GroupCaption(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(Locale.forLanguageTag("es")),
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        ),
        color = TextSecondary,
        modifier = modifier.padding(start = 6.dp, top = 4.dp, bottom = 6.dp)
    )
}

@Composable
fun NxSettingsSection(
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (header != null) {
            GroupCaption(header)
        }
        content()
        if (footer != null) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 2.dp)
            )
        }
    }
}

@Composable
fun GroupedRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = NxBlue,
    leadingBg: Color = NxBlueSoft,
    trailingText: String? = null,
    trailingTint: Color = TextSecondary,
    showChevron: Boolean = false,
    showDivider: Boolean = true,
    enabled: Boolean = true,
    standalone: Boolean = true,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val containerMod = if (standalone) {
        modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.55f)
            .clip(RoundedCornerShape(26.dp))
            .background(NxSurface)
    } else {
        modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.55f)
    }

    Column(modifier = containerMod) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .let { if (testTag != null) it.testTag(testTag) else it }
                .let { if (onClick != null) it.clickable(enabled = enabled, onClick = onClick) else it }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                NxIconBadge(
                    icon = leadingIcon,
                    tint = leadingTint,
                    backgroundColor = leadingBg,
                    size = 44.dp,
                    iconSize = 22.dp
                )
                Spacer(Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!trailingText.isNullOrBlank()) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelLarge,
                    color = trailingTint,
                    maxLines = 1
                )
            }
            if (trailingContent != null) {
                Spacer(Modifier.width(10.dp))
                trailingContent()
            }
            if (showChevron) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TextTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (!standalone && showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 18.dp),
                thickness = 0.5.dp,
                color = GroupDivider
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    tint: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = backgroundColor,
        shape = CircleShape
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp
            ),
            color = tint,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun ExampleBadge(modifier: Modifier = Modifier) {
    StatusPill(
        label = "Ejemplo",
        tint = NxIndigo,
        backgroundColor = NxIndigoSoft,
        modifier = modifier
    )
}

@Composable
fun EstimatedFuelGauge(
    percent: Float?,
    reservePercent: Float,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp
) {
    val safePct = (percent ?: 0f).coerceIn(0f, 1f)
    val safeReserve = reservePercent.coerceIn(0.05f, 0.35f)
    val barColor = when {
        percent == null -> TextTertiary
        safePct <= safeReserve -> NxRed
        safePct <= safeReserve + 0.15f -> NxCyan
        else -> NxMint
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(TextPrimary.copy(alpha = 0.09f))
    ) {
        if (percent != null) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(safePct)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(barColor.copy(alpha = 0.78f), barColor)
                        )
                    )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(safeReserve)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(TextPrimary.copy(alpha = 0.65f))
            )
        }
    }
}

@Composable
fun SegmentedPillBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = "seg"
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        color = NxSurface,
        shape = CircleShape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { idx, label ->
                val isSelected = idx == selectedIndex
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) NxBlue else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "segBg"
                )
                val txtColor by animateColorAsState(
                    targetValue = if (isSelected) nxOnColor(NxBlue) else TextSecondary,
                    label = "segTxt"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("${tagPrefix}_$idx")
                        .clip(CircleShape)
                        .background(bgColor)
                        .clickable { onSelect(idx) }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = txtColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun PrimaryNxButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = NxBlue,
    contentColor: Color = nxOnColor(containerColor),
    icon: ImageVector? = null,
    testTag: String? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        shape = RoundedCornerShape(28.dp),
        color = if (enabled) containerColor else NxSurfaceSubtle,
        onClick = onClick,
        enabled = enabled
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val fg = if (enabled) contentColor else TextTertiary
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = fg,
                maxLines = 2,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SecondaryNxButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TextPrimary,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        shape = RoundedCornerShape(28.dp),
        color = NxSurfaceSubtle,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                color = tint,
                maxLines = 2,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Dashed-outline expressive empty state matching Lector NX's EmptyLibraryCard. */
@Composable
fun EmptyNxState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val outline = NxOutlineStrong
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = NxSurface
    ) {
        Box {
            Canvas(Modifier.matchParentSize()) {
                val inset = 1.dp.toPx()
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - 2 * inset, size.height - 2 * inset),
                    cornerRadius = CornerRadius(31.dp.toPx()),
                    style = Stroke(
                        width = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                    )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NxIconBadge(
                    icon = icon,
                    tint = NxBlue,
                    backgroundColor = NxBlueSoft,
                    size = 56.dp,
                    iconSize = 28.dp
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.height(18.dp))
                    PrimaryNxButton(
                        text = actionLabel,
                        onClick = onAction,
                        modifier = Modifier.fillMaxWidth(0.82f)
                    )
                }
            }
        }
    }
}

@Composable
fun ExampleBanner(
    onClearExamples: () -> Unit,
    modifier: Modifier = Modifier
) {
    NxCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        containerColor = NxIndigoSoft,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Datos de ejemplo visibles",
                    style = MaterialTheme.typography.labelLarge,
                    color = NxIndigo
                )
                Text(
                    text = "Separados de tus registros reales",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Spacer(Modifier.width(10.dp))
            Surface(
                shape = CircleShape,
                color = NxSurfaceSubtle,
                onClick = onClearExamples,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("clear_examples_banner_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "Borrar",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun statusColorsFor(label: String): Pair<Color, Color> = when (label) {
    "Confirmado", "Al día", "Resuelta" -> NxMint to NxMintSoft
    "Estimado", "Próximo", "Inspección" -> NxCyan to NxCyanSoft
    "Vencido", "Alta" -> NxRed to NxRedSoft
    else -> NxIndigo to NxIndigoSoft
}

@Composable
fun animatedSpacerHeight(expanded: Boolean, target: Dp): Dp {
    val h by animateDpAsState(
        targetValue = if (expanded) target else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "spacerH"
    )
    return h
}
