package com.example.data

import java.util.Calendar

/**
 * Generates strictly generic, fictional demo entries clearly marked with isExample = true.
 * Contains zero personal data or pre-seeded real user information.
 */
object SampleDataGenerator {
    private fun daysAgo(days: Int): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -days)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun daysFromNow(days: Int): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, days)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun demoBike(): BikeProfile = BikeProfile(
        id = 1,
        brand = "Marca Demo",
        model = "Urbana 200",
        displacementCc = 200,
        nickname = "Moto Ejemplo",
        colorName = "Verde oscuro",
        colorHex = "#2D6A4F",
        plate = "",
        odometerKm = 12850.0,
        tankCapacityLiters = 14.0,
        reserveLiters = 2.0,
        wearCostPerKm = 0.45,
        isExample = true
    )

    fun demoFuelLogs(baseOdometer: Double): List<FuelLogEntity> {
        val odoEnd = baseOdometer - 90.0
        val odoPrev = odoEnd - 340.0
        val odoStart = odoPrev - 365.0
        return listOf(
            FuelLogEntity(
                dateMillis = daysAgo(28),
                liters = 11.2,
                pricePerLiter = 23.80,
                totalPaid = 266.56,
                odometerKm = odoStart,
                isFullTank = true,
                notes = "Registro de ejemplo — tanque lleno",
                isExample = true
            ),
            FuelLogEntity(
                dateMillis = daysAgo(19),
                liters = 4.0,
                pricePerLiter = 24.00,
                totalPaid = 96.00,
                odometerKm = null,
                isFullTank = false,
                notes = "Registro de ejemplo — recarga parcial",
                isExample = true
            ),
            FuelLogEntity(
                dateMillis = daysAgo(14),
                liters = 9.4,
                pricePerLiter = 23.90,
                totalPaid = 224.66,
                odometerKm = odoPrev,
                isFullTank = true,
                notes = "Registro de ejemplo — lleno a lleno",
                isExample = true
            ),
            FuelLogEntity(
                dateMillis = daysAgo(4),
                liters = 11.8,
                pricePerLiter = 23.50,
                totalPaid = 277.30,
                odometerKm = odoEnd,
                isFullTank = true,
                notes = "Registro de ejemplo — tanque lleno",
                isExample = true
            )
        )
    }

    fun demoServices(baseOdometer: Double): List<ServiceLogEntity> = listOf(
        ServiceLogEntity(
            dateMillis = daysAgo(12),
            odometerKm = (baseOdometer - 180.0).coerceAtLeast(0.0),
            cost = 480.0,
            shopName = "Taller Demo Norte",
            parts = "Aceite sintético + filtro + tensión de cadena",
            notes = "Servicio ficticio de demostración",
            isExample = true
        ),
        ServiceLogEntity(
            dateMillis = daysAgo(48),
            odometerKm = (baseOdometer - 1600.0).coerceAtLeast(0.0),
            cost = 350.0,
            shopName = "Refaccionaria Ejemplo",
            parts = "Ajuste de frenos y lubricación",
            notes = "Servicio ficticio de demostración",
            isExample = true
        )
    )

    fun demoReminders(baseOdometer: Double): List<MaintenanceReminderEntity> = listOf(
        MaintenanceReminderEntity(
            title = "Cambio de aceite (Ejemplo)",
            type = ReminderType.KM.name,
            intervalKm = 2500.0,
            lastDoneKm = (baseOdometer - 180.0).coerceAtLeast(0.0),
            nextDueKm = baseOdometer + 2320.0,
            notes = "Recordatorio ficticio por kilometraje",
            isExample = true
        ),
        MaintenanceReminderEntity(
            title = "Tensión y lubricación de cadena (Ejemplo)",
            type = ReminderType.KM.name,
            intervalKm = 500.0,
            lastDoneKm = (baseOdometer - 420.0).coerceAtLeast(0.0),
            nextDueKm = baseOdometer + 80.0,
            notes = "Próximo en menos de 100 km",
            isExample = true
        ),
        MaintenanceReminderEntity(
            title = "Revisión de frenos (Ejemplo)",
            type = ReminderType.TIME.name,
            nextDueDateMillis = daysFromNow(14),
            notes = "Recordatorio ficticio por fecha",
            isExample = true
        ),
        MaintenanceReminderEntity(
            title = "Presión de llantas y luces (Ejemplo)",
            type = ReminderType.INSPECTION.name,
            notes = "Inspección visual semanal",
            isExample = true
        )
    )

    fun demoIssues(baseOdometer: Double): List<IssueEntity> = listOf(
        IssueEntity(
            title = "Ligero rechinido en freno trasero (Ejemplo)",
            severity = IssueSeverity.LOW.name,
            dateMillis = daysAgo(3),
            odometerKm = (baseOdometer - 40.0).coerceAtLeast(0.0),
            notes = "Incidencia ficticia para probar el seguimiento",
            isResolved = false,
            isExample = true
        )
    )

    fun demoTrips(): List<TripEntity> = listOf(
        TripEntity(
            dateMillis = daysAgo(2),
            origin = "Punto A (Ejemplo)",
            destination = "Zona Centro (Ejemplo)",
            distanceKm = 24.5,
            purpose = "Trabajo",
            estimatedCost = 31.20,
            notes = "Recorrido manual de ejemplo — no usa GPS",
            isExample = true
        ),
        TripEntity(
            dateMillis = daysAgo(5),
            origin = "Taller (Ejemplo)",
            destination = "Bodega Sur (Ejemplo)",
            distanceKm = 18.0,
            purpose = "Entrega",
            estimatedCost = 22.90,
            notes = "Recorrido manual de ejemplo",
            isExample = true
        )
    )

    fun demoExpenses(): List<ExpenseEntity> = listOf(
        ExpenseEntity(
            dateMillis = daysAgo(8),
            category = ExpenseCategory.REFACCIONES.name,
            title = "Bujía de repuesto (Ejemplo)",
            amount = 145.0,
            notes = "Gasto ficticio de ejemplo",
            isExample = true
        ),
        ExpenseEntity(
            dateMillis = daysAgo(15),
            category = ExpenseCategory.ACCESORIOS.name,
            title = "Impermeable ligero (Ejemplo)",
            amount = 320.0,
            notes = "Gasto ficticio de ejemplo",
            isExample = true
        ),
        ExpenseEntity(
            dateMillis = daysAgo(20),
            category = ExpenseCategory.SEGURO.name,
            title = "Mensualidad seguro demo (Ejemplo)",
            amount = 290.0,
            notes = "Gasto ficticio de ejemplo",
            isExample = true
        )
    )

    fun demoDocuments(): List<DocumentEntity> = listOf(
        DocumentEntity(
            type = DocumentType.SEGURO.name,
            title = "Póliza de ejemplo",
            referenceNumber = "DEMO-0000",
            expiresAtMillis = daysFromNow(120),
            notes = "Documento ficticio — borra los ejemplos cuando registres los tuyos",
            isExample = true
        )
    )
}
