package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.domain.Formatters
import com.example.domain.ReminderUrgency
import com.example.gps.LiveRecordingState
import com.example.ui.components.ExampleBanner
import com.example.ui.components.PrimaryIosButton
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GroupDivider
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCard
import com.example.ui.theme.IosMint
import com.example.ui.theme.IosRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tabular

/**
 * Ultra-clean iOS-inspired Inicio screen.
 * Shows strictly: Moto, Odómetro, up to 3 key metrics, 1-line next maintenance,
 * and 2 primary actions — zero clutter, zero glow spam, calm OLED black.
 */
@Composable
fun HomeScreen(
    state: BikerlyUiState,
    recordingState: LiveRecordingState,
    onEditOdometer: () -> Unit,
    onQuickFuel: () -> Unit,
    onStartOrOpenTrip: () -> Unit,
    onOpenDailyCheckIn: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenProfile: () -> Unit,
    onClearExamples: () -> Unit
) {
    val bike = state.bike
    val summary = state.fuelSummary
    val openIssuesCount = state.issues.count { !it.isResolved }
    val priorityReminder = state.reminderStatuses
        .sortedBy {
            when (it.urgency) {
                ReminderUrgency.OVERDUE -> 0
                ReminderUrgency.DUE_SOON -> 1
                ReminderUrgency.INSPECTION -> 2
                ReminderUrgency.OK -> 3
            }
        }.firstOrNull()

    val displayKmPerL = summary.learnedKmPerLiter ?: summary.averageKmPerLiter

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Moto Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenProfile)
                        .testTag("home_profile_chip"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bike?.nickname ?: "Mi Moto",
                            style = MaterialTheme.typography.displayLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (bike != null) {
                            val suffix = if (bike.isExample) " · Ejemplo" else ""
                            Text(
                                text = if (openIssuesCount > 0) "Tienes incidencias abiertas" else "Todo en orden",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (openIssuesCount > 0) IosRed else TextSecondary
                            )
                            Text(
                                text = "${bike.brand} ${bike.model} · ${bike.displacementCc} cc$suffix",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Perfil de la moto",
                        tint = TextTertiary
                    )
                }
            }

            if (state.hasExampleData) {
                item {
                    ExampleBanner(onClearExamples = onClearExamples)
                }
            }

            // 2. Odómetro (Clean single focus, tappable to update)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = IosCard,
                    onClick = onEditOdometer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_edit_odometer_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Odómetro",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextTertiary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = Formatters.km(bike?.odometerKm ?: 0.0),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 36.sp,
                                    letterSpacing = (-1.0).sp
                                ).tabular(),
                                color = TextPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Actualizar odómetro",
                                tint = IosBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 3. Tres datos clave máximo, o un solo estado vacío claro
            if (state.fuelLogs.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = IosCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Registra tu primera carga",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Con una carga de tanque lleno empezamos a estimar tu consumo y autonomía.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            PrimaryIosButton(
                                text = "Registrar carga",
                                icon = Icons.Rounded.LocalGasStation,
                                onClick = onQuickFuel,
                                testTag = "home_empty_register_fuel"
                            )
                        }
                    }
                }
            } else item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = IosCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        KeyStatRow(
                            label = "Consumo estimado",
                            value = displayKmPerL?.let { Formatters.efficiency(it) } ?: "—",
                            caption = if (displayKmPerL == null) "Aún sin cálculo" else summary.efficiencyStatus.label
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 20.dp),
                            thickness = 0.5.dp,
                            color = GroupDivider
                        )
                        KeyStatRow(
                            label = "Combustible estimado",
                            value = summary.estimatedFuelLiters?.let { Formatters.liters(it) } ?: "—",
                            caption = summary.estimatedReserveRangeKm?.let { "≈ ${it.toInt()} km antes de reserva" } ?: "Cálculo orientativo"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 20.dp),
                            thickness = 0.5.dp,
                            color = GroupDivider
                        )
                        KeyStatRow(
                            label = "Gastos del mes",
                            value = Formatters.currencyWhole(state.currentMonthExpenses.total),
                            caption = Formatters.fullMonthYear(
                                state.currentMonthExpenses.year,
                                state.currentMonthExpenses.monthZeroIndexed
                            ),
                            onClick = onOpenExpenses,
                            showChevron = true,
                            testTag = "home_expenses_card"
                        )
                    }
                }
            }

            // 4. Próximo mantenimiento en una línea
            item {
                val maintenanceText = when {
                    priorityReminder != null && priorityReminder.remainingKm != null -> {
                        val rem = priorityReminder.remainingKm
                        val suffix = if (rem < 0) "vencido" else "en ${Formatters.kmInt(rem)}"
                        "${priorityReminder.reminder.title} · $suffix"
                    }
                    priorityReminder != null && priorityReminder.remainingDays != null -> {
                        val d = priorityReminder.remainingDays
                        val suffix = if (d < 0) "vencido" else "en $d d"
                        "${priorityReminder.reminder.title} · $suffix"
                    }
                    priorityReminder != null -> priorityReminder.reminder.title
                    openIssuesCount > 0 -> "$openIssuesCount incidencia(s) abierta(s)"
                    else -> "Sin mantenimiento pendiente"
                }

                val isUrgent = priorityReminder?.urgency == ReminderUrgency.OVERDUE || openIssuesCount > 0

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = IosCard,
                    onClick = onOpenServices,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("home_maintenance_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = maintenanceText,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = if (isUrgent) IosRed else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Ver servicios",
                            tint = TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 5. Dos acciones principales
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryIosButton(
                        text = if (recordingState.isRecording) {
                            "Viaje en curso · ${Formatters.durationShort(recordingState.elapsedSeconds)}"
                        } else {
                            "Iniciar viaje GPS"
                        },
                        icon = if (recordingState.isRecording) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        containerColor = if (recordingState.isRecording) IosMint else IosBlue,
                        contentColor = if (recordingState.isRecording) Color.Black else TextPrimary,
                        onClick = onStartOrOpenTrip,
                        testTag = "quick_trip_button"
                    )
                    SecondaryGlassButton(
                        text = "Registrar gasolina",
                        icon = Icons.Rounded.LocalGasStation,
                        tint = TextPrimary,
                        onClick = onQuickFuel,
                        testTag = "quick_fuel_button"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenDailyCheckIn)
                            .testTag("home_daily_checkin_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (state.todayGpsSummary != null) {
                                "Cierre rápido de hoy (${Formatters.km(state.todayGpsSummary.distanceKm)} GPS)"
                            } else {
                                "Cierre rápido del día"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = IosBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyStatRow(
    label: String,
    value: String,
    caption: String,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = false,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium,
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold).tabular(),
                color = TextPrimary
            )
            if (showChevron) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TextTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
