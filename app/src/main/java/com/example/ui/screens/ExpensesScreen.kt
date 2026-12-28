package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.domain.ExpenseSource
import com.example.domain.Formatters
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.components.EmptyNxState
import com.example.ui.components.ExampleBadge
import com.example.ui.components.NxCard
import com.example.ui.components.GroupCaption
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryColor
import com.example.ui.components.nxOnColor
import com.example.ui.state.BikerlyUiState
import com.example.ui.theme.GroupDivider
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tabular

@Composable
fun ExpensesScreen(
    state: BikerlyUiState,
    onBack: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onAddExpense: () -> Unit,
    onEditManualExpense: (ExpenseEntity) -> Unit,
    onDeleteManualExpense: (Long) -> Unit
) {
    BackHandler { onBack() }
    val monthSummary = state.selectedMonthExpenses

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = rememberLoggedLazyListState("gastos"),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("expenses_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = TextPrimary
                        )
                    }
                    Text(
                        text = "Gastos",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Surface(
                        shape = CircleShape,
                        color = NxBlue,
                        onClick = onAddExpense,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("expenses_add_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Registrar gasto", tint = nxOnColor(NxBlue))
                        }
                    }
                }
            }

            // Month Selector
            item {
                NxCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPrevMonth) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Mes anterior", tint = NxBlue)
                        }
                        Text(
                            text = Formatters.fullMonthYear(monthSummary.year, monthSummary.monthZeroIndexed),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        IconButton(onClick = onNextMonth) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Mes siguiente", tint = NxBlue)
                        }
                    }
                }
            }

            // Donut Breakdown Card
            item {
                NxCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Resumen del mes",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(14.dp))
                    CategoryDonutChart(
                        totalsByCategory = monthSummary.byCategory,
                        total = monthSummary.total
                    )
                }
            }

            // All 7 categories table
            item {
                GroupCaption("Por categoría")
                NxCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    ExpenseCategory.entries.forEachIndexed { idx, cat ->
                        val amt = monthSummary.byCategory[cat] ?: 0.0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(categoryColor(cat))
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (amt > 0) TextPrimary else TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = Formatters.currency(amt),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold).tabular(),
                                color = if (amt > 0) TextPrimary else TextTertiary
                            )
                        }
                        if (idx < ExpenseCategory.entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 38.dp),
                                thickness = 0.5.dp,
                                color = GroupDivider
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Movimientos (${monthSummary.items.size})",
                    actionLabel = "Agregar",
                    onAction = onAddExpense
                )
            }

            if (monthSummary.items.isEmpty()) {
                item {
                    EmptyNxState(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "Sin movimientos este mes",
                        message = "La gasolina y los servicios se suman solos. Si este mes no hubo extras, no tienes que registrar nada.",
                        actionLabel = "Registrar gasto",
                        onAction = onAddExpense
                    )
                }
            } else {
                items(monthSummary.items, key = { it.id }) { item ->
                    val manualRaw = item.rawExpenseId?.let { id -> state.manualExpenses.firstOrNull { it.id == id } }
                    NxCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = if (manualRaw != null) ({ onEditManualExpense(manualRaw) }) else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(categoryColor(item.category))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (item.isExample) ExampleBadge()
                                }
                                Text(
                                    text = "${Formatters.date(item.dateMillis)} · ${item.subtitle}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = Formatters.currency(item.amount),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                                color = TextPrimary
                            )
                        }
                        if (item.source == ExpenseSource.MANUAL && manualRaw != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(onClick = { onEditManualExpense(manualRaw) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar gasto", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteManualExpense(manualRaw.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar gasto", tint = NxRed.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
