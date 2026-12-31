package com.example.gps

import com.example.data.TripEntity
import com.example.domain.Formatters
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToLong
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
    val pausedTimeSeconds: Long = 0L,
    val noReliableGpsSeconds: Long = 0L,
    val unclassifiedTimeSeconds: Long = 0L,
    val stopCount: Int,
    /** Velocidad promedio calculada sobre distancia GPS confiable / tiempo en movimiento. */
    val avgSpeedKmh: Double,
    /** Ritmo global del viaje: distancia GPS confiable / tiempo total. */
    val overallAvgSpeedKmh: Double = 0.0,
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
    val rejectedPointCount: Int = 0,
    val acceptedPointCount: Int = 0,
    val gpsReliable: Boolean = true,
    val originLabel: String,
    val destinationLabel: String
)

object TripMetricsAnalyzer {
    private const val EARTH_RADIUS_KM = 6371.0
    private const val STOP_SPEED_THRESHOLD_KMH = GpsThresholds.STOP_SPEED_THRESHOLD_KMH
    private const val STOP_MIN_DURATION_SEC = 10L
    private const val URBAN_MAX_KMH = 50.0
    private const val HIGHWAY_MAX_KMH = 90.0
    private const val MAX_CREDIBLE_SPEED_KMH = GpsThresholds.ABSOLUTE_MAX_CREDIBLE_SPEED_KMH

    data class SegmentMetrics(
        val distanceKm: Double,
        val speedKmh: Double,
        val derivedSpeedKmh: Double,
        val isMoving: Boolean,
        val isCredible: Boolean,
        val isReliableGps: Boolean = isCredible,
        val reason: String
    )

