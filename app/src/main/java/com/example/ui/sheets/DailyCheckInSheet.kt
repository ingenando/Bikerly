package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DailyCheckInEntity
import com.example.domain.Formatters
import com.example.domain.TodayGpsSummary
import com.example.ui.components.IosTextField
import com.example.ui.components.SheetHeader
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosBlueSoft
import com.example.ui.theme.IosMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

/**
 * Smart end-of-day quick check-in for adaptive consumption learning.
 * If GPS trips exist today, automatically uses GPS distance, stops & route type,
 * and asks ONLY what GPS doesn't know: passenger, extra load, odometer confirmation & refuel.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyCheckInSheet(
    currentOdometerKm: Double,
    todayGps: TodayGpsSummary?,
    onDismiss: () -> Unit,
    onSave: (DailyCheckInEntity, openFuelAfter: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var odometer by remember { mutableStateOf(Formatters.plainNumber(currentOdometerKm)) }
    var didRefuel by remember { mutableStateOf(false) }
    var hasPassenger by remember { mutableStateOf(false) }
    var heavyTraffic by remember { mutableStateOf(false) }
    var hasExtraLoad by remember { mutableStateOf(false) }
    var routeType by remember { mutableStateOf(todayGps?.detectedRouteType ?: "Ciudad") }

    val routeOptions = listOf("Ciudad", "Mixto", "Carretera")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GlassSurfaceElevated,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.25f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = "Cierre rápido del día",
                subtitle = if (todayGps != null) {
                    "Ya tenemos tus datos GPS de hoy. Solo completa lo que el GPS no sabe."
                } else {
                    "Ayuda a Bikerly a estimar mejor tu consumo según cómo rodaste hoy."
                },
                onCancel = onDismiss,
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

            if (todayGps != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(0.5.dp, GlassHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Detectado por GPS hoy",
                            style = MaterialTheme.typography.labelSmall,
                            color = IosMint
                        )
                        Text(
                            text = "${Formatters.km(todayGps.distanceKm)} · ${Formatters.durationHoursMinutes(todayGps.totalTimeSeconds)} · ${todayGps.stopCount} paradas · ${todayGps.detectedRouteType}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            IosTextField(
                value = odometer,
                onValueChange = { odometer = it },
                label = if (todayGps != null) "Confirmar odómetro actual" else "¿Cuál es tu odómetro actual?",
                suffix = "km",
                keyboardType = KeyboardType.Decimal,
                testTag = "checkin_odometer_input"
            )

            CheckToggleRow("¿Cargaste gasolina hoy?", didRefuel) { didRefuel = it }
            CheckToggleRow("¿Llevaste pasajero?", hasPassenger) { hasPassenger = it }

            if (todayGps != null) {
                CheckToggleRow("¿Llevaste carga extra?", hasExtraLoad) { hasExtraLoad = it }
            } else {
                CheckToggleRow("¿Hubo mucho tráfico?", heavyTraffic) { heavyTraffic = it }
                Text("¿Fue más ciudad o carretera?", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    routeOptions.forEach { option ->
                        val selected = option == routeType
                        Surface(
                            shape = CircleShape,
                            color = if (selected) IosBlueSoft else Color.White.copy(alpha = 0.06f),
                            onClick = { routeType = option },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) IosBlue else TextSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Estos datos son solo orientativos y nunca reemplazan una medición real de tanque.",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary
            )
        }
    }
}

@Composable
private fun CheckToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = IosBlue)
        )
    }
}
