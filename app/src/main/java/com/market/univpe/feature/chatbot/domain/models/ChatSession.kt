package com.market.univpe.feature.chatbot.domain.models

import com.market.univpe.feature.business.domain.models.ProductDraft

/**
 * Estado de la conversación de un usuario. Mensajes, borrador y flujo de publicación
 * viven juntos para que nunca se desincronicen al destruirse el ViewModel.
 */
data class ChatSession(
    val messages: List<ChatMessage> = emptyList(),
    val draft: ProductDraft = ProductDraft(),
    val publishFlowActive: Boolean = false
)
