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
    onImportBackup: (Uri) -> Unit = {}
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
                        text = "Perfil, bóveda privada y datos locales",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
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
                        subtitle = "Seguro, licencia y tarjeta de circulación",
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
                        subtitle = "Totales por mes y las 7 categorías",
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
                    header = "Datos y privacidad",
                    footer = "Todos tus registros y fotos se almacenan exclusivamente en el almacenamiento privado de este dispositivo. Sin cuenta, sin nube y sin rastreo."
                ) {
                    if (state.hasExampleData) {
                        GroupedRow(
                            title = "Borrar datos de ejemplo",
                            subtitle = "Elimina solo los registros marcados como Ejemplo",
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
                    header = "Respaldo",
                    footer = "Guarda el respaldo en Drive, Descargas o donde quieras con el selector de Android. No pide tu cuenta ni contraseñas. Al restaurar se reemplazan los datos locales; las fotos de documentos no viajan en el archivo."
                ) {
                    GroupedRow(
                        title = "Guardar respaldo en Drive",
                        subtitle = "Exporta moto, gasolina, servicios, viajes y gastos en JSON",
                        leadingIcon = Icons.Rounded.CloudUpload,
                        leadingTint = IosBlue,
                        leadingBg = IosBlueSoft,
                        showChevron = true,
                        onClick = { exportLauncher.launch("copiloto-nx-respaldo.json") },
                        testTag = "settings_export_backup_row"
                    )
                    GroupedRow(
                        title = "Restaurar respaldo",
                        subtitle = "Elige un respaldo de Copiloto NX desde Drive o tu teléfono",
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
                    header = "Google Drive",
                    footer = "El respaldo automático diario queda programado en el teléfono. Para subir a Drive falta conectar tu cuenta con OAuth de Google Cloud; las fotos de documentos no viajan en el JSON, solo metadatos."
                ) {
                    GroupedRow(
                        title = "Conectar Google Drive",
                        subtitle = if (DriveBackup.isConnected(context)) "Cuenta conectada" else "Pendiente: requiere cliente OAuth de Google Cloud",
                        leadingIcon = Icons.Rounded.CloudDone,
                        leadingTint = IosBlue,
                        leadingBg = IosBlueSoft,
                        showChevron = true,
                        onClick = { showDriveHelp = true },
                        testTag = "settings_drive_connect_row"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Respaldo automático diario", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Genera el respaldo cada día y lo subirá a Drive al conectar la cuenta", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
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
                    header = "Actualizaciones",
                    footer = "Busca la última Release de GitHub y, si hay APK nuevo, lo descarga y Android te pide confirmar la instalación. El repo privado no se puede descargar sin token; nunca metas un token en la app."
                ) {
                    GroupedRow(
                        title = "Buscar actualización",
                        subtitle = updateStatus ?: "Versión actual ${BuildConfig.VERSION_NAME}",
                        leadingIcon = Icons.Rounded.SystemUpdate,
                        leadingTint = IosCyan,
                        leadingBg = IosCyanSoft,
                        showChevron = true,
                        onClick = {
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
                            subtitle = "Android pedirá tu confirmación antes de instalar",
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
                GlassGroupedSection(header = "Acerca de") {
                    GroupedRow(
                        title = "Copiloto NX",
                        subtitle = "Versión ${BuildConfig.VERSION_NAME} · Paquete com.cloudnx.copiloto",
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
                    header = "Zona de peligro",
                    footer = "Reiniciar borra todos los datos locales de esta app. No se puede deshacer."
                ) {
                    GroupedRow(
                        title = "Reiniciar aplicación",
                        subtitle = "Borra todos los datos locales y vuelve a la bienvenida",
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
                                text = "Bóveda privada en el dispositivo",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Copiloto NX guarda tus datos en el dispositivo. El respaldo en Drive es manual y tú eliges el archivo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextTertiary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDriveHelp) {
        IosConfirmDialog(
            title = "Conectar Google Drive",
            message = "Falta crear el cliente OAuth en Google Cloud Console: proyecto, Drive API, pantalla de consentimiento y credencial Android con paquete com.cloudnx.copiloto y el SHA-1 de tu llave de firma. Alcance recomendado: drive.appdata. Sin eso, usa Guardar respaldo en Drive manualmente.",
            confirmLabel = "Entendido",
            isDestructive = false,
            onConfirm = { showDriveHelp = false },
            onDismiss = { showDriveHelp = false }
        )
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
