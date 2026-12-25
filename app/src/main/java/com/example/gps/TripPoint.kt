package com.example.gps

import com.example.data.TripEntity
import com.example.domain.Formatters
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class TripPoint(
    val timestampMillis: Long,
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Double,
    val altitudeM: Double? = null
)

data class AnalyzedTripMetrics(
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val distanceKm: Double,
    val totalTimeSeconds: Long,
    val movingTimeSeconds: Long,
    val stoppedTimeSeconds: Long,
    val stopCount: Int,
    val avgSpeedKmh: Double,
    val maxSpeedKmh: Double,
    val urbanDistanceKm: Double,
    val urbanTimeSeconds: Long,
    val highwayDistanceKm: Double,
    val highwayTimeSeconds: Long,
    val expresswayDistanceKm: Double,
    val expresswayTimeSeconds: Long,
    val minAltitudeM: Double?,
    val maxAltitudeM: Double?,
    val originLabel: String,
    val destinationLabel: String
)

object TripMetricsAnalyzer {
    private const val EARTH_RADIUS_KM = 6371.0
    private const val STOP_SPEED_THRESHOLD_KMH = 3.5
    private const val STOP_MIN_DURATION_SEC = 10L
    private const val URBAN_MAX_KMH = 50.0
    private const val HIGHWAY_MAX_KMH = 90.0

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    fun formatCoordLabel(lat: Double, lon: Double): String {
        val ns = if (lat >= 0) "N" else "S"
        val ew = if (lon >= 0) "E" else "O"
        return String.format(Locale.US, "%.4f°%s, %.4f°%s", kotlin.math.abs(lat), ns, kotlin.math.abs(lon), ew)
    }

    fun analyze(rawPoints: List<TripPoint>): AnalyzedTripMetrics {
        if (rawPoints.isEmpty()) {
            val now = System.currentTimeMillis()
            return AnalyzedTripMetrics(
                startTimeMillis = now,
                endTimeMillis = now,
                distanceKm = 0.0,
                totalTimeSeconds = 0L,
                movingTimeSeconds = 0L,
                stoppedTimeSeconds = 0L,
                stopCount = 0,
                avgSpeedKmh = 0.0,
                maxSpeedKmh = 0.0,
                urbanDistanceKm = 0.0,
                urbanTimeSeconds = 0L,
                highwayDistanceKm = 0.0,
                highwayTimeSeconds = 0L,
                expresswayDistanceKm = 0.0,
                expresswayTimeSeconds = 0L,
                minAltitudeM = null,
                maxAltitudeM = null,
                originLabel = "Inicio",
                destinationLabel = "Destino"
            )
        }

        val points = rawPoints.sortedBy { it.timestampMillis }
        val startMs = points.first().timestampMillis
        val endMs = points.last().timestampMillis
        val totalTimeSec = ((endMs - startMs) / 1000L).coerceAtLeast(0L)

        var totalDist = 0.0
        var movingSec = 0L
        var stoppedSec = 0L
        var stopCount = 0
        var currentStopSec = 0L
        var inStopEpisode = false
        var maxSpeed = 0.0

        var urbanDist = 0.0
        var urbanSec = 0L
        var highwayDist = 0.0
        var highwaySec = 0L
        var expressDist = 0.0
        var expressSec = 0L

        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val dtSec = ((curr.timestampMillis - prev.timestampMillis) / 1000L).coerceAtLeast(0L)
            if (dtSec == 0L) continue

            val segDistKm = haversineKm(prev.latitude, prev.longitude, curr.latitude, curr.longitude)
            val derivedSpeed = if (dtSec > 0) (segDistKm / (dtSec / 3600.0)) else 0.0
            // Deriva GPS: parado, la posición brinca metros y el sensor puede
            // reportar velocidad aunque no haya desplazamiento real.
            val isDrift = segDistKm < 0.018 || (segDistKm < 0.035 && derivedSpeed < STOP_SPEED_THRESHOLD_KMH)
            val speedKmh = when {
                isDrift -> 0.0
                derivedSpeed in STOP_SPEED_THRESHOLD_KMH..220.0 -> derivedSpeed
                curr.speedKmh in STOP_SPEED_THRESHOLD_KMH..220.0 && segDistKm >= 0.035 -> curr.speedKmh
                else -> 0.0
            }

            // Ignore obvious GPS jump spikes (> 220 km/h implied speed)
            if (derivedSpeed > 220.0 && segDistKm > 0.3) continue

            if (speedKmh > maxSpeed) maxSpeed = speedKmh

            if (speedKmh < STOP_SPEED_THRESHOLD_KMH) {
                stoppedSec += dtSec
                currentStopSec += dtSec
                if (!inStopEpisode && currentStopSec >= STOP_MIN_DURATION_SEC) {
                    inStopEpisode = true
                    stopCount += 1
                }
            } else {
                inStopEpisode = false
                currentStopSec = 0L
                totalDist += segDistKm
                movingSec += dtSec

                when {
                    speedKmh < URBAN_MAX_KMH -> {
                        urbanDist += segDistKm
                        urbanSec += dtSec
                    }
                    speedKmh <= HIGHWAY_MAX_KMH -> {
                        highwayDist += segDistKm
                        highwaySec += dtSec
                    }
                    else -> {
                        expressDist += segDistKm
                        expressSec += dtSec
                    }
                }
            }
        }

        val alts = points.mapNotNull { it.altitudeM }
        val avgSpeed = if (movingSec > 0) totalDist / (movingSec / 3600.0) else 0.0

