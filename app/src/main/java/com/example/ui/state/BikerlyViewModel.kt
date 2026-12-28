package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BikeProfile
import com.example.data.BikerlyDatabase
import com.example.data.BikerlyRepository
import com.example.data.DailyCheckInEntity
import com.example.data.DocumentEntity
import com.example.data.ExpenseEntity
import com.example.data.FuelLogEntity
import com.example.data.IssueEntity
import com.example.data.MaintenanceReminderEntity
import com.example.data.PreferencesManager
import com.example.data.PrivateImageStorage
import com.example.data.ServiceLogEntity
import com.example.data.TripEntity
import com.example.domain.BikerlyCalculator
import com.example.domain.FuelSummary
import com.example.domain.MonthlyExpensesSummary
import com.example.domain.ReminderStatus
import com.example.domain.TodayGpsSummary
import com.example.domain.TripsOverview
import com.example.gps.GpxImporter
import com.example.gps.TripRecordingStateHolder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class SelectedMonth(val year: Int, val monthZeroIndexed: Int) {
    fun previous(): SelectedMonth =
        if (monthZeroIndexed == 0) SelectedMonth(year - 1, 11) else SelectedMonth(year, monthZeroIndexed - 1)

    fun next(): SelectedMonth =
        if (monthZeroIndexed == 11) SelectedMonth(year + 1, 0) else SelectedMonth(year, monthZeroIndexed + 1)
}

data class BikerlyUiState(
    val isLoading: Boolean = true,
    val onboardingComplete: Boolean = false,
    val bike: BikeProfile? = null,
    val bikes: List<BikeProfile> = emptyList(),
    val bikePhotoPath: String? = null,
    val fuelLogs: List<FuelLogEntity> = emptyList(),
    val serviceLogs: List<ServiceLogEntity> = emptyList(),
    val reminders: List<MaintenanceReminderEntity> = emptyList(),
    val issues: List<IssueEntity> = emptyList(),
    val trips: List<TripEntity> = emptyList(),
    val dailyCheckIns: List<DailyCheckInEntity> = emptyList(),
    val manualExpenses: List<ExpenseEntity> = emptyList(),
    val documents: List<DocumentEntity> = emptyList(),
    val fuelSummary: FuelSummary = BikerlyCalculator.computeFuelSummary(null, emptyList(), emptyList(), emptyList()),
    val tripsOverview: TripsOverview = BikerlyCalculator.computeTripsOverview(emptyList()),
    val todayGpsSummary: TodayGpsSummary? = null,
    val reminderStatuses: List<ReminderStatus> = emptyList(),
    val currentMonthExpenses: MonthlyExpensesSummary = BikerlyCalculator.computeMonthlyExpenses(2026, 11, emptyList(), emptyList(), emptyList()),
    val selectedMonth: SelectedMonth = currentMonth(),
    val selectedMonthExpenses: MonthlyExpensesSummary = BikerlyCalculator.computeMonthlyExpenses(2026, 11, emptyList(), emptyList(), emptyList()),
    val hasExampleData: Boolean = false,
    val statusMessage: String? = null
)

fun currentMonth(): SelectedMonth {
    val c = Calendar.getInstance()
    return SelectedMonth(c.get(Calendar.YEAR), c.get(Calendar.MONTH))
}

class BikerlyViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: BikerlyRepository

    private val _selectedMonth = MutableStateFlow(currentMonth())
    private val _statusMessage = MutableStateFlow<String?>(null)

    init {
        val db = BikerlyDatabase.getInstance(application)
        val prefs = PreferencesManager(application)
        val storage = PrivateImageStorage(application)
        repository = BikerlyRepository(db.bikerlyDao(), prefs, storage)
    }

    private val coreDataFlow = combine(
        combine(repository.onboardingComplete, repository.bikeProfile, repository.bikes, repository.fuelLogs, repository.serviceLogs) { onboarding, bike, bikes, fuel, services ->
            CoreData(onboarding, bike, bikes, fuel, services, emptyList())
        },
        repository.reminders
    ) { core, reminders -> core.copy(reminders = reminders) }

    private val extraDataFlow = combine(
        repository.issues,
        repository.trips,
        repository.dailyCheckIns,
        repository.expenses,
        repository.documents
    ) { issues, trips, checkIns, expenses, docs ->
        ExtraData(issues, trips, checkIns, expenses, docs)
    }

    val uiState: StateFlow<BikerlyUiState> = combine(
        coreDataFlow,
        extraDataFlow,
        _selectedMonth,
        _statusMessage,
        repository.bikePhotoPath
    ) { core, extra, selMonth, message, bikePhoto ->
        val fuelSummary = BikerlyCalculator.computeFuelSummary(
            bike = core.bike,
            logsDesc = core.fuelLogs,
            services = core.serviceLogs,
            expenses = extra.expenses,
            trips = extra.trips,
            checkIns = extra.checkIns
        )
        val tripsOverview = BikerlyCalculator.computeTripsOverview(extra.trips)
        val todayGps = BikerlyCalculator.computeTodayGpsSummary(extra.trips)

        val odo = core.bike?.odometerKm ?: 0.0
        val reminderStatuses = core.reminders
            .filter { it.isActive }
            .map { BikerlyCalculator.evaluateReminder(it, odo) }

        val nowMonth = currentMonth()
        val currentMonthExp = BikerlyCalculator.computeMonthlyExpenses(
            nowMonth.year, nowMonth.monthZeroIndexed,
            core.fuelLogs, core.serviceLogs, extra.expenses
        )
        val selectedMonthExp = BikerlyCalculator.computeMonthlyExpenses(
            selMonth.year, selMonth.monthZeroIndexed,
            core.fuelLogs, core.serviceLogs, extra.expenses
        )

        val hasExamples = (core.bike?.isExample == true) ||
            core.fuelLogs.any { it.isExample } ||
            core.serviceLogs.any { it.isExample } ||
            core.reminders.any { it.isExample } ||
            extra.issues.any { it.isExample } ||
            extra.trips.any { it.isExample } ||
            extra.checkIns.any { it.isExample } ||
            extra.expenses.any { it.isExample } ||
            extra.documents.any { it.isExample }

        BikerlyUiState(
            isLoading = false,
            onboardingComplete = core.onboardingComplete && core.bike != null,
            bike = core.bike,
            bikePhotoPath = bikePhoto,
            fuelLogs = core.fuelLogs,
            serviceLogs = core.serviceLogs,
            reminders = core.reminders,
            issues = extra.issues,
            trips = extra.trips,
            dailyCheckIns = extra.checkIns,
            manualExpenses = extra.expenses,
            documents = extra.documents,
            fuelSummary = fuelSummary,
            tripsOverview = tripsOverview,
            todayGpsSummary = todayGps,
            reminderStatuses = reminderStatuses,
            currentMonthExpenses = currentMonthExp,
            selectedMonth = selMonth,
            selectedMonthExpenses = selectedMonthExp,
            hasExampleData = hasExamples,
            statusMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BikerlyUiState(isLoading = true)
    )

    private data class CoreData(
        val onboardingComplete: Boolean,
        val bike: BikeProfile?,
        val bikes: List<BikeProfile>,
        val fuelLogs: List<FuelLogEntity>,
        val serviceLogs: List<ServiceLogEntity>,
        val reminders: List<MaintenanceReminderEntity>
    )

    private data class ExtraData(
        val issues: List<IssueEntity>,
        val trips: List<TripEntity>,
        val checkIns: List<DailyCheckInEntity>,
        val expenses: List<ExpenseEntity>,
        val documents: List<DocumentEntity>
    )

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun selectPreviousMonth() {
        _selectedMonth.value = _selectedMonth.value.previous()
    }

    fun selectNextMonth() {
        _selectedMonth.value = _selectedMonth.value.next()
    }

    fun completeOnboarding(bike: BikeProfile, firstFuel: FuelLogEntity?) {
        viewModelScope.launch {
            repository.saveBikeProfile(bike.copy(id = if (bike.id==0) 1 else bike.id, isExample = false)); repository.setActiveBike(if (bike.id==0) 1 else bike.id)
            if (firstFuel != null) {
                repository.saveFuelLog(firstFuel.copy(isExample = false), bumpOdometer = true)
            }
            repository.setOnboardingComplete(true)
            _statusMessage.value = "Moto registrada"
        }
    }

    fun saveBikeProfile(profile: BikeProfile) {
        viewModelScope.launch {
            repository.saveBikeProfile(profile.copy(isExample = false))
            _statusMessage.value = "Perfil actualizado"
        }
    }

    fun addBike() { viewModelScope.launch { repository.addBike(); _statusMessage.value = "Nueva moto agregada. Completa su perfil." } }
    fun switchBike(id: Int) { viewModelScope.launch { repository.setActiveBike(id); _statusMessage.value = "Moto activa cambiada" } }

    fun saveBikePhoto(uri: android.net.Uri, zoom: Float) {
        viewModelScope.launch {
            _statusMessage.value = if (repository.saveBikePhoto(uri, zoom)) "Foto de tu moto guardada" else "No pudimos guardar la foto. Tu perfil sigue como estaba; inténtalo de nuevo cuando quieras."
        }
    }

    fun updateOdometer(newKm: Double) {
        viewModelScope.launch {
            repository.updateOdometer(newKm)
            _statusMessage.value = "Odómetro guardado. Gracias por mantenerlo al día."
        }
    }

    fun saveFuelLog(log: FuelLogEntity) {
        viewModelScope.launch {
            repository.saveFuelLog(log, bumpOdometer = true)
            _statusMessage.value = if (log.id == 0L) "Carga guardada. Tu historial quedó actualizado." else "Carga actualizada. Todo quedó guardado."
        }
    }

    fun setFuelFloatReliable(reliable: Boolean) {
        viewModelScope.launch {
            val bike = uiState.value.bike ?: return@launch
            repository.saveBikeProfile(bike.copy(fuelFloatReliable = reliable))
            _statusMessage.value = if (reliable) "Flotador marcado como confiable" else "Flotador marcado como no confiable; usaremos solo estimación lleno a lleno"
        }
    }

    fun deleteFuelLog(id: Long) {
        viewModelScope.launch {
            repository.deleteFuelLog(id)
            _statusMessage.value = "Carga eliminada"
        }
    }

    fun saveServiceLog(log: ServiceLogEntity, pendingImageUri: Uri? = null) {
        viewModelScope.launch {
            val path = if (pendingImageUri != null) {
                repository.savePickedImage(pendingImageUri, "receipts") ?: log.receiptImagePath
            } else {
                log.receiptImagePath
            }
            repository.saveServiceLog(log.copy(receiptImagePath = path), bumpOdometer = true)
            _statusMessage.value = if (log.id == 0L) "Servicio guardado. Ya forma parte de tu historial." else "Servicio actualizado. Todo quedó guardado."
        }
    }

    fun deleteServiceLog(log: ServiceLogEntity) {
        viewModelScope.launch {
            repository.deleteServiceLog(log)
            _statusMessage.value = "Servicio eliminado"
        }
    }

    fun saveReminder(reminder: MaintenanceReminderEntity) {
        viewModelScope.launch {
            repository.saveReminder(reminder)
            _statusMessage.value = if (reminder.id == 0L) "Recordatorio creado" else "Recordatorio actualizado"
        }
    }

    fun markReminderDone(reminder: MaintenanceReminderEntity) {
        viewModelScope.launch {
            val currentOdo = uiState.value.bike?.odometerKm ?: 0.0
            val nextKm = reminder.intervalKm?.let { currentOdo + it }
            val updated = reminder.copy(
                lastDoneKm = if (reminder.intervalKm != null) currentOdo else reminder.lastDoneKm,
                lastDoneDateMillis = System.currentTimeMillis(),
                nextDueKm = nextKm ?: reminder.nextDueKm,
                nextDueDateMillis = if (reminder.nextDueDateMillis != null) {
                    System.currentTimeMillis() + (reminder.intervalDays ?: 30).toLong() * 86_400_000L
                } else null
            )
            repository.saveReminder(updated)
            _statusMessage.value = "Mantenimiento registrado como realizado"
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            repository.deleteReminder(id)
            _statusMessage.value = "Recordatorio eliminado"
        }
    }

    fun saveIssue(issue: IssueEntity) {
        viewModelScope.launch {
            repository.saveIssue(issue)
            _statusMessage.value = if (issue.id == 0L) "Incidencia abierta" else "Incidencia actualizada"
        }
    }

    fun toggleIssueResolved(issue: IssueEntity) {
        viewModelScope.launch {
            repository.toggleIssueResolved(issue)
            _statusMessage.value = if (!issue.isResolved) "Marcada como resuelta" else "Reabierta"
        }
    }

    fun deleteIssue(id: Long) {
        viewModelScope.launch {
            repository.deleteIssue(id)
            _statusMessage.value = "Incidencia eliminada"
        }
    }

    fun saveTrip(trip: TripEntity) {
        viewModelScope.launch {
            repository.saveTrip(trip)
            _statusMessage.value = if (trip.id == 0L) "Viaje guardado. Puedes verlo en tu historial." else "Viaje actualizado. Todo quedó guardado."
        }
    }

    fun confirmTripOdometer(tripId: Long, correctedOdometerKm: Double, suggestedOdometerKm: Double) {
        viewModelScope.launch {
            repository.confirmTripOdometer(tripId, correctedOdometerKm, suggestedOdometerKm)
            TripRecordingStateHolder.clearPendingOdometer()
            _statusMessage.value = "Odómetro confirmado. Viaje cerrado sin pendientes."
        }
    }

    fun dismissTripOdometerConfirmation() {
        TripRecordingStateHolder.clearPendingOdometer()
    }

    fun deleteTrip(id: Long) {
        viewModelScope.launch {
            repository.deleteTrip(id)
            _statusMessage.value = "Viaje eliminado"
        }
    }

    fun importGpxTrip(uri: Uri) {
        viewModelScope.launch {
            val summary = uiState.value.fuelSummary
            val costPerKm = summary.costPerKmTotal ?: ((summary.lastPricePerLiter ?: 24.0) / 30.0)
            val result = GpxImporter.importFromUri(getApplication(), uri, costPerKm)
            result.onSuccess { imported ->
                repository.saveTrip(imported.trip)
                _statusMessage.value = "GPX importado (${imported.pointCount} puntos)"
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "No pudimos leer ese GPX. Tus viajes siguen como estaban; prueba con otro archivo cuando quieras."
            }
        }
    }

    fun saveDailyCheckIn(checkIn: DailyCheckInEntity) {
        viewModelScope.launch {
            repository.saveDailyCheckIn(checkIn, bumpOdometer = true)
            _statusMessage.value = "Cierre del día guardado. Con eso basta por hoy."
        }
    }

    fun saveExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.saveExpense(expense)
            _statusMessage.value = if (expense.id == 0L) "Gasto guardado. Ya se sumó a tus cuentas." else "Gasto actualizado. Todo quedó guardado."
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.deleteExpense(id)
            _statusMessage.value = "Gasto eliminado"
        }
    }

    fun saveDocument(doc: DocumentEntity, pendingImageUri: Uri? = null) {
        viewModelScope.launch {
            val path = if (pendingImageUri != null) {
                repository.savePickedImage(pendingImageUri, "documents") ?: doc.imagePath
            } else {
                doc.imagePath
            }
            repository.saveDocument(doc.copy(imagePath = path))
            _statusMessage.value = if (doc.id == 0L) "Documento guardado" else "Documento actualizado"
        }
    }

    fun deleteDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.deleteDocument(doc)
            _statusMessage.value = "Documento eliminado"
        }
    }

    fun clearExampleData() {
        viewModelScope.launch {
            repository.clearExampleData()
            _statusMessage.value = "Datos de ejemplo eliminados"
        }
    }

    fun exportBackup(uri: Uri) {
        _statusMessage.value = "Guardando respaldo…"
        viewModelScope.launch {
            runCatching {
                val json = repository.exportBackupJson()
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt")?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("No se pudo abrir el destino")
                }
            }.onSuccess { _statusMessage.value = "Respaldo guardado" }
                .onFailure { _statusMessage.value = "No pudimos guardar el respaldo. Tus datos siguen en la app; inténtalo de nuevo cuando quieras." }
        }
    }

    fun importBackup(uri: Uri) {
        _statusMessage.value = "Restaurando respaldo…"
        viewModelScope.launch {
            runCatching {
                val text = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        input.readBytes().toString(Charsets.UTF_8)
                    } ?: error("No se pudo abrir el archivo")
                }
                repository.importBackupJson(text)
            }.onSuccess { _statusMessage.value = "Respaldo restaurado" }
                .onFailure { _statusMessage.value = it.message ?: "No pudimos restaurar ese respaldo. Tus datos actuales no se tocaron." }
        }
    }

    suspend fun exportBackupJsonText(): String = repository.exportBackupJson()

    suspend fun importBackupJsonText(text: String) {
        repository.importBackupJson(text)
        _statusMessage.value = "Respaldo de Drive restaurado"
    }

    fun showStatus(message: String) {
        _statusMessage.value = message
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllData()
            _statusMessage.value = "Todos los datos locales fueron borrados"
        }
    }
}
