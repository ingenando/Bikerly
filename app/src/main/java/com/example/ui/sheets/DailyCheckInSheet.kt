package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyCheckInEntity
import com.example.domain.Formatters
import com.example.domain.TodayGpsSummary
import com.example.ui.components.NxBottomSheet
import com.example.ui.components.NxSectionLabel
import com.example.ui.components.NxSegment
import com.example.ui.components.NxSegmentedControl
import com.example.ui.components.NxSheetFooter
import com.example.ui.components.NxTextField
import com.example.ui.components.NxToggleCard
import com.example.ui.components.SheetHeader
import com.example.ui.theme.NxMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tabular

/**
 * Smart end-of-day quick check-in for adaptive consumption learning.
 * If GPS trips exist today, automatically uses GPS distance, stops & route type,
 * and asks ONLY what GPS doesn't know: passenger, extra load, odometer confirmation & refuel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyCheckInSheet(
    currentOdometerKm: Double,
    todayGps: TodayGpsSummary?,
    onDismiss: () -> Unit,
    onSave: (DailyCheckInEntity, openFuelAfter: Boolean) -> Unit
) {
    var odometer by remember { mutableStateOf(Formatters.plainNumber(currentOdometerKm)) }
    var didRefuel by remember { mutableStateOf(false) }
    var hasPassenger by remember { mutableStateOf(false) }
    var heavyTraffic by remember { mutableStateOf(false) }
    var hasExtraLoad by remember { mutableStateOf(false) }
    var routeType by remember { mutableStateOf(todayGps?.detectedRouteType ?: "Ciudad") }

    val routeOptions = listOf("Ciudad", "Mixto", "Carretera")

    NxBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = "Cierre rápido del día",
            subtitle = if (todayGps != null) {
                "Ya tenemos tus datos GPS de hoy. Solo completa lo que el GPS no sabe."
            } else {
                "Ayuda a Bikerly a estimar mejor tu consumo según cómo rodaste hoy."
            },
            onCancel = onDismiss,
            icon = Icons.Rounded.Checklist
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (todayGps != null) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = NxMint.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, NxMint.copy(alpha = 0.40f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(NxMint.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.GpsFixed,
                                contentDescription = null,
                                tint = NxMint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(13.dp))
                        Column {
                            Text(
                                text = "DETECTADO POR GPS HOY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = NxMint
                            )
                            Text(
                                text = Formatters.km(todayGps.distanceKm),
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp).tabular(),
                                color = TextPrimary
                            )
                            Text(
                                text = "${Formatters.durationHoursMinutes(todayGps.totalTimeSeconds)} · ${todayGps.stopCount} paradas · ${todayGps.detectedRouteType}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextTertiary
                            )
                        }
                    }
                }
            }

            NxTextField(
                value = odometer,
                onValueChange = { odometer = it },
                label = if (todayGps != null) "Confirmar odómetro actual" else "¿Cuál es tu odómetro actual?",
                suffix = "km",
                keyboardType = KeyboardType.Decimal,
                testTag = "checkin_odometer_input",
                icon = Icons.Rounded.Speed,
                emphasized = true
            )

            NxToggleCard(
                title = "¿Cargaste gasolina hoy?",
                subtitle = if (didRefuel) "Al guardar se abre el registro de carga" else null,
                icon = Icons.Rounded.LocalGasStation,
                checked = didRefuel,
                onCheckedChange = { didRefuel = it }
            )
            NxToggleCard(
                title = "¿Llevaste pasajero?",
                icon = Icons.Rounded.Person,
                checked = hasPassenger,
                onCheckedChange = { hasPassenger = it }
            )

            if (todayGps != null) {
                NxToggleCard(
                    title = "¿Llevaste carga extra?",
                    icon = Icons.Rounded.Luggage,
                    checked = hasExtraLoad,
                    onCheckedChange = { hasExtraLoad = it }
                )
            } else {
                NxToggleCard(
                    title = "¿Hubo mucho tráfico?",
                    icon = Icons.Rounded.Traffic,
                    checked = heavyTraffic,
                    onCheckedChange = { heavyTraffic = it }
                )
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    NxSectionLabel("¿Fue más ciudad o carretera?")
                    NxSegmentedControl(
                        options = routeOptions.map { option ->
                            NxSegment(
                                label = option,
                                icon = when (option) {
                                    "Ciudad" -> Icons.Rounded.Traffic
                                    "Carretera" -> Icons.Rounded.Terrain
                                    else -> Icons.Rounded.Route
                                }
                            )
                        },
                        selectedIndex = routeOptions.indexOf(routeType).coerceAtLeast(0),
                        onSelect = { routeType = routeOptions[it] }
                    )
                }
            }

            Text(
                text = "Estos datos son solo orientativos y nunca reemplazan una medición real de tanque.",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
        }
        NxSheetFooter(
            confirmLabel = "Guardar",
            onConfirm = {
                val odoNum = Formatters.parseNumber(odometer)
                val deltaKm = when {
                    todayGps != null -> todayGps.distanceKm
                    odoNum != null && odoNum > currentOdometerKm -> odoNum - currentOdometerKm
                    else -> 0.0
                }
                onSave(
                    DailyCheckInEntity(
                        dateMillis = Formatters.todayMillis(),
                        odometerKm = odoNum,
                        distanceSource = if (todayGps != null) "GPS" else if (odoNum != null) "ODOMETRO" else "MANUAL",
                        distanceKm = deltaKm,
                        didRefuel = didRefuel,
                        hasPassenger = hasPassenger,
                        heavyTraffic = heavyTraffic,
                        hasExtraLoad = hasExtraLoad,
                        routeType = routeType,
                        stopsEstimate = todayGps?.stopCount ?: 0,
                        notes = "",
                        isExample = false
                    ),
                    didRefuel
                )
                onDismiss()
            }
        )
    }
}
