package com.market.univpe.feature.chatbot.data.mappers

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.data.remote.dto.ChatbotProxyResponseDto
import com.market.univpe.feature.chatbot.domain.models.BotIntent
import com.market.univpe.feature.chatbot.domain.models.ChatRole
import com.market.univpe.feature.chatbot.domain.models.ChatTurn
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.DraftField
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.coroutines.cancellation.CancellationException

class ChatbotMappersTest {

    private val gson = Gson()

    private fun parse(json: String): ChatbotProxyResponseDto =
        gson.fromJson(json, ChatbotProxyResponseDto::class.java)

    // ------------------------------------------------------------ respuestas

    @Test
    fun `respuesta de chat normal`() {
        val reply = parse("""{"intent":"CHAT","reply":"  Hola  ","query":null,"draft":null}""").toBotReply()
        assertNotNull(reply)
        assertEquals(BotIntent.CHAT, reply!!.intent)
        assertEquals("Hola", reply.text)
        assertNull(reply.query)
        assertNull(reply.draftPatch)
    }

    @Test
    fun `intent valido con reply vacio es valido (pedidos, puntos seguros, como pedir)`() {
        listOf("SHOW_ACTIVE_ORDERS", "SAFE_POINTS", "HOW_TO_ORDER").forEach { intent ->
            val reply = parse("""{"intent":"$intent","reply":"","query":null,"draft":null}""").toBotReply()
            assertNotNull(intent, reply)
            assertEquals(BotIntent.valueOf(intent), reply!!.intent)
            assertEquals("", reply.text)
        }
    }

    @Test
    fun `el intent no distingue mayusculas ni espacios`() {
        val reply = parse("""{"intent":" search_product ","reply":"","query":"  casaca ","draft":null}""").toBotReply()
        assertEquals(BotIntent.SEARCH_PRODUCT, reply!!.intent)
        assertEquals("casaca", reply.query)
    }

    @Test
    fun `intent desconocido con texto se trata como chat`() {
        val reply = parse("""{"intent":"VOLAR","reply":"Hola"}""").toBotReply()
        assertEquals(BotIntent.CHAT, reply!!.intent)
        assertEquals("Hola", reply.text)
    }

    @Test
    fun `sin intent ni texto la respuesta no es utilizable`() {
        assertNull(parse("""{}""").toBotReply())
        assertNull(parse("""{"intent":"VOLAR","reply":"  "}""").toBotReply())
    }

    @Test
    fun `el borrador se convierte en parche con tipo y categoria normalizados`() {
        val reply = parse(
            """{"intent":"DRAFT_PRODUCT","reply":"ok","draft":{"name":" Polo ","description":null,"price":25.5,"category":"ropa_merch","type":"product","stock":10}}"""
        ).toBotReply()!!
        val patch = reply.draftPatch!!
        assertEquals("Polo", patch.name)
        assertNull(patch.description)
        assertEquals(25.5, patch.price!!, 0.0)
        assertEquals("ROPA_MERCH", patch.categoryId)
        assertEquals(ItemType.PRODUCT, patch.type)
        assertEquals(10, patch.stock)
    }

    @Test
    fun `borrador con todo nulo no genera parche`() {
        val reply = parse("""{"intent":"DRAFT_PRODUCT","reply":"¿Precio?","draft":{"name":null,"price":null}}""").toBotReply()!!
        assertNull(reply.draftPatch)
    }

    @Test
    fun `tipo invalido se ignora`() {
        val reply = parse("""{"intent":"DRAFT_PRODUCT","reply":"x","draft":{"name":"Polo","type":"COSA"}}""").toBotReply()!!
        assertNull(reply.draftPatch!!.type)
    }

    @Test
    fun `clearFields se parsea e ignora valores desconocidos`() {
        val reply = parse(
            """{"intent":"DRAFT_PRODUCT","reply":"x","draft":{"clearFields":["price","STOCK","inventado"]}}"""
        ).toBotReply()!!
        assertEquals(setOf(DraftField.PRICE, DraftField.STOCK), reply.draftPatch!!.clearFields)
    }

    @Test
    fun `respuesta con campos desconocidos del backend no rompe el parseo`() {
        val reply = parse(
            """{"intent":"CHAT","reply":"Hola","usage":{"totalTokens":120},"quota":{"remainingToday":7}}"""
        ).toBotReply()
        assertEquals("Hola", reply!!.text)
    }

    // -------------------------------------------------------------- request

    @Test
    fun `la peticion lleva el mensaje una sola vez y el historial como pares`() {
        val request = buildProxyRequest(
            clientRequestId = "req-1",
            history = listOf(ChatTurn(ChatRole.USER, "hola"), ChatTurn(ChatRole.ASSISTANT, "¡Hola!")),
            userText = "  quiero vender  ",
            draft = null
        )
        assertEquals("req-1", request.clientRequestId)
        assertEquals("quiero vender", request.message)
        assertEquals(listOf("user", "assistant"), request.history.map { it.role })
        assertNull(request.draft)
        // El mensaje actual no aparece en el historial
        assertTrue(request.history.none { it.text == "quiero vender" })
    }

    @Test
    fun `un borrador vacio no se envia y uno con datos se envia sin tags`() {
        assertNull(buildProxyRequest("r", emptyList(), "x", ProductDraft()).draft)

        val draft = buildProxyRequest(
            "r", emptyList(), "x",
            ProductDraft(name = "Polo", price = 25.0, type = ItemType.PRODUCT, stock = 3, tags = listOf("Polos"))
        ).draft!!
        assertEquals("Polo", draft.name)
        assertEquals("PRODUCT", draft.type)
        assertEquals(3, draft.stock)
    }

