package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TwoWheeler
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
    onResetAllData: () -> Unit
) {
    var confirmClearExamples by remember { mutableStateOf(false) }
    var confirmResetAll by remember { mutableStateOf(false) }
    var confirmLoadExamples by remember { mutableStateOf(false) }

    val bike = state.bike

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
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

            // Bike Profile Summary Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenBikeProfile,
                    testTag = "settings_bike_card"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(bike?.colorHex ?: "#2D6A4F")),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TwoWheeler,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = bike?.nickname ?: "Mi Moto",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                if (bike?.isExample == true) ExampleBadge()
                            }
                            Text(
                                text = if (bike != null) {
                                    "${bike.brand} ${bike.model} · ${bike.displacementCc} cc · ${Formatters.kmInt(bike.odometerKm)}"
                                } else {
                                    "Configura los datos de tu motocicleta"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Main Sections
            item {
                GlassGroupedSection(header = "Gestión") {
                    GroupedRow(
                        title = "Perfil de la moto",
                        subtitle = if (!bike?.plate.isNullOrBlank()) "Placa ${bike?.plate} · Tanque ${Formatters.liters(bike?.tankCapacityLiters ?: 14.0)}" else "Marca, modelo, color, placa y tanque",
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

            // Data & Privacy
            item {
                GlassGroupedSection(
                    header = "Datos y privacidad",
                    footer = "Todos tus registros y fotos se almacenan exclusivamente en el almacenamiento privado de este dispositivo. Sin cuenta, sin nube y sin rastreo."
                ) {
                    GroupedRow(
                        title = "Cargar datos de ejemplo",
                        subtitle = "Agrega registros ficticios marcados como Ejemplo",
                        leadingIcon = Icons.Rounded.AutoAwesome,
                        leadingTint = IosIndigo,
                        leadingBg = IosIndigoSoft,
                        showChevron = true,
                        onClick = { confirmLoadExamples = true },
                        testTag = "settings_load_examples_row"
                    )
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
                                text = "Respaldo automático desactivado para proteger tus documentos personales.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextTertiary
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmLoadExamples) {
        IosConfirmDialog(
            title = "Cargar datos de ejemplo",
            message = "Se agregarán cargas, servicios, viajes, gastos y documentos ficticios claramente marcados como “Ejemplo”. Tus registros reales no se borrarán.",
            confirmLabel = "Cargar",
            onConfirm = {
                confirmLoadExamples = false
                onLoadExampleData()
            },
            onDismiss = { confirmLoadExamples = false }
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
