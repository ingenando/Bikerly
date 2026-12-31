package com.example.gps

import kotlin.math.abs

/**
 * Estados visibles de GPS para el motociclista.
 * Textos exactos, sin jerga técnica (nada de accuracy, provider ni FusedLocation).
 */
enum class GpsSignalStatus(val label: String) {
    SEARCHING("Buscando GPS"),
    GOOD("GPS grabando"),
    WEAK("GPS débil"),
    NO_SIGNAL("Sin señal GPS"),
    RECOVERED("GPS recuperado"),
    LOCATION_OFF("Ubicación apagada"),
    NO_PERMISSION("Sin permiso de ubicación");

    val isReliable: Boolean
        get() = this == GOOD || this == RECOVERED

    val shouldShowBannerInUi: Boolean
        get() = this != GOOD
}

/**
 * Umbrales base documentados para GPS honesto, filtrado de saltos imposibles,
 * deriva en reposo, huecos de señal y guardia de inactividad segura.
 */
object GpsThresholds {
    /** Precisión máxima (en metros) para considerar un punto confiable. */
    const val RELIABLE_ACCURACY_MAX_M = 25.0f

    /** Precisión excelente que permite recuperar señal sin parpadeo tras un punto sólido. */
    const val STRONG_RECOVERY_ACCURACY_M = 12.0f

    /** Antigüedad máxima de un punto confiable antes de dejar de mostrar velocidad viva. */
    const val RELIABLE_POINT_MAX_AGE_MS = 5_000L

    /** Tiempo sin punto confiable para pasar a "GPS débil". */
    const val WEAK_SIGNAL_AFTER_MS = 10_000L

    /** Tiempo sin punto confiable para pasar a "Sin señal GPS". */
    const val NO_SIGNAL_AFTER_MS = 30_000L

    /** Puntos confiables seguidos necesarios para salir de débil/sin señal (histéresis). */
    const val RECOVERY_CONSECUTIVE_POINTS = 2

    /** Tiempo breve mostrando "GPS recuperado" antes de volver a estado normal. */
    const val RECOVERED_DISPLAY_MS = 4_000L

    /** Precisión por encima de la cual un punto siempre se rechaza (ej. 60-122 m). */
    const val HARD_REJECT_ACCURACY_M = 50.0f

    /** Precisión máxima permitida para aceptar un desplazamiento grande (> 45 m). */
    const val LARGE_JUMP_MAX_ACCURACY_M = 25.0f
    const val LARGE_JUMP_DISTANCE_KM = 0.045

    /** Hueco sin punto confiable a partir del cual se pausa la distancia (nunca se inventa tramo recto). */
    const val GAP_PAUSE_DISTANCE_MS = 10_000L

    /** Intervalo mínimo entre fixes para evitar duplicados o timestamps viejos. */
    const val MIN_VALID_INTERVAL_MS = 350L

    /** Umbrales de movimiento real vs deriva detenido. */
    const val STOP_SPEED_THRESHOLD_KMH = 3.5
    const val STATIONARY_DRIFT_MAX_KM = 0.012
    const val STATIONARY_SENSOR_SPEED_KMH = 2.0

    /** Aceleración máxima físicamente plausible en moto (km/h por segundo). */
    const val MAX_PLAUSIBLE_ACCEL_KMH_PER_S = 18.0

    /** Tope absoluto por defecto de velocidad plausible para moto si no hay configuración mayor. */
    const val DEFAULT_MAX_PLAUSIBLE_SPEED_KMH = 165.0
    const val ABSOLUTE_MAX_CREDIBLE_SPEED_KMH = 210.0

    /** Detección de salto ida-vuelta (A -> B -> C donde B se aleja y C regresa a la ruta). */
    const val OUT_AND_BACK_RATIO = 2.4
    const val OUT_AND_BACK_MIN_LEG_KM = 0.040

    /** Puntos confiables para confirmar reubicación tras un salto/recuperación en movimiento. */
    const val START_STABILIZE_POINTS = 2

    /** Guardia de inactividad segura: solo con GPS bueno continuo, nunca con GPS débil/perdido. */
    const val INACTIVITY_ALERT_AFTER_SEC = 15 * 60L
    const val INACTIVITY_SNOOZE_SEC = 10 * 60L

    /** Umbrales de confiabilidad del ajuste de odómetro. */
    const val ODOMETER_MIN_GPS_DISTANCE_KM = 0.30
    const val ODOMETER_MAX_ABS_ADJUSTMENT_FLOOR_KM = 1.20
    const val ODOMETER_MAX_RELATIVE_DIFF = 0.45
    const val ODOMETER_MAX_WEAK_TIME_RATIO = 0.35
    const val ODOMETER_MAX_DISCARDED_DISTANCE_RATIO = 0.35

