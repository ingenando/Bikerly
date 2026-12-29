package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.backup.DriveBackup
import com.example.domain.Formatters
import com.example.logging.AppLog
import com.example.logging.DiagnosticCodeStore
import com.example.logging.DiagnosticUpload
import com.example.ui.components.GroupCaption
import com.example.ui.components.GroupedRow
import com.example.ui.components.NxCard
import com.example.ui.components.NxConfirmDialog
import com.example.ui.components.NxGroupedCard
import com.example.ui.components.NxIconBadge
import com.example.ui.components.NxToggleCard
import com.example.ui.components.NxTopBar
import com.example.ui.components.NxWavyCircularProgressIndicator
import com.example.ui.components.NxWavyLinearProgressIndicator
import com.example.ui.components.PrimaryNxButton
import com.example.ui.components.SecondaryNxButton
import com.example.ui.components.StatusPill
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.GroupDivider
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxBlueSoft
import com.example.ui.theme.NxCyan
import com.example.ui.theme.NxCyanSoft
import com.example.ui.theme.NxIndigo
import com.example.ui.theme.NxIndigoSoft
import com.example.ui.theme.NxMint
import com.example.ui.theme.NxMintSoft
import com.example.ui.theme.NxRed
import com.example.ui.theme.NxRedSoft
import com.example.ui.theme.NxSurface
import com.example.ui.theme.NxSurfaceElevated
import com.example.ui.theme.NxSurfaceSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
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
    openUpdatesRequest: Boolean = false,
    onOpenUpdatesConsumed: () -> Unit = {}
) {
    @Suppress("UNUSED_EXPRESSION")
    onClearExampleData
    var confirmResetAll by remember { mutableStateOf(false) }
    var settingsPage by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) pendingImportUri = uri }

    val bike = state.bike
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var driveState by remember { mutableStateOf(DriveBackup.state(context)) }
    var autoDrive by remember { mutableStateOf(driveState.autoEnabled) }
    var driveBusy by remember { mutableStateOf(false) }
    var processingLabel by remember { mutableStateOf<String?>(null) }
    var systemSettingsFeedback by remember { mutableStateOf<String?>(null) }
    var confirmDriveRestore by remember { mutableStateOf(false) }
    var confirmDriveDisconnect by remember { mutableStateOf(false) }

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
                updateStatus = if (info == null) "Tu Copiloto NX está actualizado" else "Hay una versión nueva lista para ti"
                AppLog.log("actualizaciones", updateStatus.orEmpty())
            }.onFailure { e ->
                availableUpdate = null
                updateError = true
                updateStatus = e.message ?: "No se pudo buscar actualización"
                AppLog.warn("actualizaciones", "búsqueda falló tipo=${e.javaClass.simpleName}")
            }
        }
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

    BackHandler(enabled = settingsPage != null && !showBatteryGuide && !confirmDownload && !confirmResetAll) {
        if (settingsPage == "Actualizaciones" && checkingUpdate) cancelCheckForUpdates()
        settingsPage = null
    }

    val appearanceLabel = when (appearanceMode) {
        "dinamico" -> "Dinámico del fondo"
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
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (activePage == null) {
                    // Clean Lector NX header
                    item {
                        Column(modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)) {
                            Text(
                                text = "Ajustes",
                                style = MaterialTheme.typography.displaySmall,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tu moto, apariencia, respaldos y GPS.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary
                            )
                        }
                    }

                    if (processingLabel != null || driveBusy || diagnosticBusy) {
                        item {
                            NxCard(containerColor = NxSurfaceElevated) {
                                Text(
                                    text = processingLabel ?: if (diagnosticBusy) "Enviando diagnóstico…" else "Trabajando en Drive…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Esto es el avance real de la tarea; te avisamos en cuanto termine.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Spacer(Modifier.height(12.dp))
                                NxWavyLinearProgressIndicator(
                                    color = NxBlue,
                                    trackColor = NxBlueSoft
                                )
                            }
                        }
                    }

                    // Featured active motorcycle card
                    item {
                        Surface(
                            shape = RoundedCornerShape(30.dp),
                            color = NxSurface,
                            onClick = onOpenBikeProfile,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_profile_row")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!state.bikePhotoPath.isNullOrBlank() && File(state.bikePhotoPath).exists()) {
                                    AsyncImage(
                                        model = File(state.bikePhotoPath),
                                        contentDescription = "Foto de tu moto",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    NxIconBadge(
                                        icon = Icons.Rounded.TwoWheeler,
                                        tint = NxBlue,
                                        backgroundColor = NxBlueSoft,
                                        size = 56.dp,
                                        iconSize = 28.dp
                                    )
                                }
                                Spacer(Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bike?.nickname?.ifBlank { "Mi moto" } ?: "Perfil y motos",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (bike != null) {
                                            "${bike.brand} ${bike.model} · ${bike.displacementCc} cc · Tanque ${Formatters.liters(bike.tankCapacityLiters)}"
                                        } else {
                                            "Marca, modelo, foto, placa y tanque"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Abrir perfil de moto",
                                    tint = TextTertiary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // MI MOTO group
                    item {
                        Column {
                            GroupCaption("Mi moto")
                            NxGroupedCard {
                                GroupedRow(
                                    title = "Bóveda de documentos",
                                    subtitle = "Seguro, licencia y tarjeta de circulación",
                                    leadingIcon = Icons.Rounded.FolderShared,
                                    leadingTint = NxBlue,
                                    leadingBg = NxBlueSoft,
                                    trailingText = "${state.documents.size}",
                                    showChevron = true,
                                    standalone = false,
                                    onClick = onOpenDocumentVault,
                                    testTag = "settings_vault_row"
                                )
                                GroupedRow(
                                    title = "Resumen de gastos",
                                    subtitle = Formatters.fullMonthYear(
                                        state.currentMonthExpenses.year,
                                        state.currentMonthExpenses.monthZeroIndexed
                                    ),
                                    leadingIcon = Icons.Rounded.AccountBalanceWallet,
                                    leadingTint = NxBlue,
                                    leadingBg = NxBlueSoft,
                                    trailingText = Formatters.currencyWhole(state.currentMonthExpenses.total),
                                    showChevron = true,
                                    showDivider = false,
                                    standalone = false,
                                    onClick = onOpenExpenses,
                                    testTag = "settings_expenses_row"
                                )
                            }
                        }
                    }

                    // EXPERIENCIA Y DATOS group (Lector NX sibling sections)
                    item {
                        Column {
                            GroupCaption("Experiencia y datos")
                            NxGroupedCard {
                                GroupedRow(
                                    title = "Apariencia",
                                    subtitle = "$appearanceLabel · tema y colores",
                                    leadingIcon = Icons.Rounded.Palette,
                                    leadingTint = NxBlue,
                                    leadingBg = NxBlueSoft,
                                    showChevron = true,
                                    standalone = false,
                                    onClick = { settingsPage = "Apariencia" },
                                    testTag = "settings_appearance_row"
                                )
                                GroupedRow(
                                    title = "Respaldo y Drive",
                                    subtitle = if (driveState.connected) {
                                        "Drive conectado · ${driveState.email ?: "carpeta privada"}"
                                    } else {
                                        "Archivo JSON y Google Drive"
                                    },
                                    leadingIcon = Icons.Rounded.CloudDone,
                                    leadingTint = if (driveState.connected) NxMint else NxBlue,
                                    leadingBg = if (driveState.connected) NxMintSoft else NxBlueSoft,
                                    showChevron = true,
                                    standalone = false,
                                    onClick = { settingsPage = "Respaldo" }
                                )
                                GroupedRow(
                                    title = "GPS y batería",
                                    subtitle = if (batteryUnrestricted) {
                                        "Batería sin restricción activa"
                                    } else {
                                        "Evita que Android corte tu viaje GPS"
                                    },
                                    leadingIcon = Icons.Rounded.BatterySaver,
                                    leadingTint = if (batteryUnrestricted) NxMint else NxBlue,
                                    leadingBg = if (batteryUnrestricted) NxMintSoft else NxBlueSoft,
                                    showChevron = true,
                                    showDivider = false,
                                    standalone = false,
                                    onClick = { settingsPage = "GPS y batería" }
                                )
                            }
                        }
                    }

                    // SISTEMA Y SOPORTE group
                    item {
                        Column {
                            GroupCaption("Sistema y soporte")
                            NxGroupedCard {
                                GroupedRow(
                                    title = "Actualizaciones",
                                    subtitle = when {
                                        downloadedUpdate != null -> "Versión ${downloadedUpdate.version} lista para instalar"
                                        downloadingUpdate -> "Descargando actualización…"
                                        availableUpdate != null -> "Disponible versión ${availableUpdate!!.version}"
                                        else -> "Versión ${BuildConfig.VERSION_NAME}"
                                    },
                                    leadingIcon = Icons.Rounded.SystemUpdate,
                                    leadingTint = NxBlue,
                                    leadingBg = NxBlueSoft,
                                    showChevron = true,
                                    standalone = false,
                                    onClick = {
                                        settingsPage = "Actualizaciones"
                                        if (!checkingUpdate && !downloadingUpdate && downloadedUpdate == null) {
                                            checkForUpdates()
                                        }
                                    },
                                    testTag = "settings_check_update_row"
                                )
                                GroupedRow(
                                    title = "Diagnóstico",
                                    subtitle = "Reportar error por correo o compartir registro",
                                    leadingIcon = Icons.Rounded.Build,
                                    leadingTint = NxBlue,
                                    leadingBg = NxBlueSoft,
                                    showChevron = true,
                                    standalone = false,
                                    onClick = { settingsPage = "Diagnóstico" }
                                )
                                GroupedRow(
                                    title = "Acerca de",
                                    subtitle = "Copiloto NX ${BuildConfig.VERSION_NAME} · privacidad y reinicio",
                                    leadingIcon = Icons.Rounded.Info,
                                    leadingTint = NxBlue,
                                    leadingBg = NxBlueSoft,
                                    showChevron = true,
                                    showDivider = false,
                                    standalone = false,
                                    onClick = { settingsPage = "Acerca de" },
                                    testTag = "settings_about_row"
                                )
                            }
                        }
                    }

                    // Privacy footer card
                    item {
                        NxCard(contentPadding = PaddingValues(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                NxIconBadge(
                                    icon = Icons.Rounded.Lock,
                                    tint = NxMint,
                                    backgroundColor = NxMintSoft,
                                    size = 44.dp,
                                    iconSize = 21.dp
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Tus datos viven en tu teléfono",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Sin cuenta obligatoria. Tú decides si respaldas en archivo o en tu Google Drive.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Sub-screen TopHeading matching Lector NX
                    item {
                        NxTopBar(
                            title = activePage,
                            onBack = {
                                if (activePage == "Actualizaciones" && checkingUpdate) cancelCheckForUpdates()
                                settingsPage = null
                            }
                        )
                    }

                    if (processingLabel != null || driveBusy || diagnosticBusy) {
                        item {
                            NxCard(containerColor = NxSurfaceElevated) {
                                Text(
                                    text = processingLabel ?: if (diagnosticBusy) "Enviando diagnóstico…" else "Trabajando en Drive…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Esto es el avance real de la tarea; te avisamos en cuanto termine.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Spacer(Modifier.height(12.dp))
                                NxWavyLinearProgressIndicator(
                                    color = NxBlue,
                                    trackColor = NxBlueSoft
                                )
                            }
                        }
                    }

                    when (activePage) {
                        "Apariencia" -> {
                            item {
                                Text(
                                    text = "Elige cómo se ve Copiloto NX. En Negro OLED usamos fondo negro puro para ahorrar batería y evitar reflejos de noche.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                            item {
                                NxGroupedCard {
                                    val themeOptions = listOf(
                                        Triple("oled", Icons.Rounded.DarkMode, "Negro OLED" to "Negro puro y acento azul Pixel, ideal para pantallas OLED."),
                                        Triple("blanco", Icons.Rounded.LightMode, "Claro" to "Superficies claras de alto contraste para el día."),
                                        Triple("sistema", Icons.Rounded.SettingsBrightness, "Sistema" to "Sigue automáticamente el tema claro u oscuro de Android."),
                                        Triple("dinamico", Icons.Rounded.Wallpaper, "Material You" to "Acento del fondo de pantalla conservando negro OLED.")
                                    )
                                    themeOptions.forEachIndexed { index, (mode, icon, labels) ->
                                        val selected = appearanceMode == mode
                                        GroupedRow(
                                            title = labels.first,
                                            subtitle = labels.second,
                                            leadingIcon = icon,
                                            leadingTint = NxBlue,
                                            leadingBg = NxBlueSoft,
                                            showDivider = index < themeOptions.lastIndex,
                                            standalone = false,
                                            onClick = { onAppearanceChange(mode) },
                                            testTag = "appearance_option_$mode",
                                            trailingContent = if (selected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = "Seleccionado",
                                                        tint = NxBlue,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            } else null
                                        )
                                    }
                                }
                            }
                        }

                        "Respaldo" -> {
                            item {
                                Column {
                                    GroupCaption("Google Drive")
                                    NxGroupedCard {
                                        GroupedRow(
                                            title = if (driveState.connected) "Google Drive conectado" else "Conectar Google Drive",
                                            subtitle = when {
                                                driveBusy -> "Trabajando…"
                                                driveState.connected -> driveState.email ?: "Carpeta privada de la app"
                                                else -> "Guarda tu respaldo en tu carpeta privada"
                                            },
                                            leadingIcon = Icons.Rounded.CloudDone,
                                            leadingTint = if (driveState.connected) NxMint else NxBlue,
                                            leadingBg = if (driveState.connected) NxMintSoft else NxBlueSoft,
                                            showChevron = !driveState.connected,
                                            showDivider = driveState.connected,
                                            standalone = false,
                                            onClick = { if (!driveState.connected) connectDrive() },
                                            testTag = "settings_drive_connect_row",
                                            trailingContent = if (driveState.connected) {
                                                { StatusPill("Activo", NxMint, NxMintSoft) }
                                            } else null
                                        )
                                        if (driveState.connected) {
                                            GroupedRow(
                                                title = "Respaldar ahora",
                                                subtitle = if (driveState.lastBackupAt > 0) {
                                                    "Último: " + SimpleDateFormat("d MMM, HH:mm", Locale("es", "MX"))
                                                        .format(Date(driveState.lastBackupAt))
                                                } else "Todavía sin respaldo",
                                                leadingIcon = Icons.Rounded.CloudUpload,
                                                leadingTint = NxMint,
                                                leadingBg = NxMintSoft,
                                                showChevron = true,
                                                standalone = false,
                                                onClick = {
                                                    if (!driveBusy) {
                                                        driveBusy = true
                                                        processingLabel = "Respaldando en Drive…"
                                                        scope.launch {
                                                            runCatching {
                                                                DriveBackup.backupNow(context, onExportBackupJson())
                                                            }.onSuccess {
                                                                refreshDrive()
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
                                            GroupedRow(
                                                title = "Restaurar último respaldo",
                                                subtitle = "Reemplaza datos locales con tu copia de Drive",
                                                leadingIcon = Icons.Rounded.FileDownload,
                                                leadingTint = NxBlue,
                                                leadingBg = NxBlueSoft,
                                                showChevron = true,
                                                showDivider = false,
                                                standalone = false,
                                                onClick = { if (!driveBusy) confirmDriveRestore = true },
                                                testTag = "settings_drive_restore_row"
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                NxToggleCard(
                                    title = "Respaldo diario automático",
                                    subtitle = if (driveState.connected) {
                                        "Se guarda en segundo plano en tu Drive privado"
                                    } else {
                                        "Conecta Google Drive primero para activarlo"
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
                                        color = TextTertiary,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                }
                            }
                            item {
                                Column {
                                    GroupCaption("Archivo local")
                                    NxGroupedCard {
                                        GroupedRow(
                                            title = "Guardar respaldo en archivo",
                                            subtitle = "Exporta un archivo JSON a tu teléfono",
                                            leadingIcon = Icons.Rounded.CloudUpload,
                                            leadingTint = NxBlue,
                                            leadingBg = NxBlueSoft,
                                            showChevron = true,
                                            standalone = false,
                                            onClick = { exportLauncher.launch("copiloto-nx-respaldo.json") },
                                            testTag = "settings_export_backup_row"
                                        )
                                        GroupedRow(
                                            title = "Restaurar desde archivo",
                                            subtitle = "Importa un respaldo JSON guardado antes",
                                            leadingIcon = Icons.Rounded.FileDownload,
                                            leadingTint = NxBlue,
                                            leadingBg = NxBlueSoft,
                                            showChevron = true,
                                            showDivider = false,
                                            standalone = false,
                                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                            testTag = "settings_import_backup_row"
                                        )
                                    }
                                }
                            }
                            if (driveState.connected) {
                                item {
                                    NxGroupedCard {
                                        GroupedRow(
                                            title = "Desconectar Google Drive",
                                            subtitle = "Apaga el respaldo diario y revoca el permiso",
                                            leadingIcon = Icons.Rounded.Lock,
                                            leadingTint = NxRed,
                                            leadingBg = NxRedSoft,
                                            showChevron = true,
                                            showDivider = false,
                                            standalone = false,
                                            onClick = { if (!driveBusy) confirmDriveDisconnect = true },
                                            testTag = "settings_drive_disconnect_row"
                                        )
                                    }
                                }
                            }
                        }

                        "GPS y batería" -> {
                            item {
                                NxCard {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        NxIconBadge(
                                            icon = if (batteryUnrestricted) Icons.Rounded.CheckCircle else Icons.Rounded.BatterySaver,
                                            tint = if (batteryUnrestricted) NxMint else NxCyan,
                                            backgroundColor = if (batteryUnrestricted) NxMintSoft else NxCyanSoft,
                                            size = 48.dp,
                                            iconSize = 24.dp
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (batteryUnrestricted) "Batería sin restricción" else "Android puede pausar el GPS",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = if (batteryUnrestricted) {
                                                    "Tu teléfono permite que Copiloto NX grabe viajes en segundo plano."
                                                } else {
                                                    "Configura la batería sin restricción y la ubicación en Permitir siempre."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                Column {
                                    GroupCaption("Grabación confiable")
                                    NxGroupedCard {
                                        GroupedRow(
                                            title = "Batería sin restricción",
                                            subtitle = "Guía paso a paso para $manufacturer $model",
                                            leadingIcon = Icons.Rounded.BatterySaver,
                                            leadingTint = NxMint,
                                            leadingBg = NxMintSoft,
                                            showChevron = true,
                                            standalone = false,
                                            onClick = { systemSettingsFeedback = null; showBatteryGuide = true },
                                            testTag = "settings_battery_guide_row"
                                        )
                                        GroupedRow(
                                            title = "Permisos de ubicación",
                                            subtitle = "Permitir siempre ayuda con la pantalla apagada",
                                            leadingIcon = Icons.Rounded.LocationOn,
                                            leadingTint = NxBlue,
                                            leadingBg = NxBlueSoft,
                                            showChevron = true,
                                            standalone = false,
                                            onClick = { openLocationSettings() },
                                            testTag = "settings_location_permission_row"
                                        )
                                        GroupedRow(
                                            title = "Lista de optimización de batería",
                                            subtitle = "Alternativa directa del sistema",
                                            leadingIcon = Icons.Rounded.Tune,
                                            leadingTint = NxBlue,
                                            leadingBg = NxBlueSoft,
                                            showChevron = true,
                                            standalone = false,
                                            onClick = { openBatteryOptimizationList() }
                                        )
                                        GroupedRow(
                                            title = "Ajustes generales del teléfono",
                                            subtitle = "Por si tu marca bloquea el acceso directo",
                                            leadingIcon = Icons.Rounded.Settings,
                                            leadingTint = NxBlue,
                                            leadingBg = NxBlueSoft,
                                            showChevron = true,
                                            showDivider = false,
                                            standalone = false,
                                            onClick = { openGeneralSettings("Ajustes > Apps > Copiloto NX > Batería > Sin restricción") }
                                        )
                                    }
                                }
                            }
                            if (!systemSettingsFeedback.isNullOrBlank()) {
                                item {
                                    NxCard(containerColor = NxBlueSoft) {
                                        Text(
                                            text = systemSettingsFeedback.orEmpty(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary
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
                                    updateError -> NxRed
                                    downloadedUpdate != null -> NxMint
                                    availableUpdate != null || downloadingUpdate || checkingUpdate -> NxBlue
                                    else -> NxMint
                                }
                                val heroBg = when {
                                    updateError -> NxRedSoft
                                    downloadedUpdate != null -> NxMintSoft
                                    availableUpdate != null || downloadingUpdate || checkingUpdate -> NxBlueSoft
                                    else -> NxMintSoft
                                }
                                NxCard(contentPadding = PaddingValues(horizontal = 22.dp, vertical = 28.dp)) {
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
                                                else -> "Todo actualizado"
                                            },
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = TextPrimary,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = when {
                                                checkingUpdate -> "Revisando si hay una versión nueva de Copiloto NX."
                                                downloadedUpdate != null -> "Copiloto NX ${downloadedUpdate.version} ya está en tu teléfono. Tú decides cuándo instalarla."
                                                downloadingUpdate -> "Android muestra el avance en Descargas. Puedes salir de esta pantalla; si cambia tu red, la descarga sigue o se reintenta."
                                                availableUpdate != null -> "Copiloto NX ${availableUpdate!!.version} está lista. Tú decides cuándo instalarla."
                                                else -> updateStatus ?: "Revisa si hay una versión nueva de Copiloto NX."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        StatusPill(
                                            label = "Versión actual ${BuildConfig.VERSION_NAME}",
                                            tint = NxBlue,
                                            backgroundColor = NxBlueSoft
                                        )
                                        Spacer(Modifier.height(24.dp))
                                        when {
                                            checkingUpdate -> {
                                                NxWavyCircularProgressIndicator(
                                                    size = 62.dp,
                                                    strokeWidth = 5.dp,
                                                    amplitude = 3.2.dp,
                                                    color = NxBlue,
                                                    ambientGlow = true
                                                )
                                                Spacer(Modifier.height(18.dp))
                                                SecondaryNxButton(
                                                    text = "Cancelar búsqueda",
                                                    tint = NxBlue,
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
                                                        color = NxBlue,
                                                        trackColor = NxBlueSoft
                                                    )
                                                    Spacer(Modifier.height(12.dp))
                                                    Text(
                                                        text = "$percent % descargado",
                                                        color = TextPrimary,
                                                        style = MaterialTheme.typography.titleLarge
                                                    )
                                                } else {
                                                    NxWavyLinearProgressIndicator(
                                                        strokeWidth = 5.dp,
                                                        amplitude = 3.2.dp,
                                                        color = NxBlue,
                                                        trackColor = NxBlueSoft
                                                    )
                                                    Spacer(Modifier.height(12.dp))
                                                    Text(
                                                        text = "Descargando…",
                                                        color = TextPrimary,
                                                        style = MaterialTheme.typography.titleLarge
                                                    )
                                                }
                                                if (progress != null && progress.totalBytes > 0) {
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        text = "${progress.downloadedBytes / 1024 / 1024} MB de ${progress.totalBytes / 1024 / 1024} MB",
                                                        color = TextTertiary,
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                }
                                                Spacer(Modifier.height(18.dp))
                                                SecondaryNxButton(
                                                    text = "Seguir en segundo plano",
                                                    tint = NxBlue,
                                                    onClick = { settingsPage = null }
                                                )
                                                Spacer(Modifier.height(10.dp))
                                                SecondaryNxButton(
                                                    text = "Cancelar descarga",
                                                    tint = NxRed,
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
                                                    tint = TextSecondary,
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
                                                    tint = NxBlue,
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
                                Text(
                                    text = "Copiloto NX revisa una vez al día y te avisa solo si hay una versión nueva.",
                                    color = TextTertiary,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                                )
                            }
                        }

                        "Diagnóstico" -> {
                            item {
                                Column {
                                    GroupCaption("Soporte Cloud NX")
                                    NxGroupedCard {
                                        GroupedRow(
                                            title = "Reportar error por correo",
                                            subtitle = when {
                                                diagnosticShareBusy -> "Preparando reporte y adjunto…"
                                                detailedDiagnostics -> "Abre tu correo hacia $CLOUD_NX_SUPPORT_EMAIL · adjunto detallado con coordenadas"
                                                else -> "Abre tu correo hacia $CLOUD_NX_SUPPORT_EMAIL · adjunto sanitizado"
                                            },
                                            leadingIcon = Icons.Rounded.Email,
                                            leadingTint = NxBlue,
                                            leadingBg = NxBlueSoft,
                                            showChevron = true,
                                            standalone = false,
                                            onClick = { reportErrorByEmail() },
                                            enabled = !diagnosticShareBusy,
                                            testTag = "settings_report_error_email_row"
                                        )
                                        GroupedRow(
                                            title = "Compartir registro",
                                            subtitle = if (diagnosticShareBusy) "Preparando archivo…" else "Alternativa si no usas correo en este teléfono",
                                            leadingIcon = Icons.Rounded.Share,
                                            leadingTint = NxBlue,
                                            leadingBg = NxBlueSoft,
                                            showChevron = true,
                                            standalone = false,
                                            onClick = { shareDiagnostic() },
                                            enabled = !diagnosticShareBusy,
                                            testTag = "settings_share_logs_row"
                                        )
                                        GroupedRow(
                                            title = "Batería sin restricción",
                                            subtitle = "Guía para evitar cortes del GPS",
                                            leadingIcon = Icons.Rounded.BatterySaver,
                                            leadingTint = NxMint,
                                            leadingBg = NxMintSoft,
                                            showChevron = true,
                                            showDivider = false,
                                            standalone = false,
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
                                        "Activado · el adjunto puede incluir coordenadas GPS"
                                    } else {
                                        "Desactivado · adjunto sanitizado sin coordenadas"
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
                                NxGroupedCard {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 20.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        NxIconBadge(
                                            icon = Icons.Rounded.TwoWheeler,
                                            tint = NxBlue,
                                            backgroundColor = NxBlueSoft,
                                            size = 54.dp,
                                            iconSize = 28.dp
                                        )
                                        Spacer(Modifier.width(16.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Copiloto NX",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = TextPrimary
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "Versión ${BuildConfig.VERSION_NAME} · Compilación ${BuildConfig.VERSION_CODE}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextSecondary
                                            )
                                            Text(
                                                text = "Creado por Nando con Muse",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextTertiary
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 18.dp),
                                        thickness = 0.5.dp,
                                        color = GroupDivider
                                    )
                                    GroupedRow(
                                        title = "Privacidad",
                                        subtitle = "Tus viajes, gasolina y documentos se guardan solo en tu teléfono. Nada se sube sin tu permiso.",
                                        leadingIcon = Icons.Rounded.PrivacyTip,
                                        leadingTint = NxMint,
                                        leadingBg = NxMintSoft,
                                        showDivider = false,
                                        standalone = false
                                    )
                                }
                            }
                            item {
                                Column {
                                    GroupCaption("Datos locales")
                                    NxGroupedCard {
                                        GroupedRow(
                                            title = "Reiniciar aplicación",
                                            subtitle = "Borra permanentemente todos los datos guardados en este teléfono",
                                            leadingIcon = Icons.Rounded.RestartAlt,
                                            leadingTint = NxRed,
                                            leadingBg = NxRedSoft,
                                            showChevron = true,
                                            showDivider = false,
                                            standalone = false,
                                            onClick = { confirmResetAll = true },
                                            testTag = "settings_reset_all_row"
                                        )
                                    }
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
            containerColor = NxSurfaceElevated,
            shape = RoundedCornerShape(28.dp),
            icon = {
                NxIconBadge(
                    icon = Icons.Rounded.BatterySaver,
                    tint = NxMint,
                    backgroundColor = NxMintSoft,
                    size = 48.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    "Batería sin restricción",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (batteryUnrestricted) "Ya está sin restricción en este teléfono. El GPS tiene permiso para seguir grabando."
                        else "Android todavía puede dormir Copiloto NX y cortar el GPS en segundo plano.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                    Text(
                        "Tu teléfono: $manufacturer $model · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                        style = MaterialTheme.typography.labelLarge,
                        color = NxBlue
                    )
                    Text(brandSteps, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text(
                        "Ruta manual: 1) Abre Ajustes del teléfono. 2) Entra a Apps y busca Copiloto NX. 3) Toca Batería. 4) Elige Sin restricción. Para ubicación: Permisos > Ubicación > Permitir siempre.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        "Algunas versiones de Android y marcas bloquean o esconden el botón directo. Si tocas y sigues aquí, no es tu culpa: usa una alternativa o la ruta manual.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    if (!systemSettingsFeedback.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = NxBlueSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = systemSettingsFeedback.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                    TextButton(onClick = { openBatteryOptimizationList() }) {
                        Text("Abrir lista de optimización de batería", color = NxBlue)
                    }
                    TextButton(onClick = {
                        openGeneralSettings("Ajustes > Apps > Copiloto NX > Batería > Sin restricción")
                    }) {
                        Text("Abrir Ajustes generales", color = NxBlue)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { openBatterySettings() }) {
                    Text(
                        if (batteryUnrestricted) "Revisar ficha de la app" else "Abrir ficha de la app",
                        color = NxBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatteryGuide = false }) {
                    Text("Entendido", color = TextSecondary)
                }
            }
        )
    }

    if (confirmDownload && availableUpdate != null) {
        val info = availableUpdate!!
        AlertDialog(
            onDismissRequest = { confirmDownload = false },
            containerColor = NxSurfaceElevated,
            shape = RoundedCornerShape(28.dp),
            icon = {
                NxIconBadge(
                    icon = Icons.Rounded.Download,
                    tint = NxBlue,
                    backgroundColor = NxBlueSoft,
                    size = 48.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    "¿Descargar Copiloto NX ${info.version}?",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    "Son unos ${if (info.sizeBytes > 0) (info.sizeBytes / 1024 / 1024).coerceAtLeast(1) else 18} MB. Android mostrará el avance en Descargas y la barra de estado, seguirá si cambia tu red y podrás cancelarla. Al terminar te pediremos confirmar la instalación.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { downloadAvailableUpdate() }) {
                    Text("Descargar", color = NxBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDownload = false }) {
                    Text("Ahora no", color = TextSecondary)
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
            containerColor = NxSurfaceElevated,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "Enviar diagnóstico",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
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
                            color = TextSecondary
                        )
                    } else {
                        Text(
                            text = "Se subirá el registro de la app (versión, Android, dispositivo y eventos) " +
                                "a un espacio privado de Cloud NX. Por defecto va sin coordenadas, placas, " +
                                "correos ni contraseñas, y se borra solo a los 14 días. Nada se envía hasta " +
                                "que toques Enviar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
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
                                color = TextPrimary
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
                                focusedContainerColor = NxSurfaceSubtle,
                                unfocusedContainerColor = NxSurfaceSubtle,
                                focusedBorderColor = NxBlue,
                                unfocusedBorderColor = Color.Transparent,
                                cursorColor = NxBlue,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = NxBlue,
                                unfocusedLabelColor = TextSecondary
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
                                color = TextPrimary
                            )
                        }
                        if (diagnosticBusy) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                NxWavyCircularProgressIndicator(
                                    size = 28.dp,
                                    strokeWidth = 3.dp,
                                    amplitude = 1.6.dp,
                                    waveCount = 8,
                                    color = NxBlue
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Enviando…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        diagnosticError?.let { error ->
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = NxRed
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
                            color = NxBlue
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
                            color = if (!diagnosticBusy && diagnosticCode.isNotBlank()) NxBlue else TextTertiary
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
                            color = TextSecondary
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
}

/** Fecha local corta del folio de diagnóstico (el servidor responde en UTC). */
private fun formatDiagnosticReceiptDate(receivedAt: String): String? = runCatching {
    val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }
    val date = parser.parse(receivedAt.take(19)) ?: return null
    SimpleDateFormat("d MMM, HH:mm", Locale("es", "MX")).format(date)
}.getOrNull()
