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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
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
 * Mapa real OpenStreetMap (osmdroid, sin llave de Google) con la ruta sobre calles.
 * Si no hay internet, osmdroid usa su caché de mosaicos; la ruta y los pines se
 * siguen dibujando aunque el fondo no cargue.
 */
@Composable
fun RouteMapCanvas(
    points: List<TripPoint>,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    val context = LocalContext.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp)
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
        val geoPoints = remember(points) { points.map { GeoPoint(it.latitude, it.longitude) } }
        val mapView = remember {
            Configuration.getInstance().userAgentValue = context.packageName
            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                isHorizontalMapRepetitionEnabled = false
                isVerticalMapRepetitionEnabled = false
            }
        }
        DisposableEffect(mapView) {
            mapView.onResume()
            onDispose { mapView.onPause(); mapView.onDetach() }
        }
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { map ->
                map.overlays.clear()
                val line = Polyline(map).apply {
                    setPoints(geoPoints)
                    outlinePaint.color = android.graphics.Color.rgb(10, 132, 255)
                    outlinePaint.strokeWidth = 10f
                    outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                    outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
                }
                map.overlays.add(line)
                map.overlays.add(Marker(map).apply {
                    position = geoPoints.first(); title = "Inicio"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                })
                map.overlays.add(Marker(map).apply {
                    position = geoPoints.last(); title = "Fin"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                })
                map.post {
                    runCatching {
                        val box = BoundingBox.fromGeoPoints(geoPoints)
                        map.zoomToBoundingBox(box, false, 72)
                    }
                }
                map.invalidate()
            }
        )
        Text(
            text = "© OpenStreetMap contributors",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextSecondary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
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
