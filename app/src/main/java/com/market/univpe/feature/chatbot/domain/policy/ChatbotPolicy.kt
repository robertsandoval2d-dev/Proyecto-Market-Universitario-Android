package com.market.univpe.feature.chatbot.domain.policy

import com.market.univpe.feature.business.domain.usecases.CreateProductUseCase

object ChatbotPolicy {
    const val INPUT_MAX_CHARS = 200
    const val HISTORY_MAX_MESSAGES = 6
    const val HISTORY_MAX_CHARS_PER_MESSAGE = 240
    const val SESSION_MAX_MESSAGES = 60

    const val SEARCH_MAX_CARDS = 3
    const val ORDERS_MAX_CARDS = 5
    const val ORDERS_CACHE_TTL_MS = 20_000L

    const val CATALOG_TIMEOUT_MS = 4_000L
    const val ORDERS_TIMEOUT_MS = 3_000L

    const val MAX_LINES = 3
    const val MAX_BULLETS = 5
    const val MAX_LINES_OUT_OF_SCOPE = 2
    const val MAX_LINE_CHARS = 160
    const val MAX_REPLY_CHARS = 450

    const val LLM_CALLS_PER_MINUTE = 6
    const val LLM_CALLS_PER_DAY = 30

    val DRAFT_NAME_LENGTH = 3..60
    val DRAFT_DESCRIPTION_LENGTH = 10..280
    const val PRICE_MIN = 0.10
    const val PRICE_MAX = CreateProductUseCase.MAX_PRODUCT_PRICE
    val STOCK_RANGE = 1..CreateProductUseCase.MAX_PRODUCT_STOCK
}