        return AnalyzedTripMetrics(
            startTimeMillis = startMs,
            endTimeMillis = endMs,
            distanceKm = totalDist,
            totalTimeSeconds = totalTimeSec,
            movingTimeSeconds = movingSec,
            stoppedTimeSeconds = stoppedSec,
            stopCount = stopCount,
            avgSpeedKmh = avgSpeed,
            maxSpeedKmh = maxSpeed,
            urbanDistanceKm = urbanDist,
            urbanTimeSeconds = urbanSec,
            highwayDistanceKm = highwayDist,
            highwayTimeSeconds = highwaySec,
            expresswayDistanceKm = expressDist,
            expresswayTimeSeconds = expressSec,
            minAltitudeM = alts.minOrNull(),
            maxAltitudeM = alts.maxOrNull(),
            originLabel = "Inicio del viaje",
            destinationLabel = "Meta del viaje"
        )
    }

    /**
     * Compact semicolon-separated encoding: "ts,lat,lon,spd,alt;..."
     * Avoids heavy JSON libraries and keeps Room queries ultra-fast.
     * Downsamples to max 450 points if a track is very long.
     */
    fun encodePoints(points: List<TripPoint>, maxPoints: Int = 450): String {
        if (points.isEmpty()) return ""
        val sampled = if (points.size <= maxPoints) {
            points
        } else {
            val step = (points.size - 1).toDouble() / (maxPoints - 1)
            List(maxPoints) { idx ->
                points[(idx * step).toInt().coerceIn(0, points.lastIndex)]
            }
        }
        return sampled.joinToString(";") { p ->
            val altStr = p.altitudeM?.let { String.format(Locale.US, "%.1f", it) } ?: ""
            String.format(
                Locale.US,
                "%d,%.5f,%.5f,%.1f,%s",
                p.timestampMillis,
                p.latitude,
                p.longitude,
                p.speedKmh,
                altStr
            )
        }
    }

    fun decodePoints(encoded: String): List<TripPoint> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split(";").mapNotNull { token ->
            val parts = token.split(",")
            if (parts.size < 4) return@mapNotNull null
            val ts = parts[0].toLongOrNull() ?: return@mapNotNull null
            val lat = parts[1].toDoubleOrNull() ?: return@mapNotNull null
            val lon = parts[2].toDoubleOrNull() ?: return@mapNotNull null
            val spd = parts[3].toDoubleOrNull() ?: 0.0
            val alt = parts.getOrNull(4)?.takeIf { it.isNotBlank() }?.toDoubleOrNull()
            TripPoint(ts, lat, lon, spd, alt)
        }
    }

    fun toTripEntity(
        points: List<TripPoint>,
        estimatedCostPerKm: Double,
        purpose: String = "Trabajo",
        notes: String = "",
        isImportedGpx: Boolean = false,
        isExample: Boolean = false,
        originOverride: String? = null,
        destinationOverride: String? = null
    ): TripEntity {
        val m = analyze(points)
        return TripEntity(
            dateMillis = m.startTimeMillis.takeIf { it > 0L } ?: Formatters.todayMillis(),
            origin = originOverride ?: m.originLabel,
            destination = destinationOverride ?: m.destinationLabel,
            distanceKm = m.distanceKm,
            purpose = purpose,
            estimatedCost = m.distanceKm * estimatedCostPerKm,
            notes = notes,
            isExample = isExample,
            startTimeMillis = m.startTimeMillis,
            endTimeMillis = m.endTimeMillis,
            totalTimeSeconds = m.totalTimeSeconds,
            movingTimeSeconds = m.movingTimeSeconds,
            avgSpeedKmh = m.avgSpeedKmh,
            maxSpeedKmh = m.maxSpeedKmh,
            stopCount = m.stopCount,
            stoppedTimeSeconds = m.stoppedTimeSeconds,
            urbanDistanceKm = m.urbanDistanceKm,
            urbanTimeSeconds = m.urbanTimeSeconds,
            highwayDistanceKm = m.highwayDistanceKm,
            highwayTimeSeconds = m.highwayTimeSeconds,
            expresswayDistanceKm = m.expresswayDistanceKm,
            expresswayTimeSeconds = m.expresswayTimeSeconds,
            minAltitudeM = m.minAltitudeM,
            maxAltitudeM = m.maxAltitudeM,
            hasGpsData = points.isNotEmpty(),
            isImportedGpx = isImportedGpx,
            isPrivate = true,
            pointsJson = encodePoints(points)
        )
    }

    fun generateDemoRoutePoints(baseTimeMillis: Long): List<TripPoint> {
        // Completely neutral fictional synthetic loop near (0,0) — no real address or personal location
        val totalPts = 48
        val out = mutableListOf<TripPoint>()
        var t = baseTimeMillis
        for (i in 0 until totalPts) {
            val angle = (i.toDouble() / totalPts) * Math.PI * 2.0
            val lat = 0.028 * sin(angle) + 0.008 * sin(angle * 3.0)
            val lon = 0.036 * cos(angle) + 0.006 * sin(angle * 2.0)
            val speed = when {
                i in 12..14 || i in 30..31 -> 0.5 // simulated stops
                i in 18..28 -> 78.0 + (i % 5) * 3.5 // carretera
                i in 36..42 -> 96.0 + (i % 3) * 2.5 // autopista
                else -> 32.0 + (i % 4) * 4.5 // urbana
            }
            val alt = 100.0 + 38.0 * sin(angle + 0.4) + 10.0 * cos(angle * 2.0)
            out.add(TripPoint(t, lat, lon, speed, alt))
            t += 22_000L
        }
        return out
    }
}
