package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Route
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.Formatters
import com.example.domain.ReminderUrgency
import com.example.gps.LiveRecordingState
import com.example.gps.PlaceNames
import coil.compose.AsyncImage
import java.io.File
import java.util.Calendar
import com.example.ui.components.ExampleBanner
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.GroupDivider
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosBlueSoft
import com.example.ui.theme.IosCard
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosField
import com.example.ui.theme.IosMint
import com.example.ui.theme.IosMintSoft
import com.example.ui.theme.IosPurple
import com.example.ui.theme.IosRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tabular

/**
 * Inicio v1 restaurado, sin saturar: hero con la moto, consumo y autonomía,
 * acciones rápidas, mantenimiento y gastos. Negro OLED, tarjetas planas iOS.
 */
@Composable
fun HomeScreen(
    state: BikerlyUiState,
    recordingState: LiveRecordingState,
    onEditOdometer: () -> Unit,
    onQuickFuel: () -> Unit,
    onQuickService: () -> Unit,
    onQuickExpense: () -> Unit,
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
    val fuelPercent = summary.estimatedFuelPercent?.coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Encabezado: Inicio + estado breve, apodo como protagonista en el hero
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Copiloto NX",
                            style = MaterialTheme.typography.displayLarge,
                            color = TextPrimary
                        )
                        if (bike != null) {
                            val suffix = if (bike.isExample) " · Ejemplo" else ""
                            Text(
                                text = "Listo para rodar · ${bike.brand} ${bike.model} · ${bike.displacementCc} cc$suffix",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = IosCard,
                        onClick = onOpenProfile,
                        modifier = Modifier.testTag("home_profile_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (openIssuesCount > 0) IosRed else IosMint)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = bike?.nickname ?: "Mi Moto",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (state.hasExampleData) {
                item {
                    ExampleBanner(onClearExamples = onClearExamples)
                }
            }

            // Hero v1: imagen de la moto, apodo, odómetro grande y Actualizar
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(232.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(IosCard)
                        .testTag("home_hero")
                ) {
                    if (!state.bikePhotoPath.isNullOrBlank() && File(state.bikePhotoPath).exists()) {
                        AsyncImage(
                            model = File(state.bikePhotoPath),
                            contentDescription = "Foto de tu moto",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_moto_hero),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.10f),
                                        Color.Black.copy(alpha = 0.55f),
                                        Color.Black.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = bike?.nickname ?: "Mi Moto",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (openIssuesCount > 0) {
                                    "$openIssuesCount incidencia(s)"
                                } else {
                                    "Todo en orden"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (openIssuesCount > 0) IosRed else IosMint
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "ODÓMETRO ACTUAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = Formatters.km(bike?.odometerKm ?: 0.0),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 34.sp,
                                        letterSpacing = (-1.0).sp
                                    ).tabular(),
                                    color = TextPrimary
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = IosBlueSoft,
                                onClick = onEditOdometer,
                                modifier = Modifier.testTag("home_edit_odometer_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = IosBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Actualizar",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = IosBlue
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Consumo y autonomía v1
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = IosCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalGasStation,
                                    contentDescription = null,
                                    tint = IosBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Consumo y autonomía",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                            if (state.fuelLogs.isEmpty()) {
                                Text(
                                    text = "Sin cargas aún",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextTertiary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Combustible",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(shape = RoundedCornerShape(6.dp), color = IosField) {
                                    Text(
                                        text = "ESTIMADO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IosCyan,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = summary.estimatedFuelLiters?.let { Formatters.liters(it) }
                                    ?: "Registra una carga",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = TextPrimary
                            )
                        }

                        // Barra de combustible estimado
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(IosField)
                        ) {
                            if (fuelPercent != null && fuelPercent > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fuelPercent)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(IosBlue)
                                )
                            }
                        }

                        Text(
                            text = if (state.fuelLogs.isEmpty()) {
                                "Cálculo orientativo, no es medición real. Registra un tanque lleno para estimar."
                            } else {
                                summary.estimatedReserveRangeKm?.let {
                                    "≈ ${it.toInt()} km antes de reserva · cálculo orientativo"
                                } ?: "Cálculo orientativo, no es medición real."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)

                        Row(modifier = Modifier.fillMaxWidth()) {
                            MetricCell(
                                label = "Rendimiento",
                                value = displayKmPerL?.let { Formatters.efficiency(it) } ?: "—",
                                caption = if (displayKmPerL == null) "Faltan cargas" else summary.efficiencyStatus.label,
                                modifier = Modifier.weight(1f)
                            )
                            MetricCell(
                                label = "Costo / km",
                                value = summary.costPerKmTotal?.let { Formatters.currency(it) } ?: "—",
                                caption = "Aproximado",
                                modifier = Modifier.weight(1f)
                            )
                            MetricCell(
                                label = "Autonomía",
                                value = summary.estimatedRangeKm?.let { Formatters.km(it) } ?: "—",
                                caption = "Con reserva",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Acciones rápidas v1
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Acciones rápidas",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickAction(
                            label = "Gasolina",
                            icon = Icons.Rounded.LocalGasStation,
                            tint = IosBlue,
                            onClick = onQuickFuel,
                            testTag = "quick_fuel_button",
                            modifier = Modifier.weight(1f)
                        )
                        QuickAction(
                            label = "Servicio",
                            icon = Icons.Rounded.Build,
                            tint = IosMint,
                            onClick = onQuickService,
                            testTag = "quick_service_button",
                            modifier = Modifier.weight(1f)
                        )
                        QuickAction(
                            label = "Gasto",
                            icon = Icons.Rounded.ReceiptLong,
                            tint = IosPurple,
                            onClick = onQuickExpense,
                            testTag = "quick_expense_button",
                            modifier = Modifier.weight(1f)
                        )
                        QuickAction(
                            label = "Viaje",
                            icon = Icons.Rounded.Route,
                            tint = IosCyan,
                            onClick = onStartOrOpenTrip,
                            testTag = "quick_trip_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // GPS compacto, sin dominar la pantalla
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (recordingState.isRecording) IosMintSoft else IosCard,
                        onClick = onStartOrOpenTrip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("home_gps_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (recordingState.isRecording) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (recordingState.isRecording) IosMint else IosBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (recordingState.isRecording) {
                                    "Viaje en curso · ${Formatters.durationShort(recordingState.elapsedSeconds)}"
                                } else {
                                    "Iniciar viaje GPS"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Mantenimiento pendiente
            item {
                val maintenanceTitle: String
                val maintenanceCaption: String
                when {
                    priorityReminder != null && priorityReminder.remainingKm != null -> {
                        val rem = priorityReminder.remainingKm
                        maintenanceTitle = priorityReminder.reminder.title
                        maintenanceCaption = when { rem <= 0 -> "Ya le toca · vencido"; rem <= 300 -> "Esta semana toca · en ${Formatters.kmInt(rem)}"; else -> "En ${Formatters.kmInt(rem)}" }
                    }
                    priorityReminder != null && priorityReminder.remainingDays != null -> {
                        val d = priorityReminder.remainingDays
                        maintenanceTitle = priorityReminder.reminder.title
                        maintenanceCaption = when { d <= 0 -> "Ya le toca · vencido"; d <= 7 -> "Esta semana toca · en $d días"; else -> "En $d días" }
                    }
                    priorityReminder != null -> {
                        maintenanceTitle = priorityReminder.reminder.title
                        maintenanceCaption = "Recordatorio activo"
                    }
                    openIssuesCount > 0 -> {
                        maintenanceTitle = "Incidencias abiertas"
                        maintenanceCaption = "$openIssuesCount por resolver"
                    }
                    else -> {
                        maintenanceTitle = "Mantenimiento pendiente"
                        maintenanceCaption = "Sin recordatorios configurados"
                    }
                }
                val isUrgent = priorityReminder?.urgency == ReminderUrgency.OVERDUE || openIssuesCount > 0

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = IosCard,
                    onClick = onOpenServices,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_maintenance_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(IosMintSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (isUrgent) IosRed else IosMint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = maintenanceTitle,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = maintenanceCaption,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isUrgent) IosRed else TextTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Ver servicios",
                            tint = TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Gastos del mes
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = IosCard,
                    onClick = onOpenExpenses,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_expenses_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(IosField),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = IosBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gastos del mes",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = TextPrimary
                            )
                            Text(
                                text = Formatters.fullMonthYear(
                                    state.currentMonthExpenses.year,
                                    state.currentMonthExpenses.monthZeroIndexed
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextTertiary
                            )
                        }
                        Text(
                            text = Formatters.currencyWhole(state.currentMonthExpenses.total),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold).tabular(),
                            color = TextPrimary
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Ver gastos",
                            tint = TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            state.trips.firstOrNull()?.let { lastTrip ->
                item {
                    Surface(shape = RoundedCornerShape(20.dp), color = IosCard, onClick = onStartOrOpenTrip, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(IosBlueSoft), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Route, contentDescription = null, tint = IosBlue, modifier = Modifier.size(21.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Último viaje", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "${PlaceNames.display(lastTrip.origin, "Inicio")} → ${PlaceNames.display(lastTrip.destination, "Meta")} · ${Formatters.km(lastTrip.distanceKm)}",
                                    style = MaterialTheme.typography.bodySmall, color = TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Ver viajes", tint = TextTertiary)
                        }
                    }
                }
            }

            // Cierre rápido del día, discreto
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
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

@Composable
private fun MetricCell(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold).tabular(),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickAction(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = IosCard,
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 76.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(IosBlueSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}
