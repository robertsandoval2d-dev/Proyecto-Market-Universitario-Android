package com.market.univpe.feature.chatbot.domain.models

sealed interface ChatbotError {
    /** La URL del proxy no está configurada en BuildConfig. */
    data object NotConfigured : ChatbotError

    /** No hay usuario autenticado o el backend rechazó el ID token (401). */
    data object SessionExpired : ChatbotError

    /** No se pudo obtener o el backend rechazó el token de App Check. */
    data object AppCheckFailed : ChatbotError

    /** El backend rechazó al usuario (cuenta restringida / 403 genérico). */
    data object Forbidden : ChatbotError

    /** El backend indica indisponibilidad persistente del servicio (503 SERVICE_UNAVAILABLE). */
    data object ServiceUnavailable : ChatbotError

    /** Límite impuesto por el backend (429). */
    data class RateLimited(
        val retryAfterSeconds: Int,
        val isDaily: Boolean
    ) : ChatbotError

    /** Límite local (guard de cuota del cliente). */
    data class LocalQuotaExceeded(
        val retryAfterSeconds: Int,
        val isDaily: Boolean
    ) : ChatbotError

    data object RequestTooLarge : ChatbotError
    data object Overloaded : ChatbotError
    data object Offline : ChatbotError
    data object Timeout : ChatbotError
    data object BadResponse : ChatbotError
    data object Unknown : ChatbotError
}

class ChatbotException(
    val error: ChatbotError,
    cause: Throwable? = null
) : Exception("ChatbotError: $error", cause)

/**
 * Indica si, tras este error, la llamada pudo haber consumido cuota real del backend.
 * Los errores que ocurren ANTES de que el backend procese la petición (sin red, sin sesión,
 * rechazo de App Check, payload inválido) devuelven el permiso de cuota local.
 */
fun ChatbotError.consumesQuota(): Boolean = when (this) {
    ChatbotError.NotConfigured,
    ChatbotError.SessionExpired,
    ChatbotError.AppCheckFailed,
    ChatbotError.Forbidden,
    ChatbotError.RequestTooLarge,
    ChatbotError.Offline,
    is ChatbotError.LocalQuotaExceeded -> false

    ChatbotError.ServiceUnavailable,
    is ChatbotError.RateLimited,
    ChatbotError.Overloaded,
    ChatbotError.Timeout,
    ChatbotError.BadResponse,
    ChatbotError.Unknown -> true
}
