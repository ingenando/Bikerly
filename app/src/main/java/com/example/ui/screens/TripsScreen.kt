package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import com.example.gps.SpeedOverlayService
import com.example.gps.TripMetricsAnalyzer
import com.example.gps.TripRecordingService
import com.example.ui.components.EmptyNxState
import com.example.ui.components.ExampleBadge
import com.example.ui.components.ExampleBanner
import com.example.ui.components.NxConnectedSegmentedBar
import com.example.ui.components.NxExtendedFab
import com.example.ui.components.NxIconBadge
import com.example.ui.components.PrimaryNxButton
import com.example.ui.components.RiderMediaAndBluetoothCard
import com.example.ui.components.SecondaryNxButton
import com.example.ui.components.openBluetoothSelector
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.LocalNxSemanticColors
import com.example.ui.theme.NxMint
import com.example.ui.theme.SpeedometerDefaults
import com.example.ui.theme.SpeedometerStyle
import com.example.ui.theme.tabular
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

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
    recordingFocus: Boolean = false,
    speedometerStyle: SpeedometerStyle = SpeedometerStyle.ARCO,
    speedometerMaxKmh: Int = SpeedometerDefaults.DEFAULT_MAX_SPEED_KMH,
    onSpeedometerStyleChange: (SpeedometerStyle) -> Unit = {}
) {
    @Suppress("UNUSED_EXPRESSION")
    onConfirmOdometer
    @Suppress("UNUSED_EXPRESSION")
    onDismissOdometerConfirmation

    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current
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

    val filterOptions = listOf("Recientes", "Este mes", "Todos")
    var tripFilter by rememberSaveable { mutableStateOf("Recientes") }
    var dateWindowDays by rememberSaveable { mutableStateOf<Int?>(null) }
    var showDateMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showCockpitMenu by remember { mutableStateOf(false) }
    var showOverlayPermissionDialog by remember { mutableStateOf(false) }

    fun handleMinimizeToOverlay() {
        if (SpeedOverlayService.canDrawOverlays(context)) {
            if (SpeedOverlayService.show(context)) {
                (context as? Activity)?.moveTaskToBack(true)
            }
        } else {
            showOverlayPermissionDialog = true
        }
    }

    val nowMs = System.currentTimeMillis()
    val nowCal = Calendar.getInstance()
    val filteredTrips = state.trips.filter { trip ->
        val ms = trip.startTimeMillis.takeIf { it > 0 } ?: trip.dateMillis
        val dateOk = when (val days = dateWindowDays) {
            null -> true
            else -> ms >= nowMs - days * 86_400_000L
        }
        val segmentOk = when (tripFilter) {
            "Este mes" -> {
                val c = Calendar.getInstance().apply { timeInMillis = ms }
                c.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                    c.get(Calendar.MONTH) == nowCal.get(Calendar.MONTH)
            }
            else -> true
        }
        dateOk && segmentOk
    }.let { if (tripFilter == "Recientes" && dateWindowDays == null) it.take(10) else it }

    val showCockpit = recordingState.isRecording || recordingFocus

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = rememberLoggedLazyListState(if (showCockpit) "grabando" else "viajes"),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 12.dp,
                bottom = if (showCockpit) 156.dp else 188.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (showCockpit) {
                // 1. Encabezado: izquierda icono GPS + "Ruta", derecha Minimizar (si graba) + menú ⋮
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (recordingState.isRecording && !recordingState.isPaused) {
                                    semantic.successContainer
                                } else {
                                    scheme.surfaceContainerHigh
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.GpsFixed,
                                        contentDescription = null,
                                        tint = if (recordingState.isRecording && !recordingState.isPaused) {
                                            semantic.onSuccessContainer
                                        } else {
                                            scheme.primary
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Ruta",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = scheme.onSurface
                                )
                                Text(
                                    text = when {
                                        !recordingState.isRecording -> "Listo para iniciar"
                                        recordingState.isPaused -> "Grabación en pausa"
                                        else -> "GPS grabando"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (recordingState.isRecording && !recordingState.isPaused) {
                                        semantic.onSuccessContainer
                                    } else {
                                        scheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (recordingState.isRecording) {
                                Surface(
                                    shape = CircleShape,
                                    color = scheme.surfaceContainerHigh,
                                    onClick = { handleMinimizeToOverlay() },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("trip_minimize_overlay_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PictureInPictureAlt,
                                            contentDescription = null,
                                            tint = scheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Minimizar",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = scheme.onSurface
                                        )
                                    }
                                }
                            }

                            Box {
                                Surface(
                                    shape = CircleShape,
                                    color = scheme.surfaceContainer,
                                    onClick = { showCockpitMenu = true },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "Opciones de ruta",
                                            tint = scheme.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showCockpitMenu,
                                    onDismissRequest = { showCockpitMenu = false },
                                    containerColor = scheme.surfaceContainerHigh
                                ) {
                                    SpeedometerStyle.entries.forEach { style ->
                                        DropdownMenuItem(
                                            text = { Text("Velocímetro: ${style.label}", color = scheme.onSurface) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (speedometerStyle == style) Icons.Rounded.Check else Icons.Rounded.Speed,
                                                    contentDescription = null,
                                                    tint = if (speedometerStyle == style) scheme.primary else scheme.onSurfaceVariant
                                                )
                                            },
                                            onClick = {
                                                showCockpitMenu = false
                                                onSpeedometerStyleChange(style)
                                            }
                                        )
                                    }
                                    if (recordingState.isRecording) {
                                        DropdownMenuItem(
                                            text = { Text("Minimizar sobre Waze/Maps", color = scheme.onSurface) },
                                            leadingIcon = { Icon(Icons.Rounded.CloseFullscreen, null, tint = scheme.primary) },
                                            onClick = {
                                                showCockpitMenu = false
                                                handleMinimizeToOverlay()
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Conectar Bluetooth", color = scheme.onSurface) },
                                        leadingIcon = { Icon(Icons.Rounded.Bluetooth, null, tint = scheme.primary) },
                                        onClick = {
                                            showCockpitMenu = false
                                            openBluetoothSelector(context)
                                        }
                                    )
                                    if (recordingState.isRecording) {
                                        DropdownMenuItem(
                                            text = { Text("Descartar viaje", color = semantic.onErrorSoft) },
                                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = semantic.onErrorSoft) },
                                            onClick = {
                                                showCockpitMenu = false
                                                SpeedOverlayService.hide(context)
                                                TripRecordingService.discard(context)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Velocímetro según estilo elegido + 3. Indicador gradual 70 km/h + 4-7 Controles
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        val animatedSpeed by animateFloatAsState(
                            targetValue = if (recordingState.isRecording) recordingState.currentSpeedKmh.toFloat() else 0f,
                            animationSpec = tween(durationMillis = 420),
                            label = "velocimetroEnVivo"
                        )
                        val maxKmh = SpeedometerDefaults.sanitizeMaxSpeed(speedometerMaxKmh)

                        when (speedometerStyle) {
                            SpeedometerStyle.ARCO -> GlowingSpeedometer(
                                speedKmh = animatedSpeed.toDouble(),
                                maxSpeedKmh = maxKmh,
                                isPaused = recordingState.isPaused,
                                isIdle = !recordingState.isRecording
                            )
                            SpeedometerStyle.AGUJA -> NeedleSpeedometer(
                                speedKmh = animatedSpeed.toDouble(),
                                maxSpeedKmh = maxKmh,
                                isPaused = recordingState.isPaused,
                                isIdle = !recordingState.isRecording
                            )
                            SpeedometerStyle.DIGITAL -> DigitalSpeedometer(
                                speedKmh = animatedSpeed.toDouble(),
                                maxSpeedKmh = maxKmh,
                                isPaused = recordingState.isPaused,
                                isIdle = !recordingState.isRecording
                            )
                        }

                        // 3. Indicador de límite de velocidad gradual verde → amarillo → naranja → rojo (70 km/h)
                        SpeedLimitIndicatorBar(
                            speedKmh = animatedSpeed.toDouble(),
                            isRecording = recordingState.isRecording,
                            isPaused = recordingState.isPaused
                        )

                        // 4 & 5. Control de música + botón Bluetooth compacto
                        RiderMediaAndBluetoothCard()

                        if (recordingState.isRecording) {
                            if (showRecoveredNote) {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = semantic.successContainer,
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
                                                color = scheme.onSurface
                                            )
                                            Text(
                                                text = "Tu avance no se perdió. Puedes finalizarlo cuando llegues.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = scheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "Entendido",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = semantic.onSuccessContainer,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { showRecoveredNote = false }
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            // 6. Distancia y tiempo del viaje en curso, grandes y legibles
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

                            // 7. Botones Pausar y Finalizar grandes (guantes); Descartar discreto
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
                                    containerColor = Color(0xFFFF453A),
                                    contentColor = Color.White,
                                    onClick = {
                                        SpeedOverlayService.hide(context)
                                        TripRecordingService.stopAndSave(context)
                                    },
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
                                    .clickable {
                                        SpeedOverlayService.hide(context)
                                        TripRecordingService.discard(context)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Descartar viaje",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PrimaryNxButton(
                                    text = "Iniciar viaje GPS",
                                    icon = Icons.Rounded.PlayArrow,
                                    onClick = { requestStartRecording() },
                                    modifier = Modifier.heightIn(min = 64.dp),
                                    testTag = "trip_start_gps_button"
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SecondaryNxButton(
                                        text = "Importar GPX",
                                        icon = Icons.Rounded.FileUpload,
                                        tint = scheme.onSurfaceVariant,
                                        onClick = {
                                            gpxPicker.launch(arrayOf("application/gpx+xml", "text/xml", "application/xml", "*/*"))
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "trip_import_gpx_button"
                                    )
                                    SecondaryNxButton(
                                        text = "Viaje manual",
                                        icon = Icons.Rounded.Add,
                                        tint = scheme.onSurfaceVariant,
                                        onClick = onAddManualTrip,
                                        modifier = Modifier.weight(1f),
                                        testTag = "trips_add_button"
                                    )
                                }
                                if (permissionDeniedNote) {
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = scheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Sin permiso de ubicación no podemos grabar el GPS, pero puedes registrar un viaje manual o importar un GPX. Si quieres, activa la ubicación en Ajustes.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = scheme.onSurfaceVariant,
                                            modifier = Modifier.padding(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // 1. Encabezado: Display "Viajes" + squircle tonal calendario + menú ⋮ (+ Manual / Importar GPX)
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
                                text = "Viajes",
                                style = MaterialTheme.typography.displayMedium,
                                color = scheme.onSurface
                            )
                            if (dateWindowDays != null) {
                                Text(
                                    text = "Filtro: últimos $dateWindowDays días",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.primary
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                Surface(
                                    onClick = { showDateMenu = true },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (dateWindowDays != null) scheme.primaryContainer else scheme.surfaceContainerHigh,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = "Filtrar por fechas",
                                            tint = if (dateWindowDays != null) scheme.onPrimaryContainer else scheme.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showDateMenu,
                                    onDismissRequest = { showDateMenu = false },
                                    containerColor = scheme.surfaceContainerHigh
                                ) {
                                    val dateChoices = listOf(
                                        null to "Todas las fechas",
                                        7 to "Últimos 7 días",
                                        30 to "Últimos 30 días",
                                        90 to "Últimos 90 días"
                                    )
                                    dateChoices.forEach { (days, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label, color = scheme.onSurface) },
                                            trailingIcon = if (dateWindowDays == days) {
                                                { Icon(Icons.Rounded.Check, null, tint = scheme.primary) }
                                            } else null,
                                            onClick = {
                                                dateWindowDays = days
                                                if (days != null) tripFilter = "Todos"
                                                showDateMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                            Box {
                                Surface(
                                    onClick = { showMoreMenu = true },
                                    shape = RoundedCornerShape(16.dp),
                                    color = scheme.surfaceContainerHigh,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "Más opciones de viajes",
                                            tint = scheme.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showMoreMenu,
                                    onDismissRequest = { showMoreMenu = false },
                                    containerColor = scheme.surfaceContainerHigh
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Registrar viaje manual", color = scheme.onSurface) },
                                        leadingIcon = { Icon(Icons.Rounded.Add, null, tint = scheme.primary) },
                                        onClick = {
                                            showMoreMenu = false
                                            onAddManualTrip()
                                        },
                                        modifier = Modifier.testTag("trips_add_button")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Importar GPX", color = scheme.onSurface) },
                                        leadingIcon = { Icon(Icons.Rounded.FileUpload, null, tint = scheme.primary) },
                                        onClick = {
                                            showMoreMenu = false
                                            gpxPicker.launch(arrayOf("application/gpx+xml", "text/xml", "application/xml", "*/*"))
                                        },
                                        modifier = Modifier.testTag("trip_import_gpx_button")
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.hasExampleData) {
                    item { ExampleBanner(onClearExamples = onClearExamples) }
                }

                if (permissionDeniedNote) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = scheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Sin permiso de ubicación no podemos grabar el GPS, pero puedes registrar un viaje manual o importar un GPX desde el menú ⋮.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                // 2. Connected Button Group: Recientes | Este mes | Todos (sin bordes)
                item {
                    NxConnectedSegmentedBar(
                        options = filterOptions,
                        selectedIndex = filterOptions.indexOf(tripFilter).coerceAtLeast(0),
                        onSelect = { idx ->
                            tripFilter = filterOptions[idx]
                            if (tripFilter != "Todos") dateWindowDays = null
                        },
                        tagPrefix = "trips_seg"
                    )
                }

                // Resumen tonal compacto sin bordes
                if (overview.tripCount > 0) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = scheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                CompactOverviewStat(
                                    label = "Distancia",
                                    value = Formatters.km(overview.totalDistanceKm),
                                    modifier = Modifier.weight(1f)
                                )
                                CompactOverviewStat(
                                    label = "Viajes",
                                    value = "${overview.tripCount}",
                                    modifier = Modifier.weight(0.7f)
                                )
                                CompactOverviewStat(
                                    label = "Tiempo",
                                    value = Formatters.durationHoursMinutes(overview.totalTimeSeconds),
                                    modifier = Modifier.weight(1f)
                                )
                                CompactOverviewStat(
                                    label = "Media",
                                    value = Formatters.speed(overview.avgSpeedKmh),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 3. Tarjetas visuales de viajes (24dp, surfaceContainer, sin bordes)
                if (filteredTrips.isEmpty()) {
                    item {
                        EmptyNxState(
                            icon = Icons.Rounded.Route,
                            title = "Aún sin viajes en esta vista",
                            message = "Toca Iniciar para grabar un recorrido GPS o usa el menú ⋮ para anotar uno manual o importar un GPX.",
                            actionLabel = "Registrar viaje manual",
                            onAction = onAddManualTrip
                        )
                    }
                } else {
                    items(filteredTrips, key = { it.id }) { trip ->
                        TripVisualCard(
                            trip = trip,
                            onClick = { onOpenTripDetail(trip) }
                        )
                    }
                }
            }
        }

        // 4. Extended FAB ▶ Iniciar flotando arriba a la derecha sobre el dock
        if (!showCockpit) {
            NxExtendedFab(
                text = "Iniciar",
                icon = Icons.Rounded.PlayArrow,
                onClick = { requestStartRecording() },
                testTag = "trip_start_gps_button",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 18.dp, bottom = 104.dp)
            )
        }
    }

    if (showOverlayPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showOverlayPermissionDialog = false },
            containerColor = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            icon = {
                NxIconBadge(
                    icon = Icons.Rounded.PictureInPictureAlt,
                    tint = scheme.onPrimaryContainer,
                    backgroundColor = scheme.primaryContainer,
                    size = 48.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    text = "Velocímetro sobre Waze y Maps",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Para mostrar tu velocidad flotando encima de Waze o Google Maps necesitamos el permiso de superposición de Android. Si prefieres no activarlo, tu viaje seguirá grabando normal.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOverlayPermissionDialog = false
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        ).apply {
                            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    }
                ) {
                    Text("Activar permiso", color = scheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverlayPermissionDialog = false }) {
                    Text("Seguir sin overlay", color = scheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun CompactOverviewStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold).tabular(),
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TripVisualCard(
    trip: TripEntity,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val startMs = trip.startTimeMillis.takeIf { it > 0 } ?: trip.dateMillis
    val origin = PlaceNames.display(trip.origin, "")
    val dest = PlaceNames.display(trip.destination, "")
    val isGeneric = (origin.isBlank() || origin.equals("Inicio del viaje", true) || origin.equals("Inicio", true)) &&
        (dest.isBlank() || dest.equals("Meta del viaje", true) || dest.equals("Meta", true))
    val titleText = if (isGeneric) {
        when {
            trip.isImportedGpx -> "Recorrido GPX"
            trip.hasGpsData -> "Recorrido GPS"
            else -> "Recorrido manual"
        }
    } else {
        "${origin.ifBlank { "Inicio" }} → ${dest.ifBlank { "Meta" }}"
    }
    val kind = when {
        trip.isImportedGpx -> "GPX"
        trip.hasGpsData -> "GPS"
        else -> "Manual"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = scheme.surfaceContainer,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trip_item_${trip.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Fecha + tipo
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (trip.isPrivate) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Privado",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = "${Formatters.date(startMs)} · $kind",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (trip.isExample) ExampleBadge()
                }

                // Título del viaje en negrita
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Bloque compacto de 4 métricas con íconos (sin desbordes ni símbolos repetidos)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TripMetricChip(
                            icon = Icons.Rounded.Route,
                            value = Formatters.km(trip.distanceKm),
                            caption = "Distancia",
                            modifier = Modifier.weight(1f)
                        )
                        TripMetricChip(
                            icon = Icons.Rounded.Schedule,
                            value = if (trip.totalTimeSeconds > 0) Formatters.durationHoursMinutes(trip.totalTimeSeconds) else "—",
                            caption = "Duración",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TripMetricChip(
                            icon = Icons.Rounded.Speed,
                            value = if (trip.avgSpeedKmh > 0) Formatters.speed(trip.avgSpeedKmh) else "—",
                            caption = "Media",
                            modifier = Modifier.weight(1f)
                        )
                        TripMetricChip(
                            icon = Icons.Rounded.Payments,
                            value = Formatters.currency(trip.estimatedCost),
                            caption = "Costo",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            // Miniatura cuadrada redondeada del recorrido + chevron
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TripRouteThumbnail(
                    pointsJson = trip.pointsJson,
                    hasGps = trip.hasGpsData
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Ver detalle",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun TripMetricChip(
    icon: ImageVector,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = scheme.primary,
            modifier = Modifier.size(15.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold).tabular(),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = scheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/** Square rounded route preview: lightweight vector path when GPS points exist, or clean tonal route icon. */
@Composable
private fun TripRouteThumbnail(
    pointsJson: String,
    hasGps: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current
    val points = remember(pointsJson) {
        if (hasGps && pointsJson.isNotBlank()) {
            TripMetricsAnalyzer.decodePoints(pointsJson)
        } else emptyList()
    }

    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        if (points.size >= 2) {
            Canvas(modifier = Modifier.fillMaxSize().padding(11.dp)) {
                val minLat = points.minOf { it.latitude }
                val maxLat = points.maxOf { it.latitude }
                val minLon = points.minOf { it.longitude }
                val maxLon = points.maxOf { it.longitude }
                val spanLat = (maxLat - minLat).coerceAtLeast(0.0002)
                val spanLon = (maxLon - minLon).coerceAtLeast(0.0002)

                // Decimate to ~60 points for ultra-fast list scrolling
                val step = (points.size / 60).coerceAtLeast(1)
                val path = Path()
                var firstPt: Offset? = null
                var lastPt: Offset? = null

                var idx = 0
                while (idx < points.size) {
                    val pt = points[idx]
                    val x = ((pt.longitude - minLon) / spanLon).toFloat() * size.width
                    val y = (1f - ((pt.latitude - minLat) / spanLat).toFloat()) * size.height
                    val offset = Offset(x, y)
                    if (firstPt == null) {
                        firstPt = offset
                        path.moveTo(x, y)
                    } else {
                        path.lineTo(x, y)
                    }
                    lastPt = offset
                    idx += step
                }
                val endPoint = points.last()
                val endX = ((endPoint.longitude - minLon) / spanLon).toFloat() * size.width
                val endY = (1f - ((endPoint.latitude - minLat) / spanLat).toFloat()) * size.height
                path.lineTo(endX, endY)
                lastPt = Offset(endX, endY)

                drawPath(
                    path = path,
                    color = scheme.primary,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                firstPt?.let {
                    drawCircle(color = semantic.onSuccessContainer, radius = 3.8.dp.toPx(), center = it)
                }
                lastPt?.let {
                    drawCircle(color = scheme.primary, radius = 4.dp.toPx(), center = it)
                }
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.Route,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(28.dp)
            )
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
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = scheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NxIconBadge(
                    icon = icon,
                    tint = scheme.primary,
                    backgroundColor = scheme.primaryContainer,
                    size = 34.dp,
                    iconSize = 18.dp
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                color = scheme.onSurface,
                maxLines = 1
            )
        }
    }
}

/**
 * Estilo 1 — Arco: arco circular luminoso azul→verde→amarillo→naranja→rojo,
 * número central grande y "km/h" debajo, escalado al máximo configurado.
 */
@Composable
private fun GlowingSpeedometer(
    speedKmh: Double,
    maxSpeedKmh: Int,
    isPaused: Boolean,
    isIdle: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val maxVal = maxSpeedKmh.toDouble().coerceAtLeast(100.0)
    val clamped = speedKmh.coerceIn(0.0, maxVal)
    val calmBlue = scheme.primary
    val currentColor by animateColorAsState(
        targetValue = when {
            isPaused -> scheme.onSurfaceVariant
            isIdle -> calmBlue
            else -> speedometerColor(speedKmh, calmBlue)
        },
        label = "speedometerCurrentColor"
    )
    val trackColor = scheme.onSurface.copy(alpha = 0.09f)
    val tickColor = scheme.onSurface.copy(alpha = 0.78f)
    Box(
        modifier = Modifier.size(268.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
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

            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            val radius = arcSize.width / 2f
            fun pointAt(speed: Double, r: Float = radius): Offset {
                val angle = Math.toRadians(135.0 + 270.0 * (speed.coerceIn(0.0, maxVal) / maxVal))
                return Offset(
                    center.x + (cos(angle) * r).toFloat(),
                    center.y + (sin(angle) * r).toFloat()
                )
            }

            if (clamped > 0.0) {
                drawArc(
                    color = currentColor.copy(alpha = if (isPaused) 0.06f else 0.18f),
                    startAngle = 135f,
                    sweepAngle = 270f * (clamped / maxVal).toFloat(),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke + 10.dp.toPx(), cap = StrokeCap.Round)
                )
                var segmentStart = 0.0
                val step = (maxVal / 70.0).coerceAtLeast(2.0)
                while (segmentStart < clamped) {
                    val segmentEnd = minOf(clamped, segmentStart + step)
                    drawArc(
                        color = if (isPaused) scheme.onSurfaceVariant else speedometerColor((segmentStart + segmentEnd) / 2.0, calmBlue),
                        startAngle = 135f + (270f * (segmentStart / maxVal).toFloat()),
                        sweepAngle = 270f * ((segmentEnd - segmentStart) / maxVal).toFloat(),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                    segmentStart = segmentEnd
                }
                drawCircle(
                    color = if (isPaused) scheme.onSurfaceVariant else speedometerColor(0.0, calmBlue),
                    radius = stroke / 2f,
                    center = pointAt(0.0)
                )
                drawCircle(
                    color = currentColor,
                    radius = stroke / 2f,
                    center = pointAt(clamped)
                )
            }

            // Marca de referencia 70 km/h posicionada dinámicamente según maxSpeedKmh
            drawLine(
                color = tickColor,
                start = pointAt(70.0, radius - 12.dp.toPx()),
                end = pointAt(70.0, radius + 12.dp.toPx()),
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
                color = if (isPaused || isIdle) scheme.onSurface else currentColor
            )
            Text(
                text = "km/h",
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Máx. $maxSpeedKmh km/h",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = scheme.onSurfaceVariant.copy(alpha = 0.72f)
            )
        }
    }
}

/**
 * Estilo 2 — Aguja: semicírculo limpio Material 3 Expressive con marcas redondeadas
 * cada 20 km/h, aguja azul Pixel (#A8C7FA) y número digital pequeño al centro inferior.
 */
@Composable
private fun NeedleSpeedometer(
    speedKmh: Double,
    maxSpeedKmh: Int,
    isPaused: Boolean,
    isIdle: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val maxVal = maxSpeedKmh.toDouble().coerceAtLeast(100.0)
    val clamped = speedKmh.coerceIn(0.0, maxVal)
    val pixelBlue = scheme.primary
    val needleColor by animateColorAsState(
        targetValue = when {
            isPaused -> scheme.onSurfaceVariant
            speedKmh > 70.0 -> Color(0xFFFF453A)
            else -> pixelBlue
        },
        label = "needleColor"
    )
    val trackColor = scheme.onSurface.copy(alpha = 0.10f)
    val tickColor = scheme.onSurface.copy(alpha = 0.42f)
    val majorTickColor = scheme.onSurface.copy(alpha = 0.76f)
    val pivotBg = scheme.surfaceContainerHigh

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(width = 300.dp, height = 186.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 14.dp.toPx()
                val radius = minOf(size.width / 2f - 22.dp.toPx(), size.height - 28.dp.toPx())
                val center = Offset(size.width / 2f, size.height - 24.dp.toPx())
                val arcTopLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(radius * 2f, radius * 2f)

                // Semicírculo base (180° a 360°)
                drawArc(
                    color = trackColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )

                // Progreso suave hasta la velocidad actual
                val sweep = (180f * (clamped / maxVal).toFloat()).coerceIn(0f, 180f)
                if (sweep > 0.5f) {
                    drawArc(
                        color = needleColor.copy(alpha = 0.28f),
                        startAngle = 180f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }

                // Marcas redondeadas cada 20 km/h
                var mark = 0
                while (mark <= maxSpeedKmh) {
                    val frac = mark.toDouble() / maxVal
                    val angleRad = Math.toRadians(180.0 + 180.0 * frac)
                    val isMajor = mark % 40 == 0
                    val innerR = radius - if (isMajor) 22.dp.toPx() else 16.dp.toPx()
                    val outerR = radius - 6.dp.toPx()
                    val start = Offset(
                        center.x + (cos(angleRad) * innerR).toFloat(),
                        center.y + (sin(angleRad) * innerR).toFloat()
                    )
                    val end = Offset(
                        center.x + (cos(angleRad) * outerR).toFloat(),
                        center.y + (sin(angleRad) * outerR).toFloat()
                    )
                    drawLine(
                        color = if (isMajor) majorTickColor else tickColor,
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 3.5.dp.toPx() else 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    mark += 20
                }

                // Aguja azul Pixel limpia
                val needleAngle = Math.toRadians(180.0 + 180.0 * (clamped / maxVal))
                val needleLen = radius - 14.dp.toPx()
                val tip = Offset(
                    center.x + (cos(needleAngle) * needleLen).toFloat(),
                    center.y + (sin(needleAngle) * needleLen).toFloat()
                )
                drawLine(
                    color = needleColor.copy(alpha = 0.25f),
                    start = center,
                    end = tip,
                    strokeWidth = 10.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = needleColor,
                    start = center,
                    end = tip,
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Pivote central suave
                drawCircle(color = pivotBg, radius = 13.dp.toPx(), center = center)
                drawCircle(color = needleColor, radius = 6.dp.toPx(), center = center)
            }
        }

        // Lectura digital compacta al centro inferior
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "${speedKmh.toInt()}",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                ).tabular(),
                color = if (isPaused || isIdle) scheme.onSurface else needleColor
            )
            Text(
                text = "km/h",
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 5.dp)
            )
        }
        Text(
            text = "0 – $maxSpeedKmh km/h · marcas cada 20",
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = scheme.onSurfaceVariant.copy(alpha = 0.72f)
        )
    }
}

/**
 * Estilo 3 — Digital: número gigante tipo reloj de tablero en azul Pixel sobre negro,
 * "km/h" pequeño y barra de progreso fina debajo.
 */
@Composable
private fun DigitalSpeedometer(
    speedKmh: Double,
    maxSpeedKmh: Int,
    isPaused: Boolean,
    isIdle: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val maxVal = maxSpeedKmh.toDouble().coerceAtLeast(100.0)
    val frac = (speedKmh / maxVal).toFloat().coerceIn(0f, 1f)
    val accentColor by animateColorAsState(
        targetValue = when {
            isPaused -> scheme.onSurfaceVariant
            isIdle -> scheme.primary
            speedKmh > 70.0 -> Color(0xFFFF453A)
            speedKmh >= 60.0 -> Color(0xFFFF9F0A)
            else -> scheme.primary
        },
        label = "digitalSpeedColor"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${speedKmh.toInt()}",
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 104.sp,
                lineHeight = 106.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-3).sp
            ).tabular(),
            color = accentColor
        )
        Text(
            text = "km/h",
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(18.dp))
        // Barra de progreso fina redondeada
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(scheme.surfaceContainerHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("0", style = MaterialTheme.typography.labelSmall.tabular(), color = scheme.onSurfaceVariant)
            Text("70 km/h", style = MaterialTheme.typography.labelSmall.tabular(), color = scheme.onSurfaceVariant)
            Text("$maxSpeedKmh", style = MaterialTheme.typography.labelSmall.tabular(), color = scheme.onSurfaceVariant)
        }
    }
}

/**
 * Indicador/límite de velocidad debajo del velocímetro con color gradual
 * verde → amarillo → naranja → rojo al acercarse y pasar 70 km/h.
 */
@Composable
private fun SpeedLimitIndicatorBar(
    speedKmh: Double,
    isRecording: Boolean,
    isPaused: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current
    val indicatorColor by animateColorAsState(
        targetValue = when {
            !isRecording || isPaused -> scheme.onSurfaceVariant
            else -> limitIndicatorColor(speedKmh)
        },
        label = "limitBarColor"
    )
    val containerColor = when {
        !isRecording || isPaused -> scheme.surfaceContainer
        speedKmh > 70.0 -> semantic.errorBannerContainer
        speedKmh >= 60.0 -> Color(0xFFFF9F0A).copy(alpha = 0.16f)
        else -> scheme.surfaceContainer
    }
    val progressToLimit = (speedKmh / 70.0).toFloat().coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (speedKmh > 70.0 && isRecording && !isPaused) Icons.Rounded.WarningAmber else Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = indicatorColor,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = when {
                            !isRecording -> "Referencia de ritmo · 70 km/h"
                            isPaused -> "Grabación en pausa"
                            speedKmh > 70.0 -> "Arriba de 70 km/h · baja el ritmo"
                            speedKmh >= 60.0 -> "Acercándote a 70 km/h"
                            speedKmh >= 48.0 -> "Ritmo moderado"
                            else -> "Ritmo controlado"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "70 km/h",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold).tabular(),
                    color = indicatorColor
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(scheme.onSurface.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (isRecording) progressToLimit else 0f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(indicatorColor)
                )
            }
        }
    }
}

/** Transición gradual para el indicador de límite: verde → amarillo → naranja → rojo (70 km/h). */
private fun limitIndicatorColor(speedKmh: Double): Color {
    val stops = listOf(
        0.0 to NxMint,
        45.0 to NxMint,
        56.0 to Color(0xFFFFD60A),
        64.0 to Color(0xFFFF9F0A),
        70.0 to Color(0xFFFF453A)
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

/** Transición continua del arco: azul → verde → amarillo → naranja semántico → rojo fuerte. */
private fun speedometerColor(speedKmh: Double, calmBlue: Color): Color {
    val stops = listOf(
        0.0 to calmBlue,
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
