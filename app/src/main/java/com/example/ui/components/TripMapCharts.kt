package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.Formatters
import com.example.gps.TripPoint
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosMint
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tabular
import kotlin.math.cos

/**
 * Offline, zero-API-key vector route map rendered natively on OLED dark Canvas.
 * Uses aspect-preserving cosine-latitude projection and colors segments by speed band:
 * Urbana (<50 km/h) = Blue, Carretera (50-90 km/h) = Mint, Autopista (>90 km/h) = Cyan.
 */
@Composable
fun RouteMapCanvas(
    points: List<TripPoint>,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(shape)
            .background(Color(0xFF0A0C10))
            .border(0.75.dp, GlassHairline, shape)
    ) {
        if (points.size < 2) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Sin trazo GPS para este viaje",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextTertiary
                )
            }
            return@Box
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val pad = 26.dp.toPx()

            // Subtle Apple Maps-inspired dark cartographic grid
            val gridStep = 36.dp.toPx()
            val gridColor = Color.White.copy(alpha = 0.045f)
            var gx = gridStep
            while (gx < w) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                gx += gridStep
            }
            var gy = gridStep
            while (gy < h) {
                drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                gy += gridStep
            }

            val minLat = points.minOf { it.latitude }
            val maxLat = points.maxOf { it.latitude }
            val minLon = points.minOf { it.longitude }
            val maxLon = points.maxOf { it.longitude }

            val midLatRad = Math.toRadians((minLat + maxLat) / 2.0)
            val cosLat = cos(midLatRad).coerceAtLeast(0.2)

            val spanLon = ((maxLon - minLon) * cosLat).coerceAtLeast(0.0005)
            val spanLat = (maxLat - minLat).coerceAtLeast(0.0005)

            val drawW = (w - pad * 2).coerceAtLeast(1f)
            val drawH = (h - pad * 2).coerceAtLeast(1f)
            val scale = minOf(drawW / spanLon, drawH / spanLat)

            val offsetX = (w - spanLon * scale) / 2.0
            val offsetY = (h - spanLat * scale) / 2.0

            fun project(pt: TripPoint): Offset {
                val x = (offsetX + (pt.longitude - minLon) * cosLat * scale).toFloat()
                val y = (offsetY + (maxLat - pt.latitude) * scale).toFloat()
                return Offset(x, y)
            }

            // Soft underlay path for polish
            val fullPath = Path().apply {
                val first = project(points.first())
                moveTo(first.x, first.y)
                for (i in 1 until points.size) {
                    val p = project(points[i])
                    lineTo(p.x, p.y)
                }
            }
            drawPath(
                path = fullPath,
                color = IosBlue.copy(alpha = 0.16f),
                style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Speed-colored route segments
            for (i in 1 until points.size) {
                val p0 = project(points[i - 1])
                val p1 = project(points[i])
                val spd = points[i].speedKmh
                val segColor = when {
                    spd > 90.0 -> IosCyan
                    spd >= 50.0 -> IosMint
                    else -> IosBlue
                }
                drawLine(
                    color = segColor,
                    start = p0,
                    end = p1,
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Start pin
            val startPt = project(points.first())
            drawCircle(color = IosMint.copy(alpha = 0.28f), radius = 10.dp.toPx(), center = startPt)
            drawCircle(color = IosMint, radius = 5.dp.toPx(), center = startPt)
            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = startPt)

            // End pin
            val endPt = project(points.last())
            drawCircle(color = Color.White.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = endPt)
            drawCircle(color = Color.White, radius = 5.dp.toPx(), center = endPt)
            drawCircle(color = Color(0xFF0A0C10), radius = 2.dp.toPx(), center = endPt)
        }

        // Minimal legend at bottom-left
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot("Urbana", IosBlue)
            LegendDot("Carretera", IosMint)
            LegendDot("Autopista", IosCyan)
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextSecondary)
    }
}

