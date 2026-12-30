package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.backup.DriveBackup
import com.example.domain.Formatters
import com.example.logging.AppLog
import com.example.logging.DiagnosticCodeStore
import com.example.logging.DiagnosticUpload
import com.example.media.BluetoothAudioHelper
import com.example.media.BluetoothDeviceSummary
import com.example.media.MediaPlaybackController
import com.example.ui.components.GroupCaption
import com.example.ui.components.NxCard
import com.example.ui.components.NxConfirmDialog
import com.example.ui.components.NxIconBadge
import com.example.ui.components.NxMarkdownText
import com.example.ui.components.NxRoundAction
import com.example.ui.components.NxToggleCard
import com.example.ui.components.NxTopBar
import com.example.ui.components.NxWavyCircularProgressIndicator
import com.example.ui.components.NxWavyLinearProgressIndicator
import com.example.ui.components.PrimaryNxButton
import com.example.ui.components.SecondaryNxButton
import com.example.ui.components.StatusPill
import com.example.ui.components.nxSegmentedItemShape
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.HomeLayoutStyle
import com.example.ui.theme.LocalNxSemanticColors
import com.example.ui.theme.SpeedometerDefaults
import com.example.ui.theme.SpeedometerStyle
import com.example.update.ReleaseEntry
import com.example.update.ReleaseFeedResult
import com.example.update.ReleaseNotesStore
import com.example.update.UpdateInfo
import com.example.update.UpdateManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Dirección pública de soporte de Cloud NX. Cambiar aquí si se crea otro buzón;
// nunca usar un correo privado personal como destinatario dentro de la app.
private const val CLOUD_NX_SUPPORT_EMAIL = "admin@cloud-nx.com"

