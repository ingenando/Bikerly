package com.example.media

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Servicio opcional (apagado por defecto) utilizado exclusivamente para consultar
 * sesiones multimedia locales mediante `MediaSessionManager.getActiveSessions`.
 *
 * No lee, almacena ni transmite el contenido de notificaciones o mensajes del usuario.
 */
class CopilotoMediaListenerService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // Intencionalmente vacío: nunca leemos ni procesamos notificaciones ni mensajes.
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // Intencionalmente vacío.
    }
}
