package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TripEntity
import com.example.domain.Formatters
import com.example.gps.OdometerAdjustmentAssessment
import com.example.gps.OdometerReliability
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
import com.example.ui.theme.LocalNxSemanticColors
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
import kotlin.math.abs

private val OdometerAmber = Color(0xFFF5B700)

@Composable
fun TripDetailScreen(
    trip: TripEntity,
    onBack: () -> Unit,
    onUpdateTrip: (TripEntity) -> Unit,
    onDeleteTrip: (TripEntity) -> Unit,
    showInteractiveMap: Boolean = true
) {
    BackHandler { onBack() }
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current

    val points = remember(trip.pointsJson) { TripMetricsAnalyzer.decodePoints(trip.pointsJson) }
    val metrics = remember(points, trip.totalTimeSeconds) {
        if (points.size >= 2) {
            TripMetricsAnalyzer.analyze(
                rawPoints = points,
                totalElapsedOverrideSeconds = trip.totalTimeSeconds.takeIf { it > 0L }
            )
        } else null
    }

    val displayDistanceKm = metrics?.distanceKm?.takeIf { trip.hasGpsData && points.size >= 2 } ?: trip.distanceKm
    val displayCost = trip.estimatedCost
    val startMs = trip.startTimeMillis.takeIf { it > 0 } ?: trip.dateMillis
    val endMs = trip.endTimeMillis.takeIf { it > 0 } ?: (startMs + trip.totalTimeSeconds * 1000L)

    val totalSec = metrics?.totalTimeSeconds ?: trip.totalTimeSeconds
    val movingSec = metrics?.movingTimeSeconds ?: trip.movingTimeSeconds
    val stoppedSec = metrics?.stoppedTimeSeconds ?: trip.stoppedTimeSeconds
    val pausedSec = metrics?.pausedTimeSeconds ?: 0L
    val noReliableGpsSec = metrics?.noReliableGpsSeconds ?: (totalSec - movingSec - stoppedSec - pausedSec).coerceAtLeast(0L)
    val unclassifiedSec = metrics?.unclassifiedTimeSeconds ?: 0L

    val avgMovingSpeed = metrics?.avgSpeedKmh ?: trip.avgSpeedKmh
    val overallAvgSpeed = metrics?.overallAvgSpeedKmh
        ?: if (totalSec > 0 && displayDistanceKm > 0.0) displayDistanceKm / (totalSec / 3600.0) else 0.0
    val maxSpeed = metrics?.maxSpeedKmh ?: trip.maxSpeedKmh

    val odometerAssessment = remember(displayDistanceKm, trip.odometerAdjustmentKm, metrics) {
        OdometerReliability.evaluate(
            gpsDistanceKm = displayDistanceKm,
            adjustmentKm = trip.odometerAdjustmentKm,
            metrics = metrics
        )
    }
    val hasOdometerInfo = trip.confirmedOdometerKm != null ||
        abs(trip.odometerAdjustmentKm) >= 0.01 ||
        (metrics != null && !metrics.gpsReliable)

    val routeMapView = if (showInteractiveMap && points.size >= 2) rememberRouteMapView() else null
    var showFullMap by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .testTag("trip_detail_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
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
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (trip.isExample) ExampleBadge()
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = buildString {
                            append(if (trip.isPrivate) "Privado · " else "Local · ")
                            append(Formatters.date(startMs))
                            append(" · ${Formatters.timeOnly(startMs)}–${Formatters.timeOnly(endMs)}")
                            if (trip.isImportedGpx) append(" · GPX")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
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
                        tint = semantic.onSuccessContainer,
                        backgroundColor = semantic.successContainer,
                        size = 38.dp,
                        iconSize = 20.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Inicio", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        Text(PlaceNames.display(trip.origin, "Inicio del viaje"), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                    }
                    NxIconBadge(
                        icon = Icons.Rounded.Flag,
                        tint = scheme.onPrimaryContainer,
                        backgroundColor = scheme.primaryContainer,
                        size = 38.dp,
                        iconSize = 20.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Meta", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        Text(PlaceNames.display(trip.destination, "Meta del viaje"), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                    }
                }
            }

            // Tarjeta dedicada de Odómetro claro (Punto 4)
            if (hasOdometerInfo) {
                OdometerClarityCard(
                    gpsDistanceKm = displayDistanceKm,
                    confirmedOdometerKm = trip.confirmedOdometerKm,
                    assessment = odometerAssessment
                )
            }

            // Offline Vector Route Map
            if (showInteractiveMap && points.size >= 2 && routeMapView != null) {
                RouteMapCanvas(points = points, externalMapView = routeMapView, onClick = { showFullMap = true })
            }

            // Primary Stats Grid (2 decimals for distance, consistent times, explainable averages)
            NxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_detail_stats_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatCell(
                            label = "Distancia GPS",
                            value = Formatters.kmPrecise(displayDistanceKm),
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Route
                        )
                        StatCell(
                            label = "Costo estimado",
                            value = Formatters.currency(displayCost),
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.AttachMoney
                        )
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)

                    // Velocidad promedio explicable + máxima confiable
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatCell(
                            label = "Vel. promedio",
                            value = if (avgMovingSpeed > 0.05) Formatters.speed(avgMovingSpeed) else "--",
                            caption = buildString {
                                append("En movimiento")
                                if (overallAvgSpeed > 0.05 && abs(avgMovingSpeed - overallAvgSpeed) >= 2.0) {
                                    append(" · total ${Formatters.speed(overallAvgSpeed)}")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Speed
                        )
                        StatCell(
                            label = "Vel. máxima",
                            value = if (maxSpeed > 0.05) Formatters.speed(maxSpeed) else "--",
                            caption = if (metrics != null && !metrics.gpsReliable) "Solo puntos confiables" else null,
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Speed
                        )
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)

                    // Desglose consistente de tiempos: Total = movimiento + detenido + pausa + sin GPS confiable
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.testTag("trip_detail_time_breakdown")
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCell(
                                label = "Tiempo total",
                                value = Formatters.durationHoursMinutes(totalSec),
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.Schedule
                            )
                            StatCell(
                                label = "En movimiento",
                                value = Formatters.durationHoursMinutes(movingSec),
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.Timer
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCell(
                                label = "Detenido",
                                value = Formatters.durationHoursMinutes(stoppedSec),
                                caption = "${metrics?.stopCount ?: trip.stopCount} paradas",
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.PauseCircleOutline
                            )
                            if (noReliableGpsSec > 0L) {
                                StatCell(
                                    label = "Sin GPS confiable",
                                    value = Formatters.durationHoursMinutes(noReliableGpsSec),
                                    caption = "Señal débil o perdida",
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.GpsOff,
                                    iconTint = OdometerAmber
                                )
                            } else if (pausedSec > 0L) {
                                StatCell(
                                    label = "Pausa manual",
                                    value = Formatters.durationHoursMinutes(pausedSec),
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.PauseCircleOutline
                                )
                            } else {
                                StatCell(
                                    label = "Paradas",
                                    value = "${metrics?.stopCount ?: trip.stopCount}",
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.PauseCircleOutline
                                )
                            }
                        }
                        if (pausedSec > 0L && noReliableGpsSec > 0L) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                StatCell(
                                    label = "Pausa manual",
                                    value = Formatters.durationHoursMinutes(pausedSec),
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.PauseCircleOutline
                                )
                                if (unclassifiedSec > 0L) {
                                    StatCell(
                                        label = "Otros / espera",
                                        value = Formatters.durationHoursMinutes(unclassifiedSec),
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.Schedule
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        } else if (unclassifiedSec > 0L) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                StatCell(
                                    label = "Otros / espera",
                                    value = Formatters.durationHoursMinutes(unclassifiedSec),
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.Schedule
                                )
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    val minAlt = metrics?.minAltitudeM ?: trip.minAltitudeM
                    val maxAlt = metrics?.maxAltitudeM ?: trip.maxAltitudeM
                    if (minAlt != null && maxAlt != null) {
                        HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCell("Altitud mínima", Formatters.altitude(minAlt), modifier = Modifier.weight(1f), icon = Icons.Rounded.Terrain)
                            StatCell("Altitud máxima", Formatters.altitude(maxAlt), modifier = Modifier.weight(1f), icon = Icons.Rounded.Terrain)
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
                    color = scheme.onSurfaceVariant,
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
                    Text("Notas", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(trip.notes, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                }
            }
        }
    }
    if (showFullMap && points.size >= 2) {
        FullscreenRouteMap(points = points, onClose = { showFullMap = false })
    }
}

/**
 * Tarjeta clara de Odómetro en detalle de viaje (Punto 4):
 * - Muestra distancia GPS, odómetro final y diferencia con dos decimales.
 * - Si el GPS no fue confiable o la diferencia es absurda, muestra
 *   "Ajuste no confiable por GPS débil" sin enseñar una diferencia falsa.
 */
@Composable
internal fun OdometerClarityCard(
    gpsDistanceKm: Double,
    confirmedOdometerKm: Double?,
    assessment: OdometerAdjustmentAssessment,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = if (assessment.isReliable) scheme.surfaceContainer else semantic.errorBannerContainer,
        modifier = modifier
            .fillMaxWidth()
            .testTag("trip_detail_odometer_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (assessment.isReliable) scheme.primaryContainer else OdometerAmber.copy(alpha = 0.20f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (assessment.isReliable) Icons.Rounded.Speed else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (assessment.isReliable) scheme.onPrimaryContainer else OdometerAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (assessment.isReliable) "Odómetro y GPS" else OdometerAdjustmentAssessment.UNRELIABLE_TITLE,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface
                    )
                    Text(
                        text = assessment.reasonMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OdometerMiniMetric(
                    label = "Distancia GPS",
                    value = Formatters.kmPrecise(gpsDistanceKm),
                    modifier = Modifier.weight(1f)
                )
                OdometerMiniMetric(
                    label = "Odómetro final",
                    value = confirmedOdometerKm?.let { Formatters.kmPrecise(it) } ?: "Sin confirmar",
                    modifier = Modifier.weight(1f)
                )
                if (assessment.isReliable) {
                    OdometerMiniMetric(
                        label = "Ajuste",
                        value = Formatters.signedKmPrecise(assessment.adjustmentKm),
                        valueColor = scheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun OdometerMiniMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    caption: String? = null,
    iconTint: Color = NxBlue
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(15.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
            color = TextPrimary
        )
        if (!caption.isNullOrBlank()) {
            Spacer(Modifier.height(1.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary
            )
        }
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