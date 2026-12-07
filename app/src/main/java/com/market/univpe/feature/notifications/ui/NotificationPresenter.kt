package com.market.univpe.feature.notifications.ui

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import com.market.univpe.MainActivity
import com.market.univpe.R
import com.market.univpe.feature.notifications.domain.models.PushPayload
import com.market.univpe.feature.notifications.domain.models.PushType

/** Construye y muestra las notificaciones del sistema. */
object NotificationPresenter {

    /** Extras del Intent: qué abrir al tocar (los lee PendingNotificationNavigation). */
    const val EXTRA_ORDER_ID = "extra_order_id"
    const val EXTRA_PUSH_TYPE = "extra_push_type"

    /** Máximo de mensajes listados en la notificación de un chat. */
    private const val MAX_CHAT_MESSAGES = 6

    fun show(context: Context, payload: PushPayload) {
        // Android 13+: sin permiso no se puede notificar (y notify() lanzaría SecurityException)
        if (!canPostNotifications(context)) return

        val channelId = when (payload.type) {
            PushType.CHAT_MESSAGE -> NotificationChannels.CHAT_MESSAGES
            PushType.ORDER_REQUEST, PushType.GENERIC -> NotificationChannels.ORDER_REQUESTS
        }

        // Al tocar: abre la app y PendingNotificationNavigation lleva al destino.
        // SINGLE_TOP: si la app ya está abierta, reutiliza MainActivity (llega a onNewIntent)
        // en vez de recrearla y perder la pantalla actual.
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_PUSH_TYPE, payload.type.value)
            payload.orderId?.let { putExtra(EXTRA_ORDER_ID, it) }
        }
        val notificationId = notificationIdFor(payload)
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setStyle(
                if (payload.type == PushType.CHAT_MESSAGE) chatStyle(context, notificationId, payload)
                else NotificationCompat.BigTextStyle().bigText(payload.body)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(
                if (payload.type == PushType.CHAT_MESSAGE) NotificationCompat.CATEGORY_MESSAGE
                else NotificationCompat.CATEGORY_EVENT
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    /**
     * Chat como lista de mensajes ("Juan: hola", "Juan: ¿sigue disponible?").
     *
     * Cada push trae UN mensaje y la app puede estar cerrada entre uno y otro, así que el
     * historial se guarda en la propia notificación: se leen los mensajes de la que ya está
     * en la bandeja, se agrega el nuevo y se conservan los últimos [MAX_CHAT_MESSAGES].
     * Al abrir el chat la notificación se borra, así la lista vuelve a empezar de cero.
     */
    private fun chatStyle(
        context: Context,
        notificationId: Int,
        payload: PushPayload
    ): NotificationCompat.MessagingStyle {
        val previousMessages = activeNotification(context, notificationId)
            ?.let { NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(it) }
            ?.messages
            .orEmpty()
        val sender = Person.Builder()
            .setName(payload.senderName ?: payload.title)
            .build()

        // Variable local en vez de `.apply {}`: NotificationCompat.Style tiene su propio
        // método apply(...) y Kotlin lo prioriza sobre la función de extensión.
        val style = NotificationCompat.MessagingStyle(Person.Builder().setName("Tú").build())
        // Título = producto del pedido; cada línea muestra "Remitente: mensaje"
        payload.conversationTitle?.let {
            style.setConversationTitle(it)
            style.setGroupConversation(true)
        }
        previousMessages.takeLast(MAX_CHAT_MESSAGES - 1).forEach { style.addMessage(it) }
        style.addMessage(payload.body, System.currentTimeMillis(), sender)
        return style
    }

    /** La notificación con ese ID que sigue en la bandeja, si existe. */
    private fun activeNotification(context: Context, notificationId: Int): Notification? =
        context.getSystemService(NotificationManager::class.java)
            ?.activeNotifications
            ?.firstOrNull { it.id == notificationId }
            ?.notification

    /** Quita de la bandeja la notificación del chat de un pedido (al abrir ese chat). */
    fun cancelChatNotification(context: Context, orderId: String) {
        NotificationManagerCompat.from(context)
            .cancel(notificationIdFor(orderId, PushType.CHAT_MESSAGE))
    }

    private fun notificationIdFor(payload: PushPayload): Int =
        notificationIdFor(payload.orderId ?: payload.title, payload.type)

    /**
     * Mismo pedido + mismo tipo => mismo ID: un chat activo reemplaza su notificación
     * anterior en vez de llenar la bandeja con una por mensaje.
     */
    private fun notificationIdFor(key: String, type: PushType): Int =
        key.hashCode() * 31 + type.ordinal
}
