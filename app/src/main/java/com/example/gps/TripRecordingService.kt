package com.example.gps

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.BikerlyDatabase
import com.example.data.PreferencesManager
import com.example.domain.BikerlyCalculator
import com.example.domain.Formatters
import com.example.logging.AppLog
import com.example.ui.theme.SpeedometerDefaults
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LiveRecordingState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val startTimeMillis: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val movingSeconds: Long = 0L,
    val stoppedSeconds: Long = 0L,
    val pausedSeconds: Long = 0L,
    val weakGpsSeconds: Long = 0L,
    val distanceKm: Double = 0.0,
    val rawDistanceKm: Double = 0.0,
    val currentSpeedKmh: Double = 0.0,
    val isSpeedReliable: Boolean = false,
    val gpsStatus: GpsSignalStatus = GpsSignalStatus.SEARCHING,
    val avgSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val stopCount: Int = 0,
    val currentAltitudeM: Double? = null,
    val pointCount: Int = 0,
    val points: List<TripPoint> = emptyList(),
    val statusText: String = GpsSignalStatus.SEARCHING.label,
    val startOdometerKm: Double? = null,
    val liveOdometerKm: Double? = null,
    val lastAccuracyM: Float? = null,
    val lastLocationAtMillis: Long = 0L,
    val pendingOdometerTripId: Long? = null,
    val pendingSuggestedOdometerKm: Double? = null,
    val pendingGpsDistanceKm: Double = 0.0,
    val pendingGpsReliable: Boolean = true,
    val isSavingTrip: Boolean = false,
    val inactivityPromptVisible: Boolean = false
) {
    /** Velocidad honesta para UI: `null` significa mostrar `"--"`, nunca 0 falso. */
    val displayedSpeedKmh: Double?
        get() = if (isSpeedReliable && gpsStatus.isReliable) currentSpeedKmh else null
}

object TripRecordingStateHolder {
    private val _state = MutableStateFlow(LiveRecordingState())
    val state: StateFlow<LiveRecordingState> = _state.asStateFlow()

    internal fun update(block: (LiveRecordingState) -> LiveRecordingState) {
        _state.update(block)
    }

    internal fun reset() {
        _state.value = LiveRecordingState()
    }

    fun clearPendingOdometer() {
        _state.update {
            it.copy(
                pendingOdometerTripId = null,
                pendingSuggestedOdometerKm = null,
                pendingGpsDistanceKm = 0.0,
                pendingGpsReliable = true
            )
        }
    }
}

class TripRecordingService : Service() {

