package com.example.ui

import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.BuildConfig
import com.example.data.DocumentEntity
import com.example.data.ExpenseEntity
import com.example.data.FuelLogEntity
import com.example.data.IssueEntity
import com.example.data.MaintenanceReminderEntity
import com.example.data.ReminderType
import com.example.data.ServiceLogEntity
import com.example.data.TripEntity
import com.example.domain.Formatters
import com.example.gps.TripRecordingStateHolder
import com.example.logging.AppLog
import com.example.ui.components.AmbientOledBackdrop
import com.example.ui.components.BikerlyTab
import com.example.ui.components.NxConfirmDialog
import com.example.ui.components.NxHeroNumberField
import com.example.ui.components.NxIconBadge
import com.example.ui.components.NxMarkdownText
import com.example.ui.components.NxNavigationBar
import com.example.ui.components.NxWavyCircularProgressIndicator
import com.example.ui.components.PrimaryNxButton
import com.example.ui.components.SecondaryNxButton
import com.example.ui.components.StatusPill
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
import com.example.ui.theme.HomeCardConfig
import com.example.ui.theme.HomeCustomizationStore
import com.example.ui.theme.HomeLayoutStyle
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxBlueSoft
import com.example.ui.theme.NxMint
import com.example.ui.theme.NxMintSoft
import com.example.ui.theme.NxSurfaceElevated
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SpeedometerDefaults
import com.example.ui.theme.SpeedometerStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.update.ReleaseEntry
import com.example.update.ReleaseNotesStore
import com.example.widget.WidgetDataStore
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

private sealed interface FinishTripOverlayStep {
    data object Saving : FinishTripOverlayStep
    data class ConfirmOdometer(
        val tripId: Long,
        val suggestedOdometerKm: Double,
        val gpsDistanceKm: Double,
        val gpsReliable: Boolean
    ) : FinishTripOverlayStep
}

