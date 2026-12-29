package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.TripEntity
import com.example.domain.Formatters
import com.example.gps.LiveRecordingState
import com.example.gps.PlaceNames
import com.example.gps.TripRecordingService
import com.example.ui.components.EmptyNxState
import com.example.ui.components.ExampleBadge
import com.example.ui.components.ExampleBanner
import com.example.ui.components.NxCard
import com.example.ui.components.NxIconBadge
import com.example.ui.components.PrimaryNxButton
import com.example.ui.components.SecondaryNxButton
import com.example.ui.components.nxOnColor
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.GroupDivider
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxBlueSoft
import com.example.ui.theme.NxMint
import com.example.ui.theme.NxMintSoft
import com.example.ui.theme.NxRed
import com.example.ui.theme.NxRedSoft
import com.example.ui.theme.NxSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tabular

@Composable
fun TripsScreen(
    state: BikerlyUiState,
    recordingState: LiveRecordingState,
    onOpenTripDetail: (TripEntity) -> Unit,
    onAddManualTrip: () -> Unit,
    onImportGpx: (Uri) -> Unit,
    onClearExamples: () -> Unit,
    onConfirmOdometer: (Long, Double, Double) -> Unit = { _, _, _ -> },
    onDismissOdometerConfirmation: () -> Unit = {},
    recordingFocus: Boolean = false
) {
    @Suppress("UNUSED_EXPRESSION")
    onConfirmOdometer
    @Suppress("UNUSED_EXPRESSION")
    onDismissOdometerConfirmation

    val context = LocalContext.current
    var permissionDeniedNote by remember { mutableStateOf(false) }
    var showRecoveredNote by remember {
        mutableStateOf(recordingState.isRecording && recordingState.elapsedSeconds > 30)
    }

    val gpxPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportGpx(uri)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val hasLoc = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasLoc) {
            permissionDeniedNote = false
            TripRecordingService.start(context)
        } else {
            permissionDeniedNote = true
        }
    }

    fun requestStartRecording() {
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            permissionDeniedNote = false
            TripRecordingService.start(context)
        } else {
            val perms = buildList {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            permissionLauncher.launch(perms)
        }
    }

    val overview = state.tripsOverview

    // Keep display awake while speedometer / live recording is visible.
    DisposableEffect(recordingFocus, recordingState.isRecording) {
        val activity = context as? android.app.Activity
        if (recordingFocus || recordingState.isRecording) {
            activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var tripFilter by rememberSaveable { mutableStateOf("Recientes") }
    val nowCal = java.util.Calendar.getInstance()
    val filteredTrips = state.trips.filter { trip ->
        val ms = trip.startTimeMillis.takeIf { it > 0 } ?: trip.dateMillis
        when (tripFilter) {
            "Este mes" -> {
                val c = java.util.Calendar.getInstance().apply { timeInMillis = ms }
                c.get(java.util.Calendar.YEAR) == nowCal.get(java.util.Calendar.YEAR) &&
                    c.get(java.util.Calendar.MONTH) == nowCal.get(java.util.Calendar.MONTH)
            }
            else -> true
        }
    }.let { if (tripFilter == "Recientes") it.take(10) else it }

    val showCockpit = recordingState.isRecording || recordingFocus

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = rememberLoggedLazyListState(if (showCockpit) "grabando" else "viajes"),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (showCockpit) {
                // Borderless pure OLED speedometer & recording cockpit (mockup-faithful)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            !recordingState.isRecording -> NxBlue
                                            recordingState.isPaused -> TextTertiary
                                            else -> NxRed
                                        }
                                    )
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = when {
                                    !recordingState.isRecording -> "Viaje GPS"
                                    recordingState.isPaused -> "En pausa"
                                    else -> "Grabando GPS"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = NxSurface
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GpsFixed,
                                    contentDescription = null,
                                    tint = if (recordingState.isRecording && !recordingState.isPaused) NxMint else NxBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (recordingState.isRecording && !recordingState.isPaused) "GPS activo" else "GPS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (recordingState.isRecording && !recordingState.isPaused) NxMint else TextSecondary
                                )
                            }
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        val animatedSpeed by animateFloatAsState(
                            targetValue = if (recordingState.isRecording) recordingState.currentSpeedKmh.toFloat() else 0f,
                            animationSpec = tween(durationMillis = 450),
                            label = "velocimetroEnVivo"
                        )
                        GlowingSpeedometer(
                            speedKmh = animatedSpeed.toDouble(),
                            isPaused = recordingState.isPaused,
                            isIdle = !recordingState.isRecording
                        )

                        if (recordingState.isRecording) {
                            val attentionColor = when {
                                recordingState.isPaused -> TextTertiary
                                recordingState.currentSpeedKmh > 70.0 -> NxRed
                                recordingState.currentSpeedKmh >= 60.0 -> Color(0xFFFF9F0A)
                                else -> NxBlue
                            }
                            val attentionBg = when {
                                recordingState.isPaused -> NxSurface
                                recordingState.currentSpeedKmh > 70.0 -> NxRedSoft
                                recordingState.currentSpeedKmh >= 60.0 -> Color(0xFFFF9F0A).copy(alpha = 0.14f)
                                else -> NxSurface
                            }
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = attentionBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = attentionColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = when {
                                                recordingState.isPaused -> "Grabación en pausa"
                                                recordingState.currentSpeedKmh > 70.0 -> "Vas arriba de 70 km/h"
                                                recordingState.currentSpeedKmh >= 60.0 -> "Te acercas a 70 km/h"
                                                else -> "Presta atención al camino"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = when {
                                                recordingState.isPaused -> "Tu avance está guardado. Reanuda cuando quieras."
                                                recordingState.currentSpeedKmh > 70.0 -> "Baja el ritmo con calma."
                                                else -> "Puedes apagar la pantalla: seguimos grabando."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }

                            if (showRecoveredNote) {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = NxMintSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Recuperamos tu viaje en curso",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "Tu avance no se perdió. Puedes finalizarlo cuando llegues.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                        Text(
                                            text = "Entendido",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NxMint,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { showRecoveredNote = false }
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            // Distancia y Tiempo — clean borderless tonal blocks
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CockpitMetricBlock(
                                    label = "Distancia",
                                    value = Formatters.km(recordingState.distanceKm),
                                    icon = Icons.Rounded.Route,
                                    modifier = Modifier.weight(1f)
                                )
                                CockpitMetricBlock(
                                    label = "Tiempo",
                                    value = Formatters.durationShort(recordingState.elapsedSeconds),
                                    icon = Icons.Rounded.Timer,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Big Pausar and Finalizar buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SecondaryNxButton(
                                    text = if (recordingState.isPaused) "Reanudar" else "Pausar",
                                    icon = if (recordingState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    onClick = { TripRecordingService.togglePause(context, recordingState.isPaused) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 64.dp)
                                )
                                PrimaryNxButton(
                                    text = "Finalizar",
                                    icon = Icons.Rounded.Stop,
                                    containerColor = NxRed,
                                    contentColor = Color.White,
                                    onClick = { TripRecordingService.stopAndSave(context) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 64.dp),
                                    testTag = "trip_stop_recording_button"
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .clickable { TripRecordingService.discard(context) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Descartar viaje",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextTertiary
                                )
                            }
                        } else {
                            // Ready-to-record state when entered from Inicio -> Viaje GPS
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PrimaryNxButton(
                                    text = "Iniciar viaje GPS",
                                    icon = Icons.Rounded.PlayArrow,
                                    onClick = { requestStartRecording() },
                                    modifier = Modifier.heightIn(min = 62.dp),
                                    testTag = "trip_start_gps_button"
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SecondaryNxButton(
                                        text = "Importar GPX",
                                        icon = Icons.Rounded.FileUpload,
                                        tint = TextSecondary,
                                        onClick = {
                                            gpxPicker.launch(arrayOf("application/gpx+xml", "text/xml", "application/xml", "*/*"))
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "trip_import_gpx_button"
                                    )
                                    SecondaryNxButton(
                                        text = "Viaje manual",
                                        icon = Icons.Rounded.Add,
                                        tint = TextSecondary,
                                        onClick = onAddManualTrip,
                                        modifier = Modifier.weight(1f),
                                        testTag = "trips_add_button"
                                    )
                                }
                                if (permissionDeniedNote) {
                                    NxCard {
                                        Text(
                                            text = "Sin permiso de ubicación no podemos grabar el GPS, pero puedes registrar un viaje manual o importar un GPX. Si quieres, activa la ubicación en Ajustes.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Viajes list view (clean Lector NX sibling)
                item {
                    Column(modifier = Modifier.padding(top = 4.dp)) {
                        Text(
                            text = "Viajes",
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tus recorridos guardados y grabación GPS.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary
                        )
                    }
                }

                if (state.hasExampleData) {
                    item { ExampleBanner(onClearExamples = onClearExamples) }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryNxButton(
                            text = "Iniciar viaje GPS",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { requestStartRecording() },
                            testTag = "trip_start_gps_button"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryNxButton(
                                text = "Importar GPX",
                                icon = Icons.Rounded.FileUpload,
                                tint = TextSecondary,
                                onClick = {
                                    gpxPicker.launch(arrayOf("application/gpx+xml", "text/xml", "application/xml", "*/*"))
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "trip_import_gpx_button"
                            )
                            SecondaryNxButton(
                                text = "Manual",
                                icon = Icons.Rounded.Add,
                                tint = TextSecondary,
                                onClick = onAddManualTrip,
                                modifier = Modifier.weight(1f),
                                testTag = "trips_add_button"
                            )
                        }
                        if (permissionDeniedNote) {
                            NxCard {
                                Text(
                                    text = "Sin permiso de ubicación no podemos grabar el GPS, y no pasa nada: puedes registrar el viaje manual o importar un GPX. Si quieres, activa la ubicación en Ajustes.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // Filter pills (48dp touch target)
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Recientes", "Este mes", "Todos").forEach { label ->
                            val selected = tripFilter == label
                            Surface(
                                shape = CircleShape,
                                color = if (selected) NxBlue else NxSurface,
                                onClick = { tripFilter = label },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) nxOnColor(NxBlue) else TextSecondary,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                // Overview Stats Card
                item {
                    NxCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                LiveMetric("Distancia total", Formatters.km(overview.totalDistanceKm), Modifier.weight(1f), Icons.Rounded.Route)
                                LiveMetric("Viajes", "${overview.tripCount}", Modifier.weight(1f), Icons.Rounded.GpsFixed)
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
                            Row(modifier = Modifier.fillMaxWidth()) {
                                LiveMetric("Tiempo total", Formatters.durationHoursMinutes(overview.totalTimeSeconds), Modifier.weight(1f), Icons.Rounded.Schedule)
                                LiveMetric("Vel. promedio", Formatters.speed(overview.avgSpeedKmh), Modifier.weight(1f), Icons.Rounded.Speed)
                            }
                        }
                    }
                }

                if (filteredTrips.isEmpty()) {
                    item {
                        EmptyNxState(
                            icon = Icons.Rounded.Route,
                            title = "Aún sin viajes, y está bien",
                            message = "Cuando quieras, graba un recorrido con GPS o anota uno manual. Sin presión y sin rachas que cuidar.",
                            actionLabel = "Registrar viaje manual",
                            onAction = onAddManualTrip
                        )
                    }
                } else {
                    items(filteredTrips, key = { it.id }) { trip ->
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = NxSurface,
                            onClick = { onOpenTripDetail(trip) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("trip_item_${trip.id}")
                        ) {
                            TripListRow(trip = trip)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CockpitMetricBlock(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = NxSurface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NxIconBadge(
                    icon = icon,
                    tint = NxBlue,
                    backgroundColor = NxBlueSoft,
                    size = 34.dp,
                    iconSize = 18.dp
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}

/**
 * Large circular speedometer with ambient OLED glow and continuous semantic gradient:
 * calm blue -> green -> yellow approaching 70 -> semantic orange near limit -> strong red above 70.
 */
@Composable
private fun GlowingSpeedometer(speedKmh: Double, isPaused: Boolean, isIdle: Boolean = false) {
    val clamped = speedKmh.coerceIn(0.0, 140.0)
    val currentColor by animateColorAsState(
        targetValue = when {
            isPaused -> TextTertiary
            isIdle -> NxBlue
            else -> speedometerColor(speedKmh)
        },
        label = "speedometerCurrentColor"
    )
    val trackColor = TextPrimary.copy(alpha = 0.09f)
    val tickColor = TextPrimary.copy(alpha = 0.78f)
    val zoneLabel = when {
        isIdle -> "Listo para rodar"
        isPaused -> "En pausa"
        speedKmh > 70.0 -> "Arriba de 70 km/h"
        speedKmh >= 60.0 -> "Cerca de 70 km/h"
        else -> "Velocidad actual"
    }
    Box(
        modifier = Modifier.size(274.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            // Ambient glow behind circular gauge on pure OLED black
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        currentColor.copy(alpha = if (isPaused) 0.08f else 0.24f),
                        currentColor.copy(alpha = if (isPaused) 0.02f else 0.07f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.52f
                ),
                radius = size.minDimension * 0.52f,
                center = center
            )

            val pad = 16.dp.toPx()
            val stroke = 20.dp.toPx()
            val inset = pad + stroke / 2f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Neutral track
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            if (clamped > 0.0) {
                // Soft outer halo behind active speed arc
                drawArc(
                    color = currentColor.copy(alpha = if (isPaused) 0.06f else 0.18f),
                    startAngle = 135f,
                    sweepAngle = 270f * (clamped / 140.0).toFloat(),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke + 10.dp.toPx(), cap = StrokeCap.Round)
                )
                // Continuous multi-segment semantic gradient
                var segmentStart = 0.0
                while (segmentStart < clamped) {
                    val segmentEnd = minOf(clamped, segmentStart + 2.0)
                    drawArc(
                        color = if (isPaused) TextTertiary else speedometerColor((segmentStart + segmentEnd) / 2.0),
                        startAngle = 135f + (270f * (segmentStart / 140.0).toFloat()),
                        sweepAngle = 270f * ((segmentEnd - segmentStart) / 140.0).toFloat(),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                    segmentStart = segmentEnd
                }
                val radius = arcSize.width / 2f
                fun pointAt(speed: Double): Offset {
                    val angle = Math.toRadians(135.0 + 270.0 * (speed.coerceIn(0.0, 140.0) / 140.0))
                    return Offset(
                        center.x + (kotlin.math.cos(angle) * radius).toFloat(),
                        center.y + (kotlin.math.sin(angle) * radius).toFloat()
                    )
                }
                drawCircle(
                    color = if (isPaused) TextTertiary else speedometerColor(0.0),
                    radius = stroke / 2f,
                    center = pointAt(0.0)
                )
                drawCircle(
                    color = currentColor,
                    radius = stroke / 2f,
                    center = pointAt(clamped)
                )
            }

            // 70 km/h limit tick mark at top center (270 degrees)
            val radius = arcSize.width / 2f
            drawLine(
                color = tickColor,
                start = Offset(center.x, center.y - radius - 12.dp.toPx()),
                end = Offset(center.x, center.y - radius + 12.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${speedKmh.toInt()}",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 78.sp,
                    lineHeight = 82.sp,
                    fontWeight = FontWeight.Bold
                ).tabular(),
                color = if (isPaused || isIdle) TextPrimary else currentColor
            )
            Text(
                text = "km/h",
                style = MaterialTheme.typography.titleMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = zoneLabel,
                style = MaterialTheme.typography.labelLarge,
                color = if (isPaused || isIdle) TextTertiary else currentColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LiveMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = NxBlue, modifier = Modifier.size(15.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).tabular(),
            color = TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun TripListRow(trip: TripEntity) {
    val startMs = trip.startTimeMillis.takeIf { it > 0 } ?: trip.dateMillis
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${PlaceNames.display(trip.origin, "Inicio")} → ${PlaceNames.display(trip.destination, "Meta")}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (trip.isExample) ExampleBadge()
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (trip.isPrivate) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Privado", tint = TextTertiary, modifier = Modifier.size(12.dp))
                }
                val kind = when {
                    trip.isImportedGpx -> "GPX"
                    trip.hasGpsData -> "GPS"
                    else -> "Manual"
                }
                val timeStr = if (trip.totalTimeSeconds > 0) " · ${Formatters.durationHoursMinutes(trip.totalTimeSeconds)}" else ""
                Text(
                    text = "${Formatters.date(startMs)} · $kind$timeStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trip.avgSpeedKmh > 0 || kotlin.math.abs(trip.odometerAdjustmentKm) >= 0.01) {
                Spacer(Modifier.height(5.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (trip.avgSpeedKmh > 0) {
                        TripMiniMetric(Icons.Rounded.Speed, Formatters.speed(trip.avgSpeedKmh))
                    }
                    if (kotlin.math.abs(trip.odometerAdjustmentKm) >= 0.01) {
                        val sign = if (trip.odometerAdjustmentKm > 0) "+" else ""
                        Text(
                            text = "Ajuste $sign${Formatters.km(trip.odometerAdjustmentKm)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Formatters.km(trip.distanceKm),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                color = TextPrimary
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(Icons.Rounded.AttachMoney, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(12.dp))
                Text(
                    text = Formatters.currency(trip.estimatedCost),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = TextSecondary
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Ver detalle",
            tint = TextTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun TripMiniMetric(icon: ImageVector, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = NxBlue, modifier = Modifier.size(13.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = TextSecondary,
            maxLines = 1
        )
    }
}

/** Transición continua: azul → verde → amarillo → naranja semántico → rojo fuerte. */
private fun speedometerColor(speedKmh: Double): Color {
    val stops = listOf(
        0.0 to NxBlue,
        35.0 to NxMint,
        55.0 to Color(0xFFFFD60A),
        65.0 to Color(0xFFFF9F0A),
        70.0 to Color(0xFFFF453A),
        140.0 to Color(0xFFFF2D20)
    )
    if (speedKmh <= stops.first().first) return stops.first().second
    for (i in 0 until stops.lastIndex) {
        val (s0, c0) = stops[i]
        val (s1, c1) = stops[i + 1]
        if (speedKmh <= s1) {
            val t = ((speedKmh - s0) / (s1 - s0)).toFloat().coerceIn(0f, 1f)
            return androidx.compose.ui.graphics.lerp(c0, c1, t)
        }
    }
    return stops.last().second
}
