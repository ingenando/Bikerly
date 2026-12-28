package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bike_profile")
data class BikeProfile(
    @PrimaryKey val id: Int = 1,
    val brand: String,
    val model: String,
    val displacementCc: Int,
    val nickname: String,
    val colorName: String,
    val colorHex: String,
    val plate: String = "",
    val odometerKm: Double,
    val tankCapacityLiters: Double = 14.0,
    val reserveLiters: Double = 2.0,
    val wearCostPerKm: Double = 0.45,
    val fuelFloatReliable: Boolean = true,
    val isExample: Boolean = false
)

@Entity(tableName = "fuel_logs")
data class FuelLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bikeId: Int = 1,
    val dateMillis: Long,
    val liters: Double,
    val pricePerLiter: Double,
    val totalPaid: Double,
    val odometerKm: Double?,
    val isFullTank: Boolean,
    val notes: String = "",
    val fuelType: String = "Magna",
    val stationName: String = "",
    val gaugeState: String = "", // "", RESERVA_PARPADEA, RESERVA_ROJA, LUCES_1..LUCES_4
    val isExample: Boolean = false
)

@Entity(tableName = "service_logs")
data class ServiceLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bikeId: Int = 1,
    val dateMillis: Long,
    val odometerKm: Double,
    val cost: Double,
    val shopName: String = "",
    val parts: String = "",
    val serviceType: String = "",
    val tireFrontBeforePsi: Double? = null,
    val tireFrontAfterPsi: Double? = null,
    val tireRearBeforePsi: Double? = null,
    val tireRearAfterPsi: Double? = null,
    val notes: String = "",
    val receiptImagePath: String? = null,
    val isExample: Boolean = false
)

enum class ReminderType(val label: String) {
    KM("Kilometraje"),
    TIME("Tiempo"),
    INSPECTION("Inspección")
}

@Entity(tableName = "maintenance_reminders")
data class MaintenanceReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bikeId: Int = 1,
    val title: String,
    val type: String, // ReminderType.name
    val intervalKm: Double? = null,
    val intervalDays: Int? = null,
    val lastDoneKm: Double? = null,
    val lastDoneDateMillis: Long? = null,
    val nextDueKm: Double? = null,
    val nextDueDateMillis: Long? = null,
    val notes: String = "",
    val isActive: Boolean = true,
    val isExample: Boolean = false
)

enum class IssueSeverity(val label: String) {
    LOW("Baja"),
    MEDIUM("Media"),
    HIGH("Alta")
}

@Entity(tableName = "issues")
data class IssueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bikeId: Int = 1,
    val title: String,
    val severity: String, // IssueSeverity.name
    val dateMillis: Long,
    val odometerKm: Double,
    val notes: String = "",
    val isResolved: Boolean = false,
    val resolvedDateMillis: Long? = null,
    val isExample: Boolean = false
)

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bikeId: Int = 1,
    val dateMillis: Long,
    val origin: String,
    val destination: String,
    val distanceKm: Double,
    val purpose: String, // Trabajo, Entrega, Mandado, Personal, Otro
    val estimatedCost: Double,
    val notes: String = "",
    val isExample: Boolean = false,
    // v2 GPS & detailed telemetry fields
    val startTimeMillis: Long = 0L,
    val endTimeMillis: Long = 0L,
    val totalTimeSeconds: Long = 0L,
    val movingTimeSeconds: Long = 0L,
    val avgSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val stopCount: Int = 0,
    val stoppedTimeSeconds: Long = 0L,
    val urbanDistanceKm: Double = 0.0,
    val urbanTimeSeconds: Long = 0L,
    val highwayDistanceKm: Double = 0.0,
    val highwayTimeSeconds: Long = 0L,
    val expresswayDistanceKm: Double = 0.0,
    val expresswayTimeSeconds: Long = 0L,
    val minAltitudeM: Double? = null,
    val maxAltitudeM: Double? = null,
    val hasGpsData: Boolean = false,
    val isImportedGpx: Boolean = false,
    val isPrivate: Boolean = true,
    val pointsJson: String = "",
    val hasPassenger: Boolean = false,
    val hasExtraLoad: Boolean = false,
    val heavyTraffic: Boolean = false,
    // Ajuste de odómetro confirmado tras el viaje. Es un evento aparte:
    // nunca se suma a distanceKm (distancia GPS) ni a la velocidad.
    val odometerAdjustmentKm: Double = 0.0,
    val confirmedOdometerKm: Double? = null
)

@Entity(tableName = "daily_checkins")
data class DailyCheckInEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bikeId: Int = 1,
    val dateMillis: Long,
    val odometerKm: Double? = null,
    val distanceSource: String = "MANUAL", // GPS, ODOMETRO, MANUAL
    val distanceKm: Double = 0.0,
    val didRefuel: Boolean = false,
    val hasPassenger: Boolean = false,
    val heavyTraffic: Boolean = false,
    val hasExtraLoad: Boolean = false,
    val routeType: String = "Ciudad", // Ciudad, Mixto, Carretera
    val stopsEstimate: Int = 0,
    val notes: String = "",
    val isExample: Boolean = false
)

enum class ExpenseCategory(val label: String) {
    GASOLINA("Gasolina"),
    SERVICIOS("Servicios"),
    REFACCIONES("Refacciones"),
    ACCESORIOS("Accesorios"),
    MULTAS("Multas"),
    SEGURO("Seguro"),
    OTROS("Otros")
}

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bikeId: Int = 1,
    val dateMillis: Long,
    val category: String, // ExpenseCategory.name
    val title: String,
    val amount: Double,
    val notes: String = "",
    val isExample: Boolean = false
)

enum class DocumentType(val label: String) {
    SEGURO("Seguro"),
    LICENCIA("Licencia"),
    TARJETA("Tarjeta de circulación"),
    OTROS("Otros")
}

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bikeId: Int = 1,
    val type: String, // DocumentType.name
    val title: String,
    val referenceNumber: String = "",
    val expiresAtMillis: Long? = null,
    val notes: String = "",
    val imagePath: String? = null,
    val isExample: Boolean = false
)
