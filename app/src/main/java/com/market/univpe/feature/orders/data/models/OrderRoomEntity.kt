package com.market.univpe.feature.orders.data.models

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.market.univpe.feature.orders.domain.models.MeetingPoint
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus

data class MeetingPointRoomEmbedded(
    val latitude: Double,
    val longitude: Double,
    val referenceName: String,
    val addressDetail: String,
    val isWithinCampus: Boolean
)

fun MeetingPoint.toRoomEmbedded() = MeetingPointRoomEmbedded(
    latitude = this.latitude,
    longitude = this.longitude,
    referenceName = this.referenceName,
    addressDetail = this.addressDetail,
    isWithinCampus = this.isWithinCampus
)

fun MeetingPointRoomEmbedded.toDomain() = MeetingPoint(
    latitude = this.latitude,
    longitude = this.longitude,
    referenceName = this.referenceName,
    addressDetail = this.addressDetail,
    isWithinCampus = this.isWithinCampus
)

@Entity(tableName = "orders")
data class OrderRoomEntity(
    @PrimaryKey val id: String,
    val buyerId: String,
    val buyerName: String,
    val buyerPhone: String,
    val sellerId: String,
    val businessId: String,
    val businessName: String,
    val productId: String,
    val productName: String,
    val productImage: String,
    val productPrice: Double,
    val quantity: Int,
    val totalPrice: Double,
    val note: String,
    @Embedded(prefix = "meeting_")
    val meetingPoint: MeetingPointRoomEmbedded? = null,
    val deliveryPin: String = "",
    val isPinVerified: Boolean = false,
    val pinVerifiedAt: Long? = null,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isSale: Boolean,
    val isSynced: Boolean = true
)

fun Order.toRoomEntity(isSynced: Boolean = true) = OrderRoomEntity(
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
    meetingPoint = this.meetingPoint?.toRoomEmbedded(),
    deliveryPin = this.deliveryPin,
    isPinVerified = this.isPinVerified,
    pinVerifiedAt = this.pinVerifiedAt,
    status = this.status.name,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt,
    isSale = this.isSale,
    isSynced = isSynced
)

fun OrderRoomEntity.toDomain() = Order(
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
    updatedAt = this.updatedAt,
    isSale = this.isSale
)
