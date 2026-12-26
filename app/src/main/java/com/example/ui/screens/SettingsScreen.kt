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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassGroupedSection
import com.example.ui.components.GroupedRow
import com.example.ui.components.IosConfirmDialog
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosBlueSoft
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosCyanSoft
import com.example.ui.theme.IosIndigo
import com.example.ui.theme.IosIndigoSoft
import com.example.ui.theme.IosMint
import com.example.ui.theme.IosMintSoft
import com.example.ui.theme.IosRed
import com.example.ui.theme.IosRedSoft
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.parseHexColor

@Composable
fun SettingsScreen(
    state: BikerlyUiState,
    onOpenBikeProfile: () -> Unit,
    onOpenDocumentVault: () -> Unit,
    onOpenExpenses: () -> Unit,
    onLoadExampleData: () -> Unit,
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
    var confirmClearExamples by remember { mutableStateOf(false) }
    var confirmResetAll by remember { mutableStateOf(false) }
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
    var confirmDriveRestore by remember { mutableStateOf(false) }
    var confirmDriveDisconnect by remember { mutableStateOf(false) }
    fun refreshDrive() {
        driveState = DriveBackup.state(context)
        autoDrive = driveState.autoEnabled
    }
    fun driveError(e: Throwable): String = when (e) {
        is DriveBackup.AuthRequiredException -> "Conecta Google Drive para continuar"
        is DriveBackup.DriveException -> e.message ?: "Drive no respondió"
        else -> "No se pudo completar la acción en Drive"
    }
    val driveAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            driveBusy = false
            onShowStatus("Conexión con Drive cancelada")
            AppLog.log("drive", "autorización cancelada por el usuario")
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
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var showUpdates by remember { mutableStateOf(false) }
    var showAppearance by remember { mutableStateOf(false) }
    var updateError by remember { mutableStateOf(false) }
    var downloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf<DownloadProgress?>(null) }

    fun checkForUpdates() {
        if (checkingUpdate || downloadingUpdate) return
        checkingUpdate = true
        updateError = false
        updateStatus = "Buscando actualizaciones…"
        AppLog.init(context)
        AppLog.log("actualizaciones", "búsqueda iniciada desde Ajustes")
        scope.launch {
            val result = UpdateManager.check()
            checkingUpdate = false
            result.onSuccess { info ->
                availableUpdate = info
                updateStatus = if (info == null) {
                    "Tu Copiloto NX está actualizado"
                } else {
                    "Hay una versión nueva lista para ti"
                }
                AppLog.log("actualizaciones", updateStatus.orEmpty())
            }.onFailure { e ->
                availableUpdate = null
                updateError = true
                updateStatus = e.message ?: "No se pudo buscar actualización"
                AppLog.warn("actualizaciones", "búsqueda falló tipo=${e.javaClass.simpleName}")
            }
        }
    }

    fun downloadAvailableUpdate() {
        val info = availableUpdate ?: return
        if (downloadingUpdate) return
        downloadingUpdate = true
        updateError = false
        downloadProgress = DownloadProgress(0, 0L, info.sizeBytes)
        updateStatus = "Descargando Copiloto NX ${info.version}…"
        scope.launch {
            UpdateManager.downloadAndInstall(context, info) { progress ->
                downloadProgress = progress
            }.onSuccess {
                updateStatus = "Descarga lista. Android te pedirá confirmar la instalación."
            }.onFailure { e ->
                updateError = true
                updateStatus = e.message ?: "No se pudo descargar la actualización"
                AppLog.warn("actualizaciones", "descarga falló tipo=${e.javaClass.simpleName}")
            }
            downloadingUpdate = false
        }
    }

    LaunchedEffect(openUpdatesRequest) {
        if (openUpdatesRequest) {
            showUpdates = true
            onOpenUpdatesConsumed()
            checkForUpdates()
        }
    }
    val logExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri -> if (uri != null) AppLog.exportTo(context, uri) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        text = "Ajustes",
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Tu moto y tus datos",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            item {
                GlassGroupedSection {
                    GroupedRow(
                        title = "Apariencia",
                        subtitle = when (appearanceMode) {
                            "blanco" -> "Blanco"
                            "sistema" -> "Sistema"
                            else -> "Negro OLED"
                        },
                        leadingIcon = Icons.Rounded.AutoAwesome,
                        leadingTint = IosBlue,
                        leadingBg = IosBlueSoft,
                        showChevron = true,
                        showDivider = false,
                        onClick = { showAppearance = true },
                        testTag = "settings_appearance_row"
                    )
                }
            }

            // Main Sections
            item {
                GlassGroupedSection(header = "Gestión") {
                    GroupedRow(
                        title = "Perfil de la moto",
                        subtitle = if (bike != null) "${bike.nickname} · ${bike.brand} ${bike.model} · Tanque ${Formatters.liters(bike.tankCapacityLiters)}" else "Marca, modelo, color, placa y tanque",
                        leadingIcon = Icons.Rounded.TwoWheeler,
                        leadingTint = IosMint,
                        leadingBg = IosMintSoft,
                        showChevron = true,
                        onClick = onOpenBikeProfile,
                        testTag = "settings_profile_row"
                    )
                    GroupedRow(
                        title = "Bóveda de documentos",
                        subtitle = "Seguro, licencia y tarjeta",
                        leadingIcon = Icons.Rounded.FolderShared,
                        leadingTint = IosBlue,
                        leadingBg = IosBlueSoft,
                        trailingText = "${state.documents.size}",
                        showChevron = true,
                        onClick = onOpenDocumentVault,
                        testTag = "settings_vault_row"
                    )
                    GroupedRow(
                        title = "Resumen de gastos",
                        subtitle = "Este mes",
                        leadingIcon = Icons.Rounded.AccountBalanceWallet,
                        leadingTint = IosCyan,
                        leadingBg = IosCyanSoft,
                        trailingText = Formatters.currencyWhole(state.currentMonthExpenses.total),
                        showChevron = true,
                        showDivider = false,
                        onClick = onOpenExpenses,
                        testTag = "settings_expenses_row"
                    )
                }
            }

            // Data & Privacy (solo si quedan ejemplos por borrar)
            if (state.hasExampleData) item {
                GlassGroupedSection(
                    header = "Datos y privacidad"
                ) {
                    if (state.hasExampleData) {
                        GroupedRow(
                            title = "Borrar datos de ejemplo",
                            subtitle = "Solo ejemplos",
                            leadingIcon = Icons.Rounded.DeleteSweep,
                            leadingTint = IosCyan,
                            leadingBg = IosCyanSoft,
                            showChevron = true,
                            onClick = { confirmClearExamples = true },
                            testTag = "settings_clear_examples_row"
                        )
                    }
                }
            }

            item {
                GlassGroupedSection(
                    header = "Respaldo"
                ) {
                    GroupedRow(
                        title = "Guardar respaldo",
                        subtitle = "Archivo JSON",
                        leadingIcon = Icons.Rounded.CloudUpload,
                        leadingTint = IosBlue,
                        leadingBg = IosBlueSoft,
                        showChevron = true,
                        onClick = { exportLauncher.launch("copiloto-nx-respaldo.json") },
                        testTag = "settings_export_backup_row"
                    )
                    GroupedRow(
                        title = "Restaurar respaldo",
                        subtitle = "Desde Drive o tu teléfono",
                        leadingIcon = Icons.Rounded.FileDownload,
                        leadingTint = IosCyan,
                        leadingBg = IosCyanSoft,
                        showChevron = true,
                        showDivider = false,
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        testTag = "settings_import_backup_row"
                    )
                }
            }

            item {
                GlassGroupedSection(
                    header = "Google Drive"
                ) {
                    GroupedRow(
                        title = if (driveState.connected) "Google Drive conectado" else "Conectar Google Drive",
                        subtitle = when {
                            driveBusy -> "Trabajando…"
                            driveState.connected -> driveState.email ?: "Carpeta privada de la app"
                            else -> "Respaldo privado"
                        },
                        leadingIcon = Icons.Rounded.CloudDone,
                        leadingTint = IosBlue,
                        leadingBg = IosBlueSoft,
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
                            leadingTint = IosMint,
                            leadingBg = IosMintSoft,
                            showChevron = true,
                            onClick = {
                                if (!driveBusy) {
                                    driveBusy = true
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
                                    }
                                }
                            },
                            testTag = "settings_drive_backup_now_row"
                        )
                        GroupedRow(
                            title = "Restaurar último respaldo",
                            subtitle = "Reemplaza datos locales",
                            leadingIcon = Icons.Rounded.FileDownload,
                            leadingTint = IosCyan,
                            leadingBg = IosCyanSoft,
                            showChevron = true,
                            onClick = { if (!driveBusy) confirmDriveRestore = true },
                            testTag = "settings_drive_restore_row"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(androidx.compose.ui.graphics.Color(0xFF14181F)).padding(horizontal = 16.dp, vertical = 12.dp),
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
                            leadingTint = IosRed,
                            leadingBg = IosRedSoft,
                            trailingTint = IosRed,
                            showChevron = true,
                            showDivider = false,
                            onClick = { if (!driveBusy) confirmDriveDisconnect = true },
                            testTag = "settings_drive_disconnect_row"
                        )
                    }
                }
            }

            item {
                GlassGroupedSection(
                    header = "Actualizaciones"
                ) {
                    GroupedRow(
                        title = "Actualizaciones",
                        subtitle = "Versión ${BuildConfig.VERSION_NAME}",
                        leadingIcon = Icons.Rounded.SystemUpdate,
                        leadingTint = IosCyan,
                        leadingBg = IosCyanSoft,
                        showChevron = true,
                        onClick = {
                            showUpdates = true
                            checkForUpdates()
                        },
                        testTag = "settings_check_update_row"
                    )
                }
            }

            item {
                GlassGroupedSection(header = "Diagnóstico") {
                    GroupedRow(
                        title = "Exportar registro",
                        subtitle = "Logs sin coordenadas ni datos personales",
                        leadingIcon = Icons.Rounded.Info,
                        leadingTint = IosCyan,
                        leadingBg = IosCyanSoft,
                        showChevron = true,
                        showDivider = false,
                        onClick = { logExportLauncher.launch("copiloto-nx-registro.txt") },
                        testTag = "settings_export_logs_row"
                    )
                }
            }

            item {
                GlassGroupedSection(header = "Acerca de") {
                    GroupedRow(
                        title = "Copiloto NX",
                        subtitle = "Versión ${BuildConfig.VERSION_NAME}",
                        leadingIcon = Icons.Rounded.Info,
                        leadingTint = IosIndigo,
                        leadingBg = IosIndigoSoft,
                        showDivider = false,
                        onClick = {},
                        testTag = "settings_about_row"
                    )
                }
            }

            item {
                GlassGroupedSection(
                    header = "Zona de peligro"
                ) {
                    GroupedRow(
                        title = "Reiniciar aplicación",
                        subtitle = "Borra datos locales",
                        leadingIcon = Icons.Rounded.RestartAlt,
                        leadingTint = IosRed,
                        leadingBg = IosRedSoft,
                        trailingTint = IosRed,
                        showChevron = true,
                        showDivider = false,
                        onClick = { confirmResetAll = true },
                        testTag = "settings_reset_all_row"
                    )
                }
            }

            // Privacy badge footer
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = IosMint,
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

    if (showUpdates) {
        BackHandler(enabled = !downloadingUpdate) { showUpdates = false }
        Dialog(
            onDismissRequest = { if (!downloadingUpdate) showUpdates = false },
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
                            color = IosBlueSoft,
                            onClick = { if (!downloadingUpdate) showUpdates = false }
                        ) {
                            Text(
                                "‹  Ajustes",
                                style = MaterialTheme.typography.labelLarge,
                                color = IosBlue,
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
                        downloadingUpdate -> Icons.Rounded.Download
                        availableUpdate != null -> Icons.Rounded.SystemUpdate
                        checkingUpdate -> Icons.Rounded.Refresh
                        else -> Icons.Rounded.CheckCircle
                    }
                    val heroTint = when {
                        updateError -> IosRed
                        availableUpdate != null || downloadingUpdate -> IosBlue
                        else -> IosMint
                    }
                    val heroBg = when {
                        updateError -> IosRedSoft
                        availableUpdate != null || downloadingUpdate -> IosBlueSoft
                        else -> IosMintSoft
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
                            downloadingUpdate -> "No cierres la app mientras termina la descarga."
                            availableUpdate != null -> "Copiloto NX ${availableUpdate!!.version} está lista. Tú decides cuándo instalarla."
                            else -> updateStatus ?: "Revisa si hay una versión nueva de Copiloto NX."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(shape = CircleShape, color = IosBlueSoft) {
                        Text(
                            "Versión actual ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelLarge,
                            color = IosBlue,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    Spacer(Modifier.height(32.dp))
                    when {
                        checkingUpdate -> {
                            CircularProgressIndicator(
                                color = IosBlue,
                                modifier = Modifier.size(56.dp),
                                strokeWidth = 5.dp
                            )
                            Spacer(Modifier.height(16.dp))
                            Text("Buscando…", color = TextSecondary, style = MaterialTheme.typography.titleMedium)
                        }
                        downloadingUpdate -> {
                            val progress = downloadProgress
                            val percent = progress?.percent
                            if (percent != null) {
                                LinearProgressIndicator(
                                    progress = { percent / 100f },
                                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                                    color = IosBlue,
                                    trackColor = IosBlueSoft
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
                                    color = IosBlue,
                                    trackColor = IosBlueSoft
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
                        }
                        availableUpdate != null -> {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = IosBlue,
                                onClick = { downloadAvailableUpdate() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Descargar e instalar ${availableUpdate!!.version}",
                                    color = androidx.compose.ui.graphics.Color(0xFF0B1B33),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 17.dp),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = IosBlueSoft,
                                onClick = { checkForUpdates() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Buscar de nuevo",
                                    color = IosBlue,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 15.dp),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                        else -> {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = IosBlue,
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
        IosConfirmDialog(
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
        IosConfirmDialog(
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
                        color = IosBlueSoft,
                        onClick = { showAppearance = false }
                    ) {
                        Text(
                            "‹  Ajustes",
                            style = MaterialTheme.typography.labelLarge,
                            color = IosBlue,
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
                    GlassGroupedSection {
                        listOf(
                            "oled" to ("Negro OLED" to "El de siempre, ideal de noche"),
                            "blanco" to ("Blanco" to "Claro para el día"),
                            "sistema" to ("Sistema" to "Sigue el tema del teléfono")
                        ).forEachIndexed { index, (mode, labels) ->
                            GroupedRow(
                                title = labels.first,
                                subtitle = labels.second,
                                leadingIcon = Icons.Rounded.AutoAwesome,
                                leadingTint = IosBlue,
                                leadingBg = IosBlueSoft,
                                trailingText = if (appearanceMode == mode) "✓" else "",
                                showDivider = index < 2,
                                onClick = { onAppearanceChange(mode) },
                                testTag = "appearance_option_$mode"
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmClearExamples) {
        IosConfirmDialog(
            title = "Borrar datos de ejemplo",
            message = "Solo se eliminarán los elementos marcados como “Ejemplo”. Tus registros reales permanecerán intactos.",
            confirmLabel = "Borrar ejemplos",
            isDestructive = true,
            onConfirm = {
                confirmClearExamples = false
                onClearExampleData()
            },
            onDismiss = { confirmClearExamples = false }
        )
    }

    if (pendingImportUri != null) {
        IosConfirmDialog(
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

    if (confirmResetAll) {
        IosConfirmDialog(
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
