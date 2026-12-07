package com.market.univpe.feature.chatbot.domain.repositories

import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.models.ActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatSession
import com.market.univpe.feature.chatbot.domain.models.ChatTurn
import kotlinx.coroutines.flow.StateFlow

interface ChatbotSessionRepository {
    fun observeSession(uid: String): StateFlow<ChatSession>
    fun getSession(uid: String): ChatSession

    fun appendMessage(uid: String, message: ChatMessage)
    fun setDraft(uid: String, draft: ProductDraft, publishFlowActive: Boolean)
    fun markDraftCardOpened(uid: String, messageId: String)

    /** Historial para el LLM: pares usuario/asistente confirmados. NO incluye el mensaje en curso. */
    fun history(uid: String): List<ChatTurn>

    /** Registra un turno completo; usuario y asistente entran juntos o no entran. */
    fun commitTurn(uid: String, userText: String, assistantText: String)

    fun clear(uid: String)

    fun getCachedOrders(uid: String, nowMillis: Long): List<ActiveOrderSummary>?
    fun putCachedOrders(uid: String, orders: List<ActiveOrderSummary>, nowMillis: Long)
}