@Composable
fun SettingsScreen(
    state: BikerlyUiState,
    onOpenBikeProfile: () -> Unit,
    onOpenDocumentVault: () -> Unit,
    onOpenExpenses: () -> Unit,
    onClearExampleData: () -> Unit,
    onResetAllData: () -> Unit,
    onExportBackup: (Uri) -> Unit = {},
    onImportBackup: (Uri) -> Unit = {},
    onExportBackupJson: suspend () -> String = { "" },
    onImportBackupJson: suspend (String) -> Unit = {},
    onShowStatus: (String) -> Unit = {},
    appearanceMode: String = "oled",
    onAppearanceChange: (String) -> Unit = {},
    homeLayoutStyle: HomeLayoutStyle = HomeLayoutStyle.DESTACADA,
    onHomeLayoutStyleChange: (HomeLayoutStyle) -> Unit = {},
    speedometerStyle: SpeedometerStyle = SpeedometerStyle.ARCO,
    onSpeedometerStyleChange: (SpeedometerStyle) -> Unit = {},
    speedometerMaxKmh: Int = SpeedometerDefaults.DEFAULT_MAX_SPEED_KMH,
    speedometerMaxUserSet: Boolean = false,
    onSpeedometerMaxKmhChange: (Int) -> Unit = {},
    speedLimitKmh: Int = SpeedometerDefaults.DEFAULT_SPEED_LIMIT_KMH,
    onSpeedLimitKmhChange: (Int) -> Unit = {},
    openUpdatesRequest: Boolean = false,
    onOpenUpdatesConsumed: () -> Unit = {},
    openChangelogRequest: Boolean = false,
    onOpenChangelogConsumed: () -> Unit = {}
) {
    @Suppress("UNUSED_EXPRESSION")
    onClearExampleData
    var confirmResetAll by remember { mutableStateOf(false) }
    var settingsPage by rememberSaveable { mutableStateOf<String?>(null) }
    var changelogOriginPage by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) pendingImportUri = uri }

    val bike = state.bike
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var favoriteBt by remember { mutableStateOf(BluetoothAudioHelper.getFavoriteDevice(context)) }
    var pairedBtDevices by remember { mutableStateOf<List<BluetoothDeviceSummary>>(emptyList()) }
    var showBtPermissionExplain by remember { mutableStateOf(false) }
    var showBtPermissionDenied by remember { mutableStateOf(false) }
    var showBtPickerDialog by remember { mutableStateOf(false) }
    var songListenerEnabled by remember { mutableStateOf(MediaPlaybackController.isNotificationListenerEnabled(context)) }
    var showSongListenerDialog by remember { mutableStateOf(false) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pairedBtDevices = BluetoothAudioHelper.getPairedDevices(context)
            showBtPickerDialog = true
        } else {
            showBtPermissionDenied = true
        }
    }

    fun openFavoriteBluetoothFlow() {
        if (BluetoothAudioHelper.hasConnectPermission(context)) {
            pairedBtDevices = BluetoothAudioHelper.getPairedDevices(context)
            showBtPickerDialog = true
        } else {
            showBtPermissionExplain = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                songListenerEnabled = MediaPlaybackController.isNotificationListenerEnabled(context)
                favoriteBt = BluetoothAudioHelper.getFavoriteDevice(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var driveState by remember { mutableStateOf(DriveBackup.state(context)) }
    var autoDrive by remember { mutableStateOf(driveState.autoEnabled) }
    var driveBusy by remember { mutableStateOf(false) }
    var processingLabel by remember { mutableStateOf<String?>(null) }
    var systemSettingsFeedback by remember { mutableStateOf<String?>(null) }
    var confirmDriveRestore by remember { mutableStateOf(false) }
    var confirmDriveDisconnect by remember { mutableStateOf(false) }
    var cloudBackups by remember { mutableStateOf<List<DriveBackup.CloudBackupEntry>>(emptyList()) }
    var cloudBackupsLoading by remember { mutableStateOf(false) }
    var cloudBackupsError by remember { mutableStateOf<String?>(null) }
    var pendingBackupPreview by remember { mutableStateOf<DriveBackup.BackupPreview?>(null) }

    fun loadCloudBackups() {
        if (!driveState.connected || cloudBackupsLoading) return
        cloudBackupsLoading = true
        cloudBackupsError = null
        scope.launch {
            runCatching { DriveBackup.listCloudBackups(context) }
                .onSuccess { list ->
                    cloudBackups = list
                }
                .onFailure { e ->
                    cloudBackupsError = DriveBackup.friendlyError(e)
                }
            cloudBackupsLoading = false
        }
    }

    LaunchedEffect(settingsPage, driveState.connected) {
        if (settingsPage == "Respaldo" && driveState.connected) {
            loadCloudBackups()
        }
    }

    fun refreshDrive() {
        driveState = DriveBackup.state(context)
        autoDrive = driveState.autoEnabled
    }
    fun driveError(e: Throwable): String = DriveBackup.friendlyError(e)

    val driveAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            driveBusy = false
            onShowStatus("No se completó la conexión. Si Google mostró Acceso bloqueado (403), agrega esta cuenta como usuario de prueba o espera la verificación.")
            AppLog.warn("drive", "autorización no completada; posible acceso bloqueado o cancelación")
        } else {
            scope.launch {
                runCatching {
                    val auth = DriveBackup.resultFromIntent(context, result.data)
                    DriveBackup.completeConnection(context, auth)
                }.onSuccess {
                    refreshDrive()
                    onShowStatus("Google Drive conectado")
                }.onFailure { e ->
                    refreshDrive()
                    onShowStatus(driveError(e))
                }
                driveBusy = false
            }
        }
    }

    fun connectDrive() {
        if (driveBusy) return
        driveBusy = true
        scope.launch {
            runCatching { DriveBackup.requestAuthorization(context) }
                .onSuccess { auth ->
                    val pending = auth.pendingIntent
                    if (auth.hasResolution() && pending != null) {
                        driveAuthLauncher.launch(
                            IntentSenderRequest.Builder(pending.intentSender).build()
                        )
                    } else {
                        runCatching { DriveBackup.completeConnection(context, auth) }
                            .onSuccess {
                                refreshDrive()
                                onShowStatus("Google Drive conectado")
                            }
                            .onFailure { e ->
                                refreshDrive()
                                onShowStatus(driveError(e))
                            }
                        driveBusy = false
                    }
                }
                .onFailure { e ->
                    driveBusy = false
                    refreshDrive()
                    onShowStatus(driveError(e))
                    AppLog.warn("drive", "autorización falló tipo=${e.javaClass.simpleName}")
                }
        }
    }

    fun launchSystemSettings(
        intent: Intent,
        actionLabel: String,
        manualRoute: String
    ): Boolean {
        val prepared = intent.apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(prepared) }
            .onSuccess {
                val message = "Intenté abrir $actionLabel. Si sigues en esta pantalla, Android o tu marca lo bloqueó. Ruta manual: $manualRoute"
                systemSettingsFeedback = message
                onShowStatus(message)
                AppLog.log(
                    "ajustes_sistema",
                    "apertura solicitada accion=$actionLabel sdk=${Build.VERSION.SDK_INT} fabricante=${Build.MANUFACTURER}"
                )
            }
            .onFailure { error ->
                val message = "No se pudo abrir $actionLabel en este teléfono. Hazlo manual: $manualRoute"
                systemSettingsFeedback = message
                onShowStatus(message)
                AppLog.warn(
                    "ajustes_sistema",
                    "apertura falló accion=$actionLabel tipo=${error.javaClass.simpleName} sdk=${Build.VERSION.SDK_INT} fabricante=${Build.MANUFACTURER}"
                )
            }
            .isSuccess
    }

    fun openAppDetailsSettings(actionLabel: String, manualRoute: String): Boolean =
        launchSystemSettings(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + context.packageName)
            ),
            actionLabel,
            manualRoute
        )

    fun openBatterySettings() {
        val manualRoute = "Ajustes > Apps > Copiloto NX > Batería > Sin restricción"
        if (openAppDetailsSettings("la ficha de Copiloto NX", manualRoute)) return
        if (launchSystemSettings(
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                "la lista de optimización de batería",
                manualRoute
            )
        ) return
        launchSystemSettings(
            Intent(Settings.ACTION_SETTINGS),
            "Ajustes del teléfono",
            manualRoute
        )
    }

    fun openBatteryOptimizationList() {
        val manualRoute = "Ajustes > Apps > Copiloto NX > Batería > Sin restricción"
        if (launchSystemSettings(
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                "la lista de optimización de batería",
                manualRoute
            )
        ) return
        launchSystemSettings(
            Intent(Settings.ACTION_SETTINGS),
            "Ajustes del teléfono",
            manualRoute
        )
    }

    fun openGeneralSettings(manualRoute: String) {
        launchSystemSettings(
            Intent(Settings.ACTION_SETTINGS),
            "Ajustes del teléfono",
            manualRoute
        )
    }

    fun openLocationSettings() {
        val manualRoute = "Ajustes > Apps > Copiloto NX > Permisos > Ubicación > Permitir siempre"
        if (openAppDetailsSettings("la ficha de Copiloto NX", manualRoute)) return
        if (launchSystemSettings(
                Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS),
                "los ajustes de ubicación",
                manualRoute
            )
        ) return
        launchSystemSettings(
            Intent(Settings.ACTION_SETTINGS),
            "Ajustes del teléfono",
            manualRoute
        )
    }

    var updateStatus by remember { mutableStateOf<String?>(null) }
    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var detailedDiagnostics by remember {
        mutableStateOf(
            context.getSharedPreferences("copiloto_nx", Context.MODE_PRIVATE)
                .getBoolean("diagnostic_detailed", false)
        )
    }
    var showDiagnosticUpload by remember { mutableStateOf(false) }
    var diagnosticCode by remember { mutableStateOf("") }
    var diagnosticRememberCode by remember { mutableStateOf(false) }
    var diagnosticDetailedSend by remember { mutableStateOf(false) }
    var diagnosticBusy by remember { mutableStateOf(false) }
    var diagnosticShareBusy by remember { mutableStateOf(false) }
    var diagnosticError by remember { mutableStateOf<String?>(null) }
    var diagnosticReceipt by remember { mutableStateOf<DiagnosticUpload.Receipt?>(null) }

    fun sendDiagnostic() {
        if (diagnosticBusy || diagnosticCode.isBlank()) return
        diagnosticBusy = true
        diagnosticError = null
        scope.launch {
            runCatching {
                DiagnosticUpload.upload(context, diagnosticCode, diagnosticDetailedSend)
            }.onSuccess { receipt ->
                if (diagnosticRememberCode) {
                    DiagnosticCodeStore.save(context, diagnosticCode)
                } else {
                    DiagnosticCodeStore.clear(context)
                }
                diagnosticReceipt = receipt
                onShowStatus("Diagnóstico enviado · folio ${receipt.receipt}")
            }.onFailure { e ->
                diagnosticError = e.message ?: "No se pudo enviar el diagnóstico."
            }
            diagnosticBusy = false
        }
    }

    fun diagnosticReportBody(): String = buildString {
        appendLine("Hola equipo de Cloud NX:")
        appendLine()
        appendLine("Quiero reportar un error en Copiloto NX.")
        appendLine()
        appendLine("Qué pasó:")
        appendLine("[Escribe aquí qué estabas haciendo y qué salió mal]")
        appendLine()
        appendLine("Qué esperaba que pasara:")
        appendLine("[Escribe aquí lo que esperabas]")
        appendLine()
        appendLine("Datos de la app:")
        appendLine("- Versión: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("- Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("- Teléfono: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine(
            if (detailedDiagnostics) {
                "- Registro adjunto: detallado, activado por mí; puede incluir coordenadas."
            } else {
                "- Registro adjunto: sanitizado, sin coordenadas ni datos personales."
            }
        )
        appendLine()
        appendLine("Gracias.")
    }

    fun reportErrorByEmail() {
        if (diagnosticShareBusy) return
        diagnosticShareBusy = true
        processingLabel = "Preparando reporte…"
        scope.launch {
            try {
                val subject = "Reporte de error Copiloto NX ${BuildConfig.VERSION_NAME}"
                val body = diagnosticReportBody()
                runCatching {
                    val file = withContext(Dispatchers.IO) {
                        AppLog.exportShareFile(context)
                    }
                    val uri = FileProvider.getUriForFile(
                        context, "${context.packageName}.fileprovider", file
                    )
                    val email = Intent(Intent.ACTION_SEND).apply {
                        type = "message/rfc822"
                        putExtra(Intent.EXTRA_EMAIL, arrayOf(CLOUD_NX_SUPPORT_EMAIL))
                        putExtra(Intent.EXTRA_SUBJECT, subject)
                        putExtra(Intent.EXTRA_TEXT, body)
                        putExtra(Intent.EXTRA_STREAM, uri)
                        clipData = android.content.ClipData.newUri(
                            context.contentResolver,
                            "Diagnóstico Copiloto NX",
                            uri
                        )
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(
                        Intent.createChooser(email, "Reportar error a Cloud NX").apply {
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    )
                    AppLog.log("diagnostico", "reporte por correo abierto detallado=$detailedDiagnostics")
                    onShowStatus("Revisa el correo y confirma el envío en tu app de correo.")
                }.onFailure { primaryError ->
                    if (primaryError is CancellationException) throw primaryError
                    AppLog.warn("diagnostico", "correo con adjunto falló tipo=${primaryError.javaClass.simpleName}")
                    val mailto = Uri.parse(
                        "mailto:$CLOUD_NX_SUPPORT_EMAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
                    )
                    runCatching {
                        val fallback = Intent(Intent.ACTION_SENDTO, mailto).apply {
                            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(fallback)
                    }.onSuccess {
                        onShowStatus("Abrí tu correo hacia $CLOUD_NX_SUPPORT_EMAIL. Si no ves el adjunto, usa Compartir registro como alternativa.")
                    }.onFailure { fallbackError ->
                        AppLog.warn("diagnostico", "correo alternativo falló tipo=${fallbackError.javaClass.simpleName}")
                        onShowStatus("No se pudo abrir tu correo. Escribe a $CLOUD_NX_SUPPORT_EMAIL y adjunta el registro con Compartir registro.")
                    }
                }
            } finally {
                processingLabel = null
                diagnosticShareBusy = false
            }
        }
    }

    fun shareDiagnostic() {
        if (diagnosticShareBusy) return
        diagnosticShareBusy = true
        processingLabel = "Preparando diagnóstico…"
        scope.launch {
            try {
                runCatching {
                    val file = withContext(Dispatchers.IO) {
                        AppLog.exportShareFile(context)
                    }
                    val uri = FileProvider.getUriForFile(
                        context, "${context.packageName}.fileprovider", file
                    )
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Diagnóstico Copiloto NX")
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Registro de diagnóstico de Copiloto NX adjunto. " +
                                if (detailedDiagnostics) "Incluye coordenadas porque activé el modo detallado."
                                else "Va sanitizado, sin coordenadas."
                        )
                        putExtra(Intent.EXTRA_STREAM, uri)
                        clipData = android.content.ClipData.newUri(
                            context.contentResolver,
                            "Diagnóstico Copiloto NX",
                            uri
                        )
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(
                        Intent.createChooser(send, "Compartir diagnóstico").apply {
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    )
                }.onFailure {
                    if (it is CancellationException) throw it
                    AppLog.warn("diagnostico", "compartir falló tipo=${it.javaClass.simpleName}")
                    onShowStatus("No se pudo abrir el selector para compartir. Prueba Reportar error por correo.")
                }
            } finally {
                processingLabel = null
                diagnosticShareBusy = false
            }
        }
    }

    var updateError by remember { mutableStateOf(false) }
    val downloadState by UpdateManager.downloadState.collectAsStateWithLifecycle()
    val downloadingUpdate = downloadState.downloading
    val downloadProgress = downloadState.progress
    val downloadedUpdate = downloadState.downloaded
    var confirmDownload by rememberSaveable { mutableStateOf(false) }
    var showBatteryGuide by rememberSaveable { mutableStateOf(false) }
    var checkJob by remember { mutableStateOf<Job?>(null) }

    val powerManager = remember(context) {
        context.getSystemService(Context.POWER_SERVICE) as PowerManager
    }
    val batteryUnrestricted = powerManager.isIgnoringBatteryOptimizations(context.packageName)

    LaunchedEffect(downloadState.error, downloadState.downloaded) {
        when {
            downloadState.downloaded != null -> {
                updateError = false
                updateStatus = "Descarga confirmada. Ya puedes instalarla cuando quieras."
            }
            !downloadState.error.isNullOrBlank() -> {
                updateError = !downloadState.error!!.startsWith("Descarga cancelada")
                updateStatus = downloadState.error
            }
        }
    }

    fun checkForUpdates() {
        if (checkingUpdate || downloadingUpdate) return
        checkingUpdate = true
        updateError = false
        updateStatus = "Buscando actualizaciones…"
        AppLog.init(context)
        AppLog.log("actualizaciones", "búsqueda iniciada desde Ajustes")
        checkJob = scope.launch {
            val result = UpdateManager.check()
            checkingUpdate = false
            result.onSuccess { info ->
                availableUpdate = info
                updateStatus = if (info == null) "Ya estás en la última versión" else "Hay una versión nueva lista para ti"
                AppLog.log("actualizaciones", updateStatus.orEmpty())
            }.onFailure { e ->
                availableUpdate = null
                updateError = true
                updateStatus = e.message ?: "No se pudo buscar actualización"
                AppLog.warn("actualizaciones", "búsqueda falló tipo=${e.javaClass.simpleName}")
            }
        }
    }

    var changelogFeed by remember { mutableStateOf<ReleaseFeedResult?>(null) }
    var changelogLoading by remember { mutableStateOf(false) }
    var expandedReleaseTags by remember { mutableStateOf<Set<String>>(emptySet()) }

    fun loadChangelog(forceRefresh: Boolean = false) {
        if (changelogLoading) return
        if (changelogFeed == null) {
            changelogFeed = ReleaseNotesStore.loadCached(context)
        }
        changelogLoading = true
        scope.launch {
            val result = ReleaseNotesStore.getReleases(context, forceRefresh = forceRefresh)
            changelogFeed = result
            if (expandedReleaseTags.isEmpty() && result.releases.isNotEmpty()) {
                val defaults = buildSet {
                    result.releases.firstOrNull()?.let { add(it.tagName) }
                    result.releases.firstOrNull {
                        ReleaseNotesStore.compareVersions(it.version, BuildConfig.VERSION_NAME) == 0
                    }?.let { add(it.tagName) }
                }
                expandedReleaseTags = defaults
            }
            changelogLoading = false
        }
    }

    fun openChangelogFrom(origin: String?) {
        changelogOriginPage = origin
        settingsPage = "Registro de cambios"
        loadChangelog(forceRefresh = false)
    }

    fun cancelCheckForUpdates() {
        checkJob?.cancel()
        checkJob = null
        checkingUpdate = false
        updateError = false
        updateStatus = "Búsqueda cancelada."
    }

    fun downloadAvailableUpdate() {
        val info = availableUpdate ?: return
        if (downloadingUpdate) return
        confirmDownload = false
        updateError = false
        updateStatus = "Descargando Copiloto NX ${info.version} en segundo plano…"
        UpdateManager.startDownload(context, info)
    }

    fun cancelDownloadUpdate() {
        UpdateManager.cancelDownload()
        updateError = false
        updateStatus = "Descarga cancelada. Puedes intentarlo cuando quieras."
    }

    fun installDownloadedUpdate() {
        val downloaded = downloadedUpdate ?: return
        UpdateManager.install(context, downloaded).onSuccess {
            updateStatus = "Android te pedirá confirmar la instalación."
        }.onFailure { e ->
            updateError = true
            updateStatus = e.message ?: "No se pudo abrir el instalador"
        }
    }

    LaunchedEffect(openUpdatesRequest) {
        if (openUpdatesRequest) {
            settingsPage = "Actualizaciones"
            onOpenUpdatesConsumed()
            checkForUpdates()
        }
    }

    LaunchedEffect(openChangelogRequest) {
        if (openChangelogRequest) {
            onOpenChangelogConsumed()
            openChangelogFrom(null)
        }
    }

    fun handleSettingsBack() {
        if (settingsPage == "Actualizaciones" && checkingUpdate) cancelCheckForUpdates()
        if (settingsPage == "Registro de cambios") {
            settingsPage = changelogOriginPage
            changelogOriginPage = null
        } else {
            settingsPage = null
        }
    }

    BackHandler(enabled = settingsPage != null && !showBatteryGuide && !confirmDownload && !confirmResetAll) {
        handleSettingsBack()
    }

    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current

    val appearanceLabel = when (appearanceMode) {
        "dinamico" -> "Color dinámico"
        "blanco" -> "Claro"
        "sistema" -> "Sistema"
        else -> "Negro OLED"
    }

    val manufacturer = Build.MANUFACTURER.orEmpty()
    val model = Build.MODEL.orEmpty()
    val brandSteps = remember(manufacturer) {
        when {
            manufacturer.contains("samsung", true) -> "En Samsung: Ajustes > Apps > Copiloto NX > Batería > Sin restricción. También revisa Ajustes > Cuidado del dispositivo > Batería > Límites de uso en segundo plano y quita Copiloto NX de apps en suspensión."
            manufacturer.contains("xiaomi", true) || manufacturer.contains("redmi", true) || manufacturer.contains("poco", true) -> "En Xiaomi/Redmi/POCO: Ajustes > Apps > Copiloto NX > Ahorro de batería > Sin restricciones. Activa también Inicio automático si tu modelo lo muestra."
            manufacturer.contains("oppo", true) || manufacturer.contains("realme", true) || manufacturer.contains("oneplus", true) -> "En OPPO/realme/OnePlus: Ajustes > Apps > Copiloto NX > Uso de batería > Permitir actividad en segundo plano / Sin restricción."
            manufacturer.contains("vivo", true) -> "En vivo: Ajustes > Batería > Consumo en segundo plano > Copiloto NX > Permitir consumo alto en segundo plano."
            manufacturer.contains("honor", true) || manufacturer.contains("huawei", true) -> "En Honor/Huawei: Ajustes > Apps > Copiloto NX > Batería > Inicio de aplicaciones: desactiva la gestión automática y permite inicio, inicio secundario y ejecución en segundo plano."
            manufacturer.contains("google", true) -> "En Pixel: Ajustes > Apps > Copiloto NX > Batería > Sin restricción."
            else -> "Ruta general: Ajustes > Apps > Copiloto NX > Batería > Sin restricción. Si tu marca tiene ahorro agresivo, busca también actividad en segundo plano e inicio automático."
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        AnimatedContent(
            targetState = settingsPage,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "settingsPageTransition"
        ) { activePage ->
            LazyColumn(
                state = rememberLoggedLazyListState("ajustes"),
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 152.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (activePage == null) {
                    // Clean Display header (no redundant subtitle)
                    item {
                        Text(
                            text = "Ajustes",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    if (processingLabel != null || driveBusy || diagnosticBusy) {
                        item {
                            NxCard(containerColor = scheme.surfaceContainerHigh) {
                                Text(
                                    text = processingLabel ?: if (diagnosticBusy) "Enviando diagnóstico…" else "Trabajando en Drive…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = scheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Esto es el avance real de la tarea; te avisamos en cuanto termine.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                NxWavyLinearProgressIndicator(
                                    color = scheme.primary,
                                    trackColor = scheme.primaryContainer
                                )
                            }
                        }
                    }

                    // Compact active motorcycle card (same strip language as Inicio, without tank capacity)
                    item {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = scheme.surfaceContainer,
                            onClick = onOpenBikeProfile,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 78.dp)
                                .testTag("settings_profile_row")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!state.bikePhotoPath.isNullOrBlank() && File(state.bikePhotoPath).exists()) {
                                    AsyncImage(
                                        model = File(state.bikePhotoPath),
                                        contentDescription = "Foto de tu moto",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = scheme.primaryContainer,
                                        modifier = Modifier.size(56.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.TwoWheeler,
                                                contentDescription = null,
                                                tint = scheme.onPrimaryContainer,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bike?.nickname?.ifBlank { "Mi moto" } ?: "Perfil y motos",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (bike != null) {
                                            "${bike.brand} ${bike.model} · ${bike.displacementCc} cc"
                                        } else {
                                            "Configura tu moto"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Abrir perfil de moto",
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // 1. MI MOTO
                    item {
                        Column {
                            GroupCaption("MI MOTO")
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                val docCount = state.documents.size
                                SegmentedSettingsRow(
                                    title = "Documentos",
                                    subtitle = if (docCount == 0) {
                                        "Sin archivos"
                                    } else {
                                        "$docCount ${if (docCount == 1) "archivo" else "archivos"}"
                                    },
                                    index = 0,
                                    count = 2,
                                    leadingIcon = Icons.Rounded.FolderShared,
                                    leadingTint = scheme.onPrimaryContainer,
                                    leadingBg = scheme.primaryContainer,
                                    trailingText = if (docCount > 0) "$docCount" else null,
                                    onClick = onOpenDocumentVault,
                                    testTag = "settings_vault_row"
                                )
                                SegmentedSettingsRow(
                                    title = "Resumen de gastos",
                                    subtitle = Formatters.fullMonthYear(
                                        state.currentMonthExpenses.year,
                                        state.currentMonthExpenses.monthZeroIndexed
                                    ),
                                    index = 1,
                                    count = 2,
                                    leadingIcon = Icons.Rounded.AccountBalanceWallet,
                                    leadingTint = scheme.onPrimaryContainer,
                                    leadingBg = scheme.primaryContainer,
                                    trailingText = Formatters.currency(state.currentMonthExpenses.total),
                                    trailingTint = scheme.onSurface,
                                    onClick = onOpenExpenses,
                                    testTag = "settings_expenses_row"
                                )
                            }
                        }
                    }

                    // 2. PERSONALIZACIÓN
                    item {
                        Column {
                            GroupCaption("PERSONALIZACIÓN")
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                SegmentedSettingsRow(
                                    title = "Apariencia",
                                    subtitle = appearanceLabel,
                                    index = 0,
                                    count = 2,
                                    leadingIcon = Icons.Rounded.Palette,
                                    leadingTint = scheme.onSecondaryContainer,
                                    leadingBg = scheme.secondaryContainer,
                                    onClick = { settingsPage = "Apariencia" },
                                    testTag = "settings_appearance_row"
                                )
                                SegmentedSettingsRow(
                                    title = "GPS y batería",
                                    subtitle = if (batteryUnrestricted) "Sin restricciones" else "Requiere ajuste",
                                    index = 1,
                                    count = 2,
                                    leadingIcon = Icons.Rounded.BatterySaver,
                                    leadingTint = if (batteryUnrestricted) semantic.onSuccessContainer else scheme.onSecondaryContainer,
                                    leadingBg = if (batteryUnrestricted) semantic.successContainer else scheme.secondaryContainer,
                                    onClick = { settingsPage = "GPS y batería" }
                                )
                            }
                        }
                    }

                    // 3. DATOS Y RESPALDO
                    item {
                        Column {
                            GroupCaption("DATOS Y RESPALDO")
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                SegmentedSettingsRow(
                                    title = "Respaldo y Drive",
                                    subtitle = if (driveState.connected) "Conectado" else "Desconectado",
                                    index = 0,
                                    count = 2,
                                    leadingIcon = Icons.Rounded.CloudDone,
                                    leadingTint = if (driveState.connected) semantic.onSuccessContainer else scheme.onSurfaceVariant,
                                    leadingBg = if (driveState.connected) semantic.successContainer else scheme.surfaceContainerHigh,
                                    onClick = { settingsPage = "Respaldo" }
                                )
                                SegmentedSettingsRow(
                                    title = "Restablecer datos",
                                    subtitle = "Copias locales y reinicio",
                                    index = 1,
                                    count = 2,
                                    leadingIcon = Icons.Rounded.RestartAlt,
                                    leadingTint = semantic.onErrorSoft,
                                    leadingBg = semantic.errorPillContainer,
                                    onClick = { settingsPage = "Restablecer datos" }
                                )
                            }
                        }
                    }

                    // 4. SISTEMA
                    item {
                        Column {
                            GroupCaption("SISTEMA")
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                val hasNewVersion = availableUpdate != null || downloadedUpdate != null
                                SegmentedSettingsRow(
                                    title = "Actualizaciones",
                                    subtitle = when {
                                        downloadedUpdate != null -> "v${downloadedUpdate.version} lista para instalar"
                                        downloadingUpdate -> "Descargando actualización…"
                                        availableUpdate != null -> "v${availableUpdate!!.version} disponible"
                                        else -> "v${BuildConfig.VERSION_NAME}"
                                    },
                                    index = 0,
                                    count = 3,
                                    leadingIcon = Icons.Rounded.SystemUpdate,
                                    leadingTint = scheme.onSurfaceVariant,
                                    leadingBg = scheme.surfaceContainerHigh,
                                    trailingBadgeDot = hasNewVersion,
                                    onClick = {
                                        settingsPage = "Actualizaciones"
                                        if (!checkingUpdate && !downloadingUpdate && downloadedUpdate == null) {
                                            checkForUpdates()
                                        }
                                    },
                                    testTag = "settings_check_update_row"
                                )
                                SegmentedSettingsRow(
                                    title = "Diagnóstico",
                                    subtitle = "Reportar error o registros",
                                    index = 1,
                                    count = 3,
                                    leadingIcon = Icons.Rounded.Build,
                                    leadingTint = scheme.onSurfaceVariant,
                                    leadingBg = scheme.surfaceContainerHigh,
                                    onClick = { settingsPage = "Diagnóstico" }
                                )
                                SegmentedSettingsRow(
                                    title = "Acerca de",
                                    subtitle = "Copiloto NX · Privacidad",
                                    index = 2,
                                    count = 3,
                                    leadingIcon = Icons.Rounded.Info,
                                    leadingTint = scheme.onSurfaceVariant,
                                    leadingBg = scheme.surfaceContainerHigh,
                                    onClick = { settingsPage = "Acerca de" },
                                    testTag = "settings_about_row"
                                )
                            }
                        }
                    }

                    // Discreet privacy footer text
                    item {
                        Text(
                            text = "Tus datos viven en tu teléfono · respaldo opcional",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 8.dp)
                        )
                    }
                } else {
                    // Sub-screen header
                    item {
                        NxTopBar(
                            title = activePage,
                            onBack = { handleSettingsBack() },
                            trailing = {
                                if (activePage == "Registro de cambios") {
                                    NxRoundAction(
                                        icon = Icons.Rounded.Refresh,
                                        contentDescription = "Recargar registro de cambios",
                                        enabled = !changelogLoading,
                                        tint = scheme.onSurface,
                                        containerColor = scheme.surfaceContainerHigh,
                                        onClick = { loadChangelog(forceRefresh = true) },
                                        testTag = "changelog_refresh_button"
                                    )
                                }
                            }
                        )
                    }

                    if (processingLabel != null || driveBusy || diagnosticBusy) {
                        item {
                            NxCard(containerColor = scheme.surfaceContainerHigh) {
                                Text(
                                    text = processingLabel ?: if (diagnosticBusy) "Enviando diagnóstico…" else "Trabajando en Drive…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = scheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Esto es el avance real de la tarea; te avisamos en cuanto termine.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                NxWavyLinearProgressIndicator(
                                    color = scheme.primary,
                                    trackColor = scheme.primaryContainer
                                )
                            }
                        }
                    }

                    when (activePage) {
                        "Apariencia" -> {
                            item {
                                Column {
                                    GroupCaption("TEMA Y COLOR")
                                    val themeOptions = listOf(
                                        Triple("oled", Icons.Rounded.DarkMode, "Negro OLED" to "Negro puro con superficies tintadas por tu wallpaper."),
                                        Triple("dinamico", Icons.Rounded.Wallpaper, "Color dinámico" to "Fondo y superficies generados con Material You."),
                                        Triple("sistema", Icons.Rounded.SettingsBrightness, "Sistema" to "Sigue automáticamente el tema claro u oscuro de Android."),
                                        Triple("blanco", Icons.Rounded.LightMode, "Claro" to "Superficies claras de alto contraste para el día.")
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        themeOptions.forEachIndexed { index, (mode, icon, labels) ->
                                            val selected = appearanceMode == mode
                                            SegmentedSettingsRow(
                                                title = labels.first,
                                                subtitle = labels.second,
                                                subtitleMaxLines = 2,
                                                index = index,
                                                count = themeOptions.size,
                                                leadingIcon = icon,
                                                leadingTint = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                                leadingBg = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
                                                showChevron = false,
                                                onClick = { onAppearanceChange(mode) },
                                                testTag = "appearance_option_$mode",
                                                trailingContent = if (selected) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = "Seleccionado",
                                                            tint = scheme.primary,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                } else null
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                Column {
                                    GroupCaption("PANTALLA PRINCIPAL")
                                    val layouts = HomeLayoutStyle.entries
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        layouts.forEachIndexed { index, style ->
                                            val selected = homeLayoutStyle == style
                                            Surface(
                                                onClick = { onHomeLayoutStyleChange(style) },
                                                shape = nxSegmentedItemShape(index, layouts.size),
                                                color = if (selected) scheme.surfaceContainerHigh else scheme.surfaceContainer,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("home_layout_option_${style.storageKey}")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 76.dp)
                                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    HomeLayoutMiniPreview(
                                                        style = style,
                                                        selected = selected
                                                    )
                                                    Spacer(Modifier.width(14.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = style.label,
                                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                            color = scheme.onSurface,
                                                            maxLines = 1
                                                        )
                                                        Spacer(Modifier.height(2.dp))
                                                        Text(
                                                            text = style.subtitle,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = scheme.onSurfaceVariant,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    if (selected) {
                                                        Spacer(Modifier.width(10.dp))
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = "Seleccionado",
                                                            tint = scheme.primary,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                Column {
                                    GroupCaption("ESTILO DE VELOCÍMETRO")
                                    val styles = SpeedometerStyle.entries
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        styles.forEachIndexed { index, style ->
                                            val selected = speedometerStyle == style
                                            SegmentedSettingsRow(
                                                title = style.label,
                                                subtitle = style.subtitle,
                                                subtitleMaxLines = 2,
                                                index = index,
                                                count = styles.size,
                                                leadingIcon = Icons.Rounded.Speed,
                                                leadingTint = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                                leadingBg = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
                                                showChevron = false,
                                                onClick = { onSpeedometerStyleChange(style) },
                                                testTag = "speedometer_style_${style.storageKey}",
                                                trailingContent = if (selected) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = "Seleccionado",
                                                            tint = scheme.primary,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                } else null
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                val suggestedMax = SpeedometerDefaults.suggestedMaxSpeed(
                                    brand = bike?.brand,
                                    model = bike?.model,
                                    displacementCc = bike?.displacementCc
                                )
                                Column {
                                    GroupCaption("VELOCIDAD MÁXIMA DEL VELOCÍMETRO")
                                    Surface(
                                        shape = RoundedCornerShape(26.dp),
                                        color = scheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                SpeedometerDefaults.MAX_SPEED_OPTIONS.forEach { opt ->
                                                    val selected = speedometerMaxKmh == opt
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (selected) scheme.primary else scheme.surfaceContainerHigh,
                                                        onClick = { onSpeedometerMaxKmhChange(opt) },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("speedometer_max_$opt")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(
                                                                text = "$opt",
                                                                style = MaterialTheme.typography.labelLarge.copy(
                                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                                    fontFeatureSettings = "tnum"
                                                                ),
                                                                color = if (selected) scheme.onPrimary else scheme.onSurface,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            val bikeHint = if (bike != null) {
                                                val label = listOf(bike.brand, bike.model)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" ")
                                                    .ifBlank { bike.nickname }
                                                "Sugerencia para $label (${bike.displacementCc} cc): $suggestedMax km/h"
                                            } else {
                                                "Sugerencia inicial: $suggestedMax km/h"
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = if (speedometerMaxUserSet) "$bikeHint · editable" else "$bikeHint · activa",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = scheme.onSurfaceVariant,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (speedometerMaxKmh != suggestedMax) {
                                                    Spacer(Modifier.width(8.dp))
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = scheme.primaryContainer,
                                                        onClick = { onSpeedometerMaxKmhChange(suggestedMax) },
                                                        modifier = Modifier.heightIn(min = 40.dp)
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                        ) {
                                                            Text(
                                                                text = "Usar $suggestedMax",
                                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                                color = scheme.onPrimaryContainer
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                Column {
                                    GroupCaption("LÍMITE DE VELOCIDAD (ALERTA VISUAL)")
                                    Surface(
                                        shape = RoundedCornerShape(26.dp),
                                        color = scheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                SpeedometerDefaults.SPEED_LIMIT_OPTIONS.forEach { limit ->
                                                    val selected = speedLimitKmh == limit
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (selected) scheme.primary else scheme.surfaceContainerHigh,
                                                        onClick = { onSpeedLimitKmhChange(limit) },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 44.dp)
                                                            .testTag("speed_limit_$limit")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(
                                                                text = "$limit",
                                                                style = MaterialTheme.typography.labelMedium.copy(
                                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                                    fontFeatureSettings = "tnum"
                                                                ),
                                                                color = if (selected) scheme.onPrimary else scheme.onSurface,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "Al superar $speedLimitKmh km/h solo cambia el color del velocímetro y del overlay (sin avisos ni banners).",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = scheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                Column {
                                    GroupCaption("AUDIO Y BLUETOOTH EN RUTA")
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        SegmentedSettingsRow(
                                            title = "Dispositivo Bluetooth favorito",
                                            subtitle = favoriteBt?.name ?: "Elegir intercomunicador o audífonos",
                                            index = 0,
                                            count = 2,
                                            leadingIcon = Icons.Rounded.Bluetooth,
                                            leadingTint = if (favoriteBt != null) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                            leadingBg = if (favoriteBt != null) scheme.primaryContainer else scheme.surfaceContainerHigh,
                                            onClick = { openFavoriteBluetoothFlow() },
                                            testTag = "settings_favorite_bt_row"
                                        )
                                        SegmentedSettingsRow(
                                            title = "Nombre de canción en Grabando",
                                            subtitle = if (songListenerEnabled) "Activado · solo local" else "Apagado · opcional",
                                            index = 1,
                                            count = 2,
                                            leadingIcon = Icons.Rounded.MusicNote,
                                            leadingTint = if (songListenerEnabled) semantic.onSuccessContainer else scheme.onSurfaceVariant,
                                            leadingBg = if (songListenerEnabled) semantic.successContainer else scheme.surfaceContainerHigh,
                                            onClick = { showSongListenerDialog = true },
                                            testTag = "settings_song_title_row"
                                        )
                                    }
                                }
                            }
                        }

                        "Respaldo" -> {
                            // SECCIÓN 1: RESPALDO EN LA NUBE (GOOGLE DRIVE)
                            item {
                                Column {
                                    GroupCaption("RESPALDO EN LA NUBE")
                                    val driveRows = if (driveState.connected) 3 else 1
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        SegmentedSettingsRow(
                                            title = if (driveState.connected) "Google Drive conectado" else "Conectar Google Drive",
                                            subtitle = when {
                                                driveBusy -> "Trabajando…"
                                                driveState.connected -> driveState.email ?: "Carpeta privada de la app"
                                                else -> "Guarda copias por dispositivo en tu carpeta privada"
                                            },
                                            index = 0,
                                            count = driveRows,
                                            leadingIcon = Icons.Rounded.CloudDone,
                                            leadingTint = if (driveState.connected) semantic.onSuccessContainer else scheme.onPrimaryContainer,
                                            leadingBg = if (driveState.connected) semantic.successContainer else scheme.primaryContainer,
                                            showChevron = !driveState.connected,
                                            onClick = if (!driveState.connected) ({ connectDrive() }) else null,
                                            testTag = "settings_drive_connect_row",
                                            trailingContent = if (driveState.connected) {
                                                { StatusPill("Activo", semantic.onSuccessContainer, semantic.successContainer) }
                                            } else null
                                        )
                                        if (driveState.connected) {
                                            SegmentedSettingsRow(
                                                title = "Respaldar este dispositivo",
                                                subtitle = if (driveState.lastBackupAt > 0) {
                                                    "${DriveBackup.currentDeviceName()} · " + SimpleDateFormat("d MMM, HH:mm", Locale("es", "MX"))
                                                        .format(Date(driveState.lastBackupAt))
                                                } else "${DriveBackup.currentDeviceName()} · v${BuildConfig.VERSION_NAME}",
                                                index = 1,
                                                count = driveRows,
                                                leadingIcon = Icons.Rounded.CloudUpload,
                                                leadingTint = semantic.onSuccessContainer,
                                                leadingBg = semantic.successContainer,
                                                onClick = {
                                                    if (!driveBusy) {
                                                        driveBusy = true
                                                        processingLabel = "Respaldando en Drive…"
                                                        scope.launch {
                                                            runCatching {
                                                                DriveBackup.backupNow(context, onExportBackupJson())
                                                            }.onSuccess {
                                                                refreshDrive()
                                                                loadCloudBackups()
                                                                onShowStatus("Respaldo guardado en Drive")
                                                            }.onFailure { e ->
                                                                refreshDrive()
                                                                onShowStatus(driveError(e))
                                                            }
                                                            driveBusy = false
                                                            processingLabel = null
                                                        }
                                                    }
                                                },
                                                testTag = "settings_drive_backup_now_row"
                                            )
                                            SegmentedSettingsRow(
                                                title = "Descargar lo más reciente",
                                                subtitle = "Muestra vista previa antes de reemplazar datos locales",
                                                index = 2,
                                                count = driveRows,
                                                leadingIcon = Icons.Rounded.FileDownload,
                                                leadingTint = scheme.onPrimaryContainer,
                                                leadingBg = scheme.primaryContainer,
                                                onClick = {
                                                    if (!driveBusy) {
                                                        driveBusy = true
                                                        processingLabel = "Preparando vista previa…"
                                                        scope.launch {
                                                            runCatching {
                                                                DriveBackup.downloadLatestForPreview(context)
                                                            }.onSuccess { preview ->
                                                                pendingBackupPreview = preview
                                                            }.onFailure { e ->
                                                                refreshDrive()
                                                                onShowStatus(driveError(e))
                                                            }
                                                            driveBusy = false
                                                            processingLabel = null
                                                        }
                                                    }
                                                },
                                                testTag = "settings_drive_restore_row"
                                            )
                                        }
                                    }
                                }
                            }

                            if (driveState.connected) {
                                item {
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            GroupCaption("HISTORIAL EN LA NUBE")
                                            Surface(
                                                shape = CircleShape,
                                                color = scheme.surfaceContainerHigh,
                                                enabled = !cloudBackupsLoading,
                                                onClick = { loadCloudBackups() },
                                                modifier = Modifier.heightIn(min = 40.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Refresh,
                                                        contentDescription = "Actualizar historial",
                                                        tint = scheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "Actualizar",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = scheme.primary
                                                    )
                                                }
                                            }
                                        }
                                        when {
                                            cloudBackupsLoading && cloudBackups.isEmpty() -> {
                                                NxCard(containerColor = scheme.surfaceContainer) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        NxWavyCircularProgressIndicator(
                                                            size = 28.dp,
                                                            strokeWidth = 3.dp,
                                                            amplitude = 1.6.dp,
                                                            waveCount = 8,
                                                            color = scheme.primary
                                                        )
                                                        Text(
                                                            text = "Cargando historial de respaldos…",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = scheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                            cloudBackupsError != null && cloudBackups.isEmpty() -> {
                                                NxCard(containerColor = scheme.surfaceContainer) {
                                                    Text(
                                                        text = cloudBackupsError ?: "No se pudo consultar el historial.",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = scheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            cloudBackups.isEmpty() -> {
                                                NxCard(containerColor = scheme.surfaceContainer) {
                                                    Text(
                                                        text = "Aún no hay copias en Google Drive. Toca «Respaldar este dispositivo» para crear la primera.",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = scheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            else -> {
                                                val dateFmt = remember { SimpleDateFormat("d MMM yyyy · HH:mm", Locale.forLanguageTag("es-MX")) }
                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    cloudBackups.forEachIndexed { idx, entry ->
                                                        val whenText = if (entry.modifiedTimeMillis > 0L) {
                                                            dateFmt.format(Date(entry.modifiedTimeMillis))
                                                        } else {
                                                            "Fecha desconocida"
                                                        }
                                                        val verText = if (entry.appVersion != "—") "v${entry.appVersion}" else "Sin versión"
                                                        SegmentedSettingsRow(
                                                            title = entry.deviceName,
                                                            subtitle = "$whenText · $verText",
                                                            index = idx,
                                                            count = cloudBackups.size,
                                                            leadingIcon = Icons.Rounded.PhoneAndroid,
                                                            leadingTint = if (entry.isCurrentDevice) semantic.onSuccessContainer else scheme.onPrimaryContainer,
                                                            leadingBg = if (entry.isCurrentDevice) semantic.successContainer else scheme.primaryContainer,
                                                            trailingContent = if (entry.isCurrentDevice) {
                                                                { StatusPill("Este", semantic.onSuccessContainer, semantic.successContainer) }
                                                            } else null,
                                                            onClick = {
                                                                if (!driveBusy) {
                                                                    driveBusy = true
                                                                    processingLabel = "Descargando vista previa…"
                                                                    scope.launch {
                                                                        runCatching {
                                                                            DriveBackup.downloadBackupForPreview(context, entry)
                                                                        }.onSuccess { preview ->
                                                                            pendingBackupPreview = preview
                                                                        }.onFailure { e ->
                                                                            onShowStatus(driveError(e))
                                                                        }
                                                                        driveBusy = false
                                                                        processingLabel = null
                                                                    }
                                                                }
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                NxToggleCard(
                                    title = "Subida diaria automática",
                                    subtitle = if (driveState.connected) {
                                        "Solo sube copias a Drive · nunca pisa tus datos locales"
                                    } else {
                                        "Conecta Google Drive primero para activarla"
                                    },
                                    icon = Icons.Rounded.AutoAwesome,
                                    checked = autoDrive && driveState.connected,
                                    onCheckedChange = { enabled ->
                                        if (driveState.connected) {
                                            autoDrive = enabled
                                            DriveBackup.setAutoEnabled(context, enabled)
                                            refreshDrive()
                                        }
                                    }
                                )
                            }
                            if (!driveState.lastStatus.isNullOrBlank()) {
                                item {
                                    Text(
                                        text = driveState.lastStatus!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                }
                            }

                            // SECCIÓN 2: RESPALDO LOCAL (ARCHIVO JSON)
                            item {
                                Column {
                                    GroupCaption("RESPALDO LOCAL")
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        SegmentedSettingsRow(
                                            title = "Guardar respaldo en archivo",
                                            subtitle = "Exporta un archivo JSON en tu teléfono",
                                            index = 0,
                                            count = 2,
                                            leadingIcon = Icons.Rounded.CloudUpload,
                                            leadingTint = scheme.onSecondaryContainer,
                                            leadingBg = scheme.secondaryContainer,
                                            onClick = { exportLauncher.launch("copiloto-nx-respaldo.json") },
                                            testTag = "settings_export_backup_row"
                                        )
                                        SegmentedSettingsRow(
                                            title = "Restaurar desde archivo",
                                            subtitle = "Importa un respaldo JSON guardado antes",
                                            index = 1,
                                            count = 2,
                                            leadingIcon = Icons.Rounded.FileDownload,
                                            leadingTint = scheme.onSecondaryContainer,
                                            leadingBg = scheme.secondaryContainer,
                                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                            testTag = "settings_import_backup_row"
                                        )
                                    }
                                }
                            }
                            if (driveState.connected) {
                                item {
                                    SegmentedSettingsRow(
                                        title = "Desconectar Google Drive",
                                        subtitle = "Apaga la subida diaria y desconecta esta cuenta",
                                        index = 0,
                                        count = 1,
                                        leadingIcon = Icons.Rounded.Lock,
                                        leadingTint = semantic.onErrorSoft,
                                        leadingBg = semantic.errorPillContainer,
                                        onClick = { if (!driveBusy) confirmDriveDisconnect = true },
                                        testTag = "settings_drive_disconnect_row"
                                    )
                                }
                            }
                        }

                        "Restablecer datos" -> {
                            item {
                                Column {
                                    GroupCaption("COPIAS LOCALES")
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        SegmentedSettingsRow(
                                            title = "Guardar respaldo en archivo",
                                            subtitle = "Exporta un archivo JSON antes de reiniciar",
                                            index = 0,
                                            count = 2,
                                            leadingIcon = Icons.Rounded.CloudUpload,
                                            leadingTint = scheme.onPrimaryContainer,
                                            leadingBg = scheme.primaryContainer,
                                            onClick = { exportLauncher.launch("copiloto-nx-respaldo.json") },
                                            testTag = "settings_reset_export_row"
                                        )
                                        SegmentedSettingsRow(
                                            title = "Restaurar desde archivo",
                                            subtitle = "Importa una copia JSON guardada antes",
                                            index = 1,
                                            count = 2,
                                            leadingIcon = Icons.Rounded.FileDownload,
                                            leadingTint = scheme.onPrimaryContainer,
                                            leadingBg = scheme.primaryContainer,
                                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                            testTag = "settings_reset_import_row"
                                        )
                                    }
                                }
                            }
                            item {
                                Column {
                                    GroupCaption("REINICIO")
                                    SegmentedSettingsRow(
                                        title = "Reiniciar aplicación",
                                        subtitle = "Borra permanentemente todos los datos locales",
                                        index = 0,
                                        count = 1,
                                        leadingIcon = Icons.Rounded.RestartAlt,
                                        leadingTint = semantic.onErrorSoft,
                                        leadingBg = semantic.errorPillContainer,
                                        onClick = { confirmResetAll = true },
                                        testTag = "settings_reset_all_row"
                                    )
                                }
                            }
                        }

                        "GPS y batería" -> {
                            item {
                                NxCard(containerColor = scheme.surfaceContainer) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        NxIconBadge(
                                            icon = if (batteryUnrestricted) Icons.Rounded.CheckCircle else Icons.Rounded.BatterySaver,
                                            tint = if (batteryUnrestricted) semantic.onSuccessContainer else scheme.onSecondaryContainer,
                                            backgroundColor = if (batteryUnrestricted) semantic.successContainer else scheme.secondaryContainer,
                                            size = 48.dp,
                                            iconSize = 24.dp
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (batteryUnrestricted) "Batería sin restricción" else "Android puede pausar el GPS",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = scheme.onSurface
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = if (batteryUnrestricted) {
                                                    "Tu teléfono permite que Copiloto NX grabe viajes en segundo plano."
                                                } else {
                                                    "Configura la batería sin restricción y la ubicación en Permitir siempre."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = scheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                Column {
                                    GroupCaption("GRABACIÓN CONFIABLE")
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        SegmentedSettingsRow(
                                            title = "Batería sin restricción",
                                            subtitle = "Guía paso a paso para $manufacturer $model",
                                            index = 0,
                                            count = 4,
                                            leadingIcon = Icons.Rounded.BatterySaver,
                                            leadingTint = semantic.onSuccessContainer,
                                            leadingBg = semantic.successContainer,
                                            onClick = { systemSettingsFeedback = null; showBatteryGuide = true },
                                            testTag = "settings_battery_guide_row"
                                        )
                                        SegmentedSettingsRow(
                                            title = "Permisos de ubicación",
                                            subtitle = "Permitir siempre con pantalla apagada",
                                            index = 1,
                                            count = 4,
                                            leadingIcon = Icons.Rounded.LocationOn,
                                            leadingTint = scheme.onPrimaryContainer,
                                            leadingBg = scheme.primaryContainer,
                                            onClick = { openLocationSettings() },
                                            testTag = "settings_location_permission_row"
                                        )
                                        SegmentedSettingsRow(
                                            title = "Lista de optimización de batería",
                                            subtitle = "Alternativa directa del sistema",
                                            index = 2,
                                            count = 4,
                                            leadingIcon = Icons.Rounded.Tune,
                                            leadingTint = scheme.onPrimaryContainer,
                                            leadingBg = scheme.primaryContainer,
                                            onClick = { openBatteryOptimizationList() }
                                        )
                                        SegmentedSettingsRow(
                                            title = "Ajustes generales del teléfono",
                                            subtitle = "Si tu marca bloquea el acceso directo",
                                            index = 3,
                                            count = 4,
                                            leadingIcon = Icons.Rounded.Settings,
                                            leadingTint = scheme.onSurfaceVariant,
                                            leadingBg = scheme.surfaceContainerHigh,
                                            onClick = { openGeneralSettings("Ajustes > Apps > Copiloto NX > Batería > Sin restricción") }
                                        )
                                    }
                                }
                            }
                            if (!systemSettingsFeedback.isNullOrBlank()) {
                                item {
                                    NxCard(containerColor = scheme.primaryContainer) {
                                        Text(
                                            text = systemSettingsFeedback.orEmpty(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = scheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        "Actualizaciones" -> {
                            item {
                                val pulseTransition = rememberInfiniteTransition(label = "updatePulse")
                                val pulseScale by pulseTransition.animateFloat(
                                    initialValue = 1f,
                                    targetValue = if (checkingUpdate || downloadingUpdate) 1.07f else 1f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(durationMillis = 900),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "updatePulseScale"
                                )
                                val heroIcon = when {
                                    updateError -> Icons.Rounded.ErrorOutline
                                    downloadedUpdate != null -> Icons.Rounded.CheckCircle
                                    downloadingUpdate -> Icons.Rounded.Download
                                    availableUpdate != null -> Icons.Rounded.SystemUpdate
                                    checkingUpdate -> Icons.Rounded.Refresh
                                    else -> Icons.Rounded.CheckCircle
                                }
                                val heroTint = when {
                                    updateError -> semantic.onErrorSoft
                                    downloadedUpdate != null -> semantic.onSuccessContainer
                                    availableUpdate != null || downloadingUpdate || checkingUpdate -> scheme.onPrimaryContainer
                                    else -> semantic.onSuccessContainer
                                }
                                val heroBg = when {
                                    updateError -> semantic.errorPillContainer
                                    downloadedUpdate != null -> semantic.successContainer
                                    availableUpdate != null || downloadingUpdate || checkingUpdate -> scheme.primaryContainer
                                    else -> semantic.successContainer
                                }
                                NxCard(
                                    containerColor = scheme.surfaceContainer,
                                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 28.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(104.dp)
                                                .scale(pulseScale)
                                                .clip(CircleShape)
                                                .background(heroBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = heroIcon,
                                                contentDescription = null,
                                                tint = heroTint,
                                                modifier = Modifier.size(52.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(22.dp))
                                        Text(
                                            text = when {
                                                checkingUpdate -> "Buscando actualizaciones"
                                                downloadedUpdate != null -> "Descarga confirmada"
                                                downloadingUpdate -> "Descargando actualización"
                                                updateError -> "No se pudo comprobar"
                                                availableUpdate != null -> "Actualización disponible"
                                                else -> "Ya estás en la última versión"
                                            },
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = scheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = when {
                                                checkingUpdate -> "Revisando si hay una versión nueva de Copiloto NX."
                                                downloadedUpdate != null -> "Copiloto NX ${downloadedUpdate.version} ya está en tu teléfono. Tú decides cuándo instalarla."
                                                downloadingUpdate -> "Android muestra el avance en Descargas. Puedes salir de esta pantalla; si cambia tu red, la descarga sigue o se reintenta."
                                                availableUpdate != null -> {
                                                    val pubDate = ReleaseNotesStore.formatReleaseDateEs(availableUpdate!!.publishedAt)
                                                    val subtitleParts = buildList {
                                                        add("Versión ${availableUpdate!!.version}")
                                                        if (pubDate.isNotBlank()) add(pubDate)
                                                    }.joinToString(" · ")
                                                    subtitleParts
                                                }
                                                else -> updateStatus ?: "Revisa si hay una versión nueva de Copiloto NX."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = scheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        StatusPill(
                                            label = "Versión actual ${BuildConfig.VERSION_NAME}",
                                            tint = scheme.onPrimaryContainer,
                                            backgroundColor = scheme.primaryContainer
                                        )
                                        if (availableUpdate != null && availableUpdate!!.notes.isNotBlank()) {
                                            Spacer(Modifier.height(18.dp))
                                            Surface(
                                                shape = RoundedCornerShape(22.dp),
                                                color = scheme.surfaceContainerHigh,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(16.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = availableUpdate!!.title.ifBlank {
                                                            "Novedades de v${availableUpdate!!.version}"
                                                        },
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = scheme.onSurface
                                                    )
                                                    NxMarkdownText(markdown = availableUpdate!!.notes)
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(24.dp))
                                        when {
                                            checkingUpdate -> {
                                                NxWavyCircularProgressIndicator(
                                                    size = 62.dp,
                                                    strokeWidth = 5.dp,
                                                    amplitude = 3.2.dp,
                                                    color = scheme.primary,
                                                    ambientGlow = true
                                                )
                                                Spacer(Modifier.height(18.dp))
                                                SecondaryNxButton(
                                                    text = "Cancelar búsqueda",
                                                    tint = scheme.primary,
                                                    onClick = { cancelCheckForUpdates() }
                                                )
                                            }
                                            downloadingUpdate -> {
                                                val progress = downloadProgress
                                                val percent = progress?.percent
                                                if (percent != null) {
                                                    NxWavyLinearProgressIndicator(
                                                        progress = percent / 100f,
                                                        strokeWidth = 5.dp,
                                                        amplitude = 3.2.dp,
                                                        color = scheme.primary,
                                                        trackColor = scheme.primaryContainer
                                                    )
                                                    Spacer(Modifier.height(12.dp))
                                                    Text(
                                                        text = "$percent % descargado",
                                                        color = scheme.onSurface,
                                                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
                                                    )
                                                } else {
                                                    NxWavyLinearProgressIndicator(
                                                        strokeWidth = 5.dp,
                                                        amplitude = 3.2.dp,
                                                        color = scheme.primary,
                                                        trackColor = scheme.primaryContainer
                                                    )
                                                    Spacer(Modifier.height(12.dp))
                                                    Text(
                                                        text = "Descargando…",
                                                        color = scheme.onSurface,
                                                        style = MaterialTheme.typography.titleLarge
                                                    )
                                                }
                                                if (progress != null && progress.totalBytes > 0) {
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        text = "${progress.downloadedBytes / 1024 / 1024} MB de ${progress.totalBytes / 1024 / 1024} MB",
                                                        color = scheme.onSurfaceVariant,
                                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                                                    )
                                                }
                                                Spacer(Modifier.height(18.dp))
                                                SecondaryNxButton(
                                                    text = "Seguir en segundo plano",
                                                    tint = scheme.primary,
                                                    onClick = { settingsPage = null }
                                                )
                                                Spacer(Modifier.height(10.dp))
                                                SecondaryNxButton(
                                                    text = "Cancelar descarga",
                                                    tint = semantic.onErrorSoft,
                                                    onClick = { cancelDownloadUpdate() }
                                                )
                                            }
                                            downloadedUpdate != null -> {
                                                PrimaryNxButton(
                                                    text = "Instalar ahora ${downloadedUpdate.version}",
                                                    icon = Icons.Rounded.SystemUpdate,
                                                    onClick = { installDownloadedUpdate() }
                                                )
                                                Spacer(Modifier.height(10.dp))
                                                SecondaryNxButton(
                                                    text = "Instalar después",
                                                    tint = scheme.onSurfaceVariant,
                                                    onClick = { settingsPage = null }
                                                )
                                            }
                                            availableUpdate != null -> {
                                                PrimaryNxButton(
                                                    text = "Descargar ${availableUpdate!!.version}",
                                                    icon = Icons.Rounded.Download,
                                                    onClick = { confirmDownload = true }
                                                )
                                                Spacer(Modifier.height(10.dp))
                                                SecondaryNxButton(
                                                    text = "Buscar de nuevo",
                                                    tint = scheme.primary,
                                                    onClick = { checkForUpdates() }
                                                )
                                            }
                                            else -> {
                                                PrimaryNxButton(
                                                    text = if (updateError) "Intentar de nuevo" else "Buscar actualizaciones",
                                                    icon = Icons.Rounded.Refresh,
                                                    onClick = { checkForUpdates() }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                SegmentedSettingsRow(
                                    title = "Registro de cambios",
                                    subtitle = "Historial de versiones y novedades",
                                    index = 0,
                                    count = 1,
                                    leadingIcon = Icons.Rounded.History,
                                    leadingTint = scheme.onPrimaryContainer,
                                    leadingBg = scheme.primaryContainer,
                                    onClick = { openChangelogFrom("Actualizaciones") },
                                    testTag = "settings_changelog_row"
                                )
                            }
                            item {
                                Text(
                                    text = "Copiloto NX revisa una vez al día y te avisa solo si hay una versión nueva.",
                                    color = scheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                                )
                            }
                        }

                        "Registro de cambios" -> {
                            val feed = changelogFeed
                            val releases = feed?.releases.orEmpty()

                            if (changelogLoading && releases.isNotEmpty()) {
                                item {
                                    NxWavyLinearProgressIndicator(
                                        color = scheme.primary,
                                        trackColor = scheme.primaryContainer
                                    )
                                }
                            }

                            if (feed?.errorMessage != null) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = scheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = scheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = feed.errorMessage,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = scheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            if (changelogLoading && releases.isEmpty()) {
                                item {
                                    NxCard(
                                        containerColor = scheme.surfaceContainer,
                                        contentPadding = PaddingValues(vertical = 36.dp, horizontal = 24.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            NxWavyCircularProgressIndicator(
                                                size = 56.dp,
                                                strokeWidth = 5.dp,
                                                amplitude = 3.dp,
                                                color = scheme.primary,
                                                ambientGlow = true
                                            )
                                            Text(
                                                text = "Cargando historial de versiones…",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = scheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else if (releases.isEmpty()) {
                                item {
                                    NxCard(
                                        containerColor = scheme.surfaceContainer,
                                        contentPadding = PaddingValues(vertical = 28.dp, horizontal = 22.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            NxIconBadge(
                                                icon = Icons.Rounded.History,
                                                tint = scheme.onPrimaryContainer,
                                                backgroundColor = scheme.primaryContainer,
                                                size = 52.dp,
                                                iconSize = 26.dp
                                            )
                                            Text(
                                                text = "Sin historial disponible",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = scheme.onSurface
                                            )
                                            Text(
                                                text = "Conéctate a internet y toca Recargar para consultar GitHub Releases.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = scheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            PrimaryNxButton(
                                                text = "Reintentar",
                                                icon = Icons.Rounded.Refresh,
                                                onClick = { loadChangelog(forceRefresh = true) }
                                            )
                                        }
                                    }
                                }
                            } else {
                                if (feed != null && feed.fetchedAtMillis > 0L) {
                                    item {
                                        val stamp = ReleaseNotesStore.formatCacheTimestampEs(feed.fetchedAtMillis)
                                        Text(
                                            text = if (feed.fromCache) {
                                                "Copia local · actualizada $stamp"
                                            } else {
                                                "Actualizado $stamp"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }
                                }
                                itemsIndexed(releases, key = { _, item -> item.tagName }) { _, entry ->
                                    val expanded = entry.tagName in expandedReleaseTags
                                    ChangelogReleaseCard(
                                        entry = entry,
                                        expanded = expanded,
                                        onToggleExpand = {
                                            expandedReleaseTags = if (expanded) {
                                                expandedReleaseTags - entry.tagName
                                            } else {
                                                expandedReleaseTags + entry.tagName
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        "Diagnóstico" -> {
                            item {
                                Column {
                                    GroupCaption("SOPORTE CLOUD NX")
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        SegmentedSettingsRow(
                                            title = "Reportar error por correo",
                                            subtitle = when {
                                                diagnosticShareBusy -> "Preparando reporte y adjunto…"
                                                detailedDiagnostics -> "$CLOUD_NX_SUPPORT_EMAIL · adjunto detallado"
                                                else -> "$CLOUD_NX_SUPPORT_EMAIL · adjunto sanitizado"
                                            },
                                            index = 0,
                                            count = 3,
                                            leadingIcon = Icons.Rounded.Email,
                                            leadingTint = scheme.onPrimaryContainer,
                                            leadingBg = scheme.primaryContainer,
                                            onClick = { reportErrorByEmail() },
                                            enabled = !diagnosticShareBusy,
                                            testTag = "settings_report_error_email_row"
                                        )
                                        SegmentedSettingsRow(
                                            title = "Compartir registro",
                                            subtitle = if (diagnosticShareBusy) "Preparando archivo…" else "Alternativa si no usas correo",
                                            index = 1,
                                            count = 3,
                                            leadingIcon = Icons.Rounded.Share,
                                            leadingTint = scheme.onPrimaryContainer,
                                            leadingBg = scheme.primaryContainer,
                                            onClick = { shareDiagnostic() },
                                            enabled = !diagnosticShareBusy,
                                            testTag = "settings_share_logs_row"
                                        )
                                        SegmentedSettingsRow(
                                            title = "Batería sin restricción",
                                            subtitle = "Guía para evitar cortes del GPS",
                                            index = 2,
                                            count = 3,
                                            leadingIcon = Icons.Rounded.BatterySaver,
                                            leadingTint = semantic.onSuccessContainer,
                                            leadingBg = semantic.successContainer,
                                            onClick = { systemSettingsFeedback = null; showBatteryGuide = true },
                                            testTag = "settings_battery_row"
                                        )
                                    }
                                }
                            }
                            item {
                                NxToggleCard(
                                    title = "Diagnóstico detallado",
                                    subtitle = if (detailedDiagnostics) {
                                        "Activado · puede incluir coordenadas GPS"
                                    } else {
                                        "Desactivado · sanitizado sin coordenadas"
                                    },
                                    icon = Icons.Rounded.Info,
                                    checked = detailedDiagnostics,
                                    onCheckedChange = { enabled ->
                                        if (!diagnosticShareBusy) {
                                            detailedDiagnostics = enabled
                                            context.getSharedPreferences("copiloto_nx", Context.MODE_PRIVATE)
                                                .edit().putBoolean("diagnostic_detailed", detailedDiagnostics).apply()
                                            onShowStatus(
                                                if (detailedDiagnostics) "Diagnóstico detallado activado solo para tus registros"
                                                else "Diagnóstico detallado desactivado"
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("settings_detailed_logs_row")
                                )
                            }
                        }

                        "Acerca de" -> {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Surface(
                                        shape = nxSegmentedItemShape(0, 3),
                                        color = scheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 20.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            NxIconBadge(
                                                icon = Icons.Rounded.TwoWheeler,
                                                tint = scheme.onPrimaryContainer,
                                                backgroundColor = scheme.primaryContainer,
                                                size = 54.dp,
                                                iconSize = 28.dp
                                            )
                                            Spacer(Modifier.width(16.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Copiloto NX",
                                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = scheme.onSurface
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = "Versión ${BuildConfig.VERSION_NAME} · Compilación ${BuildConfig.VERSION_CODE}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = scheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "Creado por Nando con Muse",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = scheme.onSurfaceVariant.copy(alpha = 0.80f)
                                                )
                                            }
                                        }
                                    }
                                    SegmentedSettingsRow(
                                        title = "Privacidad",
                                        subtitle = "Tus viajes, gasolina y documentos se guardan solo en tu teléfono. Nada se sube sin tu permiso.",
                                        subtitleMaxLines = 3,
                                        index = 1,
                                        count = 3,
                                        leadingIcon = Icons.Rounded.PrivacyTip,
                                        leadingTint = semantic.onSuccessContainer,
                                        leadingBg = semantic.successContainer,
                                        showChevron = false
                                    )
                                    SegmentedSettingsRow(
                                        title = "Registro de cambios",
                                        subtitle = "Historial de versiones y mejoras",
                                        index = 2,
                                        count = 3,
                                        leadingIcon = Icons.Rounded.History,
                                        leadingTint = scheme.onSurfaceVariant,
                                        leadingBg = scheme.surfaceContainerHigh,
                                        onClick = { openChangelogFrom("Acerca de") }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBatteryGuide) {
        BackHandler { showBatteryGuide = false }
        AlertDialog(
            onDismissRequest = { showBatteryGuide = false },
            containerColor = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            icon = {
                NxIconBadge(
                    icon = Icons.Rounded.BatterySaver,
                    tint = semantic.onSuccessContainer,
                    backgroundColor = semantic.successContainer,
                    size = 48.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    "Batería sin restricción",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (batteryUnrestricted) "Ya está sin restricción en este teléfono. El GPS tiene permiso para seguir grabando."
                        else "Android todavía puede dormir Copiloto NX y cortar el GPS en segundo plano.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurface
                    )
                    Text(
                        "Tu teléfono: $manufacturer $model · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.primary
                    )
                    Text(brandSteps, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    Text(
                        "Ruta manual: 1) Abre Ajustes del teléfono. 2) Entra a Apps y busca Copiloto NX. 3) Toca Batería. 4) Elige Sin restricción. Para ubicación: Permisos > Ubicación > Permitir siempre.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                    Text(
                        "Algunas versiones de Android y marcas bloquean o esconden el botón directo. Si tocas y sigues aquí, no es tu culpa: usa una alternativa o la ruta manual.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                    if (!systemSettingsFeedback.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = scheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = systemSettingsFeedback.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                    TextButton(onClick = { openBatteryOptimizationList() }) {
                        Text("Abrir lista de optimización de batería", color = scheme.primary)
                    }
                    TextButton(onClick = {
                        openGeneralSettings("Ajustes > Apps > Copiloto NX > Batería > Sin restricción")
                    }) {
                        Text("Abrir Ajustes generales", color = scheme.primary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { openBatterySettings() }) {
                    Text(
                        if (batteryUnrestricted) "Revisar ficha de la app" else "Abrir ficha de la app",
                        color = scheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatteryGuide = false }) {
                    Text("Entendido", color = scheme.onSurfaceVariant)
                }
            }
        )
    }

    if (confirmDownload && availableUpdate != null) {
        val info = availableUpdate!!
        AlertDialog(
            onDismissRequest = { confirmDownload = false },
            containerColor = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            icon = {
                NxIconBadge(
                    icon = Icons.Rounded.Download,
                    tint = scheme.onPrimaryContainer,
                    backgroundColor = scheme.primaryContainer,
                    size = 48.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    "¿Descargar Copiloto NX ${info.version}?",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Son unos ${if (info.sizeBytes > 0) (info.sizeBytes / 1024 / 1024).coerceAtLeast(1) else 18} MB. Android mostrará el avance en Descargas y la barra de estado, seguirá si cambia tu red y podrás cancelarla. Al terminar te pediremos confirmar la instalación.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                    if (info.notes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = scheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            NxMarkdownText(
                                markdown = info.notes,
                                maxBlocks = 8,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { downloadAvailableUpdate() }) {
                    Text("Descargar", color = scheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDownload = false }) {
                    Text("Ahora no", color = scheme.onSurfaceVariant)
                }
            }
        )
    }

    pendingBackupPreview?.let { preview ->
        val entry = preview.entry
        val dateText = remember(preview.exportedAtMillis, entry?.modifiedTimeMillis) {
            val ms = entry?.modifiedTimeMillis?.takeIf { it > 0L } ?: preview.exportedAtMillis
            if (ms > 0L) {
                SimpleDateFormat("d MMM yyyy · HH:mm", Locale.forLanguageTag("es-MX")).format(Date(ms))
            } else {
                "Fecha desconocida"
            }
        }
        AlertDialog(
            onDismissRequest = { if (!driveBusy) pendingBackupPreview = null },
            containerColor = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            icon = {
                NxIconBadge(
                    icon = Icons.Rounded.FileDownload,
                    tint = scheme.onPrimaryContainer,
                    backgroundColor = scheme.primaryContainer,
                    size = 48.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    text = "Vista previa del respaldo",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = scheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = entry?.deviceName ?: "Respaldo de Drive",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = scheme.onSurface
                            )
                            Text(
                                text = "$dateText · ${if (!entry?.appVersion.isNullOrBlank() && entry?.appVersion != "—") "v${entry?.appVersion}" else "Versión no registrada"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                            preview.primaryBikeName?.let { bName ->
                                val odoPart = preview.odometerKm?.let { " · ${Formatters.km(it)}" }.orEmpty()
                                Text(
                                    text = "Moto principal: $bName$odoPart",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.primary
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = scheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Contenido de esta copia",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = scheme.onSurface
                            )
                            Text(
                                text = "• Motos: ${preview.bikeCount}\n" +
                                    "• Viajes: ${preview.tripCount}\n" +
                                    "• Cargas de gasolina: ${preview.fuelCount}\n" +
                                    "• Servicios y recordatorios: ${preview.serviceCount} / ${preview.reminderCount}\n" +
                                    "• Gastos y documentos: ${preview.expenseCount} / ${preview.documentCount}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Al confirmar, se reemplazarán los datos locales actuales de este teléfono por los de esta copia. Ningún dato se sobrescribe hasta que confirmes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.onErrorSoft
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !driveBusy,
                    onClick = {
                        val chosen = preview
                        pendingBackupPreview = null
                        driveBusy = true
                        processingLabel = "Restaurando copia…"
                        scope.launch {
                            runCatching {
                                onImportBackupJson(chosen.rawJson)
                                DriveBackup.markRestored(context, chosen.entry?.deviceName)
                            }.onSuccess {
                                refreshDrive()
                                onShowStatus("Respaldo restaurado correctamente")
                            }.onFailure { e ->
                                refreshDrive()
                                onShowStatus(driveError(e))
                            }
                            driveBusy = false
                            processingLabel = null
                        }
                    }
                ) {
                    Text("Confirmar y restaurar", color = semantic.onErrorSoft, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !driveBusy,
                    onClick = { pendingBackupPreview = null }
                ) {
                    Text("Cancelar", color = scheme.onSurfaceVariant)
                }
            }
        )
    }

    if (confirmDriveRestore) {
        NxConfirmDialog(
            title = "¿Restaurar desde Drive?",
            message = "Se reemplazarán los datos locales actuales por el último respaldo guardado en tu carpeta privada de Drive.",
            confirmLabel = "Restaurar",
            isDestructive = true,
            onConfirm = {
                confirmDriveRestore = false
                driveBusy = true
                processingLabel = "Restaurando desde Drive…"
                scope.launch {
                    runCatching {
                        val json = DriveBackup.downloadLatest(context)
                        onImportBackupJson(json)
                    }.onSuccess {
                        refreshDrive()
                        onShowStatus("Respaldo de Drive restaurado")
                    }.onFailure { e ->
                        refreshDrive()
                        onShowStatus(driveError(e))
                    }
                    driveBusy = false
                    processingLabel = null
                }
            },
            onDismiss = { confirmDriveRestore = false }
        )
    }

    if (confirmDriveDisconnect) {
        NxConfirmDialog(
            title = "¿Desconectar Google Drive?",
            message = "Se desconectará esta app y se apagará el respaldo diario. El respaldo ya guardado en Drive no se borra; si quieres revocar el permiso por completo, hazlo desde tu cuenta de Google.",
            confirmLabel = "Desconectar",
            isDestructive = true,
            onConfirm = {
                confirmDriveDisconnect = false
                driveBusy = true
                scope.launch {
                    runCatching { DriveBackup.disconnect(context) }
                        .onSuccess {
                            refreshDrive()
                            onShowStatus("Google Drive desconectado")
                        }
                        .onFailure { e ->
                            refreshDrive()
                            onShowStatus(driveError(e))
                        }
                    driveBusy = false
                }
            },
            onDismiss = { confirmDriveDisconnect = false }
        )
    }

    if (pendingImportUri != null) {
        NxConfirmDialog(
            title = "¿Restaurar este respaldo?",
            message = "Se reemplazarán los datos locales actuales por los del archivo elegido. Si quieres conservar lo de hoy, guarda primero un respaldo nuevo.",
            confirmLabel = "Restaurar",
            isDestructive = true,
            onConfirm = {
                pendingImportUri?.let(onImportBackup)
                pendingImportUri = null
            },
            onDismiss = { pendingImportUri = null }
        )
    }

    if (showDiagnosticUpload) {
        AlertDialog(
            onDismissRequest = { if (!diagnosticBusy) showDiagnosticUpload = false },
            containerColor = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "Enviar diagnóstico",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val receipt = diagnosticReceipt
                    if (receipt != null) {
                        Text(
                            text = "Listo, tu registro llegó a Cloud NX. Folio ${receipt.receipt}" +
                                (formatDiagnosticReceiptDate(receipt.receivedAt)?.let { " · $it" } ?: "") +
                                ". Se borra solo a los 14 días.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Se subirá el registro de la app (versión, Android, dispositivo y eventos) " +
                                "a un espacio privado de Cloud NX. Por defecto va sin coordenadas, placas, " +
                                "correos ni contraseñas, y se borra solo a los 14 días. Nada se envía hasta " +
                                "que toques Enviar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(enabled = !diagnosticBusy) { diagnosticDetailedSend = !diagnosticDetailedSend }
                        ) {
                            Checkbox(
                                checked = diagnosticDetailedSend,
                                onCheckedChange = { diagnosticDetailedSend = it },
                                enabled = !diagnosticBusy
                            )
                            Text(
                                text = "Incluir diagnóstico detallado (puede llevar coordenadas)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurface
                            )
                        }
                        OutlinedTextField(
                            value = diagnosticCode,
                            onValueChange = { diagnosticCode = it },
                            label = { Text("Tu código de envío") },
                            singleLine = true,
                            enabled = !diagnosticBusy,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = scheme.surfaceContainerHighest,
                                unfocusedContainerColor = scheme.surfaceContainerHighest,
                                focusedBorderColor = scheme.primary,
                                unfocusedBorderColor = Color.Transparent,
                                cursorColor = scheme.primary,
                                focusedTextColor = scheme.onSurface,
                                unfocusedTextColor = scheme.onSurface,
                                focusedLabelColor = scheme.primary,
                                unfocusedLabelColor = scheme.onSurfaceVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(enabled = !diagnosticBusy) { diagnosticRememberCode = !diagnosticRememberCode }
                        ) {
                            Checkbox(
                                checked = diagnosticRememberCode,
                                onCheckedChange = { diagnosticRememberCode = it },
                                enabled = !diagnosticBusy
                            )
                            Text(
                                text = "Recordar el código en este teléfono",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurface
                            )
                        }
                        if (diagnosticBusy) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                NxWavyCircularProgressIndicator(
                                    size = 28.dp,
                                    strokeWidth = 3.dp,
                                    amplitude = 1.6.dp,
                                    waveCount = 8,
                                    color = scheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Enviando…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                        diagnosticError?.let { error ->
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantic.onErrorSoft
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (diagnosticReceipt != null) {
                    TextButton(onClick = { showDiagnosticUpload = false }) {
                        Text(
                            text = "Cerrar",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.primary
                        )
                    }
                } else {
                    TextButton(
                        onClick = { sendDiagnostic() },
                        enabled = !diagnosticBusy && diagnosticCode.isNotBlank()
                    ) {
                        Text(
                            text = "Enviar",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!diagnosticBusy && diagnosticCode.isNotBlank()) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            },
            dismissButton = {
                if (diagnosticReceipt == null) {
                    TextButton(
                        onClick = { showDiagnosticUpload = false },
                        enabled = !diagnosticBusy
                    ) {
                        Text(
                            text = "Cancelar",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
        )
    }

    if (confirmResetAll) {
        NxConfirmDialog(
            title = "¿Reiniciar todo?",
            message = "Se borrarán permanentemente todos los datos locales de tu moto, cargas, servicios, gastos, viajes y documentos guardados.",
            confirmLabel = "Borrar todo",
            isDestructive = true,
            onConfirm = {
                confirmResetAll = false
                onResetAllData()
            },
            onDismiss = { confirmResetAll = false }
        )
    }

    if (showBtPermissionExplain) {
        AlertDialog(
            onDismissRequest = { showBtPermissionExplain = false },
            containerColor = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            icon = {
                NxIconBadge(
                    icon = Icons.Rounded.Bluetooth,
                    tint = scheme.onPrimaryContainer,
                    backgroundColor = scheme.primaryContainer,
                    size = 48.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    text = "Permiso de dispositivos cercanos",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Lo usamos solo para mostrarte tu lista de audífonos o intercomunicadores Bluetooth ya emparejados y guardar tu favorito.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBtPermissionExplain = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        } else {
                            pairedBtDevices = BluetoothAudioHelper.getPairedDevices(context)
                            showBtPickerDialog = true
                        }
                    }
                ) {
                    Text("Continuar", color = scheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBtPermissionExplain = false }) {
                    Text("Ahora no", color = scheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showBtPermissionDenied) {
        AlertDialog(
            onDismissRequest = { showBtPermissionDenied = false },
            containerColor = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            icon = {
                NxIconBadge(
                    icon = Icons.Rounded.Bluetooth,
                    tint = scheme.onPrimaryContainer,
                    backgroundColor = scheme.primaryContainer,
                    size = 48.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    text = "Permiso Bluetooth denegado",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Sin permiso de dispositivos cercanos no podemos leer tus audífonos emparejados. Puedes activarlo cuando quieras en Ajustes de la app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBtPermissionDenied = false
                        BluetoothAudioHelper.openAppSettings(context)
                    }
                ) {
                    Text("Ajustes de la app", color = scheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBtPermissionDenied = false }) {
                    Text("Cerrar", color = scheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showBtPickerDialog) {
        AlertDialog(
            onDismissRequest = { showBtPickerDialog = false },
            containerColor = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "Bluetooth favorito",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (pairedBtDevices.isEmpty()) {
                        Text(
                            text = "No encontramos dispositivos Bluetooth emparejados. Empareja tu intercomunicador o audífonos en Ajustes de Bluetooth de Android.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Se mostrará en la cápsula de música de Grabando cuando no haya audio Bluetooth conectado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                        pairedBtDevices.forEach { dev ->
                            val selected = favoriteBt?.name == dev.name && favoriteBt?.address == dev.address
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) scheme.primaryContainer else scheme.surfaceContainer,
                                onClick = {
                                    BluetoothAudioHelper.setFavoriteDevice(context, dev)
                                    favoriteBt = dev
                                    showBtPickerDialog = false
                                    onShowStatus("Bluetooth favorito: ${dev.name}")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bluetooth,
                                        contentDescription = null,
                                        tint = if (selected) scheme.onPrimaryContainer else scheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = dev.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Seleccionado",
                                            tint = scheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (pairedBtDevices.isEmpty()) {
                    TextButton(
                        onClick = {
                            showBtPickerDialog = false
                            BluetoothAudioHelper.openSystemAudioOutputPicker(context)
                        }
                    ) {
                        Text("Abrir Bluetooth", color = scheme.primary, fontWeight = FontWeight.Bold)
                    }
                } else if (favoriteBt != null) {
                    TextButton(
                        onClick = {
                            BluetoothAudioHelper.setFavoriteDevice(context, null)
                            favoriteBt = null
                            showBtPickerDialog = false
                        }
                    ) {
                        Text("Quitar favorito", color = scheme.primary)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showBtPickerDialog = false }) {
                    Text("Cerrar", color = scheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showSongListenerDialog) {
        AlertDialog(
            onDismissRequest = { showSongListenerDialog = false },
            containerColor = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            icon = {
                NxIconBadge(
                    icon = Icons.Rounded.MusicNote,
                    tint = scheme.onPrimaryContainer,
                    backgroundColor = scheme.primaryContainer,
                    size = 48.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    text = "Nombre de canción en Grabando",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface
                )
            },
            text = {
                Text(
                    text = "${MediaPlaybackController.NOTIFICATION_LISTENER_EXPLANATION}. Todo ocurre de forma estrictamente local en tu dispositivo; nada sale de tu teléfono. Sin este permiso los controles Anterior, Play/Pausa y Siguiente siguen funcionando normalmente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSongListenerDialog = false
                        MediaPlaybackController.openNotificationListenerSettings(context)
                    }
                ) {
                    Text(
                        text = if (songListenerEnabled) "Gestionar en Ajustes" else "Activar en Ajustes",
                        color = scheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSongListenerDialog = false }) {
                    Text("Ahora no", color = scheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun SegmentedSettingsRow(
    title: String,
    subtitle: String?,
    index: Int,
    count: Int,
    leadingIcon: ImageVector,
    leadingTint: Color,
    leadingBg: Color,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    trailingTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trailingBadgeDot: Boolean = false,
    showChevron: Boolean = true,
    enabled: Boolean = true,
    subtitleMaxLines: Int = 1,
    testTag: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val shape = nxSegmentedItemShape(index = index, count = count)
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 66.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NxIconBadge(
                icon = leadingIcon,
                tint = leadingTint,
                backgroundColor = leadingBg,
                size = 42.dp,
                iconSize = 21.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = subtitleMaxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!trailingText.isNullOrBlank()) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = trailingTint,
                    maxLines = 1
                )
            }
            if (trailingBadgeDot) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(scheme.primary)
                )
            }
            if (trailingContent != null) {
                Spacer(Modifier.width(10.dp))
                trailingContent()
            }
            if (showChevron) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    val baseMod = modifier
        .fillMaxWidth()
        .alpha(if (enabled) 1f else 0.55f)
        .let { if (testTag != null) it.testTag(testTag) else it }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            color = scheme.surfaceContainer,
            modifier = baseMod,
            content = content
        )
    } else {
        Surface(
            shape = shape,
            color = scheme.surfaceContainer,
            modifier = baseMod,
            content = content
        )
    }
}

/** Miniatura esquemática tonal para distinguir visualmente cada diseño de Inicio. */
@Composable
private fun HomeLayoutMiniPreview(
    style: HomeLayoutStyle,
    selected: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val frameBg = if (selected) scheme.primaryContainer.copy(alpha = 0.45f) else scheme.surfaceContainerHighest
    val blockPrimary = if (selected) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.55f)
    val blockSoft = if (selected) scheme.primary.copy(alpha = 0.28f) else scheme.onSurfaceVariant.copy(alpha = 0.22f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = frameBg,
        modifier = Modifier.size(width = 48.dp, height = 58.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            when (style) {
                HomeLayoutStyle.DESTACADA -> {
                    // Big hero photo card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(21.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(blockPrimary)
                    )
                    // 2 pill quick actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(blockSoft)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(blockPrimary)
                        )
                    }
                    // 2 metric tiles
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(5.dp))
                                .background(blockSoft)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(5.dp))
                                .background(blockSoft)
                        )
                    }
                }

                HomeLayoutStyle.COMPACTA -> {
                    // Compact horizontal strip
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(blockSoft)
                    )
                    // 2 pill quick actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(blockSoft)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(blockPrimary)
                        )
                    }
                    // Alert strip
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(blockSoft)
                    )
                    // 2 metric tiles
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(5.dp))
                                .background(blockSoft)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(5.dp))
                                .background(blockSoft)
                        )
                    }
                }

                HomeLayoutStyle.CLASICA -> {
                    // Classic hero photo
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(blockPrimary)
                    )
                    // Uniform 2x2 grid
                    repeat(2) {
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(blockSoft)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(blockSoft)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Tarjeta tonal M3 Expressive sin bordes para cada release en Registro de cambios. */
@Composable
private fun ChangelogReleaseCard(
    entry: ReleaseEntry,
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current
    val versionCmp = ReleaseNotesStore.compareVersions(entry.version, BuildConfig.VERSION_NAME)
    val dateLabel = ReleaseNotesStore.formatReleaseDateEs(entry.publishedAt)
    val isLongBody = entry.body.length > 220 || entry.body.count { it == '\n' } >= 4

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = scheme.surfaceContainer,
        onClick = if (isLongBody) onToggleExpand else ({}),
        enabled = isLongBody,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "v${entry.version}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = scheme.onSurface
                        )
                        when {
                            versionCmp > 0 -> StatusPill(
                                label = "Nueva",
                                tint = scheme.onPrimaryContainer,
                                backgroundColor = scheme.primaryContainer
                            )
                            versionCmp == 0 -> StatusPill(
                                label = "Instalada",
                                tint = semantic.onSuccessContainer,
                                backgroundColor = semantic.successContainer
                            )
                        }
                        if (entry.isPrerelease) {
                            StatusPill(
                                label = "Pre-release",
                                tint = scheme.onSecondaryContainer,
                                backgroundColor = scheme.secondaryContainer
                            )
                        }
                    }
                    if (entry.title.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (dateLabel.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                if (isLongBody) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Contraer" else "Ver más",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (entry.body.isNotBlank()) {
                NxMarkdownText(
                    markdown = entry.body,
                    maxBlocks = if (!isLongBody || expanded) Int.MAX_VALUE else 3
                )
                if (isLongBody && !expanded) {
                    Text(
                        text = "Toca para ver todos los cambios",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary
                    )
                }
            }
        }
    }
}

/** Fecha local corta del folio de diagnóstico (el servidor responde en UTC). */
private fun formatDiagnosticReceiptDate(receivedAt: String): String? = runCatching {
    val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }
    val date = parser.parse(receivedAt.take(19)) ?: return null
    SimpleDateFormat("d MMM, HH:mm", Locale("es", "MX")).format(date)
}.getOrNull()