    companion object {
        const val ACTION_START = "com.example.bikerly.ACTION_START_TRIP"
        const val ACTION_PAUSE = "com.example.bikerly.ACTION_PAUSE_TRIP"
        const val ACTION_RESUME = "com.example.bikerly.ACTION_RESUME_TRIP"
        const val ACTION_STOP = "com.example.bikerly.ACTION_STOP_TRIP"
        const val ACTION_DISCARD = "com.example.bikerly.ACTION_DISCARD_TRIP"
        const val ACTION_INACTIVITY_KEEP = "com.example.bikerly.ACTION_INACTIVITY_KEEP"
        const val ACTION_INACTIVITY_SNOOZE = "com.example.bikerly.ACTION_INACTIVITY_SNOOZE"

        private const val CHANNEL_ID = "bikerly_gps_recording"
        private const val INACTIVITY_CHANNEL_ID = "bikerly_gps_inactivity"
        private const val NOTIFICATION_ID = 2048
        private const val INACTIVITY_NOTIFICATION_ID = 2049

        fun start(context: Context) {
            val intent = Intent(context, TripRecordingService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun togglePause(context: Context, currentlyPaused: Boolean) {
            if (!TripRecordingStateHolder.state.value.isRecording) return
            val intent = Intent(context, TripRecordingService::class.java).apply {
                action = if (currentlyPaused) ACTION_RESUME else ACTION_PAUSE
            }
            context.startService(intent)
        }

        fun stopAndSave(context: Context) {
            if (!TripRecordingStateHolder.state.value.isRecording) return
            val intent = Intent(context, TripRecordingService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun discard(context: Context) {
            if (!TripRecordingStateHolder.state.value.isRecording) return
            val intent = Intent(context, TripRecordingService::class.java).apply {
                action = ACTION_DISCARD
            }
            context.startService(intent)
        }

        fun confirmKeepRecording(context: Context) {
            if (!TripRecordingStateHolder.state.value.isRecording) return
            val intent = Intent(context, TripRecordingService::class.java).apply {
                action = ACTION_INACTIVITY_KEEP
            }
            context.startService(intent)
        }

        fun snoozeInactivityAlert(context: Context) {
            if (!TripRecordingStateHolder.state.value.isRecording) return
            val intent = Intent(context, TripRecordingService::class.java).apply {
                action = ACTION_INACTIVITY_SNOOZE
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var timerJob: Job? = null
    private var fusedClient: FusedLocationProviderClient? = null
    private var locationManager: LocationManager? = null
    private var usingFused = false

    private val collectedPoints = mutableListOf<TripPoint>()
    private var gpsTracker: LiveGpsTracker = LiveGpsTracker()
    private var configuredMaxSpeedKmh: Int = SpeedometerDefaults.DEFAULT_MAX_SPEED_KMH
    private var startMillis: Long = 0L
    private var isPaused: Boolean = false
    private var isRecording: Boolean = false
    private var startOdometerKm: Double? = null
    private var lastUiPointsAtMillis: Long = 0L
    private var acceptedSinceLog: Int = 0
    private var rejectedSinceLog: Int = 0
    private var lastRejectReasonForLog: String = "ninguno"
    private var lastRawSpeedForLog: Double = 0.0
    private var lastGpsLogAtMillis: Long = 0L
    private var liveMovingSeconds: Long = 0L
    private var liveStoppedSeconds: Long = 0L
    private var livePausedSeconds: Long = 0L
    private var liveStopCount: Int = 0
    private var currentStopSeconds: Long = 0L
    private var inStopEpisode: Boolean = false
    private var wakeLock: PowerManager.WakeLock? = null
    private var activeBikeId: Int = 1
    private var lastCheckpointAtMillis: Long = 0L
    private var inactivityNotifPosted: Boolean = false

    private val fusedCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.locations.forEach { handleNewLocation(it) }
        }
    }

    private val fallbackListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleNewLocation(location)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)
        AppLog.log("servicio_gps", "onCreate")
        createNotificationChannels()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> beginRecording()
            ACTION_PAUSE -> {
                isPaused = true
                dismissInactivityNotification()
                AppLog.log("servicio_gps", "pausa")
                TripRecordingStateHolder.update {
                    it.copy(isPaused = true, statusText = "En pausa", inactivityPromptVisible = false)
                }
                updateNotification()
            }
            ACTION_RESUME -> {
                isPaused = false
                AppLog.log("servicio_gps", "reanudar")
                TripRecordingStateHolder.update {
                    it.copy(isPaused = false, statusText = gpsTracker.currentStatus.label)
                }
                updateNotification()
            }
            ACTION_INACTIVITY_KEEP -> {
                gpsTracker.dismissInactivityKeepRecording()
                dismissInactivityNotification()
                AppLog.log("servicio_gps", "guardia_inactividad accion=seguir")
                TripRecordingStateHolder.update { it.copy(inactivityPromptVisible = false) }
            }
            ACTION_INACTIVITY_SNOOZE -> {
                gpsTracker.snoozeInactivity(System.currentTimeMillis())
                dismissInactivityNotification()
                AppLog.log("servicio_gps", "guardia_inactividad accion=posponer_10m")
                TripRecordingStateHolder.update { it.copy(inactivityPromptVisible = false) }
            }
            ACTION_STOP -> finishAndSave()
            ACTION_DISCARD -> discardRecording()
        }
        if (intent == null && !isRecording) {
            TripCheckpointStore.read(this)?.let { cp ->
                beginRecording(resume = cp)
            }
        }
        return START_STICKY
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun isLocationEnabledNow(): Boolean {
        val lm = locationManager ?: return true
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

    private fun beginRecording(resume: TripCheckpointStore.Checkpoint? = null) {
        AppLog.init(this)
        AppLog.log("gps", "grabación iniciada")
        if (isRecording) return
        if (!hasLocationPermission()) {
            TripRecordingStateHolder.update {
                it.copy(
                    gpsStatus = GpsSignalStatus.NO_PERMISSION,
                    isSpeedReliable = false,
                    statusText = GpsSignalStatus.NO_PERMISSION.label
                )
            }
            stopSelf()
            return
        }

        val prefs = getSharedPreferences("copiloto_nx", MODE_PRIVATE)
        configuredMaxSpeedKmh = SpeedometerDefaults.sanitizeMaxSpeed(
            prefs.getInt("speedometer_max_kmh", SpeedometerDefaults.DEFAULT_MAX_SPEED_KMH)
        )
        gpsTracker = LiveGpsTracker(configuredMaxSpeedKmh = configuredMaxSpeedKmh)

        isRecording = true
        isPaused = false
        val now = System.currentTimeMillis()
        startMillis = resume?.startMillis ?: now
        collectedPoints.clear()
        resume?.points?.let { collectedPoints.addAll(it) }
        activeBikeId = resume?.bikeId ?: 1
        if (collectedPoints.isNotEmpty()) {
            gpsTracker.seedFromResumedPoints(collectedPoints, now)
        } else {
            gpsTracker.reset(now)
        }
        startOdometerKm = null
        lastUiPointsAtMillis = 0L
        acceptedSinceLog = 0
        rejectedSinceLog = 0
        lastRejectReasonForLog = "ninguno"
        lastRawSpeedForLog = 0.0
        lastGpsLogAtMillis = startMillis
        liveMovingSeconds = 0L
        liveStoppedSeconds = 0L
        livePausedSeconds = 0L
        liveStopCount = 0
        currentStopSeconds = 0L
        inStopEpisode = false
        inactivityNotifPosted = false
        AppLog.logEnvironment(this)

        serviceScope.launch {
            val bike = runCatching {
                val dao = BikerlyDatabase.getInstance(applicationContext).bikerlyDao()
                val activeId = PreferencesManager(applicationContext).activeBikeId.first()
                activeBikeId = resume?.bikeId ?: activeId
                dao.getBikeProfileById(activeBikeId) ?: dao.getBikeProfileOnce()
            }.getOrNull()
            startOdometerKm = bike?.odometerKm
            TripRecordingStateHolder.update {
                it.copy(startOdometerKm = startOdometerKm, liveOdometerKm = startOdometerKm)
            }
        }

        val initialStatus = if (isLocationEnabledNow()) GpsSignalStatus.SEARCHING else GpsSignalStatus.LOCATION_OFF
        val notif = buildNotification(initialStatus.label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notif)
        }

        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "CopilotoNX:GPS").apply {
                setReferenceCounted(false); acquire(6 * 60 * 60 * 1000L)
            }
        }
        TripRecordingStateHolder.update {
            LiveRecordingState(
                isRecording = true,
                isPaused = false,
                startTimeMillis = startMillis,
                distanceKm = gpsTracker.filteredDistanceKm,
                rawDistanceKm = gpsTracker.rawDistanceKm,
                currentSpeedKmh = 0.0,
                isSpeedReliable = false,
                gpsStatus = initialStatus,
                statusText = initialStatus.label
            )
        }

        startLocationUpdates()
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isRecording) {
                delay(1000L)
                val tickNow = System.currentTimeMillis()
                val elapsed = ((tickNow - startMillis) / 1000L).coerceAtLeast(0L)
                if (isPaused) {
                    livePausedSeconds++
                    TripRecordingStateHolder.update {
                        it.copy(
                            elapsedSeconds = elapsed,
                            pausedSeconds = livePausedSeconds,
                            statusText = "En pausa"
                        )
                    }
                    updateNotification()
                    continue
                }

                val status = gpsTracker.onTick(
                    nowMs = tickNow,
                    isPaused = false,
                    hasPermission = hasLocationPermission(),
                    isLocationEnabled = isLocationEnabledNow()
                )
                val reliableSpeed = gpsTracker.smoothedSpeedKmh

                if (gpsTracker.inactivityAlertTriggered && !inactivityNotifPosted) {
                    inactivityNotifPosted = true
                    postInactivityNotification()
                    AppLog.log("gps", "guardia_inactividad disparada detenidoSeg=${gpsTracker.goodStationaryStreakSec}")
                } else if (!gpsTracker.inactivityAlertTriggered && inactivityNotifPosted) {
                    dismissInactivityNotification()
                }

                if (tickNow - lastCheckpointAtMillis >= 15_000L) {
                    lastCheckpointAtMillis = tickNow
                    val snapshot = synchronized(collectedPoints) { collectedPoints.toList() }
                    if (snapshot.size >= 2) {
                        TripCheckpointStore.save(applicationContext, startMillis, activeBikeId, snapshot)
                    }
                }

                TripRecordingStateHolder.update {
                    it.copy(
                        elapsedSeconds = elapsed,
                        weakGpsSeconds = gpsTracker.totalNoReliableGpsMs / 1000L,
                        currentSpeedKmh = reliableSpeed ?: 0.0,
                        isSpeedReliable = reliableSpeed != null && status.isReliable,
                        gpsStatus = status,
                        statusText = status.label,
                        inactivityPromptVisible = gpsTracker.inactivityAlertTriggered
                    )
                }
                updateNotification()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        if (!hasLocationPermission()) return
        try {
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
                .setMinUpdateIntervalMillis(1000L)
                .setMaxUpdateDelayMillis(0L)
                .setMinUpdateDistanceMeters(0f)
                .setWaitForAccurateLocation(false)
                .build()
            fusedClient?.requestLocationUpdates(request, fusedCallback, Looper.getMainLooper())
            usingFused = true
            AppLog.log("servicio_gps", "actualizaciones 1s alta precisión iniciadas")
        } catch (e: Exception) {
            AppLog.warn("servicio_gps", "proveedor principal falló (${e.javaClass.simpleName}); usando respaldo")
            usingFused = false
            try {
                locationManager?.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    0f,
                    fallbackListener,
                    Looper.getMainLooper()
                )
            } catch (_: Exception) {
                // Keep service alive gracefully
            }
        }
    }

