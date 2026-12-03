package com.market.univpe.feature.orders.domain.usecases

import com.market.univpe.feature.auth.domain.repositories.AuthRepository
import com.market.univpe.feature.orders.domain.models.OrderStatus
import com.market.univpe.feature.orders.domain.repositories.OrderRepository
import com.market.univpe.feature.orders.domain.utils.PinGenerator
import javax.inject.Inject

class VerifyOrderPinUseCase @Inject constructor(
    private val orderRepository: OrderRepository,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(orderId: String, enteredPin: String): Result<Unit> {
        val cleanPin = enteredPin.trim()
        if (!PinGenerator.isValidFormat(cleanPin)) {
            return Result.failure(Exception("El PIN debe tener exactamente 4 dígitos numéricos"))
        }

        val uid = authRepository.getCurrentUserId()
            ?: return Result.failure(Exception("Sesión no iniciada"))

        val order = orderRepository.getOrderById(orderId)
            ?: return Result.failure(Exception("Pedido no encontrado"))

        if (order.sellerId != uid) {
            return Result.failure(Exception("Solo el vendedor puede validar la entrega"))
        }

        if (order.status == OrderStatus.COMPLETED || order.isPinVerified) {
            return Result.failure(Exception("Este pedido ya fue entregado y verificado"))
        }

        if (order.status == OrderStatus.REJECTED) {
            return Result.failure(Exception("No se puede completar un pedido rechazado"))
        }

        if (order.deliveryPin.isNotBlank() && order.deliveryPin != cleanPin) {
            return Result.failure(Exception("PIN incorrecto. Solicita el código de 4 dígitos al comprador"))
        }

        return orderRepository.confirmDeliveryWithPin(orderId)
    }
}