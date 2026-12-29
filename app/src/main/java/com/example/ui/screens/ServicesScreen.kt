package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.domain.ReminderUrgency
import com.example.ui.components.EmptyNxState
import com.example.ui.components.ExampleBadge
import com.example.ui.components.ExampleBanner
import com.example.ui.components.GroupCaption
import com.example.ui.components.NxConnectedSegmentedBar
import com.example.ui.components.NxExtendedFab
import com.example.ui.components.NxScallopedBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.components.serviceIconFor
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.LocalNxSemanticColors
import com.example.ui.theme.tabular
import java.io.File
import java.util.Locale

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
    val scheme = MaterialTheme.colorScheme
    var selectedSegment by remember { mutableIntStateOf(0) } // 0=Próximos, 1=Incidencias, 2=Historial

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = rememberLoggedLazyListState("servicios"),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 188.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Encabezado limpio (sin botón + duplicado arriba)
            item {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = "Servicios",
                        style = MaterialTheme.typography.displayMedium,
                        color = scheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Mantenimiento e incidencias",
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant
                    )
                }
            }

            if (state.hasExampleData) {
                item { ExampleBanner(onClearExamples = onClearExamples) }
            }

            // 2. Connected Button Group sin bordes
            item {
                NxConnectedSegmentedBar(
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
                                ReminderSectionLabel(
                                    title = "Por kilometraje",
                                    icon = Icons.Rounded.Speed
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
                                ReminderSectionLabel(
                                    title = "Por tiempo",
                                    icon = Icons.Rounded.CalendarToday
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
                                ReminderSectionLabel(
                                    title = "Por inspección",
                                    icon = Icons.Rounded.Checklist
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

        // 5. Acción principal única: Extended FAB + Agregar flotando arriba a la derecha sobre el dock
        NxExtendedFab(
            text = "Agregar",
            icon = Icons.Rounded.Add,
            onClick = {
                when (selectedSegment) {
                    0 -> onAddReminder(ReminderType.KM)
                    1 -> onAddIssue()
                    else -> onAddService()
                }
            },
            testTag = "services_add_button",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 104.dp)
        )
    }
}

/** Cabecera de sección limpia (sin botón + Agregar duplicado). */
@Composable
private fun ReminderSectionLabel(
    title: String,
    icon: ImageVector
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title.uppercase(Locale.forLanguageTag("es")),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp
            ),
            color = scheme.onSurfaceVariant
        )
    }
}

private fun nbspKm(formatted: String): String = formatted.replace(" km", "\u00A0km")