private val tabSaver = Saver<BikerlyTab, String>(
    save = { it.name },
    restore = { name -> runCatching { BikerlyTab.valueOf(name) }.getOrDefault(BikerlyTab.HOME) }
)
private val subScreenSaver = Saver<SubScreen, String>(
    save = { screen ->
        when (screen) {
            SubScreen.None -> "none"
            SubScreen.Expenses -> "expenses"
            SubScreen.DocumentVault -> "vault"
            SubScreen.BikeProfile -> "profile"
            is SubScreen.TripDetail -> "trip:${screen.tripId}"
        }
    },
    restore = { value ->
        when {
            value == "expenses" -> SubScreen.Expenses
            value == "vault" -> SubScreen.DocumentVault
            value == "profile" -> SubScreen.BikeProfile
            value.startsWith("trip:") -> value.removePrefix("trip:").toLongOrNull()?.let { SubScreen.TripDetail(it) } ?: SubScreen.None
            else -> SubScreen.None
        }
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BikerlyApp(
    vm: BikerlyViewModel = viewModel(),
    shortcutAction: String? = null,
    onShortcutConsumed: () -> Unit = {},
    openUpdates: Boolean = false,
    onOpenUpdatesConsumed: () -> Unit = {},
    openRecording: Boolean = false,
    onOpenRecordingConsumed: () -> Unit = {},
    startTripNow: Boolean = false,
    onStartTripNowConsumed: () -> Unit = {},
    appearanceMode: String = "oled",
    onAppearanceChange: (String) -> Unit = {},
    homeLayoutStyle: HomeLayoutStyle = HomeLayoutStyle.DESTACADA,
    onHomeLayoutStyleChange: (HomeLayoutStyle) -> Unit = {},
    homeCardConfigs: List<HomeCardConfig> = HomeCustomizationStore.defaultCardsFor(homeLayoutStyle),
    onHomeCardConfigsChange: (List<HomeCardConfig>) -> Unit = {},
    onResetHomeCardConfigs: () -> Unit = {},
    speedometerStyle: SpeedometerStyle = SpeedometerStyle.ARCO,
    onSpeedometerStyleChange: (SpeedometerStyle) -> Unit = {},
    speedometerMaxKmh: Int = SpeedometerDefaults.DEFAULT_MAX_SPEED_KMH,
    speedometerMaxUserSet: Boolean = false,
    onSpeedometerMaxKmhChange: (Int) -> Unit = {},
    speedLimitKmh: Int = SpeedometerDefaults.DEFAULT_SPEED_LIMIT_KMH,
    onSpeedLimitKmhChange: (Int) -> Unit = {}
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val recordingState by TripRecordingStateHolder.state.collectAsStateWithLifecycle()

    val effectiveSpeedometerMaxKmh = if (speedometerMaxUserSet) {
        SpeedometerDefaults.sanitizeMaxSpeed(speedometerMaxKmh)
    } else {
        SpeedometerDefaults.suggestedMaxSpeed(
            brand = state.bike?.brand,
            model = state.bike?.model,
            displacementCc = state.bike?.displacementCc
        )
    }

    var selectedTab by rememberSaveable(stateSaver = tabSaver) { mutableStateOf(BikerlyTab.HOME) }
    var subScreen by rememberSaveable(stateSaver = subScreenSaver) { mutableStateOf<SubScreen>(SubScreen.None) }
    var activeSheet by remember { mutableStateOf<ActiveSheet>(ActiveSheet.None) }
    var viewerImagePath by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteConfirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var openChangelogRequest by rememberSaveable { mutableStateOf(false) }
    var whatsNewRelease by remember { mutableStateOf<ReleaseEntry?>(null) }
    var autoStartRecording by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val tutorialPrefs = remember { context.getSharedPreferences("copiloto_nx", Context.MODE_PRIVATE) }
    var tutorialSeen by remember { mutableStateOf(tutorialPrefs.getBoolean("tutorial_seen", false)) }

    fun launchOneTapTrip() {
        activeSheet = ActiveSheet.None
        subScreen = SubScreen.None
        selectedTab = BikerlyTab.RECORDING
        if (!recordingState.isRecording) {
            autoStartRecording = true
        }
    }

    // Sincronizar datos reales (odómetro y autonomía) hacia los widgets 2x1 y 2x2
    LaunchedEffect(state.isLoading, state.bike?.odometerKm, state.fuelSummary.estimatedRangeKm) {
        if (!state.isLoading) {
            WidgetDataStore.update(
                context = context,
                odometerKm = state.bike?.odometerKm,
                autonomyKm = state.fuelSummary.estimatedRangeKm
            )
        }
    }

    // One-time "Novedades de esta versión" sheet when user upgrades to a newer version
    LaunchedEffect(state.onboardingComplete, tutorialSeen) {
        if (!state.onboardingComplete || !tutorialSeen) return@LaunchedEffect
        val currentVersion = BuildConfig.VERSION_NAME
        val lastSeen = tutorialPrefs.getString("last_seen_version", null)
        if (lastSeen.isNullOrBlank()) {
            tutorialPrefs.edit().putString("last_seen_version", currentVersion).apply()
            return@LaunchedEffect
        }
        if (ReleaseNotesStore.compareVersions(currentVersion, lastSeen) > 0) {
            val release = ReleaseNotesStore.findReleaseForVersion(context, currentVersion)
            if (release != null && release.body.isNotBlank()) {
                whatsNewRelease = release
            }
            tutorialPrefs.edit().putString("last_seen_version", currentVersion).apply()
        }
    }

    // Continuous finish-trip flow: Saving (pure OLED black) -> Odometer Confirmation -> Trips summary
    val finishOverlayStep: FinishTripOverlayStep? = when {
        recordingState.isSavingTrip -> FinishTripOverlayStep.Saving
        recordingState.pendingOdometerTripId != null && recordingState.pendingSuggestedOdometerKm != null ->
            FinishTripOverlayStep.ConfirmOdometer(
                tripId = recordingState.pendingOdometerTripId!!,
                suggestedOdometerKm = recordingState.pendingSuggestedOdometerKm!!,
                gpsDistanceKm = recordingState.pendingGpsDistanceKm,
                gpsReliable = recordingState.pendingGpsReliable
            )
        else -> null
    }

    // Track whether we entered the saving overlay so if saving finishes without
    // a bike profile (no odometer step), we still land cleanly on the Trips tab.
    var wasSavingTrip by remember { mutableStateOf(false) }
    LaunchedEffect(recordingState.isSavingTrip, finishOverlayStep) {
        if (recordingState.isSavingTrip) {
            wasSavingTrip = true
        } else if (wasSavingTrip && finishOverlayStep == null) {
            wasSavingTrip = false
            subScreen = SubScreen.None
            selectedTab = BikerlyTab.TRIPS
        }
    }

    // Back during saving/odometer overlay is handled deliberately so the rider
    // never loses odometer confirmation accidentally.
    BackHandler(enabled = finishOverlayStep != null) {
        // Intentional no-op while saving or confirming odometer: the rider taps
        // either "Confirmar odómetro" or "Saltar / dejar GPS" explicitly.
    }

    // Back always pops the innermost visible layer first; only Inicio with
    // nothing open lets Android close the app.
    BackHandler(
        enabled = finishOverlayStep == null && state.onboardingComplete && tutorialSeen &&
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

    LaunchedEffect(openRecording, state.onboardingComplete, tutorialSeen) {
        if (openRecording && state.onboardingComplete && tutorialSeen) {
            subScreen = SubScreen.None
            selectedTab = BikerlyTab.RECORDING
            onOpenRecordingConsumed()
        }
    }

    LaunchedEffect(startTripNow, state.onboardingComplete, tutorialSeen) {
        if (startTripNow && state.onboardingComplete && tutorialSeen) {
            launchOneTapTrip()
            onStartTripNowConsumed()
        }
    }

    LaunchedEffect(shortcutAction, state.onboardingComplete, tutorialSeen) {
        if (shortcutAction != null && state.onboardingComplete && tutorialSeen) {
            subScreen = SubScreen.None
            when (shortcutAction) {
                "fuel" -> { selectedTab = BikerlyTab.FUEL; activeSheet = ActiveSheet.Fuel(null) }
                "expense" -> { selectedTab = BikerlyTab.HOME; activeSheet = ActiveSheet.Expense(null) }
                "trip" -> { launchOneTapTrip() }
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
            NxWavyCircularProgressIndicator(
                size = 64.dp,
                strokeWidth = 5.dp,
                amplitude = 3.dp,
                color = NxBlue,
                ambientGlow = true
            )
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
    val isGrabandoVisible = subScreen == SubScreen.None && (
        selectedTab == BikerlyTab.RECORDING ||
            (selectedTab == BikerlyTab.TRIPS && recordingState.isRecording)
        )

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
                                (slideInHorizontally(animationSpec = tween(240)) { width -> direction * width / 5 } +
                                    fadeIn(animationSpec = tween(200))) togetherWith
                                    (slideOutHorizontally(animationSpec = tween(200)) { width -> -direction * width / 5 } +
                                        fadeOut(animationSpec = tween(160)))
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
                                    onStartOrOpenTrip = { launchOneTapTrip() },
                                    onOpenDailyCheckIn = { activeSheet = ActiveSheet.DailyCheckIn },
                                    onOpenServices = { selectedTab = BikerlyTab.SERVICES },
                                    onOpenExpenses = { subScreen = SubScreen.Expenses },
                                    onOpenProfile = { subScreen = SubScreen.BikeProfile },
                                    onClearExamples = {
                                        deleteConfirm = "Borrar solo los datos marcados como Ejemplo" to vm::clearExampleData
                                    },
                                    layoutStyle = homeLayoutStyle,
                                    cardConfigs = homeCardConfigs,
                                    onUpdateCardConfigs = onHomeCardConfigsChange,
                                    onResetCardConfigs = onResetHomeCardConfigs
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
                                    recordingFocus = tab == BikerlyTab.RECORDING,
                                    autoStartRecording = autoStartRecording,
                                    onAutoStartConsumed = { autoStartRecording = false },
                                    onStartTripOneTap = { selectedTab = BikerlyTab.RECORDING },
                                    onExitRecording = { selectedTab = BikerlyTab.TRIPS },
                                    speedometerStyle = speedometerStyle,
                                    speedometerMaxKmh = effectiveSpeedometerMaxKmh,
                                    speedLimitKmh = speedLimitKmh,
                                    onSpeedometerStyleChange = onSpeedometerStyleChange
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
                                    homeLayoutStyle = homeLayoutStyle,
                                    onHomeLayoutStyleChange = onHomeLayoutStyleChange,
                                    speedometerStyle = speedometerStyle,
                                    onSpeedometerStyleChange = onSpeedometerStyleChange,
                                    speedometerMaxKmh = effectiveSpeedometerMaxKmh,
                                    speedometerMaxUserSet = speedometerMaxUserSet,
                                    onSpeedometerMaxKmhChange = onSpeedometerMaxKmhChange,
                                    speedLimitKmh = speedLimitKmh,
                                    onSpeedLimitKmhChange = onSpeedLimitKmhChange,
                                    openUpdatesRequest = openUpdates,
                                    onOpenUpdatesConsumed = onOpenUpdatesConsumed,
                                    openChangelogRequest = openChangelogRequest,
                                    onOpenChangelogConsumed = { openChangelogRequest = false }
                                )
                            }
                        }

                        // Ocultar completamente la barra flotante inferior mientras el usuario esté en Grabando
                        if (!isGrabandoVisible) {
                            NxNavigationBar(
                                selectedTab = selectedTab,
                                onTabSelected = { selectedTab = it },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }

        // Floating status pill above navigation bar (suprimido en Grabando para cero avisos/banners)
        AnimatedVisibility(
            visible = state.statusMessage != null && finishOverlayStep == null && !isGrabandoVisible,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (subScreen == SubScreen.None) 104.dp else 28.dp)
        ) {
            state.statusMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = NxSurfaceElevated,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .widthIn(max = 520.dp)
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

        // Continuous full-screen pure OLED black flow when finishing a trip:
        // 1) "Guardando viaje…" -> 2) Odometer confirmation -> 3) Trips list/summary
        AnimatedVisibility(
            visible = finishOverlayStep != null,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(220)),
            modifier = Modifier.fillMaxSize()
        ) {
            finishOverlayStep?.let { step ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(OledBlack)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                        label = "finishTripFlowStep"
                    ) { currentStep ->
                        when (currentStep) {
                            FinishTripOverlayStep.Saving -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 32.dp)
                                        .testTag("trip_saving_overlay"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    NxWavyCircularProgressIndicator(
                                        size = 86.dp,
                                        strokeWidth = 6.dp,
                                        amplitude = 3.8.dp,
                                        waveCount = 10,
                                        color = NxBlue,
                                        ambientGlow = true
                                    )
                                    Spacer(Modifier.height(26.dp))
                                    Text(
                                        text = "Guardando viaje…",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = TextPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Estamos calculando la ruta y la distancia. No cierres la app; enseguida confirmamos tu odómetro.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            is FinishTripOverlayStep.ConfirmOdometer -> {
                                var odometerText by remember(currentStep.tripId) {
                                    mutableStateOf(Formatters.plainNumber(currentStep.suggestedOdometerKm))
                                }
                                val parsedOdometer = Formatters.parseNumber(odometerText)
                                val isOdometerValid = parsedOdometer != null && parsedOdometer > 0.0

                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 520.dp)
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 24.dp, vertical = 24.dp)
                                        .testTag("trip_odometer_confirmation_overlay"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Spacer(Modifier.height(12.dp))

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        NxIconBadge(
                                            icon = Icons.Rounded.CheckCircle,
                                            tint = NxMint,
                                            backgroundColor = NxMintSoft,
                                            size = 68.dp,
                                            iconSize = 36.dp
                                        )
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Viaje guardado",
                                                style = MaterialTheme.typography.displaySmall,
                                                color = TextPrimary,
                                                textAlign = TextAlign.Center
                                            )
                                            StatusPill(
                                                label = if (currentStep.gpsReliable) {
                                                    "Recorriste ${Formatters.kmPrecise(currentStep.gpsDistanceKm)} por GPS"
                                                } else {
                                                    "GPS débil · ${Formatters.kmPrecise(currentStep.gpsDistanceKm)} estimados"
                                                },
                                                tint = NxBlue,
                                                backgroundColor = NxBlueSoft
                                            )
                                        }
                                        Text(
                                            text = if (currentStep.gpsReliable) {
                                                "Confirma el odómetro de tu tablero ahora para mantener tus cálculos al día."
                                            } else {
                                                "La señal GPS fue débil en parte de este viaje. Confirma tu tablero para mantener tu odómetro exacto; el ajuste GPS quedará marcado como no confiable."
                                            },
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        NxHeroNumberField(
                                            value = odometerText,
                                            onValueChange = { odometerText = it },
                                            label = "Odómetro del tablero",
                                            suffix = "km",
                                            placeholder = "0",
                                            icon = Icons.Rounded.Speed,
                                            testTag = "odometer_confirm_input"
                                        )
                                        Text(
                                            text = "Puedes aceptar el valor sugerido (${Formatters.km(currentStep.suggestedOdometerKm)}) o corregirlo. La distancia del viaje GPS no cambia; cualquier diferencia se guarda aparte.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextTertiary,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 24.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        PrimaryNxButton(
                                            text = "Confirmar odómetro",
                                            icon = Icons.Rounded.Check,
                                            enabled = isOdometerValid,
                                            onClick = {
                                                val corrected = parsedOdometer ?: return@PrimaryNxButton
                                                wasSavingTrip = false
                                                vm.confirmTripOdometer(
                                                    currentStep.tripId,
                                                    corrected,
                                                    currentStep.suggestedOdometerKm
                                                )
                                                subScreen = SubScreen.None
                                                selectedTab = BikerlyTab.TRIPS
                                            },
                                            testTag = "odometer_confirm_button"
                                        )
                                        SecondaryNxButton(
                                            text = "Saltar y dejar sugerido (GPS)",
                                            tint = TextSecondary,
                                            onClick = {
                                                wasSavingTrip = false
                                                vm.dismissTripOdometerConfirmation()
                                                subScreen = SubScreen.None
                                                selectedTab = BikerlyTab.TRIPS
                                            },
                                            testTag = "odometer_skip_button"
                                        )
                                    }
                                }
                            }
                        }
                    }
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

    whatsNewRelease?.let { entry ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scheme = MaterialTheme.colorScheme
        val dateText = ReleaseNotesStore.formatReleaseDateEs(entry.publishedAt)
        ModalBottomSheet(
            onDismissRequest = { whatsNewRelease = null },
            sheetState = sheetState,
            containerColor = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 22.dp, end = 22.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NxIconBadge(
                        icon = Icons.Rounded.AutoAwesome,
                        tint = scheme.onPrimaryContainer,
                        backgroundColor = scheme.primaryContainer,
                        size = 46.dp,
                        iconSize = 22.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Novedades de esta versión",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface
                        )
                        val meta = buildList {
                            add("v${entry.version}")
                            if (dateText.isNotBlank()) add(dateText)
                        }.joinToString(" · ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                if (entry.title.isNotBlank()) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = scheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NxMarkdownText(
                        markdown = entry.body,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                PrimaryNxButton(
                    text = "Entendido",
                    onClick = { whatsNewRelease = null }
                )
                SecondaryNxButton(
                    text = "Ver historial",
                    tint = scheme.primary,
                    onClick = {
                        whatsNewRelease = null
                        subScreen = SubScreen.None
                        selectedTab = BikerlyTab.SETTINGS
                        openChangelogRequest = true
                    }
                )
            }
        }
    }
}
