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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.data.BikeProfile
import com.example.data.TripEntity
import com.example.domain.Formatters
import com.example.domain.ReminderStatus
import com.example.domain.ReminderUrgency
import com.example.gps.LiveRecordingState
import com.example.gps.PlaceNames
import com.example.ui.components.ExampleBanner
import com.example.ui.components.NxScallopedBadge
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.components.serviceIconFor
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.HomeLayoutStyle
import com.example.ui.theme.LocalNxSemanticColors
import com.example.ui.theme.tabular
import java.io.File
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pantalla Inicio con 3 variantes seleccionables desde Ajustes → Apariencia → Pantalla principal:
 * - [HomeLayoutStyle.DESTACADA] (Hero Expressive, por defecto)
 * - [HomeLayoutStyle.COMPACTA] (Expressive compacta con tira horizontal)
 * - [HomeLayoutStyle.CLASICA] (Distribución clásica con cuadrícula uniforme 2×2)
 *
 * Las 3 variantes comparten los mismos datos vivos de [BikerlyUiState], acciones y navegación,
 * respetan Material You / Negro OLED sin bordes marcados y dejan aire limpio sobre el dock.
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
    onClearExamples: () -> Unit,
    layoutStyle: HomeLayoutStyle = HomeLayoutStyle.DESTACADA
) {
    @Suppress("UNUSED_EXPRESSION")
    onQuickService
    @Suppress("UNUSED_EXPRESSION")
    onQuickExpense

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
            // Generous bottom padding so "Cierre rápido del día" scrolls cleanly above the floating dock
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Encabezado según variante
            item {
                if (layoutStyle == HomeLayoutStyle.CLASICA) {
                    HomeClassicHeader(
                        greeting = greeting,
                        bikeName = bike?.nickname?.ifBlank { "Mi moto" } ?: "Copiloto NX",
                        hasAlert = alertLabel != null,
                        isCritical = alertIsCritical,
                        onOpenServices = onOpenServices
                    )
                } else {
                    HomeExpressiveHeader(
                        greeting = greeting,
                        bikeName = bike?.nickname?.ifBlank { "Mi moto" } ?: "Copiloto NX",
                        alertLabel = alertLabel,
                        alertIsCritical = alertIsCritical,
                        onOpenServices = onOpenServices
                    )
                }
            }

            if (state.hasExampleData) {
                item {
                    ExampleBanner(onClearExamples = onClearExamples)
                }
            }

            when (layoutStyle) {
                HomeLayoutStyle.DESTACADA -> {
                    item {
                        HomeHeroBikeCard(
                            bike = bike,
                            photoPath = state.bikePhotoPath,
                            classicSingleLine = false,
                            onOpenProfile = onOpenProfile
                        )
                    }
                    item {
                        HomeExpressiveQuickActions(
                            recordingState = recordingState,
                            onQuickFuel = onQuickFuel,
                            onStartOrOpenTrip = onStartOrOpenTrip
                        )
                    }
                    if (priorityReminder != null) {
                        item {
                            HomePriorityMaintenanceBanner(
                                priorityReminder = priorityReminder,
                                onOpenServices = onOpenServices
                            )
                        }
                    }
                    item {
                        HomeMetricsPair(
                            bike = bike,
                            estimatedRangeKm = summary.estimatedRangeKm,
                            fuelPercent = fuelPercent,
                            onEditOdometer = onEditOdometer,
                            onQuickFuel = onQuickFuel
                        )
                    }
                    item {
                        HomeMonthlyExpensesCard(
                            total = state.currentMonthExpenses.total,
                            onOpenExpenses = onOpenExpenses
                        )
                    }
                    lastTrip?.let { trip ->
                        item {
                            HomeLastTripCard(
                                trip = trip,
                                classicDetail = false,
                                onStartOrOpenTrip = onStartOrOpenTrip
                            )
                        }
                    }
                }

                HomeLayoutStyle.COMPACTA -> {
                    item {
                        HomeCompactBikeStrip(
                            bike = bike,
                            photoPath = state.bikePhotoPath,
                            onOpenProfile = onOpenProfile
                        )
                    }
                    item {
                        HomeExpressiveQuickActions(
                            recordingState = recordingState,
                            onQuickFuel = onQuickFuel,
                            onStartOrOpenTrip = onStartOrOpenTrip
                        )
                    }
                    if (priorityReminder != null) {
                        item {
                            HomePriorityMaintenanceBanner(
                                priorityReminder = priorityReminder,
                                onOpenServices = onOpenServices
                            )
                        }
                    }
                    item {
                        HomeMetricsPair(
                            bike = bike,
                            estimatedRangeKm = summary.estimatedRangeKm,
                            fuelPercent = fuelPercent,
                            onEditOdometer = onEditOdometer,
                            onQuickFuel = onQuickFuel
                        )
                    }
                    item {
                        HomeMonthlyExpensesCard(
                            total = state.currentMonthExpenses.total,
                            onOpenExpenses = onOpenExpenses
                        )
                    }
                    lastTrip?.let { trip ->
                        item {
                            HomeLastTripCard(
                                trip = trip,
                                classicDetail = false,
                                onStartOrOpenTrip = onStartOrOpenTrip
                            )
                        }
                    }
                }

                HomeLayoutStyle.CLASICA -> {
                    item {
                        HomeHeroBikeCard(
                            bike = bike,
                            photoPath = state.bikePhotoPath,
                            classicSingleLine = true,
                            onOpenProfile = onOpenProfile
                        )
                    }
                    item {
                        HomeClassicUniformGrid(
                            bike = bike,
                            estimatedRangeKm = summary.estimatedRangeKm,
                            fuelPercent = fuelPercent,
                            recordingState = recordingState,
                            onEditOdometer = onEditOdometer,
                            onQuickFuel = onQuickFuel,
                            onStartOrOpenTrip = onStartOrOpenTrip
                        )
                    }
                    lastTrip?.let { trip ->
                        item {
                            HomeLastTripCard(
                                trip = trip,
                                classicDetail = true,
                                onStartOrOpenTrip = onStartOrOpenTrip
                            )
                        }
                    }
                    if (priorityReminder != null) {
                        item {
                            HomePriorityMaintenanceBanner(
                                priorityReminder = priorityReminder,
                                onOpenServices = onOpenServices
                            )
                        }
                    }
                    item {
                        HomeMonthlyExpensesCard(
                            total = state.currentMonthExpenses.total,
                            onOpenExpenses = onOpenExpenses
                        )
                    }
                }
            }

            // Cierre rápido del día discreto (área táctil 48dp, con aire libre sobre el dock)
            item {
                HomeDailyCheckInButton(
                    todayGpsDistanceKm = state.todayGpsSummary?.distanceKm,
                    onOpenDailyCheckIn = onOpenDailyCheckIn
                )
            }
        }
    }
}

