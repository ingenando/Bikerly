package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.Formatters
import com.example.media.BluetoothAudioHelper
import com.example.media.BluetoothDeviceSummary
import com.example.media.MediaPlaybackController
import com.example.media.MediaPlaybackSnapshot
import com.example.ui.theme.tabular
import kotlinx.coroutines.delay

/**
 * Estado inmutable opcional para `@Preview`, capturas y pruebas UI determinísticas.
 */
data class RiderMediaPreviewState(
    val snapshot: MediaPlaybackSnapshot,
    val connectedBtName: String? = null,
    val favoriteBtName: String? = null
)

/**
 * Reproductor de música grande Material 3 Expressive para conducción en moto:
 * - Rectángulo grande redondeado (`28.dp`) con fondo de portada suave cuando existe.
 * - Arriba: carátula, título/artista y Bluetooth (botón `"Conectar [favorito]"` si está
 *   desconectado; al conectar desaparece el botón y queda solo un icono Bluetooth pequeño).
 * - Centro: botones muy grandes (`64.dp`–`72.dp`) de Anterior / Play-Pausa / Siguiente
 *   usables con una mano, guantes y vibración.
 * - Abajo: barra ondulada Material 3 Expressive con tiempos reales de `MediaSession`
 *   (si no se conoce duración/posición, muestra pista segura sin fingir avance).
 */
