package com.market.univpe.feature.chatbot.domain.policy

import com.market.univpe.feature.chatbot.domain.repositories.ChatbotUsageRepository
import java.util.concurrent.ConcurrentHashMap

/** Repositorio de uso en memoria para pruebas. */
class FakeChatbotUsageRepository : ChatbotUsageRepository {
    private val counts = ConcurrentHashMap<String, Int>()

    private fun key(uid: String, dateKey: String) = "$uid|$dateKey"

    override fun getDailyCount(uid: String, dateKey: String): Int = counts[key(uid, dateKey)] ?: 0

    override fun increment(uid: String, dateKey: String): Int =
        counts.merge(key(uid, dateKey), 1) { a, b -> a + b } ?: 1

    override fun decrement(uid: String, dateKey: String): Int {
        val next = (getDailyCount(uid, dateKey) - 1).coerceAtLeast(0)
        counts[key(uid, dateKey)] = next
        return next
    }
}