    fun plausibleSpeedCapKmh(configuredMaxSpeedKmh: Int): Double {
        val fromConfig = configuredMaxSpeedKmh.coerceIn(120, 240) * 1.12
        return fromConfig.coerceIn(135.0, ABSOLUTE_MAX_CREDIBLE_SPEED_KMH)
    }
}

/**
 * Evaluación de confiabilidad del ajuste de odómetro para un viaje.
 */
data class OdometerAdjustmentAssessment(
    val isReliable: Boolean,
    val adjustmentKm: Double,
    val reasonMessage: String
) {
    companion object {
        const val UNRELIABLE_TITLE = "Ajuste no confiable por GPS débil"
        const val EXPLANATION_SHORT =
            "El ajuste es la diferencia entre la distancia GPS confiable y el odómetro de tu moto."
        const val UNRELIABLE_EXPLANATION =
            "Durante este viaje la señal GPS tuvo variaciones o saltos, por lo que esta diferencia no se usa como ajuste válido."
    }
}

object OdometerReliability {
    /**
     * Determina si la diferencia entre odómetro y distancia GPS es confiable.
     * Ejemplo real del 30 dic: distancia GPS 2.1 km y ajuste +2.4 km -> no confiable.
     */
    fun evaluate(
        gpsDistanceKm: Double,
        adjustmentKm: Double,
        metrics: AnalyzedTripMetrics? = null
    ): OdometerAdjustmentAssessment {
        if (metrics != null && !metrics.gpsReliable) {
            return OdometerAdjustmentAssessment(
                isReliable = false,
                adjustmentKm = adjustmentKm,
                reasonMessage = OdometerAdjustmentAssessment.UNRELIABLE_EXPLANATION
            )
        }
        if (gpsDistanceKm < GpsThresholds.ODOMETER_MIN_GPS_DISTANCE_KM) {
            return OdometerAdjustmentAssessment(
                isReliable = false,
                adjustmentKm = adjustmentKm,
                reasonMessage = "El recorrido fue demasiado corto para calcular un ajuste de odómetro confiable."
            )
        }
        val maxAllowedAbs = maxOf(
            GpsThresholds.ODOMETER_MAX_ABS_ADJUSTMENT_FLOOR_KM,
            gpsDistanceKm * GpsThresholds.ODOMETER_MAX_RELATIVE_DIFF
        )
        if (abs(adjustmentKm) > maxAllowedAbs) {
            return OdometerAdjustmentAssessment(
                isReliable = false,
                adjustmentKm = adjustmentKm,
                reasonMessage = OdometerAdjustmentAssessment.UNRELIABLE_EXPLANATION
            )
        }
        if (metrics != null) {
            val totalSec = metrics.totalTimeSeconds.coerceAtLeast(1L).toDouble()
            val weakRatio = metrics.noReliableGpsSeconds.toDouble() / totalSec
            val discardedRatio = if (metrics.rawDistanceKm > 0.1) {
                metrics.discardedDistanceKm / metrics.rawDistanceKm
            } else 0.0
            if (weakRatio > GpsThresholds.ODOMETER_MAX_WEAK_TIME_RATIO ||
                discardedRatio > GpsThresholds.ODOMETER_MAX_DISCARDED_DISTANCE_RATIO
            ) {
                return OdometerAdjustmentAssessment(
                    isReliable = false,
                    adjustmentKm = adjustmentKm,
                    reasonMessage = OdometerAdjustmentAssessment.UNRELIABLE_EXPLANATION
                )
            }
        }
        return OdometerAdjustmentAssessment(
            isReliable = true,
            adjustmentKm = adjustmentKm,
            reasonMessage = OdometerAdjustmentAssessment.EXPLANATION_SHORT
        )
    }
}

/**
 * Resultado de evaluar cada fix GPS en vivo con estado honesto,
 * velocidad confiable (o null -> "--"), rechazo de outliers/saltos y control de deriva.
 */
data class LiveGpsEvaluation(
    val accepted: Boolean,
    val rejectReason: String?,
    val status: GpsSignalStatus,
    val reliableSpeedKmh: Double?,
    val rawSpeedKmh: Double,
    val deltaDistanceKm: Double,
    val rawDeltaDistanceKm: Double,
    val isMoving: Boolean,
    val isStationaryWithGoodGps: Boolean,
    val intervalMs: Long
)

/**
 * Motor en vivo determinístico y sin dependencias de Android para gestionar:
 * - Estados GPS exactos con histéresis de recuperación
 * - Velocidad honesta (null -> "--", 0 solo con GPS bueno y detenido real)
 * - Filtro de saltos imposibles, precisión mala, inicio en movimiento y deriva detenido
 * - Pausado de distancia durante huecos sin GPS confiable
 * - Guardia de inactividad segura (solo con GPS bueno sostenido)
 */
