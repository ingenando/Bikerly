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
import kotlinx.coroutines.flow.first
import com.example.domain.BikerlyCalculator
import com.example.domain.Formatters
import com.example.logging.AppLog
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LiveRecordingState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val startTimeMillis: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val movingSeconds: Long = 0L,
    val stoppedSeconds: Long = 0L,
    val distanceKm: Double = 0.0,
    val currentSpeedKmh: Double = 0.0,
    val avgSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val stopCount: Int = 0,
    val currentAltitudeM: Double? = null,
    val pointCount: Int = 0,
    val points: List<TripPoint> = emptyList(),
    val statusText: String = "Listo para grabar",
    val startOdometerKm: Double? = null,
    val liveOdometerKm: Double? = null,
    val lastAccuracyM: Float? = null,
    val lastLocationAtMillis: Long = 0L,
    val pendingOdometerTripId: Long? = null,
    val pendingSuggestedOdometerKm: Double? = null,
    val pendingGpsDistanceKm: Double = 0.0,
    val isSavingTrip: Boolean = false
)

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
            it.copy(pendingOdometerTripId = null, pendingSuggestedOdometerKm = null, pendingGpsDistanceKm = 0.0)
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

        private const val CHANNEL_ID = "bikerly_gps_recording"
        private const val NOTIFICATION_ID = 2048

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
            // Idempotent: after the first Finalizar tap the UI state is no
            // longer recording, so repeated taps must not recreate a dead
            // service just to receive ACTION_STOP again.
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
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var timerJob: Job? = null
    private var fusedClient: FusedLocationProviderClient? = null
    private var locationManager: LocationManager? = null
    private var usingFused = false

    private val collectedPoints = mutableListOf<TripPoint>()
    private var startMillis: Long = 0L
    private var isPaused: Boolean = false
    private var isRecording: Boolean = false
    private var startOdometerKm: Double? = null
    private var smoothedSpeedKmh: Double = 0.0
    private var lastAcceptedAtMillis: Long = 0L
    private var lastUiPointsAtMillis: Long = 0L
    private var acceptedSinceLog: Int = 0
    private var rejectedSinceLog: Int = 0
    private var lastGpsLogAtMillis: Long = 0L
    // Incremental metrics: analyzing every point on every fix was O(n^2)
    // and forced the whole UI/map to recompose each second.
    private var liveDistanceKm: Double = 0.0
    private var liveMovingSeconds: Long = 0L
    private var liveStoppedSeconds: Long = 0L
    private var liveMaxSpeedKmh: Double = 0.0
    private var liveStopCount: Int = 0
    private var currentStopSeconds: Long = 0L
    private var inStopEpisode: Boolean = false
    private var wakeLock: PowerManager.WakeLock? = null
    private var activeBikeId: Int = 1
    private var lastCheckpointAtMillis: Long = 0L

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
        createNotificationChannel()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> beginRecording()
            ACTION_PAUSE -> {
                isPaused = true
                AppLog.log("servicio_gps", "pausa")
                TripRecordingStateHolder.update { it.copy(isPaused = true, statusText = "En pausa") }
                updateNotification()
            }
            ACTION_RESUME -> {
                isPaused = false
                AppLog.log("servicio_gps", "reanudar")
                TripRecordingStateHolder.update { it.copy(isPaused = false, statusText = "Grabando GPS") }
                updateNotification()
            }
            ACTION_STOP -> finishAndSave()
            ACTION_DISCARD -> discardRecording()
        }
        if (intent == null && !isRecording) {
            // Android recreó el servicio tras matar el proceso: reanuda desde checkpoint.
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

    private fun beginRecording(resume: TripCheckpointStore.Checkpoint? = null) {
        AppLog.init(this); AppLog.log("gps", "grabación iniciada")
        if (isRecording) return
        if (!hasLocationPermission()) {
            stopSelf()
            return
        }

        isRecording = true
        isPaused = false
        startMillis = resume?.startMillis ?: System.currentTimeMillis()
        collectedPoints.clear(); resume?.points?.let { collectedPoints.addAll(it) }
        activeBikeId = resume?.bikeId ?: 1
        liveDistanceKm = if (collectedPoints.size > 1) TripMetricsAnalyzer.analyze(collectedPoints).distanceKm else 0.0
        startOdometerKm = null
        smoothedSpeedKmh = 0.0
        lastAcceptedAtMillis = 0L
        lastUiPointsAtMillis = 0L
        acceptedSinceLog = 0
        rejectedSinceLog = 0
        lastGpsLogAtMillis = startMillis
        liveMovingSeconds = 0L
        liveStoppedSeconds = 0L
        liveMaxSpeedKmh = 0.0
        liveStopCount = 0
        currentStopSeconds = 0L
        inStopEpisode = false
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

        val notif = buildNotification("Buscando señal GPS…")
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
                statusText = "Buscando señal GPS…"
            )
        }

        startLocationUpdates()
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isRecording) {
                delay(1000L)
                if (!isPaused) {
                    val now = System.currentTimeMillis()
                    val elapsed = ((now - startMillis) / 1000L).coerceAtLeast(0L)
                    // Hold speed briefly through a missed fix, then decay
                    // gradually. Never snap 60 -> 0 on one rejected point.
                    val sinceFixMs = if (lastAcceptedAtMillis == 0L) Long.MAX_VALUE else now - lastAcceptedAtMillis
                    if (sinceFixMs > 3_500L && smoothedSpeedKmh > 0.0) {
                        // Velocidad vieja no es velocidad real: caduca en ~8 s.
                        smoothedSpeedKmh *= if (sinceFixMs > 8_000L) 0.35 else 0.62
                        if (smoothedSpeedKmh < 1.0 || sinceFixMs > 14_000L) smoothedSpeedKmh = 0.0
                    }
                    if (now - lastCheckpointAtMillis >= 15_000L) {
                        lastCheckpointAtMillis = now
                        val snapshot = synchronized(collectedPoints) { collectedPoints.toList() }
                        if (snapshot.size >= 2) TripCheckpointStore.save(applicationContext, startMillis, activeBikeId, snapshot)
                    }
                    TripRecordingStateHolder.update {
                        it.copy(
                            elapsedSeconds = elapsed,
                            currentSpeedKmh = smoothedSpeedKmh,
                            statusText = when {
                                lastAcceptedAtMillis == 0L -> "Buscando señal GPS…"
                                sinceFixMs > 9_000L -> "Grabando · esperando GPS"
                                else -> "Grabando GPS"
                            }
                        )
                    }
                    updateNotification() // cada segundo, igual que el contador en pantalla
                }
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
            AppLog.log("servicio_gps", "actualizaciones FusedLocation 1s alta precisión")
        } catch (e: Exception) {
            AppLog.warn("servicio_gps", "FusedLocation falló (${e.javaClass.simpleName}); usando GPS_PROVIDER")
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
        val accuracy = if (loc.hasAccuracy()) loc.accuracy else null
        // Only reject truly unusable fixes. The old 35 m cutoff plus the
        // 18 m drift rule threw away valid riding points.
        if (accuracy != null && accuracy > 80f) {
            rejectedSinceLog++
            AppLog.logThrottled(
                "gps_precision", 20_000L, "gps",
                "punto rechazado motivo=precision precisionM=${"%.0f".format(accuracy)}",
                AppLog.Level.WARN
            )
            return
        }
        val sensorSpeed = if (loc.hasSpeed()) (loc.speed * 3.6).coerceIn(0.0, 220.0) else 0.0
        val altM = if (loc.hasAltitude()) loc.altitude else null
        val timestamp = loc.time.takeIf { it > 0L } ?: System.currentTimeMillis()
        val pt = TripPoint(
            timestampMillis = timestamp,
            latitude = loc.latitude,
            longitude = loc.longitude,
            speedKmh = sensorSpeed,
            altitudeM = altM,
            accuracyM = accuracy
        )

        // Velocímetro: loc.speed directo con suavizado ligero. Si la lectura
        // no trae velocidad o es imprecisa, se conserva la anterior; nunca se
        // promedia con 0. La distancia/estadísticas siguen usando segmentos.
        if (loc.hasSpeed() && accuracy != null && accuracy <= 30f) {
            smoothedSpeedKmh = when {
                sensorSpeed < 2.0 -> 0.0
                smoothedSpeedKmh == 0.0 -> sensorSpeed
                else -> smoothedSpeedKmh * 0.3 + sensorSpeed * 0.7
            }
            lastAcceptedAtMillis = System.currentTimeMillis()
            TripRecordingStateHolder.update { it.copy(currentSpeedKmh = smoothedSpeedKmh, lastAccuracyM = accuracy, lastLocationAtMillis = lastAcceptedAtMillis) }
        }

        synchronized(collectedPoints) {
            val last = collectedPoints.lastOrNull()
            var segmentSpeed = sensorSpeed
            var intervalMs = 0L
            if (last != null) {
                intervalMs = pt.timestampMillis - last.timestampMillis
                if (intervalMs in 1..350L) {
                    rejectedSinceLog++
                    return
                }
                val segment = TripMetricsAnalyzer.analyzeSegment(last, pt)
                if (!segment.isCredible) {
                    rejectedSinceLog++
                    AppLog.logThrottled(
                        "gps_${segment.reason}", 20_000L, "gps",
                        "punto rechazado motivo=${segment.reason} intervaloMs=$intervalMs " +
                            "precisionM=${accuracy?.let { "%.0f".format(it) } ?: "?"} " +
                            "velDerivadaKmh=${"%.1f".format(segment.derivedSpeedKmh)}",
                        AppLog.Level.WARN
                    )
                    return
                }
                val dtSec = (intervalMs / 1000L).coerceAtLeast(0L)
                liveDistanceKm += segment.distanceKm
                if (segment.isMoving) {
                    liveMovingSeconds += dtSec
                    currentStopSeconds = 0L
                    inStopEpisode = false
                } else {
                    liveStoppedSeconds += dtSec
                    currentStopSeconds += dtSec
                    if (!inStopEpisode && currentStopSeconds >= 10L) {
                        inStopEpisode = true
                        liveStopCount++
                    }
                }
                segmentSpeed = segment.speedKmh
                if (segmentSpeed > liveMaxSpeedKmh) liveMaxSpeedKmh = segmentSpeed
                // Stationary duplicate: keep the anchor point so drift does
                // not accumulate, but still refresh live speed/accuracy.
                val movedKm = TripMetricsAnalyzer.haversineKm(
                    last.latitude, last.longitude, pt.latitude, pt.longitude
                )
                if (!segment.isMoving && movedKm < 0.004 && intervalMs < 8_000L) {
                    // Este punto no se guarda; tampoco debe sumar distancia en
                    // vivo o el resumen y el viaje guardado divergen.
                    liveDistanceKm = (liveDistanceKm - segment.distanceKm).coerceAtLeast(0.0)
                    if (sensorSpeed < 2.0) smoothedSpeedKmh = 0.0
                    lastAcceptedAtMillis = System.currentTimeMillis()
                    TripRecordingStateHolder.update {
                        it.copy(
                            currentSpeedKmh = smoothedSpeedKmh,
                            lastAccuracyM = accuracy,
                            lastLocationAtMillis = lastAcceptedAtMillis,
                            statusText = "Grabando GPS"
                        )
                    }
                    return
                }
            }

            collectedPoints.add(pt)
            acceptedSinceLog++
            lastAcceptedAtMillis = System.currentTimeMillis()

            // Live speed smoothing: fast attack, gentle release, no instant 0.
            if (smoothedSpeedKmh < 0.8 && segmentSpeed < 0.8) smoothedSpeedKmh = 0.0

            val avgSpeed = if (liveMovingSeconds > 0) {
                liveDistanceKm / (liveMovingSeconds / 3600.0)
            } else 0.0
            // Publish the point list at most every 5 s. Metrics/speed update
            // every fix, but MapView is not recreated/recomposed per point.
            val publishPoints = lastAcceptedAtMillis - lastUiPointsAtMillis >= 5_000L ||
                collectedPoints.size <= 2
            if (publishPoints) lastUiPointsAtMillis = lastAcceptedAtMillis
            val snapshot = if (publishPoints) collectedPoints.toList() else null
            TripRecordingStateHolder.update { curr ->
                curr.copy(
                    distanceKm = liveDistanceKm,
                    movingSeconds = liveMovingSeconds,
                    stoppedSeconds = liveStoppedSeconds,
                    avgSpeedKmh = avgSpeed,
                    maxSpeedKmh = liveMaxSpeedKmh,
                    stopCount = liveStopCount,
                    currentSpeedKmh = smoothedSpeedKmh,
                    currentAltitudeM = altM ?: curr.currentAltitudeM,
                    pointCount = collectedPoints.size,
                    points = snapshot ?: curr.points,
                    statusText = "Grabando GPS",
                    startOdometerKm = startOdometerKm ?: curr.startOdometerKm,
                    liveOdometerKm = (startOdometerKm ?: curr.startOdometerKm)?.plus(liveDistanceKm),
                    lastAccuracyM = accuracy,
                    lastLocationAtMillis = lastAcceptedAtMillis
                )
            }

            if (lastAcceptedAtMillis - lastGpsLogAtMillis >= 15_000L) {
                AppLog.log(
                    "gps",
                    "resumen aceptados=$acceptedSinceLog rechazados=$rejectedSinceLog " +
                        "intervaloMs=$intervalMs precisionM=${accuracy?.let { "%.0f".format(it) } ?: "?"} " +
                        "velKmh=${"%.1f".format(smoothedSpeedKmh)} distanciaKm=${"%.2f".format(liveDistanceKm)} " +
                        "puntos=${collectedPoints.size}" + if (getSharedPreferences("copiloto_nx", MODE_PRIVATE).getBoolean("diagnostic_detailed", false)) " lat=${"%.5f".format(pt.latitude)} lon=${"%.5f".format(pt.longitude)}" else ""
                )
                acceptedSinceLog = 0
                rejectedSinceLog = 0
                lastGpsLogAtMillis = lastAcceptedAtMillis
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

        val finalPoints = synchronized(collectedPoints) { collectedPoints.toList() }
        val finishedAt = System.currentTimeMillis()
        val startedAt = if (startMillis > 0L) startMillis else finishedAt
        val liveDistanceAtFinish = liveDistanceKm
        // Publish the end of recording synchronously so the UI leaves the
        // recording panel on the first Finalizar tap.
        TripRecordingStateHolder.update {
            LiveRecordingState(statusText = "Guardando viaje… calculando ruta y distancia", isSavingTrip = true)
        }
        // Always persist a user-finished trip, even a short/stationary test
        // with fewer than two GPS points. The old >=2-points gate silently
        // discarded those trips, so they never appeared in history.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = BikerlyDatabase.getInstance(applicationContext)
                val dao = db.bikerlyDao()
                val bike = dao.getBikeProfileById(activeBikeId) ?: dao.getBikeProfileOnce()
                val fuelLogs = dao.getFuelLogsOnce()
                val summary = BikerlyCalculator.computeFuelSummary(bike, fuelLogs, emptyList(), emptyList())
                val costPerKm = summary.costPerKmTotal ?: ((summary.lastPricePerLiter ?: 24.0) / 30.0)

                // Insert first with plain labels; geocoding must never be able
                // to lose the trip. Labels are best-effort before insert only
                // when points exist, and failures fall back to generic text.
                val origin = runCatching {
                    PlaceNames.label(applicationContext, finalPoints.firstOrNull(), "Inicio del viaje")
                }.getOrDefault("Inicio del viaje")
                val destination = runCatching {
                    PlaceNames.label(applicationContext, finalPoints.lastOrNull(), "Meta del viaje")
                }.getOrDefault("Meta del viaje")
                val analyzed = TripMetricsAnalyzer.toTripEntity(
                    points = finalPoints,
                    originOverride = origin,
                    destinationOverride = destination,
                    estimatedCostPerKm = costPerKm,
                    purpose = "Trabajo",
                    notes = if (finalPoints.size >= 2) {
                        "Grabado con GPS en el dispositivo"
                    } else {
                        "Viaje corto guardado sin suficientes puntos GPS"
                    },
                    isImportedGpx = false
                )
                val elapsedSeconds = ((finishedAt - startedAt) / 1000L).coerceAtLeast(0L)
                val metrics = TripMetricsAnalyzer.analyze(finalPoints)
                val finalDistanceKm = maxOf(analyzed.distanceKm, liveDistanceAtFinish)
                AppLog.log(
                    "gps",
                    "cierre distanciaVivoKm=${"%.2f".format(liveDistanceAtFinish)} " +
                        "distanciaAnalizadaKm=${"%.2f".format(metrics.distanceKm)} " +
                        "distanciaCrudaKm=${"%.2f".format(metrics.rawDistanceKm)} " +
                        "descartadaKm=${"%.2f".format(metrics.discardedDistanceKm)} " +
                        "motivos=${metrics.discardReasons.entries.joinToString(",") { "${it.key}:${it.value}" }.ifBlank { "ninguno" }} " +
                        "puntos=${finalPoints.size}"
                )
                val trip = analyzed.copy(
                    dateMillis = startedAt,
                    startTimeMillis = if (analyzed.startTimeMillis > 0L) analyzed.startTimeMillis else startedAt,
                    endTimeMillis = if (analyzed.endTimeMillis > 0L) analyzed.endTimeMillis else finishedAt,
                    totalTimeSeconds = if (analyzed.totalTimeSeconds > 0L) analyzed.totalTimeSeconds else elapsedSeconds,
                    distanceKm = finalDistanceKm,
                    estimatedCost = finalDistanceKm * costPerKm,
                    hasGpsData = finalPoints.isNotEmpty(),
                    bikeId = activeBikeId
                )
                val tripId = dao.insertTrip(trip)
                TripCheckpointStore.clear(applicationContext)
                check(tripId > 0L) { "insertTrip devolvió id inválido" }
                val suggestedOdometer = bike?.let { it.odometerKm + trip.distanceKm }
                if (bike != null && suggestedOdometer != null && trip.distanceKm > 0.05) {
                    dao.upsertBikeProfile(bike.copy(odometerKm = suggestedOdometer))
                }
                AppLog.log(
                    "servicio_gps",
                    "viaje guardado id=$tripId distanciaKm=${"%.2f".format(trip.distanceKm)} puntos=${finalPoints.size}"
                )
                // Room Flow refreshes history automatically. Publish the
                // odometer confirmation even for zero-distance trips so the
                // rider sees that the trip was saved.
                TripRecordingStateHolder.update {
                    LiveRecordingState(
                        pendingOdometerTripId = if (suggestedOdometer != null) tripId else null,
                        pendingSuggestedOdometerKm = suggestedOdometer,
                        pendingGpsDistanceKm = trip.distanceKm,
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
        collectedPoints.clear()
        TripCheckpointStore.clear(applicationContext)
        TripRecordingStateHolder.reset()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Grabación de viajes GPS",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Muestra el estado mientras grabas un viaje."
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun updateNotification() {
        val st = TripRecordingStateHolder.state.value
        val text = if (st.isPaused) {
            "En pausa · ${Formatters.km(st.distanceKm)}"
        } else {
            "${Formatters.durationShort(st.elapsedSeconds)} · ${Formatters.km(st.distanceKm)}"
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm?.notify(NOTIFICATION_ID, buildNotification(text))
    }

    private fun buildNotification(contentText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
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

    override fun onDestroy() {
        AppLog.log("servicio_gps", "onDestroy grabando=$isRecording")
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        timerJob?.cancel()
        stopLocationUpdates()
        serviceScope.cancel()
        super.onDestroy()
    }
}
