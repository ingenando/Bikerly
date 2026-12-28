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
    val altitudeM: Double? = null,
    val accuracyM: Float? = null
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
    val rawDistanceKm: Double = distanceKm,
    val discardedDistanceKm: Double = 0.0,
    val discardReasons: Map<String, Int> = emptyMap(),
    val originLabel: String,
    val destinationLabel: String
)

object TripMetricsAnalyzer {
    private const val EARTH_RADIUS_KM = 6371.0
    private const val STOP_SPEED_THRESHOLD_KMH = 3.5
    private const val STOP_MIN_DURATION_SEC = 10L
    private const val URBAN_MAX_KMH = 50.0
    private const val HIGHWAY_MAX_KMH = 90.0
    private const val MAX_CREDIBLE_SPEED_KMH = 220.0

    data class SegmentMetrics(
        val distanceKm: Double,
        val speedKmh: Double,
        val derivedSpeedKmh: Double,
        val isMoving: Boolean,
        val isCredible: Boolean,
        val reason: String
    )

    /**
     * Time/speed/accuracy-aware segment classification.
     *
     * The old fixed "<18 m = drift" rule discarded valid 1-second points at
     * about 60 km/h (16.7 m/s), zeroing live speed and losing roughly half
     * the distance. Displacement is now judged against elapsed time, sensor
     * speed and reported accuracy instead of an absolute distance.
     */
    fun analyzeSegment(prev: TripPoint, curr: TripPoint): SegmentMetrics {
        val dtMs = (curr.timestampMillis - prev.timestampMillis).coerceAtLeast(0L)
        val dtSec = dtMs / 1000.0
        val segKm = haversineKm(prev.latitude, prev.longitude, curr.latitude, curr.longitude)
        if (dtSec <= 0.0) return SegmentMetrics(0.0, 0.0, 0.0, false, false, "intervalo_cero")
        val derived = segKm / (dtSec / 3600.0)
        val sensor = listOf(prev.speedKmh, curr.speedKmh)
            .filter { it in 0.0..MAX_CREDIBLE_SPEED_KMH }
            .average().takeIf { !it.isNaN() } ?: 0.0
        if (derived > MAX_CREDIBLE_SPEED_KMH && segKm > 0.30) {
            return SegmentMetrics(0.0, 0.0, derived, false, false, "salto_gps")
        }
        val accuracyM = listOfNotNull(prev.accuracyM, curr.accuracyM).maxOrNull()?.toDouble()
        // Noise radius grows with poor accuracy, but never becomes the old
        // blanket 18 m rejection for fast, consistent movement.
        val noiseKm = ((accuracyM ?: 8.0).coerceIn(3.0, 35.0) * 0.55) / 1000.0
        val sensorMoving = sensor >= 5.0
        val derivedMoving = derived >= STOP_SPEED_THRESHOLD_KMH
        val slowCredible = segKm >= maxOf(0.008, noiseKm) && derived >= 1.5 && dtSec >= 2.0
        val isMoving = derivedMoving || (sensorMoving && segKm >= 0.004) || slowCredible
        val isDrift = !isMoving && segKm <= maxOf(0.010, noiseKm) && sensor < STOP_SPEED_THRESHOLD_KMH
        val speed = when {
            isDrift -> 0.0
            derived in STOP_SPEED_THRESHOLD_KMH..MAX_CREDIBLE_SPEED_KMH &&
                sensor in STOP_SPEED_THRESHOLD_KMH..MAX_CREDIBLE_SPEED_KMH ->
                // Derived displacement is the distance truth; sensor speed
                // smooths short-interval jitter without overriding it.
                derived * 0.72 + sensor * 0.28
            derived in 0.0..MAX_CREDIBLE_SPEED_KMH && (derivedMoving || slowCredible) -> derived
            sensor in STOP_SPEED_THRESHOLD_KMH..MAX_CREDIBLE_SPEED_KMH && segKm >= 0.004 -> sensor
            else -> 0.0
        }
        val countedDistance = when {
            isDrift -> 0.0
            isMoving -> segKm
            segKm >= maxOf(0.012, noiseKm * 1.4) && derived >= 1.5 -> segKm
            else -> 0.0
        }
        return SegmentMetrics(
            distanceKm = countedDistance,
            speedKmh = speed.coerceIn(0.0, MAX_CREDIBLE_SPEED_KMH),
            derivedSpeedKmh = derived,
            isMoving = isMoving || countedDistance > 0.0,
            isCredible = true,
            reason = when { isDrift -> "deriva_parado"; countedDistance > 0.0 -> "ok"; segKm > 0.0 -> "segmento_no_contado"; else -> "sin_desplazamiento" }
        )
    }

