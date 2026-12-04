package com.market.univpe.feature.orders.domain.usecases

import com.market.univpe.feature.auth.domain.repositories.AuthRepository
import com.market.univpe.feature.orders.domain.models.OrderStatus
import com.market.univpe.feature.orders.domain.repositories.OrderRepository
import javax.inject.Inject

class UpdateOrderStatusUseCase @Inject constructor(
    private val orderRepository: OrderRepository,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(orderId: String, newStatus: OrderStatus): Result<Unit> {
        val uid = authRepository.getCurrentUserId()
            ?: return Result.failure(Exception("Sesión no iniciada"))

        val order = orderRepository.getOrderById(orderId)
            ?: return Result.failure(Exception("Pedido no encontrado"))

        if (order.sellerId != uid) {
            return Result.failure(Exception("Solo el vendedor puede actualizar el estado del pedido"))
        }

        return orderRepository.updateOrderStatus(orderId, newStatus)
    }
}
