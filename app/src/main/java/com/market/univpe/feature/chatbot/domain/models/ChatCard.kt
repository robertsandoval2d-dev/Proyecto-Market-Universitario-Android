package com.market.univpe.feature.chatbot.domain.models

import com.market.univpe.feature.business.domain.models.ProductDraft

enum class BusinessGateReason {
    NO_BUSINESS,
    SUSPENDED
}

sealed interface ChatCard {
    data class ProductResults(
        val items: List<ProductSummary>,
        val totalCount: Int
    ) : ChatCard

    data class ActiveOrders(
        val items: List<ActiveOrderSummary>,
        val extraCount: Int
    ) : ChatCard

    data class BusinessGate(
        val reason: BusinessGateReason
    ) : ChatCard

    data class DraftReady(
        val draft: ProductDraft
    ) : ChatCard
}
