package com.market.univpe.feature.chatbot.data.repositories

import com.market.univpe.feature.chatbot.data.datasources.ChatbotSessionStore
import com.market.univpe.feature.chatbot.domain.models.ActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatTurn
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotSessionRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.StateFlow

@Singleton
class ChatbotSessionRepositoryImpl @Inject constructor(
    private val store: ChatbotSessionStore
) : ChatbotSessionRepository {

    override fun observeMessages(uid: String): StateFlow<List<ChatMessage>> =
        store.observeMessages(uid)

    override fun getMessages(uid: String): List<ChatMessage> =
        store.getMessages(uid)

    override fun append(uid: String, message: ChatMessage) =
        store.append(uid, message)

    override fun clear(uid: String) =
        store.clear(uid)

    override fun history(uid: String): List<ChatTurn> =
        store.historyForLlm(uid)

    override fun getCachedOrders(uid: String, nowMillis: Long): List<ActiveOrderSummary>? =
        store.getCachedOrders(uid, nowMillis)

    override fun putCachedOrders(uid: String, orders: List<ActiveOrderSummary>, nowMillis: Long) =
        store.putCachedOrders(uid, orders, nowMillis)
}
