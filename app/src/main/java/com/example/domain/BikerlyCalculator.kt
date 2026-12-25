package com.example.domain

import com.example.data.BikeProfile
import com.example.data.DailyCheckInEntity
import com.example.data.DocumentEntity
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.data.FuelLogEntity
import com.example.data.MaintenanceReminderEntity
import com.example.data.ReminderType
import com.example.data.ServiceLogEntity
import com.example.data.TripEntity
import java.util.Calendar
import kotlin.math.abs

enum class FuelStatus(val label: String) {
    CONFIRMED("Confirmado"),
    ESTIMATED("Estimado"),
    INSUFFICIENT("Datos insuficientes")
}

data class FuelLogMetrics(
    val log: FuelLogEntity,
    val status: FuelStatus,
    val efficiencyKmPerLiter: Double?,
    val distanceSincePrevFullKm: Double?,
    val litersAccumulated: Double?
)

data class FuelSummary(
    val averageKmPerLiter: Double?,
    val learnedKmPerLiter: Double?,
    val efficiencyStatus: FuelStatus,
    val learningSummary: String,
    val estimatedFuelLiters: Double?,
    val estimatedFuelPercent: Float?,
    val estimatedRangeKm: Double?,
    val estimatedReserveRangeKm: Double?,
    val lastPricePerLiter: Double?,
    val costPerKmFuel: Double?,
    val costPerKmTotal: Double?,
    val monthlyFuelSpend: Double,
    val efficiencySeries: List<Pair<String, Double>>,
    val monthlySpendSeries: List<Pair<String, Double>>,
    val perLogMetrics: Map<Long, FuelLogMetrics>
)

data class TripsOverview(
    val totalDistanceKm: Double,
    val tripCount: Int,
    val totalTimeSeconds: Long,
    val avgSpeedKmh: Double,
    val groupedByMonth: List<Pair<String, List<TripEntity>>>
)

data class TodayGpsSummary(
    val tripCount: Int,
    val distanceKm: Double,
    val totalTimeSeconds: Long,
    val stopCount: Int,
    val detectedRouteType: String
)

enum class ReminderUrgency(val label: String) {
    OVERDUE("Vencido"),
    DUE_SOON("Próximo"),
    OK("Al día"),
    INSPECTION("Inspección")
}

data class ReminderStatus(
    val reminder: MaintenanceReminderEntity,
    val urgency: ReminderUrgency,
    val remainingKm: Double?,
    val remainingDays: Int?
)

data class UnifiedExpenseItem(
    val id: String,
    val dateMillis: Long,
    val category: ExpenseCategory,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val source: ExpenseSource,
    val rawExpenseId: Long? = null,
    val rawFuelId: Long? = null,
    val rawServiceId: Long? = null,
    val isExample: Boolean = false
)

enum class ExpenseSource { MANUAL, FUEL, SERVICE }

data class MonthlyExpensesSummary(
    val year: Int,
    val monthZeroIndexed: Int,
    val total: Double,
    val byCategory: Map<ExpenseCategory, Double>,
    val items: List<UnifiedExpenseItem>
)

object BikerlyCalculator {
    private const val DAY_MS = 86_400_000L

