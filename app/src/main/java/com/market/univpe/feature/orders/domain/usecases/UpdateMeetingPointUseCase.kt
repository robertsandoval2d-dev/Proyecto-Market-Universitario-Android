package com.market.univpe.feature.orders.domain.usecases

import com.market.univpe.feature.auth.domain.repositories.AuthRepository
import com.market.univpe.feature.orders.domain.models.MeetingPoint
import com.market.univpe.feature.orders.domain.models.OrderStatus
import com.market.univpe.feature.orders.domain.repositories.OrderRepository
import com.market.univpe.feature.orders.domain.utils.CampusGeofence
import javax.inject.Inject

class UpdateMeetingPointUseCase @Inject constructor(
    private val orderRepository: OrderRepository,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(orderId: String, meetingPoint: MeetingPoint): Result<Unit> {
        val uid = authRepository.getCurrentUserId()
            ?: return Result.failure(Exception("Sesión no iniciada"))

        val order = orderRepository.getOrderById(orderId)
            ?: return Result.failure(Exception("Pedido no encontrado"))

        val isBuyer = order.buyerId == uid
        val isSeller = order.sellerId == uid

        if (!isBuyer && !isSeller) {
            return Result.failure(Exception("Solo el comprador o el vendedor pueden modificar el punto de encuentro"))
        }

        val allowedStatuses = if (isBuyer) {
            setOf(OrderStatus.PENDING, OrderStatus.PREPARING, OrderStatus.READY_FOR_PICKUP)
        } else {
            setOf(OrderStatus.PREPARING, OrderStatus.READY_FOR_PICKUP)
        }

        if (order.status !in allowedStatuses) {
            return Result.failure(Exception("No se puede cambiar el punto de encuentro en el estado actual del pedido"))
        }

        if (meetingPoint.referenceName.isBlank()) {
            return Result.failure(Exception("Ingresa un nombre de referencia dentro del campus"))
        }

        if (!CampusGeofence.isInsideUnmsmCampus(meetingPoint.latitude, meetingPoint.longitude)) {
            return Result.failure(Exception("El punto seleccionado está fuera de Ciudad Universitaria (UNMSM)"))
        }

        return orderRepository.updateMeetingPoint(
            orderId = orderId,
            meetingPoint = meetingPoint.copy(isWithinCampus = true)
        )
    }
}