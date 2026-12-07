package com.market.univpe.feature.chatbot.domain.policy

import com.market.univpe.feature.chatbot.domain.repositories.ChatbotUsageRepository
import java.util.Calendar
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil

/** Permiso reservado por [ChatbotQuotaGuard.tryAcquire]; se devuelve con [ChatbotQuotaGuard.release]. */
data class QuotaPermit(
    val uid: String,
    val acquiredAtMillis: Long
)

sealed interface QuotaDecision {
    data class Allowed(val permit: QuotaPermit) : QuotaDecision

    data class Blocked(
        val retryAfterSeconds: Int,
        val isDaily: Boolean,
        val untilMillis: Long
    ) : QuotaDecision
}

/**
 * Límite blando de llamadas al asistente, por usuario. Es la ÚNICA fuente de verdad del bloqueo
 * en el cliente. El reinicio diario ocurre a medianoche en la zona horaria del dispositivo,
 * coherente con la clave de fecha. La verificación y la reserva son atómicas.
 */
@Singleton
class ChatbotQuotaGuard internal constructor(
    private val usageRepository: ChatbotUsageRepository,
    private val timeZoneProvider: () -> TimeZone
) {
    @Inject
    constructor(usageRepository: ChatbotUsageRepository) : this(
        usageRepository = usageRepository,
        timeZoneProvider = { TimeZone.getDefault() }
    )

    private data class Block(val untilMillis: Long, val isDaily: Boolean)

    private val lock = Any()
    private val windowsByUid = HashMap<String, ArrayDeque<Long>>()
    private val blocksByUid = HashMap<String, Block>()

    /** Comprueba los límites y, si procede, reserva una llamada de forma atómica. */
    fun tryAcquire(
        uid: String,
        nowMillis: Long = System.currentTimeMillis()
    ): QuotaDecision {
        synchronized(lock) {
            evaluateLocked(uid, nowMillis)?.let { return it }

            windowsByUid.getOrPut(uid) { ArrayDeque() }.addLast(nowMillis)
            usageRepository.increment(uid, dateKey(nowMillis))
            return QuotaDecision.Allowed(QuotaPermit(uid, nowMillis))
        }
    }

    /** Consulta el bloqueo vigente sin reservar nada (para la UI). */
    fun peek(
        uid: String,
        nowMillis: Long = System.currentTimeMillis()
    ): QuotaDecision.Blocked? {
        synchronized(lock) {
            return evaluateLocked(uid, nowMillis)
        }
    }

    /** Devuelve un permiso cuando la llamada nunca llegó a consumir cuota del backend. */
    fun release(permit: QuotaPermit) {
        synchronized(lock) {
            windowsByUid[permit.uid]?.remove(permit.acquiredAtMillis)
            usageRepository.decrement(permit.uid, dateKey(permit.acquiredAtMillis))
        }
    }

    /** Registra un bloqueo impuesto por el backend (429) para ese usuario. */
    fun onRateLimited(
        uid: String,
        retryAfterSeconds: Int,
        isDaily: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val candidateUntil = nowMillis + retryAfterSeconds.coerceAtLeast(1) * 1_000L
        synchronized(lock) {
            val current = blocksByUid[uid]
            if (current == null || candidateUntil > current.untilMillis) {
                blocksByUid[uid] = Block(candidateUntil, isDaily)
            }
        }
    }

    /** Olvida el estado en memoria de un usuario (p. ej. al cerrar sesión). */
    fun forget(uid: String) {
        synchronized(lock) {
            windowsByUid.remove(uid)
            blocksByUid.remove(uid)
        }
    }

    private fun evaluateLocked(uid: String, nowMillis: Long): QuotaDecision.Blocked? {
        val serverBlock = blocksByUid[uid]
        if (serverBlock != null) {
            if (nowMillis < serverBlock.untilMillis) {
                return blocked(serverBlock.untilMillis, nowMillis, serverBlock.isDaily)
            }
            blocksByUid.remove(uid)
        }

        val window = windowsByUid.getOrPut(uid) { ArrayDeque() }
        val cutoff = nowMillis - WINDOW_MILLIS
        while (window.isNotEmpty() && window.first() <= cutoff) {
            window.removeFirst()
        }
        if (window.size >= ChatbotPolicy.LLM_CALLS_PER_MINUTE) {
            return blocked(window.first() + WINDOW_MILLIS, nowMillis, isDaily = false)
        }

        val dailyUsed = usageRepository.getDailyCount(uid, dateKey(nowMillis))
        if (dailyUsed >= ChatbotPolicy.LLM_CALLS_PER_DAY) {
            return blocked(nextLocalMidnightMillis(nowMillis), nowMillis, isDaily = true)
        }
        return null
    }

    private fun blocked(untilMillis: Long, nowMillis: Long, isDaily: Boolean): QuotaDecision.Blocked {
        val seconds = ceil((untilMillis - nowMillis) / 1_000.0).toInt().coerceAtLeast(1)
        return QuotaDecision.Blocked(
            retryAfterSeconds = seconds,
            isDaily = isDaily,
            untilMillis = untilMillis
        )
    }

    private fun calendarAt(nowMillis: Long): Calendar =
        Calendar.getInstance(timeZoneProvider()).apply { timeInMillis = nowMillis }

    private fun dateKey(nowMillis: Long): String {
        val cal = calendarAt(nowMillis)
        val value = cal.get(Calendar.YEAR) * 10_000 +
            (cal.get(Calendar.MONTH) + 1) * 100 +
            cal.get(Calendar.DAY_OF_MONTH)
        return value.toString()
    }

    private fun nextLocalMidnightMillis(nowMillis: Long): Long {
        val cal = calendarAt(nowMillis)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_MONTH, 1)
        return cal.timeInMillis
    }

    companion object {
        private const val WINDOW_MILLIS = 60_000L
    }
}
