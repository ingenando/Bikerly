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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.media.BluetoothAudioHelper
import com.example.media.BluetoothDeviceSummary
import com.example.media.MediaPlaybackController
import com.example.media.MediaPlaybackSnapshot
import kotlinx.coroutines.delay

/**
 * Estado inmutable opcional para `@Preview` y pruebas UI determinísticas.
 */
data class RiderMediaPreviewState(
    val snapshot: MediaPlaybackSnapshot,
    val connectedBtName: String? = null,
    val favoriteBtName: String? = null
)

/**
 * Cápsula de música compacta estilo reproductor multimedia del sistema Android
 * con píldora de salida Bluetooth integrada en la esquina superior derecha.
 *
 * - Sin permiso opcional de Acceso a notificaciones: muestra "Reproduciendo audio" o
 *   "Sin reproducción" con controles Anterior / Play-Pausa / Siguiente funcionales.
 * - Con permiso opcional activo: muestra título, artista, carátula y barra de progreso
 *   fina cuando la app de música los expone.
 * - Sin hacks privados: tocar la píldora de salida abre el selector nativo del sistema
 *   o Ajustes de Bluetooth.
 */
@Composable
fun RiderMediaCapsule(
    modifier: Modifier = Modifier,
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
                delay(1500)
            }
        }
    }

    val btLabel = when {
        !connectedBtName.isNullOrBlank() -> connectedBtName!!
        favoriteDevice != null -> "Conectar ${favoriteDevice!!.name}"
        else -> "Elegir audio"
    }
    val btConnected = !connectedBtName.isNullOrBlank()

    val primaryTitle = when {
        snapshot.listenerEnabled && !snapshot.title.isNullOrBlank() -> snapshot.title!!
        snapshot.isPlaying || snapshot.hasActiveSession -> "Reproduciendo audio"
        else -> "Sin reproducción"
    }
    val secondarySubtitle = when {
        snapshot.listenerEnabled && !snapshot.artist.isNullOrBlank() -> snapshot.artist!!
        !snapshot.listenerEnabled && (snapshot.isPlaying || snapshot.hasActiveSession) -> "Toca para ver canción"
        !snapshot.listenerEnabled -> "Sin acceso a título · opcional"
        snapshot.isPlaying -> "Reproduciendo"
        else -> "Listo para controlar"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = scheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .testTag("rider_media_capsule")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Fila superior: carátula + título/artista + píldora Bluetooth integrada arriba a la derecha
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Carátula o icono musical
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(scheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    val art = snapshot.artwork
                    if (art != null) {
                        Image(
                            bitmap = art.asImageBitmap(),
                            contentDescription = "Carátula",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = if (snapshot.isPlaying) scheme.primary else scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                // Centro: título y artista (tocar cuando el listener está apagado ofrece explicación)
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

                // Esquina superior derecha dentro de la misma cápsula: píldora de salida de audio BT
                Surface(
                    shape = CircleShape,
                    color = if (btConnected) scheme.primaryContainer else scheme.surfaceContainerHigh,
                    onClick = {
                        if (previewState == null) {
                            BluetoothAudioHelper.openSystemAudioOutputPicker(context)
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .widthIn(max = 148.dp)
                        .testTag("rider_bt_output_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (btConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
                            contentDescription = "Salida Bluetooth",
                            tint = if (btConnected) scheme.onPrimaryContainer else scheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = btLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (btConnected) scheme.onPrimaryContainer else scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Barra de progreso delgada (solo si PlaybackState expone duración > 0)
            if (snapshot.durationMs > 0L) {
                val fraction = (snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(scheme.onSurface.copy(alpha = 0.12f))
                        .testTag("rider_media_progress")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(scheme.primary)
                    )
                }
            }

            // Controles compactos y táctiles: Anterior, Play/Pausa, Siguiente
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHigh,
                    onClick = {
                        if (previewState == null) MediaPlaybackController.skipPrevious(context)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("rider_media_prev")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Canción anterior",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = scheme.primaryContainer,
                    onClick = {
                        if (previewState == null) {
                            MediaPlaybackController.togglePlayPause(context, snapshot.isPlaying)
                            snapshot = snapshot.copy(isPlaying = !snapshot.isPlaying, hasActiveSession = true)
                        }
                    },
                    modifier = Modifier
                        .weight(1.35f)
                        .heightIn(min = 48.dp)
                        .testTag("rider_media_play_pause")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (snapshot.isPlaying) "Pausar música" else "Reproducir música",
                            tint = scheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHigh,
                    onClick = {
                        if (previewState == null) MediaPlaybackController.skipNext(context)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("rider_media_next")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Siguiente canción",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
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
                    text = "${MediaPlaybackController.NOTIFICATION_LISTENER_EXPLANATION}. Todo se procesa localmente en tu teléfono y es completamente opcional.",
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
