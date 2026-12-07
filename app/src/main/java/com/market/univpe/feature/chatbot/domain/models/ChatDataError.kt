package com.market.univpe.feature.chatbot.domain.models

/** Errores tipados de las herramientas locales del chat (búsqueda, pedidos). */
enum class ChatDataError {
    NO_SESSION,
    TIMEOUT,
    UNAVAILABLE
}

class ChatDataException(
    val error: ChatDataError,
    cause: Throwable? = null
) : Exception("ChatDataError: $error", cause)
