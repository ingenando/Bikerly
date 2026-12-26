package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BikerlyDao {
    // Bike Profile
    @Query("SELECT * FROM bike_profile ORDER BY id ASC")
    fun observeBikes(): Flow<List<BikeProfile>>

    @Query("SELECT * FROM bike_profile ORDER BY id ASC")
    suspend fun getBikesOnce(): List<BikeProfile>

    @Query("SELECT * FROM bike_profile WHERE id = :id")
    suspend fun getBikeProfileById(id: Int): BikeProfile?

    @Query("SELECT COALESCE(MAX(id), 0) FROM bike_profile")
    suspend fun maxBikeId(): Int

    @Query("DELETE FROM bike_profile WHERE id = :id")
    suspend fun deleteBikeProfileById(id: Int)

    // Compatibilidad: perfil activo se resuelve en Repository con preferencias.
    @Query("SELECT * FROM bike_profile ORDER BY id ASC LIMIT 1")
    fun observeBikeProfile(): Flow<BikeProfile?>

    @Query("SELECT * FROM bike_profile ORDER BY id ASC LIMIT 1")
    suspend fun getBikeProfileOnce(): BikeProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBikeProfile(profile: BikeProfile)

    @Query("DELETE FROM bike_profile")
    suspend fun deleteBikeProfile()

    @Query("DELETE FROM bike_profile WHERE isExample = 1")
    suspend fun deleteExampleBikeProfile()

    // Fuel Logs
    @Query("SELECT * FROM fuel_logs ORDER BY dateMillis DESC, id DESC")
    fun observeFuelLogs(): Flow<List<FuelLogEntity>>

    @Query("SELECT * FROM fuel_logs ORDER BY dateMillis DESC, id DESC")
    suspend fun getFuelLogsOnce(): List<FuelLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFuelLog(log: FuelLogEntity): Long

    @Update
    suspend fun updateFuelLog(log: FuelLogEntity)

    @Query("DELETE FROM fuel_logs WHERE id = :id")
    suspend fun deleteFuelLogById(id: Long)

    @Query("DELETE FROM fuel_logs WHERE isExample = 1")
    suspend fun deleteExampleFuelLogs()

    @Query("DELETE FROM fuel_logs")
    suspend fun deleteAllFuelLogs()

    // Service Logs
    @Query("SELECT * FROM service_logs ORDER BY dateMillis DESC, id DESC")
    fun observeServiceLogs(): Flow<List<ServiceLogEntity>>

    @Query("SELECT * FROM service_logs")
    suspend fun getServiceLogsOnce(): List<ServiceLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServiceLog(log: ServiceLogEntity): Long

    @Update
    suspend fun updateServiceLog(log: ServiceLogEntity)

    @Query("DELETE FROM service_logs WHERE id = :id")
    suspend fun deleteServiceLogById(id: Long)

    @Query("DELETE FROM service_logs WHERE isExample = 1")
    suspend fun deleteExampleServiceLogs()

    @Query("DELETE FROM service_logs")
    suspend fun deleteAllServiceLogs()

    // Reminders
    @Query("SELECT * FROM maintenance_reminders ORDER BY isActive DESC, id DESC")
    fun observeReminders(): Flow<List<MaintenanceReminderEntity>>

    @Query("SELECT * FROM maintenance_reminders")
    suspend fun getRemindersOnce(): List<MaintenanceReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: MaintenanceReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: MaintenanceReminderEntity)

    @Query("DELETE FROM maintenance_reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long)

    @Query("DELETE FROM maintenance_reminders WHERE isExample = 1")
    suspend fun deleteExampleReminders()

    @Query("DELETE FROM maintenance_reminders")
    suspend fun deleteAllReminders()

    // Issues
    @Query("SELECT * FROM issues ORDER BY isResolved ASC, dateMillis DESC, id DESC")
    fun observeIssues(): Flow<List<IssueEntity>>

    @Query("SELECT * FROM issues")
    suspend fun getIssuesOnce(): List<IssueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIssue(issue: IssueEntity): Long

    @Update
    suspend fun updateIssue(issue: IssueEntity)

    @Query("DELETE FROM issues WHERE id = :id")
    suspend fun deleteIssueById(id: Long)

    @Query("DELETE FROM issues WHERE isExample = 1")
    suspend fun deleteExampleIssues()

    @Query("DELETE FROM issues")
    suspend fun deleteAllIssues()

    // Trips
    @Query("SELECT * FROM trips ORDER BY dateMillis DESC, id DESC")
    fun observeTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips")
    suspend fun getTripsOnce(): List<TripEntity>

    @Query("SELECT * FROM trips WHERE id = :id")
    suspend fun getTripById(id: Long): TripEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrip(trip: TripEntity): Long

    @Update
    suspend fun updateTrip(trip: TripEntity)

    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun deleteTripById(id: Long)

    @Query("DELETE FROM trips WHERE isExample = 1")
    suspend fun deleteExampleTrips()

    @Query("DELETE FROM trips")
    suspend fun deleteAllTrips()

    // Daily Check-ins
    @Query("SELECT * FROM daily_checkins ORDER BY dateMillis DESC, id DESC")
    fun observeDailyCheckIns(): Flow<List<DailyCheckInEntity>>

    @Query("SELECT * FROM daily_checkins")
    suspend fun getDailyCheckInsOnce(): List<DailyCheckInEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyCheckIn(checkIn: DailyCheckInEntity): Long

    @Query("DELETE FROM daily_checkins WHERE id = :id")
    suspend fun deleteDailyCheckInById(id: Long)

    @Query("DELETE FROM daily_checkins WHERE isExample = 1")
    suspend fun deleteExampleDailyCheckIns()

    @Query("DELETE FROM daily_checkins")
    suspend fun deleteAllDailyCheckIns()

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC, id DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses")
    suspend fun getExpensesOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Long)

    @Query("DELETE FROM expenses WHERE isExample = 1")
    suspend fun deleteExampleExpenses()

    @Query("DELETE FROM expenses")
    suspend fun deleteAllExpenses()

    // Documents
    @Query("SELECT * FROM documents ORDER BY id DESC")
    fun observeDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents")
    suspend fun getDocumentsOnce(): List<DocumentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(doc: DocumentEntity): Long

    @Update
    suspend fun updateDocument(doc: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteDocumentById(id: Long)

    @Query("DELETE FROM documents WHERE isExample = 1")
    suspend fun deleteExampleDocuments()

    @Query("DELETE FROM documents")
    suspend fun deleteAllDocuments()

    @Transaction
    suspend fun clearAllExampleData() {
        deleteExampleFuelLogs()
        deleteExampleServiceLogs()
        deleteExampleReminders()
        deleteExampleIssues()
        deleteExampleTrips()
        deleteExampleDailyCheckIns()
        deleteExampleExpenses()
        deleteExampleDocuments()
        deleteExampleBikeProfile()
    }

    @Transaction
    suspend fun clearAllData() {
        deleteAllFuelLogs()
        deleteAllServiceLogs()
        deleteAllReminders()
        deleteAllIssues()
        deleteAllTrips()
        deleteAllDailyCheckIns()
        deleteAllExpenses()
        deleteAllDocuments()
        deleteBikeProfile()
    }
}
