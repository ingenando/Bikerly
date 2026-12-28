package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.DocumentEntity
import com.example.data.ExpenseEntity
import com.example.data.FuelLogEntity
import com.example.data.IssueEntity
import com.example.data.MaintenanceReminderEntity
import com.example.data.ReminderType
import com.example.data.ServiceLogEntity
import com.example.data.TripEntity
import android.content.Context
import com.example.gps.TripRecordingStateHolder
import com.example.logging.AppLog
import com.example.ui.components.AmbientOledBackdrop
import com.example.ui.components.BikerlyTab
import com.example.ui.components.NxNavigationBar
import com.example.ui.components.NxConfirmDialog
import com.example.ui.screens.BikeProfileScreen
import com.example.ui.screens.DocumentVaultScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.FuelScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TripDetailScreen
import com.example.ui.screens.TripsScreen
import com.example.ui.screens.TutorialScreen
import com.example.ui.sheets.DailyCheckInSheet
import com.example.ui.sheets.DocumentSheet
import com.example.ui.sheets.ExpenseSheet
import com.example.ui.sheets.FuelLogSheet
import com.example.ui.sheets.FullScreenImageViewer
import com.example.ui.sheets.IssueSheet
import com.example.ui.sheets.OdometerSheet
import com.example.ui.sheets.ReminderSheet
import com.example.ui.sheets.ServiceLogSheet
import com.example.ui.sheets.TripSheet
import com.example.ui.state.BikerlyViewModel
import com.example.ui.theme.NxSurfaceElevated
import com.example.ui.theme.NxBlue
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay

private sealed interface SubScreen {
    data object None : SubScreen
    data object Expenses : SubScreen
    data object DocumentVault : SubScreen
    data object BikeProfile : SubScreen
    data class TripDetail(val tripId: Long) : SubScreen
}

private sealed interface ActiveSheet {
    data object None : ActiveSheet
    data object Odometer : ActiveSheet
    data object DailyCheckIn : ActiveSheet
    data class Fuel(val existing: FuelLogEntity?) : ActiveSheet
    data class Service(val existing: ServiceLogEntity?) : ActiveSheet
    data class Reminder(val existing: MaintenanceReminderEntity?, val initialType: ReminderType) : ActiveSheet
    data class Issue(val existing: IssueEntity?) : ActiveSheet
    data class Trip(val existing: TripEntity?) : ActiveSheet
    data class Expense(val existing: ExpenseEntity?) : ActiveSheet
    data class Document(val existing: DocumentEntity?) : ActiveSheet
}


private val tabSaver = Saver<BikerlyTab, String>(save = { it.name }, restore = { name -> runCatching { BikerlyTab.valueOf(name) }.getOrDefault(BikerlyTab.HOME) })
private val subScreenSaver = Saver<SubScreen, String>(
    save = { screen -> when (screen) {
        SubScreen.None -> "none"; SubScreen.Expenses -> "expenses"; SubScreen.DocumentVault -> "vault"; SubScreen.BikeProfile -> "profile"; is SubScreen.TripDetail -> "trip:${screen.tripId}"
    } },
    restore = { value -> when {
        value == "expenses" -> SubScreen.Expenses
        value == "vault" -> SubScreen.DocumentVault
        value == "profile" -> SubScreen.BikeProfile
        value.startsWith("trip:") -> value.removePrefix("trip:").toLongOrNull()?.let { SubScreen.TripDetail(it) } ?: SubScreen.None
        else -> SubScreen.None
    } }
)

