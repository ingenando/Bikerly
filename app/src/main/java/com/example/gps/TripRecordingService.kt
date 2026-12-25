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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.BikerlyDatabase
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
    val statusText: String = "Listo para grabar"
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
            val intent = Intent(context, TripRecordingService::class.java).apply {
                action = if (currentlyPaused) ACTION_RESUME else ACTION_PAUSE
            }
            context.startService(intent)
        }

        fun stopAndSave(context: Context) {
            val intent = Intent(context, TripRecordingService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun discard(context: Context) {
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
        createNotificationChannel()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> beginRecording()
            ACTION_PAUSE -> {
                isPaused = true
                TripRecordingStateHolder.update { it.copy(isPaused = true, statusText = "En pausa") }
                updateNotification()
            }
            ACTION_RESUME -> {
                isPaused = false
                TripRecordingStateHolder.update { it.copy(isPaused = false, statusText = "Grabando GPS") }
                updateNotification()
            }
            ACTION_STOP -> finishAndSave()
            ACTION_DISCARD -> discardRecording()
        }
        return START_NOT_STICKY
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun beginRecording() {
        AppLog.init(this); AppLog.log("gps", "grabación iniciada")
        if (isRecording) return
        if (!hasLocationPermission()) {
            stopSelf()
            return
        }

        isRecording = true
        isPaused = false
        startMillis = System.currentTimeMillis()
        collectedPoints.clear()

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
                    val elapsed = ((System.currentTimeMillis() - startMillis) / 1000L).coerceAtLeast(0L)
                    TripRecordingStateHolder.update { it.copy(elapsedSeconds = elapsed) }
                    if (elapsed % 5L == 0L) updateNotification()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        if (!hasLocationPermission()) return
        try {
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
                .setMinUpdateIntervalMillis(1000L)
                .setMinUpdateDistanceMeters(3f)
                .build()
            fusedClient?.requestLocationUpdates(request, fusedCallback, Looper.getMainLooper())
            usingFused = true
        } catch (_: Exception) {
            usingFused = false
            try {
                locationManager?.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    2000L,
                    3f,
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
        // Filter noisy low-accuracy fixes
        if (loc.hasAccuracy() && loc.accuracy > 35f) return

        var speedKmh = if (loc.hasSpeed()) (loc.speed * 3.6).coerceIn(0.0, 220.0) else 0.0
        val altM = if (loc.hasAltitude()) loc.altitude else null
        val pt = TripPoint(
            timestampMillis = loc.time.takeIf { it > 0L } ?: System.currentTimeMillis(),
            latitude = loc.latitude,
            longitude = loc.longitude,
            speedKmh = speedKmh,
            altitudeM = altM
        )

        synchronized(collectedPoints) {
            val last = collectedPoints.lastOrNull()
            if (last != null) {
                val movedKm = TripMetricsAnalyzer.haversineKm(last.latitude, last.longitude, pt.latitude, pt.longitude)
                val elapsedMs = pt.timestampMillis - last.timestampMillis
                if (movedKm < 0.008 && elapsedMs < 15_000L) return
                if (movedKm < 0.018) speedKmh = 0.0
            }
            collectedPoints.add(pt.copy(speedKmh = speedKmh))
            val snapshot = collectedPoints.toList()
            val analyzed = TripMetricsAnalyzer.analyze(snapshot)
            TripRecordingStateHolder.update { curr ->
                curr.copy(
                    distanceKm = analyzed.distanceKm,
                    movingSeconds = analyzed.movingTimeSeconds,
                    stoppedSeconds = analyzed.stoppedTimeSeconds,
                    avgSpeedKmh = analyzed.avgSpeedKmh,
                    maxSpeedKmh = analyzed.maxSpeedKmh,
                    stopCount = analyzed.stopCount,
                    currentSpeedKmh = speedKmh,
                    currentAltitudeM = altM,
                    pointCount = snapshot.size,
                    points = snapshot,
                    statusText = "Grabando GPS"
                )
            }
        }
    }

    private fun finishAndSave() {
        AppLog.log("gps", "grabación finalizada")
        if (!isRecording) {
            stopSelf()
            return
        }
        isRecording = false
        timerJob?.cancel()
        stopLocationUpdates()

        val finalPoints = synchronized(collectedPoints) { collectedPoints.toList() }
        if (finalPoints.size >= 2) {
            serviceScope.launch {
                val db = BikerlyDatabase.getInstance(applicationContext)
                val dao = db.bikerlyDao()
                val bike = dao.getBikeProfileOnce()
                val fuelLogs = dao.getFuelLogsOnce()
                val summary = BikerlyCalculator.computeFuelSummary(bike, fuelLogs, emptyList(), emptyList())
                val costPerKm = summary.costPerKmTotal ?: ((summary.lastPricePerLiter ?: 24.0) / 30.0)

                val trip = TripMetricsAnalyzer.toTripEntity(
                    points = finalPoints,
                    originOverride = PlaceNames.label(applicationContext, finalPoints.firstOrNull(), "Inicio del viaje"),
                    destinationOverride = PlaceNames.label(applicationContext, finalPoints.lastOrNull(), "Meta del viaje"),
                    estimatedCostPerKm = costPerKm,
                    purpose = "Trabajo",
                    notes = "Grabado con GPS en el dispositivo",
                    isImportedGpx = false
                )
                dao.insertTrip(trip)
                if (bike != null && trip.distanceKm > 0.05) {
                    dao.upsertBikeProfile(bike.copy(odometerKm = bike.odometerKm + trip.distanceKm))
                }
            }
        }

        TripRecordingStateHolder.reset()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun discardRecording() {
        isRecording = false
        timerJob?.cancel()
        stopLocationUpdates()
        collectedPoints.clear()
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
                description = "Muestra el estado mientras grabas un viaje en Bikerly."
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
            .setContentTitle("Bikerly · Viaje en curso")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .addAction(android.R.drawable.ic_media_pause, "Finalizar", stopPi)
            .build()
    }

    override fun onDestroy() {
        timerJob?.cancel()
        stopLocationUpdates()
        serviceScope.cancel()
        super.onDestroy()
    }
}
