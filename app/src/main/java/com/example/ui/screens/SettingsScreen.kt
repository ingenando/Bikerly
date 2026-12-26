package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
    appearanceMode: String = "oled",
    onAppearanceChange: (String) -> Unit = {}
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
    var autoDrive by remember { mutableStateOf(DriveBackup.isAutoEnabled(context)) }
    var showDriveHelp by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var showUpdates by remember { mutableStateOf(false) }
    var showTutorial by remember { mutableStateOf(false) }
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
                GlassGroupedSection(header = "Apariencia") {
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
                            onClick = { onAppearanceChange(mode) }
                        )
                    }
                }
            }

            item {
                GlassGroupedSection(header = "Ayuda") {
                    GroupedRow(
                        title = "Tutorial rápido",
                        subtitle = "Gasolina, viajes GPS, servicios y respaldo",
                        leadingIcon = Icons.Rounded.Info,
                        leadingTint = IosCyan,
                        leadingBg = IosCyanSoft,
                        showChevron = true,
                        showDivider = false,
                        onClick = { showTutorial = true }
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
                        title = "Conectar Google Drive",
                        subtitle = if (DriveBackup.isConnected(context)) "Cuenta conectada" else "Pendiente de conectar",
                        leadingIcon = Icons.Rounded.CloudDone,
                        leadingTint = IosBlue,
                        leadingBg = IosBlueSoft,
                        showChevron = true,
                        onClick = { showDriveHelp = true },
                        testTag = "settings_drive_connect_row"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(androidx.compose.ui.graphics.Color(0xFF14181F)).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Respaldo diario", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Automático", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Switch(
                            checked = autoDrive,
                            onCheckedChange = { enabled ->
                                autoDrive = enabled
                                DriveBackup.setAutoEnabled(context, enabled)
                            }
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
                            if (!checkingUpdate) {
                                checkingUpdate = true
                                updateStatus = "Buscando…"
                                scope.launch {
                                    val result = UpdateManager.check()
                                    checkingUpdate = false
                                    result.onSuccess { info ->
                                        availableUpdate = info
                                        updateStatus = if (info == null) "Ya tienes la última versión" else "Nueva versión ${info.version} disponible"
                                    }.onFailure { e ->
                                        updateStatus = e.message ?: "No se pudo buscar actualización"
                                    }
                                }
                            }
                        },
                        testTag = "settings_check_update_row"
                    )
                    if (availableUpdate != null) {
                        GroupedRow(
                            title = "Descargar e instalar ${availableUpdate!!.version}",
                            subtitle = "Android pedirá confirmación",
                            leadingIcon = Icons.Rounded.FileDownload,
                            leadingTint = IosMint,
                            leadingBg = IosMintSoft,
                            showChevron = true,
                            showDivider = false,
                            onClick = {
                                val info = availableUpdate ?: return@GroupedRow
                                updateStatus = "Descargando…"
                                scope.launch {
                                    UpdateManager.downloadAndInstall(context, info)
                                        .onFailure { e -> updateStatus = e.message ?: "No se pudo descargar" }
                                }
                            },
                            testTag = "settings_install_update_row"
                        )
                    }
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
        BackHandler { showUpdates = false }
        Dialog(onDismissRequest = { showUpdates = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(modifier = Modifier.fillMaxSize(), color = com.example.ui.theme.OledBlack) {
                Column(
                    modifier = Modifier.fillMaxSize().statusBarsPadding().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(modifier = Modifier.size(92.dp).clip(CircleShape).background(IosBlueSoft), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = IosBlue, modifier = Modifier.size(46.dp))
                    }
                    Spacer(Modifier.height(20.dp))
                    Text("Actualizaciones", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text("Versión actual ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(24.dp))
                    if (checkingUpdate) {
                        CircularProgressIndicator(color = IosBlue)
                        Spacer(Modifier.height(14.dp))
                        Text("Buscando actualizaciones…", color = TextSecondary)
                    } else {
                        Text(updateStatus ?: "Toca buscar para comprobar si hay una versión nueva.", color = TextSecondary)
                        Spacer(Modifier.height(20.dp))
                        Surface(shape = RoundedCornerShape(18.dp), color = IosBlue, onClick = {
                            checkingUpdate = true; updateStatus = null; availableUpdate = null
                            AppLog.init(context); AppLog.log("actualizaciones", "búsqueda iniciada")
                            scope.launch {
                                val result = UpdateManager.check(); checkingUpdate = false
                                result.onSuccess { info ->
                                    availableUpdate = info
                                    updateStatus = if (info == null) "Ya estás en la última versión" else "Nueva versión ${info.version} disponible"
                                    AppLog.log("actualizaciones", updateStatus.orEmpty())
                                }.onFailure { e ->
                                    updateStatus = e.message ?: "No se pudo buscar actualización"
                                    AppLog.log("actualizaciones", "error: ${e.javaClass.simpleName}")
                                }
                            }
                        }) {
                            Text("Buscar actualizaciones", color = androidx.compose.ui.graphics.Color(0xFF0B1B33), modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp), style = MaterialTheme.typography.labelLarge)
                        }
                        if (availableUpdate != null) {
                            Spacer(Modifier.height(12.dp))
                            Surface(shape = RoundedCornerShape(18.dp), color = IosMintSoft, onClick = {
                                val info = availableUpdate ?: return@Surface
                                updateStatus = "Descargando…"
                                scope.launch { UpdateManager.downloadAndInstall(context, info).onFailure { e -> updateStatus = e.message ?: "No se pudo descargar" } }
                            }) {
                                Text("Descargar e instalar ${availableUpdate!!.version}", color = IosMint, modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    Text("Volver", color = IosBlue, modifier = Modifier.padding(12.dp).clip(RoundedCornerShape(12.dp)), style = MaterialTheme.typography.labelLarge)
                    // Botón volver accesible
                    Surface(shape = RoundedCornerShape(14.dp), color = IosBlueSoft, onClick = { showUpdates = false }) {
                        Text("Cerrar", color = IosBlue, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                    }
                }
            }
        }
    }

    if (showDriveHelp) {
        IosConfirmDialog(
            title = "Conectar Google Drive",
            message = "Falta crear el cliente OAuth en Google Cloud Console: proyecto, Drive API, pantalla de consentimiento y credencial Android con paquete com.cloudnx.copiloto y el SHA-1 de tu llave de firma. Alcance recomendado: drive.appdata. Sin eso, usa Guardar respaldo manualmente.",
            confirmLabel = "Entendido",
            isDestructive = false,
            onConfirm = { showDriveHelp = false },
            onDismiss = { showDriveHelp = false }
        )
    }

    if (showTutorial) {
        Dialog(onDismissRequest = { showTutorial = false }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = com.example.ui.theme.GlassSurfaceElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Tutorial rápido", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    listOf(
                        "1 · Gasolina" to "Registra cada carga con litros, precio y si llenaste el tanque. El rendimiento confiable sale de lleno a lleno.",
                        "2 · Viaje GPS" to "Inicia el viaje antes de moverte y deja la notificación activa. Puedes apagar la pantalla; al terminar confirma el odómetro de tu tablero.",
                        "3 · Servicios" to "Al crear un recordatorio dime a qué km o fecha fue la última vez y yo calculo el próximo, sin asumir que fue hoy.",
                        "4 · Documentos y respaldo" to "Guarda seguro y licencia en la bóveda y exporta un respaldo JSON de vez en cuando. Nada se sube sin que tú lo pidas."
                    ).forEach { (title, body) ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = IosBlue)
                            Text(body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = IosBlue,
                        onClick = { showTutorial = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Entendido",
                            style = MaterialTheme.typography.labelLarge,
                            color = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.padding(vertical = 14.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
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
