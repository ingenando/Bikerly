package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.TripEntity
import com.example.domain.Formatters
import com.example.domain.ReminderUrgency
import com.example.gps.LiveRecordingState
import com.example.gps.PlaceNames
import com.example.ui.components.ExampleBanner
import com.example.ui.components.NxScallopedBadge
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.components.serviceIconFor
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.LocalNxSemanticColors
import com.example.ui.theme.tabular
import java.io.File
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.sin

/**
 * Inicio Material 3 Expressive: color dinámico (Material You) + modo Negro OLED,
 * separación tonal pura sin bordes marcados y jerarquía vertical limpia.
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
    @Suppress("UNUSED_EXPRESSION")
    onQuickService
    @Suppress("UNUSED_EXPRESSION")
    onQuickExpense

    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current
    val bike = state.bike
    val summary = state.fuelSummary

    val overdueReminders = state.reminderStatuses.filter { it.urgency == ReminderUrgency.OVERDUE }
    val dueSoonReminders = state.reminderStatuses.filter { it.urgency == ReminderUrgency.DUE_SOON }
    val openIssuesCount = state.issues.count { !it.isResolved }
    val priorityReminder = (overdueReminders + dueSoonReminders).firstOrNull()

    val fuelPercent = summary.estimatedFuelPercent?.coerceIn(0f, 1f)
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 6..11 -> "Buenos días"
            in 12..18 -> "Buenas tardes"
            else -> "Buenas noches"
        }
    }

    val alertLabel: String? = when {
        overdueReminders.size == 1 -> "1 vencido"
        overdueReminders.size > 1 -> "${overdueReminders.size} vencidos"
        openIssuesCount == 1 -> "1 incidencia"
        openIssuesCount > 1 -> "$openIssuesCount incidencias"
        dueSoonReminders.size == 1 -> "1 próximo"
        dueSoonReminders.size > 1 -> "${dueSoonReminders.size} próximos"
        else -> null
    }
    val alertIsCritical = overdueReminders.isNotEmpty() || openIssuesCount > 0

    // Prioritize latest trip with distance > 0 km when available
    val lastTrip = state.trips.firstOrNull { it.distanceKm > 0.0 } ?: state.trips.firstOrNull()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = rememberLoggedLazyListState("inicio"),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 152.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Encabezado: saludo dinámico + nombre Display + chip de alerta (solo si aplica)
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
                            text = greeting,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                        Text(
                            text = bike?.nickname?.ifBlank { "Mi moto" } ?: "Copiloto NX",
                            style = MaterialTheme.typography.displayMedium,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (alertLabel != null) {
                        Spacer(Modifier.width(12.dp))
                        Surface(
                            shape = CircleShape,
                            color = if (alertIsCritical) semantic.errorPillContainer else scheme.secondaryContainer,
                            onClick = onOpenServices,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = if (alertIsCritical) semantic.onErrorSoft else scheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = alertLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (alertIsCritical) semantic.onErrorSoft else scheme.onSecondaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (state.hasExampleData) {
                item {
                    ExampleBanner(onClearExamples = onClearExamples)
                }
            }

            // 2. Tarjeta compacta de la moto (76-84dp, squircle thumbnail, modelo, cc + chip placa, editar)
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = scheme.surfaceContainer,
                    onClick = onOpenProfile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 78.dp)
                        .testTag("home_hero")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(scheme.surfaceContainerHigh)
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
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (bike != null) {
                                    listOf(bike.brand, bike.model).filter { it.isNotBlank() }.joinToString(" ")
                                        .ifBlank { bike.nickname }
                                } else {
                                    "Configurar moto"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (bike != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${bike.displacementCc} cc",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    if (bike.plate.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = scheme.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = bike.plate,
                                                style = MaterialTheme.typography.labelMedium.tabular(),
                                                color = scheme.onSurfaceVariant,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = scheme.surfaceContainerHigh,
                            onClick = onOpenProfile,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_profile_chip")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Editar moto",
                                    tint = scheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Fila de acciones rápidas (izquierda secundaria tonal, derecha primaria destacada)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceContainerHigh,
                        onClick = onQuickFuel,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 62.dp)
                            .testTag("quick_fuel_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalGasStation,
                                contentDescription = null,
                                tint = scheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Gasolina",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Registrar carga",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = scheme.primary,
                        onClick = onStartOrOpenTrip,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 62.dp)
                            .testTag("quick_trip_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Icon(
                                imageVector = if (recordingState.isRecording) Icons.Rounded.RadioButtonChecked else Icons.Rounded.Route,
                                contentDescription = null,
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (recordingState.isRecording) "Grabando" else "Viaje GPS",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = scheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (recordingState.isRecording) Formatters.km(recordingState.distanceKm) else "En vivo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onPrimary.copy(alpha = 0.84f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 4. Banner de mantenimiento prioritario (solo si existe servicio vencido o próximo)
            if (priorityReminder != null) {
                item {
                    val isOverdue = priorityReminder.urgency == ReminderUrgency.OVERDUE
                    val subtitle = when {
                        priorityReminder.remainingKm != null && priorityReminder.remainingKm <= 0 ->
                            "Vencido · ${Formatters.kmInt(-priorityReminder.remainingKm)}"
                        priorityReminder.remainingKm != null ->
                            "Próximo · en ${Formatters.kmInt(priorityReminder.remainingKm)}"
                        priorityReminder.remainingDays != null && priorityReminder.remainingDays <= 0 ->
                            "Vencido · hace ${-priorityReminder.remainingDays} días"
                        priorityReminder.remainingDays != null ->
                            "Próximo · en ${priorityReminder.remainingDays} días"
                        else -> if (isOverdue) "Vencido" else "Próximo"
                    }

                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = if (isOverdue) semantic.errorBannerContainer else scheme.secondaryContainer,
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
                            NxScallopedBadge(
                                icon = serviceIconFor(priorityReminder.reminder.title),
                                containerColor = if (isOverdue) semantic.errorBadgeFill else scheme.primaryContainer,
                                contentColor = if (isOverdue) semantic.onErrorBadge else scheme.onPrimaryContainer,
                                size = 46.dp,
                                iconSize = 22.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = priorityReminder.reminder.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = if (isOverdue) semantic.onErrorSoft else scheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                shape = CircleShape,
                                color = scheme.surfaceContainerHigh,
                                onClick = onOpenServices,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "Ver",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = scheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Par de tarjetas de métricas (misma altura, sin bordes)
            item {
                val odoVal = bike?.odometerKm ?: 0.0
                val odoDisplay = if (odoVal % 1.0 == 0.0) Formatters.kmInt(odoVal) else Formatters.km(odoVal)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = scheme.surfaceContainer,
                        onClick = onEditOdometer,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 144.dp)
                            .testTag("home_edit_odometer_button")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "Odómetro",
                                    color = scheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = odoDisplay,
                                color = scheme.onSurface,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Actualizar",
                                    color = scheme.primary,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = scheme.surfaceContainer,
                        onClick = onQuickFuel,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 144.dp)
                            .semantics {
                                contentDescription = fuelPercent?.let {
                                    "Autonomía estimada, tanque al ${(it * 100).toInt()} por ciento estimado"
                                } ?: "Autonomía sin estimación todavía, registra 2 cargas"
                            }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (fuelPercent != null) {
                                TankWaveFill(percent = fuelPercent)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalGasStation,
                                        contentDescription = null,
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = "Autonomía",
                                        color = scheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = summary.estimatedRangeKm?.let { Formatters.kmInt(it) } ?: "— km",
                                    color = scheme.onSurface,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = fuelPercent?.let { "Tanque ${(it * 100).toInt()}% · estimado" }
                                        ?: "Registra 2 cargas",
                                    color = scheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 6. Resumen inferior: Gastos del mes + Último viaje
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = scheme.surfaceContainer,
                    onClick = onOpenExpenses,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_expenses_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = scheme.surfaceContainerHigh,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = scheme.onSurface,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gastos del mes",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = Formatters.currency(state.currentMonthExpenses.total),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).tabular(),
                                color = scheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Ver gastos",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            lastTrip?.let { trip ->
                item {
                    val tripMs = trip.startTimeMillis.takeIf { it > 0 } ?: trip.dateMillis
                    val (tripHeadline, tripSubline) = compactHomeTripSummary(trip)
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = scheme.surfaceContainer,
                        onClick = onStartOrOpenTrip,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = scheme.surfaceContainerHigh,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Route,
                                        contentDescription = null,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Último viaje · ${Formatters.date(tripMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tripHeadline,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (tripSubline != null) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = tripSubline,
                                        style = MaterialTheme.typography.bodySmall.tabular(),
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Ver viajes",
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Cierre rápido del día discreto (área táctil 48dp)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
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
                        color = scheme.primary
                    )
                }
            }
        }
    }
}

private fun isGenericTripPlace(value: String): Boolean {
    val clean = value.trim().lowercase()
    return clean.isEmpty() ||
        clean == "inicio" ||
        clean == "inicio del viaje" ||
        clean == "meta" ||
        clean == "meta del viaje"
}

private fun compactHomeTripSummary(trip: TripEntity): Pair<String, String?> {
    val origin = PlaceNames.display(trip.origin, "")
    val dest = PlaceNames.display(trip.destination, "")
    val genericNames = isGenericTripPlace(origin) && isGenericTripPlace(dest)
    val distLabel = Formatters.km(trip.distanceKm)
    return if (genericNames || trip.distanceKm <= 0.0) {
        val kindLabel = when {
            trip.isImportedGpx -> "Recorrido GPX"
            trip.hasGpsData -> "Recorrido GPS"
            else -> "Recorrido manual"
        }
        "$kindLabel · $distLabel" to null
    } else {
        val durationPart = if (trip.totalTimeSeconds > 0) " · ${Formatters.durationHoursMinutes(trip.totalTimeSeconds)}" else ""
        "${origin.ifBlank { "Inicio" }} → ${dest.ifBlank { "Meta" }}" to "$distLabel$durationPart"
    }
}

/**
 * Gentle wave fill for the autonomy card. Level height follows the estimated
 * tank percentage and lowers as it drops. Respects the system animator
 * duration scale: with animations off (reduced motion) the fill is static.
 */
@Composable
private fun TankWaveFill(percent: Float) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val animationsEnabled = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val level by animateFloatAsState(
        targetValue = percent.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (animationsEnabled) 900 else 0),
        label = "tankLevel"
    )
    val phase = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "tankWave")
        val animated by transition.animateFloat(
            initialValue = 0f, targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
            label = "tankWavePhase"
        )
        animated
    } else 0f
    Canvas(modifier = Modifier.fillMaxSize()) {
        if (level <= 0f) return@Canvas
        val baseY = size.height * (1f - level)
        val amplitude = 5.dp.toPx()
        fun wavePath(phaseOffset: Float, ampScale: Float): Path = Path().apply {
            moveTo(0f, baseY)
            val steps = 48
            for (i in 0..steps) {
                val x = size.width * i / steps
                val y = baseY + sin((x / size.width) * 2f * PI.toFloat() + phase + phaseOffset) * amplitude * ampScale
                lineTo(x, y)
            }
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(wavePath(PI.toFloat(), 0.7f), color = scheme.secondary.copy(alpha = 0.14f))
        drawPath(wavePath(0f, 1f), color = scheme.primary.copy(alpha = 0.22f))
    }
}
