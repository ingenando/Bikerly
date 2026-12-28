package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.components.ExampleBadge
import com.example.ui.components.ExampleBanner
import com.example.ui.components.GroupCaption
import com.example.ui.components.PrimaryNxButton
import com.example.ui.components.RouteMapCanvas
import com.example.ui.components.SecondaryNxButton
import com.example.ui.components.nxOnColor
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.NxOutline
import com.example.ui.theme.GroupDivider
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxMint
import com.example.ui.theme.NxMintSoft
import com.example.ui.theme.NxRed
import com.example.ui.theme.NxRedSoft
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
    val context = LocalContext.current
    var permissionDeniedNote by remember { mutableStateOf(false) }
    // Psychological UX: if we arrive to an already-running recording, say so
    // plainly instead of leaving the rider wondering whether it survived.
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

    // While the speedometer/recording screen is visible, do not let Android
    // dim or sleep the display. Clearing on dispose returns normal behavior.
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
            "Este mes" -> { val c = java.util.Calendar.getInstance().apply { timeInMillis = ms }; c.get(java.util.Calendar.YEAR) == nowCal.get(java.util.Calendar.YEAR) && c.get(java.util.Calendar.MONTH) == nowCal.get(java.util.Calendar.MONTH) }
            else -> true
        }
    }.let { if (tripFilter == "Recientes") it.take(10) else it }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = rememberLoggedLazyListState("viajes"),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Column {
                    Text(
                        text = if (recordingFocus) "Grabando GPS" else "Viajes",
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = if (recordingFocus) "Velocímetro y ruta en vivo" else "Tus recorridos guardados",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            if (state.hasExampleData) {
                item { ExampleBanner(onClearExamples = onClearExamples) }
            }

            if (recordingState.isSavingTrip) {
                item {
                    Surface(shape = RoundedCornerShape(30.dp), color = com.example.ui.theme.NxSurface, border = BorderStroke(0.5.dp, NxOutline), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Guardando viaje…", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("Estamos calculando la ruta y la distancia. No cierres la app; en un momento te confirmamos que quedó guardado.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            if (recordingState.pendingOdometerTripId != null &&
                recordingState.pendingSuggestedOdometerKm != null
            ) {
                item {
                    val tripId = recordingState.pendingOdometerTripId!!
                    val suggested = recordingState.pendingSuggestedOdometerKm!!
                    var odometerText by remember(tripId) {
                        mutableStateOf(Formatters.plainNumber(suggested))
                    }
                    Surface(
                        shape = RoundedCornerShape(30.dp),
                        color = com.example.ui.theme.NxSurface,
                        border = BorderStroke(0.75.dp, NxBlue.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "Viaje guardado",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                "Recorriste ${Formatters.km(recordingState.pendingGpsDistanceKm)} y ya quedó en tu historial. " +
                                    "Solo falta confirmar el odómetro: deja el del GPS o corrígelo con el de tu tablero, sin prisa. La distancia del viaje no cambia; la diferencia se guarda como ajuste de odómetro aparte.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            OutlinedTextField(
                                value = odometerText,
                                onValueChange = { odometerText = it },
                                label = { Text("Odómetro del tablero (km)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SecondaryNxButton(
                                    text = "Dejar el GPS",
                                    icon = Icons.Rounded.Route,
                                    onClick = onDismissOdometerConfirmation,
                                    modifier = Modifier.weight(1f)
                                )
                                PrimaryNxButton(
                                    text = "Confirmar odómetro",
                                    icon = Icons.Rounded.PlayArrow,
                                    onClick = {
                                        val corrected = Formatters.parseNumber(odometerText)
                                        if (corrected != null && corrected > 0.0) {
                                            onConfirmOdometer(tripId, corrected, suggested)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Live GPS Recording Panel or Start Controls
            item {
                if (recordingState.isRecording) {
                    // Mockup: literally dark screen, no card/border around recording.
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(if (recordingState.isPaused) TextTertiary else NxRed)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.GpsFixed,
                                        contentDescription = null,
                                        tint = if (recordingState.isPaused) TextTertiary else NxMint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (recordingState.isPaused) "Grabación en pausa" else "Grabando GPS",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                }
                                Surface(shape = RoundedCornerShape(50), color = com.example.ui.theme.NxSurface) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = if (recordingState.isPaused) TextTertiary else NxMint, modifier = Modifier.size(14.dp))
                                        Text("GPS", style = MaterialTheme.typography.labelLarge, color = if (recordingState.isPaused) TextTertiary else NxMint)
                                    }
                                }
                            }

                            val animatedSpeed by animateFloatAsState(
                                targetValue = recordingState.currentSpeedKmh.toFloat(),
                                animationSpec = tween(durationMillis = 450),
                                label = "velocimetroEnVivo"
                            )
                            Speedometer(
                                speedKmh = animatedSpeed.toDouble(),
                                isPaused = recordingState.isPaused
                            )

                            val attentionColor = when {
                                recordingState.isPaused -> TextTertiary
                                recordingState.currentSpeedKmh > 70.0 -> NxRed
                                recordingState.currentSpeedKmh >= 60.0 -> Color(0xFFFFD60A)
                                else -> NxMint
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = when {
                                    recordingState.isPaused -> com.example.ui.theme.NxSurface
                                    recordingState.currentSpeedKmh > 70.0 -> NxRedSoft
                                    recordingState.currentSpeedKmh >= 60.0 -> Color(0xFFFFD60A).copy(alpha = 0.16f)
                                    else -> NxBlue.copy(alpha = 0.16f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = attentionColor,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column {
                                        Text("Presta atención al camino", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(
                                            when {
                                                recordingState.isPaused -> "Grabación en pausa"
                                                recordingState.currentSpeedKmh > 70.0 -> "Vas arriba de 70 km/h; baja con calma"
                                                recordingState.currentSpeedKmh >= 60.0 -> "Te estás acercando a 70 km/h"
                                                else -> "Mantén tu atención en la ruta"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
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
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Recuperamos tu viaje en curso",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Sigue grabando y tu avance no se perdió. Puedes finalizarlo cuando llegues.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = "Entendido",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NxBlue,
                                            modifier = Modifier.clickable { showRecoveredNote = false }
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (recordingState.isPaused) {
                                    "Está en pausa y tu avance ya está guardado. Reanuda cuando quieras."
                                } else {
                                    "Puedes apagar la pantalla o usar otra app: seguimos grabando y guardando tu avance."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = RoundedCornerShape(28.dp), color = com.example.ui.theme.NxSurface, modifier = Modifier.weight(1f)) {
                                    Column(modifier = Modifier.padding(16.dp)) { LiveMetric("Distancia", Formatters.km(recordingState.distanceKm), Modifier, Icons.Rounded.Route) }
                                }
                                Surface(shape = RoundedCornerShape(28.dp), color = com.example.ui.theme.NxSurface, modifier = Modifier.weight(1f)) {
                                    Column(modifier = Modifier.padding(16.dp)) { LiveMetric("Tiempo", Formatters.durationShort(recordingState.elapsedSeconds), Modifier, Icons.Rounded.Timer) }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SecondaryNxButton(
                                    text = if (recordingState.isPaused) "Reanudar" else "Pausar",
                                    icon = if (recordingState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    onClick = { TripRecordingService.togglePause(context, recordingState.isPaused) },
                                    modifier = Modifier.weight(1f).heightIn(min = 60.dp)
                                )
                                PrimaryNxButton(
                                    text = "Finalizar",
                                    icon = Icons.Rounded.Stop,
                                    containerColor = NxRed,
                                    onClick = { TripRecordingService.stopAndSave(context) },
                                    modifier = Modifier.weight(1f).heightIn(min = 60.dp),
                                    testTag = "trip_stop_recording_button"
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { TripRecordingService.discard(context) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Descartar viaje", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
                            }
                    }
                } else {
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
                            Text(
                                text = "Sin permiso de ubicación no podemos grabar el GPS, y no pasa nada: puedes registrar el viaje manual o importar un GPX. Si quieres, activa la ubicación en Ajustes y vuelve cuando gustes.",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            if (!recordingFocus && !recordingState.isRecording) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Recientes", "Este mes", "Todos").forEach { label ->
                            val selected = tripFilter == label
                            Surface(shape = CircleShape, color = if (selected) NxBlue else com.example.ui.theme.NxSurface, onClick = { tripFilter = label }) {
                                Text(label, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp), color = if (selected) nxOnColor(NxBlue) else TextSecondary, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Overview Stats
            if (!recordingFocus && !recordingState.isRecording) item {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = com.example.ui.theme.NxSurface,
                    border = BorderStroke(0.5.dp, NxOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            LiveMetric("Distancia acumulada", Formatters.km(overview.totalDistanceKm), Modifier.weight(1f), Icons.Rounded.Route)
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

            // Trips as cards (mockup)
            if (!recordingFocus && !recordingState.isRecording && filteredTrips.isEmpty()) {
                item {
                    EmptyNxState(
                        icon = Icons.Rounded.Route,
                        title = "Aún sin viajes, y está bien",
                        message = "Cuando quieras, graba un recorrido con GPS o anota uno manual. Sin presión y sin rachas que cuidar.",
                        actionLabel = "Registrar viaje manual",
                        onAction = onAddManualTrip
                    )
                }
            } else if (!recordingFocus && !recordingState.isRecording) {
                items(filteredTrips, key = { it.id }) { trip ->
                    Surface(shape = RoundedCornerShape(30.dp), color = com.example.ui.theme.NxSurface, border = BorderStroke(0.5.dp, NxOutline), modifier = Modifier.fillMaxWidth()) {
                        TripListRow(trip = trip, onClick = { onOpenTripDetail(trip) })
                    }
                }
            }
        }
    }
}

@Composable
private fun Speedometer(speedKmh: Double, isPaused: Boolean) {
    val clamped = speedKmh.coerceIn(0.0, 140.0)
    val currentColor by animateColorAsState(
        targetValue = if (isPaused) TextTertiary else speedometerColor(speedKmh),
        label = "speedometerCurrentColor"
    )
    val trackColor = TextPrimary.copy(alpha = 0.08f)
    val tickColor = TextPrimary.copy(alpha = 0.72f)
    val zoneLabel = when {
        isPaused -> "En pausa"
        speedKmh > 70.0 -> "Arriba de 70 km/h"
        speedKmh >= 60.0 -> "Cerca de 70 km/h"
        else -> "Velocidad actual"
    }
    Box(
        modifier = Modifier.size(228.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 18.dp.toPx()
            val inset = stroke / 2f
            val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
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
                // Segmentos cortos: cada tramo lleva el color de la velocidad
                // que representa, así el amarillo/naranja avisa antes de 70.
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
                val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                val radius = (size.width - stroke) / 2f
                fun pointAt(speed: Double): androidx.compose.ui.geometry.Offset {
                    val angle = Math.toRadians(135.0 + 270.0 * (speed.coerceIn(0.0, 140.0) / 140.0))
                    return androidx.compose.ui.geometry.Offset(
                        center.x + (kotlin.math.cos(angle) * radius).toFloat(),
                        center.y + (kotlin.math.sin(angle) * radius).toFloat()
                    )
                }
                drawCircle(color = if (isPaused) TextTertiary else speedometerColor(0.0), radius = stroke / 2f, center = pointAt(0.0))
                drawCircle(color = currentColor, radius = stroke / 2f, center = pointAt(clamped))
            }
            // Marca de 70 km/h: con escala 140 cae arriba (270°).
            val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
            val radius = (size.width - stroke) / 2f
            drawLine(
                color = tickColor,
                start = androidx.compose.ui.geometry.Offset(center.x, center.y - radius - 11.dp.toPx()),
                end = androidx.compose.ui.geometry.Offset(center.x, center.y - radius + 11.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${speedKmh.toInt()}",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold
                ).tabular(),
                color = if (isPaused) TextPrimary else currentColor
            )
            Text(
                text = "km/h",
                style = MaterialTheme.typography.titleMedium,
                color = TextSecondary
            )
            Text(
                text = zoneLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isPaused) TextTertiary else currentColor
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = NxBlue, modifier = Modifier.size(14.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold).tabular(),
            color = TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun TripListRow(
    trip: TripEntity,
    onClick: () -> Unit
) {
    val startMs = trip.startTimeMillis.takeIf { it > 0 } ?: trip.dateMillis
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("trip_item_${trip.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${PlaceNames.display(trip.origin, "Inicio")} → ${PlaceNames.display(trip.destination, "Meta")}",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (trip.isExample) ExampleBadge()
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (trip.isPrivate) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Privado", tint = TextTertiary, modifier = Modifier.size(11.dp))
                }
                val kind = when {
                    trip.isImportedGpx -> "GPX"
                    trip.hasGpsData -> "GPS"
                    else -> "Manual"
                }
                val timeStr = if (trip.totalTimeSeconds > 0) " · ${Formatters.durationHoursMinutes(trip.totalTimeSeconds)}" else ""
                Text(
                    text = "${Formatters.date(startMs)} · $kind$timeStr",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextTertiary,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(5.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TripMiniMetric(Icons.Rounded.Route, Formatters.km(trip.distanceKm))
                if (trip.totalTimeSeconds > 0) {
                    TripMiniMetric(Icons.Rounded.Schedule, Formatters.durationHoursMinutes(trip.totalTimeSeconds))
                }
                if (trip.avgSpeedKmh > 0) {
                    TripMiniMetric(Icons.Rounded.Speed, Formatters.speed(trip.avgSpeedKmh))
                }
            }
            if (kotlin.math.abs(trip.odometerAdjustmentKm) >= 0.01) {
                Spacer(Modifier.height(3.dp))
                val sign = if (trip.odometerAdjustmentKm > 0) "+" else ""
                Text(
                    text = "Ajuste de odómetro $sign${Formatters.km(trip.odometerAdjustmentKm)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Formatters.km(trip.distanceKm),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold).tabular(),
                color = TextPrimary
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(Icons.Rounded.AttachMoney, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(12.dp))
                Text(
                    text = Formatters.currency(trip.estimatedCost),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp).tabular(),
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
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = null, tint = NxBlue, modifier = Modifier.size(13.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = TextSecondary,
            maxLines = 1
        )
    }
}


/** Transición continua: azul → verde → amarillo → naranja → rojo. */
private fun speedometerColor(speedKmh: Double): Color {
    val stops = listOf(
        0.0 to NxBlue,
        35.0 to NxMint,
        55.0 to Color(0xFFFFD60A),
        65.0 to Color(0xFFFF9F0A),
        70.0 to Color(0xFFFF453A),
        85.0 to Color(0xFFFF2D20)
    )
    if (speedKmh <= stops.first().first) return stops.first().second
    for (i in 1 until stops.size) {
        val (x1, c1) = stops[i]
        if (speedKmh <= x1) {
            val (x0, c0) = stops[i - 1]
            val t = ((speedKmh - x0) / (x1 - x0)).toFloat().coerceIn(0f, 1f)
            return androidx.compose.ui.graphics.lerp(c0, c1, t)
        }
    }
    return stops.last().second
}
