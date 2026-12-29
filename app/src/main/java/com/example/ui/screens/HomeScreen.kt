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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.domain.Formatters
import com.example.domain.ReminderUrgency
import com.example.gps.LiveRecordingState
import com.example.gps.PlaceNames
import com.example.ui.components.ExampleBanner
import com.example.ui.components.GroupedRow
import com.example.ui.components.NxGroupedCard
import com.example.ui.components.NxIconBadge
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxBlueSoft
import com.example.ui.theme.NxCard
import com.example.ui.theme.NxCyan
import com.example.ui.theme.NxMint
import com.example.ui.theme.NxMintSoft
import com.example.ui.theme.NxRed
import com.example.ui.theme.NxRedSoft
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tabular
import java.io.File
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.sin

/**
 * Inicio Material 3 Expressive (familia Lector NX sobre negro OLED puro):
 * saludo compacto, moto y estado “Todo en orden”, hero redondeado, Odómetro y
 * Autonomía con llenado animado, acciones grandes Gasolina y Viaje GPS,
 * último viaje y accesos limpios sin que la barra inferior tape nada.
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

    val fuelPercent = summary.estimatedFuelPercent?.coerceIn(0f, 1f)
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 6..11 -> "Buenos días"
            in 12..19 -> "Buenas tardes"
            else -> "Buenas noches"
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = rememberLoggedLazyListState("inicio"),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact greeting + bike name + "Todo en orden" pill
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
                            color = TextSecondary
                        )
                        Text(
                            text = bike?.nickname?.ifBlank { "Mi moto" } ?: "Copiloto NX",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    val hasAlert = openIssuesCount > 0 || priorityReminder?.urgency == ReminderUrgency.OVERDUE
                    Surface(
                        shape = CircleShape,
                        color = if (hasAlert) NxRedSoft else NxCard,
                        onClick = onOpenServices,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (hasAlert) NxRed else NxMint)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    openIssuesCount > 0 -> "$openIssuesCount incidencia(s)"
                                    priorityReminder?.urgency == ReminderUrgency.OVERDUE -> "Servicio pendiente"
                                    else -> "Todo en orden"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hasAlert) NxRed else TextPrimary,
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

            // Rounded motorcycle hero with discreet profile edit button
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(NxCard)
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
                                        Color.Black.copy(alpha = 0.12f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.56f),
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(48.dp)
                            .testTag("home_profile_chip")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Editar perfil de moto",
                                tint = NxBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (bike != null) {
                        val suffix = if (bike.isExample) " · Ejemplo" else ""
                        val plateText = bike.plate.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = "${bike.brand} ${bike.model} · ${bike.displacementCc} cc$plateText$suffix",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Odómetro y Autonomía (two big expressive rounded cards)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = NxCard,
                        onClick = onEditOdometer,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 148.dp)
                            .testTag("home_edit_odometer_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                NxIconBadge(
                                    icon = Icons.Rounded.Speed,
                                    tint = NxBlue,
                                    backgroundColor = NxBlueSoft,
                                    size = 38.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    text = "Odómetro",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = Formatters.km(bike?.odometerKm ?: 0.0),
                                color = TextPrimary,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                                maxLines = 2
                            )
                            Text(
                                text = "Toca para actualizar",
                                color = NxBlue,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = NxCard,
                        onClick = onQuickFuel,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 148.dp)
                            .semantics {
                                contentDescription = fuelPercent?.let {
                                    "Autonomía estimada, tanque al ${(it * 100).toInt()} por ciento estimado"
                                } ?: "Autonomía sin estimación todavía, registra una carga a tanque lleno"
                            }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            // Animated tank wave fill: only drawn when an actual estimate exists.
                            if (fuelPercent != null) {
                                TankWaveFill(percent = fuelPercent)
                            }
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    NxIconBadge(
                                        icon = Icons.Rounded.LocalGasStation,
                                        tint = if (fuelPercent != null) NxMint else NxBlue,
                                        backgroundColor = if (fuelPercent != null) NxMintSoft else NxBlueSoft,
                                        size = 38.dp,
                                        iconSize = 20.dp
                                    )
                                    Spacer(Modifier.width(9.dp))
                                    Text(
                                        text = "Autonomía",
                                        color = TextSecondary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = summary.estimatedRangeKm?.let { Formatters.km(it) } ?: "— km",
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                                    maxLines = 2
                                )
                                Text(
                                    text = fuelPercent?.let { "Tanque ${(it * 100).toInt()}% · estimado" }
                                        ?: "Sin estimación · tanque lleno",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }

            // Big primary actions: Gasolina & Viaje GPS
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        title = "Gasolina",
                        subtitle = "Registrar carga",
                        icon = Icons.Rounded.LocalGasStation,
                        tint = NxBlue,
                        badgeBg = NxBlueSoft,
                        onClick = onQuickFuel,
                        testTag = "quick_fuel_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = if (recordingState.isRecording) "Grabando" else "Viaje GPS",
                        subtitle = if (recordingState.isRecording) {
                            Formatters.km(recordingState.distanceKm)
                        } else {
                            "Velocímetro en vivo"
                        },
                        icon = if (recordingState.isRecording) Icons.Rounded.RadioButtonChecked else Icons.Rounded.Route,
                        tint = if (recordingState.isRecording) NxRed else NxBlue,
                        badgeBg = if (recordingState.isRecording) NxRedSoft else NxBlueSoft,
                        onClick = onStartOrOpenTrip,
                        testTag = "quick_trip_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Último viaje
            state.trips.firstOrNull()?.let { lastTrip ->
                item {
                    val tripMs = lastTrip.startTimeMillis.takeIf { it > 0 } ?: lastTrip.dateMillis
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = NxCard,
                        onClick = onStartOrOpenTrip,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NxIconBadge(
                                icon = Icons.Rounded.Route,
                                tint = NxBlue,
                                backgroundColor = NxBlueSoft,
                                size = 44.dp,
                                iconSize = 22.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Último viaje · ${Formatters.date(tripMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextTertiary
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${PlaceNames.display(lastTrip.origin, "Inicio")} → ${PlaceNames.display(lastTrip.destination, "Meta")}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = Formatters.km(lastTrip.distanceKm) +
                                        if (lastTrip.totalTimeSeconds > 0) " · ${Formatters.durationHoursMinutes(lastTrip.totalTimeSeconds)}" else "",
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = TextSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Ver viajes",
                                tint = TextTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Mantenimiento y Gastos grouped cleanly
            item {
                val maintenanceTitle: String
                val maintenanceCaption: String
                when {
                    priorityReminder != null && priorityReminder.remainingKm != null -> {
                        val rem = priorityReminder.remainingKm
                        maintenanceTitle = priorityReminder.reminder.title
                        maintenanceCaption = when {
                            rem <= 0 -> "Ya le toca · vencido"
                            rem <= 300 -> "Esta semana toca · en ${Formatters.kmInt(rem)}"
                            else -> "En ${Formatters.kmInt(rem)}"
                        }
                    }
                    priorityReminder != null && priorityReminder.remainingDays != null -> {
                        val d = priorityReminder.remainingDays
                        maintenanceTitle = priorityReminder.reminder.title
                        maintenanceCaption = when {
                            d <= 0 -> "Ya le toca · vencido"
                            d <= 7 -> "Esta semana toca · en $d días"
                            else -> "En $d días"
                        }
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
                        maintenanceTitle = "Mantenimiento"
                        maintenanceCaption = "Sin recordatorios pendientes"
                    }
                }
                val isUrgent = priorityReminder?.urgency == ReminderUrgency.OVERDUE || openIssuesCount > 0

                NxGroupedCard {
                    GroupedRow(
                        title = maintenanceTitle,
                        subtitle = maintenanceCaption,
                        leadingIcon = Icons.Rounded.CheckCircle,
                        leadingTint = if (isUrgent) NxRed else NxMint,
                        leadingBg = if (isUrgent) NxRedSoft else NxMintSoft,
                        showChevron = true,
                        standalone = false,
                        onClick = onOpenServices,
                        testTag = "home_maintenance_card"
                    )
                    GroupedRow(
                        title = "Gastos del mes",
                        subtitle = Formatters.fullMonthYear(
                            state.currentMonthExpenses.year,
                            state.currentMonthExpenses.monthZeroIndexed
                        ),
                        leadingIcon = Icons.Rounded.ReceiptLong,
                        leadingTint = NxBlue,
                        leadingBg = NxBlueSoft,
                        trailingText = Formatters.currencyWhole(state.currentMonthExpenses.total),
                        trailingTint = TextPrimary,
                        showChevron = true,
                        showDivider = false,
                        standalone = false,
                        onClick = onOpenExpenses,
                        testTag = "home_expenses_card"
                    )
                }
            }

            // Discreet daily check-in link (48dp touch target)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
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
                        color = NxBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    badgeBg: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = NxCard,
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 114.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NxIconBadge(
                icon = icon,
                tint = tint,
                backgroundColor = badgeBg,
                size = 46.dp,
                iconSize = 23.dp
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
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
        drawPath(wavePath(PI.toFloat(), 0.7f), color = NxCyan.copy(alpha = 0.14f))
        drawPath(wavePath(0f, 1f), color = NxBlue.copy(alpha = 0.24f))
    }
}
