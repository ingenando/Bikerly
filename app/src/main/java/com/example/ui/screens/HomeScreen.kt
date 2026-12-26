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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import kotlin.math.PI
import kotlin.math.sin
import com.example.ui.components.ExampleBanner
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.GroupDivider
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxBlueSoft
import com.example.ui.theme.NxCard
import com.example.ui.theme.NxCyan
import com.example.ui.theme.NxField
import com.example.ui.theme.NxMint
import com.example.ui.theme.NxMintSoft
import com.example.ui.theme.NxPurple
import com.example.ui.theme.NxRed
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
            state = rememberLoggedLazyListState("inicio"),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        if (bike != null) {
                            val suffix = if (bike.isExample) " · Ejemplo" else ""
                            Text(
                                text = "Listo para rodar · ${bike.brand} ${bike.model} · ${bike.displacementCc} cc$suffix",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 2
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = NxCard,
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
                                    .background(if (openIssuesCount > 0) NxRed else NxMint)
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

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) { in 6..11 -> "Buenos días"; in 12..19 -> "Buenas tardes"; else -> "Buenas noches" }, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text(bike?.nickname ?: "Mi moto", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold), color = TextPrimary, maxLines = 2)
                    }
                    Surface(shape = CircleShape, color = NxCard) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (openIssuesCount > 0) NxRed else NxMint))
                            Spacer(Modifier.width(6.dp))
                            Text(if (openIssuesCount > 0) "$openIssuesCount incidencia(s)" else "Todo en orden", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }
                }
            }
            // Hero mockup
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(154.dp)
                        .clip(RoundedCornerShape(24.dp))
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
                    Box(modifier = Modifier.fillMaxSize().background(Brush.horizontalGradient(colors = listOf(NxBlue.copy(alpha = 0.55f), NxCyan.copy(alpha = 0.18f), Color.Transparent))))
                }
            }

            // Odómetro y autonomía (mockup: dos tarjetas)
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = RoundedCornerShape(20.dp), color = NxCard, onClick = onEditOdometer, modifier = Modifier.weight(1f).testTag("home_edit_odometer_button")) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(NxBlueSoft), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Route, contentDescription = null, tint = NxBlue, modifier = Modifier.size(19.dp)) }
                                Spacer(Modifier.width(8.dp)); Text("Odómetro", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(Formatters.km(bike?.odometerKm ?: 0.0), color = TextPrimary, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold).tabular(), maxLines = 1)
                            Text("Toca para actualizar", color = NxBlue, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp), color = NxCard, onClick = onQuickFuel,
                        modifier = Modifier.weight(1f).semantics {
                            contentDescription = fuelPercent?.let { "Autonomía estimada, tanque al ${(it * 100).toInt()} por ciento estimado" }
                                ?: "Autonomía sin estimación todavía, registra una carga a tanque lleno"
                        }
                    ) {
                        Box(modifier = Modifier.clip(RoundedCornerShape(20.dp))) {
                            // Animated tank fill: waves rise to the estimated level.
                            // No percent yet = no fill invented, just the empty card.
                            if (fuelPercent != null) TankWaveFill(percent = fuelPercent)
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(NxMintSoft), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.LocalGasStation, contentDescription = null, tint = NxMint, modifier = Modifier.size(19.dp)) }
                                    Spacer(Modifier.width(8.dp)); Text("Autonomía", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(summary.estimatedRangeKm?.let { Formatters.km(it) } ?: "— km", color = TextPrimary, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold).tabular(), maxLines = 1)
                                Text(fuelPercent?.let { "Tanque ${(it*100).toInt()}% · estimado" } ?: "Sin estimación · tanque lleno", color = TextSecondary, style = MaterialTheme.typography.labelMedium, maxLines = 2)
                            }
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
                            tint = NxBlue,
                            onClick = onQuickFuel,
                            testTag = "quick_fuel_button",
                            modifier = Modifier.weight(1f)
                        )
                        QuickAction(
                            label = if (recordingState.isRecording) "Grabando" else "Viaje GPS",
                            icon = Icons.Rounded.Route,
                            tint = NxCyan,
                            onClick = onStartOrOpenTrip,
                            testTag = "quick_trip_button",
                            modifier = Modifier.weight(1f)
                        )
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
                    color = NxCard,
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
                                .background(NxMintSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (isUrgent) NxRed else NxMint,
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
                                color = if (isUrgent) NxRed else TextTertiary,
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
                    color = NxCard,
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
                                .background(NxField),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = NxBlue,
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
                    Surface(shape = RoundedCornerShape(20.dp), color = NxCard, onClick = onStartOrOpenTrip, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(NxBlueSoft), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Route, contentDescription = null, tint = NxBlue, modifier = Modifier.size(21.dp))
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
                        color = NxBlue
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
        color = NxCard,
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 92.dp)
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
                    .background(NxBlueSoft),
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
            lineTo(size.width, size.height); lineTo(0f, size.height); close()
        }
        drawPath(wavePath(PI.toFloat(), 0.7f), color = NxCyan.copy(alpha = 0.16f))
        drawPath(wavePath(0f, 1f), color = NxBlue.copy(alpha = 0.28f))
    }
}