    @Test
    fun `el JSON de la peticion respeta el contrato`() {
        val json = gson.toJson(
            buildProxyRequest("r1", listOf(ChatTurn(ChatRole.USER, "a")), "b", ProductDraft(name = "Polo"))
        )
        assertTrue(json.contains("\"clientRequestId\":\"r1\""))
        assertTrue(json.contains("\"message\":\"b\""))
        assertTrue(json.contains("\"history\":[{\"role\":\"user\",\"text\":\"a\"}]"))
        assertTrue(json.contains("\"draft\":{\"name\":\"Polo\"}"))
    }

    // ---------------------------------------------------------------- errores

    @Test
    fun `Retry-After acepta enteros y decimales y descarta basura`() {
        assertEquals(30, parseRetryAfterSeconds("30"))
        assertEquals(3, parseRetryAfterSeconds(" 2.1 "))
        assertEquals(1, parseRetryAfterSeconds("0"))
        assertNull(parseRetryAfterSeconds("Wed, 21 Oct 2026 07:28:00 GMT"))
        assertNull(parseRetryAfterSeconds(null))
        assertNull(parseRetryAfterSeconds(""))
    }

    @Test
    fun `el sobre de error se parsea y tolera cuerpos invalidos`() {
        val detail = parseErrorEnvelope(
            gson, """{"error":{"code":"RATE_LIMITED","message":"x","retryAfterSeconds":12}}"""
        )
        assertEquals("RATE_LIMITED", detail!!.code)
        assertEquals(12, detail.retryAfterSeconds)
        assertNull(parseErrorEnvelope(gson, "<html>502</html>"))
        assertNull(parseErrorEnvelope(gson, null))
        assertNull(parseErrorEnvelope(gson, "  "))
    }

    @Test
    fun `429 diario y por minuto segun el codigo del backend`() {
        assertEquals(
            ChatbotError.RateLimited(7200, isDaily = true),
            classifyHttpError(429, "DAILY_QUOTA_EXCEEDED", "7200", null)
        )
        assertEquals(
            ChatbotError.RateLimited(15, isDaily = false),
            classifyHttpError(429, "RATE_LIMITED", null, 15)
        )
    }

    @Test
    fun `429 sin codigo usa el umbral de Retry-After`() {
        assertEquals(ChatbotError.RateLimited(10, false), classifyHttpError(429, null, "10", null))
        assertEquals(ChatbotError.RateLimited(3600, true), classifyHttpError(429, null, "3600", null))
        assertEquals(ChatbotError.RateLimited(DEFAULT_RETRY_AFTER_SECONDS, false), classifyHttpError(429, null, null, null))
    }

    @Test
    fun `Retry-After del header tiene prioridad sobre el del cuerpo`() {
        assertEquals(
            ChatbotError.RateLimited(5, false),
            classifyHttpError(429, "RATE_LIMITED", "5", 99)
        )
    }

    @Test
    fun `errores de autenticacion`() {
        assertEquals(ChatbotError.SessionExpired, classifyHttpError(401, "UNAUTHENTICATED", null, null))
        assertEquals(ChatbotError.SessionExpired, classifyHttpError(401, null, null, null))
        assertEquals(ChatbotError.AppCheckFailed, classifyHttpError(403, "APP_CHECK_FAILED", null, null))
        assertEquals(ChatbotError.Forbidden, classifyHttpError(403, "ACCOUNT_RESTRICTED", null, null))
        assertEquals(ChatbotError.Forbidden, classifyHttpError(403, null, null, null))
    }

    @Test
    fun `errores de payload y de servidor`() {
        assertEquals(ChatbotError.RequestTooLarge, classifyHttpError(413, null, null, null))
        assertEquals(ChatbotError.BadResponse, classifyHttpError(400, "INVALID_REQUEST", null, null))
        assertEquals(ChatbotError.ServiceUnavailable, classifyHttpError(503, "SERVICE_UNAVAILABLE", null, null))
        assertEquals(ChatbotError.Overloaded, classifyHttpError(503, null, null, null))
        assertEquals(ChatbotError.Overloaded, classifyHttpError(502, null, null, null))
        assertEquals(ChatbotError.Timeout, classifyHttpError(504, null, null, null))
        assertEquals(ChatbotError.Unknown, classifyHttpError(500, "INTERNAL", null, null))
    }

    @Test
    fun `el codigo del backend tiene prioridad sobre el estado HTTP`() {
        assertEquals(ChatbotError.AppCheckFailed, classifyHttpError(401, "APP_CHECK_FAILED", null, null))
    }

    // ---------------------------------------------------------------- transporte

    @Test
    fun `un timeout NO se reporta como sin conexion`() {
        assertEquals(ChatbotError.Timeout, mapTransportError(SocketTimeoutException()).error)
        assertEquals(ChatbotError.Timeout, mapTransportError(InterruptedIOException("timeout")).error)
    }

    @Test
    fun `fallos de red se reportan como sin conexion`() {
        assertEquals(ChatbotError.Offline, mapTransportError(UnknownHostException()).error)
        assertEquals(ChatbotError.Offline, mapTransportError(ConnectException()).error)
        assertEquals(ChatbotError.Offline, mapTransportError(IOException("reset")).error)
    }

    @Test
    fun `SSL no es sin conexion y JSON malformado es respuesta invalida`() {
        assertEquals(ChatbotError.Unknown, mapTransportError(SSLHandshakeException("x")).error)
        assertEquals(
            ChatbotError.BadResponse,
            mapTransportError(JsonSyntaxException("malformado")).error
        )
        assertEquals(ChatbotError.Unknown, mapTransportError(IllegalStateException()).error)
    }

    @Test(expected = CancellationException::class)
    fun `la cancelacion nunca se convierte en error`() {
        mapTransportError(kotlinx.coroutines.CancellationException("cancelada"))
    }
}
