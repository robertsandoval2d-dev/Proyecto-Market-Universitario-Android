package com.market.univpe.feature.chatbot.domain.models

enum class OrderParticipantRole {
    BUYER,
    SELLER
}

data class ActiveOrderSummary(
    val orderId: String,
    val productName: String,
    val quantity: Int,
    val totalPrice: Double,
    val statusLabel: String,
    val role: OrderParticipantRole,
    val counterpartName: String,
    val meetingPointName: String?,
    val pin: String?
)
