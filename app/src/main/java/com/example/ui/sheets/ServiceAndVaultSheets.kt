package com.example.ui.sheets

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.IntentSenderRequest
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.example.logging.AppLog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentEntity
import com.example.data.DocumentType
import com.example.data.IssueEntity
import com.example.data.IssueSeverity
import com.example.data.MaintenanceReminderEntity
import com.example.data.ReminderType
import com.example.data.ServiceLogEntity
import com.example.domain.Formatters
import com.example.ui.components.IosDateField
import com.example.ui.components.IosTextField
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.components.IosBottomSheet
import com.example.ui.components.SheetHeader
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosBlueSoft
import com.example.ui.theme.IosRed
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceLogSheet(
    existing: ServiceLogEntity?,
    defaultOdometer: Double,
    onDismiss: () -> Unit,
    onSave: (ServiceLogEntity, Uri?) -> Unit
) {
    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: Formatters.todayMillis()) }
    var odometer by remember { mutableStateOf(existing?.let { Formatters.plainNumber(it.odometerKm) } ?: Formatters.plainNumber(defaultOdometer)) }
    var cost by remember { mutableStateOf(existing?.let { Formatters.plainNumber(it.cost) } ?: "") }
    var shop by remember { mutableStateOf(existing?.shopName ?: "") }
    var parts by remember { mutableStateOf(existing?.parts ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var existingImagePath by remember { mutableStateOf(existing?.receiptImagePath) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedUri = uri
    }

    val costNum = Formatters.parseNumber(cost) ?: 0.0
    val odoNum = Formatters.parseNumber(odometer) ?: 0.0
    val isValid = parts.isNotBlank() && costNum >= 0.0

    IosBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = if (existing == null) "Registrar servicio" else "Editar servicio",
                onCancel = onDismiss,
                confirmEnabled = isValid,
                missingHint = if (parts.isBlank()) "Falta describir el servicio o las piezas." else null,
                onConfirm = {
                    onSave(
                        ServiceLogEntity(
                            id = existing?.id ?: 0L,
                            dateMillis = dateMillis,
                            odometerKm = odoNum,
                            cost = costNum,
                            shopName = shop.trim(),
                            parts = parts.trim(),
                            notes = notes.trim(),
                            receiptImagePath = existingImagePath,
                            isExample = existing?.isExample ?: false
                        ),
                        pickedUri
                    )
                    onDismiss()
                }
            )
            IosDateField("Fecha", dateMillis, onDateSelected = { dateMillis = it })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IosTextField(odometer, { odometer = it }, "Odómetro", suffix = "km", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                IosTextField(cost, { cost = it }, "Costo total", prefix = "$", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f), testTag = "service_cost_input")
            }
            IosTextField(parts, { parts = it }, "Trabajo o piezas", placeholder = "Ej. Cambio de aceite, balatas, cadena", testTag = "service_parts_input")
            IosTextField(shop, { shop = it }, "Taller o lugar (opcional)")
            IosTextField(notes, { notes = it }, "Notas (opcional)", singleLine = false)

            // Zero-permission Photo Picker for receipt
            SecondaryGlassButton(
                text = if (pickedUri != null || existingImagePath != null) "Cambiar foto de comprobante" else "Adjuntar foto de comprobante",
                icon = Icons.Rounded.AddPhotoAlternate,
                tint = IosBlue,
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
            val previewModel: Any? = pickedUri ?: existingImagePath?.let { File(it) }
            if (previewModel != null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = previewModel,
                        contentDescription = "Vista previa de comprobante",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    IconButton(
                        onClick = {
                            pickedUri = null
                            existingImagePath = null
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(OledBlack.copy(alpha = 0.65f), CircleShape)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Quitar foto", tint = IosRed)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderSheet(
    existing: MaintenanceReminderEntity?,
    initialType: ReminderType,
    currentOdometer: Double,
    onDismiss: () -> Unit,
    onSave: (MaintenanceReminderEntity) -> Unit
) {
    var type by remember {
        mutableStateOf(
            existing?.let { runCatching { ReminderType.valueOf(it.type) }.getOrNull() } ?: initialType
        )
    }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var intervalKm by remember { mutableStateOf(existing?.intervalKm?.let { Formatters.plainNumber(it) } ?: "2500") }
    var nextDueKm by remember {
        mutableStateOf(existing?.nextDueKm?.let { Formatters.plainNumber(it) } ?: "")
    }
    var lastDoneKm by remember {
        mutableStateOf(existing?.lastDoneKm?.let { Formatters.plainNumber(it) } ?: "")
    }
    var useLastDate by remember { mutableStateOf(existing?.lastDoneDateMillis != null) }
    var lastDoneDate by remember {
        mutableLongStateOf(existing?.lastDoneDateMillis ?: Formatters.todayMillis())
    }
    var nextDateMillis by remember {
        mutableLongStateOf(existing?.nextDueDateMillis ?: (Formatters.todayMillis() + 30L * 86_400_000L))
    }
    var useDate by remember { mutableStateOf(existing?.nextDueDateMillis != null || initialType == ReminderType.TIME) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var intervalDays by remember { mutableStateOf(existing?.intervalDays?.toString() ?: "90") }

    IosBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = if (existing == null) "Nuevo recordatorio" else "Editar recordatorio",
                onCancel = onDismiss,
                confirmEnabled = title.isNotBlank(),
                missingHint = "Falta el título del recordatorio.",
                onConfirm = {
                    onSave(
                        MaintenanceReminderEntity(
                            id = existing?.id ?: 0L,
                            title = title.trim(),
                            type = type.name,
                            intervalKm = if (type == ReminderType.KM) Formatters.parseNumber(intervalKm) else null,
                            intervalDays = if (type == ReminderType.TIME) intervalDays.toIntOrNull() else existing?.intervalDays,
                            lastDoneKm = Formatters.parseNumber(lastDoneKm),
                            lastDoneDateMillis = if (useLastDate) lastDoneDate else null,
                            nextDueKm = if (type == ReminderType.KM) {
                                Formatters.parseNumber(nextDueKm) ?: run {
                                    val lastKm = Formatters.parseNumber(lastDoneKm)
                                    val interval = Formatters.parseNumber(intervalKm)
                                    if (lastKm != null && interval != null) lastKm + interval else null
                                }
                            } else null,
                            nextDueDateMillis = if (type == ReminderType.TIME || (type == ReminderType.INSPECTION && useDate)) {
                                if (useLastDate && intervalDays.toIntOrNull() != null) {
                                    lastDoneDate + intervalDays.toLong() * 86_400_000L
                                } else nextDateMillis
                            } else null,
                            notes = notes.trim(),
                            isActive = true,
                            isExample = existing?.isExample ?: false
                        )
                    )
                    onDismiss()
                }
            )
            if (existing == null) {
                Text("Mantenimientos sugeridos · puedes editar el intervalo", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    data class Preset(val label: String, val km: Double?, val days: Int?, val presetType: ReminderType)
                    listOf(
                        Preset("Cambio de aceite", 3000.0, 90, ReminderType.KM),
                        Preset("Tensión y lubricación de cadena", 500.0, 14, ReminderType.KM),
                        Preset("Balatas / frenos", 5000.0, 180, ReminderType.KM),
                        Preset("Llantas y presión", 1000.0, 30, ReminderType.INSPECTION),
                        Preset("Bujía", 8000.0, 365, ReminderType.KM),
                        Preset("Filtro de aire", 6000.0, 180, ReminderType.KM),
                        Preset("Líquido de frenos", 10000.0, 365, ReminderType.TIME)
                    ).forEach { preset ->
                        val selected = title == preset.label
                        Surface(
                            shape = CircleShape,
                            color = if (selected) IosBlueSoft else TextPrimary.copy(alpha = 0.06f),
                            onClick = {
                                title = preset.label
                                type = preset.presetType
                                // Preset fills only the interval; next due
                                // comes from last done, never assumed today.
                                if (preset.km != null) {
                                    intervalKm = Formatters.plainNumber(preset.km)
                                    Formatters.parseNumber(lastDoneKm)?.let { lastKm ->
                                        nextDueKm = Formatters.plainNumber(lastKm + preset.km)
                                    }
                                }
                                if (preset.days != null) {
                                    intervalDays = preset.days.toString()
                                    if (useLastDate) {
                                        nextDateMillis = lastDoneDate + preset.days.toLong() * 86_400_000L
                                    }
                                    useDate = true
                                }
                            },
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Text(preset.label, style = MaterialTheme.typography.labelLarge,
                                color = if (selected) IosBlue else TextSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp))
                        }
                    }
                }
            }
            Text("Tipo", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReminderType.entries.forEach { rt ->
                    val selected = rt == type
                    Surface(
                        shape = CircleShape,
                        color = if (selected) IosBlueSoft else TextPrimary.copy(alpha = 0.06f),
                        onClick = {
                            type = rt
                            if (rt == ReminderType.TIME) useDate = true
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = rt.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) IosBlue else TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                }
            }
            IosTextField(title, { title = it }, "Título", placeholder = "Ej. Cambio de aceite, cadena, presión de llantas")
            Text(
                "¿Cuándo fue la última vez? Con eso calculo el próximo; no asumo que fue hoy.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            IosTextField(
                value = lastDoneKm,
                onValueChange = { value ->
                    lastDoneKm = value
                    val lastKm = Formatters.parseNumber(value)
                    val interval = Formatters.parseNumber(intervalKm)
                    if (lastKm != null && interval != null) {
                        nextDueKm = Formatters.plainNumber(lastKm + interval)
                    }
                },
                label = "Última vez a los (km, opcional)",
                placeholder = "Déjalo vacío si no lo recuerdas",
                keyboardType = KeyboardType.Decimal
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Recuerdo la fecha de la última vez",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = useLastDate, onCheckedChange = { useLastDate = it })
            }
            if (useLastDate) {
                IosDateField(
                    label = "Fecha de la última vez",
                    dateMillis = lastDoneDate,
                    onDateSelected = { picked ->
                        lastDoneDate = picked
                        intervalDays.toIntOrNull()?.let { days ->
                            nextDateMillis = picked + days.toLong() * 86_400_000L
                        }
                    }
                )
            }
            if (type == ReminderType.KM) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IosTextField(intervalKm, { intervalKm = it }, "Intervalo", suffix = "km", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    IosTextField(nextDueKm, { nextDueKm = it }, "Próximo a los", suffix = "km", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                }
            } else if (type == ReminderType.TIME) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IosTextField(intervalDays, { intervalDays = it.filter { c -> c.isDigit() } }, "Cada", suffix = "días", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                    IosDateField("Próxima fecha", nextDateMillis, onDateSelected = { nextDateMillis = it }, modifier = Modifier.weight(1.4f))
                }
            } else {
                Text(
                    text = "Útil para revisiones visuales rápidas (frenos, luces, llantas, tornillería).",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextTertiary
                )
            }
            IosTextField(notes, { notes = it }, "Notas (opcional)", singleLine = false)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IssueSheet(
    existing: IssueEntity?,
    currentOdometer: Double,
    onDismiss: () -> Unit,
    onSave: (IssueEntity) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var severity by remember {
        mutableStateOf(
            existing?.let { runCatching { IssueSeverity.valueOf(it.severity) }.getOrNull() } ?: IssueSeverity.MEDIUM
        )
    }
    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: Formatters.todayMillis()) }
    var odometer by remember { mutableStateOf(existing?.let { Formatters.plainNumber(it.odometerKm) } ?: Formatters.plainNumber(currentOdometer)) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    IosBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = if (existing == null) "Reportar incidencia" else "Editar incidencia",
                subtitle = "Permanecerá abierta hasta que la marques como resuelta.",
                onCancel = onDismiss,
                confirmEnabled = title.isNotBlank(),
                missingHint = "Falta describir la incidencia.",
                onConfirm = {
                    onSave(
                        IssueEntity(
                            id = existing?.id ?: 0L,
                            title = title.trim(),
                            severity = severity.name,
                            dateMillis = dateMillis,
                            odometerKm = Formatters.parseNumber(odometer) ?: currentOdometer,
                            notes = notes.trim(),
                            isResolved = existing?.isResolved ?: false,
                            resolvedDateMillis = existing?.resolvedDateMillis,
                            isExample = existing?.isExample ?: false
                        )
                    )
                    onDismiss()
                }
            )
            IosTextField(title, { title = it }, "Descripción corta", placeholder = "Ej. Vibración en espejo, freno esponjoso")
            Text("Prioridad", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IssueSeverity.entries.forEach { sev ->
                    val selected = sev == severity
                    Surface(
                        shape = CircleShape,
                        color = if (selected) IosBlueSoft else TextPrimary.copy(alpha = 0.06f),
                        onClick = { severity = sev },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = sev.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) IosBlue else TextSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IosDateField("Fecha", dateMillis, onDateSelected = { dateMillis = it }, modifier = Modifier.weight(1f))
                IosTextField(odometer, { odometer = it }, "Odómetro", suffix = "km", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
            }
            IosTextField(notes, { notes = it }, "Notas (opcional)", singleLine = false)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DocumentSheet(
    existing: DocumentEntity?,
    onDismiss: () -> Unit,
    onSave: (DocumentEntity, Uri?) -> Unit
) {
    var type by remember {
        mutableStateOf(
            existing?.let { runCatching { DocumentType.valueOf(it.type) }.getOrNull() } ?: DocumentType.SEGURO
        )
    }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var reference by remember { mutableStateOf(existing?.referenceNumber ?: "") }
    var hasExpiration by remember { mutableStateOf(existing?.expiresAtMillis != null) }
    var expiresAt by remember { mutableLongStateOf(existing?.expiresAtMillis ?: (Formatters.todayMillis() + 365L * 86_400_000L)) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var existingImagePath by remember { mutableStateOf(existing?.imagePath) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedUri = uri
    }

    val context = LocalContext.current
    val scannerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val scan = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
        val uri = scan?.pages?.firstOrNull()?.imageUri
        if (uri != null) {
            pickedUri = uri
            AppLog.init(context); AppLog.log("escáner", "documento recortado")
        }
    }

    IosBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = if (existing == null) "Nuevo documento" else "Editar documento",
                subtitle = "Guardado de forma privada solo en este dispositivo.",
                onCancel = onDismiss,
                confirmEnabled = title.isNotBlank(),
                missingHint = "Falta el nombre del documento.",
                onConfirm = {
                    onSave(
                        DocumentEntity(
                            id = existing?.id ?: 0L,
                            type = type.name,
                            title = title.trim(),
                            referenceNumber = reference.trim(),
                            expiresAtMillis = if (hasExpiration) expiresAt else null,
                            notes = notes.trim(),
                            imagePath = existingImagePath,
                            isExample = existing?.isExample ?: false
                        ),
                        pickedUri
                    )
                    onDismiss()
                }
            )
            Text("Tipo de documento", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DocumentType.entries.forEach { dt ->
                    val selected = dt == type
                    Surface(
                        shape = CircleShape,
                        color = if (selected) IosBlueSoft else TextPrimary.copy(alpha = 0.06f),
                        onClick = { type = dt },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = dt.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) IosBlue else TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                }
            }
            IosTextField(title, { title = it }, "Nombre", placeholder = "Ej. Póliza anual, Licencia tipo A")
            IosTextField(reference, { reference = it }, "Folio o referencia (opcional)")
            if (hasExpiration) {
                IosDateField(
                    label = "Fecha de vigencia",
                    dateMillis = expiresAt,
                    onDateSelected = { expiresAt = it },
                    allowClear = true,
                    onClear = { hasExpiration = false }
                )
            } else {
                SecondaryGlassButton(
                    text = "Agregar fecha de vigencia",
                    tint = IosBlue,
                    onClick = { hasExpiration = true }
                )
            }
            IosTextField(notes, { notes = it }, "Notas privadas (opcional)", singleLine = false)

            SecondaryGlassButton(
                text = "Escanear documento",
                icon = Icons.Rounded.AddPhotoAlternate,
                tint = IosBlue,
                onClick = {
                    val activity = context as? android.app.Activity
                    if (activity != null) {
                        val options = GmsDocumentScannerOptions.Builder()
                            .setGalleryImportAllowed(true)
                            .setPageLimit(2)
                            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                            .build()
                        GmsDocumentScanning.getClient(options).getStartScanIntent(activity)
                            .addOnSuccessListener { sender -> scannerLauncher.launch(IntentSenderRequest.Builder(sender).build()) }
                            .addOnFailureListener { AppLog.init(context); AppLog.log("escáner", "no disponible: ${it.javaClass.simpleName}") }
                    }
                }
            )
            SecondaryGlassButton(
                text = if (pickedUri != null || existingImagePath != null) "Cambiar imagen del documento" else "Adjuntar foto (bóveda local)",
                icon = Icons.Rounded.AddPhotoAlternate,
                tint = IosBlue,
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
            val previewModel: Any? = pickedUri ?: existingImagePath?.let { File(it) }
            if (previewModel != null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = previewModel,
                        contentDescription = "Vista previa de documento",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    IconButton(
                        onClick = {
                            pickedUri = null
                            existingImagePath = null
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(OledBlack.copy(alpha = 0.65f), CircleShape)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Quitar imagen", tint = IosRed)
                    }
                }
            }
        }
    }
}

@Composable
fun FullScreenImageViewer(
    path: String,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack.copy(alpha = 0.96f))
            .clickable { onClose() }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AsyncImage(
            model = File(path),
            contentDescription = "Vista completa de documento privado",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        )
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .background(TextPrimary.copy(alpha = 0.14f), CircleShape)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Cerrar vista", tint = TextPrimary)
        }
    }
}
