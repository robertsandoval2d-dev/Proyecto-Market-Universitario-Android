package com.market.univpe.feature.chatbot.domain.models

enum class DraftField {
    NAME,
    DESCRIPTION,
    PRICE,
    CATEGORY,
    TYPE,
    STOCK;

    companion object {
        fun fromWire(raw: String?): DraftField? {
            val normalized = raw?.trim().orEmpty()
            if (normalized.isEmpty()) return null
            return entries.firstOrNull { it.name.equals(normalized, ignoreCase = true) }
        }
    }
}
