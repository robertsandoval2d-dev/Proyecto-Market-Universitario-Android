package com.market.univpe.feature.notifications.service

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.market.univpe.feature.notifications.domain.models.PushPayload
import com.market.univpe.feature.notifications.domain.models.PushType
import com.market.univpe.feature.notifications.domain.usecases.SaveFcmTokenUseCase
import com.market.univpe.feature.notifications.ui.ActiveChatTracker
import com.market.univpe.feature.notifications.ui.NotificationPresenter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Punto de entrada de FCM en la app. Android lo despierta (aunque la app esté cerrada)
 * cuando llega un push o cuando el token del dispositivo cambia.
 */
@AndroidEntryPoint
class MarketMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var saveFcmTokenUseCase: SaveFcmTokenUseCase

    // Scope ligado a la vida del servicio: se cancela en onDestroy (sin listeners huérfanos)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        serviceScope.launch {
            saveFcmTokenUseCase(token)
                .onFailure { Log.w(TAG, "No se pudo guardar el token FCM", it) }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        // 1) Mensajes "data" (los que enviarán nuestras Cloud Functions)
        val payload = PushPayload.fromData(message.data)
            // 2) Mensajes "notification" (p. ej. pruebas desde la consola de Firebase con la app abierta)
            ?: message.notification?.let { notification ->
                PushPayload(
                    type = PushType.fromValue(message.data[PushPayload.KEY_TYPE]),
                    title = notification.title ?: "Market Universitario",
                    body = notification.body.orEmpty(),
                    orderId = message.data[PushPayload.KEY_ORDER_ID]
                )
            }
            ?: return

        // Si el usuario ya está viendo ese chat, el mensaje aparece en pantalla: no notificar
        if (payload.type == PushType.CHAT_MESSAGE && ActiveChatTracker.isChatVisible(payload.orderId)) {
            return
        }

        NotificationPresenter.show(applicationContext, payload)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val TAG = "MarketMessagingService"
    }
}
