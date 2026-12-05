package com.market.univpe.feature.chatbot.domain.models

data class ProductSummary(
    val id: String,
    val name: String,
    val price: Double,
    val imageUrl: String?,
    val businessName: String
)