@Composable
fun BikerlyApp(vm: BikerlyViewModel = viewModel(), shortcutAction: String? = null, onShortcutConsumed: () -> Unit = {}, openUpdates: Boolean = false, onOpenUpdatesConsumed: () -> Unit = {}, appearanceMode: String = "oled", onAppearanceChange: (String) -> Unit = {}) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val recordingState by TripRecordingStateHolder.state.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable(stateSaver = tabSaver) { mutableStateOf(BikerlyTab.HOME) }
    var subScreen by rememberSaveable(stateSaver = subScreenSaver) { mutableStateOf<SubScreen>(SubScreen.None) }
    var activeSheet by remember { mutableStateOf<ActiveSheet>(ActiveSheet.None) }
    var viewerImagePath by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteConfirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    val context = LocalContext.current
    val tutorialPrefs = remember { context.getSharedPreferences("copiloto_nx", Context.MODE_PRIVATE) }
    var tutorialSeen by remember { mutableStateOf(tutorialPrefs.getBoolean("tutorial_seen", false)) }

    // Back always pops the innermost visible layer first; only Inicio with
    // nothing open lets Android close the app.
    BackHandler(
        enabled = state.onboardingComplete && tutorialSeen &&
            (viewerImagePath != null || deleteConfirm != null || activeSheet != ActiveSheet.None ||
                subScreen != SubScreen.None || selectedTab != BikerlyTab.HOME)
    ) {
        when {
            viewerImagePath != null -> viewerImagePath = null
            deleteConfirm != null -> deleteConfirm = null
            activeSheet != ActiveSheet.None -> activeSheet = ActiveSheet.None
            subScreen != SubScreen.None -> subScreen = SubScreen.None
            selectedTab == BikerlyTab.RECORDING -> selectedTab = BikerlyTab.TRIPS
            selectedTab != BikerlyTab.HOME -> selectedTab = BikerlyTab.HOME
        }
    }

    LaunchedEffect(selectedTab, subScreen, activeSheet) {
        val sub = when (subScreen) {
            SubScreen.None -> "ninguna"
            SubScreen.Expenses -> "gastos"
            SubScreen.DocumentVault -> "boveda"
            SubScreen.BikeProfile -> "perfil_moto"
            is SubScreen.TripDetail -> "detalle_viaje"
        }
        val sheet = activeSheet.javaClass.simpleName
        AppLog.log("navegacion", "pestana=${selectedTab.name} subpantalla=$sub hoja=$sheet")
    }

    LaunchedEffect(state.statusMessage) {
        if (state.statusMessage != null) {
            delay(3600)
            vm.clearStatusMessage()
        }
    }

    LaunchedEffect(openUpdates, state.onboardingComplete, tutorialSeen) {
        if (openUpdates && state.onboardingComplete && tutorialSeen) {
            subScreen = SubScreen.None
            selectedTab = BikerlyTab.SETTINGS
        }
    }

    LaunchedEffect(shortcutAction, state.onboardingComplete, tutorialSeen) {
        if (shortcutAction != null && state.onboardingComplete && tutorialSeen) {
            subScreen = SubScreen.None
            when (shortcutAction) {
                "fuel" -> { selectedTab = BikerlyTab.FUEL; activeSheet = ActiveSheet.Fuel(null) }
                "expense" -> { selectedTab = BikerlyTab.HOME; activeSheet = ActiveSheet.Expense(null) }
                "trip" -> { selectedTab = BikerlyTab.TRIPS }
                "stations" -> { selectedTab = BikerlyTab.FUEL }
            }
            onShortcutConsumed()
        }
    }

    if (state.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OledBlack),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = NxBlue)
        }
        return
    }

    if (!state.onboardingComplete) {
        OnboardingScreen(
            onComplete = { bike, firstFuel -> vm.completeOnboarding(bike, firstFuel) },
            onRestoreBackup = { uri -> vm.importBackup(uri) }
        )
        return
    }

    if (!tutorialSeen) {
        TutorialScreen(
            onDone = { skipped ->
                tutorialPrefs.edit().putBoolean("tutorial_seen", true).apply()
                tutorialSeen = true
                AppLog.log("tutorial", if (skipped) "saltado en primera apertura" else "completado en primera apertura")
            }
        )
        return
    }

    val defaultOdo = state.bike?.odometerKm ?: 0.0
    val defaultCostPerKm = state.fuelSummary.costPerKmTotal ?: 1.3

    AmbientOledBackdrop {
        AnimatedContent(
            targetState = subScreen,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "subScreenTransition"
        ) { currentSub ->
            when (currentSub) {
                SubScreen.Expenses -> ExpensesScreen(
                    state = state,
                    onBack = { subScreen = SubScreen.None },
                    onPrevMonth = vm::selectPreviousMonth,
                    onNextMonth = vm::selectNextMonth,
                    onAddExpense = { activeSheet = ActiveSheet.Expense(null) },
                    onEditManualExpense = { activeSheet = ActiveSheet.Expense(it) },
                    onDeleteManualExpense = { id ->
                        deleteConfirm = "Eliminar este gasto" to { vm.deleteExpense(id) }
                    }
                )
                SubScreen.DocumentVault -> DocumentVaultScreen(
                    state = state,
                    onBack = { subScreen = SubScreen.None },
                    onAddDocument = { activeSheet = ActiveSheet.Document(null) },
                    onEditDocument = { activeSheet = ActiveSheet.Document(it) },
                    onDeleteDocument = { doc ->
                        deleteConfirm = "Eliminar \"${doc.title}\"" to { vm.deleteDocument(doc) }
                    },
                    onViewImage = { path -> viewerImagePath = path }
                )
                SubScreen.BikeProfile -> BikeProfileScreen(
                    bike = state.bike,
                    bikes = state.bikes,
                    onAddBike = vm::addBike,
                    onSwitchBike = vm::switchBike,
                    bikePhotoPath = state.bikePhotoPath,
                    onBack = { subScreen = SubScreen.None },
                    onSave = vm::saveBikeProfile,
                    onSavePhoto = vm::saveBikePhoto
                )
                is SubScreen.TripDetail -> {
                    val liveTrip = state.trips.firstOrNull { it.id == currentSub.tripId }
                    if (liveTrip == null) {
                        subScreen = SubScreen.None
                    } else {
                        TripDetailScreen(
                            trip = liveTrip,
                            onBack = { subScreen = SubScreen.None },
                            onUpdateTrip = vm::saveTrip,
                            onDeleteTrip = { trip ->
                                deleteConfirm = "Eliminar este viaje" to {
                                    vm.deleteTrip(trip.id)
                                    subScreen = SubScreen.None
                                }
                            }
                        )
                    }
                }
                SubScreen.None -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                                (slideInHorizontally(animationSpec = tween(260)) { width -> direction * width / 5 } +
                                    fadeIn(animationSpec = tween(220))) togetherWith
                                    (slideOutHorizontally(animationSpec = tween(220)) { width -> -direction * width / 5 } +
                                        fadeOut(animationSpec = tween(180)))
                            },
                            label = "tabTransition"
                        ) { tab ->
                            when (tab) {
                                BikerlyTab.HOME -> HomeScreen(
                                    state = state,
                                    recordingState = recordingState,
                                    onEditOdometer = { activeSheet = ActiveSheet.Odometer },
                                    onQuickFuel = { activeSheet = ActiveSheet.Fuel(null) },
                                    onQuickService = { activeSheet = ActiveSheet.Service(null) },
                                    onQuickExpense = { activeSheet = ActiveSheet.Expense(null) },
                                    onStartOrOpenTrip = { selectedTab = BikerlyTab.RECORDING },
                                    onOpenDailyCheckIn = { activeSheet = ActiveSheet.DailyCheckIn },
                                    onOpenServices = { selectedTab = BikerlyTab.SERVICES },
                                    onOpenExpenses = { subScreen = SubScreen.Expenses },
                                    onOpenProfile = { subScreen = SubScreen.BikeProfile },
                                    onClearExamples = {
                                        deleteConfirm = "Borrar solo los datos marcados como Ejemplo" to vm::clearExampleData
                                    }
                                )
                                BikerlyTab.FUEL -> FuelScreen(
                                    state = state,
                                    onAddFuel = { activeSheet = ActiveSheet.Fuel(null) },
                                    onEditFuel = { activeSheet = ActiveSheet.Fuel(it) },
                                    onDeleteFuel = { fuel ->
                                        deleteConfirm = "Eliminar esta carga de gasolina" to { vm.deleteFuelLog(fuel.id) }
                                    },
                                    onClearExamples = {
                                        deleteConfirm = "Borrar solo los datos marcados como Ejemplo" to vm::clearExampleData
                                    },
                                    onFuelFloatReliableChange = vm::setFuelFloatReliable
                                )
                                BikerlyTab.TRIPS, BikerlyTab.RECORDING -> TripsScreen(
                                    state = state,
                                    recordingState = recordingState,
                                    onOpenTripDetail = { trip -> subScreen = SubScreen.TripDetail(trip.id) },
                                    onAddManualTrip = { activeSheet = ActiveSheet.Trip(null) },
                                    onImportGpx = vm::importGpxTrip,
                                    onClearExamples = {
                                        deleteConfirm = "Borrar solo los datos marcados como Ejemplo" to vm::clearExampleData
                                    },
                                    onConfirmOdometer = vm::confirmTripOdometer,
                                    onDismissOdometerConfirmation = vm::dismissTripOdometerConfirmation,
                                    recordingFocus = tab == BikerlyTab.RECORDING
                                )
                                BikerlyTab.SERVICES -> ServicesScreen(
                                    state = state,
                                    onAddService = { activeSheet = ActiveSheet.Service(null) },
                                    onEditService = { activeSheet = ActiveSheet.Service(it) },
                                    onDeleteService = { svc ->
                                        deleteConfirm = "Eliminar este servicio" to { vm.deleteServiceLog(svc) }
                                    },
                                    onViewReceiptImage = { path -> viewerImagePath = path },
                                    onAddReminder = { type -> activeSheet = ActiveSheet.Reminder(null, type) },
                                    onEditReminder = { r ->
                                        val type = runCatching { ReminderType.valueOf(r.type) }.getOrDefault(ReminderType.KM)
                                        activeSheet = ActiveSheet.Reminder(r, type)
                                    },
                                    onMarkReminderDone = vm::markReminderDone,
                                    onDeleteReminder = { r ->
                                        deleteConfirm = "Eliminar recordatorio \"${r.title}\"" to { vm.deleteReminder(r.id) }
                                    },
                                    onAddIssue = { activeSheet = ActiveSheet.Issue(null) },
                                    onEditIssue = { activeSheet = ActiveSheet.Issue(it) },
                                    onToggleIssueResolved = vm::toggleIssueResolved,
                                    onDeleteIssue = { iss ->
                                        deleteConfirm = "Eliminar incidencia \"${iss.title}\"" to { vm.deleteIssue(iss.id) }
                                    },
                                    onClearExamples = {
                                        deleteConfirm = "Borrar solo los datos marcados como Ejemplo" to vm::clearExampleData
                                    }
                                )
                                BikerlyTab.SETTINGS -> SettingsScreen(
                                    state = state,
                                    onOpenBikeProfile = { subScreen = SubScreen.BikeProfile },
                                    onOpenDocumentVault = { subScreen = SubScreen.DocumentVault },
                                    onOpenExpenses = { subScreen = SubScreen.Expenses },

                                    onClearExampleData = vm::clearExampleData,
                                    onResetAllData = vm::resetAllData,
                                    onExportBackup = vm::exportBackup,
                                    onImportBackup = vm::importBackup,
                                    onExportBackupJson = vm::exportBackupJsonText,
                                    onImportBackupJson = vm::importBackupJsonText,
                                    onShowStatus = vm::showStatus,
                                    appearanceMode = appearanceMode,
                                    onAppearanceChange = onAppearanceChange,
                                    openUpdatesRequest = openUpdates,
                                    onOpenUpdatesConsumed = onOpenUpdatesConsumed
                                )
                            }
                        }

                        NxNavigationBar(
                            selectedTab = if (selectedTab == BikerlyTab.RECORDING) BikerlyTab.TRIPS else selectedTab,
                            onTabSelected = { selectedTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.statusMessage != null,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (subScreen == SubScreen.None) 92.dp else 28.dp)
        ) {
            state.statusMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = NxSurfaceElevated,
                    shadowElevation = 10.dp,
                    modifier = Modifier.padding(horizontal = 20.dp).widthIn(max = 520.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = NxBlue
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = recordingState.isSavingTrip,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OledBlack.copy(alpha = 0.94f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("trip_saving_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = NxBlue,
                        strokeWidth = 5.dp,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = "Guardando viaje…",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Estamos calculando la ruta y la distancia. No cierres la app; en un momento te confirmamos que quedó guardado.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        viewerImagePath?.let { path ->
            FullScreenImageViewer(
                path = path,
                onClose = { viewerImagePath = null }
            )
        }
    }

    when (val sheet = activeSheet) {
        ActiveSheet.None -> Unit
        ActiveSheet.Odometer -> OdometerSheet(
            currentOdometerKm = defaultOdo,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = vm::updateOdometer
        )
        ActiveSheet.DailyCheckIn -> DailyCheckInSheet(
            currentOdometerKm = defaultOdo,
            todayGps = state.todayGpsSummary,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = { checkIn, openFuelAfter ->
                vm.saveDailyCheckIn(checkIn)
                activeSheet = if (openFuelAfter) ActiveSheet.Fuel(null) else ActiveSheet.None
            }
        )
        is ActiveSheet.Fuel -> FuelLogSheet(
            existing = sheet.existing,
            defaultOdometer = defaultOdo,
            defaultPrice = state.fuelSummary.lastPricePerLiter,
            favoriteStations = state.fuelLogs.map { it.stationName.trim() }.filter { it.isNotEmpty() }.distinct(),
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = vm::saveFuelLog
        )
        is ActiveSheet.Service -> ServiceLogSheet(
            existing = sheet.existing,
            defaultOdometer = defaultOdo,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = vm::saveServiceLog
        )
        is ActiveSheet.Reminder -> ReminderSheet(
            existing = sheet.existing,
            initialType = sheet.initialType,
            currentOdometer = defaultOdo,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = vm::saveReminder
        )
        is ActiveSheet.Issue -> IssueSheet(
            existing = sheet.existing,
            currentOdometer = defaultOdo,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = vm::saveIssue
        )
        is ActiveSheet.Trip -> TripSheet(
            existing = sheet.existing,
            defaultCostPerKm = defaultCostPerKm,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = vm::saveTrip
        )
        is ActiveSheet.Expense -> ExpenseSheet(
            existing = sheet.existing,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = vm::saveExpense
        )
        is ActiveSheet.Document -> DocumentSheet(
            existing = sheet.existing,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = vm::saveDocument
        )
    }

    deleteConfirm?.let { (message, action) ->
        NxConfirmDialog(
            title = "Confirmar eliminación",
            message = "¿Deseas $message?",
            confirmLabel = "Eliminar",
            isDestructive = true,
            onConfirm = {
                action()
                deleteConfirm = null
            },
            onDismiss = { deleteConfirm = null }
        )
    }
}