    /**
     * Clasificación de segmento consciente de precisión, velocidad implícita,
     * aceleración física, huecos de señal y deriva detenido.
     */
    fun analyzeSegment(
        prev: TripPoint,
        curr: TripPoint,
        configuredMaxSpeedKmh: Int = 140,
        prevSpeedKmh: Double? = null
    ): SegmentMetrics {
        val dtMs = (curr.timestampMillis - prev.timestampMillis).coerceAtLeast(0L)
        val dtSec = dtMs / 1000.0
        val segKm = haversineKm(prev.latitude, prev.longitude, curr.latitude, curr.longitude)
        if (dtSec <= 0.0) {
            return SegmentMetrics(0.0, 0.0, 0.0, isMoving = false, isCredible = false, isReliableGps = false, reason = "intervalo_cero")
        }

        val speedCap = GpsThresholds.plausibleSpeedCapKmh(configuredMaxSpeedKmh)
        val derived = segKm / (dtSec / 3600.0)

        // 1. Precisión mala (> 25 m) -> segmento no confiable (no suma distancia ni contamina máxima)
        val maxAcc = listOfNotNull(prev.accuracyM, curr.accuracyM).maxOrNull()
        if (maxAcc != null && maxAcc > GpsThresholds.RELIABLE_ACCURACY_MAX_M) {
            val reason = if (maxAcc > GpsThresholds.HARD_REJECT_ACCURACY_M) "precision_mala" else "precision_debil"
            return SegmentMetrics(0.0, 0.0, derived, isMoving = false, isCredible = false, isReliableGps = false, reason = reason)
        }

        // 2. Hueco sin GPS confiable: pausa distancia para nunca inventar tramo recto del hueco.
        // Para GPX/demo sin accuracyM permitimos muestreo de hasta 30 s.
        val hasRealAccuracy = prev.accuracyM != null || curr.accuracyM != null
        val gapLimitMs = if (hasRealAccuracy) GpsThresholds.GAP_PAUSE_DISTANCE_MS else 30_000L
        if (dtMs > gapLimitMs) {
            return SegmentMetrics(0.0, 0.0, derived, isMoving = false, isCredible = false, isReliableGps = false, reason = "hueco_gps")
        }

        // 3. Salto imposible por velocidad implícita (sin el viejo gate de 300 m que dejaba pasar 150.9 km/h)
        if (derived > speedCap && segKm > 0.025) {
            return SegmentMetrics(0.0, 0.0, derived, isMoving = false, isCredible = false, isReliableGps = false, reason = "salto_gps")
        }

        // 4. Salto imposible por aceleración física en moto
        if (prevSpeedKmh != null && segKm > GpsThresholds.LARGE_JUMP_DISTANCE_KM) {
            val accel = (derived - prevSpeedKmh) / dtSec
            if (accel > GpsThresholds.MAX_PLAUSIBLE_ACCEL_KMH_PER_S && derived > prevSpeedKmh + 45.0) {
                return SegmentMetrics(0.0, 0.0, derived, isMoving = false, isCredible = false, isReliableGps = false, reason = "aceleracion_imposible")
            }
        }

        val sensor = listOf(prev.speedKmh, curr.speedKmh)
            .filter { it in 0.0..speedCap }
            .average().takeIf { !it.isNaN() } ?: 0.0

        // 5. Sensor indica detenido (0-2 km/h) pero coordenadas saltaron fuerte (> 40 km/h derivados)
        if (hasRealAccuracy && curr.speedKmh < GpsThresholds.STATIONARY_SENSOR_SPEED_KMH &&
            prev.speedKmh < GpsThresholds.STATIONARY_SENSOR_SPEED_KMH &&
            derived > 40.0 && segKm > 0.030
        ) {
            return SegmentMetrics(0.0, 0.0, derived, isMoving = false, isCredible = false, isReliableGps = false, reason = "salto_en_reposo")
        }

        val accuracyM = maxAcc?.toDouble()
        val noiseKm = ((accuracyM ?: 8.0).coerceIn(3.0, 25.0) * 0.55) / 1000.0
        val sensorStopped = hasRealAccuracy && sensor < GpsThresholds.STATIONARY_SENSOR_SPEED_KMH
        val sensorMoving = sensor >= 5.0
        val derivedMoving = derived >= STOP_SPEED_THRESHOLD_KMH
        val slowCredible = segKm >= maxOf(0.008, noiseKm) && derived >= 1.8 && dtSec >= 2.0

        // Deriva detenido: con buena precisión, si el sensor indica quieto y el movimiento está dentro del ruido, 0 km y 0 km/h
        val isDrift = (sensorStopped && segKm <= maxOf(GpsThresholds.STATIONARY_DRIFT_MAX_KM, noiseKm * 1.3)) ||
            (!derivedMoving && !slowCredible && segKm <= maxOf(0.010, noiseKm) && sensor < STOP_SPEED_THRESHOLD_KMH)

        val isMoving = !isDrift && (derivedMoving || (sensorMoving && segKm >= 0.004) || slowCredible)
        val speed = when {
            isDrift -> 0.0
            derived in STOP_SPEED_THRESHOLD_KMH..speedCap &&
                sensor in STOP_SPEED_THRESHOLD_KMH..speedCap ->
                derived * 0.65 + sensor * 0.35
            derived in 0.0..speedCap && (derivedMoving || slowCredible) -> derived
            sensor in STOP_SPEED_THRESHOLD_KMH..speedCap && segKm >= 0.004 -> sensor
            else -> 0.0
        }
        val countedDistance = when {
            isDrift -> 0.0
            isMoving -> segKm
            else -> 0.0
        }
        return SegmentMetrics(
            distanceKm = countedDistance,
            speedKmh = speed.coerceIn(0.0, speedCap),
            derivedSpeedKmh = derived,
            isMoving = isMoving,
            isCredible = true,
            isReliableGps = true,
            reason = when {
                isDrift -> "deriva_parado"
                countedDistance > 0.0 -> "ok"
                segKm > 0.0 -> "segmento_no_contado"
                else -> "sin_desplazamiento"
            }
        )
    }

