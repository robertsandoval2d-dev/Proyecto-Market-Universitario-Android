package com.market.univpe.feature.chatbot.domain.models

import java.util.UUID

enum class ChatRole {
    USER,
    ASSISTANT
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: ChatRole,
    val text: String,
    val cards: List<ChatCard> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val isError: Boolean = false,
    val includeInHistory: Boolean = true
)