    fun computeFuelSummary(
        bike: BikeProfile?,
        logsDesc: List<FuelLogEntity>,
        services: List<ServiceLogEntity>,
        expenses: List<ExpenseEntity>,
        trips: List<TripEntity> = emptyList(),
        checkIns: List<DailyCheckInEntity> = emptyList()
    ): FuelSummary {
        val sortedAsc = logsDesc.sortedWith(
            compareBy<FuelLogEntity> { it.dateMillis }.thenBy { it.id }
        )

        val metricsMap = mutableMapOf<Long, FuelLogMetrics>()
        val confirmedSegments = mutableListOf<Pair<Double, Double>>() // (km, liters)
        val efficiencySeries = mutableListOf<Pair<String, Double>>()

        var lastFullLog: FuelLogEntity? = null
        var accumulatedLitersSinceFull = 0.0

        for (log in sortedAsc) {
            if (log.isFullTank && log.odometerKm != null) {
                val prev = lastFullLog
                if (prev != null && prev.odometerKm != null) {
                    val distance = log.odometerKm - prev.odometerKm
                    val totalLiters = accumulatedLitersSinceFull + log.liters
                    if (distance > 1.0 && totalLiters > 0.1) {
                        val eff = distance / totalLiters
                        confirmedSegments.add(distance to totalLiters)
                        metricsMap[log.id] = FuelLogMetrics(
                            log = log,
                            status = FuelStatus.CONFIRMED,
                            efficiencyKmPerLiter = eff,
                            distanceSincePrevFullKm = distance,
                            litersAccumulated = totalLiters
                        )
                        efficiencySeries.add(Formatters.shortDayMonth(log.dateMillis) to eff)
                    } else {
                        metricsMap[log.id] = FuelLogMetrics(
                            log = log,
                            status = FuelStatus.INSUFFICIENT,
                            efficiencyKmPerLiter = null,
                            distanceSincePrevFullKm = null,
                            litersAccumulated = null
                        )
                    }
                } else {
                    metricsMap[log.id] = FuelLogMetrics(
                        log = log,
                        status = FuelStatus.INSUFFICIENT,
                        efficiencyKmPerLiter = null,
                        distanceSincePrevFullKm = null,
                        litersAccumulated = null
                    )
                }
                lastFullLog = log
                accumulatedLitersSinceFull = 0.0
            } else {
                accumulatedLitersSinceFull += log.liters
                val estStatus = if (confirmedSegments.isNotEmpty() || lastFullLog != null) {
                    FuelStatus.ESTIMATED
                } else {
                    FuelStatus.INSUFFICIENT
                }
                metricsMap[log.id] = FuelLogMetrics(
                    log = log,
                    status = estStatus,
                    efficiencyKmPerLiter = null,
                    distanceSincePrevFullKm = null,
                    litersAccumulated = accumulatedLitersSinceFull
                )
            }
        }

        val totalConfirmedKm = confirmedSegments.sumOf { it.first }
        val totalConfirmedLiters = confirmedSegments.sumOf { it.second }
        val confirmedAvg = if (totalConfirmedLiters > 0.0) totalConfirmedKm / totalConfirmedLiters else null

        // Adaptive consumption learning combining full-to-full + GPS trips + daily check-ins
        val gpsTrips = trips.filter { it.hasGpsData && it.distanceKm > 0.1 }
        val recentCheckIns = checkIns.take(14)
        var adjustmentFactor = 1.0
        val signalsUsed = mutableListOf<String>()

        if (recentCheckIns.isNotEmpty()) {
            val passengerRatio = recentCheckIns.count { it.hasPassenger }.toDouble() / recentCheckIns.size
            val trafficRatio = recentCheckIns.count { it.heavyTraffic }.toDouble() / recentCheckIns.size
            val loadRatio = recentCheckIns.count { it.hasExtraLoad }.toDouble() / recentCheckIns.size
            val cityRatio = recentCheckIns.count { it.routeType == "Ciudad" }.toDouble() / recentCheckIns.size
            val hwyRatio = recentCheckIns.count { it.routeType == "Carretera" }.toDouble() / recentCheckIns.size

            adjustmentFactor -= passengerRatio * 0.05
            adjustmentFactor -= trafficRatio * 0.07
            adjustmentFactor -= loadRatio * 0.04
            adjustmentFactor -= cityRatio * 0.03
            adjustmentFactor += hwyRatio * 0.04
            signalsUsed.add("${recentCheckIns.size} cierres del día")
        }

        if (gpsTrips.isNotEmpty()) {
            val totalGpsDist = gpsTrips.sumOf { it.distanceKm }
            val totalStops = gpsTrips.sumOf { it.stopCount }
            val stopsPerKm = if (totalGpsDist > 0.5) totalStops / totalGpsDist else 0.0
            if (stopsPerKm > 0.8) {
                adjustmentFactor -= 0.04
            } else if (stopsPerKm < 0.25 && gpsTrips.any { it.highwayDistanceKm > it.urbanDistanceKm }) {
                adjustmentFactor += 0.03
            }
            signalsUsed.add("${gpsTrips.size} viajes GPS")
        }

        adjustmentFactor = adjustmentFactor.coerceIn(0.80, 1.15)
        val learnedAvg = when {
            confirmedAvg != null -> confirmedAvg * adjustmentFactor
            totalGpsDist(trips) > 10.0 && sortedAsc.isNotEmpty() -> {
                val sumLiters = sortedAsc.sumOf { it.liters }.coerceAtLeast(0.5)
                (totalGpsDist(trips) / sumLiters).coerceIn(12.0, 60.0)
            }
            else -> null
        }

        val overallStatus = when {
            confirmedAvg != null -> FuelStatus.CONFIRMED
            learnedAvg != null || sortedAsc.isNotEmpty() -> FuelStatus.ESTIMATED
            else -> FuelStatus.INSUFFICIENT
        }

        val learningSummary = when {
            confirmedAvg != null && signalsUsed.isNotEmpty() ->
                "Estimado con lleno a lleno + ${signalsUsed.joinToString(" y ")}"
            confirmedAvg != null ->
                "Estimado con método lleno a lleno (${confirmedSegments.size} tramo${if (confirmedSegments.size > 1) "s" else ""})"
            learnedAvg != null ->
                "Estimado preliminar usando distancia GPS/cargas"
            else ->
                "Registra cargas lleno a lleno o viajes GPS para aprender tu consumo"
        }

        val activeAvg = learnedAvg ?: confirmedAvg
        val lastPrice = sortedAsc.lastOrNull { it.pricePerLiter > 0.0 }?.pricePerLiter

        // Estimated remaining fuel (ALWAYS marked as estimated in UI, never real sensor data)
        val tankCapacity = bike?.tankCapacityLiters ?: 14.0
        val reserve = bike?.reserveLiters ?: 2.0
        val currentOdo = bike?.odometerKm

        val estimatedFuelLiters: Double? = if (activeAvg != null && lastFullLog != null && currentOdo != null && lastFullLog.odometerKm != null) {
            val kmSinceFull = (currentOdo - lastFullLog.odometerKm).coerceAtLeast(0.0)
            val consumedSinceFull = kmSinceFull / activeAvg
            (tankCapacity + accumulatedLitersSinceFull - consumedSinceFull).coerceIn(0.0, tankCapacity)
        } else if (lastFullLog != null && currentOdo != null && lastFullLog.odometerKm != null) {
            val kmSinceFull = (currentOdo - lastFullLog.odometerKm).coerceAtLeast(0.0)
            val approxUsed = kmSinceFull / 30.0
            (tankCapacity + accumulatedLitersSinceFull - approxUsed).coerceIn(0.0, tankCapacity)
        } else {
            null
        }

        val estimatedFuelPercent = estimatedFuelLiters?.let {
            (it / tankCapacity).toFloat().coerceIn(0f, 1f)
        }

        val usableLiters = estimatedFuelLiters?.let { (it - reserve).coerceAtLeast(0.0) }
        val estimatedRangeKm = if (estimatedFuelLiters != null && activeAvg != null) {
            estimatedFuelLiters * activeAvg
        } else null
        val estimatedReserveRangeKm = if (usableLiters != null && activeAvg != null) {
            usableLiters * activeAvg
        } else null

        val fuelCostPerKm = if (activeAvg != null && activeAvg > 0.0 && lastPrice != null) {
            lastPrice / activeAvg
        } else null

        val totalCostPerKm = fuelCostPerKm?.let { fuelCpKm ->
            val trackedKm = totalConfirmedKm
            if (trackedKm >= 200.0 && (services.isNotEmpty() || expenses.isNotEmpty())) {
                val otherSpend = services.sumOf { it.cost } + expenses.sumOf { it.amount }
                val observedExtra = (otherSpend / trackedKm).coerceAtMost(fuelCpKm * 2.5)
                fuelCpKm + observedExtra
            } else {
                fuelCpKm + (bike?.wearCostPerKm ?: 0.0)
            }
        }

        val nowCal = Calendar.getInstance()
        val currentYear = nowCal.get(Calendar.YEAR)
        val currentMonth = nowCal.get(Calendar.MONTH)
        val monthlyFuelSpend = sortedAsc.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.dateMillis }
            c.get(Calendar.YEAR) == currentYear && c.get(Calendar.MONTH) == currentMonth
        }.sumOf { it.totalPaid }

        val spendByMonthKey = sortedAsc.groupBy {
            val c = Calendar.getInstance().apply { timeInMillis = it.dateMillis }
            c.get(Calendar.YEAR) to c.get(Calendar.MONTH)
        }.toSortedMap(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })

        val monthlySpendSeries = spendByMonthKey.entries.toList().takeLast(6).map { (ym, items) ->
            Formatters.shortMonthName(ym.second) to items.sumOf { it.totalPaid }
        }

        return FuelSummary(
            averageKmPerLiter = confirmedAvg,
            learnedKmPerLiter = learnedAvg,
            efficiencyStatus = overallStatus,
            learningSummary = learningSummary,
            estimatedFuelLiters = estimatedFuelLiters,
            estimatedFuelPercent = estimatedFuelPercent,
            estimatedRangeKm = estimatedRangeKm,
            estimatedReserveRangeKm = estimatedReserveRangeKm,
            lastPricePerLiter = lastPrice,
            costPerKmFuel = fuelCostPerKm,
            costPerKmTotal = totalCostPerKm,
            monthlyFuelSpend = monthlyFuelSpend,
            efficiencySeries = efficiencySeries.takeLast(8),
            monthlySpendSeries = monthlySpendSeries,
            perLogMetrics = metricsMap
        )
    }

    private fun totalGpsDist(trips: List<TripEntity>): Double =
        trips.filter { it.hasGpsData }.sumOf { it.distanceKm }

    fun computeTripsOverview(trips: List<TripEntity>): TripsOverview {
        val totalDist = trips.sumOf { it.distanceKm }
        val totalTimeSec = trips.sumOf { if (it.movingTimeSeconds > 0) it.movingTimeSeconds else it.totalTimeSeconds }
        val avgSpeed = if (totalTimeSec > 0) {
            totalDist / (totalTimeSec / 3600.0)
        } else {
            val withSpeed = trips.filter { it.avgSpeedKmh > 0.1 }
            if (withSpeed.isNotEmpty()) withSpeed.map { it.avgSpeedKmh }.average() else 0.0
        }

        val grouped = trips
            .sortedByDescending { it.startTimeMillis.takeIf { s -> s > 0 } ?: it.dateMillis }
            .groupBy { trip ->
                val ms = trip.startTimeMillis.takeIf { it > 0 } ?: trip.dateMillis
                val c = Calendar.getInstance().apply { timeInMillis = ms }
                Formatters.fullMonthYear(c.get(Calendar.YEAR), c.get(Calendar.MONTH))
            }
            .entries.map { it.key to it.value }

        return TripsOverview(
            totalDistanceKm = totalDist,
            tripCount = trips.size,
            totalTimeSeconds = trips.sumOf { it.totalTimeSeconds },
            avgSpeedKmh = avgSpeed,
            groupedByMonth = grouped
        )
    }

    fun computeTodayGpsSummary(trips: List<TripEntity>): TodayGpsSummary? {
        val today = Calendar.getInstance()
        val y = today.get(Calendar.YEAR)
        val d = today.get(Calendar.DAY_OF_YEAR)

        val todayTrips = trips.filter { trip ->
            if (!trip.hasGpsData) return@filter false
            val c = Calendar.getInstance().apply {
                timeInMillis = trip.startTimeMillis.takeIf { it > 0 } ?: trip.dateMillis
            }
            c.get(Calendar.YEAR) == y && c.get(Calendar.DAY_OF_YEAR) == d
        }
        if (todayTrips.isEmpty()) return null

        val urbanDist = todayTrips.sumOf { it.urbanDistanceKm }
        val hwyDist = todayTrips.sumOf { it.highwayDistanceKm + it.expresswayDistanceKm }
        val routeType = when {
            urbanDist > hwyDist * 1.4 -> "Ciudad"
            hwyDist > urbanDist * 1.4 -> "Carretera"
            else -> "Mixto"
        }

        return TodayGpsSummary(
            tripCount = todayTrips.size,
            distanceKm = todayTrips.sumOf { it.distanceKm },
            totalTimeSeconds = todayTrips.sumOf { it.totalTimeSeconds },
            stopCount = todayTrips.sumOf { it.stopCount },
            detectedRouteType = routeType
        )
    }

    fun evaluateReminder(
        reminder: MaintenanceReminderEntity,
        currentOdometerKm: Double
    ): ReminderStatus {
        val type = runCatching { ReminderType.valueOf(reminder.type) }.getOrDefault(ReminderType.KM)
        return when (type) {
            ReminderType.KM -> {
                val due = reminder.nextDueKm
                if (due == null) {
                    ReminderStatus(reminder, ReminderUrgency.OK, null, null)
                } else {
                    val rem = due - currentOdometerKm
                    val urgency = when {
                        rem <= 0.0 -> ReminderUrgency.OVERDUE
                        rem <= 250.0 -> ReminderUrgency.DUE_SOON
                        else -> ReminderUrgency.OK
                    }
                    ReminderStatus(reminder, urgency, rem, null)
                }
            }
            ReminderType.TIME -> {
                val dueMs = reminder.nextDueDateMillis
                if (dueMs == null) {
                    ReminderStatus(reminder, ReminderUrgency.OK, null, null)
                } else {
                    val days = ((dueMs - System.currentTimeMillis()) / DAY_MS).toInt()
                    val urgency = when {
                        days < 0 -> ReminderUrgency.OVERDUE
                        days <= 10 -> ReminderUrgency.DUE_SOON
                        else -> ReminderUrgency.OK
                    }
                    ReminderStatus(reminder, urgency, null, days)
                }
            }
            ReminderType.INSPECTION -> {
                val days = reminder.nextDueDateMillis?.let {
                    ((it - System.currentTimeMillis()) / DAY_MS).toInt()
                }
                val urgency = if (days != null && days < 0) ReminderUrgency.OVERDUE else ReminderUrgency.INSPECTION
                ReminderStatus(reminder, urgency, null, days)
            }
        }
    }

    fun documentDaysUntilExpiration(doc: DocumentEntity): Int? {
        val exp = doc.expiresAtMillis ?: return null
        return ((exp - System.currentTimeMillis()) / DAY_MS).toInt()
    }

    fun computeMonthlyExpenses(
        year: Int,
        monthZeroIndexed: Int,
        fuelLogs: List<FuelLogEntity>,
        serviceLogs: List<ServiceLogEntity>,
        manualExpenses: List<ExpenseEntity>
    ): MonthlyExpensesSummary {
        fun matchesMonth(ms: Long): Boolean {
            val c = Calendar.getInstance().apply { timeInMillis = ms }
            return c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == monthZeroIndexed
        }

        val items = mutableListOf<UnifiedExpenseItem>()

        fuelLogs.filter { matchesMonth(it.dateMillis) }.forEach { fuel ->
            items.add(
                UnifiedExpenseItem(
                    id = "fuel_${fuel.id}",
                    dateMillis = fuel.dateMillis,
                    category = ExpenseCategory.GASOLINA,
                    title = if (fuel.isFullTank) "Gasolina · Tanque lleno" else "Gasolina · Carga parcial",
                    subtitle = "${Formatters.liters(fuel.liters)} · ${Formatters.currency(fuel.pricePerLiter)}/L",
                    amount = fuel.totalPaid,
                    source = ExpenseSource.FUEL,
                    rawFuelId = fuel.id,
                    isExample = fuel.isExample
                )
            )
        }

        serviceLogs.filter { matchesMonth(it.dateMillis) }.forEach { svc ->
            items.add(
                UnifiedExpenseItem(
                    id = "svc_${svc.id}",
                    dateMillis = svc.dateMillis,
                    category = ExpenseCategory.SERVICIOS,
                    title = svc.parts.ifBlank { "Servicio de mantenimiento" },
                    subtitle = buildString {
                        if (svc.shopName.isNotBlank()) append(svc.shopName).append(" · ")
                        append(Formatters.km(svc.odometerKm))
                    },
                    amount = svc.cost,
                    source = ExpenseSource.SERVICE,
                    rawServiceId = svc.id,
                    isExample = svc.isExample
                )
            )
        }

        manualExpenses.filter { matchesMonth(it.dateMillis) }.forEach { exp ->
            val cat = runCatching { ExpenseCategory.valueOf(exp.category) }.getOrDefault(ExpenseCategory.OTROS)
            items.add(
                UnifiedExpenseItem(
                    id = "exp_${exp.id}",
                    dateMillis = exp.dateMillis,
                    category = cat,
                    title = exp.title,
                    subtitle = exp.notes.ifBlank { cat.label },
                    amount = exp.amount,
                    source = ExpenseSource.MANUAL,
                    rawExpenseId = exp.id,
                    isExample = exp.isExample
                )
            )
        }

        val sortedItems = items.sortedByDescending { it.dateMillis }
        val byCategory = ExpenseCategory.entries.associateWith { cat ->
            sortedItems.filter { it.category == cat }.sumOf { it.amount }
        }
        return MonthlyExpensesSummary(
            year = year,
            monthZeroIndexed = monthZeroIndexed,
            total = sortedItems.sumOf { it.amount },
            byCategory = byCategory,
            items = sortedItems
        )
    }

    fun calculateTripCost(
        distanceKm: Double,
        roundTrip: Boolean,
        kmPerLiter: Double,
        pricePerLiter: Double,
        wearCostPerKm: Double
    ): TripCostBreakdown {
        val totalKm = if (roundTrip) distanceKm * 2.0 else distanceKm
        val safeKmPerL = if (kmPerLiter > 0.1) kmPerLiter else 30.0
        val liters = totalKm / safeKmPerL
        val fuelCost = liters * pricePerLiter
        val wearCost = totalKm * wearCostPerKm
        return TripCostBreakdown(
            totalKm = totalKm,
            estimatedLiters = liters,
            fuelCost = fuelCost,
            wearCost = wearCost,
            totalCost = fuelCost + wearCost
        )
    }
}

data class TripCostBreakdown(
    val totalKm: Double,
    val estimatedLiters: Double,
    val fuelCost: Double,
    val wearCost: Double,
    val totalCost: Double
)

fun Double.roundEq(other: Double, eps: Double = 0.01): Boolean = abs(this - other) < eps