@Composable
private fun ReminderCard(
    status: ReminderStatus,
    onDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current
    val r = status.reminder
    val isOverdue = status.urgency == ReminderUrgency.OVERDUE
    val isRealized = status.urgency == ReminderUrgency.OK && (r.lastDoneKm != null || r.lastDoneDateMillis != null)

    val statusLabel = when {
        isOverdue -> "Vencido"
        isRealized -> "Realizado"
        else -> "Próximo"
    }

    val progressFraction = when {
        isOverdue -> 1f
        status.remainingKm != null && (r.intervalKm ?: 0.0) > 0.0 -> {
            val interval = r.intervalKm!!
            ((interval - status.remainingKm) / interval).toFloat().coerceIn(0.08f, 1f)
        }
        status.remainingDays != null && (r.intervalDays ?: 0) > 0 -> {
            val interval = r.intervalDays!!.toFloat()
            ((interval - status.remainingDays) / interval).coerceIn(0.08f, 1f)
        }
        else -> 0.25f
    }

    val lastDoneText = when {
        r.lastDoneKm != null && r.lastDoneDateMillis != null ->
            "Última vez: ${Formatters.date(r.lastDoneDateMillis)} · ${nbspKm(Formatters.kmInt(r.lastDoneKm))}"
        r.lastDoneKm != null -> "Última vez a los ${nbspKm(Formatters.kmInt(r.lastDoneKm))}"
        r.lastDoneDateMillis != null -> "Última vez el ${Formatters.date(r.lastDoneDateMillis)}"
        else -> "Aún no registras la última vez"
    }
    val detailPrimary = when {
        status.remainingKm != null -> {
            val main = if (status.remainingKm < 0) "Vencido por ${nbspKm(Formatters.kmInt(-status.remainingKm))}"
            else "Faltan ${nbspKm(Formatters.kmInt(status.remainingKm))}"
            val meta = r.nextDueKm?.let { " · Meta ${nbspKm(Formatters.kmInt(it))}" } ?: ""
            main + meta
        }
        status.remainingDays != null -> {
            if (status.remainingDays < 0) "Venció hace ${-status.remainingDays} días"
            else "En ${status.remainingDays} días"
        }
        r.type == ReminderType.INSPECTION.name -> "Revisión visual recomendada"
        else -> "Recordatorio activo"
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainer,
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Fila superior: insignia festoneada + título + pill de estado
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NxScallopedBadge(
                    icon = serviceIconFor(r.title),
                    containerColor = when {
                        isOverdue -> semantic.errorBadgeFill
                        isRealized -> semantic.successContainer
                        else -> scheme.primaryContainer
                    },
                    contentColor = when {
                        isOverdue -> semantic.onErrorBadge
                        isRealized -> semantic.onSuccessContainer
                        else -> scheme.onPrimaryContainer
                    },
                    size = 48.dp,
                    iconSize = 23.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = r.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (r.isExample) ExampleBadge()
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = when {
                        isOverdue -> semantic.errorPillContainer
                        isRealized -> semantic.successContainer
                        else -> scheme.secondaryContainer
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isOverdue) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = semantic.onErrorSoft,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = when {
                                isOverdue -> semantic.onErrorSoft
                                isRealized -> semantic.onSuccessContainer
                                else -> scheme.onSecondaryContainer
                            },
                            maxLines = 1
                        )
                    }
                }
            }

            // Detalles sin saltos raros de "km"
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = detailPrimary,
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                    color = scheme.onSurface
                )
                Text(
                    text = lastDoneText,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = scheme.onSurfaceVariant
                )
                if (r.notes.isNotBlank()) {
                    Text(
                        text = r.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Barra de progreso lineal gruesa de puntas redondeadas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHighest)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressFraction)
                        .clip(CircleShape)
                        .background(
                            when {
                                isOverdue -> semantic.onErrorSoft
                                isRealized -> semantic.onSuccessContainer
                                else -> scheme.primary
                            }
                        )
                )
            }

            // Fila de acciones: Ya lo realicé (esmeralda) + editar y eliminar circulares (48dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = semantic.successContainer,
                    onClick = onDone,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = semantic.onSuccessContainer,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "Ya lo realicé",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = semantic.onSuccessContainer
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceContainerHigh,
                        onClick = onEdit,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Editar recordatorio",
                                tint = scheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = semantic.errorPillContainer,
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Eliminar recordatorio",
                                tint = semantic.onErrorSoft,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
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
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current
    val sev = runCatching { IssueSeverity.valueOf(issue.severity) }.getOrDefault(IssueSeverity.LOW)
    val (sTint, sBg) = when {
        issue.isResolved -> semantic.onSuccessContainer to semantic.successContainer
        sev == IssueSeverity.HIGH -> semantic.onErrorSoft to semantic.errorPillContainer
        sev == IssueSeverity.MEDIUM -> scheme.onSecondaryContainer to scheme.secondaryContainer
        else -> scheme.onPrimaryContainer to scheme.primaryContainer
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainer,
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleResolved,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("toggle_issue_${issue.id}")
                ) {
                    Icon(
                        imageVector = if (issue.isResolved) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (issue.isResolved) "Marcar como abierta" else "Marcar como resuelta",
                        tint = if (issue.isResolved) semantic.onSuccessContainer else scheme.onSurfaceVariant,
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
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (issue.isResolved) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (issue.isResolved) scheme.onSurfaceVariant else scheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (issue.isExample) ExampleBadge()
                    }
                    Text(
                        text = "${Formatters.date(issue.dateMillis)} · ${nbspKm(Formatters.km(issue.odometerKm))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    label = if (issue.isResolved) "Resuelta" else sev.label,
                    tint = sTint,
                    backgroundColor = sBg
                )
            }
            if (issue.notes.isNotBlank()) {
                Text(
                    text = issue.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 48.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHigh,
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar incidencia", tint = scheme.onSurface, modifier = Modifier.size(19.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Surface(
                    shape = CircleShape,
                    color = semantic.errorPillContainer,
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar incidencia", tint = semantic.onErrorSoft, modifier = Modifier.size(19.dp))
                    }
                }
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
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalNxSemanticColors.current

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainer,
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                NxScallopedBadge(
                    icon = serviceIconFor(log.parts.ifBlank { log.serviceType }),
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                    size = 46.dp,
                    iconSize = 22.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = log.parts.ifBlank { "Servicio general" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (log.isExample) ExampleBadge()
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${Formatters.date(log.dateMillis)} · ${nbspKm(Formatters.km(log.odometerKm))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                    if (log.serviceType.isNotBlank() && log.serviceType != log.parts) {
                        Text(
                            text = log.serviceType,
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary
                        )
                    }
                    val pressureLines = listOfNotNull(
                        tirePressureLine("Delantera", log.tireFrontBeforePsi, log.tireFrontAfterPsi),
                        tirePressureLine("Trasera", log.tireRearBeforePsi, log.tireRearAfterPsi)
                    )
                    pressureLines.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    if (log.shopName.isNotBlank()) {
                        Text(
                            text = log.shopName,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = Formatters.currency(log.cost),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                    color = scheme.onSurface
                )
            }
            if (log.notes.isNotBlank()) {
                Text(
                    text = log.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!log.receiptImagePath.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = scheme.surfaceContainerHigh,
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
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Icon(Icons.Rounded.Receipt, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Ver comprobante", style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                        Spacer(Modifier.width(8.dp))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHigh,
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar servicio", tint = scheme.onSurface, modifier = Modifier.size(19.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Surface(
                    shape = CircleShape,
                    color = semantic.errorPillContainer,
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar servicio", tint = semantic.onErrorSoft, modifier = Modifier.size(19.dp))
                    }
                }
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
