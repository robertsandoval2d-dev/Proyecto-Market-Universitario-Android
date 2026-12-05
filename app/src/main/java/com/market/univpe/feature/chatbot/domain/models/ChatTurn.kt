package com.market.univpe.feature.chatbot.domain.models

data class ChatTurn(
    val role: ChatRole,
    val text: String
)
