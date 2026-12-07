package com.market.univpe.feature.chatbot.domain.models

import com.market.univpe.feature.business.domain.models.ItemType
import java.util.UUID

enum class ChatRole {
    USER,
    ASSISTANT
}

/** Operación exacta que se repite al pulsar "Reintentar" en un mensaje de error. */
sealed interface ChatRetry {
    /** Reprocesa el texto original del usuario (resuelve intent local o consulta al LLM). */
    data class Resend(val userText: String) : ChatRetry

    data class Search(val query: String) : ChatRetry

    data object ActiveOrders : ChatRetry

    data object StartPublish : ChatRetry
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: ChatRole,
    val text: String,
    val cards: List<ChatCard> = emptyList(),
    val isError: Boolean = false,
    val retry: ChatRetry? = null,
    /** Si no es null, se ofrece "Abrir formulario vacío" de este tipo (p. ej. sin conexión durante la publicación). */
    val manualFormItemType: ItemType? = null
)
