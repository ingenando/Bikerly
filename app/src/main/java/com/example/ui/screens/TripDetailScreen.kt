package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TripEntity
import com.example.domain.Formatters
import com.example.gps.PlaceNames
import com.example.gps.TripMetricsAnalyzer
import com.example.ui.components.AltitudeProfileChart
import com.example.ui.components.ExampleBadge
import com.example.ui.components.RoadBandBreakdownBar
import com.example.ui.components.RouteMapCanvas
import com.example.ui.components.rememberRouteMapView
import com.example.ui.components.FullscreenRouteMap
import androidx.compose.foundation.verticalScroll
import com.example.ui.components.rememberLoggedScrollState
import com.example.ui.components.SpeedProfileChart
import com.example.ui.theme.NxOutline
import com.example.ui.theme.GroupDivider
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tabular

@Composable
fun TripDetailScreen(
    trip: TripEntity,
    onBack: () -> Unit,
    onUpdateTrip: (TripEntity) -> Unit,
    onDeleteTrip: (TripEntity) -> Unit
) {
    BackHandler { onBack() }
    val points = remember(trip.pointsJson) { TripMetricsAnalyzer.decodePoints(trip.pointsJson) }
    // Recompute from the same normalized points used by map/charts so old
    // trips saved with the faulty filter show consistent summary values.
    val metrics = remember(points) { if (points.size >= 2) TripMetricsAnalyzer.analyze(points) else null }
    val displayDistanceKm = metrics?.distanceKm ?: trip.distanceKm
    val displayCost = if (metrics != null && trip.distanceKm > 0.01) {
        trip.estimatedCost * (metrics.distanceKm / trip.distanceKm)
    } else trip.estimatedCost
    val startMs = trip.startTimeMillis.takeIf { it > 0 } ?: trip.dateMillis
    val routeMapView = rememberRouteMapView()
    var showFullMap by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val endMs = trip.endTimeMillis.takeIf { it > 0 } ?: (startMs + trip.totalTimeSeconds * 1000L)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // Column (no LazyColumn): el mapa nunca se desmonta al hacer scroll.
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberLoggedScrollState("detalle_viaje"))
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("trip_detail_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                    }
                    Text(
                        text = "Detalle del viaje",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    IconButton(onClick = { onDeleteTrip(trip) }, modifier = Modifier.testTag("trip_detail_delete_button")) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar viaje", tint = NxRed)
                    }
                }
            }

            // Title & Privacy status
            Column {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${PlaceNames.display(trip.origin, "Inicio del viaje")} → ${PlaceNames.display(trip.destination, "Meta del viaje")}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (trip.isExample) ExampleBadge()
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = buildString {
                                append(if (trip.isPrivate) "Privado · " else "Local · ")
                                append(Formatters.date(startMs))
                                append(" · ${Formatters.timeOnly(startMs)}–${Formatters.timeOnly(endMs)}")
                                if (trip.isImportedGpx) append(" · GPX")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = TextTertiary
                        )
                    }
                }
            }

            Column {
                Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFF14181F), border = BorderStroke(0.5.dp, NxOutline), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Inicio", tint = NxBlue, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text("Inicio", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
                            Text(PlaceNames.display(trip.origin, "Inicio del viaje"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Icon(Icons.Rounded.Route, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text("Meta", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
                            Text(PlaceNames.display(trip.destination, "Meta del viaje"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Icon(Icons.Rounded.Flag, contentDescription = "Meta", tint = NxBlue, modifier = Modifier.size(22.dp))
                    }
                }
            }

            // Offline Vector Route Map
            if (points.size >= 2) {
                Column {
                    RouteMapCanvas(points = points, externalMapView = routeMapView, onClick = { showFullMap = true })
                }
            }

            // Primary Stats Grid
            Column {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF141416),
                    border = BorderStroke(0.5.dp, NxOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (kotlin.math.abs(trip.odometerAdjustmentKm) >= 0.01) {
                            val sign = if (trip.odometerAdjustmentKm > 0) "+" else ""
                            Text(
                                text = "Ajuste de odómetro $sign${Formatters.km(trip.odometerAdjustmentKm)} · la distancia GPS no cambia",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCell("Distancia", Formatters.km(displayDistanceKm), Modifier.weight(1f), Icons.Rounded.Route)
                            StatCell("Costo estimado", Formatters.currency(displayCost), Modifier.weight(1f), Icons.Rounded.AttachMoney)
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCell("Tiempo total", Formatters.durationHoursMinutes(metrics?.totalTimeSeconds ?: trip.totalTimeSeconds), Modifier.weight(1f), Icons.Rounded.Schedule)
                            StatCell("En movimiento", Formatters.durationHoursMinutes(metrics?.movingTimeSeconds ?: trip.movingTimeSeconds), Modifier.weight(1f), Icons.Rounded.Timer)
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCell("Vel. promedio", Formatters.speed(metrics?.avgSpeedKmh ?: trip.avgSpeedKmh), Modifier.weight(1f), Icons.Rounded.Speed)
                            StatCell("Vel. máxima", Formatters.speed(metrics?.maxSpeedKmh ?: trip.maxSpeedKmh), Modifier.weight(1f), Icons.Rounded.Speed)
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCell("Paradas", "${metrics?.stopCount ?: trip.stopCount}", Modifier.weight(1f), Icons.Rounded.PauseCircleOutline)
                            StatCell("Tiempo detenido", Formatters.durationHoursMinutes(metrics?.stoppedTimeSeconds ?: trip.stoppedTimeSeconds), Modifier.weight(1f), Icons.Rounded.PauseCircleOutline)
                        }
                        val minAlt = metrics?.minAltitudeM ?: trip.minAltitudeM
                        val maxAlt = metrics?.maxAltitudeM ?: trip.maxAltitudeM
                        if (minAlt != null && maxAlt != null) {
                            HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                            Row(modifier = Modifier.fillMaxWidth()) {
                                StatCell("Altitud mínima", Formatters.altitude(minAlt), Modifier.weight(1f), Icons.Rounded.Terrain)
                                StatCell("Altitud máxima", Formatters.altitude(maxAlt), Modifier.weight(1f), Icons.Rounded.Terrain)
                            }
                        }
                    }
                }
            }

            // Speed Band Breakdown (Urbana, Carretera, Autopista)
            val urbanKm = metrics?.urbanDistanceKm ?: trip.urbanDistanceKm
            val highwayKm = metrics?.highwayDistanceKm ?: trip.highwayDistanceKm
            val expressKm = metrics?.expresswayDistanceKm ?: trip.expresswayDistanceKm
            if (urbanKm + highwayKm + expressKm > 0.01) {
                Column {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF141416),
                        border = BorderStroke(0.5.dp, NxOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RoadBandBreakdownBar(
                            urbanKm = urbanKm,
                            urbanSec = metrics?.urbanTimeSeconds ?: trip.urbanTimeSeconds,
                            highwayKm = highwayKm,
                            highwaySec = metrics?.highwayTimeSeconds ?: trip.highwayTimeSeconds,
                            expressKm = expressKm,
                            expressSec = metrics?.expresswayTimeSeconds ?: trip.expresswayTimeSeconds,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            }

            // Speed & Altitude Profile Charts
            if (points.size >= 2) {
                Column {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF141416),
                        border = BorderStroke(0.5.dp, NxOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            SpeedProfileChart(points = points)
                            if (points.count { it.altitudeM != null } >= 2) {
                                HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                                AltitudeProfileChart(points = points)
                            }
                        }
                    }
                }
            }

            // Context variables for consumption learning
            Column {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF141416),
                    border = BorderStroke(0.5.dp, NxOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                        Text(
                            text = "Condiciones para aprender consumo",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextTertiary,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                        ToggleRow("Pasajero", trip.hasPassenger) { onUpdateTrip(trip.copy(hasPassenger = it)) }
                        HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                        ToggleRow("Carga extra", trip.hasExtraLoad) { onUpdateTrip(trip.copy(hasExtraLoad = it)) }
                        HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                        ToggleRow("Mucho tráfico", trip.heavyTraffic) { onUpdateTrip(trip.copy(heavyTraffic = it)) }
                    }
                }
            }

            if (trip.notes.isNotBlank()) {
                Column {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF141416),
                        border = BorderStroke(0.5.dp, NxOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Notas", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
                            Spacer(Modifier.height(4.dp))
                            Text(trip.notes, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
    if (showFullMap && points.size >= 2) {
        FullscreenRouteMap(points = points, onClose = { showFullMap = false })
    }
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = NxBlue, modifier = Modifier.size(14.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold).tabular(),
            color = TextPrimary
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NxBlue)
        )
    }
}