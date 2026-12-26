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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tabular
import kotlin.math.cos

/**
 * Mapa real OpenStreetMap (osmdroid, sin llave de Google).
 *
 * One MapView is created for the composition and reused. Recording updates
 * only move the polyline/markers; they never recreate the map or log tile
 * loading per point. The preview is non-interactive inside scrolling lists,
 * which removes the Compose scroll vs MapView touch freeze/crash.
 */
@Composable
fun RouteMapCanvas(
    points: List<TripPoint>,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp)
            .clip(shape)
            .background(Color(0xFF0A0C10))
            .border(0.5.dp, GlassHairline, shape)
    ) {
        if (points.size < 2) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Sin trazo GPS para este viaje", style = MaterialTheme.typography.bodyMedium, color = TextTertiary)
            }
            return@Box
        }
        val mapView = remember {
            val config = Configuration.getInstance()
            config.load(context, context.getSharedPreferences("osmdroid", android.content.Context.MODE_PRIVATE))
            config.userAgentValue = "CopilotoNX/1.4.0 (Android; com.cloudnx.copiloto)"
            config.osmdroidBasePath = java.io.File(context.cacheDir, "osmdroid").apply { mkdirs() }
            config.osmdroidTileCache = java.io.File(config.osmdroidBasePath, "tiles").apply { mkdirs() }
            config.tileFileSystemCacheMaxBytes = 80L * 1024L * 1024L
            com.example.logging.AppLog.init(context)
            com.example.logging.AppLog.logThrottled("mapa_creado", 60_000L, "mapa", "MapView creado una vez")
            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setUseDataConnection(true)
                // Non-interactive preview: parent LazyColumn owns scrolling.
                setMultiTouchControls(false)
                setBuiltInZoomControls(false)
                isClickable = false
                isFocusable = false
                isHorizontalMapRepetitionEnabled = false
                isVerticalMapRepetitionEnabled = false
                minZoomLevel = 3.0
                maxZoomLevel = 19.0
            }
        }
        val routeLine = remember(mapView) {
            Polyline(mapView).apply {
                outlinePaint.color = android.graphics.Color.rgb(37, 99, 235)
                outlinePaint.strokeWidth = 11f
                outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
                mapView.overlays.add(this)
            }
        }
        val startMarker = remember(mapView) { Marker(mapView).also { mapView.overlays.add(it) } }
        val endMarker = remember(mapView) { Marker(mapView).also { mapView.overlays.add(it) } }
        DisposableEffect(mapView, lifecycleOwner) {
            val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                when (event) {
                    androidx.lifecycle.Lifecycle.Event.ON_RESUME -> runCatching { mapView.onResume() }
                    androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> runCatching { mapView.onPause() }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            runCatching { mapView.onResume() }
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                runCatching { mapView.onPause() }
                runCatching { mapView.onDetach() }
            }
        }
        AndroidView(
            factory = { mapView },
            update = { view ->
                val geoPoints = points.map { GeoPoint(it.latitude, it.longitude) }
                val first = geoPoints.first()
                val last = geoPoints.last()
                val signature = "${points.size}:${points.last().timestampMillis}"
                if (view.tag != signature) {
                    view.tag = signature
                    routeLine.setPoints(geoPoints)
                    startMarker.apply {
                        position = first
                        title = "Inicio"
                        snippet = "Salida"
                        icon = pinDrawable(context, "▶", android.graphics.Color.rgb(48, 209, 88))
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    endMarker.apply {
                        position = last
                        title = "Meta"
                        snippet = "Llegada"
                        icon = pinDrawable(context, "⚑", android.graphics.Color.rgb(37, 99, 235))
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    view.post {
                        runCatching {
                            val box = BoundingBox.fromGeoPoints(geoPoints)
                            if (box.latNorth == box.latSouth && box.lonEast == box.lonWest) {
                                view.controller.setZoom(16.0)
                                view.controller.setCenter(first)
                            } else {
                                view.zoomToBoundingBox(box, false, 72)
                            }
                        }.onFailure {
                            com.example.logging.AppLog.logThrottled(
                                "mapa_zoom", 60_000L, "mapa",
                                "zoom falló: ${it.javaClass.simpleName}",
                                com.example.logging.AppLog.Level.WARN
                            )
                        }
                    }
                    view.invalidate()
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        Text(
            text = "© OpenStreetMap contributors",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextSecondary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.65f)).padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/** Clear Inicio/Meta pins drawn locally; no default osmdroid hand marker. */
private fun pinDrawable(
    context: android.content.Context,
    glyph: String,
    fillColor: Int
): android.graphics.drawable.Drawable {
    val density = context.resources.displayMetrics.density
    val width = (38 * density).toInt()
    val height = (46 * density).toInt()
    val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.color = fillColor
    canvas.drawCircle(width / 2f, width / 2f, width * 0.42f, paint)
    val tail = android.graphics.Path().apply {
        moveTo(width * 0.34f, width * 0.78f)
        lineTo(width * 0.66f, width * 0.78f)
        lineTo(width / 2f, height.toFloat())
        close()
    }
    canvas.drawPath(tail, paint)
    paint.color = android.graphics.Color.WHITE
    paint.style = android.graphics.Paint.Style.STROKE
    paint.strokeWidth = 2.2f * density
    canvas.drawCircle(width / 2f, width / 2f, width * 0.42f, paint)
    paint.style = android.graphics.Paint.Style.FILL
    paint.textAlign = android.graphics.Paint.Align.CENTER
    paint.textSize = 17f * density
    paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
    val y = width / 2f - (paint.descent() + paint.ascent()) / 2f
    canvas.drawText(glyph, width / 2f, y, paint)
    return android.graphics.drawable.BitmapDrawable(context.resources, bitmap)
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
    val speeds = com.example.gps.TripMetricsAnalyzer.normalizedPoints(points).map { it.speedKmh }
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
    val alts = com.example.gps.TripMetricsAnalyzer.normalizedPoints(points).mapNotNull { it.altitudeM }
    if (alts.size < 2) return
    val minAlt = alts.minOrNull() ?: 0.0
    val maxAlt = alts.maxOrNull() ?: minAlt
    val span = (maxAlt - minAlt).coerceAtLeast(5.0)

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
                .background(TextPrimary.copy(alpha = 0.08f))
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