class LiveGpsTracker(
    private val configuredMaxSpeedKmh: Int = 140
) {
    private val speedCapKmh: Double = GpsThresholds.plausibleSpeedCapKmh(configuredMaxSpeedKmh)

    var currentStatus: GpsSignalStatus = GpsSignalStatus.SEARCHING
        private set
    var lastReliableAtMs: Long = 0L
        private set
    var lastReliablePoint: TripPoint? = null
        private set
    var lastReliableSpeedKmh: Double? = null
        private set
    var smoothedSpeedKmh: Double? = null
        private set
    var rawDistanceKm: Double = 0.0
        private set
    var filteredDistanceKm: Double = 0.0
        private set
    var maxReliableSpeedKmh: Double = 0.0
        private set
    var acceptedCount: Int = 0
        private set
    var rejectedCount: Int = 0
        private set
    var totalNoReliableGpsMs: Long = 0L
        private set
    var goodStationaryStreakSec: Long = 0L
        private set
    var inactivitySnoozeUntilMs: Long = 0L
        private set
    var inactivityAlertTriggered: Boolean = false
        private set

    private var hadReliableFixEver: Boolean = false
    private var hadMovementEver: Boolean = false
    private var degradedSinceMs: Long = 0L
    private var consecutiveGoodForRecovery: Int = 0
    private var recoveredUntilMs: Long = 0L
    private var pendingFirstPoint: TripPoint? = null
    private var pendingRelocationPoint: TripPoint? = null
    private var lastTickAtMs: Long = 0L

    fun reset(nowMs: Long) {
        currentStatus = GpsSignalStatus.SEARCHING
        lastReliableAtMs = 0L
        lastReliablePoint = null
        lastReliableSpeedKmh = null
        smoothedSpeedKmh = null
        rawDistanceKm = 0.0
        filteredDistanceKm = 0.0
        maxReliableSpeedKmh = 0.0
        acceptedCount = 0
        rejectedCount = 0
        totalNoReliableGpsMs = 0L
        goodStationaryStreakSec = 0L
        inactivitySnoozeUntilMs = 0L
        inactivityAlertTriggered = false
        hadReliableFixEver = false
        hadMovementEver = false
        degradedSinceMs = 0L
        consecutiveGoodForRecovery = 0
        recoveredUntilMs = 0L
        pendingFirstPoint = null
        pendingRelocationPoint = null
        lastTickAtMs = nowMs
    }

    fun seedFromResumedPoints(points: List<TripPoint>, nowMs: Long) {
        reset(nowMs)
        val analyzed = TripMetricsAnalyzer.analyze(points, configuredMaxSpeedKmh = configuredMaxSpeedKmh)
        filteredDistanceKm = analyzed.distanceKm
        rawDistanceKm = analyzed.rawDistanceKm
        maxReliableSpeedKmh = analyzed.maxSpeedKmh
        val last = points.lastOrNull()
        if (last != null) {
            lastReliablePoint = last
            hadReliableFixEver = true
            hadMovementEver = analyzed.distanceKm > 0.05
        }
    }

    fun snoozeInactivity(nowMs: Long) {
        inactivityAlertTriggered = false
        goodStationaryStreakSec = 0L
        inactivitySnoozeUntilMs = nowMs + GpsThresholds.INACTIVITY_SNOOZE_SEC * 1000L
    }

    fun dismissInactivityKeepRecording() {
        inactivityAlertTriggered = false
        goodStationaryStreakSec = 0L
    }

    /**
     * Avanza el reloj cada segundo (sin fix nuevo) para detectar pérdida 10 s / 30 s,
     * caducidad de velocidad (> 5 s -> "--"), permisos/ubicación apagada y guardia de inactividad.
     */
    fun onTick(
        nowMs: Long,
        isPaused: Boolean,
        hasPermission: Boolean,
        isLocationEnabled: Boolean
    ): GpsSignalStatus {
        val dtMs = if (lastTickAtMs > 0L) (nowMs - lastTickAtMs).coerceIn(0L, 5_000L) else 1_000L
        lastTickAtMs = nowMs

        if (!hasPermission) {
            smoothedSpeedKmh = null
            goodStationaryStreakSec = 0L
            currentStatus = GpsSignalStatus.NO_PERMISSION
            return currentStatus
        }
        if (!isLocationEnabled) {
            smoothedSpeedKmh = null
            goodStationaryStreakSec = 0L
            currentStatus = GpsSignalStatus.LOCATION_OFF
            return currentStatus
        }
        if (isPaused) {
            goodStationaryStreakSec = 0L
            return currentStatus
        }

        val sinceReliable = if (lastReliableAtMs > 0L) (nowMs - lastReliableAtMs).coerceAtLeast(0L) else Long.MAX_VALUE

        // Velocidad vieja (> 5 s) nunca se congela ni finge 0: pasa a "--"
        if (sinceReliable > GpsThresholds.RELIABLE_POINT_MAX_AGE_MS) {
            smoothedSpeedKmh = null
        }

        currentStatus = when {
            !hadReliableFixEver -> {
                if (degradedSinceMs == 0L) degradedSinceMs = nowMs
                val waitMs = nowMs - degradedSinceMs
                when {
                    waitMs >= GpsThresholds.NO_SIGNAL_AFTER_MS -> GpsSignalStatus.NO_SIGNAL
                    else -> GpsSignalStatus.SEARCHING
                }
            }
            sinceReliable >= GpsThresholds.NO_SIGNAL_AFTER_MS -> {
                consecutiveGoodForRecovery = 0
                goodStationaryStreakSec = 0L
                GpsSignalStatus.NO_SIGNAL
            }
            sinceReliable >= GpsThresholds.WEAK_SIGNAL_AFTER_MS -> {
                consecutiveGoodForRecovery = 0
                goodStationaryStreakSec = 0L
                GpsSignalStatus.WEAK
            }
            currentStatus == GpsSignalStatus.RECOVERED && nowMs >= recoveredUntilMs -> GpsSignalStatus.GOOD
            else -> currentStatus
        }

        if (!currentStatus.isReliable) {
            totalNoReliableGpsMs += dtMs
        } else if (smoothedSpeedKmh != null && smoothedSpeedKmh!! < GpsThresholds.STOP_SPEED_THRESHOLD_KMH) {
            // Solo cuenta para guardia de inactividad cuando el GPS es confiable y realmente detenido
            goodStationaryStreakSec += (dtMs / 1000L).coerceAtLeast(1L)
            if (hadMovementEver &&
                nowMs >= inactivitySnoozeUntilMs &&
                goodStationaryStreakSec >= GpsThresholds.INACTIVITY_ALERT_AFTER_SEC
            ) {
                inactivityAlertTriggered = true
            }
        } else {
            goodStationaryStreakSec = 0L
        }

        return currentStatus
    }

    /**
     * Evalúa un nuevo fix GPS en vivo con todas las reglas de honestidad 1.9.2.
     */
    fun onFix(
        point: TripPoint,
        nowMs: Long,
        hasSensorSpeed: Boolean
    ): LiveGpsEvaluation {
        val acc = point.accuracyM
        val rawSpeed = if (hasSensorSpeed) point.speedKmh.coerceAtLeast(0.0) else 0.0
        val prev = lastReliablePoint
        val intervalMs = if (prev != null) point.timestampMillis - prev.timestampMillis else 0L
        val rawSegKm = if (prev != null) {
            TripMetricsAnalyzer.haversineKm(prev.latitude, prev.longitude, point.latitude, point.longitude)
        } else 0.0
        rawDistanceKm += rawSegKm

        // 1. Timestamp viejo o duplicado
        if (prev != null && intervalMs < GpsThresholds.MIN_VALID_INTERVAL_MS) {
            rejectedCount++
            return LiveGpsEvaluation(
                accepted = false,
                rejectReason = if (intervalMs <= 0L) "timestamp_duplicado" else "intervalo_corto",
                status = currentStatus,
                reliableSpeedKmh = smoothedSpeedKmh,
                rawSpeedKmh = rawSpeed,
                deltaDistanceKm = 0.0,
                rawDeltaDistanceKm = rawSegKm,
                isMoving = false,
                isStationaryWithGoodGps = false,
                intervalMs = intervalMs
            )
        }

        // 2. Precisión mala (> 25 m = no confiable; > 50 m = rechazo duro)
        val accuracyUnreliable = acc == null || acc > GpsThresholds.RELIABLE_ACCURACY_MAX_M
        if (accuracyUnreliable) {
            rejectedCount++
            consecutiveGoodForRecovery = 0
            goodStationaryStreakSec = 0L
            // Velocidad no confiable con mala precisión: mostrar "--", nunca 0 falso ni sumar distancia
            smoothedSpeedKmh = null
            val sinceReliable = if (lastReliableAtMs > 0L) nowMs - lastReliableAtMs else Long.MAX_VALUE
            currentStatus = when {
                !hadReliableFixEver -> {
                    if (degradedSinceMs == 0L) degradedSinceMs = nowMs
                    if (nowMs - degradedSinceMs >= GpsThresholds.NO_SIGNAL_AFTER_MS) {
                        GpsSignalStatus.NO_SIGNAL
                    } else if (acc != null && acc > GpsThresholds.RELIABLE_ACCURACY_MAX_M) {
                        GpsSignalStatus.WEAK
                    } else {
                        GpsSignalStatus.SEARCHING
                    }
                }
                sinceReliable >= GpsThresholds.NO_SIGNAL_AFTER_MS -> GpsSignalStatus.NO_SIGNAL
                else -> GpsSignalStatus.WEAK
            }
            val reason = if (acc != null && acc > GpsThresholds.HARD_REJECT_ACCURACY_M) {
                "precision_mala"
            } else {
                "precision_debil"
            }
            return LiveGpsEvaluation(
                accepted = false,
                rejectReason = reason,
                status = currentStatus,
                reliableSpeedKmh = null,
                rawSpeedKmh = rawSpeed,
                deltaDistanceKm = 0.0,
                rawDeltaDistanceKm = rawSegKm,
                isMoving = false,
                isStationaryWithGoodGps = false,
                intervalMs = intervalMs
            )
        }

        // A partir de aquí acc <= 25 m (punto con buena precisión)
        // 3. Inicio en movimiento: estabilizar primer par de puntos para no aceptar primer punto errático
        if (prev == null) {
            val candidate = pendingFirstPoint
            if (candidate == null) {
                pendingFirstPoint = point
                // Si el primer punto ya tiene precisión excelente (<= 12 m) y sensor coherente,
                // lo usamos como ancla inicial pero aún esperamos el 2o punto para sumar distancia.
                if (acc <= GpsThresholds.STRONG_RECOVERY_ACCURACY_M) {
                    lastReliablePoint = point
                    lastReliableAtMs = nowMs
                    hadReliableFixEver = true
                    val initialSpeed = if (hasSensorSpeed && rawSpeed <= speedCapKmh) {
                        if (rawSpeed < GpsThresholds.STATIONARY_SENSOR_SPEED_KMH) 0.0 else rawSpeed
                    } else null
                    smoothedSpeedKmh = initialSpeed
                    lastReliableSpeedKmh = initialSpeed
                    if ((initialSpeed ?: 0.0) >= GpsThresholds.STOP_SPEED_THRESHOLD_KMH) {
                        hadMovementEver = true
                        if (initialSpeed != null && initialSpeed > maxReliableSpeedKmh) {
                            maxReliableSpeedKmh = initialSpeed
                        }
                    }
                    currentStatus = GpsSignalStatus.GOOD
                    acceptedCount++
                    return LiveGpsEvaluation(
                        accepted = true,
                        rejectReason = null,
                        status = currentStatus,
                        reliableSpeedKmh = smoothedSpeedKmh,
                        rawSpeedKmh = rawSpeed,
                        deltaDistanceKm = 0.0,
                        rawDeltaDistanceKm = 0.0,
                        isMoving = (initialSpeed ?: 0.0) >= GpsThresholds.STOP_SPEED_THRESHOLD_KMH,
                        isStationaryWithGoodGps = initialSpeed != null && initialSpeed < GpsThresholds.STOP_SPEED_THRESHOLD_KMH,
                        intervalMs = 0L
                    )
                }
                return LiveGpsEvaluation(
                    accepted = false,
                    rejectReason = "estabilizando_inicio",
                    status = GpsSignalStatus.SEARCHING,
                    reliableSpeedKmh = null,
                    rawSpeedKmh = rawSpeed,
                    deltaDistanceKm = 0.0,
                    rawDeltaDistanceKm = 0.0,
                    isMoving = false,
                    isStationaryWithGoodGps = false,
                    intervalMs = 0L
                )
            } else {
                val dtSec = ((point.timestampMillis - candidate.timestampMillis) / 1000.0).coerceAtLeast(0.001)
                val distKm = TripMetricsAnalyzer.haversineKm(candidate.latitude, candidate.longitude, point.latitude, point.longitude)
                val derived = distKm / (dtSec / 3600.0)
                if (derived > speedCapKmh) {
                    // El primer punto era errático: reemplazar ancla pendiente con el nuevo punto
                    pendingFirstPoint = point
                    rejectedCount++
                    return LiveGpsEvaluation(
                        accepted = false,
                        rejectReason = "salto_inicio_descartado",
                        status = GpsSignalStatus.SEARCHING,
                        reliableSpeedKmh = null,
                        rawSpeedKmh = rawSpeed,
                        deltaDistanceKm = 0.0,
                        rawDeltaDistanceKm = distKm,
                        isMoving = false,
                        isStationaryWithGoodGps = false,
                        intervalMs = point.timestampMillis - candidate.timestampMillis
                    )
                }
                // Par inicial coherente -> confirmar inicio
                lastReliablePoint = point
                lastReliableAtMs = nowMs
                hadReliableFixEver = true
                pendingFirstPoint = null
                val cleanSpeed = computeHonestSpeed(
                    derivedKmh = derived,
                    sensorKmh = rawSpeed,
                    hasSensorSpeed = hasSensorSpeed,
                    segKm = distKm,
                    accuracyM = acc
                )
                val countedDist = if (cleanSpeed >= GpsThresholds.STOP_SPEED_THRESHOLD_KMH || distKm >= GpsThresholds.STATIONARY_DRIFT_MAX_KM) distKm else 0.0
                filteredDistanceKm += countedDist
                smoothedSpeedKmh = cleanSpeed
                lastReliableSpeedKmh = cleanSpeed
                if (cleanSpeed >= GpsThresholds.STOP_SPEED_THRESHOLD_KMH) {
                    hadMovementEver = true
                    if (cleanSpeed > maxReliableSpeedKmh) maxReliableSpeedKmh = cleanSpeed
                }
                currentStatus = GpsSignalStatus.GOOD
                acceptedCount++
                return LiveGpsEvaluation(
                    accepted = true,
                    rejectReason = null,
                    status = currentStatus,
                    reliableSpeedKmh = smoothedSpeedKmh,
                    rawSpeedKmh = rawSpeed,
                    deltaDistanceKm = countedDist,
                    rawDeltaDistanceKm = distKm,
                    isMoving = cleanSpeed >= GpsThresholds.STOP_SPEED_THRESHOLD_KMH,
                    isStationaryWithGoodGps = cleanSpeed < GpsThresholds.STOP_SPEED_THRESHOLD_KMH,
                    intervalMs = point.timestampMillis - candidate.timestampMillis
                )
            }
        }

        // 4. Tenemos un punto confiable previo (prev != null)
        val dtSec = (intervalMs / 1000.0).coerceAtLeast(0.001)
        val derivedKmh = rawSegKm / (dtSec / 3600.0)

        // 4a. Hueco grande sin GPS confiable (> 10 s): pausar distancia, NO inventar tramo recto!
        if (intervalMs > GpsThresholds.GAP_PAUSE_DISTANCE_MS) {
            return handleRecoveryOrRelocation(
                point = point,
                nowMs = nowMs,
                acc = acc,
                rawSpeed = rawSpeed,
                hasSensorSpeed = hasSensorSpeed,
                rawSegKm = rawSegKm,
                intervalMs = intervalMs,
                reason = "hueco_gps_pausa_distancia"
            )
        }

        // 4b. Velocidad implícita imposible o salto brusco sospechoso
        val prevSpeed = lastReliableSpeedKmh ?: 0.0
        val accelKmhPerSec = (derivedKmh - prevSpeed) / dtSec
        val sensorDisagreesStrongly = hasSensorSpeed && rawSpeed < 5.0 && derivedKmh > 40.0 && rawSegKm > 0.030
        val impossibleJump = derivedKmh > speedCapKmh ||
            (rawSegKm > GpsThresholds.LARGE_JUMP_DISTANCE_KM && accelKmhPerSec > GpsThresholds.MAX_PLAUSIBLE_ACCEL_KMH_PER_S && derivedKmh > prevSpeed + 45.0) ||
            sensorDisagreesStrongly

        if (impossibleJump) {
            // Verificar si ya teníamos un punto de reubicación pendiente cerca de este nuevo punto
            // (si varios puntos confirman nueva zona real, aceptar recuperación SIN inventar distancia recta del hueco).
            val pendingReloc = pendingRelocationPoint
            if (pendingReloc != null) {
                val relocDtSec = ((point.timestampMillis - pendingReloc.timestampMillis) / 1000.0).coerceAtLeast(0.001)
                val relocDistKm = TripMetricsAnalyzer.haversineKm(
                    pendingReloc.latitude, pendingReloc.longitude, point.latitude, point.longitude
                )
                val relocDerived = relocDistKm / (relocDtSec / 3600.0)
                if (relocDerived <= speedCapKmh && relocDtSec <= 10.0) {
                    // Confirmada nueva zona real por 2 puntos consistentes -> reubicar SIN sumar distancia del salto
                    pendingRelocationPoint = null
                    lastReliablePoint = point
                    lastReliableAtMs = nowMs
                    val cleanSpeed = computeHonestSpeed(relocDerived, rawSpeed, hasSensorSpeed, relocDistKm, acc)
                    smoothedSpeedKmh = cleanSpeed
                    lastReliableSpeedKmh = cleanSpeed
                    if (cleanSpeed >= GpsThresholds.STOP_SPEED_THRESHOLD_KMH) {
                        hadMovementEver = true
                        if (cleanSpeed > maxReliableSpeedKmh) maxReliableSpeedKmh = cleanSpeed
                    }
                    applyRecoveryHysteresis(nowMs, acc)
                    acceptedCount++
                    return LiveGpsEvaluation(
                        accepted = true,
                        rejectReason = "reubicacion_sin_tramo_recto",
                        status = currentStatus,
                        reliableSpeedKmh = smoothedSpeedKmh,
                        rawSpeedKmh = rawSpeed,
                        deltaDistanceKm = 0.0,
                        rawDeltaDistanceKm = rawSegKm,
                        isMoving = cleanSpeed >= GpsThresholds.STOP_SPEED_THRESHOLD_KMH,
                        isStationaryWithGoodGps = cleanSpeed < GpsThresholds.STOP_SPEED_THRESHOLD_KMH,
                        intervalMs = intervalMs
                    )
                }
            }

            // Guardar como candidato de reubicación por si el siguiente punto confirma la nueva zona;
            // si el siguiente regresa a la ruta anterior, este outlier se habrá descartado limpiamente.
            pendingRelocationPoint = point
            rejectedCount++
            smoothedSpeedKmh = null
            currentStatus = GpsSignalStatus.WEAK
            consecutiveGoodForRecovery = 0
            return LiveGpsEvaluation(
                accepted = false,
                rejectReason = when {
                    sensorDisagreesStrongly -> "velocidad_inconsistente"
                    derivedKmh > speedCapKmh -> "salto_velocidad_imposible"
                    else -> "salto_aceleracion_imposible"
                },
                status = currentStatus,
                reliableSpeedKmh = null,
                rawSpeedKmh = rawSpeed,
                deltaDistanceKm = 0.0,
                rawDeltaDistanceKm = rawSegKm,
                isMoving = false,
                isStationaryWithGoodGps = false,
                intervalMs = intervalMs
            )
        }

        // Punto coherente con el ancla anterior -> limpiar cualquier candidato de salto previo (fue ida-vuelta!)
        pendingRelocationPoint = null

        // 5. Filtro de deriva detenido: con buena precisión, si está quieto no sumar distancia ni 2-13 km/h fantasma
        val noiseKm = ((acc.toDouble().coerceIn(3.0, 25.0)) * 0.55) / 1000.0
        val isSensorStopped = hasSensorSpeed && rawSpeed < GpsThresholds.STATIONARY_SENSOR_SPEED_KMH
        val isStationaryDrift = (isSensorStopped && rawSegKm < maxOf(GpsThresholds.STATIONARY_DRIFT_MAX_KM, noiseKm * 1.3)) ||
            (!hasSensorSpeed && rawSegKm < maxOf(0.008, noiseKm) && derivedKmh < GpsThresholds.STOP_SPEED_THRESHOLD_KMH)

        val cleanSpeed = if (isStationaryDrift) {
            0.0
        } else {
            computeHonestSpeed(derivedKmh, rawSpeed, hasSensorSpeed, rawSegKm, acc)
        }

        val isMoving = !isStationaryDrift && cleanSpeed >= GpsThresholds.STOP_SPEED_THRESHOLD_KMH
        val deltaKm = if (isMoving) rawSegKm else 0.0

        // Aplicar histéresis de recuperación si veníamos de GPS débil / sin señal
        val wasDegraded = !currentStatus.isReliable
        applyRecoveryHysteresis(nowMs, acc)

        lastReliablePoint = point
        lastReliableAtMs = nowMs
        lastReliableSpeedKmh = cleanSpeed

        // Si aún estamos completando histéresis (1er punto bueno tras pérdida), todavía no mostrar velocidad ni sumar distancia
        if (wasDegraded && !currentStatus.isReliable) {
            smoothedSpeedKmh = null
            return LiveGpsEvaluation(
                accepted = false,
                rejectReason = "histeresis_recuperacion",
                status = currentStatus,
                reliableSpeedKmh = null,
                rawSpeedKmh = rawSpeed,
                deltaDistanceKm = 0.0,
                rawDeltaDistanceKm = rawSegKm,
                isMoving = false,
                isStationaryWithGoodGps = false,
                intervalMs = intervalMs
            )
        }

        filteredDistanceKm += deltaKm
        smoothedSpeedKmh = when {
            !isMoving -> 0.0
            smoothedSpeedKmh == null || smoothedSpeedKmh == 0.0 -> cleanSpeed
            else -> smoothedSpeedKmh!! * 0.30 + cleanSpeed * 0.70
        }
        if (isMoving) {
            hadMovementEver = true
            goodStationaryStreakSec = 0L
            inactivityAlertTriggered = false
            val speedForMax = cleanSpeed.coerceAtMost(speedCapKmh)
            if (speedForMax > maxReliableSpeedKmh) {
                maxReliableSpeedKmh = speedForMax
            }
        }
        acceptedCount++

        return LiveGpsEvaluation(
            accepted = true,
            rejectReason = if (isStationaryDrift) "deriva_detenido" else null,
            status = currentStatus,
            reliableSpeedKmh = smoothedSpeedKmh,
            rawSpeedKmh = rawSpeed,
            deltaDistanceKm = deltaKm,
            rawDeltaDistanceKm = rawSegKm,
            isMoving = isMoving,
            isStationaryWithGoodGps = !isMoving,
            intervalMs = intervalMs
        )
    }

    private fun handleRecoveryOrRelocation(
        point: TripPoint,
        nowMs: Long,
        acc: Float,
        rawSpeed: Double,
        hasSensorSpeed: Boolean,
        rawSegKm: Double,
        intervalMs: Long,
        reason: String
    ): LiveGpsEvaluation {
        // Tras hueco > 10 s: re-anclar en el nuevo punto confiable SIN inventar distancia recta del hueco!
        lastReliablePoint = point
        lastReliableAtMs = nowMs
        pendingRelocationPoint = null
        applyRecoveryHysteresis(nowMs, acc)

        val validSpeed = if (currentStatus.isReliable && hasSensorSpeed && rawSpeed <= speedCapKmh) {
            if (rawSpeed < GpsThresholds.STATIONARY_SENSOR_SPEED_KMH) 0.0 else rawSpeed
        } else {
            null
        }
        smoothedSpeedKmh = validSpeed
        lastReliableSpeedKmh = validSpeed
        acceptedCount++
        return LiveGpsEvaluation(
            accepted = true,
            rejectReason = reason,
            status = currentStatus,
            reliableSpeedKmh = validSpeed,
            rawSpeedKmh = rawSpeed,
            deltaDistanceKm = 0.0,
            rawDeltaDistanceKm = rawSegKm,
            isMoving = (validSpeed ?: 0.0) >= GpsThresholds.STOP_SPEED_THRESHOLD_KMH,
            isStationaryWithGoodGps = validSpeed != null && validSpeed < GpsThresholds.STOP_SPEED_THRESHOLD_KMH,
            intervalMs = intervalMs
        )
    }

    private fun applyRecoveryHysteresis(nowMs: Long, acc: Float) {
        if (!currentStatus.isReliable) {
            consecutiveGoodForRecovery++
            val fastClearRecovery = acc <= GpsThresholds.STRONG_RECOVERY_ACCURACY_M && consecutiveGoodForRecovery >= 1
            if (consecutiveGoodForRecovery >= GpsThresholds.RECOVERY_CONSECUTIVE_POINTS || fastClearRecovery) {
                currentStatus = if (hadReliableFixEver) GpsSignalStatus.RECOVERED else GpsSignalStatus.GOOD
                recoveredUntilMs = nowMs + GpsThresholds.RECOVERED_DISPLAY_MS
                consecutiveGoodForRecovery = 0
                degradedSinceMs = 0L
            }
        } else if (currentStatus == GpsSignalStatus.RECOVERED && nowMs >= recoveredUntilMs) {
            currentStatus = GpsSignalStatus.GOOD
        }
    }

    private fun computeHonestSpeed(
        derivedKmh: Double,
        sensorKmh: Double,
        hasSensorSpeed: Boolean,
        segKm: Double,
        accuracyM: Float
    ): Double {
        val sensorValid = hasSensorSpeed && sensorKmh in 0.0..speedCapKmh
        val derivedValid = derivedKmh in 0.0..speedCapKmh
        return when {
            sensorValid && sensorKmh < GpsThresholds.STATIONARY_SENSOR_SPEED_KMH && segKm < 0.015 -> 0.0
            sensorValid && derivedValid && derivedKmh >= GpsThresholds.STOP_SPEED_THRESHOLD_KMH && sensorKmh >= GpsThresholds.STOP_SPEED_THRESHOLD_KMH ->
                // Combinar sensor Doppler (muy preciso en moto) con desplazamiento derivado
                (sensorKmh * 0.60 + derivedKmh * 0.40).coerceIn(0.0, speedCapKmh)
            sensorValid && accuracyM <= GpsThresholds.RELIABLE_ACCURACY_MAX_M -> sensorKmh
            derivedValid && segKm >= 0.010 -> derivedKmh
            else -> 0.0
        }
    }
}
