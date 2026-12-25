package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TripEntity
import com.example.domain.BikerlyCalculator
import com.example.domain.Formatters
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.ExampleBadge
import com.example.ui.components.ExampleBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.IosTextField
import com.example.ui.components.PrimaryIosButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GroupDivider
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosBlueSoft
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosCyanSoft
import com.example.ui.theme.IosIndigo
import com.example.ui.theme.IosIndigoSoft
import com.example.ui.theme.IosRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tabular

@Composable
fun TripsScreen(
    state: BikerlyUiState,
    onAddTrip: () -> Unit,
    onSaveCalculatedTrip: (distanceKm: Double, estimatedCost: Double, notes: String) -> Unit,
    onEditTrip: (TripEntity) -> Unit,
    onDeleteTrip: (TripEntity) -> Unit,
    onClearExamples: () -> Unit
) {
    val defaultKmPerL = state.fuelSummary.averageKmPerLiter ?: 30.0
    val defaultPrice = state.fuelSummary.lastPricePerLiter ?: 24.0
    val defaultWear = state.bike?.wearCostPerKm ?: 0.45

    var calcDistance by remember { mutableStateOf("") }
    var calcRoundTrip by remember { mutableStateOf(true) }
    var calcKmPerL by remember(defaultKmPerL) { mutableStateOf(Formatters.plainNumber(defaultKmPerL)) }
    var calcPrice by remember(defaultPrice) { mutableStateOf(Formatters.plainNumber(defaultPrice)) }

    val distanceNum = Formatters.parseNumber(calcDistance) ?: 0.0
    val kmPerLNum = Formatters.parseNumber(calcKmPerL) ?: defaultKmPerL
    val priceNum = Formatters.parseNumber(calcPrice) ?: defaultPrice

    val breakdown = BikerlyCalculator.calculateTripCost(
        distanceKm = distanceNum,
        roundTrip = calcRoundTrip,
        kmPerLiter = kmPerLNum,
        pricePerLiter = priceNum,
        wearCostPerKm = defaultWear
    )

    val totalKmLogged = state.trips.sumOf { it.distanceKm }
    val totalCostLogged = state.trips.sumOf { it.estimatedCost }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Viajes",
                            style = MaterialTheme.typography.displayLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Registro manual · sin GPS",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = IosBlue,
                        onClick = onAddTrip,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("trips_add_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Nuevo viaje manual",
                                tint = TextPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            if (state.hasExampleData) {
                item { ExampleBanner(onClearExamples = onClearExamples) }
            }

            // Work Trip Cost Calculator
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(IosCyanSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = null,
                                tint = IosCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Calculadora de recorrido",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Estima el costo real de un viaje de trabajo",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextTertiary
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    IosTextField(
                        value = calcDistance,
                        onValueChange = { calcDistance = it },
                        label = "Distancia por trayecto",
                        placeholder = "Ej. 15",
                        suffix = "km",
                        keyboardType = KeyboardType.Decimal,
                        testTag = "trip_calc_distance"
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IosTextField(
                            value = calcKmPerL,
                            onValueChange = { calcKmPerL = it },
                            label = "Rendimiento",
                            suffix = "km/L",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        IosTextField(
                            value = calcPrice,
                            onValueChange = { calcPrice = it },
                            label = "Precio gas",
                            prefix = "$",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ida y vuelta",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = TextPrimary
                        )
                        Switch(
                            checked = calcRoundTrip,
                            onCheckedChange = { calcRoundTrip = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = IosBlue
                            )
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(0.5.dp, GlassHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Costo total estimado",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Text(
                                    text = Formatters.currency(breakdown.totalCost),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                                    color = IosCyan
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${Formatters.km(breakdown.totalKm)} · ${Formatters.liters(breakdown.estimatedLiters)} · Gas ${Formatters.currency(breakdown.fuelCost)} + Desgaste ${Formatters.currency(breakdown.wearCost)}",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = TextTertiary
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    PrimaryIosButton(
                        text = "Guardar cálculo como viaje",
                        enabled = distanceNum > 0.0,
                        onClick = {
                            onSaveCalculatedTrip(
                                breakdown.totalKm,
                                breakdown.totalCost,
                                if (calcRoundTrip) "Calculado ida y vuelta" else "Calculado un solo tramo"
                            )
                        },
                        testTag = "trip_calc_save_button"
                    )
                }
            }

            // Summary strip if trips exist
            if (state.trips.isNotEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("KILÓMETROS MANUALES", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                                Text(Formatters.km(totalKmLogged), style = MaterialTheme.typography.titleLarge.tabular(), color = TextPrimary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("COSTO ESTIMADO TOTAL", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                                Text(Formatters.currency(totalCostLogged), style = MaterialTheme.typography.titleLarge.tabular(), color = TextPrimary)
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Viajes registrados (${state.trips.size})",
                    actionLabel = "Nuevo",
                    onAction = onAddTrip
                )
            }

            if (state.trips.isEmpty()) {
                item {
                    EmptyGlassState(
                        icon = Icons.Rounded.Route,
                        title = "Sin viajes registrados",
                        message = "Anota tus recorridos manualmente para controlar distancias y costos por trabajo sin rastreo GPS.",
                        actionLabel = "Registrar viaje",
                        onAction = onAddTrip
                    )
                }
            } else {
                items(state.trips, key = { it.id }) { trip ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onEditTrip(trip) },
                        testTag = "trip_item_${trip.id}"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${trip.origin} → ${trip.destination}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (trip.isExample) ExampleBadge()
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "${Formatters.date(trip.dateMillis)} · ${Formatters.km(trip.distanceKm)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = Formatters.currency(trip.estimatedCost),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).tabular(),
                                color = TextPrimary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = trip.purpose,
                                tint = IosIndigo,
                                backgroundColor = IosIndigoSoft
                            )
                            Row {
                                IconButton(onClick = { onEditTrip(trip) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Editar viaje",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(onClick = { onDeleteTrip(trip) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Eliminar viaje",
                                        tint = IosRed.copy(alpha = 0.85f),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                        if (trip.notes.isNotBlank()) {
                            Text(
                                text = trip.notes,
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
