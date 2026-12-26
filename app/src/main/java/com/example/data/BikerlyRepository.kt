package com.example.data

import android.net.Uri
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

class BikerlyRepository(
    private val dao: BikerlyDao,
    private val prefs: PreferencesManager,
    private val imageStorage: PrivateImageStorage
) {
    val onboardingComplete: Flow<Boolean> = prefs.onboardingComplete
    val bikePhotoPath: Flow<String?> = prefs.bikePhotoPath
    val bikes: Flow<List<BikeProfile>> = dao.observeBikes()
    val activeBikeId: Flow<Int> = prefs.activeBikeId
    val bikeProfile: Flow<BikeProfile?> = combine(dao.observeBikes(), prefs.activeBikeId) { bikes, activeId ->
        bikes.firstOrNull { it.id == activeId } ?: bikes.firstOrNull()
    }
    private fun <T> onlyActive(flow: Flow<List<T>>, bikeId: (T) -> Int): Flow<List<T>> =
        combine(flow, prefs.activeBikeId) { items, activeId -> items.filter { bikeId(it) == activeId } }
    val fuelLogs: Flow<List<FuelLogEntity>> = onlyActive(dao.observeFuelLogs()) { it.bikeId }
    val serviceLogs: Flow<List<ServiceLogEntity>> = onlyActive(dao.observeServiceLogs()) { it.bikeId }
    val reminders: Flow<List<MaintenanceReminderEntity>> = onlyActive(dao.observeReminders()) { it.bikeId }
    val issues: Flow<List<IssueEntity>> = onlyActive(dao.observeIssues()) { it.bikeId }
    val trips: Flow<List<TripEntity>> = onlyActive(dao.observeTrips()) { it.bikeId }
    val dailyCheckIns: Flow<List<DailyCheckInEntity>> = onlyActive(dao.observeDailyCheckIns()) { it.bikeId }
    val expenses: Flow<List<ExpenseEntity>> = onlyActive(dao.observeExpenses()) { it.bikeId }
    val documents: Flow<List<DocumentEntity>> = onlyActive(dao.observeDocuments()) { it.bikeId }

    suspend fun activeBike(): BikeProfile? {
        val activeId = prefs.activeBikeId.first()
        return dao.getBikeProfileById(activeId) ?: dao.getBikeProfileOnce()
    }
    suspend fun setActiveBike(id: Int) = prefs.setActiveBikeId(id)
    suspend fun addBike(): BikeProfile {
        val id = dao.maxBikeId() + 1
        val bike = BikeProfile(id=id, brand="", model="", displacementCc=0, nickname="Moto $id", colorName="Azul noche", colorHex="#2563EB", odometerKm=0.0)
        dao.upsertBikeProfile(bike); prefs.setActiveBikeId(id); return bike
    }

    suspend fun saveDailyCheckIn(checkIn: DailyCheckInEntity, bumpOdometer: Boolean = true) {
        dao.insertDailyCheckIn(if (checkIn.id==0L) checkIn.copy(bikeId=activeBike()?.id ?: 1) else checkIn)
        if (bumpOdometer && checkIn.odometerKm != null) {
            val bike = activeBike()
            if (bike != null && checkIn.odometerKm > bike.odometerKm) {
                dao.upsertBikeProfile(bike.copy(odometerKm = checkIn.odometerKm))
            }
        }
    }

    suspend fun deleteDailyCheckIn(id: Long) = dao.deleteDailyCheckInById(id)

    suspend fun setOnboardingComplete(complete: Boolean) = prefs.setOnboardingComplete(complete)

    suspend fun saveBikePhoto(uri: Uri, zoom: Float): Boolean {
        val path = imageStorage.saveCroppedBikePhoto(uri, zoom) ?: return false
        prefs.setBikePhotoPath(path)
        return true
    }

    suspend fun saveBikeProfile(profile: BikeProfile) = dao.upsertBikeProfile(profile)

    suspend fun updateOdometer(newOdometerKm: Double) {
        val current = activeBike() ?: return
        dao.upsertBikeProfile(current.copy(odometerKm = newOdometerKm))
    }

    suspend fun saveFuelLog(log: FuelLogEntity, bumpOdometer: Boolean = true) {
        if (log.id == 0L) {
            dao.insertFuelLog(log.copy(bikeId=activeBike()?.id ?: 1))
        } else {
            dao.updateFuelLog(log)
        }
        if (bumpOdometer && log.odometerKm != null) {
            val bike = activeBike()
            if (bike != null && log.odometerKm > bike.odometerKm) {
                dao.upsertBikeProfile(bike.copy(odometerKm = log.odometerKm))
            }
        }
    }

    suspend fun deleteFuelLog(id: Long) = dao.deleteFuelLogById(id)

    suspend fun saveServiceLog(log: ServiceLogEntity, bumpOdometer: Boolean = true) {
        if (log.id == 0L) {
            dao.insertServiceLog(log.copy(bikeId=activeBike()?.id ?: 1))
        } else {
            dao.updateServiceLog(log)
        }
        if (bumpOdometer) {
            val bike = activeBike()
            if (bike != null && log.odometerKm > bike.odometerKm) {
                dao.upsertBikeProfile(bike.copy(odometerKm = log.odometerKm))
            }
        }
    }

    suspend fun deleteServiceLog(log: ServiceLogEntity) {
        imageStorage.deleteImage(log.receiptImagePath)
        dao.deleteServiceLogById(log.id)
    }

    suspend fun saveReminder(reminder: MaintenanceReminderEntity) {
        if (reminder.id == 0L) {
            dao.insertReminder(reminder.copy(bikeId=activeBike()?.id ?: 1))
        } else {
            dao.updateReminder(reminder)
        }
    }

    suspend fun deleteReminder(id: Long) = dao.deleteReminderById(id)

    suspend fun saveIssue(issue: IssueEntity) {
        if (issue.id == 0L) {
            dao.insertIssue(issue.copy(bikeId=activeBike()?.id ?: 1))
        } else {
            dao.updateIssue(issue)
        }
    }

    suspend fun toggleIssueResolved(issue: IssueEntity) {
        val nextResolved = !issue.isResolved
        dao.updateIssue(
            issue.copy(
                isResolved = nextResolved,
                resolvedDateMillis = if (nextResolved) System.currentTimeMillis() else null
            )
        )
    }

    suspend fun deleteIssue(id: Long) = dao.deleteIssueById(id)

    suspend fun saveTrip(trip: TripEntity) {
        if (trip.id == 0L) {
            dao.insertTrip(trip.copy(bikeId=activeBike()?.id ?: 1))
        } else {
            dao.updateTrip(trip)
        }
    }

    suspend fun deleteTrip(id: Long) = dao.deleteTripById(id)

    /**
     * Rider confirms/corrects dashboard odometer after a GPS trip.
     * The trip was already saved with GPS distance; correction adjusts the
     * bike odometer to the dashboard value and the trip distance by delta.
     */
    suspend fun confirmTripOdometer(tripId: Long, correctedOdometerKm: Double, suggestedOdometerKm: Double) {
        val bike = activeBike() ?: return
        dao.upsertBikeProfile(bike.copy(odometerKm = correctedOdometerKm))
        val trip = dao.getTripById(tripId) ?: return
        val deltaKm = correctedOdometerKm - suggestedOdometerKm
        if (kotlin.math.abs(deltaKm) < 0.01) return
        val newDistance = (trip.distanceKm + deltaKm).coerceAtLeast(0.0)
        val cost = if (trip.distanceKm > 0.01) trip.estimatedCost * (newDistance / trip.distanceKm) else trip.estimatedCost
        val avg = if (trip.movingTimeSeconds > 0) newDistance / (trip.movingTimeSeconds / 3600.0) else trip.avgSpeedKmh
        dao.updateTrip(trip.copy(distanceKm = newDistance, estimatedCost = cost, avgSpeedKmh = avg))
    }

    suspend fun saveExpense(expense: ExpenseEntity) {
        if (expense.id == 0L) {
            dao.insertExpense(expense.copy(bikeId=activeBike()?.id ?: 1))
        } else {
            dao.updateExpense(expense)
        }
    }

    suspend fun deleteExpense(id: Long) = dao.deleteExpenseById(id)

    suspend fun saveDocument(doc: DocumentEntity) {
        if (doc.id == 0L) {
            dao.insertDocument(doc.copy(bikeId=activeBike()?.id ?: 1))
        } else {
            dao.updateDocument(doc)
        }
    }

    suspend fun deleteDocument(doc: DocumentEntity) {
        imageStorage.deleteImage(doc.imagePath)
        dao.deleteDocumentById(doc.id)
    }

    suspend fun savePickedImage(uri: Uri, folder: String): String? =
        imageStorage.savePickedImage(uri, folder)

    suspend fun deletePickedImage(path: String?) = imageStorage.deleteImage(path)

    suspend fun clearExampleData() {
        val currentBike = activeBike()
        dao.clearAllExampleData()
        if (currentBike?.isExample == true) {
            prefs.setOnboardingComplete(false)
        }
    }

    suspend fun exportBackupJson(): String = BackupManager.exportJson(
        bikes = dao.getBikesOnce(), activeBikeId = prefs.activeBikeId.first(),
        fuel = dao.getFuelLogsOnce(),
        services = dao.getServiceLogsOnce(),
        reminders = dao.getRemindersOnce(),
        issues = dao.getIssuesOnce(),
        trips = dao.getTripsOnce(),
        checkIns = dao.getDailyCheckInsOnce(),
        expenses = dao.getExpensesOnce(),
        documents = dao.getDocumentsOnce()
    )

    /** Restaura reemplazando los datos locales. Devuelve true si venía perfil de moto. */
    suspend fun importBackupJson(text: String): Boolean {
        val parsed = BackupManager.parse(text)
        dao.clearAllData()
        parsed.bikes.forEach { dao.upsertBikeProfile(it) }
        prefs.setActiveBikeId(parsed.activeBikeId)
        parsed.fuel.forEach { dao.insertFuelLog(it) }
        parsed.services.forEach { dao.insertServiceLog(it) }
        parsed.reminders.forEach { dao.insertReminder(it) }
        parsed.issues.forEach { dao.insertIssue(it) }
        parsed.trips.forEach { dao.insertTrip(it) }
        parsed.checkIns.forEach { dao.insertDailyCheckIn(it) }
        parsed.expenses.forEach { dao.insertExpense(it) }
        parsed.documents.forEach { dao.insertDocument(it) }
        if (parsed.bikes.isNotEmpty()) prefs.setOnboardingComplete(true)
        return parsed.bikes.isNotEmpty()
    }

    suspend fun resetAllData() {
        dao.clearAllData()
        prefs.setOnboardingComplete(false)
    }
}
