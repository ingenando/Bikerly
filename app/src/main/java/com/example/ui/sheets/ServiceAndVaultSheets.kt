package com.example.ui.sheets

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import com.example.logging.AppLog
import com.example.ui.components.NxBottomSheet
import com.example.ui.components.NxChoiceChips
import com.example.ui.components.NxDateField
import com.example.ui.components.NxDropdownField
import com.example.ui.components.NxHeroNumberField
import com.example.ui.components.NxSectionLabel
import com.example.ui.components.NxSegment
import com.example.ui.components.NxSegmentedControl
import com.example.ui.components.NxSheetFooter
import com.example.ui.components.NxTextField
import com.example.ui.components.NxToggleCard
import com.example.ui.components.SecondaryNxButton
import com.example.ui.components.SheetHeader
import com.example.ui.components.nxOnColor
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxCyan
import com.example.ui.theme.NxMint
import com.example.ui.theme.NxOutline
import com.example.ui.theme.NxRed
import com.example.ui.theme.NxSurfaceSubtle
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import java.io.File

@Composable
private fun ReceiptPreview(model: Any, description: String, onRemove: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        AsyncImage(
            model = model,
            contentDescription = description,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(24.dp))
        )
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .background(OledBlack.copy(alpha = 0.65f), CircleShape)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Quitar foto", tint = NxRed)
        }
    }
}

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
    val serviceTypeOptions = listOf(
        "Llantas y calibración de aire",
        "Cambio de llanta",
        "Revisión de llantas",
        "Cambio de aceite",
        "Balatas / frenos",
        "Cadena",
        "Bujía",
        "Filtro de aire",
        "Líquido de frenos",
        "Otro / personalizado"
    )
    var serviceType by remember {
        mutableStateOf(
            existing?.serviceType?.takeIf { it in serviceTypeOptions } ?: when {
                existing?.parts?.contains("llanta", ignoreCase = true) == true ||
                    existing?.parts?.contains("presión", ignoreCase = true) == true ||
                    existing?.parts?.contains("presion", ignoreCase = true) == true ||
                    existing?.parts?.contains("calibra", ignoreCase = true) == true -> "Llantas y calibración de aire"
                existing != null -> "Otro / personalizado"
                else -> ""
            }
        )
    }
    var tireFrontBefore by remember { mutableStateOf(existing?.tireFrontBeforePsi?.let { Formatters.plainNumber(it) } ?: "") }
    var tireFrontAfter by remember { mutableStateOf(existing?.tireFrontAfterPsi?.let { Formatters.plainNumber(it) } ?: "") }
    var tireRearBefore by remember { mutableStateOf(existing?.tireRearBeforePsi?.let { Formatters.plainNumber(it) } ?: "") }
    var tireRearAfter by remember { mutableStateOf(existing?.tireRearAfterPsi?.let { Formatters.plainNumber(it) } ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var existingImagePath by remember { mutableStateOf(existing?.receiptImagePath) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedUri = uri
    }

    val costNum = Formatters.parseNumber(cost) ?: 0.0
    val odoNum = Formatters.parseNumber(odometer) ?: 0.0
    fun pressureValue(raw: String): Double? =
        raw.trim().takeIf { it.isNotEmpty() }?.let { Formatters.parseNumber(it.replace(',', '.')) }
    val pressureInputs = listOf(tireFrontBefore, tireFrontAfter, tireRearBefore, tireRearAfter)
    val pressuresValid = pressureInputs.all { raw ->
        raw.isBlank() || pressureValue(raw)?.let { it > 0.0 && it <= 80.0 } == true
    }
    val showTirePressure = serviceType.contains("llanta", ignoreCase = true) ||
        parts.contains("llanta", ignoreCase = true) ||
        parts.contains("presión", ignoreCase = true) ||
        parts.contains("presion", ignoreCase = true) ||
        parts.contains("calibra", ignoreCase = true) ||
        pressureInputs.any { it.isNotBlank() }
    val effectiveParts = parts.trim().ifBlank {
        if (serviceType.isNotBlank() && serviceType != "Otro / personalizado") serviceType else ""
    }
    fun pressureSummary(label: String, beforeRaw: String, afterRaw: String): String? {
        val before = pressureValue(beforeRaw)
        val after = pressureValue(afterRaw)
        return when {
            before != null && after != null -> {
                val diff = after - before
                val sign = if (diff > 0) "+" else ""
                "$label: ${Formatters.plainNumber(before)} → ${Formatters.plainNumber(after)} psi ($sign${Formatters.plainNumber(diff)})"
            }
            after != null -> "$label: ${Formatters.plainNumber(after)} psi después"
            before != null -> "$label: ${Formatters.plainNumber(before)} psi antes"
            else -> null
        }
    }
    val pressureSummaries = listOfNotNull(
        pressureSummary("Delantera", tireFrontBefore, tireFrontAfter),
        pressureSummary("Trasera", tireRearBefore, tireRearAfter)
    )
    val isValid = effectiveParts.isNotBlank() && costNum >= 0.0 && pressuresValid

    NxBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = if (existing == null) "Registrar servicio" else "Editar servicio",
            onCancel = onDismiss,
            icon = Icons.Rounded.Build
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            NxHeroNumberField(
                value = cost,
                onValueChange = { cost = it },
                label = "Costo total",
                prefix = "$",
                icon = Icons.Rounded.AttachMoney,
                testTag = "service_cost_input"
            )
            NxDropdownField(
                label = "Tipo de trabajo",
                selected = serviceType,
                options = serviceTypeOptions,
                onSelect = { selected ->
                    val previous = serviceType
                    serviceType = selected
                    if (selected != "Otro / personalizado" &&
                        (parts.isBlank() || parts == previous || parts in serviceTypeOptions)
                    ) {
                        parts = selected
                    }
                },
                icon = Icons.Rounded.Build,
                testTag = "service_type_dropdown"
            )
            NxTextField(
                parts, { parts = it }, "Trabajo o piezas (detalle)",
                placeholder = "Ej. Calibración de aire, llanta trasera, balatas",
                testTag = "service_parts_input",
                icon = Icons.Rounded.Handyman,
                emphasized = true
            )
            if (showTirePressure) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NxSectionLabel("Presión de llantas (psi)")
                    Text(
                        text = "Anota antes y después para comparar cuánto cambió cada llanta. Puedes dejar vacío lo que no mediste.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NxTextField(
                            tireFrontBefore, { tireFrontBefore = it }, "Delantera antes",
                            suffix = "psi",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Speed,
                            emphasized = true,
                            testTag = "service_tire_front_before_input"
                        )
                        NxTextField(
                            tireFrontAfter, { tireFrontAfter = it }, "Delantera después",
                            suffix = "psi",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Speed,
                            emphasized = true,
                            testTag = "service_tire_front_after_input"
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NxTextField(
                            tireRearBefore, { tireRearBefore = it }, "Trasera antes",
                            suffix = "psi",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Speed,
                            emphasized = true,
                            testTag = "service_tire_rear_before_input"
                        )
                        NxTextField(
                            tireRearAfter, { tireRearAfter = it }, "Trasera después",
                            suffix = "psi",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Speed,
                            emphasized = true,
                            testTag = "service_tire_rear_after_input"
                        )
                    }
                    if (pressureSummaries.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = NxSurfaceSubtle,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Comparación",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NxBlue
                                )
                                pressureSummaries.forEach { summary ->
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NxDateField("Fecha", dateMillis, onDateSelected = { dateMillis = it }, modifier = Modifier.weight(1.3f))
                NxTextField(
                    odometer, { odometer = it }, "Odómetro",
                    suffix = "km",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Speed,
                    emphasized = true
                )
            }
            NxTextField(
                shop, { shop = it }, "Taller o lugar (opcional)",
                icon = Icons.Rounded.LocationOn
            )
            NxTextField(
                notes, { notes = it }, "Notas (opcional)",
                singleLine = false,
                icon = Icons.Rounded.Edit
            )

            // Zero-permission Photo Picker for receipt
            SecondaryNxButton(
                text = if (pickedUri != null || existingImagePath != null) "Cambiar foto de comprobante" else "Adjuntar foto de comprobante",
                icon = Icons.Rounded.AddPhotoAlternate,
                tint = NxBlue,
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
            val previewModel: Any? = pickedUri ?: existingImagePath?.let { File(it) }
            if (previewModel != null) {
                ReceiptPreview(previewModel, "Vista previa de comprobante") {
                    pickedUri = null
                    existingImagePath = null
                }
            }
        }
        NxSheetFooter(
            confirmEnabled = isValid,
            missingHint = when {
                effectiveParts.isBlank() -> "Elige un tipo de trabajo o describe el servicio."
                !pressuresValid -> "Revisa la presión: debe estar entre 1 y 80 psi."
                else -> null
            },
            onConfirm = {
                onSave(
                    ServiceLogEntity(
                        id = existing?.id ?: 0L,
                        bikeId = existing?.bikeId ?: 1,
                        dateMillis = dateMillis,
                        odometerKm = odoNum,
                        cost = costNum,
                        shopName = shop.trim(),
                        parts = effectiveParts,
                        serviceType = serviceType,
                        tireFrontBeforePsi = pressureValue(tireFrontBefore),
                        tireFrontAfterPsi = pressureValue(tireFrontAfter),
                        tireRearBeforePsi = pressureValue(tireRearBefore),
                        tireRearAfterPsi = pressureValue(tireRearAfter),
                        notes = notes.trim(),
                        receiptImagePath = existingImagePath,
                        isExample = existing?.isExample ?: false
                    ),
                    pickedUri
                )
                onDismiss()
            }
        )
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

    NxBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = if (existing == null) "Nuevo recordatorio" else "Editar recordatorio",
            onCancel = onDismiss,
            icon = Icons.Rounded.EventRepeat
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (existing == null) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    NxSectionLabel("Mantenimientos sugeridos · puedes editar el intervalo")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) NxBlue else NxSurfaceSubtle,
                                border = if (selected) null else androidx.compose.foundation.BorderStroke(0.75.dp, NxOutline),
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
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    preset.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) nxOnColor(NxBlue) else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                NxSectionLabel("Tipo")
                NxSegmentedControl(
                    options = ReminderType.entries.map { rt ->
                        NxSegment(
                            label = rt.label,
                            icon = when (rt) {
                                ReminderType.KM -> Icons.Rounded.Speed
                                ReminderType.TIME -> Icons.Rounded.Schedule
                                ReminderType.INSPECTION -> Icons.Rounded.Checklist
                            }
                        )
                    },
                    selectedIndex = ReminderType.entries.indexOf(type),
                    onSelect = { index ->
                        type = ReminderType.entries[index]
                        if (type == ReminderType.TIME) useDate = true
                    }
                )
            }
            NxTextField(
                title, { title = it }, "Título",
                placeholder = "Ej. Cambio de aceite, cadena, presión de llantas",
                icon = Icons.Rounded.EventRepeat,
                emphasized = true
            )
            NxSectionLabel("¿Cuándo fue la última vez?")
            Text(
                "Con eso calculo el próximo; no asumo que fue hoy.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(start = 4.dp)
            )
            NxTextField(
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
                keyboardType = KeyboardType.Decimal,
                icon = Icons.Rounded.Speed,
                emphasized = true
            )
            NxToggleCard(
                title = "Recuerdo la fecha de la última vez",
                icon = Icons.Rounded.Schedule,
                checked = useLastDate,
                onCheckedChange = { useLastDate = it }
            )
            if (useLastDate) {
                NxDateField(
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
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NxTextField(
                        intervalKm, { intervalKm = it }, "Intervalo",
                        suffix = "km",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Route,
                        emphasized = true
                    )
                    NxTextField(
                        nextDueKm, { nextDueKm = it }, "Próximo a los",
                        suffix = "km",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Speed,
                        emphasized = true
                    )
                }
            } else if (type == ReminderType.TIME) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NxTextField(
                        intervalDays, { intervalDays = it.filter { c -> c.isDigit() } }, "Cada",
                        suffix = "días",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.EventRepeat,
                        emphasized = true
                    )
                    NxDateField(
                        "Próxima fecha", nextDateMillis,
                        onDateSelected = { nextDateMillis = it },
                        modifier = Modifier.weight(1.4f)
                    )
                }
            } else {
                Text(
                    text = "Útil para revisiones visuales rápidas (frenos, luces, llantas, tornillería).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextTertiary,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            NxTextField(
                notes, { notes = it }, "Notas (opcional)",
                singleLine = false,
                icon = Icons.Rounded.Edit
            )
        }
        NxSheetFooter(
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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

    NxBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = if (existing == null) "Reportar incidencia" else "Editar incidencia",
            subtitle = "Anótalo para no olvidarlo; lo marcas resuelto cuando puedas, sin prisa.",
            onCancel = onDismiss,
            icon = Icons.Rounded.WarningAmber,
            accent = NxRed
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            NxTextField(
                title, { title = it }, "Descripción corta",
                placeholder = "Ej. Vibración en espejo, freno esponjoso",
                icon = Icons.Rounded.WarningAmber,
                accent = NxRed,
                emphasized = true
            )
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                NxSectionLabel("Prioridad")
                NxSegmentedControl(
                    options = IssueSeverity.entries.map { sev ->
                        NxSegment(
                            label = sev.label,
                            accent = when (sev) {
                                IssueSeverity.LOW -> NxMint
                                IssueSeverity.MEDIUM -> NxCyan
                                IssueSeverity.HIGH -> NxRed
                            }
                        )
                    },
                    selectedIndex = IssueSeverity.entries.indexOf(severity),
                    onSelect = { severity = IssueSeverity.entries[it] }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NxDateField("Fecha", dateMillis, onDateSelected = { dateMillis = it }, modifier = Modifier.weight(1.3f))
                NxTextField(
                    odometer, { odometer = it }, "Odómetro",
                    suffix = "km",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Speed,
                    emphasized = true
                )
            }
            NxTextField(
                notes, { notes = it }, "Notas (opcional)",
                singleLine = false,
                icon = Icons.Rounded.Edit
            )
        }
        NxSheetFooter(
            confirmEnabled = title.isNotBlank(),
            missingHint = "Falta describir la incidencia.",
            accent = NxRed,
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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

    NxBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = if (existing == null) "Nuevo documento" else "Editar documento",
            subtitle = "Guardado de forma privada solo en este dispositivo.",
            onCancel = onDismiss,
            icon = Icons.Rounded.Description
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                NxSectionLabel("Tipo de documento")
                NxChoiceChips(
                    options = DocumentType.entries,
                    selected = type,
                    label = { it.label },
                    onSelect = { type = it },
                    icon = { documentType ->
                        when (documentType) {
                            DocumentType.SEGURO -> Icons.Rounded.Shield
                            DocumentType.LICENCIA -> Icons.Rounded.Badge
                            DocumentType.TARJETA -> Icons.Rounded.DirectionsCar
                            DocumentType.OTROS -> Icons.Rounded.Description
                        }
                    }
                )
            }
            NxTextField(
                title, { title = it }, "Nombre",
                placeholder = "Ej. Póliza anual, Licencia tipo A",
                icon = Icons.Rounded.Description,
                emphasized = true
            )
            NxTextField(
                reference, { reference = it }, "Folio o referencia (opcional)",
                icon = Icons.Rounded.ReceiptLong
            )
            if (hasExpiration) {
                NxDateField(
                    label = "Fecha de vigencia",
                    dateMillis = expiresAt,
                    onDateSelected = { expiresAt = it },
                    allowClear = true,
                    onClear = { hasExpiration = false }
                )
            } else {
                SecondaryNxButton(
                    text = "Agregar fecha de vigencia",
                    tint = NxBlue,
                    onClick = { hasExpiration = true }
                )
            }
            NxTextField(
                notes, { notes = it }, "Notas privadas (opcional)",
                singleLine = false,
                icon = Icons.Rounded.Lock
            )

            SecondaryNxButton(
                text = "Escanear documento",
                icon = Icons.Rounded.AddPhotoAlternate,
                tint = NxBlue,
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
            SecondaryNxButton(
                text = if (pickedUri != null || existingImagePath != null) "Cambiar imagen del documento" else "Adjuntar foto (bóveda local)",
                icon = Icons.Rounded.AddPhotoAlternate,
                tint = NxBlue,
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
            val previewModel: Any? = pickedUri ?: existingImagePath?.let { File(it) }
            if (previewModel != null) {
                ReceiptPreview(previewModel, "Vista previa de documento") {
                    pickedUri = null
                    existingImagePath = null
                }
            }
        }
        NxSheetFooter(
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
