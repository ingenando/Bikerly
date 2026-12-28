package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Switch
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.activity.compose.BackHandler
import com.example.logging.AppLog
import com.example.logging.DiagnosticCodeStore
import com.example.logging.DiagnosticUpload
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Job
import androidx.compose.ui.platform.LocalContext
import com.example.BuildConfig
import com.example.backup.DriveBackup
import com.example.update.UpdateInfo
import com.example.update.UpdateManager
import com.example.update.DownloadProgress
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.domain.Formatters
import com.example.ui.components.ExampleBadge
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.components.NxCard
import com.example.ui.components.NxSettingsSection
import com.example.ui.components.GroupedRow
import com.example.ui.components.NxConfirmDialog
import com.example.ui.state.BikerlyUiState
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
import com.example.ui.theme.parseHexColor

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
        intent: android.content.Intent,
        actionLabel: String,
        manualRoute: String
    ): Boolean {
        val prepared = intent.apply {
            if (context !is Activity) addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(prepared) }
            .onSuccess {
                val message = "Intenté abrir $actionLabel. Si sigues en esta pantalla, Android o tu marca lo bloqueó. Ruta manual: $manualRoute"
                systemSettingsFeedback = message
                onShowStatus(message)
                AppLog.log(
                    "ajustes_sistema",
                    "apertura solicitada accion=$actionLabel sdk=${android.os.Build.VERSION.SDK_INT} fabricante=${android.os.Build.MANUFACTURER}"
                )
            }
            .onFailure { error ->
                val message = "No se pudo abrir $actionLabel en este teléfono. Hazlo manual: $manualRoute"
                systemSettingsFeedback = message
                onShowStatus(message)
                AppLog.warn(
                    "ajustes_sistema",
                    "apertura falló accion=$actionLabel tipo=${error.javaClass.simpleName} sdk=${android.os.Build.VERSION.SDK_INT} fabricante=${android.os.Build.MANUFACTURER}"
                )
            }
            .isSuccess
    }

    fun openAppDetailsSettings(actionLabel: String, manualRoute: String): Boolean =
        launchSystemSettings(
            android.content.Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:" + context.packageName)
            ),
            actionLabel,
            manualRoute
        )

    fun openBatterySettings() {
        val manualRoute = "Ajustes > Apps > Copiloto NX > Batería > Sin restricción"
        if (openAppDetailsSettings("la ficha de Copiloto NX", manualRoute)) return
        if (launchSystemSettings(
                android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                "la lista de optimización de batería",
                manualRoute
            )
        ) return
        launchSystemSettings(
            android.content.Intent(android.provider.Settings.ACTION_SETTINGS),
            "Ajustes del teléfono",
            manualRoute
        )
    }

    fun openBatteryOptimizationList() {
        val manualRoute = "Ajustes > Apps > Copiloto NX > Batería > Sin restricción"
        if (launchSystemSettings(
                android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                "la lista de optimización de batería",
                manualRoute
            )
        ) return
        launchSystemSettings(
            android.content.Intent(android.provider.Settings.ACTION_SETTINGS),
            "Ajustes del teléfono",
            manualRoute
        )
    }

    fun openGeneralSettings(manualRoute: String) {
        launchSystemSettings(
            android.content.Intent(android.provider.Settings.ACTION_SETTINGS),
            "Ajustes del teléfono",
            manualRoute
        )
    }

    fun openLocationSettings() {
        val manualRoute = "Ajustes > Apps > Copiloto NX > Permisos > Ubicación > Permitir siempre"
        if (openAppDetailsSettings("la ficha de Copiloto NX", manualRoute)) return
        if (launchSystemSettings(
                android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS),
                "los ajustes de ubicación",
                manualRoute
            )
        ) return
        launchSystemSettings(
            android.content.Intent(android.provider.Settings.ACTION_SETTINGS),
            "Ajustes del teléfono",
            manualRoute
        )
    }

    var updateStatus by remember { mutableStateOf<String?>(null) }
    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var showUpdates by rememberSaveable { mutableStateOf(false) }
    var showAppearance by rememberSaveable { mutableStateOf(false) }
    var detailedDiagnostics by remember { mutableStateOf(context.getSharedPreferences("copiloto_nx", android.content.Context.MODE_PRIVATE).getBoolean("diagnostic_detailed", false)) }
    var showDiagnosticUpload by remember { mutableStateOf(false) }
    var diagnosticCode by remember { mutableStateOf("") }
    var diagnosticRememberCode by remember { mutableStateOf(false) }
    var diagnosticDetailedSend by remember { mutableStateOf(false) }
    var diagnosticBusy by remember { mutableStateOf(false) }
    var diagnosticShareBusy by remember { mutableStateOf(false) }
    var diagnosticError by remember { mutableStateOf<String?>(null) }
    var diagnosticReceipt by remember { mutableStateOf<DiagnosticUpload.Receipt?>(null) }

    fun openDiagnosticUpload() {
        diagnosticCode = DiagnosticCodeStore.load(context).orEmpty()
        diagnosticRememberCode = DiagnosticCodeStore.hasStoredCode(context)
        diagnosticDetailedSend = detailedDiagnostics
        diagnosticError = null
        diagnosticReceipt = null
        showDiagnosticUpload = true
    }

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
        appendLine("- Android: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
        appendLine("- Teléfono: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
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
                val file = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    AppLog.exportShareFile(context)
                }
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context, "${context.packageName}.fileprovider", file
                )
                val email = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "message/rfc822"
                    putExtra(android.content.Intent.EXTRA_EMAIL, arrayOf(CLOUD_NX_SUPPORT_EMAIL))
                    putExtra(android.content.Intent.EXTRA_SUBJECT, subject)
                    putExtra(android.content.Intent.EXTRA_TEXT, body)
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    clipData = android.content.ClipData.newUri(
                        context.contentResolver,
                        "Diagnóstico Copiloto NX",
                        uri
                    )
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is Activity) addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(
                    android.content.Intent.createChooser(email, "Reportar error a Cloud NX").apply {
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                )
                AppLog.log("diagnostico", "reporte por correo abierto detallado=$detailedDiagnostics")
                onShowStatus("Revisa el correo y confirma el envío en tu app de correo.")
            }.onFailure { primaryError ->
                if (primaryError is kotlinx.coroutines.CancellationException) throw primaryError
                AppLog.warn("diagnostico", "correo con adjunto falló tipo=${primaryError.javaClass.simpleName}")
                val mailto = android.net.Uri.parse(
                    "mailto:$CLOUD_NX_SUPPORT_EMAIL?subject=${android.net.Uri.encode(subject)}&body=${android.net.Uri.encode(body)}"
                )
                runCatching {
                    val fallback = android.content.Intent(
                        android.content.Intent.ACTION_SENDTO,
                        mailto
                    ).apply {
                        if (context !is Activity) addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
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
                val file = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    AppLog.exportShareFile(context)
                }
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context, "${context.packageName}.fileprovider", file
                )
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_SUBJECT, "Diagnóstico Copiloto NX")
                    putExtra(
                        android.content.Intent.EXTRA_TEXT,
                        "Registro de diagnóstico de Copiloto NX adjunto. " +
                            if (detailedDiagnostics) "Incluye coordenadas porque activé el modo detallado."
                            else "Va sanitizado, sin coordenadas."
                    )
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    clipData = android.content.ClipData.newUri(
                        context.contentResolver,
                        "Diagnóstico Copiloto NX",
                        uri
                    )
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is Activity) addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(
                    android.content.Intent.createChooser(send, "Compartir diagnóstico").apply {
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                )
            }.onFailure {
                if (it is kotlinx.coroutines.CancellationException) throw it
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
        checkJob?.cancel(); checkJob = null; checkingUpdate = false
        updateError = false; updateStatus = "Búsqueda cancelada."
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
            showUpdates = true
            onOpenUpdatesConsumed()
            checkForUpdates()
        }
    }
    BackHandler(enabled = settingsPage != null && !showUpdates && !showAppearance && !showBatteryGuide) { settingsPage = null }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = rememberLoggedLazyListState("ajustes"),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 150.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(NxBlueSoft).padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(58.dp).clip(RoundedCornerShape(20.dp)).background(NxBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (settingsPage) {
                                "Apariencia" -> Icons.Rounded.Palette
                                "Actualizaciones" -> Icons.Rounded.SystemUpdate
                                "GPS y batería" -> Icons.Rounded.BatterySaver
                                "Diagnóstico" -> Icons.Rounded.Build
                                "Respaldo" -> Icons.Rounded.CloudDone
                                "Perfil y motos" -> Icons.Rounded.TwoWheeler
                                else -> Icons.Rounded.AutoAwesome
                            },
                            contentDescription = null,
                            tint = androidx.compose.ui.graphics.Color(0xFF0B1B33),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settingsPage ?: "Ajustes",
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary
                        )
                        Text(
                            text = if (settingsPage == null) "Tu moto, tus datos y tu GPS" else "Toca atrás para volver a Ajustes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            if (processingLabel != null || driveBusy || diagnosticBusy) {
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = NxSurfaceElevated, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(processingLabel ?: if (diagnosticBusy) "Enviando diagnóstico…" else "Trabajando en Drive…", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Esto es el avance real de la tarea; te avisamos en cuanto termine.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            if (settingsPage == null) {
                item {
                    NxSettingsSection {
                        GroupedRow(title = bike?.nickname ?: "Perfil y motos", subtitle = if (bike != null) "${bike.brand} ${bike.model}" else "Tu moto", leadingIcon = Icons.Rounded.TwoWheeler, leadingTint = NxMint, leadingBg = NxMintSoft, showChevron = true, onClick = { settingsPage = "Perfil y motos" })
                        GroupedRow(title = "Apariencia", subtitle = when (appearanceMode) { "dinamico" -> "Dinámico del fondo"; "blanco" -> "Blanco"; "sistema" -> "Sistema"; else -> "Negro OLED · Pixel azul" }, leadingIcon = Icons.Rounded.Palette, leadingTint = NxBlue, leadingBg = NxBlueSoft, showChevron = true, onClick = { settingsPage = "Apariencia" })
                        GroupedRow(title = "Respaldo", subtitle = if (driveState.connected) "Drive conectado" else "Archivo y Drive", leadingIcon = Icons.Rounded.CloudDone, leadingTint = NxMint, leadingBg = NxMintSoft, showChevron = true, onClick = { settingsPage = "Respaldo" })
                        GroupedRow(title = "Actualizaciones", subtitle = "Versión ${BuildConfig.VERSION_NAME}", leadingIcon = Icons.Rounded.SystemUpdate, leadingTint = NxCyan, leadingBg = NxCyanSoft, showChevron = true, onClick = { settingsPage = "Actualizaciones" })
                        GroupedRow(title = "GPS y batería", subtitle = "Que Android no mate tu viaje", leadingIcon = Icons.Rounded.BatterySaver, leadingTint = NxMint, leadingBg = NxMintSoft, showChevron = true, onClick = { settingsPage = "GPS y batería" })
                        GroupedRow(title = "Diagnóstico", subtitle = "Todo funciona bien", leadingIcon = Icons.Rounded.Build, leadingTint = NxMint, leadingBg = NxMintSoft, showChevron = true, onClick = { settingsPage = "Diagnóstico" })
                        GroupedRow(title = "Acerca de", subtitle = "Copiloto NX ${BuildConfig.VERSION_NAME}", leadingIcon = Icons.Rounded.Info, leadingTint = NxIndigo, leadingBg = NxIndigoSoft, showChevron = true, showDivider = false, onClick = { settingsPage = "Acerca de" })
                    }
                }
            } else {
                item {
                    Surface(shape = CircleShape, color = NxBlueSoft, onClick = { settingsPage = null }) {
                        Text("‹  Ajustes", modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), color = NxBlue, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (settingsPage == "Apariencia") item {
                NxSettingsSection {
                    GroupedRow(
                        title = "Apariencia",
                        subtitle = when (appearanceMode) {
                            "blanco" -> "Blanco"
                            "sistema" -> "Sistema"
                            "dinamico" -> "Dinámico del fondo"
                            else -> "Negro OLED"
                        },
                        leadingIcon = Icons.Rounded.AutoAwesome,
                        leadingTint = NxBlue,
                        leadingBg = NxBlueSoft,
                        showChevron = true,
                        showDivider = false,
                        onClick = { showAppearance = true },
                        testTag = "settings_appearance_row"
                    )
                }
            }

            // Main Sections
            if (settingsPage == "Perfil y motos") item {
                NxSettingsSection {
                    GroupedRow(
                        title = "Perfil y motos",
                        subtitle = if (bike != null) "${bike.nickname} · ${bike.brand} ${bike.model} · Tanque ${Formatters.liters(bike.tankCapacityLiters)}" else "Marca, modelo, color, placa y tanque",
                        leadingIcon = Icons.Rounded.TwoWheeler,
                        leadingTint = NxMint,
                        leadingBg = NxMintSoft,
                        showChevron = true,
                        onClick = onOpenBikeProfile,
                        testTag = "settings_profile_row"
                    )
                    GroupedRow(
                        title = "Bóveda de documentos",
                        subtitle = "Seguro, licencia y tarjeta",
                        leadingIcon = Icons.Rounded.FolderShared,
                        leadingTint = NxBlue,
                        leadingBg = NxBlueSoft,
                        trailingText = "${state.documents.size}",
                        showChevron = true,
                        onClick = onOpenDocumentVault,
                        testTag = "settings_vault_row"
                    )
                    GroupedRow(
                        title = "Resumen de gastos",
                        subtitle = "Este mes",
                        leadingIcon = Icons.Rounded.AccountBalanceWallet,
                        leadingTint = NxCyan,
                        leadingBg = NxCyanSoft,
                        trailingText = Formatters.currencyWhole(state.currentMonthExpenses.total),
                        showChevron = true,
                        showDivider = false,
                        onClick = onOpenExpenses,
                        testTag = "settings_expenses_row"
                    )
                }
            }

            if (settingsPage == "Respaldo") item {
                NxSettingsSection(
                    header = "Respaldo"
                ) {
                    GroupedRow(
                        title = "Guardar respaldo",
                        subtitle = "Archivo JSON",
                        leadingIcon = Icons.Rounded.CloudUpload,
                        leadingTint = NxBlue,
                        leadingBg = NxBlueSoft,
                        showChevron = true,
                        onClick = { exportLauncher.launch("copiloto-nx-respaldo.json") },
                        testTag = "settings_export_backup_row"
                    )
                    GroupedRow(
                        title = "Restaurar respaldo",
                        subtitle = "Desde Drive o tu teléfono",
                        leadingIcon = Icons.Rounded.FileDownload,
                        leadingTint = NxCyan,
                        leadingBg = NxCyanSoft,
                        showChevron = true,
                        showDivider = false,
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        testTag = "settings_import_backup_row"
                    )
                }
            }

            if (settingsPage == "Respaldo") item {
                NxSettingsSection(
                    ) {
                    GroupedRow(
                        title = if (driveState.connected) "Google Drive conectado" else "Conectar Google Drive",
                        subtitle = when {
                            driveBusy -> "Trabajando…"
                            driveState.connected -> driveState.email ?: "Carpeta privada de la app"
                            else -> "Respaldo privado"
                        },
                        leadingIcon = Icons.Rounded.CloudDone,
                        leadingTint = NxBlue,
                        leadingBg = NxBlueSoft,
                        showChevron = !driveState.connected,
                        onClick = { if (!driveState.connected) connectDrive() },
                        testTag = "settings_drive_connect_row"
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
                            subtitle = "Reemplaza datos locales",
                            leadingIcon = Icons.Rounded.FileDownload,
                            leadingTint = NxCyan,
                            leadingBg = NxCyanSoft,
                            showChevron = true,
                            onClick = { if (!driveBusy) confirmDriveRestore = true },
                            testTag = "settings_drive_restore_row"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(NxSurface).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Respaldo diario", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                if (driveState.connected) "Automático" else "Conecta Drive primero",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = autoDrive,
                            enabled = driveState.connected,
                            onCheckedChange = { enabled ->
                                autoDrive = enabled
                                DriveBackup.setAutoEnabled(context, enabled)
                                refreshDrive()
                            }
                        )
                    }
                    if (!driveState.lastStatus.isNullOrBlank()) {
                        Text(
                            driveState.lastStatus!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    if (driveState.connected) {
                        GroupedRow(
                            title = "Desconectar Drive",
                            subtitle = "Revoca el permiso",
                            leadingIcon = Icons.Rounded.Lock,
                            leadingTint = NxRed,
                            leadingBg = NxRedSoft,
                            trailingTint = NxRed,
                            showChevron = true,
                            showDivider = false,
                            onClick = { if (!driveBusy) confirmDriveDisconnect = true },
                            testTag = "settings_drive_disconnect_row"
                        )
                    }
                }
            }

            if (settingsPage == "Actualizaciones") item {
                NxSettingsSection(
                    ) {
                    GroupedRow(
                        title = "Actualizaciones",
                        subtitle = "Versión ${BuildConfig.VERSION_NAME}",
                        leadingIcon = Icons.Rounded.SystemUpdate,
                        leadingTint = NxCyan,
                        leadingBg = NxCyanSoft,
                        showChevron = true,
                        onClick = {
                            showUpdates = true
                            checkForUpdates()
                        },
                        testTag = "settings_check_update_row"
                    )
                }
            }


            if (settingsPage == "GPS y batería") item {
                NxSettingsSection(header = "Grabación confiable") {
                    GroupedRow(
                        title = "Batería sin restricción",
                        subtitle = "Guía según tu teléfono",
                        leadingIcon = Icons.Rounded.BatterySaver,
                        leadingTint = NxMint,
                        leadingBg = NxMintSoft,
                        showChevron = true,
                        onClick = { systemSettingsFeedback = null; showBatteryGuide = true },
                        testTag = "settings_battery_guide_row"
                    )
                    GroupedRow(
                        title = "Permisos de ubicación",
                        subtitle = "Permitir siempre ayuda en segundo plano",
                        leadingIcon = Icons.Rounded.LocationOn,
                        leadingTint = NxBlue,
                        leadingBg = NxBlueSoft,
                        showChevron = true,
                        showDivider = false,
                        onClick = { openLocationSettings() },
                        testTag = "settings_location_permission_row"
                    )
                }
            }

            if (settingsPage == "Diagnóstico") item {
                NxSettingsSection(header = "Soporte Cloud NX") {
                    GroupedRow(
                        title = "Reportar error por correo",
                        subtitle = when {
                            diagnosticShareBusy -> "Preparando reporte y adjunto…"
                            detailedDiagnostics -> "Abre tu correo hacia $CLOUD_NX_SUPPORT_EMAIL · adjunto detallado con coordenadas"
                            else -> "Abre tu correo hacia $CLOUD_NX_SUPPORT_EMAIL · adjunto sanitizado"
                        },
                        leadingIcon = Icons.Rounded.Email,
                        leadingTint = NxMint,
                        leadingBg = NxMintSoft,
                        showChevron = true,
                        onClick = { reportErrorByEmail() },
                        enabled = !diagnosticShareBusy,
                        testTag = "settings_report_error_email_row"
                    )
                    GroupedRow(
                        title = "Diagnóstico detallado",
                        subtitle = if (detailedDiagnostics) "Activado · el adjunto puede incluir coordenadas" else "Desactivado · adjunto sin coordenadas",
                        leadingIcon = Icons.Rounded.Info,
                        leadingTint = NxBlue,
                        leadingBg = NxBlueSoft,
                        trailingText = if (detailedDiagnostics) "Sí" else "No",
                        showChevron = true,
                        onClick = {
                            detailedDiagnostics = !detailedDiagnostics
                            context.getSharedPreferences("copiloto_nx", android.content.Context.MODE_PRIVATE)
                                .edit().putBoolean("diagnostic_detailed", detailedDiagnostics).apply()
                            onShowStatus(if (detailedDiagnostics) "Diagnóstico detallado activado solo para tus registros" else "Diagnóstico detallado desactivado")
                        },
                        enabled = !diagnosticShareBusy,
                        testTag = "settings_detailed_logs_row"
                    )
                    GroupedRow(
                        title = "Compartir registro",
                        subtitle = if (diagnosticShareBusy) "Preparando archivo…" else "Alternativa si no usas correo en este teléfono",
                        leadingIcon = Icons.Rounded.CloudUpload,
                        leadingTint = NxCyan,
                        leadingBg = NxCyanSoft,
                        showChevron = true,
                        onClick = { shareDiagnostic() },
                        enabled = !diagnosticShareBusy,
                        testTag = "settings_share_logs_row"
                    )
                    GroupedRow(
                        title = "Batería sin restricción",
                        subtitle = "Ayuda a que Android no mate el GPS",
                        leadingIcon = Icons.Rounded.BatterySaver,
                        leadingTint = NxMint,
                        leadingBg = NxMintSoft,
                        showChevron = true,
                        showDivider = false,
                        onClick = { systemSettingsFeedback = null; showBatteryGuide = true },
                        testTag = "settings_battery_row"
                    )
                }
            }

            if (settingsPage == "Acerca de") item {
                NxSettingsSection {
                    GroupedRow(
                        title = "Copiloto NX",
                        subtitle = "Versión ${BuildConfig.VERSION_NAME} · Creado por Nando con Muse",
                        leadingIcon = Icons.Rounded.Info,
                        leadingTint = NxIndigo,
                        leadingBg = NxIndigoSoft,
                        showDivider = false,
                        onClick = {},
                        testTag = "settings_about_row"
                    )
                }
            }

            if (settingsPage == "Acerca de") item {
                NxSettingsSection(
                    ) {
                    GroupedRow(
                        title = "Reiniciar aplicación",
                        subtitle = "Borra datos locales",
                        leadingIcon = Icons.Rounded.RestartAlt,
                        leadingTint = NxRed,
                        leadingBg = NxRedSoft,
                        trailingTint = NxRed,
                        showChevron = true,
                        showDivider = false,
                        onClick = { confirmResetAll = true },
                        testTag = "settings_reset_all_row"
                    )
                }
            }

            // Privacy badge footer
            item {
                NxCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = NxMint,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Datos en tu teléfono",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Sin cuenta. Tú eliges el respaldo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextTertiary
                            )
                        }
                    }
                }
            }
        }
    }


    if (showBatteryGuide) {
        BackHandler { showBatteryGuide = false }
        val manufacturer = android.os.Build.MANUFACTURER.orEmpty()
        val model = android.os.Build.MODEL.orEmpty()
        val powerManager = context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
        val unrestricted = powerManager.isIgnoringBatteryOptimizations(context.packageName)
        val brandSteps = when {
            manufacturer.contains("samsung", true) -> "En Samsung: Ajustes > Apps > Copiloto NX > Batería > Sin restricción. También revisa Ajustes > Cuidado del dispositivo > Batería > Límites de uso en segundo plano y quita Copiloto NX de apps en suspensión."
            manufacturer.contains("xiaomi", true) || manufacturer.contains("redmi", true) || manufacturer.contains("poco", true) -> "En Xiaomi/Redmi/POCO: Ajustes > Apps > Copiloto NX > Ahorro de batería > Sin restricciones. Activa también Inicio automático si tu modelo lo muestra."
            manufacturer.contains("oppo", true) || manufacturer.contains("realme", true) || manufacturer.contains("oneplus", true) -> "En OPPO/realme/OnePlus: Ajustes > Apps > Copiloto NX > Uso de batería > Permitir actividad en segundo plano / Sin restricción."
            manufacturer.contains("vivo", true) -> "En vivo: Ajustes > Batería > Consumo en segundo plano > Copiloto NX > Permitir consumo alto en segundo plano."
            manufacturer.contains("honor", true) || manufacturer.contains("huawei", true) -> "En Honor/Huawei: Ajustes > Apps > Copiloto NX > Batería > Inicio de aplicaciones: desactiva la gestión automática y permite inicio, inicio secundario y ejecución en segundo plano."
            manufacturer.contains("google", true) -> "En Pixel: Ajustes > Apps > Copiloto NX > Batería > Sin restricción."
            else -> "Ruta general: Ajustes > Apps > Copiloto NX > Batería > Sin restricción. Si tu marca tiene ahorro agresivo, busca también actividad en segundo plano e inicio automático."
        }
        AlertDialog(
            onDismissRequest = { showBatteryGuide = false },
            icon = { Icon(Icons.Rounded.BatterySaver, contentDescription = null, tint = NxMint) },
            title = { Text("Batería sin restricción") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (unrestricted) "Ya está sin restricción en este teléfono. El GPS tiene permiso para seguir grabando." else "Android todavía puede dormir Copiloto NX y cortar el GPS en segundo plano.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                    Text("Tu teléfono: $manufacturer $model · Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})", style = MaterialTheme.typography.labelLarge, color = NxBlue)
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
                        Text("Abrir lista de optimización de batería")
                    }
                    TextButton(onClick = {
                        openGeneralSettings("Ajustes > Apps > Copiloto NX > Batería > Sin restricción")
                    }) {
                        Text("Abrir Ajustes generales")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { openBatterySettings() }) {
                    Text(if (unrestricted) "Revisar ficha de la app" else "Abrir ficha de la app")
                }
            },
            dismissButton = { TextButton(onClick = { showBatteryGuide = false }) { Text("Entendido") } }
        )
    }


    if (confirmDownload && availableUpdate != null) {
        val info = availableUpdate!!
        AlertDialog(
            onDismissRequest = { confirmDownload = false },
            icon = { Icon(Icons.Rounded.Download, contentDescription = null, tint = NxBlue) },
            title = { Text("¿Descargar Copiloto NX ${info.version}?") },
            text = {
                Text(
                    "Son unos ${if (info.sizeBytes > 0) (info.sizeBytes / 1024 / 1024).coerceAtLeast(1) else 18} MB. Android mostrará el avance en Descargas y la barra de estado, seguirá si cambia tu red y podrás cancelarla. Al terminar te pediremos confirmar la instalación.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = { TextButton(onClick = { downloadAvailableUpdate() }) { Text("Descargar") } },
            dismissButton = { TextButton(onClick = { confirmDownload = false }) { Text("Ahora no") } }
        )
    }

    if (showUpdates) {
        BackHandler { if (checkingUpdate) cancelCheckForUpdates(); showUpdates = false }
        Dialog(
            onDismissRequest = { if (checkingUpdate) cancelCheckForUpdates(); showUpdates = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = com.example.ui.theme.OledBlack) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = NxBlueSoft,
                            onClick = { if (checkingUpdate) cancelCheckForUpdates(); showUpdates = false }
                        ) {
                            Text(
                                "‹  Ajustes",
                                style = MaterialTheme.typography.labelLarge,
                                color = NxBlue,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    val pulseTransition = rememberInfiniteTransition(label = "updatePulse")
                    val pulseScale by pulseTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = if (checkingUpdate || downloadingUpdate) 1.08f else 1f,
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
                        availableUpdate != null || downloadingUpdate -> NxBlue
                        else -> NxMint
                    }
                    val heroBg = when {
                        updateError -> NxRedSoft
                        downloadedUpdate != null -> NxMint
                        downloadedUpdate != null -> NxMintSoft
                        availableUpdate != null || downloadingUpdate -> NxBlueSoft
                        else -> NxMintSoft
                    }
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(heroBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            heroIcon,
                            contentDescription = null,
                            tint = heroTint,
                            modifier = Modifier.size(68.dp)
                        )
                    }

                    Spacer(Modifier.height(28.dp))
                    Text(
                        when {
                            checkingUpdate -> "Buscando actualizaciones"
                            downloadedUpdate != null -> "Descarga confirmada"
                            downloadingUpdate -> "Descargando actualización"
                            updateError -> "No se pudo comprobar"
                            availableUpdate != null -> "Actualización disponible"
                            else -> "Actualizaciones"
                        },
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        when {
                            checkingUpdate -> "Estamos revisando si hay una versión nueva de Copiloto NX."
                            downloadedUpdate != null -> "Copiloto NX ${downloadedUpdate.version} ya está en tu teléfono. Tú decides cuándo instalarla."
                            downloadingUpdate -> "Android muestra el avance en Descargas. Puedes salir de esta pantalla; si cambia tu red, la descarga sigue o se reintenta."
                            availableUpdate != null -> "Copiloto NX ${availableUpdate!!.version} está lista. Tú decides cuándo instalarla."
                            else -> updateStatus ?: "Revisa si hay una versión nueva de Copiloto NX."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(shape = CircleShape, color = NxBlueSoft) {
                        Text(
                            "Versión actual ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelLarge,
                            color = NxBlue,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    Spacer(Modifier.height(32.dp))
                    when {
                        checkingUpdate -> {
                            CircularProgressIndicator(
                                color = NxBlue,
                                modifier = Modifier.size(56.dp),
                                strokeWidth = 5.dp
                            )
                            Spacer(Modifier.height(16.dp))
                            Text("Buscando…", color = TextSecondary, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(14.dp))
                            Surface(shape = RoundedCornerShape(22.dp), color = NxBlueSoft, onClick = { cancelCheckForUpdates() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Cancelar búsqueda", color = NxBlue, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 22.dp, vertical = 15.dp), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        downloadingUpdate -> {
                            val progress = downloadProgress
                            val percent = progress?.percent
                            if (percent != null) {
                                LinearProgressIndicator(
                                    progress = { percent / 100f },
                                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                                    color = NxBlue,
                                    trackColor = NxBlueSoft
                                )
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    "$percent % descargado",
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                                    color = NxBlue,
                                    trackColor = NxBlueSoft
                                )
                                Spacer(Modifier.height(14.dp))
                                Text("Descargando…", color = TextPrimary, style = MaterialTheme.typography.headlineSmall)
                            }
                            if (progress != null && progress.totalBytes > 0) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "${progress.downloadedBytes / 1024 / 1024} MB de ${progress.totalBytes / 1024 / 1024} MB",
                                    color = TextTertiary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Spacer(Modifier.height(18.dp))
                            Surface(shape = RoundedCornerShape(22.dp), color = NxBlueSoft, onClick = { showUpdates = false }, modifier = Modifier.fillMaxWidth()) {
                                Text("Seguir en segundo plano", color = NxBlue, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 22.dp, vertical = 15.dp), style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(Modifier.height(10.dp))
                            Surface(shape = RoundedCornerShape(22.dp), color = NxRedSoft, onClick = { cancelDownloadUpdate() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Cancelar descarga", color = NxRed, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 22.dp, vertical = 15.dp), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        downloadedUpdate != null -> {
                            Surface(shape = RoundedCornerShape(22.dp), color = NxBlue, onClick = { installDownloadedUpdate() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Instalar ahora ${downloadedUpdate.version}", color = androidx.compose.ui.graphics.Color(0xFF0B1B33), textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 22.dp, vertical = 17.dp), style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(Modifier.height(12.dp))
                            Surface(shape = RoundedCornerShape(22.dp), color = NxBlueSoft, onClick = { showUpdates = false }, modifier = Modifier.fillMaxWidth()) {
                                Text("Instalar después", color = NxBlue, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 22.dp, vertical = 15.dp), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        availableUpdate != null -> {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = NxBlue,
                                onClick = { confirmDownload = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Descargar ${availableUpdate!!.version}",
                                    color = androidx.compose.ui.graphics.Color(0xFF0B1B33),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 17.dp),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = NxBlueSoft,
                                onClick = { checkForUpdates() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Buscar de nuevo",
                                    color = NxBlue,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 15.dp),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                        else -> {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = NxBlue,
                                onClick = { checkForUpdates() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (updateError) "Intentar de nuevo" else "Buscar actualizaciones",
                                    color = androidx.compose.ui.graphics.Color(0xFF0B1B33),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 17.dp),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))
                    Text(
                        "Copiloto NX también revisa una vez al día y te avisa solo si hay una versión nueva.",
                        color = TextTertiary,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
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

    if (showAppearance) {
        BackHandler { showAppearance = false }
        Dialog(onDismissRequest = { showAppearance = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(modifier = Modifier.fillMaxSize(), color = com.example.ui.theme.OledBlack) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = NxBlueSoft,
                        onClick = { showAppearance = false }
                    ) {
                        Text(
                            "‹  Ajustes",
                            style = MaterialTheme.typography.labelLarge,
                            color = NxBlue,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            text = "Apariencia",
                            style = MaterialTheme.typography.displayLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Elige cómo se ve Copiloto NX",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    NxSettingsSection {
                        listOf(
                            "oled" to ("Negro OLED" to "El de siempre, ideal de noche"),
                            "blanco" to ("Blanco" to "Claro para el día"),
                            "sistema" to ("Sistema" to "Sigue el tema del teléfono"),
                            "dinamico" to ("Dinámico" to "Color del fondo de pantalla")
                        ).forEachIndexed { index, (mode, labels) ->
                            GroupedRow(
                                title = labels.first,
                                subtitle = labels.second,
                                leadingIcon = Icons.Rounded.AutoAwesome,
                                leadingTint = NxBlue,
                                leadingBg = NxBlueSoft,
                                trailingText = if (appearanceMode == mode) "✓" else "",
                                showDivider = index < 3,
                                onClick = { onAppearanceChange(mode) },
                                testTag = "appearance_option_$mode"
                            )
                        }
                    }
                }
            }
        }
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
            shape = RoundedCornerShape(24.dp),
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = NxSurfaceSubtle,
                                unfocusedContainerColor = NxSurfaceSubtle,
                                focusedBorderColor = NxBlue,
                                unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                                cursorColor = NxBlue,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = NxBlue,
                                unfocusedLabelColor = TextSecondary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                                CircularProgressIndicator(
                                    color = NxBlue,
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 3.dp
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
