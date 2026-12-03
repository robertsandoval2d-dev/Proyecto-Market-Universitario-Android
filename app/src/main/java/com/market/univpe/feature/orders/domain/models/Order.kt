package com.market.univpe.feature.orders.domain.models

data class Order(
    val id: String = "",

    // Cliente / Comprador
    val buyerId: String = "",
    val buyerName: String = "",
    val buyerPhone: String = "",

    // Vendedor
    val sellerId: String = "",
    val businessId: String = "",
    val businessName: String = "",

    // Producto
    val productId: String = "",
    val productName: String = "",
    val productImage: String = "",
    val productPrice: Double = 0.0,

    // Solicitud
    val quantity: Int = 1,
    val totalPrice: Double = 0.0,
    val note: String = "",

    // Encuentro Seguro y Validación por PIN
    val meetingPoint: MeetingPoint? = null,
    val deliveryPin: String = "",
    val isPinVerified: Boolean = false,
    val pinVerifiedAt: Long? = null,

    val status: OrderStatus = OrderStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isSale: Boolean = false
)
