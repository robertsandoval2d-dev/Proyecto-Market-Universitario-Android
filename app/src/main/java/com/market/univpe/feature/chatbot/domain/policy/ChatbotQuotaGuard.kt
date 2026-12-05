package com.market.univpe.feature.chatbot.domain.policy

import com.market.univpe.feature.chatbot.domain.repositories.ChatbotUsageRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil

sealed interface QuotaDecision {
    data object Allowed : QuotaDecision
    data class Blocked(
        val retryAfterSeconds: Int,
        val isDaily: Boolean
    ) : QuotaDecision
}

@Singleton
class ChatbotQuotaGuard @Inject constructor(
    private val usageRepository: ChatbotUsageRepository
) {
    private val lock = Any()
    private val recentCallTimestamps = ArrayDeque<Long>()

    @Volatile
    private var globalBlockedUntilMillis: Long = 0L

    @Volatile
    private var globalBlockIsDaily: Boolean = false

    fun check(
        uid: String,
        nowMillis: Long = System.currentTimeMillis()
    ): QuotaDecision {
        synchronized(lock) {
            if (nowMillis < globalBlockedUntilMillis) {
                val remainingSec = ceil((globalBlockedUntilMillis - nowMillis) / 1_000.0)
                    .toInt()
                    .coerceAtLeast(1)
                return QuotaDecision.Blocked(
                    retryAfterSeconds = remainingSec,
                    isDaily = globalBlockIsDaily
                )
            }

            pruneMinuteWindowLocked(nowMillis)
            if (recentCallTimestamps.size >= ChatbotPolicy.LLM_CALLS_PER_MINUTE) {
                val oldest = recentCallTimestamps.first()
                val remainingSec = ceil((oldest + WINDOW_MILLIS - nowMillis) / 1_000.0)
                    .toInt()
                    .coerceAtLeast(1)
                return QuotaDecision.Blocked(
                    retryAfterSeconds = remainingSec,
                    isDaily = false
                )
            }
        }

        val dateKey = formatDateKey(nowMillis)
        val dailyUsed = usageRepository.getDailyCount(uid, dateKey)
        if (dailyUsed >= ChatbotPolicy.LLM_CALLS_PER_DAY) {
            val secondsUntilMidnight = secondsUntilEndOfDay(nowMillis)
            return QuotaDecision.Blocked(
                retryAfterSeconds = secondsUntilMidnight,
                isDaily = true
            )
        }

        return QuotaDecision.Allowed
    }

    fun recordCall(
        uid: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        synchronized(lock) {
            pruneMinuteWindowLocked(nowMillis)
            recentCallTimestamps.addLast(nowMillis)
        }
        usageRepository.increment(uid, formatDateKey(nowMillis))
    }

    fun onRateLimited(
        retryAfterSeconds: Int,
        isDaily: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val safeSeconds = retryAfterSeconds.coerceAtLeast(1)
        val candidateUntil = nowMillis + safeSeconds * 1_000L
        synchronized(lock) {
            if (candidateUntil > globalBlockedUntilMillis) {
                globalBlockedUntilMillis = candidateUntil
                globalBlockIsDaily = isDaily
            }
        }
    }

    private fun pruneMinuteWindowLocked(nowMillis: Long) {
        val cutoff = nowMillis - WINDOW_MILLIS
        while (recentCallTimestamps.isNotEmpty() && recentCallTimestamps.first() <= cutoff) {
            recentCallTimestamps.removeFirst()
        }
    }

    private fun formatDateKey(nowMillis: Long): String {
        val formatter = SimpleDateFormat("yyyyMMdd", Locale.US)
        return formatter.format(Date(nowMillis))
    }

    private fun secondsUntilEndOfDay(nowMillis: Long): Int {
        val dayMillis = 24 * 60 * 60 * 1_000L
        val elapsedToday = nowMillis % dayMillis
        val remainingMillis = (dayMillis - elapsedToday).coerceAtLeast(60_000L)
        return (remainingMillis / 1_000L).toInt()
    }

    companion object {
        private const val WINDOW_MILLIS = 60_000L
    }
}
