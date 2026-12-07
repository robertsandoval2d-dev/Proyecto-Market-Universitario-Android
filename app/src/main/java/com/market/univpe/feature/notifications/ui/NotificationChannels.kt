package com.market.univpe.feature.notifications.ui

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

/**
 * Canales de notificación de la app (obligatorios desde Android 8 / API 26).
 *
 * El usuario puede silenciar cada canal por separado desde los ajustes del sistema.
 * Los IDs NO deben cambiarse una vez publicados: Android recuerda la configuración
 * que el usuario eligió para cada ID.
 */
object NotificationChannels {

    /** Mensajes nuevos en el chat de un pedido. */
    const val CHAT_MESSAGES = "chat_messages"

    /** Alguien solicitó uno de tus productos. */
    const val ORDER_REQUESTS = "order_requests"

    /** Crea (o deja igual, si ya existen) los canales. Seguro de llamar en cada arranque. */
    fun createAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(
                    CHAT_MESSAGES,
                    "Mensajes de chat",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Cuando te escriben en el chat de un pedido"
                },
                NotificationChannel(
                    ORDER_REQUESTS,
                    "Solicitudes de pedido",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Cuando alguien solicita uno de tus productos"
                }
            )
        )
    }
}
