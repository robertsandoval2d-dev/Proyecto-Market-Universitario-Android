package com.market.univpe.feature.chatbot.domain.repositories

import com.market.univpe.feature.chatbot.domain.models.ActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatTurn
import kotlinx.coroutines.flow.StateFlow

interface ChatbotSessionRepository {
    fun observeMessages(uid: String): StateFlow<List<ChatMessage>>
    fun getMessages(uid: String): List<ChatMessage>
    fun append(uid: String, message: ChatMessage)
    fun clear(uid: String)
    fun history(uid: String): List<ChatTurn>
    fun getCachedOrders(uid: String, nowMillis: Long): List<ActiveOrderSummary>?
    fun putCachedOrders(uid: String, orders: List<ActiveOrderSummary>, nowMillis: Long)
}
