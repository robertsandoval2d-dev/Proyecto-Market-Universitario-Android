package com.market.univpe.feature.chatbot.data.datasources

import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.models.ActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.ChatCard
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatRole
import com.market.univpe.feature.chatbot.domain.models.ChatSession
import com.market.univpe.feature.chatbot.domain.models.ChatTurn
import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Sesión del chatbot en memoria, por usuario. Se limpia al cerrar sesión
 * (ver [ChatbotAuthSessionCleaner]) y desde "Limpiar conversación".
 */
@Singleton
class ChatbotSessionStore @Inject constructor() {

    private data class CachedOrdersEntry(
        val orders: List<ActiveOrderSummary>,
        val cachedAtMillis: Long
    )

    private val lock = Any()
    private val sessionsByUid = HashMap<String, MutableStateFlow<ChatSession>>()
    private val turnsByUid = HashMap<String, List<ChatTurn>>()
    private val ordersCacheByUid = HashMap<String, CachedOrdersEntry>()

    fun observeSession(uid: String): StateFlow<ChatSession> = flowFor(uid).asStateFlow()

    fun getSession(uid: String): ChatSession = flowFor(uid).value

    fun appendMessage(
        uid: String,
        message: ChatMessage,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        flowFor(uid).update { session ->
            val updated = (session.messages + message).takeLast(ChatbotPolicy.SESSION_MAX_MESSAGES)
            session.copy(messages = scrubExpiredPins(updated, nowMillis))
        }
    }

    fun setDraft(uid: String, draft: ProductDraft, publishFlowActive: Boolean) {
        flowFor(uid).update { it.copy(draft = draft, publishFlowActive = publishFlowActive) }
    }

    fun markDraftCardOpened(uid: String, messageId: String) {
        flowFor(uid).update { session ->
            session.copy(
                messages = session.messages.map { message ->
                    if (message.id != messageId) {
                        message
                    } else {
                        message.copy(
                            cards = message.cards.map { card ->
                                if (card is ChatCard.DraftReady) card.copy(isOpened = true) else card
                            }
                        )
                    }
                }
            )
        }
    }

    fun commitTurn(uid: String, userText: String, assistantText: String) {
        val user = userText.trim().take(ChatbotPolicy.HISTORY_MAX_CHARS_PER_MESSAGE)
        val assistant = assistantText.trim().take(ChatbotPolicy.HISTORY_MAX_CHARS_PER_MESSAGE)
        if (user.isEmpty() || assistant.isEmpty()) return // un turno incompleto no entra

        val key = normalizeUid(uid)
        synchronized(lock) {
            val updated = turnsByUid[key].orEmpty() +
                ChatTurn(ChatRole.USER, user) +
                ChatTurn(ChatRole.ASSISTANT, assistant)
            turnsByUid[key] = updated.takeLast(ChatbotPolicy.HISTORY_MAX_TURNS * 2)
        }
    }

    fun history(uid: String): List<ChatTurn> {
        val key = normalizeUid(uid)
        return synchronized(lock) { turnsByUid[key].orEmpty() }
    }

    fun clear(uid: String) {
        val key = normalizeUid(uid)
        synchronized(lock) {
            sessionsByUid[key]?.value = ChatSession()
            turnsByUid.remove(key)
            ordersCacheByUid.remove(key)
        }
    }

    fun getCachedOrders(uid: String, nowMillis: Long): List<ActiveOrderSummary>? {
        val key = normalizeUid(uid)
        return synchronized(lock) {
            val entry = ordersCacheByUid[key] ?: return@synchronized null
            if (nowMillis - entry.cachedAtMillis <= ChatbotPolicy.ORDERS_CACHE_TTL_MS) {
                entry.orders
            } else {
                ordersCacheByUid.remove(key)
                null
            }
        }
    }

    fun putCachedOrders(uid: String, orders: List<ActiveOrderSummary>, nowMillis: Long) {
        val key = normalizeUid(uid)
        synchronized(lock) {
            ordersCacheByUid[key] = CachedOrdersEntry(orders = orders, cachedAtMillis = nowMillis)
        }
    }

    private fun flowFor(uid: String): MutableStateFlow<ChatSession> {
        val key = normalizeUid(uid)
        return synchronized(lock) {
            sessionsByUid.getOrPut(key) { MutableStateFlow(ChatSession()) }
        }
    }

    /** Retira de memoria los PIN de tarjetas cuyo plazo de visibilidad ya venció. */
    private fun scrubExpiredPins(messages: List<ChatMessage>, nowMillis: Long): List<ChatMessage> {
        return messages.map { message ->
            if (message.cards.none { it is ChatCard.ActiveOrders && needsScrub(it, nowMillis) }) {
                message
            } else {
                message.copy(
                    cards = message.cards.map { card ->
                        if (card is ChatCard.ActiveOrders && needsScrub(card, nowMillis)) {
                            card.copy(
                                items = card.items.map { order ->
                                    if (order.pin == null) order else order.copy(pin = null, pinHidden = true)
                                }
                            )
                        } else {
                            card
                        }
                    }
                )
            }
        }
    }

    private fun needsScrub(card: ChatCard.ActiveOrders, nowMillis: Long): Boolean =
        nowMillis >= card.pinsVisibleUntilMillis && card.items.any { it.pin != null }

    private fun normalizeUid(uid: String): String = uid.ifBlank { ANONYMOUS_UID }

    companion object {
        private const val ANONYMOUS_UID = "_anonymous_"
    }
}
