package com.market.univpe.feature.orders.data.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus

data class OrderEntity(
    @DocumentId val id: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val buyerPhone: String = "",

    val sellerId: String = "",
    val businessId: String = "",
    val businessName: String = "",

    val productId: String = "",
    val productName: String = "",
    val productImage: String = "",
    val productPrice: Double = 0.0,

    val quantity: Int = 1,
    val totalPrice: Double = 0.0,
    val note: String = "",

    val meetingPoint: MeetingPointEntity? = null,
    val deliveryPin: String = "",
    @get:PropertyName("isPinVerified") @set:PropertyName("isPinVerified")
    var isPinVerified: Boolean = false,
    val pinVerifiedAt: Long? = null,

    val status: String = OrderStatus.PENDING.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

fun Order.toEntity() = OrderEntity(
    id = this.id,
    buyerId = this.buyerId,
    buyerName = this.buyerName,
    buyerPhone = this.buyerPhone,
    sellerId = this.sellerId,
    businessId = this.businessId,
    businessName = this.businessName,
    productId = this.productId,
    productName = this.productName,
    productImage = this.productImage,
    productPrice = this.productPrice,
    quantity = this.quantity,
    totalPrice = this.totalPrice,
    note = this.note,
    meetingPoint = this.meetingPoint?.toEntity(),
    deliveryPin = this.deliveryPin,
    isPinVerified = this.isPinVerified,
    pinVerifiedAt = this.pinVerifiedAt,
    status = this.status.name,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt
)

fun OrderEntity.toDomain() = Order(
    id = this.id,
    buyerId = this.buyerId,
    buyerName = this.buyerName,
    buyerPhone = this.buyerPhone,
    sellerId = this.sellerId,
    businessId = this.businessId,
    businessName = this.businessName,
    productId = this.productId,
    productName = this.productName,
    productImage = this.productImage,
    productPrice = this.productPrice,
    quantity = this.quantity,
    totalPrice = this.totalPrice,
    note = this.note,
    meetingPoint = this.meetingPoint?.toDomain(),
    deliveryPin = this.deliveryPin,
    isPinVerified = this.isPinVerified,
    pinVerifiedAt = this.pinVerifiedAt,
    status = when (this.status) {
        "READY_FOR_PICKUP" -> OrderStatus.PREPARING
        else -> try { OrderStatus.valueOf(this.status) } catch (_: Exception) { OrderStatus.PENDING }
    },
    createdAt = this.createdAt,
    updatedAt = this.updatedAt
)
