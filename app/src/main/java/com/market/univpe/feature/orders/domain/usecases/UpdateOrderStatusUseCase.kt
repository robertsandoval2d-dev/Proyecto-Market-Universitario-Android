package com.market.univpe.feature.orders.domain.usecases

import com.market.univpe.feature.business.domain.repositories.ProductRepository
import com.market.univpe.feature.orders.domain.models.OrderStatus
import com.market.univpe.feature.orders.domain.repositories.OrderRepository
import javax.inject.Inject

class UpdateOrderStatusUseCase @Inject constructor(
    private val orderRepository: OrderRepository,
    private val productRepository: ProductRepository
) {
    suspend operator fun invoke(orderId: String, newStatus: OrderStatus): Result<Unit> {
        val result = orderRepository.updateOrderStatus(orderId, newStatus)
        if (result.isSuccess) {
            val order = orderRepository.getOrderById(orderId)
            if (order != null && order.productId.isNotBlank()) {
                when (newStatus) {
                    OrderStatus.COMPLETED -> {
                        // Incrementar ventas del producto (el stock y stock reservado ya fueron ajustados en la transacción atómica de Firestore)
                        productRepository.incrementSalesCount(order.productId)
                    }
                    else -> {}
                }
            }
        }
        return result
    }
}
