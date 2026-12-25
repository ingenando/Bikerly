package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ReminderType
import com.example.domain.Formatters
import com.example.domain.ReminderUrgency
import com.example.ui.components.EstimatedFuelGauge
import com.example.ui.components.ExampleBadge
import com.example.ui.components.ExampleBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.statusColorsFor
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GroupDivider
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosBlueSoft
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosCyanSoft
import com.example.ui.theme.IosIndigo
import com.example.ui.theme.IosIndigoSoft
import com.example.ui.theme.IosMint
import com.example.ui.theme.IosMintSoft
import com.example.ui.theme.IosRed
import com.example.ui.theme.IosRedSoft
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.tabular

@Composable
fun HomeScreen(
    state: BikerlyUiState,
    onEditOdometer: () -> Unit,
    onQuickFuel: () -> Unit,
    onQuickService: () -> Unit,
    onQuickExpense: () -> Unit,
    onQuickTrip: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenProfile: () -> Unit,
    onClearExamples: () -> Unit
) {
    val bike = state.bike
    val summary = state.fuelSummary
    val openIssues = state.issues.filter { !it.isResolved }
    val priorityReminder = state.reminderStatuses
        .sortedBy {
            when (it.urgency) {
                ReminderUrgency.OVERDUE -> 0
                ReminderUrgency.DUE_SOON -> 1
                ReminderUrgency.INSPECTION -> 2
                ReminderUrgency.OK -> 3
            }
        }.firstOrNull()

    val tankCapacity = bike?.tankCapacityLiters ?: 14.0
    val reserveRatio = ((bike?.reserveLiters ?: 2.0) / tankCapacity).toFloat().coerceIn(0.05f, 0.35f)
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_moto_hero) else null

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Large iOS Title Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Inicio",
                            style = MaterialTheme.typography.displayLarge,
                            color = TextPrimary
                        )
                        if (bike != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${bike.brand} ${bike.model} · ${bike.displacementCc} cc",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (bike.isExample) ExampleBadge()
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(0.75.dp, GlassHairline),
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_profile_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(bike?.colorHex ?: "#2D6A4F"))
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = bike?.nickname ?: "Mi Moto",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = TextPrimary,
                                maxLines = 1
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

            // Hero Motorcycle Glass Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    containerColor = Color(0xE60B0D10),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_moto_hero,
                            contentDescription = "Ilustración de ${bike?.nickname ?: "motocicleta"}",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            OledBlack.copy(alpha = 0.25f),
                                            OledBlack.copy(alpha = 0.90f)
                                        )
                                    )
                                )
                        )
                        // Top-left nickname tag
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = OledBlack.copy(alpha = 0.58f),
                                border = BorderStroke(0.5.dp, GlassHairline)
                            ) {
                                Text(
                                    text = bike?.nickname ?: "Mi Moto",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        // Bottom editable odometer row
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "ODÓMETRO ACTUAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary
                                )
                                Text(
                                    text = Formatters.km(bike?.odometerKm ?: 0.0),
                                    style = MaterialTheme.typography.headlineLarge.tabular(),
                                    color = TextPrimary
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = IosBlueSoft,
                                border = BorderStroke(0.75.dp, IosBlue.copy(alpha = 0.45f)),
                                onClick = onEditOdometer,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_edit_odometer_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Editar odómetro",
                                        tint = IosBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Actualizar",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                        color = IosBlue
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1. ¿Cómo va mi consumo? (Fuel & Range Glass Card)
            item {
                val (statusTint, statusBg) = statusColorsFor(summary.efficiencyStatus.label)
                GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                        StatusPill(
                            label = summary.efficiencyStatus.label,
                            tint = statusTint,
                            backgroundColor = statusBg
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Estimated fuel tank gauge — ALWAYS marked as ESTIMADO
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
                            Spacer(Modifier.width(6.dp))
                            StatusPill(
                                label = "ESTIMADO",
                                tint = IosCyan,
                                backgroundColor = IosCyanSoft
                            )
                        }
                        Text(
                            text = if (summary.estimatedFuelLiters != null) {
                                "${Formatters.liters(summary.estimatedFuelLiters)} aprox."
                            } else {
                                "Sin datos aún"
                            },
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = TextPrimary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    EstimatedFuelGauge(
                        percent = summary.estimatedFuelPercent,
                        reservePercent = reserveRatio
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (summary.estimatedRangeKm != null) {
                            "Autonomía aprox. ${Formatters.kmInt(summary.estimatedRangeKm)} · Antes de reserva (${Formatters.liters(bike?.reserveLiters ?: 2.0)}): ${Formatters.kmInt(summary.estimatedReserveRangeKm ?: 0.0)}"
                        } else {
                            "Cálculo orientativo, no es medición real. Registra un tanque lleno para estimar."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = TextTertiary
                    )

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricColumn(
                            label = "Rendimiento",
                            value = summary.averageKmPerLiter?.let { Formatters.efficiency(it) } ?: "—",
                            caption = if (summary.averageKmPerLiter != null) "Lleno a lleno" else "Faltan cargas",
                            modifier = Modifier.weight(1f)
                        )
                        MetricColumn(
                            label = "Costo / km",
                            value = summary.costPerKmTotal?.let { "${Formatters.currency(it)}" } ?: "—",
                            caption = if (summary.costPerKmFuel != null) "Gas: ${Formatters.currency(summary.costPerKmFuel)}" else "Aproximado",
                            modifier = Modifier.weight(1f)
                        )
                        MetricColumn(
                            label = "Autonomía",
                            value = summary.estimatedReserveRangeKm?.let { "${it.toInt()} km" } ?: "—",
                            caption = "Con reserva",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. ¿Qué necesito registrar hoy? (Quick Actions)
            item {
                SectionHeader(title = "Acciones rápidas")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        label = "Gasolina",
                        icon = Icons.Rounded.LocalGasStation,
                        tint = IosBlue,
                        bg = IosBlueSoft,
                        onClick = onQuickFuel,
                        tag = "quick_fuel_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "Servicio",
                        icon = Icons.Rounded.Build,
                        tint = IosMint,
                        bg = IosMintSoft,
                        onClick = onQuickService,
                        tag = "quick_service_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "Gasto",
                        icon = Icons.Rounded.ReceiptLong,
                        tint = IosCyan,
                        bg = IosCyanSoft,
                        onClick = onQuickExpense,
                        tag = "quick_expense_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "Viaje",
                        icon = Icons.Rounded.Route,
                        tint = IosIndigo,
                        bg = IosIndigoSoft,
                        onClick = onQuickTrip,
                        tag = "quick_trip_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. ¿Qué mantenimiento tengo pendiente?
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenServices,
                    testTag = "home_maintenance_card"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (openIssues.isNotEmpty() || priorityReminder?.urgency == ReminderUrgency.OVERDUE)
                                            IosRedSoft else IosMintSoft
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (openIssues.isNotEmpty()) Icons.Rounded.WarningAmber else Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = if (openIssues.isNotEmpty() || priorityReminder?.urgency == ReminderUrgency.OVERDUE)
                                        IosRed else IosMint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Mantenimiento pendiente",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = when {
                                        priorityReminder != null -> priorityReminder.reminder.title
                                        openIssues.isNotEmpty() -> "${openIssues.size} incidencia(s) abierta(s)"
                                        else -> "Sin recordatorios configurados"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Ver servicios",
                            tint = TextTertiary
                        )
                    }

                    if (priorityReminder != null || openIssues.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (priorityReminder != null) {
                                val (tint, bg) = statusColorsFor(priorityReminder.urgency.label)
                                val detail = when {
                                    priorityReminder.remainingKm != null -> {
                                        val km = priorityReminder.remainingKm
                                        if (km < 0) "Vencido por ${Formatters.kmInt(-km)}" else "En ${Formatters.kmInt(km)}"
                                    }
                                    priorityReminder.remainingDays != null -> {
                                        val d = priorityReminder.remainingDays
                                        if (d < 0) "Hace ${-d} días" else "En $d días"
                                    }
                                    priorityReminder.reminder.type == ReminderType.INSPECTION.name -> "Inspección visual"
                                    else -> priorityReminder.urgency.label
                                }
                                StatusPill(label = detail, tint = tint, backgroundColor = bg)
                            }
                            if (openIssues.isNotEmpty()) {
                                StatusPill(
                                    label = "${openIssues.size} abierta${if (openIssues.size > 1) "s" else ""}",
                                    tint = IosRed,
                                    backgroundColor = IosRedSoft
                                )
                            }
                        }
                    }
                }
            }

            // Monthly Expenses Summary Card
            item {
                val monthExp = state.currentMonthExpenses
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenExpenses,
                    testTag = "home_expenses_card"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(IosBlueSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = IosBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Gastos del mes",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = Formatters.fullMonthYear(monthExp.year, monthExp.monthZeroIndexed),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = Formatters.currency(monthExp.total),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).tabular(),
                                color = TextPrimary
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Ver gastos",
                                tint = TextTertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricColumn(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextTertiary
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).tabular(),
            color = TextPrimary,
            maxLines = 1
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 82.dp)
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xCC161618),
        border = BorderStroke(0.75.dp, GlassHairline),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}
