package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.IssueEntity
import com.example.data.IssueSeverity
import com.example.data.MaintenanceReminderEntity
import com.example.data.ReminderType
import com.example.data.ServiceLogEntity
import com.example.domain.Formatters
import com.example.domain.ReminderStatus
import com.example.ui.components.EmptyNxState
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.components.ExampleBadge
import com.example.ui.components.ExampleBanner
import com.example.ui.components.NxCard
import com.example.ui.components.GroupCaption
import com.example.ui.components.SegmentedPillBar
import com.example.ui.components.StatusPill
import com.example.ui.components.statusColorsFor
import com.example.ui.components.nxOnColor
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tabular
import java.io.File

@Composable
fun ServicesScreen(
    state: BikerlyUiState,
    onAddService: () -> Unit,
    onEditService: (ServiceLogEntity) -> Unit,
    onDeleteService: (ServiceLogEntity) -> Unit,
    onViewReceiptImage: (String) -> Unit,
    onAddReminder: (ReminderType) -> Unit,
    onEditReminder: (MaintenanceReminderEntity) -> Unit,
    onMarkReminderDone: (MaintenanceReminderEntity) -> Unit,
    onDeleteReminder: (MaintenanceReminderEntity) -> Unit,
    onAddIssue: () -> Unit,
    onEditIssue: (IssueEntity) -> Unit,
    onToggleIssueResolved: (IssueEntity) -> Unit,
    onDeleteIssue: (IssueEntity) -> Unit,
    onClearExamples: () -> Unit
) {
    var selectedSegment by remember { mutableIntStateOf(0) } // 0=Próximos, 1=Incidencias, 2=Historial

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = rememberLoggedLazyListState("servicios"),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Servicios",
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Mantenimiento e incidencias",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = NxBlue,
                        onClick = {
                            when (selectedSegment) {
                                0 -> onAddReminder(ReminderType.KM)
                                1 -> onAddIssue()
                                else -> onAddService()
                            }
                        },
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("services_add_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Agregar registro",
                                tint = nxOnColor(NxBlue),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            if (state.hasExampleData) {
                item { ExampleBanner(onClearExamples = onClearExamples) }
            }

            item {
                SegmentedPillBar(
                    options = listOf("Próximos", "Incidencias", "Historial"),
                    selectedIndex = selectedSegment,
                    onSelect = { selectedSegment = it },
                    tagPrefix = "services_seg"
                )
            }

            when (selectedSegment) {
                0 -> {
                    val kmReminders = state.reminderStatuses.filter { it.reminder.type == ReminderType.KM.name }
                    val timeReminders = state.reminderStatuses.filter { it.reminder.type == ReminderType.TIME.name }
                    val inspReminders = state.reminderStatuses.filter { it.reminder.type == ReminderType.INSPECTION.name }

                    if (state.reminderStatuses.isEmpty()) {
                        item {
                            EmptyNxState(
                                icon = Icons.Rounded.Speed,
                                title = "Sin recordatorios aún",
                                message = "Si quieres, te avisamos cuando toque un mantenimiento. Tú eliges cuáles y cada cuánto; nada es obligatorio.",
                                actionLabel = "Crear recordatorio",
                                onAction = { onAddReminder(ReminderType.KM) }
                            )
                        }
                    } else {
                        if (kmReminders.isNotEmpty()) {
                            item {
                                ReminderGroupHeader(
                                    title = "Por kilometraje",
                                    icon = Icons.Rounded.Speed,
                                    tint = NxBlue,
                                    onAdd = { onAddReminder(ReminderType.KM) }
                                )
                            }
                            items(kmReminders, key = { "km_${it.reminder.id}" }) { status ->
                                ReminderCard(
                                    status = status,
                                    onDone = { onMarkReminderDone(status.reminder) },
                                    onEdit = { onEditReminder(status.reminder) },
                                    onDelete = { onDeleteReminder(status.reminder) }
                                )
                            }
                        }
                        if (timeReminders.isNotEmpty()) {
                            item {
                                ReminderGroupHeader(
                                    title = "Por tiempo",
                                    icon = Icons.Rounded.CalendarToday,
                                    tint = NxCyan,
                                    onAdd = { onAddReminder(ReminderType.TIME) }
                                )
                            }
                            items(timeReminders, key = { "time_${it.reminder.id}" }) { status ->
                                ReminderCard(
                                    status = status,
                                    onDone = { onMarkReminderDone(status.reminder) },
                                    onEdit = { onEditReminder(status.reminder) },
                                    onDelete = { onDeleteReminder(status.reminder) }
                                )
                            }
                        }
                        if (inspReminders.isNotEmpty()) {
                            item {
                                ReminderGroupHeader(
                                    title = "Por inspección",
                                    icon = Icons.Rounded.Checklist,
                                    tint = NxIndigo,
                                    onAdd = { onAddReminder(ReminderType.INSPECTION) }
                                )
                            }
                            items(inspReminders, key = { "insp_${it.reminder.id}" }) { status ->
                                ReminderCard(
                                    status = status,
                                    onDone = { onMarkReminderDone(status.reminder) },
                                    onEdit = { onEditReminder(status.reminder) },
                                    onDelete = { onDeleteReminder(status.reminder) }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    val openIssues = state.issues.filter { !it.isResolved }
                    val resolvedIssues = state.issues.filter { it.isResolved }

                    if (state.issues.isEmpty()) {
                        item {
                            EmptyNxState(
                                icon = Icons.Rounded.WarningAmber,
                                title = "Todo en orden",
                                message = "Registra ruidos, desgastes o detalles pendientes para no olvidarlos hasta resolverlos.",
                                actionLabel = "Reportar incidencia",
                                onAction = onAddIssue
                            )
                        }
                    } else {
                        if (openIssues.isNotEmpty()) {
                            item { GroupCaption("Abiertas (${openIssues.size})") }
                            items(openIssues, key = { "iss_${it.id}" }) { issue ->
                                IssueCard(
                                    issue = issue,
                                    onToggleResolved = { onToggleIssueResolved(issue) },
                                    onEdit = { onEditIssue(issue) },
                                    onDelete = { onDeleteIssue(issue) }
                                )
                            }
                        }
                        if (resolvedIssues.isNotEmpty()) {
                            item { GroupCaption("Resueltas (${resolvedIssues.size})") }
                            items(resolvedIssues, key = { "iss_${it.id}" }) { issue ->
                                IssueCard(
                                    issue = issue,
                                    onToggleResolved = { onToggleIssueResolved(issue) },
                                    onEdit = { onEditIssue(issue) },
                                    onDelete = { onDeleteIssue(issue) }
                                )
                            }
                        }
                    }
                }

                else -> {
                    if (state.serviceLogs.isEmpty()) {
                        item {
                            EmptyNxState(
                                icon = Icons.Rounded.Build,
                                title = "Sin servicios registrados",
                                message = "Aquí quedará tu historial de aceite, balatas, cadena y comprobantes, para que no dependas de tu memoria.",
                                actionLabel = "Registrar servicio",
                                onAction = onAddService
                            )
                        }
                    } else {
                        items(state.serviceLogs, key = { "svc_${it.id}" }) { log ->
                            ServiceHistoryCard(
                                log = log,
                                onEdit = { onEditService(log) },
                                onDelete = { onDeleteService(log) },
                                onViewReceipt = onViewReceiptImage
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderGroupHeader(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onAdd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = title.uppercase(java.util.Locale.forLanguageTag("es")),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                ),
                color = TextSecondary
            )
        }
        Surface(
            shape = CircleShape,
            color = NxBlueSoft,
            onClick = onAdd,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 14.dp)
            ) {
                Text("+ Agregar", style = MaterialTheme.typography.labelLarge, color = NxBlue)
            }
        }
    }
}

@Composable
private fun ReminderCard(
    status: ReminderStatus,
    onDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val r = status.reminder
    val statusLabel = when (status.urgency.name) {
        "OVERDUE" -> "Vencido"
        "DUE_SOON" -> "Próximo"
        "INSPECTION" -> "Próximo"
        else -> if (r.lastDoneKm != null || r.lastDoneDateMillis != null) "Realizado" else "Próximo"
    }
    val (uTint, uBg) = statusColorsFor(
        when (statusLabel) {
            "Vencido" -> "Vencido"
            "Realizado" -> "Al día"
            else -> "Pendiente"
        }
    )
    val lastDoneText = when {
        r.lastDoneKm != null && r.lastDoneDateMillis != null ->
            "Última vez: ${Formatters.date(r.lastDoneDateMillis)} · ${Formatters.kmInt(r.lastDoneKm)}"
        r.lastDoneKm != null -> "Última vez a los ${Formatters.kmInt(r.lastDoneKm)}"
        r.lastDoneDateMillis != null -> "Última vez el ${Formatters.date(r.lastDoneDateMillis)}"
        else -> "Aún no registras la última vez"
    }
    val detailText = when {
        status.remainingKm != null -> {
            if (status.remainingKm < 0) "Vencido por ${Formatters.kmInt(-status.remainingKm)}"
            else "Faltan ${Formatters.kmInt(status.remainingKm)}"
        }
        status.remainingDays != null -> {
            if (status.remainingDays < 0) "Venció hace ${-status.remainingDays} días"
            else "En ${status.remainingDays} días"
        }
        r.type == ReminderType.INSPECTION.name -> "Revisión visual recomendada"
        else -> "Activo"
    }

    NxCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = r.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (r.isExample) ExampleBadge()
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = detailText + (r.nextDueKm?.let { " · Meta ${Formatters.kmInt(it)}" } ?: "") + "\n" + lastDoneText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(label = statusLabel, tint = uTint, backgroundColor = uBg)
        }
        if (r.notes.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(text = r.notes, style = MaterialTheme.typography.labelMedium, color = TextTertiary)
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(thickness = 0.5.dp, color = GroupDivider)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = NxMintSoft,
                onClick = onDone,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = NxMint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "Ya lo realicé",
                        style = MaterialTheme.typography.labelLarge,
                        color = NxMint
                    )
                }
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Editar recordatorio", tint = TextSecondary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar recordatorio", tint = NxRed.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

@Composable
private fun IssueCard(
    issue: IssueEntity,
    onToggleResolved: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val sev = runCatching { IssueSeverity.valueOf(issue.severity) }.getOrDefault(IssueSeverity.LOW)
    val (sTint, sBg) = when {
        issue.isResolved -> NxMint to NxMintSoft
        sev == IssueSeverity.HIGH -> NxRed to NxRedSoft
        sev == IssueSeverity.MEDIUM -> NxCyan to NxCyanSoft
        else -> NxIndigo to NxIndigoSoft
    }

    NxCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleResolved,
                modifier = Modifier.testTag("toggle_issue_${issue.id}")
            ) {
                Icon(
                    imageVector = if (issue.isResolved) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (issue.isResolved) "Marcar como abierta" else "Marcar como resuelta",
                    tint = if (issue.isResolved) NxMint else TextTertiary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = issue.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (issue.isResolved) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (issue.isResolved) TextSecondary else TextPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (issue.isExample) ExampleBadge()
                }
                Text(
                    text = "${Formatters.date(issue.dateMillis)} · ${Formatters.km(issue.odometerKm)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            StatusPill(
                label = if (issue.isResolved) "Resuelta" else sev.label,
                tint = sTint,
                backgroundColor = sBg
            )
        }
        if (issue.notes.isNotBlank()) {
            Text(
                text = issue.notes,
                style = MaterialTheme.typography.labelMedium,
                color = TextTertiary,
                modifier = Modifier.padding(start = 48.dp, top = 4.dp)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Editar incidencia", tint = TextSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar incidencia", tint = NxRed.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ServiceHistoryCard(
    log: ServiceLogEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onViewReceipt: (String) -> Unit
) {
    NxCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = log.parts.ifBlank { "Servicio general" },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (log.isExample) ExampleBadge()
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${Formatters.date(log.dateMillis)} · ${Formatters.km(log.odometerKm)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                if (log.serviceType.isNotBlank() && log.serviceType != log.parts) {
                    Text(
                        text = log.serviceType,
                        style = MaterialTheme.typography.labelMedium,
                        color = NxBlue
                    )
                }
                val pressureLines = listOfNotNull(
                    tirePressureLine("Delantera", log.tireFrontBeforePsi, log.tireFrontAfterPsi),
                    tirePressureLine("Trasera", log.tireRearBeforePsi, log.tireRearAfterPsi)
                )
                pressureLines.forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                if (log.shopName.isNotBlank()) {
                    Text(
                        text = log.shopName,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextTertiary
                    )
                }
            }
            Text(
                text = Formatters.currency(log.cost),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).tabular(),
                color = TextPrimary
            )
        }
        if (log.notes.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = log.notes,
                style = MaterialTheme.typography.labelMedium,
                color = TextTertiary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!log.receiptImagePath.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = TextPrimary.copy(alpha = 0.06f),
                onClick = { onViewReceipt(log.receiptImagePath) }
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = File(log.receiptImagePath),
                        contentDescription = "Comprobante del servicio",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Rounded.Receipt, contentDescription = null, tint = NxBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ver comprobante", style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = NxBlue)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Editar servicio", tint = TextSecondary, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar servicio", tint = NxRed.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
            }
        }
    }
}


private fun tirePressureLine(label: String, before: Double?, after: Double?): String? = when {
    before != null && after != null -> {
        val diff = after - before
        val sign = if (diff > 0) "+" else ""
        "$label: ${Formatters.plainNumber(before)} → ${Formatters.plainNumber(after)} psi ($sign${Formatters.plainNumber(diff)})"
    }
    after != null -> "$label: ${Formatters.plainNumber(after)} psi después"
    before != null -> "$label: ${Formatters.plainNumber(before)} psi antes"
    else -> null
}
