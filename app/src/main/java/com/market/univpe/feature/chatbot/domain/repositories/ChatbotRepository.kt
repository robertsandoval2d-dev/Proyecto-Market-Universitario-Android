package com.market.univpe.feature.chatbot.domain.repositories

import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.models.BotReply
import com.market.univpe.feature.chatbot.domain.models.ChatTurn

interface ChatbotRepository {
    fun isAvailable(): Boolean

    suspend fun sendMessage(
        history: List<ChatTurn>,
        userText: String,
        draft: ProductDraft?
    ): Result<BotReply>
}
