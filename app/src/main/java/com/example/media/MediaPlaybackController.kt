package com.example.media

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent

data class MediaPlaybackSnapshot(
    val title: String? = null,
    val artist: String? = null,
    val artwork: Bitmap? = null,
    val isPlaying: Boolean = false,
    val hasActiveSession: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val listenerEnabled: Boolean = false
)

/**
 * Control multimedia estrictamente local.
 * - Sin permiso de Acceso a notificaciones: funciona mediante `AudioManager` mostrando
 *   "Reproduciendo audio" o "Sin reproducción" con controles Anterior / Play-Pausa / Siguiente.
 * - Con permiso opcional activo (`CopilotoMediaListenerService`): consulta `MediaSessionManager`
 *   localmente para mostrar título, artista, carátula y barra de progreso cuando estén disponibles.
 */
object MediaPlaybackController {
    const val NOTIFICATION_LISTENER_EXPLANATION =
        "Solo para ver qué canción suena, no leemos tus mensajes"

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabledListeners = runCatching {
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        }.getOrNull().orEmpty()
        if (enabledListeners.isBlank()) return false
        val expected = ComponentName(context, CopilotoMediaListenerService::class.java)
        return enabledListeners.split(":").any { entry ->
            val cn = ComponentName.unflattenFromString(entry)
            cn == expected || entry.contains(expected.className)
        }
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun readSnapshot(context: Context): MediaPlaybackSnapshot {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val musicActive = audioManager?.isMusicActive == true
        val listenerEnabled = isNotificationListenerEnabled(context)

        if (!listenerEnabled) {
            return MediaPlaybackSnapshot(
                isPlaying = musicActive,
                hasActiveSession = musicActive,
                listenerEnabled = false
            )
        }

        val controller = findActiveController(context)
        if (controller == null) {
            return MediaPlaybackSnapshot(
                isPlaying = musicActive,
                hasActiveSession = musicActive,
                listenerEnabled = true
            )
        }

        val meta = controller.metadata
        val state = controller.playbackState
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val playing = state?.state == PlaybackState.STATE_PLAYING
        val rawPos = state?.position?.coerceAtLeast(0L) ?: 0L
        val computedPos = if (playing && state != null && state.lastPositionUpdateTime > 0L) {
            val delta = (SystemClock.elapsedRealtime() - state.lastPositionUpdateTime).coerceAtLeast(0L)
            (rawPos + (delta * state.playbackSpeed).toLong()).coerceAtLeast(0L)
        } else {
            rawPos
        }
        val clampedPos = if (durationMs > 0L) computedPos.coerceIn(0L, durationMs) else 0L

        return MediaPlaybackSnapshot(
            title = title?.trim()?.takeIf { it.isNotEmpty() },
            artist = artist?.trim()?.takeIf { it.isNotEmpty() },
            artwork = art,
            isPlaying = playing || musicActive,
            hasActiveSession = true,
            positionMs = clampedPos,
            durationMs = durationMs,
            listenerEnabled = true
        )
    }

    fun skipPrevious(context: Context) {
        val controller = if (isNotificationListenerEnabled(context)) findActiveController(context) else null
        if (controller != null) {
            runCatching { controller.transportControls.skipToPrevious(); return }
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun togglePlayPause(context: Context, currentlyPlaying: Boolean) {
        val controller = if (isNotificationListenerEnabled(context)) findActiveController(context) else null
        if (controller != null) {
            runCatching {
                if (currentlyPlaying) controller.transportControls.pause()
                else controller.transportControls.play()
                return
            }
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun skipNext(context: Context) {
        val controller = if (isNotificationListenerEnabled(context)) findActiveController(context) else null
        if (controller != null) {
            runCatching { controller.transportControls.skipToNext(); return }
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    private fun findActiveController(context: Context): MediaController? = runCatching {
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            ?: return@runCatching null
        val component = ComponentName(context, CopilotoMediaListenerService::class.java)
        val controllers = manager.getActiveSessions(component)
        controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PAUSED }
            ?: controllers.firstOrNull()
    }.getOrNull()

    private fun dispatchMediaKey(context: Context, keyCode: Int) {
        runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val now = SystemClock.uptimeMillis()
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }
}
