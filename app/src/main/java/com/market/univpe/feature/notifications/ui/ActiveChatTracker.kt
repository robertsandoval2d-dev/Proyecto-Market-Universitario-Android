package com.market.univpe.feature.notifications.ui

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Recuerda qué chat de pedido está VISIBLE en pantalla en este momento.
 *
 * Lo actualiza OrderChatScreen (al entrar/salir o al minimizar la app) y lo consulta
 * MarketMessagingService para no notificar mensajes de un chat que el usuario ya está viendo.
 * Ambos viven en el mismo proceso, así que comparten este objeto en memoria.
 */
object ActiveChatTracker {

    private val _activeOrderId = MutableStateFlow<String?>(null)
    val activeOrderId: StateFlow<String?> = _activeOrderId.asStateFlow()

    fun onChatVisible(orderId: String) {
        _activeOrderId.value = orderId
    }

    /** Solo limpia si sigue siendo el mismo chat (evita borrar el de una pantalla nueva). */
    fun onChatHidden(orderId: String) {
        _activeOrderId.update { current -> if (current == orderId) null else current }
    }

    fun isChatVisible(orderId: String?): Boolean =
        orderId != null && _activeOrderId.value == orderId
}
