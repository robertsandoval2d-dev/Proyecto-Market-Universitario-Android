package com.market.univpe.feature.chatbot.domain.models

enum class BotIntent {
    CHAT,
    SEARCH_PRODUCT,
    SHOW_ACTIVE_ORDERS,
    HOW_TO_ORDER,
    SAFE_POINTS,
    DRAFT_PRODUCT,
    OUT_OF_SCOPE;

    companion object {
        fun fromWire(raw: String?): BotIntent {
            val normalized = raw?.trim()?.uppercase() ?: return CHAT
            return entries.firstOrNull { it.name == normalized } ?: CHAT
        }
    }
}
