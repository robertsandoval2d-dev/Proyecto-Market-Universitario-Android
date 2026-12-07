package com.market.univpe.feature.chatbot.domain.policy

import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatbotQuotaGuardTest {

    private val lima = TimeZone.getTimeZone("America/Lima") // UTC-5, sin horario de verano
    private val tokyo = TimeZone.getTimeZone("Asia/Tokyo")  // UTC+9

    private fun guard(tz: TimeZone = lima, repo: FakeChatbotUsageRepository = FakeChatbotUsageRepository()) =
        ChatbotQuotaGuard(repo) { tz }

    private fun millis(tz: TimeZone, y: Int, m: Int, d: Int, h: Int, min: Int = 0, s: Int = 0): Long =
        Calendar.getInstance(tz).apply {
            clear()
            set(y, m - 1, d, h, min, s)
        }.timeInMillis

    private fun allowed(decision: QuotaDecision) = decision is QuotaDecision.Allowed

    @Test
    fun `permite llamadas hasta el limite por minuto y luego bloquea`() {
        val guard = guard()
        val t0 = millis(lima, 2026, 12, 5, 10)

        repeat(ChatbotPolicy.LLM_CALLS_PER_MINUTE) { i ->
            assertTrue("llamada $i", allowed(guard.tryAcquire("u1", t0 + i * 1_000L)))
        }
        val blocked = guard.tryAcquire("u1", t0 + 10_000L) as QuotaDecision.Blocked
        assertFalse(blocked.isDaily)
        // la más antigua sale de la ventana a los 60 s
        assertEquals(50, blocked.retryAfterSeconds)
        assertEquals(t0 + 60_000L, blocked.untilMillis)
    }

    @Test
    fun `la ventana de un minuto se libera con el tiempo`() {
        val guard = guard()
        val t0 = millis(lima, 2026, 12, 5, 10)
        repeat(ChatbotPolicy.LLM_CALLS_PER_MINUTE) { guard.tryAcquire("u1", t0) }

        assertTrue(allowed(guard.tryAcquire("u1", t0 + 60_001L)))
    }

    @Test
    fun `el limite diario bloquea con isDaily y reinicia a medianoche LOCAL (Lima)`() {
        val repo = FakeChatbotUsageRepository()
        val guard = guard(lima, repo)
        val base = millis(lima, 2026, 12, 5, 8)

        // 30 llamadas espaciadas para no activar el límite por minuto
        repeat(ChatbotPolicy.LLM_CALLS_PER_DAY) { i ->
            assertTrue(allowed(guard.tryAcquire("u1", base + i * 61_000L)))
        }
        val now = millis(lima, 2026, 12, 5, 23)
        val blocked = guard.tryAcquire("u1", now) as QuotaDecision.Blocked
        assertTrue(blocked.isDaily)

        // Regresión: antes se calculaba con medianoche UTC (19:00 Lima) y daba 20 h en vez de 1 h.
        assertEquals(3_600, blocked.retryAfterSeconds)
        assertEquals(millis(lima, 2026, 12, 6, 0), blocked.untilMillis)

        // Pasada la medianoche local el contador diario vuelve a cero
        assertTrue(allowed(guard.tryAcquire("u1", millis(lima, 2026, 12, 6, 0, 0, 1))))
    }

    @Test
    fun `la medianoche respeta la zona horaria del dispositivo`() {
        val guard = guard(tokyo)
        val base = millis(tokyo, 2026, 12, 5, 8)
        repeat(ChatbotPolicy.LLM_CALLS_PER_DAY) { i -> guard.tryAcquire("u1", base + i * 61_000L) }

        val now = millis(tokyo, 2026, 12, 5, 22, 30)
        val blocked = guard.tryAcquire("u1", now) as QuotaDecision.Blocked
        assertEquals(90 * 60, blocked.retryAfterSeconds)
    }

    @Test
    fun `release devuelve el permiso a la ventana y al contador diario`() {
        val repo = FakeChatbotUsageRepository()
        val guard = guard(lima, repo)
        val t0 = millis(lima, 2026, 12, 5, 10)

        val permit = (guard.tryAcquire("u1", t0) as QuotaDecision.Allowed).permit
        assertEquals(1, repo.getDailyCount("u1", "20261205"))

        guard.release(permit)
        assertEquals(0, repo.getDailyCount("u1", "20261205"))
        assertNull(guard.peek("u1", t0))

        // Tras liberar, se pueden usar todas las llamadas de la ventana
        repeat(ChatbotPolicy.LLM_CALLS_PER_MINUTE) { assertTrue(allowed(guard.tryAcquire("u1", t0 + 1))) }
    }

    @Test
    fun `peek no reserva nada`() {
        val repo = FakeChatbotUsageRepository()
        val guard = guard(lima, repo)
        val t0 = millis(lima, 2026, 12, 5, 10)

        repeat(5) { assertNull(guard.peek("u1", t0)) }
        assertEquals(0, repo.getDailyCount("u1", "20261205"))
    }

    @Test
    fun `un 429 del backend bloquea solo a ese usuario`() {
        val guard = guard()
        val t0 = millis(lima, 2026, 12, 5, 10)

        guard.onRateLimited("u1", retryAfterSeconds = 30, isDaily = false, nowMillis = t0)

        val blocked = guard.tryAcquire("u1", t0 + 5_000L) as QuotaDecision.Blocked
        assertEquals(25, blocked.retryAfterSeconds)
        assertTrue(allowed(guard.tryAcquire("u2", t0 + 5_000L)))
        assertTrue(allowed(guard.tryAcquire("u1", t0 + 30_001L)))
    }

    @Test
    fun `un bloqueo mas corto no reemplaza a uno mas largo`() {
        val guard = guard()
        val t0 = millis(lima, 2026, 12, 5, 10)
        guard.onRateLimited("u1", 3600, isDaily = true, nowMillis = t0)
        guard.onRateLimited("u1", 10, isDaily = false, nowMillis = t0)

        val blocked = guard.peek("u1", t0 + 1_000L)
        assertNotNull(blocked)
        assertTrue(blocked!!.isDaily)
    }

    @Test
    fun `forget limpia el estado en memoria del usuario`() {
        val guard = guard()
        val t0 = millis(lima, 2026, 12, 5, 10)
        guard.onRateLimited("u1", 600, isDaily = true, nowMillis = t0)
        guard.forget("u1")
        assertNull(guard.peek("u1", t0 + 1_000L))
    }

    @Test
    fun `tryAcquire es atomico bajo concurrencia`() {
        val guard = guard()
        val t0 = millis(lima, 2026, 12, 5, 10)
        val allowedCount = AtomicInteger(0)
        val start = CountDownLatch(1)

        val threads = (1..40).map {
            thread {
                start.await()
                if (guard.tryAcquire("u1", t0) is QuotaDecision.Allowed) allowedCount.incrementAndGet()
            }
        }
        start.countDown()
        threads.forEach { it.join() }

        assertEquals(ChatbotPolicy.LLM_CALLS_PER_MINUTE, allowedCount.get())
    }
}
