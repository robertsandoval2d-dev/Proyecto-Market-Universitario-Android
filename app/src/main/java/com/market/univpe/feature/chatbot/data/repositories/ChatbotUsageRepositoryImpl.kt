package com.market.univpe.feature.chatbot.data.repositories

import com.market.univpe.feature.chatbot.data.datasources.ChatbotUsageStore
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotUsageRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatbotUsageRepositoryImpl @Inject constructor(
    private val store: ChatbotUsageStore
) : ChatbotUsageRepository {

    override fun getDailyCount(uid: String, dateKey: String): Int =
        store.getDailyCount(uid, dateKey)

    override fun increment(uid: String, dateKey: String): Int =
        store.increment(uid, dateKey)

    override fun decrement(uid: String, dateKey: String): Int =
        store.decrement(uid, dateKey)
}