    private fun stopLocationUpdates() {
        try {
            if (usingFused) {
                fusedClient?.removeLocationUpdates(fusedCallback)
            } else {
                locationManager?.removeUpdates(fallbackListener)
            }
        } catch (_: Exception) {
            // Ignore cleanup error
        }
    }

    private fun handleNewLocation(loc: Location) {
        if (!isRecording || isPaused) return
        val now = System.currentTimeMillis()
        val accuracy = if (loc.hasAccuracy()) loc.accuracy else null
        val hasSensorSpeed = loc.hasSpeed()
        val rawSpeed = if (hasSensorSpeed) (loc.speed * 3.6).coerceIn(0.0, 260.0) else 0.0
        val altM = if (loc.hasAltitude()) loc.altitude else null
        val timestamp = loc.time.takeIf { it > 0L } ?: now
        val pt = TripPoint(
            timestampMillis = timestamp,
            latitude = loc.latitude,
            longitude = loc.longitude,
            speedKmh = rawSpeed,
            altitudeM = altM,
            accuracyM = accuracy
        )
        lastRawSpeedForLog = rawSpeed

        synchronized(collectedPoints) {
            val eval = gpsTracker.onFix(pt, nowMs = now, hasSensorSpeed = hasSensorSpeed)
            if (!eval.accepted) {
                rejectedSinceLog++
                lastRejectReasonForLog = eval.rejectReason ?: "descartado"
                AppLog.logThrottled(
                    "gps_rej_${lastRejectReasonForLog}",
                    15_000L,
                    "gps",
                    "punto rechazado motivo=$lastRejectReasonForLog estado=${eval.status.name} " +
                        "intervaloMs=${eval.intervalMs} precisionM=${accuracy?.let { "%.0f".format(it) } ?: "?"} " +
                        "velCrudaKmh=${"%.1f".format(eval.rawSpeedKmh)} velFiltradaKmh=--"
                )
                TripRecordingStateHolder.update { curr ->
                    curr.copy(
                        currentSpeedKmh = eval.reliableSpeedKmh ?: 0.0,
                        isSpeedReliable = eval.reliableSpeedKmh != null && eval.status.isReliable,
                        gpsStatus = eval.status,
                        statusText = eval.status.label,
                        rawDistanceKm = gpsTracker.rawDistanceKm,
                        lastAccuracyM = accuracy
                    )
                }
                return
            }

            // Punto confiable aceptado
            val dtSec = (eval.intervalMs / 1000L).coerceIn(0L, 10L)
            if (eval.isMoving) {
                liveMovingSeconds += dtSec
                currentStopSeconds = 0L
                inStopEpisode = false
            } else if (eval.isStationaryWithGoodGps) {
                liveStoppedSeconds += dtSec
                currentStopSeconds += dtSec
                if (!inStopEpisode && currentStopSeconds >= 10L) {
                    inStopEpisode = true
                    liveStopCount++
                }
            }

            // Solo guardamos puntos estacionarios si pasó tiempo suficiente (evita inflación sin perder tiempos)
            val prevSaved = collectedPoints.lastOrNull()
            val shouldStorePoint = prevSaved == null ||
                eval.isMoving ||
                eval.deltaDistanceKm > 0.0 ||
                eval.intervalMs >= 5_000L

            if (shouldStorePoint) {
                collectedPoints.add(
                    pt.copy(speedKmh = eval.reliableSpeedKmh ?: 0.0)
                )
            }
            acceptedSinceLog++

            val avgSpeed = if (liveMovingSeconds > 0 && gpsTracker.filteredDistanceKm > 0.0) {
                gpsTracker.filteredDistanceKm / (liveMovingSeconds / 3600.0)
            } else 0.0

            val publishPoints = now - lastUiPointsAtMillis >= 5_000L || collectedPoints.size <= 2
            if (publishPoints) lastUiPointsAtMillis = now
            val snapshot = if (publishPoints) collectedPoints.toList() else null

            TripRecordingStateHolder.update { curr ->
                curr.copy(
                    distanceKm = gpsTracker.filteredDistanceKm,
                    rawDistanceKm = gpsTracker.rawDistanceKm,
                    movingSeconds = liveMovingSeconds,
                    stoppedSeconds = liveStoppedSeconds,
                    weakGpsSeconds = gpsTracker.totalNoReliableGpsMs / 1000L,
                    avgSpeedKmh = avgSpeed,
                    maxSpeedKmh = gpsTracker.maxReliableSpeedKmh,
                    stopCount = liveStopCount,
                    currentSpeedKmh = eval.reliableSpeedKmh ?: 0.0,
                    isSpeedReliable = eval.reliableSpeedKmh != null && eval.status.isReliable,
                    gpsStatus = eval.status,
                    currentAltitudeM = altM ?: curr.currentAltitudeM,
                    pointCount = collectedPoints.size,
                    points = snapshot ?: curr.points,
                    statusText = eval.status.label,
                    startOdometerKm = startOdometerKm ?: curr.startOdometerKm,
                    liveOdometerKm = (startOdometerKm ?: curr.startOdometerKm)?.plus(gpsTracker.filteredDistanceKm),
                    lastAccuracyM = accuracy,
                    lastLocationAtMillis = now
                )
            }

            // Diagnóstico estructurado SIN coordenadas exactas (cero lat/lng)
            if (now - lastGpsLogAtMillis >= 15_000L) {
                val filteredSpdLabel = eval.reliableSpeedKmh?.let { "%.1f".format(it) } ?: "--"
                AppLog.log(
                    "gps",
                    "resumen estado=${eval.status.name} aceptados=$acceptedSinceLog rechazados=$rejectedSinceLog " +
                        "ultimoMotivo=$lastRejectReasonForLog intervaloMs=${eval.intervalMs} " +
                        "precisionM=${accuracy?.let { "%.0f".format(it) } ?: "?"} " +
                        "velCrudaKmh=${"%.1f".format(lastRawSpeedForLog)} velFiltradaKmh=$filteredSpdLabel " +
                        "distCrudaKm=${"%.2f".format(gpsTracker.rawDistanceKm)} " +
                        "distFiltradaKm=${"%.2f".format(gpsTracker.filteredDistanceKm)} " +
                        "puntos=${collectedPoints.size}"
                )
                acceptedSinceLog = 0
                rejectedSinceLog = 0
                lastRejectReasonForLog = "ninguno"
                lastGpsLogAtMillis = now
            }
        }
    }