@Composable
fun SpeedProfileChart(
    points: List<TripPoint>,
    modifier: Modifier = Modifier
) {
    val speeds = points.map { it.speedKmh }
    if (speeds.size < 2) return
    val maxSpd = speeds.maxOrNull()?.coerceAtLeast(20.0) ?: 60.0

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Perfil de velocidad", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Text("Máx ${Formatters.speed(maxSpd)}", style = MaterialTheme.typography.labelSmall.tabular(), color = TextTertiary)
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        ) {
            val w = size.width
            val h = size.height
            val step = (speeds.size - 1).coerceAtLeast(1)
            val line = Path()
            val fill = Path()
            speeds.forEachIndexed { idx, s ->
                val x = (idx.toFloat() / step) * w
                val y = h - ((s / maxSpd).toFloat().coerceIn(0f, 1f) * (h - 8.dp.toPx())) - 4.dp.toPx()
                if (idx == 0) {
                    line.moveTo(x, y)
                    fill.moveTo(x, h)
                    fill.lineTo(x, y)
                } else {
                    line.lineTo(x, y)
                    fill.lineTo(x, y)
                }
            }
            fill.lineTo(w, h)
            fill.close()

            drawPath(
                path = fill,
                brush = Brush.verticalGradient(listOf(IosBlue.copy(alpha = 0.28f), Color.Transparent))
            )
            drawPath(
                path = line,
                color = IosBlue,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun AltitudeProfileChart(
    points: List<TripPoint>,
    modifier: Modifier = Modifier
) {
    val alts = points.mapNotNull { it.altitudeM }
    if (alts.size < 2) return
    val minAlt = alts.minOrNull() ?: 0.0
    val maxAlt = alts.maxOrNull()?.coerceAtLeast(minAlt + 5.0) ?: (minAlt + 10.0)
    val span = (maxAlt - minAlt).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Altitud aproximada", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Text(
                "${Formatters.altitude(minAlt)} – ${Formatters.altitude(maxAlt)}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = TextTertiary
            )
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        ) {
            val w = size.width
            val h = size.height
            val step = (alts.size - 1).coerceAtLeast(1)
            val line = Path()
            val fill = Path()
            alts.forEachIndexed { idx, a ->
                val x = (idx.toFloat() / step) * w
                val y = h - (((a - minAlt) / span).toFloat().coerceIn(0f, 1f) * (h - 8.dp.toPx())) - 4.dp.toPx()
                if (idx == 0) {
                    line.moveTo(x, y)
                    fill.moveTo(x, h)
                    fill.lineTo(x, y)
                } else {
                    line.lineTo(x, y)
                    fill.lineTo(x, y)
                }
            }
            fill.lineTo(w, h)
            fill.close()

            drawPath(
                path = fill,
                brush = Brush.verticalGradient(listOf(IosMint.copy(alpha = 0.24f), Color.Transparent))
            )
            drawPath(
                path = line,
                color = IosMint,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun RoadBandBreakdownBar(
    urbanKm: Double,
    urbanSec: Long,
    highwayKm: Double,
    highwaySec: Long,
    expressKm: Double,
    expressSec: Long,
    modifier: Modifier = Modifier
) {
    val total = (urbanKm + highwayKm + expressKm).coerceAtLeast(0.001)
    val uFrac = (urbanKm / total).toFloat()
    val hFrac = (highwayKm / total).toFloat()
    val eFrac = (expressKm / total).toFloat()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Tipo de vía", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            if (uFrac > 0.01f) Box(Modifier.fillMaxHeight().weight(uFrac).background(IosBlue))
            if (hFrac > 0.01f) Box(Modifier.fillMaxHeight().weight(hFrac).background(IosMint))
            if (eFrac > 0.01f) Box(Modifier.fillMaxHeight().weight(eFrac).background(IosCyan))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BandMetric("Urbana", urbanKm, urbanSec, IosBlue)
            BandMetric("Carretera", highwayKm, highwaySec, IosMint)
            BandMetric("Autopista", expressKm, expressSec, IosCyan)
        }
    }
}

@Composable
private fun BandMetric(label: String, km: Double, sec: Long, color: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        }
        Text(Formatters.km(km), style = MaterialTheme.typography.labelLarge.tabular(), color = TextSecondary)
        Text(Formatters.durationHoursMinutes(sec), style = MaterialTheme.typography.labelSmall.tabular(), color = TextTertiary)
    }
}
