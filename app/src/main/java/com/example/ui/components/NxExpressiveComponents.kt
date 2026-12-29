package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Material 3 Expressive scalloped organic shape (cookie/flower badge) implemented
 * with Compose Path so it works identically on every Material 3 version.
 */
fun scallopedShape(lobes: Int = 8, amplitude: Float = 0.085f): Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val baseR = (minOf(size.width, size.height) / 2f) / (1f + amplitude)
    val steps = lobes * 20
    for (i in 0..steps) {
        val theta = (2.0 * PI * i) / steps
        val r = baseR * (1f + amplitude * cos(lobes * theta).toFloat())
        val x = cx + r * cos(theta).toFloat()
        val y = cy + r * sin(theta).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private val DefaultScallopedShape = scallopedShape(lobes = 8, amplitude = 0.085f)

/** Reusable scalloped Expressive icon badge for services, alerts, and trip highlights. */
@Composable
fun NxScallopedBadge(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    iconSize: Dp = 22.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = DefaultScallopedShape,
        color = containerColor
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Material 3 Expressive Connected Button Group (borderless tonal separation):
 * active item expands to a full capsule in `primary`; inactive items use
 * `surfaceContainer` with tight inner radii and outer rounded ends.
 */
@Composable
fun NxConnectedSegmentedBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = "seg"
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val shape = when {
                selected -> CircleShape
                options.size == 1 -> CircleShape
                idx == 0 -> RoundedCornerShape(
                    topStart = 24.dp,
                    bottomStart = 24.dp,
                    topEnd = 6.dp,
                    bottomEnd = 6.dp
                )
                idx == options.lastIndex -> RoundedCornerShape(
                    topStart = 6.dp,
                    bottomStart = 6.dp,
                    topEnd = 24.dp,
                    bottomEnd = 24.dp
                )
                else -> RoundedCornerShape(6.dp)
            }
            val bgColor by animateColorAsState(
                targetValue = if (selected) scheme.primary else scheme.surfaceContainer,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "connSegBg"
            )
            val txtColor by animateColorAsState(
                targetValue = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                label = "connSegTxt"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("${tagPrefix}_$idx")
                    .clip(shape)
                    .background(bgColor)
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = txtColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Expressive segmented list item shape (big outer corners, subtle inner corners). */
fun nxSegmentedItemShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(26.dp)
    index == 0 -> RoundedCornerShape(
        topStart = 26.dp,
        topEnd = 26.dp,
        bottomStart = 6.dp,
        bottomEnd = 6.dp
    )
    index == count - 1 -> RoundedCornerShape(
        topStart = 6.dp,
        topEnd = 6.dp,
        bottomStart = 26.dp,
        bottomEnd = 26.dp
    )
    else -> RoundedCornerShape(6.dp)
}

/** Material 3 Expressive Extended FAB (squircle 20dp, borderless, primary role). */
@Composable
fun NxExtendedFab(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = scheme.primary,
        contentColor = scheme.onPrimary,
        shadowElevation = 6.dp,
        modifier = modifier
            .heightIn(min = 56.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.onPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = scheme.onPrimary,
                maxLines = 1
            )
        }
    }
}

/** Picks a meaningful icon for a maintenance reminder or service title. */
fun serviceIconFor(title: String): ImageVector {
    val t = title.lowercase()
    return when {
        "aire" in t || "filtro" in t -> Icons.Rounded.Air
        "aceite" in t || "líquido" in t || "liquido" in t -> Icons.Rounded.WaterDrop
        "llanta" in t || "presión" in t || "presion" in t -> Icons.Rounded.TireRepair
        "bujía" in t || "bujia" in t || "batería" in t || "bateria" in t -> Icons.Rounded.Bolt
        "cadena" in t -> Icons.Rounded.Settings
        else -> Icons.Rounded.Build
    }
}
