package com.market.univpe.feature.chatbot.domain.repositories

interface ChatbotUsageRepository {
    fun getDailyCount(uid: String, dateKey: String): Int
    fun increment(uid: String, dateKey: String): Int
    fun decrement(uid: String, dateKey: String): Int
}
