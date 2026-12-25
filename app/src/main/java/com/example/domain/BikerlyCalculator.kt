package com.example.domain

import com.example.data.BikeProfile
import com.example.data.DocumentEntity
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.data.FuelLogEntity
import com.example.data.MaintenanceReminderEntity
import com.example.data.ReminderType
import com.example.data.ServiceLogEntity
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
    val efficiencyStatus: FuelStatus,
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
        expenses: List<ExpenseEntity>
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
                    // First full tank anchor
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
                // Partial fill or missing odometer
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

        val overallStatus = when {
            confirmedAvg != null -> FuelStatus.CONFIRMED
            sortedAsc.isNotEmpty() -> FuelStatus.ESTIMATED
            else -> FuelStatus.INSUFFICIENT
        }

        val lastPrice = sortedAsc.lastOrNull { it.pricePerLiter > 0.0 }?.pricePerLiter

        // Estimated remaining fuel (ALWAYS marked as estimated in UI, never real sensor data)
        val tankCapacity = bike?.tankCapacityLiters ?: 14.0
        val reserve = bike?.reserveLiters ?: 2.0
        val currentOdo = bike?.odometerKm

        val estimatedFuelLiters: Double? = if (confirmedAvg != null && lastFullLog != null && currentOdo != null && lastFullLog.odometerKm != null) {
            val kmSinceFull = (currentOdo - lastFullLog.odometerKm).coerceAtLeast(0.0)
            val consumedSinceFull = kmSinceFull / confirmedAvg
            val rawRemaining = tankCapacity + accumulatedLitersSinceFull - consumedSinceFull
            rawRemaining.coerceIn(0.0, tankCapacity)
        } else if (lastFullLog != null && currentOdo != null && lastFullLog.odometerKm != null) {
            // Fallback conservative estimate when only one full tank exists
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
        val estimatedRangeKm = if (estimatedFuelLiters != null && confirmedAvg != null) {
            estimatedFuelLiters * confirmedAvg
        } else null
        val estimatedReserveRangeKm = if (usableLiters != null && confirmedAvg != null) {
            usableLiters * confirmedAvg
        } else null

        val fuelCostPerKm = if (confirmedAvg != null && confirmedAvg > 0.0 && lastPrice != null) {
            lastPrice / confirmedAvg
        } else null

        // Total approximate cost/km = fuel/km + wear/km (or observed services + expenses over tracked km)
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

        // Monthly fuel spend chart (up to last 6 months that have data, or last 4 months)
        val spendByMonthKey = sortedAsc.groupBy {
            val c = Calendar.getInstance().apply { timeInMillis = it.dateMillis }
            c.get(Calendar.YEAR) to c.get(Calendar.MONTH)
        }.toSortedMap(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })

        val monthlySpendSeries = spendByMonthKey.entries.toList().takeLast(6).map { (ym, items) ->
            Formatters.shortMonthName(ym.second) to items.sumOf { it.totalPaid }
        }

        return FuelSummary(
            averageKmPerLiter = confirmedAvg,
            efficiencyStatus = overallStatus,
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
