package com.example.data

import android.net.Uri
import kotlinx.coroutines.flow.Flow

class BikerlyRepository(
    private val dao: BikerlyDao,
    private val prefs: PreferencesManager,
    private val imageStorage: PrivateImageStorage
) {
    val onboardingComplete: Flow<Boolean> = prefs.onboardingComplete
    val bikePhotoPath: Flow<String?> = prefs.bikePhotoPath
    val bikeProfile: Flow<BikeProfile?> = dao.observeBikeProfile()
    val fuelLogs: Flow<List<FuelLogEntity>> = dao.observeFuelLogs()
    val serviceLogs: Flow<List<ServiceLogEntity>> = dao.observeServiceLogs()
    val reminders: Flow<List<MaintenanceReminderEntity>> = dao.observeReminders()
    val issues: Flow<List<IssueEntity>> = dao.observeIssues()
    val trips: Flow<List<TripEntity>> = dao.observeTrips()
    val dailyCheckIns: Flow<List<DailyCheckInEntity>> = dao.observeDailyCheckIns()
    val expenses: Flow<List<ExpenseEntity>> = dao.observeExpenses()
    val documents: Flow<List<DocumentEntity>> = dao.observeDocuments()

    suspend fun saveDailyCheckIn(checkIn: DailyCheckInEntity, bumpOdometer: Boolean = true) {
        dao.insertDailyCheckIn(checkIn)
        if (bumpOdometer && checkIn.odometerKm != null) {
            val bike = dao.getBikeProfileOnce()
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
        val current = dao.getBikeProfileOnce() ?: return
        dao.upsertBikeProfile(current.copy(odometerKm = newOdometerKm))
    }

    suspend fun saveFuelLog(log: FuelLogEntity, bumpOdometer: Boolean = true) {
        if (log.id == 0L) {
            dao.insertFuelLog(log)
        } else {
            dao.updateFuelLog(log)
        }
        if (bumpOdometer && log.odometerKm != null) {
            val bike = dao.getBikeProfileOnce()
            if (bike != null && log.odometerKm > bike.odometerKm) {
                dao.upsertBikeProfile(bike.copy(odometerKm = log.odometerKm))
            }
        }
    }

    suspend fun deleteFuelLog(id: Long) = dao.deleteFuelLogById(id)

    suspend fun saveServiceLog(log: ServiceLogEntity, bumpOdometer: Boolean = true) {
        if (log.id == 0L) {
            dao.insertServiceLog(log)
        } else {
            dao.updateServiceLog(log)
        }
        if (bumpOdometer) {
            val bike = dao.getBikeProfileOnce()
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
            dao.insertReminder(reminder)
        } else {
            dao.updateReminder(reminder)
        }
    }

    suspend fun deleteReminder(id: Long) = dao.deleteReminderById(id)

    suspend fun saveIssue(issue: IssueEntity) {
        if (issue.id == 0L) {
            dao.insertIssue(issue)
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
            dao.insertTrip(trip)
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
        val bike = dao.getBikeProfileOnce() ?: return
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
            dao.insertExpense(expense)
        } else {
            dao.updateExpense(expense)
        }
    }

    suspend fun deleteExpense(id: Long) = dao.deleteExpenseById(id)

    suspend fun saveDocument(doc: DocumentEntity) {
        if (doc.id == 0L) {
            dao.insertDocument(doc)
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

    suspend fun loadExampleData(createDemoBikeIfMissing: Boolean) {
        // Clear any existing example rows first to prevent duplicates
        dao.clearAllExampleData()
        val existingBike = dao.getBikeProfileOnce()
        val targetBike = if (existingBike != null) {
            existingBike
        } else if (createDemoBikeIfMissing) {
            SampleDataGenerator.demoBike().also { dao.upsertBikeProfile(it) }
        } else {
            SampleDataGenerator.demoBike()
        }
        val baseOdo = targetBike.odometerKm
        SampleDataGenerator.demoFuelLogs(baseOdo).forEach { dao.insertFuelLog(it) }
        SampleDataGenerator.demoServices(baseOdo).forEach { dao.insertServiceLog(it) }
        SampleDataGenerator.demoReminders(baseOdo).forEach { dao.insertReminder(it) }
        SampleDataGenerator.demoIssues(baseOdo).forEach { dao.insertIssue(it) }
        SampleDataGenerator.demoTrips().forEach { dao.insertTrip(it) }
        SampleDataGenerator.demoCheckIns(baseOdo).forEach { dao.insertDailyCheckIn(it) }
        SampleDataGenerator.demoExpenses().forEach { dao.insertExpense(it) }
        SampleDataGenerator.demoDocuments().forEach { dao.insertDocument(it) }
        if (createDemoBikeIfMissing) {
            prefs.setOnboardingComplete(true)
        }
    }

    suspend fun clearExampleData() {
        val currentBike = dao.getBikeProfileOnce()
        dao.clearAllExampleData()
        if (currentBike?.isExample == true) {
            prefs.setOnboardingComplete(false)
        }
    }

    suspend fun exportBackupJson(): String = BackupManager.exportJson(
        bike = dao.getBikeProfileOnce(),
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
        parsed.bike?.let { dao.upsertBikeProfile(it) }
        parsed.fuel.forEach { dao.insertFuelLog(it) }
        parsed.services.forEach { dao.insertServiceLog(it) }
        parsed.reminders.forEach { dao.insertReminder(it) }
        parsed.issues.forEach { dao.insertIssue(it) }
        parsed.trips.forEach { dao.insertTrip(it) }
        parsed.checkIns.forEach { dao.insertDailyCheckIn(it) }
        parsed.expenses.forEach { dao.insertExpense(it) }
        parsed.documents.forEach { dao.insertDocument(it) }
        if (parsed.bike != null) prefs.setOnboardingComplete(true)
        return parsed.bike != null
    }

    suspend fun resetAllData() {
        dao.clearAllData()
        prefs.setOnboardingComplete(false)
    }
}
