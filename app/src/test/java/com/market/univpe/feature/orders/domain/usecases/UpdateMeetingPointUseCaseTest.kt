package com.market.univpe.feature.orders.domain.usecases

import com.market.univpe.feature.auth.domain.repositories.AuthRepository
import com.market.univpe.feature.orders.domain.models.MeetingPoint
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

class UpdateMeetingPointUseCaseTest {

    private lateinit var orderRepository: OrderRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var useCase: UpdateMeetingPointUseCase

    private val validCampusPoint = MeetingPoint(
        latitude = -12.05348,
        longitude = -77.08585,
        referenceName = "FISI - Pabellón Nuevo",
        addressDetail = "Ingreso principal"
    )

    @Before
    fun setUp() {
        orderRepository = mockk(relaxed = true)
        authRepository = mockk()
        useCase = UpdateMeetingPointUseCase(orderRepository, authRepository)
    }

    @Test
    fun `comprador actualiza punto valido dentro del campus en pedido activo`() = runTest {
        val order = Order(id = "ord_1", buyerId = "buyer_1", sellerId = "seller_1", status = OrderStatus.PENDING)
        coEvery { authRepository.getCurrentUserId() } returns "buyer_1"
        coEvery { orderRepository.getOrderById("ord_1") } returns order
        coEvery { orderRepository.updateMeetingPoint("ord_1", any()) } returns Result.success(Unit)

        val result = useCase("ord_1", validCampusPoint)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            orderRepository.updateMeetingPoint("ord_1", validCampusPoint.copy(isWithinCampus = true))
        }
    }

    @Test
    fun `vendedor actualiza punto valido dentro del campus en pedido activo`() = runTest {
        val order = Order(id = "ord_1", buyerId = "buyer_1", sellerId = "seller_1", status = OrderStatus.PREPARING)
        coEvery { authRepository.getCurrentUserId() } returns "seller_1"
        coEvery { orderRepository.getOrderById("ord_1") } returns order
        coEvery { orderRepository.updateMeetingPoint("ord_1", any()) } returns Result.success(Unit)

        val result = useCase("ord_1", validCampusPoint)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            orderRepository.updateMeetingPoint("ord_1", validCampusPoint.copy(isWithinCampus = true))
        }
    }

    @Test
    fun `falla si el usuario actual no es comprador ni vendedor`() = runTest {
        val order = Order(id = "ord_1", buyerId = "buyer_1", sellerId = "seller_1", status = OrderStatus.PENDING)
        coEvery { authRepository.getCurrentUserId() } returns "other_user"
        coEvery { orderRepository.getOrderById("ord_1") } returns order

        val result = useCase("ord_1", validCampusPoint)

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { orderRepository.updateMeetingPoint(any(), any()) }
    }

    @Test
    fun `falla si las coordenadas estan fuera de la UNMSM`() = runTest {
        val order = Order(id = "ord_1", buyerId = "buyer_1", sellerId = "seller_1", status = OrderStatus.PREPARING)
        val outsidePoint = validCampusPoint.copy(latitude = -12.0772, longitude = -77.0825)
        coEvery { authRepository.getCurrentUserId() } returns "buyer_1"
        coEvery { orderRepository.getOrderById("ord_1") } returns order

        val result = useCase("ord_1", outsidePoint)

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { orderRepository.updateMeetingPoint(any(), any()) }
    }
}
