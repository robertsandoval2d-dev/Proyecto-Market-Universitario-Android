package com.market.univpe.feature.chatbot.data.mappers

import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.data.remote.dto.BotActionDto
import com.market.univpe.feature.chatbot.data.remote.dto.BotDraftPatchDto
import com.market.univpe.feature.chatbot.data.remote.dto.GroqChatResponseDto
import com.market.univpe.feature.chatbot.domain.models.ActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.BotIntent
import com.market.univpe.feature.chatbot.domain.models.BotReply
import com.market.univpe.feature.chatbot.domain.models.OrderParticipantRole
import com.market.univpe.feature.chatbot.domain.models.ProductDraftPatch
import com.market.univpe.feature.chatbot.domain.models.ProductSummary
import com.market.univpe.feature.home.domain.models.FeedProduct
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus

fun BotActionDto.toDomain(response: GroqChatResponseDto): BotReply {
    val parsedIntent = BotIntent.fromWire(intent)
    val sanitizedQuery = query?.trim()?.takeIf { it.isNotEmpty() }
    val draftPatch = draft?.toDomain()
    return BotReply(
        intent = parsedIntent,
        text = reply.orEmpty().trim(),
        query = sanitizedQuery,
        draftPatch = draftPatch,
        totalTokens = response.usage?.totalTokens
    )
}

fun BotDraftPatchDto.toDomain(): ProductDraftPatch? {
    val parsedType = type?.trim()?.uppercase()?.let { raw ->
        runCatching { ItemType.valueOf(raw) }.getOrNull()
    }
    val patch = ProductDraftPatch(
        name = name?.trim()?.takeIf { it.isNotEmpty() },
        description = description?.trim()?.takeIf { it.isNotEmpty() },
        price = price,
        categoryId = category?.trim()?.uppercase()?.takeIf { it.isNotEmpty() },
        type = parsedType,
        stock = stock
    )
    return if (patch.isEmpty()) null else patch
}

fun ProductDraft.toWireMap(): Map<String, Any?> {
    return linkedMapOf<String, Any?>(
        "name" to name,
        "description" to description,
        "price" to price,
        "category" to categoryId,
        "type" to type?.name,
        "stock" to stock
    ).filterValues { it != null }
}

fun FeedProduct.toProductSummary(): ProductSummary {
    return ProductSummary(
        id = id,
        name = name,
        price = price,
        imageUrl = imageUrl,
        businessName = businessName
    )
}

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
