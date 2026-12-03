package com.market.univpe.feature.orders.domain.usecases

import com.market.univpe.feature.auth.domain.repositories.AuthRepository
import com.market.univpe.feature.business.domain.repositories.BusinessRepository
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus
import com.market.univpe.feature.orders.domain.models.ProductRequest
import com.market.univpe.feature.orders.domain.repositories.OrderRepository
import com.market.univpe.feature.orders.domain.utils.CampusGeofence
import com.market.univpe.feature.orders.domain.utils.PinGenerator
import com.market.univpe.feature.user.domain.repositories.UserRepository
import javax.inject.Inject

class CreateOrderRequestUseCase @Inject constructor(
    private val orderRepository: OrderRepository,
    private val businessRepository: BusinessRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(request: ProductRequest): Result<Order> {
        val uid = authRepository.getCurrentUserId() ?: throw Exception("No se encontró el usuario actual")
        val clientInfo = userRepository.getUser(uid).fold(
            onSuccess = { client ->
                client ?: throw Exception("No se encontró la información del cliente")
            },
            onFailure = {
                throw Exception("No se pudo obtener la información del cliente")
            }
        )
        val businessInfo = businessRepository.getBusiness(request.businessId).fold(
            onSuccess = { business ->
                business ?: throw Exception("No se encontró la información del negocio")
            },
            onFailure = {
                throw Exception("No se pudo obtener la información del negocio")
            }
        )

        if (businessInfo.ownerId == uid || clientInfo.businessId == businessInfo.id) {
            throw Exception("No puedes crear una orden para tu propio negocio")
        }

        val validatedMeetingPoint = request.meetingPoint?.let { mp ->
            if (mp.referenceName.isBlank()) {
                throw Exception("Debes indicar una referencia para el punto de encuentro")
            }
            if (!CampusGeofence.isInsideUnmsmCampus(mp.latitude, mp.longitude)) {
                throw Exception("El punto de encuentro debe estar dentro de Ciudad Universitaria (UNMSM)")
            }
            mp.copy(isWithinCampus = true)
        }

        val order = Order(
            buyerId = clientInfo.id,
            buyerName = clientInfo.name,
            buyerPhone = clientInfo.phone,

            sellerId = businessInfo.ownerId,
            businessId = businessInfo.id,
            businessName = businessInfo.name,

            productId = request.id,
            productName = request.name,
            productImage = request.imageUrl,
            productPrice = request.price,

            quantity = request.quantity,
            totalPrice = request.quantity * request.price,
            note = request.note,

            meetingPoint = validatedMeetingPoint,
            deliveryPin = PinGenerator.generate(),
            isPinVerified = false,
            pinVerifiedAt = null,

            status = OrderStatus.PENDING
        )

        return orderRepository.createOrder(order)
    }
}