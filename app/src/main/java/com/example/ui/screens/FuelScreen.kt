package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FuelLogEntity
import com.example.domain.Formatters
import com.example.domain.FuelStatus
import com.example.ui.components.EfficiencyLineChart
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.components.EmptyNxState
import com.example.ui.components.EstimatedFuelGauge
import com.example.ui.components.ExampleBadge
import com.example.ui.components.ExampleBanner
import com.example.ui.components.NxCard
import com.example.ui.components.MonthlySpendBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.NxToggleCard
import com.example.ui.components.statusColorsFor
import com.example.ui.components.nxOnColor
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.GroupDivider
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxBlueSoft
import com.example.ui.theme.NxCyan
import com.example.ui.theme.NxCyanSoft
import com.example.ui.theme.NxRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tabular

@Composable
fun FuelScreen(
    state: BikerlyUiState,
    onAddFuel: () -> Unit,
    onEditFuel: (FuelLogEntity) -> Unit,
    onDeleteFuel: (FuelLogEntity) -> Unit,
    onClearExamples: () -> Unit,
    onFuelFloatReliableChange: (Boolean) -> Unit = {}
) {
    val summary = state.fuelSummary
    val tankCap = state.bike?.tankCapacityLiters ?: 14.0
    val reserveRatio = ((state.bike?.reserveLiters ?: 2.0) / tankCap).toFloat().coerceIn(0.05f, 0.35f)
    val (effTint, effBg) = statusColorsFor(summary.efficiencyStatus.label)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = rememberLoggedLazyListState("gasolina"),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gasolina",
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Método lleno a lleno",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = NxBlue,
                        onClick = onAddFuel,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("fuel_add_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Registrar carga de gasolina",
                                tint = nxOnColor(NxBlue),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            if (state.hasExampleData) {
                item { ExampleBanner(onClearExamples = onClearExamples) }
            }

            // Summary KPI + Estimated Tank Card
            item {
                NxCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "RENDIMIENTO ESTIMADO",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary
                            )
                            Text(
                                text = (summary.learnedKmPerLiter ?: summary.averageKmPerLiter)?.let { Formatters.efficiency(it) } ?: "—",
                                style = MaterialTheme.typography.headlineLarge.tabular(),
                                color = TextPrimary
                            )
                            Text(
                                text = summary.learningSummary,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(label = summary.efficiencyStatus.label, tint = effTint, backgroundColor = effBg)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Nivel en tanque",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Spacer(Modifier.width(6.dp))
                            StatusPill(label = "ESTIMADO", tint = NxCyan, backgroundColor = NxCyanSoft)
                        }
                        Text(
                            text = summary.estimatedFuelLiters?.let { "${Formatters.liters(it)} aprox." } ?: "—",
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = TextPrimary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    EstimatedFuelGauge(percent = summary.estimatedFuelPercent, reservePercent = reserveRatio)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Basado en el último tanque lleno y odómetro actual. Nunca representa una lectura real de flotador.",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = TextTertiary
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gasto este mes", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
                            Text(
                                Formatters.currency(summary.monthlyFuelSpend),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = TextPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Último $/L", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
                            Text(
                                summary.lastPricePerLiter?.let { Formatters.currency(it) } ?: "—",
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = TextPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Costo gas/km", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
                            Text(
                                summary.costPerKmFuel?.let { Formatters.currency(it) } ?: "—",
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            item {
                val latestGauge = state.fuelLogs.firstOrNull { it.gaugeState.isNotBlank() }
                NxCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Tablero de gasolina", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        latestGauge?.let { "Última señal antes de cargar (${Formatters.date(it.dateMillis)}): ${gaugeLabel(it.gaugeState)}. Es manual, puede ya no reflejar el tanque y no sustituye la estimación." }
                            ?: "Aún no registras luces del tablero. Puedes hacerlo al guardar una carga.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    NxToggleCard(
                        title = if (state.bike?.fuelFloatReliable == false) "Flotador no confiable" else "Flotador confiable",
                        subtitle = if (state.bike?.fuelFloatReliable == false) {
                            "La app no usará las luces como nivel real; solo lleno a lleno estimado."
                        } else {
                            "Si marca mal, apágalo y la app lo tratará solo como señal débil."
                        },
                        icon = Icons.Rounded.LocalGasStation,
                        checked = state.bike?.fuelFloatReliable != false,
                        onCheckedChange = onFuelFloatReliableChange
                    )
                }
            }

            // Efficiency Chart
            item {
                NxCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Evolución de rendimiento",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    EfficiencyLineChart(data = summary.efficiencySeries)
                }
            }

            // Monthly Spend Chart
            item {
                NxCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Gasto mensual en gasolina",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    MonthlySpendBarChart(data = summary.monthlySpendSeries)
                }
            }

            // History List
            item {
                SectionHeader(
                    title = "Historial de cargas (${state.fuelLogs.size})",
                    actionLabel = "Registrar",
                    onAction = onAddFuel
                )
            }

            if (state.fuelLogs.isEmpty()) {
                item {
                    EmptyNxState(
                        icon = Icons.Rounded.LocalGasStation,
                        title = "Sin cargas registradas",
                        message = "Cuando cargues gasolina, anótala aquí en segundos. Con dos tanques llenos empezamos a calcular tu rendimiento; mientras tanto, sin presión.",
                        actionLabel = "Registrar carga",
                        onAction = onAddFuel
                    )
                }
            } else {
                items(state.fuelLogs, key = { it.id }) { log ->
                    val metrics = summary.perLogMetrics[log.id]
                    val status = metrics?.status ?: FuelStatus.INSUFFICIENT
                    val (sTint, sBg) = statusColorsFor(status.label)
                    NxCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onEditFuel(log) },
                        testTag = "fuel_item_${log.id}"
                    ) {
                        val isPremium = log.fuelType.contains("Premium", ignoreCase = true)
                        val fuelTint = if (isPremium) NxRed else Color(0xFF30D158)
                        val tankCapacity = state.bike?.tankCapacityLiters?.takeIf { it > 0.0 } ?: 14.0
                        val fillFraction = if (log.isFullTank && log.odometerKm != null) 1f else
                            (log.liters / tankCapacity).toFloat().coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(shape = CircleShape, color = fuelTint.copy(alpha = 0.16f)) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalGasStation,
                                    contentDescription = null,
                                    tint = fuelTint,
                                    modifier = Modifier.padding(11.dp).size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (log.isFullTank) "Tanque lleno" else "Carga parcial",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Surface(shape = CircleShape, color = fuelTint.copy(alpha = 0.16f)) {
                                        Text(
                                            text = log.fuelType.ifBlank { "Magna" },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = fuelTint,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (log.isExample) ExampleBadge()
                                }
                                if (log.stationName.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = TextTertiary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = log.stationName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Text(
                                    text = Formatters.date(log.dateMillis) +
                                        (log.odometerKm?.let { " · ${Formatters.km(it)}" } ?: " · Sin odómetro"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "${Formatters.litersPrecise(log.liters)} · ${Formatters.currency(log.pricePerLiter)} por litro",
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = Formatters.currency(log.totalPaid),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).tabular(),
                                color = TextPrimary
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.weight(1f).height(9.dp)
                                    .clip(CircleShape)
                                    .background(TextPrimary.copy(alpha = 0.10f))
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxHeight()
                                        .fillMaxWidth(fillFraction)
                                        .clip(CircleShape)
                                        .background(fuelTint)
                                )
                            }
                            Text(
                                text = when { log.isFullTank && log.odometerKm != null -> "100%"; log.isFullTank -> "Sin odómetro"; else -> "≈${(fillFraction * 100).toInt()}% cargado" },
                                style = MaterialTheme.typography.labelLarge.tabular(),
                                color = fuelTint
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                StatusPill(label = status.label, tint = sTint, backgroundColor = sBg)
                                metrics?.efficiencyKmPerLiter?.let { eff ->
                                    Text(
                                        text = Formatters.efficiency(eff),
                                        style = MaterialTheme.typography.labelLarge.tabular(),
                                        color = TextSecondary
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = { onEditFuel(log) },
                                    modifier = Modifier.testTag("edit_fuel_${log.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Editar carga",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteFuel(log) },
                                    modifier = Modifier.testTag("delete_fuel_${log.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Eliminar carga",
                                        tint = NxRed.copy(alpha = 0.85f),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                        if (metrics?.efficiencyKmPerLiter != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${Formatters.km(metrics.distanceSincePrevFullKm ?: 0.0)} recorridos desde la carga llena anterior",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = TextTertiary
                            )
                        }
                        if (log.gaugeState.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tablero antes de cargar: ${gaugeLabel(log.gaugeState)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextTertiary
                            )
                        }
                        if (log.notes.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = log.notes,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextTertiary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}


private fun gaugeLabel(value: String): String = when (value) {
    "RESERVA_PARPADEA" -> "reserva parpadeando"
    "RESERVA_ROJA" -> "reserva roja"
    "LUCES_1" -> "1 luz"
    "LUCES_2" -> "2 luces"
    "LUCES_3" -> "3 luces"
    "LUCES_4" -> "4 luces"
    else -> "señal no reconocida"
}
