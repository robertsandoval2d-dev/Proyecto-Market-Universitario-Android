package com.market.univpe.feature.chatbot.domain.policy

import com.market.univpe.feature.business.domain.usecases.CreateProductUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Detecta desalineaciones entre la política del chatbot y el resto de la app. */
class ChatbotPolicyConsistencyTest {

    @Test
    fun `los limites de precio y stock coinciden con los de creacion de productos`() {
        assertEquals(CreateProductUseCase.MAX_PRODUCT_PRICE, ChatbotPolicy.PRICE_MAX, 0.0)
        assertEquals(CreateProductUseCase.MAX_PRODUCT_STOCK, ChatbotPolicy.STOCK_MAX)
    }

    @Test
    fun `el presupuesto de caracteres de la respuesta es coherente con lineas y viñetas`() {
        val textBudget = ChatbotPolicy.MAX_LINES * ChatbotPolicy.MAX_LINE_CHARS + (ChatbotPolicy.MAX_LINES - 1)
        val bulletBudget = ChatbotPolicy.MAX_BULLETS * ChatbotPolicy.MAX_BULLET_CHARS + (ChatbotPolicy.MAX_BULLETS - 1)
        val outOfScopeBudget =
            ChatbotPolicy.MAX_LINES_OUT_OF_SCOPE * ChatbotPolicy.MAX_LINE_CHARS + (ChatbotPolicy.MAX_LINES_OUT_OF_SCOPE - 1)

        assertTrue(textBudget <= ChatbotPolicy.MAX_REPLY_CHARS)
        assertTrue(bulletBudget <= ChatbotPolicy.MAX_REPLY_CHARS)
        assertTrue(outOfScopeBudget <= ChatbotPolicy.MAX_REPLY_CHARS)
    }

    @Test
    fun `el historial se mide en turnos completos`() {
        assertTrue(ChatbotPolicy.HISTORY_MAX_TURNS >= 1)
        assertTrue(ChatbotPolicy.PIN_VISIBLE_TTL_MS > ChatbotPolicy.ORDERS_CACHE_TTL_MS)
    }
}
