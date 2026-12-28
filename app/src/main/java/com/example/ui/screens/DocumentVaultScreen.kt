package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentEntity
import com.example.data.DocumentType
import com.example.domain.BikerlyCalculator
import com.example.domain.Formatters
import com.example.ui.components.EmptyNxState
import com.example.ui.components.rememberLoggedLazyListState
import com.example.ui.components.ExampleBadge
import com.example.ui.components.NxCard
import com.example.ui.components.StatusPill
import com.example.ui.components.nxOnColor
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.io.File

@Composable
fun DocumentVaultScreen(
    state: BikerlyUiState,
    onBack: () -> Unit,
    onAddDocument: () -> Unit,
    onEditDocument: (DocumentEntity) -> Unit,
    onDeleteDocument: (DocumentEntity) -> Unit,
    onViewImage: (String) -> Unit
) {
    BackHandler { onBack() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = rememberLoggedLazyListState("boveda"),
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("vault_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                    }
                    Text(
                        text = "Bóveda privada",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Surface(
                        shape = CircleShape,
                        color = NxBlue,
                        onClick = onAddDocument,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("vault_add_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Agregar documento", tint = nxOnColor(NxBlue))
                        }
                    }
                }
            }

            item {
                NxCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = NxMintSoft,
                    borderColor = NxMint.copy(alpha = 0.3f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = NxMint, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Tus documentos se guardan de forma local y privada dentro de la app. No se suben a la nube ni requieren permisos de galería.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            if (state.documents.isEmpty()) {
                item {
                    EmptyNxState(
                        icon = Icons.Rounded.Shield,
                        title = "Bóveda vacía",
                        message = "Guarda fotos y vigencias de tu seguro, licencia de conducir y tarjeta de circulación.",
                        actionLabel = "Agregar documento",
                        onAction = onAddDocument
                    )
                }
            } else {
                items(state.documents, key = { it.id }) { doc ->
                    val type = runCatching { DocumentType.valueOf(doc.type) }.getOrDefault(DocumentType.OTROS)
                    val (icon, tint, bg) = when (type) {
                        DocumentType.SEGURO -> Triple(Icons.Rounded.Shield, NxMint, NxMintSoft)
                        DocumentType.LICENCIA -> Triple(Icons.Rounded.Badge, NxBlue, NxBlueSoft)
                        DocumentType.TARJETA -> Triple(Icons.Rounded.DirectionsCar, NxCyan, NxCyanSoft)
                        DocumentType.OTROS -> Triple(Icons.Rounded.Description, NxIndigo, NxIndigoSoft)
                    }
                    val daysLeft = BikerlyCalculator.documentDaysUntilExpiration(doc)

                    NxCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onEditDocument(doc) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = doc.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (doc.isExample) ExampleBadge()
                                }
                                Text(
                                    text = buildString {
                                        append(type.label)
                                        if (doc.referenceNumber.isNotBlank()) append(" · ${doc.referenceNumber}")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (daysLeft != null) {
                                val (expTint, expBg, expLabel) = when {
                                    daysLeft < 0 -> Triple(NxRed, NxRedSoft, "Vencido")
                                    daysLeft <= 30 -> Triple(NxCyan, NxCyanSoft, "$daysLeft d")
                                    else -> Triple(NxMint, NxMintSoft, "Vigente")
                                }
                                StatusPill(label = expLabel, tint = expTint, backgroundColor = expBg)
                            }
                        }

                        if (doc.expiresAtMillis != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Vigencia: ${Formatters.date(doc.expiresAtMillis)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextTertiary
                            )
                        }
                        if (doc.notes.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = doc.notes,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextTertiary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!doc.imagePath.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            AsyncImage(
                                model = File(doc.imagePath),
                                contentDescription = "Imagen de ${doc.title}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onViewImage(doc.imagePath) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(onClick = { onEditDocument(doc) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar documento", tint = TextSecondary, modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = { onDeleteDocument(doc) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar documento", tint = NxRed.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
