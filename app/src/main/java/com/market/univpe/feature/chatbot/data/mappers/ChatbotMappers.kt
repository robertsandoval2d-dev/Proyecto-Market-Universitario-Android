package com.market.univpe.feature.chatbot.data.mappers

import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.data.remote.dto.BotDraftDto
import com.market.univpe.feature.chatbot.data.remote.dto.ChatTurnDto
import com.market.univpe.feature.chatbot.data.remote.dto.ChatbotProxyErrorDto
import com.market.univpe.feature.chatbot.data.remote.dto.ChatbotProxyErrorEnvelopeDto
import com.market.univpe.feature.chatbot.data.remote.dto.ChatbotProxyRequestDto
import com.market.univpe.feature.chatbot.data.remote.dto.ChatbotProxyResponseDto
import com.market.univpe.feature.chatbot.domain.models.BotIntent
import com.market.univpe.feature.chatbot.domain.models.BotReply
import com.market.univpe.feature.chatbot.domain.models.ChatRole
import com.market.univpe.feature.chatbot.domain.models.ChatTurn
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.ChatbotException
import com.market.univpe.feature.chatbot.domain.models.DraftField
import com.market.univpe.feature.chatbot.domain.models.ProductDraftPatch
import java.io.IOException
import java.io.InterruptedIOException
import javax.net.ssl.SSLException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.ceil

const val DEFAULT_RETRY_AFTER_SECONDS = 20

/** Umbral por encima del cual un 429 sin código explícito se considera límite diario. */
const val DAILY_RETRY_AFTER_THRESHOLD_SECONDS = 60

// ------------------------------------------------------------------ Request

fun buildProxyRequest(
    clientRequestId: String,
    history: List<ChatTurn>,
    userText: String,
    draft: ProductDraft?
): ChatbotProxyRequestDto {
    return ChatbotProxyRequestDto(
        clientRequestId = clientRequestId,
        message = userText.trim(),
        history = history.map { turn ->
            ChatTurnDto(
                role = when (turn.role) {
                    ChatRole.USER -> "user"
                    ChatRole.ASSISTANT -> "assistant"
                },
                text = turn.text
            )
        },
        draft = draft?.takeUnless { it.isEmpty() }?.toWireDto()
    )
}

fun ProductDraft.toWireDto(): BotDraftDto = BotDraftDto(
    name = name,
    description = description,
    price = price,
    category = categoryId,
    type = type?.name,
    stock = stock
)

// ----------------------------------------------------------------- Response

/**
 * Convierte la respuesta del proxy. Devuelve `null` si no hay nada utilizable
 * (intent ausente/desconocido y sin texto). Un intent válido con `reply` vacío ES válido:
 * SHOW_ACTIVE_ORDERS, SAFE_POINTS o HOW_TO_ORDER no necesitan texto del modelo.
 */
fun ChatbotProxyResponseDto.toBotReply(): BotReply? {
    val text = reply.orEmpty().trim()
    val parsedIntent = BotIntent.fromWireOrNull(intent)
        ?: return if (text.isNotEmpty()) BotReply(intent = BotIntent.CHAT, text = text) else null

    return BotReply(
        intent = parsedIntent,
        text = text,
        query = query?.trim()?.takeIf { it.isNotEmpty() },
        draftPatch = draft?.toPatch()
    )
}

fun BotDraftDto.toPatch(): ProductDraftPatch? {
    val parsedType = type?.trim()?.uppercase()?.let { raw ->
        runCatching { ItemType.valueOf(raw) }.getOrNull()
    }
    val patch = ProductDraftPatch(
        name = name?.trim()?.takeIf { it.isNotEmpty() },
        description = description?.trim()?.takeIf { it.isNotEmpty() },
        price = price,
        categoryId = category?.trim()?.uppercase()?.takeIf { it.isNotEmpty() },
        type = parsedType,
        stock = stock,
        clearFields = clearFields.orEmpty().mapNotNull { DraftField.fromWire(it) }.toSet()
    )
    return if (patch.isEmpty()) null else patch
}

// -------------------------------------------------------------------- Error

fun parseErrorEnvelope(gson: Gson, raw: String?): ChatbotProxyErrorDto? {
    if (raw.isNullOrBlank()) return null
    return try {
        gson.fromJson(raw, ChatbotProxyErrorEnvelopeDto::class.java)?.error
    } catch (_: JsonParseException) {
        null
    }
}

/** Segundos de `Retry-After` (entero o decimal); ignora fechas HTTP. */
fun parseRetryAfterSeconds(header: String?): Int? {
    val raw = header?.trim().orEmpty()
    if (raw.isEmpty()) return null
    raw.toIntOrNull()?.let { return it.coerceAtLeast(1) }
    raw.toDoubleOrNull()?.let { if (it.isFinite()) return ceil(it).toInt().coerceAtLeast(1) }
    return null
}

/** Traduce una respuesta HTTP de error del proxy al error de dominio. El `code` tiene prioridad. */
fun classifyHttpError(
    httpCode: Int,
    serverCode: String?,
    retryAfterHeader: String?,
    retryAfterBodySeconds: Int?
): ChatbotError {
    val code = serverCode?.trim()?.uppercase()
    val retryAfter = parseRetryAfterSeconds(retryAfterHeader)
        ?: retryAfterBodySeconds?.takeIf { it > 0 }
        ?: DEFAULT_RETRY_AFTER_SECONDS

    // 1. El código explícito del backend siempre tiene prioridad sobre el estado HTTP.
    when (code) {
        "DAILY_QUOTA_EXCEEDED" -> return ChatbotError.RateLimited(retryAfter, isDaily = true)
        "RATE_LIMITED" -> return ChatbotError.RateLimited(retryAfter, isDaily = false)
        "UNAUTHENTICATED" -> return ChatbotError.SessionExpired
        "APP_CHECK_FAILED" -> return ChatbotError.AppCheckFailed
        "ACCOUNT_RESTRICTED" -> return ChatbotError.Forbidden
        "REQUEST_TOO_LARGE" -> return ChatbotError.RequestTooLarge
        "INVALID_REQUEST" -> return ChatbotError.BadResponse
        "SERVICE_UNAVAILABLE" -> return ChatbotError.ServiceUnavailable
        "OVERLOADED" -> return ChatbotError.Overloaded
    }

    // 2. Sin código reconocido: se decide por el estado HTTP.
    return when (httpCode) {
        429 -> ChatbotError.RateLimited(retryAfter, isDaily = retryAfter > DAILY_RETRY_AFTER_THRESHOLD_SECONDS)
        401 -> ChatbotError.SessionExpired
        403 -> ChatbotError.Forbidden
        413 -> ChatbotError.RequestTooLarge
        400, 422 -> ChatbotError.BadResponse
        408, 504 -> ChatbotError.Timeout
        502, 503 -> ChatbotError.Overloaded
        else -> ChatbotError.Unknown
    }
}

/** Clasifica un fallo de transporte. Un timeout NO es "sin conexión". */
fun mapTransportError(e: Exception): ChatbotException {
    if (e is CancellationException) throw e
    val error = when (e) {
        is InterruptedIOException -> ChatbotError.Timeout // incluye SocketTimeoutException y callTimeout
        is SSLException -> ChatbotError.Unknown
        is IOException -> ChatbotError.Offline // UnknownHost, Connect, NoRouteToHost, reset...
        is JsonParseException -> ChatbotError.BadResponse
        else -> ChatbotError.Unknown
    }
    return ChatbotException(error, e)
}
