package com.market.univpe.feature.chatbot.data.datasources

import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.models.ActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.ChatCard
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatRole
import com.market.univpe.feature.chatbot.domain.models.ChatTurn
import com.market.univpe.feature.chatbot.domain.models.OrderParticipantRole
import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatbotSessionStoreTest {

    private val store = ChatbotSessionStore()

    private fun msg(text: String, role: ChatRole = ChatRole.USER, id: String = text) =
        ChatMessage(id = id, role = role, text = text)

    private fun order(pin: String? = "1234") = ActiveOrderSummary(
        orderId = "o1", productName = "Guía", quantity = 1, totalPrice = 10.0, statusLabel = "Pendiente",
        role = OrderParticipantRole.BUYER, counterpartName = "Tienda", meetingPointName = null, pin = pin
    )

    @Test
    fun `el historial no incluye mensajes visibles hasta confirmar el turno`() {
        store.appendMessage("u1", msg("hola"))
        assertTrue(store.history("u1").isEmpty())

        store.commitTurn("u1", "hola", "¡Hola!")
        assertEquals(
            listOf(ChatTurn(ChatRole.USER, "hola"), ChatTurn(ChatRole.ASSISTANT, "¡Hola!")),
            store.history("u1")
        )
    }

    @Test
    fun `un turno incompleto no entra al historial`() {
        store.commitTurn("u1", "hola", "")
        store.commitTurn("u1", "  ", "respuesta")
        assertTrue(store.history("u1").isEmpty())
    }

    @Test
    fun `el historial conserva solo los ultimos turnos y siempre en pares`() {
        repeat(5) { i -> store.commitTurn("u1", "u$i", "a$i") }
        val history = store.history("u1")
        assertEquals(ChatbotPolicy.HISTORY_MAX_TURNS * 2, history.size)
        assertEquals(ChatRole.USER, history.first().role)
        assertEquals("u2", history.first().text)
        assertEquals("a4", history.last().text)
    }

    @Test
    fun `los mensajes de historial se recortan`() {
        store.commitTurn("u1", "x".repeat(1000), "y".repeat(1000))
        store.history("u1").forEach { assertEquals(ChatbotPolicy.HISTORY_MAX_CHARS_PER_MESSAGE, it.text.length) }
    }

    @Test
    fun `la sesion limita la cantidad de mensajes`() {
        repeat(ChatbotPolicy.SESSION_MAX_MESSAGES + 10) { store.appendMessage("u1", msg("m$it")) }
        val messages = store.getSession("u1").messages
        assertEquals(ChatbotPolicy.SESSION_MAX_MESSAGES, messages.size)
        assertEquals("m${ChatbotPolicy.SESSION_MAX_MESSAGES + 9}", messages.last().text)
    }

    @Test
    fun `borrador y flujo de publicacion viven en la sesion`() {
        val draft = ProductDraft(name = "Polo")
        store.setDraft("u1", draft, publishFlowActive = true)
        val session = store.observeSession("u1").value
        assertEquals(draft, session.draft)
        assertTrue(session.publishFlowActive)
    }

    @Test
    fun `marcar la tarjeta de borrador como abierta solo afecta a ese mensaje`() {
        val card = ChatCard.DraftReady(ProductDraft(name = "A"))
        store.appendMessage("u1", ChatMessage(id = "m1", role = ChatRole.ASSISTANT, text = "a", cards = listOf(card)))
        store.appendMessage("u1", ChatMessage(id = "m2", role = ChatRole.ASSISTANT, text = "b", cards = listOf(card)))

        store.markDraftCardOpened("u1", "m1")

        val messages = store.getSession("u1").messages
        assertTrue((messages[0].cards[0] as ChatCard.DraftReady).isOpened)
        assertTrue(!(messages[1].cards[0] as ChatCard.DraftReady).isOpened)
    }

    @Test
    fun `clear borra mensajes, borrador, historial y cache de pedidos`() {
        store.appendMessage("u1", msg("hola"))
        store.setDraft("u1", ProductDraft(name = "Polo"), true)
        store.commitTurn("u1", "hola", "hey")
        store.putCachedOrders("u1", listOf(order()), nowMillis = 0L)

        store.clear("u1")

        val session = store.getSession("u1")
        assertTrue(session.messages.isEmpty())
        assertTrue(session.draft.isEmpty())
        assertTrue(!session.publishFlowActive)
        assertTrue(store.history("u1").isEmpty())
        assertNull(store.getCachedOrders("u1", nowMillis = 1L))
    }

    @Test
    fun `clear notifica a quienes observan la sesion`() {
        val flow = store.observeSession("u1")
        store.appendMessage("u1", msg("hola"))
        assertEquals(1, flow.value.messages.size)
        store.clear("u1")
        assertEquals(0, flow.value.messages.size)
    }

    @Test
    fun `las sesiones de distintos usuarios estan aisladas`() {
        store.appendMessage("u1", msg("de u1"))
        store.commitTurn("u1", "a", "b")
        assertTrue(store.getSession("u2").messages.isEmpty())
        assertTrue(store.history("u2").isEmpty())
    }

    @Test
    fun `la cache de pedidos caduca por TTL`() {
        store.putCachedOrders("u1", listOf(order()), nowMillis = 1_000L)
        assertEquals(1, store.getCachedOrders("u1", 1_000L + ChatbotPolicy.ORDERS_CACHE_TTL_MS)!!.size)
        assertNull(store.getCachedOrders("u1", 1_001L + ChatbotPolicy.ORDERS_CACHE_TTL_MS))
    }

    @Test
    fun `los PIN de tarjetas vencidas se retiran de memoria al agregar mensajes`() {
        val card = ChatCard.ActiveOrders(items = listOf(order("4821")), extraCount = 0, pinsVisibleUntilMillis = 1_000L)
        store.appendMessage("u1", ChatMessage(id = "o", role = ChatRole.ASSISTANT, text = "pedidos", cards = listOf(card)), nowMillis = 500L)

        // Aún vigente: se conserva
        var shown = store.getSession("u1").messages.first().cards.first() as ChatCard.ActiveOrders
        assertEquals("4821", shown.items.first().pin)

        // Ya vencido: el siguiente mensaje dispara la limpieza
        store.appendMessage("u1", msg("otro"), nowMillis = 2_000L)
        shown = store.getSession("u1").messages.first().cards.first() as ChatCard.ActiveOrders
        assertNull(shown.items.first().pin)
        assertTrue(shown.items.first().pinHidden)
    }
}
