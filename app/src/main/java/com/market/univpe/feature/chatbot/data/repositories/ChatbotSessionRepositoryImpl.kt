package com.market.univpe.feature.chatbot.data.repositories

import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.data.datasources.ChatbotSessionStore
import com.market.univpe.feature.chatbot.domain.models.ActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatSession
import com.market.univpe.feature.chatbot.domain.models.ChatTurn
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotSessionRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.StateFlow

@Singleton
class ChatbotSessionRepositoryImpl @Inject constructor(
    private val store: ChatbotSessionStore
) : ChatbotSessionRepository {

    override fun observeSession(uid: String): StateFlow<ChatSession> =
        store.observeSession(uid)

    override fun getSession(uid: String): ChatSession =
        store.getSession(uid)

    override fun appendMessage(uid: String, message: ChatMessage) =
        store.appendMessage(uid, message)

    override fun setDraft(uid: String, draft: ProductDraft, publishFlowActive: Boolean) =
        store.setDraft(uid, draft, publishFlowActive)

    override fun markDraftCardOpened(uid: String, messageId: String) =
        store.markDraftCardOpened(uid, messageId)

    override fun history(uid: String): List<ChatTurn> =
        store.history(uid)

    override fun commitTurn(uid: String, userText: String, assistantText: String) =
        store.commitTurn(uid, userText, assistantText)

    override fun clear(uid: String) =
        store.clear(uid)

    override fun getCachedOrders(uid: String, nowMillis: Long): List<ActiveOrderSummary>? =
        store.getCachedOrders(uid, nowMillis)

    override fun putCachedOrders(uid: String, orders: List<ActiveOrderSummary>, nowMillis: Long) =
        store.putCachedOrders(uid, orders, nowMillis)
}
