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

    /**
     * @param pinsVisibleUntilMillis instante a partir del cual los PIN de entrega dejan de mostrarse.
     */
    data class ActiveOrders(
        val items: List<ActiveOrderSummary>,
        val extraCount: Int,
        val pinsVisibleUntilMillis: Long
    ) : ChatCard

    data class BusinessGate(
        val reason: BusinessGateReason
    ) : ChatCard

    /**
     * Instantánea del borrador en el momento de mostrarse la tarjeta.
     * [isOpened] pasa a `true` cuando ya se abrió el formulario con este borrador.
     */
    data class DraftReady(
        val draft: ProductDraft,
        val isOpened: Boolean = false
    ) : ChatCard
}
