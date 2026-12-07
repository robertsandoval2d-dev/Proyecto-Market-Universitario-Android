package com.market.univpe.feature.chatbot.domain.policy

import com.market.univpe.feature.chatbot.domain.models.BotIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponseSanitizerTest {

    private val sanitizer = ResponseSanitizer()

    @Test
    fun `texto en blanco devuelve vacio`() {
        assertEquals("", sanitizer.sanitize("   \n  ", BotIntent.CHAT))
    }

    @Test
    fun `elimina markdown y encabezados`() {
        val result = sanitizer.sanitize("## Hola\n**Tienes** `código` aquí", BotIntent.CHAT)
        assertEquals("Hola\nTienes código aquí", result)
    }

    @Test
    fun `respeta el maximo de lineas en chat`() {
        val result = sanitizer.sanitize("a\nb\nc\nd\ne", BotIntent.CHAT)
        assertEquals("a\nb\nc", result)
    }

    @Test
    fun `fuera de alcance se limita a dos lineas`() {
        val result = sanitizer.sanitize("uno\ndos\ntres", BotIntent.OUT_OF_SCOPE)
        assertEquals("uno\ndos", result)
    }

    @Test
    fun `lista de vinetas permite hasta cinco`() {
        val input = (1..7).joinToString("\n") { "• paso $it" }
        val result = sanitizer.sanitize(input, BotIntent.CHAT)
        assertEquals(5, result.lines().size)
    }

    @Test
    fun `lista larga nunca supera el limite y no corta una vineta a la mitad`() {
        val bullet = "• " + "palabra ".repeat(30)
        val input = (1..5).joinToString("\n") { bullet }
        val result = sanitizer.sanitize(input, BotIntent.CHAT)

        assertTrue(result.length <= ChatbotPolicy.MAX_REPLY_CHARS)
        result.lines().forEach { line ->
            assertTrue(line.length <= ChatbotPolicy.MAX_BULLET_CHARS)
            // Cada línea conservada está completa (termina con su propio recorte, no con el del conjunto)
            assertTrue(line.startsWith("• "))
        }
    }

    @Test
    fun `lineas de texto largas se recortan en limite de oracion o palabra`() {
        val long = "Esta es una frase de prueba. ".repeat(20)
        val result = sanitizer.sanitize(long, BotIntent.CHAT)
        assertTrue(result.length <= ChatbotPolicy.MAX_LINE_CHARS)
        assertTrue(result.endsWith(".") || result.endsWith("…"))
    }

    @Test
    fun `respuesta corta pasa intacta`() {
        assertEquals("Hola, ¿en qué te ayudo?", sanitizer.sanitize("Hola, ¿en qué te ayudo?", BotIntent.CHAT))
    }

    @Test
    fun `no deja saltos de linea vacios`() {
        val result = sanitizer.sanitize("uno\n\n\ndos", BotIntent.CHAT)
        assertFalse(result.contains("\n\n"))
    }
}