    private fun finishAndSave() {
        AppLog.log("servicio_gps", "finalizar y guardar")
        if (!isRecording) {
            stopSelf()
            return
        }
        isRecording = false
        timerJob?.cancel()
        stopLocationUpdates()
        dismissInactivityNotification()

        val finalPoints = synchronized(collectedPoints) { collectedPoints.toList() }
        val finishedAt = System.currentTimeMillis()
        val startedAt = if (startMillis > 0L) startMillis else finishedAt
        val liveDistanceAtFinish = gpsTracker.filteredDistanceKm
        val rawDistanceAtFinish = gpsTracker.rawDistanceKm
        val pausedAtFinish = livePausedSeconds
        val maxSpeedConfigAtFinish = configuredMaxSpeedKmh

        TripRecordingStateHolder.update {
            LiveRecordingState(statusText = "Guardando viaje… calculando ruta y distancia", isSavingTrip = true)
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = BikerlyDatabase.getInstance(applicationContext)
                val dao = db.bikerlyDao()
                val bike = dao.getBikeProfileById(activeBikeId) ?: dao.getBikeProfileOnce()
                val fuelLogs = dao.getFuelLogsOnce()
                val summary = BikerlyCalculator.computeFuelSummary(bike, fuelLogs, emptyList(), emptyList())
                val costPerKm = summary.costPerKmTotal ?: ((summary.lastPricePerLiter ?: 24.0) / 30.0)

                val origin = runCatching {
                    PlaceNames.label(applicationContext, finalPoints.firstOrNull(), "Inicio del viaje")
                }.getOrDefault("Inicio del viaje")
                val destination = runCatching {
                    PlaceNames.label(applicationContext, finalPoints.lastOrNull(), "Meta del viaje")
                }.getOrDefault("Meta del viaje")

                val elapsedSeconds = ((finishedAt - startedAt) / 1000L).coerceAtLeast(0L)
                val metrics = TripMetricsAnalyzer.analyze(
                    rawPoints = finalPoints,
                    configuredMaxSpeedKmh = maxSpeedConfigAtFinish,
                    totalElapsedOverrideSeconds = elapsedSeconds,
                    pausedSecondsOverride = pausedAtFinish
                )
                val analyzed = TripMetricsAnalyzer.toTripEntity(
                    points = finalPoints,
                    originOverride = origin,
                    destinationOverride = destination,
                    estimatedCostPerKm = costPerKm,
                    purpose = "Trabajo",
                    notes = when {
                        finalPoints.size < 2 -> "Viaje corto guardado sin suficientes puntos GPS"
                        !metrics.gpsReliable -> "Grabado con GPS (señal débil o intermitente en parte del trayecto)"
                        else -> "Grabado con GPS en el dispositivo"
                    },
                    isImportedGpx = false,
                    configuredMaxSpeedKmh = maxSpeedConfigAtFinish,
                    totalElapsedOverrideSeconds = elapsedSeconds,
                    pausedSecondsOverride = pausedAtFinish
                )

                // Usar siempre la distancia analizada/filtrada (nunca inflar con saltos rechazados)
                val finalDistanceKm = analyzed.distanceKm
                AppLog.log(
                    "gps",
                    "cierre gpsConfiable=${metrics.gpsReliable} " +
                        "distVivoKm=${"%.2f".format(liveDistanceAtFinish)} " +
                        "distFiltradaKm=${"%.2f".format(finalDistanceKm)} " +
                        "distCrudaKm=${"%.2f".format(maxOf(metrics.rawDistanceKm, rawDistanceAtFinish))} " +
                        "descartadaKm=${"%.2f".format(metrics.discardedDistanceKm)} " +
                        "tTotal=${metrics.totalTimeSeconds} tMov=${metrics.movingTimeSeconds} " +
                        "tDet=${metrics.stoppedTimeSeconds} tPausa=${metrics.pausedTimeSeconds} " +
                        "tSinGps=${metrics.noReliableGpsSeconds} " +
                        "motivos=${metrics.discardReasons.entries.joinToString(",") { "${it.key}:${it.value}" }.ifBlank { "ninguno" }} " +
                        "puntos=${finalPoints.size}"
                )
                val trip = analyzed.copy(
                    dateMillis = startedAt,
                    startTimeMillis = if (analyzed.startTimeMillis > 0L) analyzed.startTimeMillis else startedAt,
                    endTimeMillis = if (analyzed.endTimeMillis > 0L) analyzed.endTimeMillis else finishedAt,
                    totalTimeSeconds = metrics.totalTimeSeconds,
                    movingTimeSeconds = metrics.movingTimeSeconds,
                    stoppedTimeSeconds = metrics.stoppedTimeSeconds,
                    avgSpeedKmh = metrics.avgSpeedKmh,
                    maxSpeedKmh = metrics.maxSpeedKmh,
                    distanceKm = finalDistanceKm,
                    estimatedCost = finalDistanceKm * costPerKm,
                    hasGpsData = finalPoints.isNotEmpty(),
                    bikeId = activeBikeId
                )
                val tripId = dao.insertTrip(trip)
                TripCheckpointStore.clear(applicationContext)
                check(tripId > 0L) { "insertTrip devolvió id inválido" }

                val suggestedOdometer = bike?.let { it.odometerKm + trip.distanceKm }
                if (bike != null && suggestedOdometer != null && metrics.gpsReliable && trip.distanceKm > 0.05) {
                    dao.upsertBikeProfile(bike.copy(odometerKm = suggestedOdometer))
                }
                AppLog.log(
                    "servicio_gps",
                    "viaje guardado id=$tripId distanciaKm=${"%.2f".format(trip.distanceKm)} puntos=${finalPoints.size}"
                )
                TripRecordingStateHolder.update {
                    LiveRecordingState(
                        pendingOdometerTripId = if (suggestedOdometer != null) tripId else null,
                        pendingSuggestedOdometerKm = suggestedOdometer,
                        pendingGpsDistanceKm = trip.distanceKm,
                        pendingGpsReliable = metrics.gpsReliable,
                        statusText = "Viaje guardado"
                    )
                }
            } catch (e: Exception) {
                AppLog.warn(
                    "servicio_gps",
                    "error guardando viaje tipo=${e.javaClass.simpleName} puntos=${finalPoints.size}"
                )
                TripRecordingStateHolder.update {
                    LiveRecordingState(statusText = "No se pudo guardar el viaje. Revisa el registro.")
                }
            }
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun discardRecording() {
        AppLog.warn("servicio_gps", "viaje descartado por el usuario")
        isRecording = false
        timerJob?.cancel()
        stopLocationUpdates()
        dismissInactivityNotification()
        collectedPoints.clear()
        TripCheckpointStore.clear(applicationContext)
        TripRecordingStateHolder.reset()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Grabación de viajes GPS",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Muestra el estado y avance mientras grabas un viaje."
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)

            val inactivityChannel = NotificationChannel(
                INACTIVITY_CHANNEL_ID,
                "Recordatorio de ruta inactiva",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisa si llevas mucho tiempo detenido con GPS activo para preguntar si sigues en ruta."
            }
            nm.createNotificationChannel(inactivityChannel)
        }
    }

    private fun updateNotification() {
        val st = TripRecordingStateHolder.state.value
        val dist = Formatters.kmPrecise(st.distanceKm)
        val dur = Formatters.durationShort(st.elapsedSeconds)
        val text = when {
            st.isPaused -> "En pausa · $dist"
            st.gpsStatus != GpsSignalStatus.GOOD -> "${st.gpsStatus.label} · $dur · $dist"
            else -> "$dur · $dist"
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm?.notify(NOTIFICATION_ID, buildNotification(text))
    }

    private fun buildNotification(contentText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(SpeedOverlayService.EXTRA_OPEN_RECORDING, true)
        }
        val openPi = PendingIntent.getActivity(
            this,
            10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, TripRecordingService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            11,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Viaje en curso")
            .setContentText(contentText)
            .setSmallIcon(com.example.R.drawable.ic_stat_viaje_gps)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .addAction(android.R.drawable.ic_media_pause, "Finalizar", stopPi)
            .build()
    }

    private fun postInactivityNotification() {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(SpeedOverlayService.EXTRA_OPEN_RECORDING, true)
        }
        val openPi = PendingIntent.getActivity(
            this,
            20,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val savePi = PendingIntent.getService(
            this,
            21,
            Intent(this, TripRecordingService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val keepPi = PendingIntent.getService(
            this,
            22,
            Intent(this, TripRecordingService::class.java).apply { action = ACTION_INACTIVITY_KEEP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snoozePi = PendingIntent.getService(
            this,
            23,
            Intent(this, TripRecordingService::class.java).apply { action = ACTION_INACTIVITY_SNOOZE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, INACTIVITY_CHANNEL_ID)
            .setContentTitle("¿Sigues en ruta?")
            .setContentText("Llevas varios minutos detenido con buen GPS. No borraremos tu viaje.")
            .setSmallIcon(com.example.R.drawable.ic_stat_viaje_gps)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .addAction(0, "Guardar y terminar", savePi)
            .addAction(0, "Seguir grabando", keepPi)
            .addAction(0, "Recordarme en 10 min", snoozePi)
            .build()
        val nm = getSystemService(NotificationManager::class.java)
        nm?.notify(INACTIVITY_NOTIFICATION_ID, notif)
    }

    private fun dismissInactivityNotification() {
        inactivityNotifPosted = false
        val nm = getSystemService(NotificationManager::class.java)
        nm?.cancel(INACTIVITY_NOTIFICATION_ID)
    }

    override fun onDestroy() {
        AppLog.log("servicio_gps", "onDestroy grabando=$isRecording")
        dismissInactivityNotification()
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        timerJob?.cancel()
        stopLocationUpdates()
        serviceScope.cancel()
        super.onDestroy()
    }
}