    /**
     * Limpia saltos aislados "ida y vuelta" (A -> B -> C donde B se aleja bruscamente y C vuelve cerca de A)
     * y estabiliza un primer punto errático al iniciar en movimiento.
     */
    fun filterOutlierSpikes(
        sortedPoints: List<TripPoint>,
        configuredMaxSpeedKmh: Int = 140
    ): Pair<List<TripPoint>, Int> {
        if (sortedPoints.size < 3) return sortedPoints to 0
        val speedCap = GpsThresholds.plausibleSpeedCapKmh(configuredMaxSpeedKmh)
        val kept = mutableListOf<TripPoint>()
        var removed = 0

        // Verificar si el primer punto es un salto aislado respecto a los siguientes dos
        var startIdx = 0
        if (sortedPoints.size >= 3) {
            val p0 = sortedPoints[0]
            val p1 = sortedPoints[1]
            val p2 = sortedPoints[2]
            val dt01 = ((p1.timestampMillis - p0.timestampMillis) / 1000.0).coerceAtLeast(0.001)
            val dt12 = ((p2.timestampMillis - p1.timestampMillis) / 1000.0).coerceAtLeast(0.001)
            val d01 = haversineKm(p0.latitude, p0.longitude, p1.latitude, p1.longitude)
            val d12 = haversineKm(p1.latitude, p1.longitude, p2.latitude, p2.longitude)
            val v01 = d01 / (dt01 / 3600.0)
            val v12 = d12 / (dt12 / 3600.0)
            if (v01 > speedCap && v12 <= speedCap && d01 > GpsThresholds.OUT_AND_BACK_MIN_LEG_KM) {
                startIdx = 1
                removed++
            }
        }

        kept.add(sortedPoints[startIdx])
        var i = startIdx + 1
        while (i < sortedPoints.size) {
            val prev = kept.last()
            val curr = sortedPoints[i]
            val next = sortedPoints.getOrNull(i + 1)

            // Descartar puntos con precisión > 50 m cuando hay continuidad
            if (curr.accuracyM != null && curr.accuracyM > GpsThresholds.HARD_REJECT_ACCURACY_M) {
                removed++
                i++
                continue
            }

            if (next != null) {
                val dAB = haversineKm(prev.latitude, prev.longitude, curr.latitude, curr.longitude)
                val dBC = haversineKm(curr.latitude, curr.longitude, next.latitude, next.longitude)
                val dAC = haversineKm(prev.latitude, prev.longitude, next.latitude, next.longitude)
                val dtAB = ((curr.timestampMillis - prev.timestampMillis) / 1000.0).coerceAtLeast(0.001)
                val dtAC = ((next.timestampMillis - prev.timestampMillis) / 1000.0).coerceAtLeast(0.001)
                val vAB = dAB / (dtAB / 3600.0)
                val vAC = dAC / (dtAC / 3600.0)

                val isOutAndBack = dAB > GpsThresholds.OUT_AND_BACK_MIN_LEG_KM &&
                    (dAB + dBC) > maxOf(dAC * GpsThresholds.OUT_AND_BACK_RATIO, dAC + 0.080) &&
                    vAC <= speedCap
                val isIsolatedSpeedSpike = vAB > speedCap && vAC <= speedCap && dAB > 0.025

                if (isOutAndBack || isIsolatedSpeedSpike) {
                    removed++
                    i++
                    continue
                }
            }
            kept.add(curr)
            i++
        }
        return kept to removed
    }

