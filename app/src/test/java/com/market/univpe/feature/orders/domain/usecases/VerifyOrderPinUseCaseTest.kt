package com.market.univpe.feature.orders.domain.usecases

import com.market.univpe.feature.auth.domain.repositories.AuthRepository
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus
import com.market.univpe.feature.orders.domain.repositories.OrderRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VerifyOrderPinUseCaseTest {

    private lateinit var orderRepository: OrderRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var useCase: VerifyOrderPinUseCase

    @Before
    fun setUp() {
        orderRepository = mockk(relaxed = true)
        authRepository = mockk()
        useCase = VerifyOrderPinUseCase(orderRepository, authRepository)
    }

    @Test
    fun `vendedor completa entrega exitosamente con el PIN correcto`() = runTest {
        val order = Order(
            id = "ord_1",
            buyerId = "buyer_1",
            sellerId = "seller_1",
            deliveryPin = "0482",
            status = OrderStatus.READY_FOR_PICKUP
        )
        coEvery { authRepository.getCurrentUserId() } returns "seller_1"
        coEvery { orderRepository.getOrderById("ord_1") } returns order
        coEvery { orderRepository.confirmDeliveryWithPin("ord_1") } returns Result.success(Unit)

        val result = useCase("ord_1", "0482")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { orderRepository.confirmDeliveryWithPin("ord_1") }
    }

    @Test
    fun `falla cuando el vendedor ingresa un PIN incorrecto`() = runTest {
        val order = Order(
            id = "ord_1",
            buyerId = "buyer_1",
            sellerId = "seller_1",
            deliveryPin = "0482",
            status = OrderStatus.READY_FOR_PICKUP
        )
        coEvery { authRepository.getCurrentUserId() } returns "seller_1"
        coEvery { orderRepository.getOrderById("ord_1") } returns order

        val result = useCase("ord_1", "9999")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { orderRepository.confirmDeliveryWithPin(any()) }
    }

    @Test
    fun `falla cuando el comprador intenta validar su propio PIN`() = runTest {
        val order = Order(
            id = "ord_1",
            buyerId = "buyer_1",
            sellerId = "seller_1",
            deliveryPin = "0482",
            status = OrderStatus.READY_FOR_PICKUP
        )
        coEvery { authRepository.getCurrentUserId() } returns "buyer_1"
        coEvery { orderRepository.getOrderById("ord_1") } returns order

        val result = useCase("ord_1", "0482")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { orderRepository.confirmDeliveryWithPin(any()) }
    }
}
