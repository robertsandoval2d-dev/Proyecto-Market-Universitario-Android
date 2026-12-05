package com.market.univpe.feature.chatbot.data.datasources

import com.market.univpe.feature.chatbot.domain.models.ActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatTurn
import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Singleton
class ChatbotSessionStore @Inject constructor() {

    private data class CachedOrdersEntry(
        val orders: List<ActiveOrderSummary>,
        val cachedAtMillis: Long
    )

    private val lock = Any()
    private val flowsByUid = HashMap<String, MutableStateFlow<List<ChatMessage>>>()
    private val ordersCacheByUid = HashMap<String, CachedOrdersEntry>()

    fun observeMessages(uid: String): StateFlow<List<ChatMessage>> {
        val key = normalizeUid(uid)
        return synchronized(lock) {
            flowsByUid.getOrPut(key) { MutableStateFlow(emptyList()) }.asStateFlow()
        }
    }

    fun getMessages(uid: String): List<ChatMessage> {
        return observeMessages(uid).value
    }

    fun append(uid: String, message: ChatMessage) {
        val key = normalizeUid(uid)
        val flow = synchronized(lock) {
            flowsByUid.getOrPut(key) { MutableStateFlow(emptyList()) }
        }
        flow.update { current ->
            (current + message).takeLast(ChatbotPolicy.SESSION_MAX_MESSAGES)
        }
    }

    fun clear(uid: String) {
        val key = normalizeUid(uid)
        synchronized(lock) {
            flowsByUid[key]?.value = emptyList()
            ordersCacheByUid.remove(key)
        }
    }

    fun historyForLlm(uid: String): List<ChatTurn> {
        return getMessages(uid)
            .asSequence()
            .filter { it.includeInHistory && !it.isError && it.text.isNotBlank() }
            .toList()
            .takeLast(ChatbotPolicy.HISTORY_MAX_MESSAGES)
            .map { msg ->
                ChatTurn(
                    role = msg.role,
                    text = msg.text.trim().take(ChatbotPolicy.HISTORY_MAX_CHARS_PER_MESSAGE)
                )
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
            ordersCacheByUid[key] = CachedOrdersEntry(
                orders = orders,
                cachedAtMillis = nowMillis
            )
        }
    }

    private fun normalizeUid(uid: String): String = uid.ifBlank { ANONYMOUS_UID }

    companion object {
        private const val ANONYMOUS_UID = "_anonymous_"
    }
}
