package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Paint
import android.graphics.Typeface
import android.location.LocationManager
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.LocationOff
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.TripEntity
import com.example.domain.Formatters
import com.example.gps.GpsSignalStatus
import com.example.gps.LiveRecordingState
import com.example.gps.PlaceNames
import com.example.gps.SpeedOverlayService
import com.example.gps.TripMetricsAnalyzer
import com.example.gps.TripRecordingService
import com.example.media.BluetoothAudioHelper
import com.example.media.MediaPlaybackSnapshot
import com.example.ui.components.EmptyNxState
import com.example.ui.components.ExampleBadge
import com.example.ui.components.ExampleBanner
import com.example.ui.components.NxConnectedSegmentedBar
import com.example.ui.components.NxExtendedFab
import com.example.ui.components.NxIconBadge
import com.example.ui.components.RiderMediaCapsule
import com.example.ui.components.RiderMediaPreviewState
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.BikerlyTheme
import com.example.ui.theme.LocalNxSemanticColors
import com.example.ui.theme.SpeedometerDefaults
import com.example.ui.theme.SpeedometerStyle
import com.example.ui.theme.tabular
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

private val SpeedLimitAmber = Color(0xFFF5B700)
private val SpeedLimitRed = Color(0xFFFF453A)

/**
 * Color del velocímetro en Grabando:
 * - Normal: azul Pixel (`#A8C7FA` / `scheme.primary`).
 * - Supera el límite configurado: ámbar (`#F5B700`) hasta +10 km/h y rojo (`#FF453A`) arriba de eso.
 * - GPS no confiable: neutro / ámbar / rojo sutil sin fingir 0 km/h.
 */
internal fun speedAccentColor(
    speedKmh: Double?,
    speedLimitKmh: Int,
    normalColor: Color,
    pausedColor: Color,
    isPaused: Boolean,
    isIdle: Boolean,
    gpsStatus: GpsSignalStatus = GpsSignalStatus.GOOD
): Color {
    if (isPaused) return pausedColor
    if (isIdle) return normalColor
    if (speedKmh == null || !gpsStatus.isReliable) {
        return when (gpsStatus) {
            GpsSignalStatus.WEAK -> SpeedLimitAmber
            GpsSignalStatus.NO_SIGNAL, GpsSignalStatus.LOCATION_OFF, GpsSignalStatus.NO_PERMISSION -> SpeedLimitRed
            else -> pausedColor
        }
    }
    val limit = SpeedometerDefaults.sanitizeSpeedLimit(speedLimitKmh).toDouble()
    return when {
        speedKmh > limit + 10.0 -> SpeedLimitRed
        speedKmh > limit -> SpeedLimitAmber
        else -> normalColor
    }
}

private fun isLocationEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return true
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        lm.isLocationEnabled
    } else {
        @Suppress("DEPRECATION")
        runCatching {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(true)
    }
}

private fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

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
    autoStartRecording: Boolean = false,
    onAutoStartConsumed: () -> Unit = {},
    onStartTripOneTap: () -> Unit = {},
    onExitRecording: () -> Unit = {},
    speedometerStyle: SpeedometerStyle = SpeedometerStyle.ARCO,
    speedometerMaxKmh: Int = SpeedometerDefaults.DEFAULT_MAX_SPEED_KMH,
    speedLimitKmh: Int = SpeedometerDefaults.DEFAULT_SPEED_LIMIT_KMH,
    onSpeedometerStyleChange: (SpeedometerStyle) -> Unit = {}
) {
    @Suppress("UNUSED_EXPRESSION")
    onConfirmOdometer
    @Suppress("UNUSED_EXPRESSION")
    onDismissOdometerConfirmation
    @Suppress("UNUSED_EXPRESSION")
    onSpeedometerStyleChange

    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showLocationPermissionDialog by remember { mutableStateOf(false) }
    var showGpsOffDialog by remember { mutableStateOf(false) }
    var pendingAutoStartAfterSettings by remember { mutableStateOf(false) }
    var showOverlayPermissionDialog by remember { mutableStateOf(false) }
    var showFinishConfirmDialog by remember { mutableStateOf(false) }

    val gpxPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportGpx(uri)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val hasLoc = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasLoc) {
            showLocationPermissionDialog = false
            if (!isLocationEnabled(context)) {
                showGpsOffDialog = true
                pendingAutoStartAfterSettings = true
            } else {
                TripRecordingService.start(context)
            }
        } else {
            showLocationPermissionDialog = true
        }
    }

    fun requestStartRecordingDirect() {
        if (recordingState.isRecording) return
        if (!hasLocationPermission(context)) {
            val perms = buildList {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            permissionLauncher.launch(perms)
            return
        }
        if (!isLocationEnabled(context)) {
            showGpsOffDialog = true
            pendingAutoStartAfterSettings = true
            return
        }
        showLocationPermissionDialog = false
        showGpsOffDialog = false
        pendingAutoStartAfterSettings = false
        TripRecordingService.start(context)
    }

    LaunchedEffect(autoStartRecording, recordingState.isRecording) {
        if (autoStartRecording) {
            onAutoStartConsumed()
            if (!recordingState.isRecording) {
                requestStartRecordingDirect()
            }
        }
    }

    DisposableEffect(lifecycleOwner, pendingAutoStartAfterSettings, recordingState.isRecording) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && pendingAutoStartAfterSettings && !recordingState.isRecording) {
                if (hasLocationPermission(context) && isLocationEnabled(context)) {
                    pendingAutoStartAfterSettings = false
                    showGpsOffDialog = false
                    showLocationPermissionDialog = false
                    TripRecordingService.start(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(recordingFocus, recordingState.isRecording) {
        val activity = context as? Activity
        if (recordingFocus || recordingState.isRecording) {
            activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    fun handleMinimizeToOverlay() {
        if (SpeedOverlayService.canDrawOverlays(context)) {
            if (SpeedOverlayService.show(context)) {
                (context as? Activity)?.moveTaskToBack(true)
            }
        } else {
            showOverlayPermissionDialog = true
        }
    }

    val showCockpit = recordingState.isRecording || recordingFocus

    if (showCockpit) {
        val effectiveState = if (!recordingState.isRecording) {
            val status = when {
                !hasLocationPermission(context) -> GpsSignalStatus.NO_PERMISSION
                !isLocationEnabled(context) -> GpsSignalStatus.LOCATION_OFF
                else -> GpsSignalStatus.SEARCHING
            }
            recordingState.copy(gpsStatus = status, isSpeedReliable = false, statusText = status.label)
        } else {
            recordingState
        }

        GrabandoCockpitContent(
            recordingState = effectiveState,
            speedometerStyle = speedometerStyle,
            speedometerMaxKmh = speedometerMaxKmh,
            speedLimitKmh = speedLimitKmh,
            onMinimize = { handleMinimizeToOverlay() },
            onTogglePause = {
                if (recordingState.isRecording) {
                    TripRecordingService.togglePause(context, recordingState.isPaused)
                } else {
                    requestStartRecordingDirect()
                }
            },
            onRequestFinish = {
                if (recordingState.isRecording) {
                    showFinishConfirmDialog = true
                } else {
                    onExitRecording()
                }
            }
        )

        if (recordingState.inactivityPromptVisible) {
            InactivityGuardDialog(
                onSaveAndFinish = {
                    SpeedOverlayService.hide(context)
                    TripRecordingService.stopAndSave(context)
                },
                onKeepRecording = {
                    TripRecordingService.confirmKeepRecording(context)
                },
                onSnooze10Min = {
                    TripRecordingService.snoozeInactivityAlert(context)
                }
            )
        }
    } else {
        val overview = state.tripsOverview
        val filterOptions = listOf("Recientes", "Este mes", "Todos")
        var tripFilter by rememberSaveable { mutableStateOf("Recientes") }
        var dateWindowDays by rememberSaveable { mutableStateOf<Int?>(null) }
        var showDateMenu by remember { mutableStateOf(false) }
        var showMoreMenu by remember { mutableStateOf(false) }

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

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = rememberLoggedLazyListState("viajes"),
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 12.dp,
                    bottom = 188.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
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
                                    value = Formatters.kmPrecise(overview.totalDistanceKm),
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

            NxExtendedFab(
                text = "Iniciar",
                icon = Icons.Rounded.PlayArrow,
                onClick = {
                    onStartTripOneTap()
                    requestStartRecordingDirect()
                },
                testTag = "trip_start_gps_button",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 18.dp, bottom = 104.dp)
            )
        }
    }

    if (showFinishConfirmDialog) {
        FinishTripConfirmationDialog(
            onSave = {
                showFinishConfirmDialog = false
                SpeedOverlayService.hide(context)
                TripRecordingService.stopAndSave(context)
            },
            onDiscard = {
                showFinishConfirmDialog = false
                SpeedOverlayService.hide(context)
                TripRecordingService.discard(context)
                onExitRecording()
            },
            onKeepRecording = {
                showFinishConfirmDialog = false
            }
        )
    }

    if (showGpsOffDialog) {
        AlertDialog(
            onDismissRequest = { showGpsOffDialog = false },
            containerColor = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            icon = {
                NxIconBadge(
                    icon = Icons.Rounded.LocationOff,
                    tint = scheme.onPrimaryContainer,
                    backgroundColor = scheme.primaryContainer,
                    size = 48.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    text = GpsSignalStatus.LOCATION_OFF.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Enciende la ubicación del teléfono para comenzar a grabar tu ruta automáticamente al volver.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showGpsOffDialog = false
                        pendingAutoStartAfterSettings = true
                        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    }
                ) {
                    Text("Activar ubicación", color = scheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showGpsOffDialog = false
                        pendingAutoStartAfterSettings = false
                        onExitRecording()
                    }
                ) {
                    Text("Volver", color = scheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showLocationPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showLocationPermissionDialog = false },
            containerColor = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            icon = {
                NxIconBadge(
                    icon = Icons.Rounded.GpsNotFixed,
                    tint = scheme.onPrimaryContainer,
                    backgroundColor = scheme.primaryContainer,
                    size = 48.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    text = GpsSignalStatus.NO_PERMISSION.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Necesitamos acceso a la ubicación para medir tu velocidad y distancia con GPS.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLocationPermissionDialog = false
                        pendingAutoStartAfterSettings = true
                        BluetoothAudioHelper.openAppSettings(context)
                    }
                ) {
                    Text("Abrir Ajustes", color = scheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showLocationPermissionDialog = false
                        onExitRecording()
                    }
                ) {
                    Text("Volver", color = scheme.onSurfaceVariant)
                }
            }
        )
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

/**
 * Pantalla protagonista de `Grabando` 1.9.2:
 * - Sin barra inferior, sin banners de velocidad/ritmo, sin scroll en 6.1"–6.9".
 * - Estados GPS exactos ("Buscando GPS", "GPS débil", "Sin señal GPS", "GPS recuperado",
 *   "Ubicación apagada", "Sin permiso de ubicación").
 * - Velocidad honesta: `"--"` cuando no es confiable (nunca 0 falso) en Digital, Arco y Aguja.
 * - Reproductor de música grande M3 Expressive (botones 64–72 dp) + barra ondulada.
 */
@Composable
fun GrabandoCockpitContent(
    recordingState: LiveRecordingState,
    speedometerStyle: SpeedometerStyle,
    speedometerMaxKmh: Int,
    speedLimitKmh: Int,
    onMinimize: () -> Unit,
    onTogglePause: () -> Unit,
    onRequestFinish: () -> Unit,
    modifier: Modifier = Modifier,
    mediaPreviewState: RiderMediaPreviewState? = null
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current

    val displayedSpeed = recordingState.displayedSpeedKmh
    val animatedSpeed by animateFloatAsState(
        targetValue = (displayedSpeed ?: 0.0).toFloat(),
        animationSpec = tween(durationMillis = 320),
        label = "velocimetroEnVivo"
    )
    val speedToShow: Double? = if (displayedSpeed != null) animatedSpeed.toDouble() else null
    val maxKmh = SpeedometerDefaults.sanitizeMaxSpeed(speedometerMaxKmh)
    val cleanLimit = SpeedometerDefaults.sanitizeSpeedLimit(speedLimitKmh)

    val gpsStatus = recordingState.gpsStatus
    val gpsStatusText = when {
        recordingState.isPaused -> "En pausa"
        else -> gpsStatus.label
    }
    val gpsStatusTint = when {
        recordingState.isPaused -> scheme.onSurfaceVariant
        gpsStatus == GpsSignalStatus.GOOD || gpsStatus == GpsSignalStatus.RECOVERED -> semantic.onSuccessContainer
        gpsStatus == GpsSignalStatus.WEAK -> SpeedLimitAmber
        gpsStatus == GpsSignalStatus.NO_SIGNAL || gpsStatus == GpsSignalStatus.LOCATION_OFF || gpsStatus == GpsSignalStatus.NO_PERMISSION -> SpeedLimitRed
        else -> scheme.primary
    }
    val gpsIconBg = when {
        recordingState.isPaused -> scheme.surfaceContainerHigh
        gpsStatus == GpsSignalStatus.GOOD || gpsStatus == GpsSignalStatus.RECOVERED -> semantic.successContainer
        gpsStatus == GpsSignalStatus.WEAK -> SpeedLimitAmber.copy(alpha = 0.18f)
        gpsStatus == GpsSignalStatus.NO_SIGNAL || gpsStatus == GpsSignalStatus.LOCATION_OFF || gpsStatus == GpsSignalStatus.NO_PERMISSION -> SpeedLimitRed.copy(alpha = 0.18f)
        else -> scheme.surfaceContainerHigh
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background)
            .testTag("grabando_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        // Prioriza velocidad y controles de viaje en pantallas chicas; botones de música 64 dp en 6.1" y 72 dp en 6.7"-6.9"
        val isTallPhone = maxHeight >= 830.dp
        val mediaButtonHeight = if (isTallPhone) 72.dp else 64.dp
        val sectionGap = if (isTallPhone) 12.dp else 8.dp

        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(sectionGap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Encabezado fijo: únicamente "Ruta" + estado exacto de GPS y botón "Minimizar"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grabando_topbar"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = gpsIconBg,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (gpsStatus) {
                                    GpsSignalStatus.NO_SIGNAL, GpsSignalStatus.LOCATION_OFF, GpsSignalStatus.NO_PERMISSION -> Icons.Rounded.GpsOff
                                    GpsSignalStatus.WEAK, GpsSignalStatus.SEARCHING -> Icons.Rounded.GpsNotFixed
                                    else -> Icons.Rounded.GpsFixed
                                },
                                contentDescription = null,
                                tint = gpsStatusTint,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Ruta",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = gpsStatusText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = gpsStatusTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("grabando_gps_status")
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHigh,
                    onClick = onMinimize,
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
                            color = scheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }

            // Velocímetro protagonista ocupando toda la mitad superior disponible (weight 1f)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("grabando_speedometer_container"),
                contentAlignment = Alignment.Center
            ) {
                when (speedometerStyle) {
                    SpeedometerStyle.ARCO -> GlowingSpeedometer(
                        speedKmh = speedToShow,
                        maxSpeedKmh = maxKmh,
                        speedLimitKmh = cleanLimit,
                        gpsStatus = gpsStatus,
                        isPaused = recordingState.isPaused,
                        isIdle = !recordingState.isRecording,
                        modifier = Modifier.size(minOf(maxWidth, maxHeight).coerceIn(176.dp, 330.dp))
                    )
                    SpeedometerStyle.AGUJA -> NeedleSpeedometer(
                        speedKmh = speedToShow,
                        maxSpeedKmh = maxKmh,
                        speedLimitKmh = cleanLimit,
                        gpsStatus = gpsStatus,
                        isPaused = recordingState.isPaused,
                        isIdle = !recordingState.isRecording,
                        modifier = Modifier.size(minOf(maxWidth, maxHeight).coerceIn(176.dp, 330.dp))
                    )
                    SpeedometerStyle.DIGITAL -> DigitalSpeedometer(
                        speedKmh = speedToShow,
                        maxSpeedKmh = maxKmh,
                        speedLimitKmh = cleanLimit,
                        gpsStatus = gpsStatus,
                        isPaused = recordingState.isPaused,
                        isIdle = !recordingState.isRecording,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // 1. Reproductor de música grande Material 3 Expressive con Bluetooth y barra ondulada
            RiderMediaCapsule(
                buttonHeight = mediaButtonHeight,
                previewState = mediaPreviewState
            )

            // 2. Tarjetas Distancia (2 decimales) y Tiempo lado a lado
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grabando_metrics_row"),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CockpitMetricBlock(
                    label = "Distancia",
                    value = Formatters.kmPrecise(recordingState.distanceKm),
                    icon = Icons.Rounded.Route,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("grabando_metric_distance")
                )
                CockpitMetricBlock(
                    label = "Tiempo",
                    value = Formatters.durationShort(recordingState.elapsedSeconds),
                    icon = Icons.Rounded.Timer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("grabando_metric_time")
                )
            }

            // 3. Botones Pausar (píldora sólida #A8C7FA) y Finalizar (píldora oscura con icono cuadrado rojo)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grabando_actions_row"),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = scheme.primary,
                    onClick = onTogglePause,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("trip_pause_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (recordingState.isPaused || !recordingState.isRecording) {
                                Icons.Rounded.PlayArrow
                            } else {
                                Icons.Rounded.Pause
                            },
                            contentDescription = null,
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                !recordingState.isRecording -> "Iniciar"
                                recordingState.isPaused -> "Reanudar"
                                else -> "Pausar"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHigh,
                    onClick = onRequestFinish,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("trip_stop_recording_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = null,
                            tint = SpeedLimitRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Finalizar",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Guardia de inactividad segura (Punto 7):
 * Solo aparece tras inactividad prolongada con GPS bueno sostenido. Nunca borra ni auto-termina.
 */
@Composable
internal fun InactivityGuardDialog(
    onSaveAndFinish: () -> Unit,
    onKeepRecording: () -> Unit,
    onSnooze10Min: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onKeepRecording,
        containerColor = scheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.testTag("inactivity_guard_dialog"),
        title = {
            Text(
                text = "¿Sigues en ruta?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Llevas varios minutos detenido con buena señal GPS. Tu recorrido sigue seguro y nunca se borrará automáticamente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.primary,
                        onClick = onSaveAndFinish,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("inactivity_save_finish")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Guardar y terminar",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = scheme.onPrimary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceContainer,
                        onClick = onKeepRecording,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("inactivity_keep_recording")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Seguir grabando",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        onClick = onSnooze10Min,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("inactivity_snooze_10m")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Recordarme en 10 minutos",
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
internal fun FinishTripConfirmationDialog(
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onKeepRecording: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onKeepRecording,
        containerColor = scheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.testTag("trip_finish_dialog"),
        title = {
            Text(
                text = "¿Finalizar este viaje?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Elige si quieres guardar el recorrido en tu historial, descartarlo o seguir grabando.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.primary,
                        onClick = onSave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("trip_dialog_save")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Guardar",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = scheme.onPrimary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceContainer,
                        onClick = onDiscard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("trip_dialog_discard")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Descartar",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = SpeedLimitRed
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        onClick = onKeepRecording,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("trip_dialog_keep_recording")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Seguir grabando",
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {}
    )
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

                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TripMetricChip(
                            icon = Icons.Rounded.Route,
                            value = Formatters.kmPrecise(trip.distanceKm),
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
                drawCircle(color = scheme.primary, radius = 4.dp.toPx(), center = lastPt)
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
        shape = RoundedCornerShape(22.dp),
        color = scheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).tabular(),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GpsStatusInlineChip(
    status: GpsSignalStatus,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current
    val (bg, fg) = when (status) {
        GpsSignalStatus.RECOVERED -> semantic.successContainer to semantic.onSuccessContainer
        GpsSignalStatus.WEAK -> SpeedLimitAmber.copy(alpha = 0.18f) to SpeedLimitAmber
        GpsSignalStatus.NO_SIGNAL, GpsSignalStatus.LOCATION_OFF, GpsSignalStatus.NO_PERMISSION ->
            SpeedLimitRed.copy(alpha = 0.18f) to SpeedLimitRed
        else -> scheme.surfaceContainerHigh to scheme.onSurfaceVariant
    }
    Surface(
        shape = CircleShape,
        color = bg,
        modifier = modifier.testTag("speedometer_gps_badge")
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

/**
 * Estilo 1 — Arco: arco progresivo iluminado en `#A8C7FA` (ámbar/rojo si supera el límite),
 * escala numérica legible cada 20 km/h, sin aguja.
 * Si la velocidad no es confiable (`speedKmh == null`), muestra `"--"` y no ilumina arco falso.
 */
@Composable
private fun GlowingSpeedometer(
    speedKmh: Double?,
    maxSpeedKmh: Int,
    speedLimitKmh: Int,
    gpsStatus: GpsSignalStatus,
    isPaused: Boolean,
    isIdle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val maxVal = maxSpeedKmh.toDouble().coerceAtLeast(100.0)
    val clamped = speedKmh?.coerceIn(0.0, maxVal)
    val currentColor by animateColorAsState(
        targetValue = speedAccentColor(
            speedKmh = speedKmh,
            speedLimitKmh = speedLimitKmh,
            normalColor = scheme.primary,
            pausedColor = scheme.onSurfaceVariant,
            isPaused = isPaused,
            isIdle = isIdle,
            gpsStatus = gpsStatus
        ),
        label = "arcoAccentColor"
    )
    val trackColor = scheme.onSurface.copy(alpha = 0.10f)
    val tickColor = scheme.onSurface.copy(alpha = 0.34f)
    val labelArgb = scheme.onSurfaceVariant.copy(alpha = 0.85f).toArgb()
    val limitTickColor = SpeedLimitRed.copy(alpha = 0.75f)
    val labelStep = if (maxSpeedKmh >= 200) 40 else 20

    BoxWithConstraints(
        modifier = modifier.testTag("speedometer_arco"),
        contentAlignment = Alignment.Center
    ) {
        val dialDp = minOf(maxWidth, maxHeight)
        val numberSp = (dialDp.value * 0.255f).coerceIn(48f, 80f).sp
        val unitSp = (dialDp.value * 0.056f).coerceIn(13f, 18f).sp
        val scaleTextPx = with(density) { (dialDp.value * 0.042f).coerceIn(10f, 13f).dp.toPx() }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val stroke = (size.minDimension * 0.062f).coerceIn(11.dp.toPx(), 19.dp.toPx())
            val pad = 8.dp.toPx()
            val inset = pad + stroke / 2f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val radius = arcSize.width / 2f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        currentColor.copy(alpha = if (isPaused || clamped == null) 0.06f else 0.18f),
                        currentColor.copy(alpha = if (isPaused || clamped == null) 0.02f else 0.05f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.05f
                ),
                radius = radius * 1.05f,
                center = center
            )

            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Solo dibujar arco activo cuando hay velocidad confiable (nunca fingir 0 ni congelar)
            if (clamped != null) {
                val sweep = (270f * (clamped / maxVal).toFloat()).coerceIn(0f, 270f)
                if (sweep > 0.5f) {
                    drawArc(
                        color = currentColor.copy(alpha = if (isPaused) 0.06f else 0.22f),
                        startAngle = 135f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke + 9.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = currentColor,
                        startAngle = 135f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }

            fun pointAt(speed: Double, r: Float): Offset {
                val angle = Math.toRadians(135.0 + 270.0 * (speed.coerceIn(0.0, maxVal) / maxVal))
                return Offset(
                    center.x + (cos(angle) * r).toFloat(),
                    center.y + (sin(angle) * r).toFloat()
                )
            }

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = labelArgb
                textSize = scaleTextPx
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            }
            val fm = textPaint.fontMetrics
            val textBaselineOffset = -(fm.ascent + fm.descent) / 2f

            var mark = 0
            while (mark <= maxSpeedKmh) {
                val tickOuter = radius - stroke * 0.62f
                val isMajor = mark % labelStep == 0
                val tickInner = tickOuter - if (isMajor) 7.dp.toPx() else 4.dp.toPx()
                drawLine(
                    color = if (isMajor) scheme.onSurface.copy(alpha = 0.58f) else tickColor,
                    start = pointAt(mark.toDouble(), tickInner),
                    end = pointAt(mark.toDouble(), tickOuter),
                    strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                if (isMajor) {
                    val labelPos = pointAt(mark.toDouble(), tickInner - scaleTextPx * 1.05f)
                    drawContext.canvas.nativeCanvas.drawText(
                        "$mark",
                        labelPos.x,
                        labelPos.y + textBaselineOffset,
                        textPaint
                    )
                }
                mark += 20
            }

            if (speedLimitKmh in 20 until maxSpeedKmh) {
                drawLine(
                    color = limitTickColor,
                    start = pointAt(speedLimitKmh.toDouble(), radius - stroke * 0.55f),
                    end = pointAt(speedLimitKmh.toDouble(), radius + stroke * 0.55f),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = speedKmh?.let { "${it.toInt()}" } ?: "--",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = numberSp,
                    lineHeight = (numberSp.value * 1.02f).sp,
                    fontWeight = FontWeight.Bold
                ).tabular(),
                color = if (isPaused || isIdle) scheme.onSurface else currentColor,
                maxLines = 1,
                modifier = Modifier.testTag("speedometer_value_text")
            )
            Text(
                text = "km/h",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = unitSp),
                color = scheme.onSurfaceVariant,
                maxLines = 1
            )
            if (gpsStatus.shouldShowBannerInUi && !isPaused) {
                Spacer(Modifier.height(4.dp))
                GpsStatusInlineChip(status = gpsStatus)
            }
        }
    }
}

/**
 * Estilo 2 — Aguja: dial con números visibles cada 20 km/h, aguja animada con leve brillo
 * y segmento activo. Si la velocidad no es confiable (`speedKmh == null`), oculta la aguja
 * para no fingir 0 km/h y muestra `"--"` + estado GPS.
 */
@Composable
private fun NeedleSpeedometer(
    speedKmh: Double?,
    maxSpeedKmh: Int,
    speedLimitKmh: Int,
    gpsStatus: GpsSignalStatus,
    isPaused: Boolean,
    isIdle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val maxVal = maxSpeedKmh.toDouble().coerceAtLeast(100.0)
    val clamped = speedKmh?.coerceIn(0.0, maxVal)
    val needleColor by animateColorAsState(
        targetValue = speedAccentColor(
            speedKmh = speedKmh,
            speedLimitKmh = speedLimitKmh,
            normalColor = scheme.primary,
            pausedColor = scheme.onSurfaceVariant,
            isPaused = isPaused,
            isIdle = isIdle,
            gpsStatus = gpsStatus
        ),
        label = "needleAccentColor"
    )
    val trackColor = scheme.onSurface.copy(alpha = 0.11f)
    val tickColor = scheme.onSurface.copy(alpha = 0.38f)
    val majorTickColor = scheme.onSurface.copy(alpha = 0.72f)
    val pivotBg = scheme.surfaceContainerHigh
    val labelArgb = scheme.onSurface.copy(alpha = 0.82f).toArgb()
    val limitTickColor = SpeedLimitRed.copy(alpha = 0.78f)
    val labelStep = if (maxSpeedKmh >= 200) 40 else 20

    BoxWithConstraints(
        modifier = modifier.testTag("speedometer_aguja"),
        contentAlignment = Alignment.Center
    ) {
        val dialDp = minOf(maxWidth, maxHeight)
        val readoutSp = (dialDp.value * 0.135f).coerceIn(26f, 38f).sp
        val scaleTextPx = with(density) { (dialDp.value * 0.044f).coerceIn(10f, 13.5f).dp.toPx() }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.50f)
            val stroke = (size.minDimension * 0.045f).coerceIn(9.dp.toPx(), 14.dp.toPx())
            val radius = (size.minDimension * 0.43f)
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            val startDeg = 145f
            val sweepTotal = 250f

            drawArc(
                color = trackColor,
                startAngle = startDeg,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            fun pointAt(speed: Double, r: Float): Offset {
                val angle = Math.toRadians(startDeg.toDouble() + sweepTotal.toDouble() * (speed.coerceIn(0.0, maxVal) / maxVal))
                return Offset(
                    center.x + (cos(angle) * r).toFloat(),
                    center.y + (sin(angle) * r).toFloat()
                )
            }

            if (clamped != null) {
                val activeSweep = (sweepTotal * (clamped / maxVal).toFloat()).coerceIn(0f, sweepTotal)
                if (activeSweep > 0.5f) {
                    drawArc(
                        color = needleColor.copy(alpha = if (isPaused) 0.14f else 0.34f),
                        startAngle = startDeg,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = labelArgb
                textSize = scaleTextPx
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            }
            val fm = textPaint.fontMetrics
            val textBaselineOffset = -(fm.ascent + fm.descent) / 2f

            var mark = 0
            while (mark <= maxSpeedKmh) {
                val isMajor = mark % labelStep == 0
                val outerR = radius - stroke * 0.6f
                val innerR = outerR - if (isMajor) 10.dp.toPx() else 6.dp.toPx()
                drawLine(
                    color = if (isMajor) majorTickColor else tickColor,
                    start = pointAt(mark.toDouble(), innerR),
                    end = pointAt(mark.toDouble(), outerR),
                    strokeWidth = if (isMajor) 2.6.dp.toPx() else 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                if (isMajor) {
                    val labelPos = pointAt(mark.toDouble(), innerR - scaleTextPx * 1.15f)
                    drawContext.canvas.nativeCanvas.drawText(
                        "$mark",
                        labelPos.x,
                        labelPos.y + textBaselineOffset,
                        textPaint
                    )
                }
                mark += 20
            }

            if (speedLimitKmh in 20 until maxSpeedKmh) {
                drawLine(
                    color = limitTickColor,
                    start = pointAt(speedLimitKmh.toDouble(), radius - stroke * 0.65f),
                    end = pointAt(speedLimitKmh.toDouble(), radius + stroke * 0.65f),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Aguja visible SOLO con velocidad confiable (nunca finge 0 con GPS débil o perdido)
            if (clamped != null) {
                val needleLen = radius - stroke * 0.9f
                val tip = pointAt(clamped, needleLen)
                drawLine(
                    color = needleColor.copy(alpha = if (isPaused) 0.10f else 0.28f),
                    start = center,
                    end = tip,
                    strokeWidth = 10.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = needleColor,
                    start = center,
                    end = tip,
                    strokeWidth = 4.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            drawCircle(color = pivotBg, radius = 12.dp.toPx(), center = center)
            drawCircle(color = needleColor.copy(alpha = if (clamped != null) 1f else 0.45f), radius = 5.5.dp.toPx(), center = center)
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = (dialDp * 0.04f).coerceAtLeast(4.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = speedKmh?.let { "${it.toInt()}" } ?: "--",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = readoutSp,
                        fontWeight = FontWeight.Bold
                    ).tabular(),
                    color = if (isPaused || isIdle) scheme.onSurface else needleColor,
                    maxLines = 1,
                    modifier = Modifier.testTag("speedometer_value_text")
                )
                Text(
                    text = "km/h",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                    maxLines = 1
                )
            }
            if (gpsStatus.shouldShowBannerInUi && !isPaused) {
                GpsStatusInlineChip(status = gpsStatus)
            }
        }
    }
}

/**
 * Estilo 3 — Digital protagonista (Punto 6):
 * Número gigante ultra-legible de reojo aprovechando el espacio vertical disponible,
 * barra de contexto limpia con marca de límite y `"--"` + estado GPS cuando la señal no es confiable.
 */
@Composable
private fun DigitalSpeedometer(
    speedKmh: Double?,
    maxSpeedKmh: Int,
    speedLimitKmh: Int,
    gpsStatus: GpsSignalStatus,
    isPaused: Boolean,
    isIdle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val maxVal = maxSpeedKmh.toDouble().coerceAtLeast(100.0)
    val frac = if (speedKmh != null) (speedKmh / maxVal).toFloat().coerceIn(0f, 1f) else 0f
    val limitFrac = (speedLimitKmh.toDouble() / maxVal).toFloat().coerceIn(0.05f, 0.95f)
    val accentColor by animateColorAsState(
        targetValue = speedAccentColor(
            speedKmh = speedKmh,
            speedLimitKmh = speedLimitKmh,
            normalColor = scheme.primary,
            pausedColor = scheme.onSurfaceVariant,
            isPaused = isPaused,
            isIdle = isIdle,
            gpsStatus = gpsStatus
        ),
        label = "digitalSpeedColor"
    )

    BoxWithConstraints(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .testTag("speedometer_digital"),
        contentAlignment = Alignment.Center
    ) {
        val availHeight = maxHeight
        // Escala el número digital para ser protagonista real sin dejar media pantalla vacía ni desbordar
        val heroNumberSp = (availHeight.value * 0.46f).coerceIn(104f, 148f).sp

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = speedKmh?.let { "${it.toInt()}" } ?: "--",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = heroNumberSp,
                    lineHeight = (heroNumberSp.value * 0.98f).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-4).sp
                ).tabular(),
                color = if (isPaused || isIdle) scheme.onSurface else accentColor,
                maxLines = 1,
                modifier = Modifier.testTag("speedometer_value_text")
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "km/h",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (gpsStatus.shouldShowBannerInUi && !isPaused) {
                    GpsStatusInlineChip(status = gpsStatus)
                }
            }

            Spacer(Modifier.height((availHeight * 0.08f).coerceIn(10.dp, 24.dp)))

            // Barra de contexto horizontal limpia (vacía si GPS no confiable; nunca finge 0)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHigh)
            ) {
                if (speedKmh != null && frac > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val x = size.width * limitFrac
                    drawLine(
                        color = SpeedLimitRed.copy(alpha = 0.72f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0", style = MaterialTheme.typography.labelSmall.tabular(), color = scheme.onSurfaceVariant)
                Text("Límite $speedLimitKmh", style = MaterialTheme.typography.labelSmall.tabular(), color = scheme.onSurfaceVariant)
                Text("$maxSpeedKmh km/h", style = MaterialTheme.typography.labelSmall.tabular(), color = scheme.onSurfaceVariant)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Previews de verificación 1.9.2 en 6.1" (360x780 dp) y 6.9" (412x915 dp)
// ---------------------------------------------------------------------------

private fun sampleRecordingState(
    speed: Double = 64.0,
    gpsStatus: GpsSignalStatus = GpsSignalStatus.GOOD,
    speedReliable: Boolean = true
) = LiveRecordingState(
    isRecording = true,
    isPaused = false,
    currentSpeedKmh = speed,
    isSpeedReliable = speedReliable,
    gpsStatus = gpsStatus,
    distanceKm = 18.42,
    elapsedSeconds = 1520L
)

private fun sampleMediaPreview(connected: Boolean = true) = RiderMediaPreviewState(
    snapshot = MediaPlaybackSnapshot(
        title = "Midnight City",
        artist = "M83",
        isPlaying = true,
        hasActiveSession = true,
        positionMs = 92_000L,
        durationMs = 243_000L,
        listenerEnabled = true
    ),
    connectedBtName = if (connected) "Cardo Packtalk" else null,
    favoriteBtName = "Intercom Casco"
)

@Preview(name = "Grabando Digital Movimiento 6.1\"", widthDp = 360, heightDp = 780, fontScale = 1.0f, showBackground = true)
@Composable
private fun GrabandoPreview_Digital_Moving_61() {
    BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
        GrabandoCockpitContent(
            recordingState = sampleRecordingState(58.0, GpsSignalStatus.GOOD, true),
            speedometerStyle = SpeedometerStyle.DIGITAL,
            speedometerMaxKmh = 160,
            speedLimitKmh = 70,
            onMinimize = {},
            onTogglePause = {},
            onRequestFinish = {},
            mediaPreviewState = sampleMediaPreview(connected = true)
        )
    }
}

@Preview(name = "Grabando Digital GPS Débil 6.1\"", widthDp = 360, heightDp = 780, fontScale = 1.15f, showBackground = true)
@Composable
private fun GrabandoPreview_Digital_Weak_61() {
    BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
        GrabandoCockpitContent(
            recordingState = sampleRecordingState(0.0, GpsSignalStatus.WEAK, false),
            speedometerStyle = SpeedometerStyle.DIGITAL,
            speedometerMaxKmh = 160,
            speedLimitKmh = 70,
            onMinimize = {},
            onTogglePause = {},
            onRequestFinish = {},
            mediaPreviewState = sampleMediaPreview(connected = false)
        )
    }
}

@Preview(name = "Grabando Digital Sin Señal 6.9\"", widthDp = 412, heightDp = 915, fontScale = 1.0f, showBackground = true)
@Composable
private fun GrabandoPreview_Digital_NoSignal_69() {
    BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
        GrabandoCockpitContent(
            recordingState = sampleRecordingState(0.0, GpsSignalStatus.NO_SIGNAL, false),
            speedometerStyle = SpeedometerStyle.DIGITAL,
            speedometerMaxKmh = 160,
            speedLimitKmh = 70,
            onMinimize = {},
            onTogglePause = {},
            onRequestFinish = {},
            mediaPreviewState = RiderMediaPreviewState(
                snapshot = MediaPlaybackSnapshot(isPlaying = false, hasActiveSession = false, listenerEnabled = false),
                favoriteBtName = "Intercom Casco"
            )
        )
    }
}

@Preview(name = "Grabando Arco 6.9\" 1.15x", widthDp = 412, heightDp = 915, fontScale = 1.15f, showBackground = true)
@Composable
private fun GrabandoPreview_Arco_69() {
    BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
        GrabandoCockpitContent(
            recordingState = sampleRecordingState(62.0, GpsSignalStatus.GOOD, true),
            speedometerStyle = SpeedometerStyle.ARCO,
            speedometerMaxKmh = 160,
            speedLimitKmh = 70,
            onMinimize = {},
            onTogglePause = {},
            onRequestFinish = {},
            mediaPreviewState = sampleMediaPreview(connected = true)
        )
    }
}

@Preview(name = "Grabando Aguja 6.1\" 1.0x", widthDp = 360, heightDp = 780, fontScale = 1.0f, showBackground = true)
@Composable
private fun GrabandoPreview_Aguja_61() {
    BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
        GrabandoCockpitContent(
            recordingState = sampleRecordingState(84.0, GpsSignalStatus.GOOD, true),
            speedometerStyle = SpeedometerStyle.AGUJA,
            speedometerMaxKmh = 160,
            speedLimitKmh = 70,
            onMinimize = {},
            onTogglePause = {},
            onRequestFinish = {},
            mediaPreviewState = sampleMediaPreview(connected = false)
        )
    }
}
