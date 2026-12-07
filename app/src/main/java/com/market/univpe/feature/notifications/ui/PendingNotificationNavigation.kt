package com.market.univpe.feature.notifications.ui

import android.content.Intent
import com.market.univpe.feature.notifications.domain.models.PushPayload
import com.market.univpe.feature.notifications.domain.models.PushType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** A dónde debe llevar una notificación tocada. */
sealed interface NotificationTarget {
    /** Mensaje de chat: abrir el chat de ese pedido. */
    data class Chat(val orderId: String) : NotificationTarget

    /**
     * Nuevo pedido: abrir Pedidos > Ventas, donde el vendedor lo acepta o rechaza.
     * NO se abre el chat: el vendedor solo puede chatear tras aceptar el pedido.
     */
    data object Sales : NotificationTarget
}

/**
 * "Buzón" del deep link de notificaciones.
 *
 * MainActivity deja aquí el destino, pero NO navega: la app puede estar arrancando (Splash
 * validando sesión) o sin sesión. Cada nivel de navegación consume solo su parte cuando
 * ya está visible, así no hay carreras entre ellos:
 * 1. NavigationWrapper (NavHost raíz) consume [target] cuando el usuario está en "inicio".
 * 2. MainScreen (barra inferior) consume [openOrdersTab] y cambia a la pestaña Pedidos.
 * 3. OrdersRoute consume [selectSalesTab] y selecciona la sub-pestaña Ventas.
 */
object PendingNotificationNavigation {

    private val _target = MutableStateFlow<NotificationTarget?>(null)
    val target: StateFlow<NotificationTarget?> = _target.asStateFlow()

    private val _openOrdersTab = MutableStateFlow(false)
    val openOrdersTab: StateFlow<Boolean> = _openOrdersTab.asStateFlow()

    private val _selectSalesTab = MutableStateFlow(false)
    val selectSalesTab: StateFlow<Boolean> = _selectSalesTab.asStateFlow()

    /** Lee el destino del Intent de la notificación (si lo trae) y lo deja pendiente. */
    fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val orderId = intent.getStringExtra(NotificationPresenter.EXTRA_ORDER_ID)
            // Push "notification" mostrado por el sistema: los datos llegan como extras planos
            ?: intent.getStringExtra(PushPayload.KEY_ORDER_ID)
        val type = PushType.fromValue(
            intent.getStringExtra(NotificationPresenter.EXTRA_PUSH_TYPE)
                ?: intent.getStringExtra(PushPayload.KEY_TYPE)
        )

        _target.value = when {
            type == PushType.ORDER_REQUEST -> NotificationTarget.Sales
            !orderId.isNullOrBlank() -> NotificationTarget.Chat(orderId)
            else -> return
        }

        // Evita repetir la navegación si el Intent se vuelve a procesar (p. ej. al recrear la Activity)
        intent.removeExtra(NotificationPresenter.EXTRA_ORDER_ID)
        intent.removeExtra(NotificationPresenter.EXTRA_PUSH_TYPE)
        intent.removeExtra(PushPayload.KEY_ORDER_ID)
        intent.removeExtra(PushPayload.KEY_TYPE)
    }

    /** Nivel 1 (raíz): marca el destino como atendido, solo si sigue siendo el mismo. */
    fun consumeTarget(target: NotificationTarget) {
        _target.update { current -> if (current == target) null else current }
        if (target == NotificationTarget.Sales) {
            // Encadena los siguientes niveles
            _openOrdersTab.value = true
            _selectSalesTab.value = true
        }
    }

    /** Nivel 2 (barra inferior de MainScreen). */
    fun consumeOpenOrdersTab() {
        _openOrdersTab.value = false
    }

    /** Nivel 3 (OrdersScreen). */
    fun consumeSelectSalesTab() {
        _selectSalesTab.value = false
    }
}
