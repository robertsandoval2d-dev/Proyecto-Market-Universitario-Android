package com.market.univpe.feature.orders.domain.repositories

import android.net.Uri
import com.market.univpe.feature.orders.domain.models.MeetingPoint
import com.market.univpe.feature.orders.domain.models.Message
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus
import kotlinx.coroutines.flow.Flow

interface OrderRepository {
    suspend fun getOrders(): Result<List<Order>>
    fun getOrder(orderId: String): Flow<Order?>
    suspend fun getOrderById(orderId: String): Order?
    suspend fun getOrderRemote(orderId: String): Result<Order?>
    fun getMessagesForOrder(orderId: String): Flow<List<Message>>
    fun getAdminMessagesForOrder(orderId: String): Flow<List<Message>>

    suspend fun createOrder(order: Order): Result<Order>

    fun getOrdersByBuyer(buyerId: String): Flow<List<Order>>

    fun getOrdersBySeller(sellerId: String): Flow<List<Order>>

    /**
     * Lectura única y fresca (servidor) de los pedidos del usuario como comprador y vendedor.
     * Sincroniza Room respetando `isSynced` y falla si no hay respuesta del servidor
     * (no devuelve la caché local como si fuera actual).
     */
    suspend fun getOrdersSnapshot(userId: String): Result<List<Order>>

    suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit>

    suspend fun updateMeetingPoint(orderId: String, meetingPoint: MeetingPoint): Result<Unit>

    suspend fun confirmDeliveryWithPin(orderId: String): Result<Unit>

    suspend fun sendTextMessage(message: Message): Result<Unit>
    suspend fun sendVoiceMessage(message: Message, localAudioUri: Uri): Result<Unit>
}