@Composable
private fun HomeExpressiveHeader(
    greeting: String,
    bikeName: String,
    alertLabel: String?,
    alertIsCritical: Boolean,
    onOpenServices: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current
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
                text = bikeName,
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

@Composable
private fun HomeClassicHeader(
    greeting: String,
    bikeName: String,
    hasAlert: Boolean,
    isCritical: Boolean,
    onOpenServices: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current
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
                text = bikeName,
                style = MaterialTheme.typography.displayMedium,
                color = scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (hasAlert) {
            Spacer(Modifier.width(12.dp))
            Surface(
                shape = CircleShape,
                color = if (isCritical) semantic.errorBannerContainer else scheme.secondaryContainer,
                onClick = onOpenServices,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isCritical) semantic.onErrorSoft else scheme.primary)
                    )
                    Text(
                        text = if (isCritical) "Servicio pendiente" else "Servicio próximo",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isCritical) semantic.onErrorSoft else scheme.onSecondaryContainer,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHeroBikeCard(
    bike: BikeProfile?,
    photoPath: String?,
    classicSingleLine: Boolean,
    onOpenProfile: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainer,
        onClick = onOpenProfile,
        modifier = Modifier
            .fillMaxWidth()
            .height(212.dp)
            .testTag("home_hero")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!photoPath.isNullOrBlank() && File(photoPath).exists()) {
                AsyncImage(
                    model = File(photoPath),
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

            // Soft bottom scrim for clean text legibility over any bike photo
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.84f)
                        )
                    )
            )

            // Top-right 48dp circular semi-transparent tonal edit button
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.44f),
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
                        contentDescription = "Editar moto",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Bottom overlay metadata
            if (bike != null) {
                val modelName = listOf(bike.brand, bike.model)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { bike.nickname }
                if (classicSingleLine) {
                    val infoLine = buildList {
                        add(modelName)
                        add("${bike.displacementCc} cc")
                        if (bike.plate.isNotBlank()) add(bike.plate)
                    }.joinToString(" · ")
                    Text(
                        text = infoLine,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold).tabular(),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$modelName · ${bike.displacementCc} cc",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (bike.plate.isNotBlank()) {
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = bike.plate,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold).tabular(),
                                    color = Color.White,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "Toca para configurar tu moto",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeCompactBikeStrip(
    bike: BikeProfile?,
    photoPath: String?,
    onOpenProfile: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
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
                if (!photoPath.isNullOrBlank() && File(photoPath).exists()) {
                    AsyncImage(
                        model = File(photoPath),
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

@Composable
private fun HomeExpressiveQuickActions(
    recordingState: LiveRecordingState,
    onQuickFuel: () -> Unit,
    onStartOrOpenTrip: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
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

@Composable
private fun HomePriorityMaintenanceBanner(
    priorityReminder: ReminderStatus,
    onOpenServices: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current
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

@Composable
private fun HomeMetricsPair(
    bike: BikeProfile?,
    estimatedRangeKm: Double?,
    fuelPercent: Float?,
    onEditOdometer: () -> Unit,
    onQuickFuel: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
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
                        text = estimatedRangeKm?.let { Formatters.kmInt(it) } ?: "— km",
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

@Composable
private fun HomeClassicUniformGrid(
    bike: BikeProfile?,
    estimatedRangeKm: Double?,
    fuelPercent: Float?,
    recordingState: LiveRecordingState,
    onEditOdometer: () -> Unit,
    onQuickFuel: () -> Unit,
    onStartOrOpenTrip: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val odoVal = bike?.odometerKm ?: 0.0
    val odoDisplay = if (odoVal % 1.0 == 0.0) Formatters.kmInt(odoVal) else Formatters.km(odoVal)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Fila 1: Odómetro + Autonomía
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
                    .heightIn(min = 148.dp)
                    .testTag("home_edit_odometer_button")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = scheme.surfaceContainerHigh,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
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
                    Text(
                        text = "Toca para actualizar",
                        color = scheme.primary,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = scheme.surfaceContainer,
                onClick = onQuickFuel,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 148.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (fuelPercent != null) {
                        TankWaveFill(percent = fuelPercent)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = scheme.surfaceContainerHigh,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalGasStation,
                                        contentDescription = null,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Autonomía",
                                color = scheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = estimatedRangeKm?.let { Formatters.kmInt(it) } ?: "— km",
                            color = scheme.onSurface,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = fuelPercent?.let { "Tanque ${(it * 100).toInt()}% · estimado" }
                                ?: "Sin estimación · registra 2 cargas",
                            color = scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Fila 2: Gasolina + Viaje GPS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = scheme.surfaceContainer,
                onClick = onQuickFuel,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 128.dp)
                    .testTag("quick_fuel_button")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceContainerHigh,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.LocalGasStation,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Gasolina",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                            maxLines = 1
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
                shape = RoundedCornerShape(26.dp),
                color = if (recordingState.isRecording) scheme.primaryContainer else scheme.surfaceContainer,
                onClick = onStartOrOpenTrip,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 128.dp)
                    .testTag("quick_trip_button")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (recordingState.isRecording) scheme.primary else scheme.surfaceContainerHigh,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (recordingState.isRecording) Icons.Rounded.RadioButtonChecked else Icons.Rounded.Route,
                                contentDescription = null,
                                tint = if (recordingState.isRecording) scheme.onPrimary else scheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (recordingState.isRecording) "Grabando" else "Viaje GPS",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (recordingState.isRecording) scheme.onPrimaryContainer else scheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = if (recordingState.isRecording) Formatters.km(recordingState.distanceKm) else "Velocímetro en vivo",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (recordingState.isRecording) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeMonthlyExpensesCard(
    total: Double,
    onOpenExpenses: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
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
                    text = Formatters.currency(total),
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

@Composable
private fun HomeLastTripCard(
    trip: TripEntity,
    classicDetail: Boolean,
    onStartOrOpenTrip: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val tripMs = trip.startTimeMillis.takeIf { it > 0 } ?: trip.dateMillis
    val (tripHeadline, tripSubline) = if (classicDetail) {
        classicHomeTripSummary(trip)
    } else {
        compactHomeTripSummary(trip)
    }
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

@Composable
private fun HomeDailyCheckInButton(
    todayGpsDistanceKm: Double?,
    onOpenDailyCheckIn: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 8.dp)
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onOpenDailyCheckIn)
            .testTag("home_daily_checkin_button"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (todayGpsDistanceKm != null) {
                "Cierre rápido de hoy (${Formatters.km(todayGpsDistanceKm)} GPS)"
            } else {
                "Cierre rápido del día"
            },
            style = MaterialTheme.typography.labelLarge,
            color = scheme.primary
        )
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

private fun classicHomeTripSummary(trip: TripEntity): Pair<String, String?> {
    val origin = PlaceNames.display(trip.origin, "")
    val dest = PlaceNames.display(trip.destination, "")
    val genericNames = isGenericTripPlace(origin) && isGenericTripPlace(dest)
    val distLabel = Formatters.km(trip.distanceKm)
    val durationPart = if (trip.totalTimeSeconds > 0) " · ${Formatters.durationHoursMinutes(trip.totalTimeSeconds)}" else ""
    val title = if (genericNames) {
        when {
            trip.isImportedGpx -> "Recorrido GPX"
            trip.hasGpsData -> "Recorrido GPS"
            else -> "Recorrido manual"
        }
    } else {
        "${origin.ifBlank { "Inicio" }} → ${dest.ifBlank { "Meta" }}"
    }
    return title to "$distLabel$durationPart"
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
    val semantic = LocalNxSemanticColors.current
    val animEnabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }.getOrDefault(true)
    }
    val smoothPercent by animateFloatAsState(
        targetValue = percent.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (animEnabled) 700 else 0),
        label = "tankLevel"
    )
    val phase = if (animEnabled) {
        val infinite = rememberInfiniteTransition(label = "tankWave")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "tankPhase"
        )
        p
    } else {
        0f
    }

    val waveColor = when {
        smoothPercent <= 0.22f -> semantic.onErrorSoft
        smoothPercent <= 0.40f -> scheme.secondary
        else -> scheme.primary
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val baseY = h * (1f - (smoothPercent * 0.72f + 0.08f).coerceIn(0.08f, 0.82f))
        val amp = 4.dp.toPx()

        val backPath = Path().apply {
            moveTo(0f, h)
            var x = 0f
            while (x <= w) {
                val y = baseY - amp * 0.5f + sin((x / w) * 2.0 * PI + phase + 1.8).toFloat() * amp * 0.75f
                lineTo(x, y)
                x += 8f
            }
            lineTo(w, h)
            close()
        }
        drawPath(backPath, color = waveColor.copy(alpha = 0.09f))

        val frontPath = Path().apply {
            moveTo(0f, h)
            var x = 0f
            while (x <= w) {
                val y = baseY + sin((x / w) * 2.0 * PI + phase).toFloat() * amp
                lineTo(x, y)
                x += 8f
            }
            lineTo(w, h)
            close()
        }
        drawPath(frontPath, color = waveColor.copy(alpha = 0.16f))
    }
}
