package com.market.univpe.feature.chatbot.domain.models

sealed interface ChatbotError {
    data object NotConfigured : ChatbotError
    data object Unauthorized : ChatbotError
    data object ModelUnavailable : ChatbotError
    data class RateLimited(
        val retryAfterSeconds: Int,
        val isDaily: Boolean
    ) : ChatbotError
    data object RequestTooLarge : ChatbotError
    data object Overloaded : ChatbotError
    data object Offline : ChatbotError
    data object Timeout : ChatbotError
    data object BadResponse : ChatbotError
    data class LocalQuotaExceeded(
        val retryAfterSeconds: Int,
        val isDaily: Boolean
    ) : ChatbotError
    data object Unknown : ChatbotError
}

class ChatbotException(
    val error: ChatbotError,
    cause: Throwable? = null
) : Exception("ChatbotError: $error", cause)