    /** Points normalized with the same segment speeds used by summary/charts. */
    fun normalizedPoints(rawPoints: List<TripPoint>, configuredMaxSpeedKmh: Int = 140): List<TripPoint> {
        val sorted = rawPoints.sortedBy { it.timestampMillis }
        if (sorted.size < 2) return sorted
        val (points, _) = filterOutlierSpikes(sorted, configuredMaxSpeedKmh)
        if (points.size < 2) return points
        val speeds = MutableList(points.size) { 0.0 }
        var prevSpeed: Double? = null
        for (i in 1 until points.size) {
            val seg = analyzeSegment(points[i - 1], points[i], configuredMaxSpeedKmh, prevSpeed)
            speeds[i] = if (seg.isCredible) seg.speedKmh else 0.0
            if (seg.isCredible) prevSpeed = seg.speedKmh
            if (i == 1) speeds[0] = speeds[i]
        }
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

    /**
     * Analiza un viaje con contabilidad exacta de tiempos en milisegundos:
     * `movingTimeSeconds + stoppedTimeSeconds + pausedTimeSeconds + noReliableGpsSeconds + unclassifiedTimeSeconds == totalTimeSeconds`.
     */
    fun analyze(
        rawPoints: List<TripPoint>,
        configuredMaxSpeedKmh: Int = 140,
        totalElapsedOverrideSeconds: Long? = null,
        pausedSecondsOverride: Long = 0L
    ): AnalyzedTripMetrics {
        if (rawPoints.isEmpty()) {
            val now = System.currentTimeMillis()
            val totalSec = (totalElapsedOverrideSeconds ?: 0L).coerceAtLeast(0L)
            val pausedSec = pausedSecondsOverride.coerceIn(0L, totalSec)
            val noGpsSec = (totalSec - pausedSec).coerceAtLeast(0L)
            return AnalyzedTripMetrics(
                startTimeMillis = now,
                endTimeMillis = now,
                distanceKm = 0.0,
                totalTimeSeconds = totalSec,
                movingTimeSeconds = 0L,
                stoppedTimeSeconds = 0L,
                pausedTimeSeconds = pausedSec,
                noReliableGpsSeconds = noGpsSec,
                unclassifiedTimeSeconds = 0L,
                stopCount = 0,
                avgSpeedKmh = 0.0,
                overallAvgSpeedKmh = 0.0,
                maxSpeedKmh = 0.0,
                urbanDistanceKm = 0.0,
                urbanTimeSeconds = 0L,
                highwayDistanceKm = 0.0,
                highwayTimeSeconds = 0L,
                expresswayDistanceKm = 0.0,
                expresswayTimeSeconds = 0L,
                minAltitudeM = null,
                maxAltitudeM = null,
                gpsReliable = false,
                originLabel = "Inicio",
                destinationLabel = "Destino"
            )
        }

        val sorted = rawPoints.sortedBy { it.timestampMillis }
        val startMs = sorted.first().timestampMillis
        val endMs = sorted.last().timestampMillis
        val spanTimeSec = ((endMs - startMs) / 1000.0).roundToLong().coerceAtLeast(0L)
        val totalTimeSec = maxOf(spanTimeSec, (totalElapsedOverrideSeconds ?: 0L).coerceAtLeast(0L))
        val speedCap = GpsThresholds.plausibleSpeedCapKmh(configuredMaxSpeedKmh)

        val (points, spikesRemoved) = filterOutlierSpikes(sorted, configuredMaxSpeedKmh)

        var totalDist = 0.0
        var rawDist = 0.0
        var discardedDist = 0.0
        val discardReasons = mutableMapOf<String, Int>()
        if (spikesRemoved > 0) {
            discardReasons["salto_descartado"] = spikesRemoved
        }

        // Acumuladores en milisegundos exactos para evitar pérdida de minutos por truncado
        var movingMs = 0L
        var stoppedMs = 0L
        var noReliableGpsMs = 0L
        var stopCount = 0
        var currentStopMs = 0L
        var inStopEpisode = false
        var maxSpeed = 0.0
        var prevCredibleSpeed: Double? = null
        var acceptedCount = 0
        var rejectedCount = spikesRemoved

        var urbanDist = 0.0
        var urbanMs = 0L
        var highwayDist = 0.0
        var highwayMs = 0L
        var expressDist = 0.0
        var expressMs = 0L

        // Distancia cruda total sobre todos los puntos ordenados
        for (i in 1 until sorted.size) {
            rawDist += haversineKm(
                sorted[i - 1].latitude, sorted[i - 1].longitude,
                sorted[i].latitude, sorted[i].longitude
            )
        }

        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val dtMs = (curr.timestampMillis - prev.timestampMillis).coerceAtLeast(0L)
            if (dtMs == 0L) continue

            val segment = analyzeSegment(prev, curr, configuredMaxSpeedKmh, prevCredibleSpeed)
            val segDistKm = segment.distanceKm
            val stepRawKm = haversineKm(prev.latitude, prev.longitude, curr.latitude, curr.longitude)

            if (!segment.isCredible || !segment.isReliableGps) {
                rejectedCount++
                discardedDist += stepRawKm
                discardReasons[segment.reason] = (discardReasons[segment.reason] ?: 0) + 1
                noReliableGpsMs += dtMs
                inStopEpisode = false
                currentStopMs = 0L
                continue
            }

            acceptedCount++
            if (stepRawKm > segDistKm) {
                discardedDist += (stepRawKm - segDistKm)
                discardReasons[segment.reason] = (discardReasons[segment.reason] ?: 0) + 1
            }

            totalDist += segDistKm
            val speedKmh = segment.speedKmh
            prevCredibleSpeed = speedKmh

            if (segment.isMoving && speedKmh > maxSpeed) {
                maxSpeed = speedKmh
            }

            if (!segment.isMoving) {
                stoppedMs += dtMs
                currentStopMs += dtMs
                if (!inStopEpisode && currentStopMs >= STOP_MIN_DURATION_SEC * 1000L) {
                    inStopEpisode = true
                    stopCount += 1
                }
            } else {
                inStopEpisode = false
                currentStopMs = 0L
                movingMs += dtMs

                when {
                    speedKmh < URBAN_MAX_KMH -> {
                        urbanDist += segDistKm
                        urbanMs += dtMs
                    }
                    speedKmh <= HIGHWAY_MAX_KMH -> {
                        highwayDist += segDistKm
                        highwayMs += dtMs
                    }
                    else -> {
                        expressDist += segDistKm
                        expressMs += dtMs
                    }
                }
            }
        }

        // Reconciliación estricta: Total = movimiento + detenido + pausa + sin GPS confiable + otros
        val pausedSec = pausedSecondsOverride.coerceIn(0L, totalTimeSec)
        var movingSec = (movingMs / 1000.0).roundToLong().coerceAtLeast(0L)
        var stoppedSec = (stoppedMs / 1000.0).roundToLong().coerceAtLeast(0L)
        var noGpsSec = (noReliableGpsMs / 1000.0).roundToLong().coerceAtLeast(0L)

        // Si hubo pausa manual registrada, parte del hueco de puntos corresponde a esa pausa y no a pérdida GPS
        if (pausedSec > 0L && noGpsSec > 0L) {
            noGpsSec = (noGpsSec - pausedSec).coerceAtLeast(0L)
        }

        var unclassifiedSec = 0L
        val accounted = movingSec + stoppedSec + pausedSec + noGpsSec
        if (accounted > totalTimeSec) {
            var excess = accounted - totalTimeSec
            val trimNoGps = minOf(excess, noGpsSec)
            noGpsSec -= trimNoGps
            excess -= trimNoGps
            val trimStopped = minOf(excess, stoppedSec)
            stoppedSec -= trimStopped
            excess -= trimStopped
            val trimMoving = minOf(excess, movingSec)
            movingSec -= trimMoving
        } else if (accounted < totalTimeSec) {
            val missing = totalTimeSec - accounted
            if (points.size < 2 || noReliableGpsMs > 0L) {
                noGpsSec += missing
            } else {
                unclassifiedSec = missing
            }
        }

        val alts = normalizedPoints(points, configuredMaxSpeedKmh).mapNotNull { it.altitudeM }
        val avgSpeed = if (movingSec > 0 && totalDist > 0.0) {
            (totalDist / (movingSec / 3600.0)).coerceAtMost(speedCap)
        } else 0.0
        val overallAvgSpeed = if (totalTimeSec > 0 && totalDist > 0.0) {
            (totalDist / (totalTimeSec / 3600.0)).coerceAtMost(speedCap)
        } else 0.0

        val totalPointsProcessed = acceptedCount + rejectedCount
        val weakTimeRatio = if (totalTimeSec > 0) noGpsSec.toDouble() / totalTimeSec.toDouble() else 1.0
        val rejectedPointRatio = if (totalPointsProcessed > 0) rejectedCount.toDouble() / totalPointsProcessed.toDouble() else 1.0
        val gpsReliable = points.size >= 2 &&
            weakTimeRatio <= GpsThresholds.ODOMETER_MAX_WEAK_TIME_RATIO &&
            rejectedPointRatio <= 0.45

        return AnalyzedTripMetrics(
            startTimeMillis = startMs,
            endTimeMillis = endMs,
            distanceKm = totalDist,
            totalTimeSeconds = totalTimeSec,
            movingTimeSeconds = movingSec,
            stoppedTimeSeconds = stoppedSec,
            pausedTimeSeconds = pausedSec,
            noReliableGpsSeconds = noGpsSec,
            unclassifiedTimeSeconds = unclassifiedSec,
            stopCount = stopCount,
            avgSpeedKmh = avgSpeed,
            overallAvgSpeedKmh = overallAvgSpeed,
            maxSpeedKmh = maxSpeed.coerceAtMost(speedCap),
            urbanDistanceKm = urbanDist,
            urbanTimeSeconds = (urbanMs / 1000.0).roundToLong(),
            highwayDistanceKm = highwayDist,
            highwayTimeSeconds = (highwayMs / 1000.0).roundToLong(),
            expresswayDistanceKm = expressDist,
            expresswayTimeSeconds = (expressMs / 1000.0).roundToLong(),
            minAltitudeM = alts.minOrNull(),
            maxAltitudeM = alts.maxOrNull(),
            rawDistanceKm = rawDist,
            discardedDistanceKm = discardedDist.coerceAtLeast((rawDist - totalDist).coerceAtLeast(0.0)),
            discardReasons = discardReasons,
            rejectedPointCount = rejectedCount,
            acceptedPointCount = acceptedCount,
            gpsReliable = gpsReliable,
            originLabel = "Inicio del viaje",
            destinationLabel = "Meta del viaje"
        )
    }

