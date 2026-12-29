package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TripEntity
import com.example.domain.Formatters
import com.example.gps.PlaceNames
import com.example.gps.TripMetricsAnalyzer
import com.example.ui.components.AltitudeProfileChart
import com.example.ui.components.ExampleBadge
import com.example.ui.components.FullscreenRouteMap
import com.example.ui.components.NxCard
import com.example.ui.components.NxIconBadge
import com.example.ui.components.NxRoundAction
import com.example.ui.components.NxTopBar
import com.example.ui.components.RoadBandBreakdownBar
import com.example.ui.components.RouteMapCanvas
import com.example.ui.components.SpeedProfileChart
import com.example.ui.components.nxOnColor
import com.example.ui.components.rememberLoggedScrollState
import com.example.ui.components.rememberRouteMapView
import com.example.ui.theme.GroupDivider
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxBlueSoft
import com.example.ui.theme.NxMint
import com.example.ui.theme.NxMintSoft
import com.example.ui.theme.NxOutlineStrong
import com.example.ui.theme.NxRed
import com.example.ui.theme.NxRedSoft
import com.example.ui.theme.NxSurfaceSubtle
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
    val metrics = remember(points) { if (points.size >= 2) TripMetricsAnalyzer.analyze(points) else null }
    val displayDistanceKm = trip.distanceKm
    val displayCost = trip.estimatedCost
    val startMs = trip.startTimeMillis.takeIf { it > 0 } ?: trip.dateMillis
    val routeMapView = rememberRouteMapView()
    var showFullMap by remember { mutableStateOf(false) }
    val endMs = trip.endTimeMillis.takeIf { it > 0 } ?: (startMs + trip.totalTimeSeconds * 1000L)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // Column (no LazyColumn): el mapa nunca se desmonta al hacer scroll.
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberLoggedScrollState("detalle_viaje"))
                .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NxTopBar(
                title = "Detalle del viaje",
                onBack = onBack,
                backTestTag = "trip_detail_back_button",
                trailing = {
                    NxRoundAction(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar viaje",
                        onClick = { onDeleteTrip(trip) },
                        tint = NxRed,
                        containerColor = NxRedSoft,
                        testTag = "trip_detail_delete_button"
                    )
                }
            )

            // Title & Privacy status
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
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = buildString {
                            append(if (trip.isPrivate) "Privado · " else "Local · ")
                            append(Formatters.date(startMs))
                            append(" · ${Formatters.timeOnly(startMs)}–${Formatters.timeOnly(endMs)}")
                            if (trip.isImportedGpx) append(" · GPX")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Origin -> Destination card
            NxCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NxIconBadge(
                        icon = Icons.Rounded.PlayArrow,
                        tint = NxMint,
                        backgroundColor = NxMintSoft,
                        size = 38.dp,
                        iconSize = 20.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Inicio", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
                        Text(PlaceNames.display(trip.origin, "Inicio del viaje"), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    NxIconBadge(
                        icon = Icons.Rounded.Flag,
                        tint = NxBlue,
                        backgroundColor = NxBlueSoft,
                        size = 38.dp,
                        iconSize = 20.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Meta", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
                        Text(PlaceNames.display(trip.destination, "Meta del viaje"), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                }
            }

            // Offline Vector Route Map
            if (points.size >= 2) {
                RouteMapCanvas(points = points, externalMapView = routeMapView, onClick = { showFullMap = true })
            }

            // Primary Stats Grid
            NxCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (kotlin.math.abs(trip.odometerAdjustmentKm) >= 0.01) {
                        val sign = if (trip.odometerAdjustmentKm > 0) "+" else ""
                        Text(
                            text = "Ajuste de odómetro $sign${Formatters.km(trip.odometerAdjustmentKm)} · la distancia GPS no cambia",
                            style = MaterialTheme.typography.bodySmall,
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

            // Speed Band Breakdown
            val urbanKm = metrics?.urbanDistanceKm ?: trip.urbanDistanceKm
            val highwayKm = metrics?.highwayDistanceKm ?: trip.highwayDistanceKm
            val expressKm = metrics?.expresswayDistanceKm ?: trip.expresswayDistanceKm
            if (urbanKm + highwayKm + expressKm > 0.01) {
                NxCard(modifier = Modifier.fillMaxWidth()) {
                    RoadBandBreakdownBar(
                        urbanKm = urbanKm,
                        urbanSec = metrics?.urbanTimeSeconds ?: trip.urbanTimeSeconds,
                        highwayKm = highwayKm,
                        highwaySec = metrics?.highwayTimeSeconds ?: trip.highwayTimeSeconds,
                        expressKm = expressKm,
                        expressSec = metrics?.expresswayTimeSeconds ?: trip.expresswayTimeSeconds
                    )
                }
            }

            // Speed & Altitude Profile Charts
            if (points.size >= 2) {
                NxCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        SpeedProfileChart(points = points)
                        if (points.count { it.altitudeM != null } >= 2) {
                            AltitudeProfileChart(points = points)
                        }
                    }
                }
            }

            // Context variables for consumption learning
            NxCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Condiciones para aprender consumo",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                ToggleRow("Pasajero", trip.hasPassenger) { onUpdateTrip(trip.copy(hasPassenger = it)) }
                HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                ToggleRow("Carga extra", trip.hasExtraLoad) { onUpdateTrip(trip.copy(hasExtraLoad = it)) }
                HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                ToggleRow("Mucho tráfico", trip.heavyTraffic) { onUpdateTrip(trip.copy(heavyTraffic = it)) }
            }

            if (trip.notes.isNotBlank()) {
                NxCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Notas", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text(trip.notes, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = NxBlue, modifier = Modifier.size(15.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
            color = TextPrimary
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = nxOnColor(NxBlue),
                checkedTrackColor = NxBlue,
                uncheckedThumbColor = TextTertiary,
                uncheckedTrackColor = NxSurfaceSubtle,
                uncheckedBorderColor = NxOutlineStrong
            )
        )
    }
}