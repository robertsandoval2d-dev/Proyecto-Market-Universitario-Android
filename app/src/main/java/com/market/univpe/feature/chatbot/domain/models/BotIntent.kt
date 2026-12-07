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
        /** Devuelve `null` si el intent falta o no es reconocido. */
        fun fromWireOrNull(raw: String?): BotIntent? {
            val normalized = raw?.trim()?.uppercase() ?: return null
            return entries.firstOrNull { it.name == normalized }
        }
    }
}