@Composable
fun RiderMediaCapsule(
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 68.dp,
    previewState: RiderMediaPreviewState? = null
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme

    var snapshot by remember(previewState) {
        mutableStateOf(previewState?.snapshot ?: MediaPlaybackSnapshot())
    }
    var connectedBtName by remember(previewState) {
        mutableStateOf(previewState?.connectedBtName)
    }
    var favoriteDevice by remember(previewState) {
        mutableStateOf(
            previewState?.favoriteBtName?.let { BluetoothDeviceSummary(name = it, address = "") }
        )
    }
    var showSongPermissionDialog by remember { mutableStateOf(false) }

    if (previewState == null) {
        LaunchedEffect(context) {
            while (true) {
                snapshot = MediaPlaybackController.readSnapshot(context)
                connectedBtName = BluetoothAudioHelper.getConnectedBluetoothAudioName(context)
                favoriteDevice = BluetoothAudioHelper.getFavoriteDevice(context)
                delay(1000)
            }
        }
    }

    val btConnected = !connectedBtName.isNullOrBlank()
    val btConnectLabel = if (favoriteDevice != null) {
        "Conectar ${favoriteDevice!!.name}"
    } else {
        "Elegir audio"
    }

    val hasAudio = snapshot.isPlaying || snapshot.hasActiveSession
    val primaryTitle = when {
        snapshot.listenerEnabled && !snapshot.title.isNullOrBlank() -> snapshot.title!!
        hasAudio -> "Reproduciendo audio"
        else -> "Sin reproducción"
    }
    val secondarySubtitle = when {
        snapshot.listenerEnabled && !snapshot.artist.isNullOrBlank() -> snapshot.artist!!
        !hasAudio -> "Listo para controlar"
        !snapshot.listenerEnabled -> "Toca para activar nombre de canción"
        snapshot.isPlaying -> "Reproduciendo"
        else -> "En pausa"
    }

    val safeButtonHeight = buttonHeight.coerceAtLeast(64.dp)
    val artBitmap = snapshot.artwork

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .testTag("rider_media_capsule")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Fondo con portada suave + velado oscuro para máxima legibilidad sobre OLED
            if (artBitmap != null) {
                Image(
                    bitmap = artBitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.24f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    scheme.surfaceContainer.copy(alpha = 0.72f),
                                    scheme.surfaceContainer.copy(alpha = 0.92f)
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Fila superior: portada + canción/artista + Bluetooth (botón si falta o icono pequeño si ya conectó)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(scheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        if (artBitmap != null) {
                            Image(
                                bitmap = artBitmap.asImageBitmap(),
                                contentDescription = "Carátula",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = if (snapshot.isPlaying) scheme.primary else scheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !snapshot.listenerEnabled && previewState == null) {
                                showSongPermissionDialog = true
                            }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = primaryTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = secondarySubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    // Regla Bluetooth 1.9.2:
                    // - Desconectado -> botón visible "Conectar [favorito]" (o "Elegir audio")
                    // - Conectado -> botón desaparece y queda solo icono Bluetooth pequeño
                    if (btConnected) {
                        Surface(
                            shape = CircleShape,
                            color = scheme.primaryContainer.copy(alpha = 0.85f),
                            onClick = {
                                if (previewState == null) {
                                    BluetoothAudioHelper.openSystemAudioOutputPicker(context)
                                }
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("rider_bt_connected_icon")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.BluetoothConnected,
                                    contentDescription = "Audio Bluetooth conectado: $connectedBtName",
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = scheme.surfaceContainerHigh,
                            onClick = {
                                if (previewState == null) {
                                    BluetoothAudioHelper.openSystemAudioOutputPicker(context)
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .widthIn(max = 154.dp)
                                .testTag("rider_bt_output_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bluetooth,
                                    contentDescription = "Conectar Bluetooth",
                                    tint = scheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = btConnectLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 2. Controles muy grandes (64-72 dp) usables con una mano, guantes y vibración
                val controlsAlpha = if (hasAudio) 1f else 0.72f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(controlsAlpha),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = scheme.surfaceContainerHigh,
                        onClick = {
                            if (previewState == null && hasAudio) {
                                MediaPlaybackController.skipPrevious(context)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(safeButtonHeight)
                            .testTag("rider_media_prev")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Canción anterior",
                                tint = scheme.onSurface,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (snapshot.isPlaying) scheme.primary else scheme.primaryContainer,
                        onClick = {
                            if (previewState == null) {
                                MediaPlaybackController.togglePlayPause(context, snapshot.isPlaying)
                                if (hasAudio) {
                                    snapshot = snapshot.copy(isPlaying = !snapshot.isPlaying)
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1.35f)
                            .height(safeButtonHeight)
                            .testTag("rider_media_play_pause")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (snapshot.isPlaying) "Pausar música" else "Reproducir música",
                                tint = if (snapshot.isPlaying) scheme.onPrimary else scheme.onPrimaryContainer,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = scheme.surfaceContainerHigh,
                        onClick = {
                            if (previewState == null && hasAudio) {
                                MediaPlaybackController.skipNext(context)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(safeButtonHeight)
                            .testTag("rider_media_next")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Siguiente canción",
                                tint = scheme.onSurface,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                // 3. Barra ondulada Material 3 Expressive con tiempos reales (o estado seguro sin fingir avance)
                if (snapshot.durationMs > 0L) {
                    val fraction = (snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rider_media_progress"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        NxWavyLinearProgressIndicator(
                            progress = fraction,
                            strokeWidth = 3.5.dp,
                            amplitude = if (snapshot.isPlaying) 2.5.dp else 0.dp,
                            wavelength = 20.dp,
                            color = scheme.primary,
                            trackColor = scheme.onSurface.copy(alpha = 0.14f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = Formatters.mediaDuration(snapshot.positionMs),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.mediaDuration(snapshot.durationMs),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    // Sin duración conocida: pista plana segura, sin simular progreso falso
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rider_media_progress_unknown"),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(scheme.onSurface.copy(alpha = 0.12f))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "--:--",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = scheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                            Text(
                                text = "--:--",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = scheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSongPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showSongPermissionDialog = false },
            containerColor = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            icon = {
                NxIconBadge(
                    icon = Icons.Rounded.MusicNote,
                    tint = scheme.onPrimaryContainer,
                    backgroundColor = scheme.primaryContainer,
                    size = 48.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    text = "Mostrar nombre de canción",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Android pide acceso a notificaciones para poder consultar qué música suena. ${MediaPlaybackController.NOTIFICATION_LISTENER_EXPLANATION}. Copiloto NX nunca guarda ni envía tus mensajes a ningún servidor.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSongPermissionDialog = false
                        MediaPlaybackController.openNotificationListenerSettings(context)
                    }
                ) {
                    Text("Activar en Ajustes", color = scheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSongPermissionDialog = false }) {
                    Text("Ahora no", color = scheme.onSurfaceVariant)
                }
            }
        )
    }
}

fun openBluetoothSelector(context: Context) {
    BluetoothAudioHelper.openSystemAudioOutputPicker(context)
}
