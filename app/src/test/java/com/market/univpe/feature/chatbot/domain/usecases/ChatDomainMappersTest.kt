package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.chatbot.domain.mappers.toActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.OrderParticipantRole
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatDomainMappersTest {

    private val base = Order(
        id = "o1", buyerId = "buyer", sellerId = "seller", businessName = "Tienda", buyerName = "Ana",
        productName = "Guía", deliveryPin = "0482", status = OrderStatus.PREPARING
    )

    @Test
    fun `el comprador ve el PIN de un pedido activo sin verificar`() {
        val summary = base.toActiveOrderSummary("buyer")
        assertEquals(OrderParticipantRole.BUYER, summary.role)
        assertEquals("0482", summary.pin)
        assertEquals("Tienda", summary.counterpartName)
    }

    @Test
    fun `el vendedor nunca recibe el PIN`() {
        val summary = base.toActiveOrderSummary("seller")
        assertEquals(OrderParticipantRole.SELLER, summary.role)
        assertNull(summary.pin)
        assertEquals("Ana", summary.counterpartName)
    }

    @Test
    fun `no hay PIN si ya se verifico, esta completado o es invalido`() {
        assertNull(base.copy(isPinVerified = true).toActiveOrderSummary("buyer").pin)
        assertNull(base.copy(status = OrderStatus.COMPLETED).toActiveOrderSummary("buyer").pin)
        assertNull(base.copy(deliveryPin = "12a4").toActiveOrderSummary("buyer").pin)
        assertNull(base.copy(deliveryPin = "123").toActiveOrderSummary("buyer").pin)
    }
}