    /**
     * Compact semicolon-separated encoding: "ts,lat,lon,spd,alt,acc;..."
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
        destinationOverride: String? = null,
        configuredMaxSpeedKmh: Int = 140,
        totalElapsedOverrideSeconds: Long? = null,
        pausedSecondsOverride: Long = 0L
    ): TripEntity {
        val m = analyze(
            rawPoints = points,
            configuredMaxSpeedKmh = configuredMaxSpeedKmh,
            totalElapsedOverrideSeconds = totalElapsedOverrideSeconds,
            pausedSecondsOverride = pausedSecondsOverride
        )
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
     * Repara en lectura viajes guardados con velocidad o saltos físicamente imposibles.
     * No recorta distancias plausibles.
     */
    fun repairedTrip(trip: TripEntity): TripEntity {
        if (!trip.hasGpsData || trip.pointsJson.isBlank()) return trip
        val points = decodePoints(trip.pointsJson)
        if (points.size < 2) return trip
        val m = analyze(points, totalElapsedOverrideSeconds = trip.totalTimeSeconds)
        val diff = trip.distanceKm - m.distanceKm
        val impossible = trip.avgSpeedKmh > MAX_CREDIBLE_SPEED_KMH || trip.maxSpeedKmh > MAX_CREDIBLE_SPEED_KMH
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
        val totalPts = 48
        val out = mutableListOf<TripPoint>()
        var t = baseTimeMillis
        for (i in 0 until totalPts) {
            val angle = (i.toDouble() / totalPts) * Math.PI * 2.0
            val lat = 0.028 * sin(angle) + 0.008 * sin(angle * 3.0)
            val lon = 0.036 * cos(angle) + 0.006 * sin(angle * 2.0)
            val speed = when {
                i in 12..14 || i in 30..31 -> 0.5
                i in 18..28 -> 78.0 + (i % 5) * 3.5
                i in 36..42 -> 96.0 + (i % 3) * 2.5
                else -> 32.0 + (i % 4) * 4.5
            }
            val alt = 100.0 + 38.0 * sin(angle + 0.4) + 10.0 * cos(angle * 2.0)
            out.add(TripPoint(t, lat, lon, speed, alt))
            t += 22_000L
        }
        return out
    }
}
