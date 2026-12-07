package com.market.univpe.feature.orders.domain.usecases

import com.market.univpe.feature.auth.domain.repositories.AuthRepository
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.repositories.OrderRepository
import javax.inject.Inject

/**
 * Lectura única y fresca (servidor) de los pedidos del usuario actual, como comprador y vendedor.
 * Falla si no se pudo contactar al servidor, en lugar de devolver una caché local como si fuera actual.
 */
class GetOrdersSnapshotUseCase @Inject constructor(
    private val orderRepository: OrderRepository,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Result<List<Order>> {
        val userId = authRepository.getCurrentUserId()
        if (userId.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Usuario no autenticado"))
        }
        return orderRepository.getOrdersSnapshot(userId)
    }
}
