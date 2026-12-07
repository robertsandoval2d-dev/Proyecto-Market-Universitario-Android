package com.market.univpe.feature.chatbot.domain.mappers

import com.market.univpe.feature.business.domain.models.Product
import com.market.univpe.feature.chatbot.domain.models.ActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.OrderParticipantRole
import com.market.univpe.feature.chatbot.domain.models.ProductSummary
import com.market.univpe.feature.home.domain.models.FeedProduct
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus

// Mapeos dominio -> dominio. Viven en la capa de dominio para que los casos de uso
// no importen nada de `data`.

fun FeedProduct.toProductSummary(): ProductSummary {
    return ProductSummary(
        id = id,
        name = name,
        price = price,
        imageUrl = imageUrl,
        businessName = businessName
    )
}

/**
 * Adapta un [Product] al modelo que consume `SearchProductsUseCase`.
 * Replica las palabras clave del feed (descripción + negocio) para mantener la misma calidad de búsqueda.
 */
fun Product.toChatSearchCandidate(): FeedProduct {
    return FeedProduct(
        id = id,
        businessId = businessId,
        businessName = businessName,
        name = name,
        price = price,
        category = category,
        imageUrl = images.firstOrNull().orEmpty(),
        isAvailable = isAvailable,
        allTags = tags,
        searchKeywords = searchKeywords(),
        createdAt = createdAt
    )
}

private val KEYWORD_SPLIT_REGEX = Regex("[^\\p{L}\\p{N}]+")

private fun Product.searchKeywords(): List<String> =
    "$description $businessName"
        .lowercase()
        .split(KEYWORD_SPLIT_REGEX)
        .filter { it.length >= 4 }
        .distinct()
        .take(40)

fun Order.toActiveOrderSummary(currentUserId: String): ActiveOrderSummary {
    val isBuyer = buyerId == currentUserId
    val role = if (isBuyer) OrderParticipantRole.BUYER else OrderParticipantRole.SELLER
    val counterpartName = if (isBuyer) {
        businessName.ifBlank { "Vendedor" }
    } else {
        buyerName.ifBlank { "Comprador" }
    }

    val isActiveStatus = status == OrderStatus.PENDING || status == OrderStatus.PREPARING
    val normalizedPin = deliveryPin.trim()
    val visiblePin = if (
        isBuyer &&
        isActiveStatus &&
        !isPinVerified &&
        normalizedPin.length == 4 &&
        normalizedPin.all { it.isDigit() }
    ) {
        normalizedPin
    } else {
        null
    }

    return ActiveOrderSummary(
        orderId = id,
        productName = productName,
        quantity = quantity,
        totalPrice = totalPrice,
        statusLabel = status.displayName,
        role = role,
        counterpartName = counterpartName,
        meetingPointName = meetingPoint?.referenceName?.takeIf { it.isNotBlank() },
        pin = visiblePin
    )
}