    /** Points normalized with the same segment speeds used by summary/charts. */
    fun normalizedPoints(rawPoints: List<TripPoint>): List<TripPoint> {
        val points = rawPoints.sortedBy { it.timestampMillis }
        if (points.size < 2) return points
        val speeds = MutableList(points.size) { 0.0 }
        for (i in 1 until points.size) {
            val seg = analyzeSegment(points[i - 1], points[i])
            speeds[i] = if (seg.isCredible) seg.speedKmh else 0.0
            if (i == 1) speeds[0] = speeds[i]
        }
        // Median-smooth altitude over 3 points so summary and chart agree
        // and single GPS altitude spikes do not become the maximum.
        return points.mapIndexed { idx, point ->
            val window = (idx - 1..idx + 1).mapNotNull { points.getOrNull(it)?.altitudeM }.sorted()
            val alt = if (window.isEmpty()) null else window[window.size / 2]
            point.copy(speedKmh = speeds[idx], altitudeM = alt)
        }
    }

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
        var rawDist = 0.0
        var discardedDist = 0.0
        val discardReasons = mutableMapOf<String, Int>()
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

            val segment = analyzeSegment(prev, curr)
            val segDistKm = segment.distanceKm
            val rawSegKm = haversineKm(prev.latitude, prev.longitude, curr.latitude, curr.longitude)
            rawDist += rawSegKm
            if (rawSegKm > segDistKm) {
                discardedDist += rawSegKm - segDistKm
                discardReasons[segment.reason] = (discardReasons[segment.reason] ?: 0) + 1
            }
            // La distancia contada se suma siempre: es la misma regla que usa
            // el servicio en vivo. Antes analyze() la omitía si isMoving era
            // falso, creando dos verdades para el mismo viaje.
            totalDist += segDistKm
            val speedKmh = segment.speedKmh

            if (speedKmh > maxSpeed) maxSpeed = speedKmh

            if (!segment.isMoving) {
                stoppedSec += dtSec
                currentStopSec += dtSec
                if (!inStopEpisode && currentStopSec >= STOP_MIN_DURATION_SEC) {
                    inStopEpisode = true
                    stopCount += 1
                }
            } else {
                inStopEpisode = false
                currentStopSec = 0L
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

        val alts = normalizedPoints(points).mapNotNull { it.altitudeM }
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
            rawDistanceKm = rawDist,
            discardedDistanceKm = discardedDist,
            discardReasons = discardReasons,
            originLabel = "Inicio del viaje",
            destinationLabel = "Meta del viaje"
        )
    }

    /**
     * Compact semicolon-separated encoding: "ts,lat,lon,spd,alt;..."
     * Avoids heavy JSON libraries and keeps Room queries ultra-fast.
     * Preserves up to 6000 points; only very long tracks are sampled.
     */
    fun encodePoints(rawPoints: List<TripPoint>, maxPoints: Int = 6000): String {
        val points = normalizedPoints(rawPoints)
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
            val accStr = p.accuracyM?.let { String.format(Locale.US, "%.1f", it) } ?: ""
            String.format(
                Locale.US,
                "%d,%.6f,%.6f,%.1f,%s,%s",
                p.timestampMillis,
                p.latitude,
                p.longitude,
                p.speedKmh,
                altStr,
                accStr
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
            val acc = parts.getOrNull(5)?.takeIf { it.isNotBlank() }?.toFloatOrNull()
            TripPoint(ts, lat, lon, spd, alt, acc)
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

    /**
     * Repara en lectura viajes guardados por la lógica anterior, que sumaba
     * la corrección del odómetro a la distancia GPS (ej. 76 km / 375 km/h
     * en lista contra 6.3 km reales en detalle). Si los puntos GPS cuentan
     * otra historia muy distinta, la distancia/velocidad/costo vuelven a
     * ser los del GPS y la diferencia queda como ajuste de odómetro aparte.
     */
    fun repairedTrip(trip: TripEntity): TripEntity {
        if (!trip.hasGpsData || trip.pointsJson.isBlank()) return trip
        val points = decodePoints(trip.pointsJson)
        if (points.size < 2) return trip
        val m = analyze(points)
        val diff = trip.distanceKm - m.distanceKm
        val impossible = trip.avgSpeedKmh > MAX_CREDIBLE_SPEED_KMH || trip.maxSpeedKmh > MAX_CREDIBLE_SPEED_KMH
        // No reemplazar una distancia guardada plausible recalculando sobre
        // puntos que pudieron venir reducidos: eso recortaba ~30% viajes
        // reales. Solo se repara lo físicamente imposible.
        if (!impossible) return trip
        val cost = if (trip.distanceKm > 0.01) trip.estimatedCost * (m.distanceKm / trip.distanceKm) else trip.estimatedCost
        return trip.copy(
            distanceKm = m.distanceKm,
            avgSpeedKmh = m.avgSpeedKmh,
            maxSpeedKmh = if (trip.maxSpeedKmh > MAX_CREDIBLE_SPEED_KMH) m.maxSpeedKmh else trip.maxSpeedKmh,
            estimatedCost = cost,
            odometerAdjustmentKm = if (trip.odometerAdjustmentKm == 0.0) diff else trip.odometerAdjustmentKm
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
