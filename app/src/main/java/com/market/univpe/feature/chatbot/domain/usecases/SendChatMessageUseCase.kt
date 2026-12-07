package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.auth.domain.usecases.GetCurrentUserIdUseCase
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.models.BotReply
import com.market.univpe.feature.chatbot.domain.models.ChatTurn
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.ChatbotException
import com.market.univpe.feature.chatbot.domain.models.consumesQuota
import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy
import com.market.univpe.feature.chatbot.domain.policy.ChatbotQuotaGuard
import com.market.univpe.feature.chatbot.domain.policy.QuotaDecision
import com.market.univpe.feature.chatbot.domain.policy.QuotaPermit
import com.market.univpe.feature.chatbot.domain.policy.ResponseSanitizer
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotRepository
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotSessionRepository
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

class SendChatMessageUseCase @Inject constructor(
    private val repository: ChatbotRepository,
    private val sessionRepository: ChatbotSessionRepository,
    private val quotaGuard: ChatbotQuotaGuard,
    private val sanitizer: ResponseSanitizer,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase
) {
    fun isAvailable(): Boolean = repository.isAvailable()

    /** Bloqueo vigente del usuario actual (fuente única: el guard). */
    fun currentBlock(nowMillis: Long = System.currentTimeMillis()): QuotaDecision.Blocked? {
        val uid = getCurrentUserIdUseCase().orEmpty()
        if (uid.isBlank()) return null
        return quotaGuard.peek(uid, nowMillis)
    }

    /**
     * Envía [userText] al asistente. El historial se lee ANTES de que el mensaje en curso
     * exista en él: el texto viaja una sola vez (campo `message` del contrato).
     */
    suspend operator fun invoke(
        userText: String,
        activeDraft: ProductDraft?
    ): Result<BotReply> {
        if (!repository.isAvailable()) {
            return Result.failure(ChatbotException(ChatbotError.NotConfigured))
        }

        val uid = getCurrentUserIdUseCase().orEmpty()
        if (uid.isBlank()) {
            return Result.failure(ChatbotException(ChatbotError.SessionExpired))
        }

        val permit: QuotaPermit = when (val decision = quotaGuard.tryAcquire(uid)) {
            is QuotaDecision.Blocked -> {
                return Result.failure(
                    ChatbotException(
                        ChatbotError.LocalQuotaExceeded(
                            retryAfterSeconds = decision.retryAfterSeconds,
                            isDaily = decision.isDaily
                        )
                    )
                )
            }
            is QuotaDecision.Allowed -> decision.permit
        }

        val cleanUserText = userText.trim().take(ChatbotPolicy.INPUT_MAX_CHARS)
        val history = sessionRepository.history(uid)

        val outcome = try {
            sendWithSmallerHistoryFallback(history, cleanUserText, activeDraft)
        } catch (e: CancellationException) {
            // Nadie recibirá el resultado: no se penaliza la cuota local.
            quotaGuard.release(permit)
            throw e
        }

        outcome.onSuccess { rawReply ->
            val sanitized = sanitizer.sanitize(rawReply.text, rawReply.intent)
            return Result.success(rawReply.copy(text = sanitized))
        }

        val throwable = outcome.exceptionOrNull()
        val exception = (throwable as? ChatbotException)
            ?: ChatbotException(ChatbotError.Unknown, throwable)
        val error = exception.error

        if (error is ChatbotError.RateLimited) {
            quotaGuard.onRateLimited(
                uid = uid,
                retryAfterSeconds = error.retryAfterSeconds,
                isDaily = error.isDaily
            )
        }
        if (!error.consumesQuota()) {
            quotaGuard.release(permit)
        }
        return Result.failure(exception)
    }

    private suspend fun sendWithSmallerHistoryFallback(
        history: List<ChatTurn>,
        userText: String,
        draft: ProductDraft?
    ): Result<BotReply> {
        val first = repository.sendMessage(history = history, userText = userText, draft = draft)
        val failure = (first.exceptionOrNull() as? ChatbotException)?.error
        // 413 no consume cuota en el backend: se reintenta una vez con el contexto mínimo.
        if (failure is ChatbotError.RequestTooLarge && history.size > 2) {
            return repository.sendMessage(
                history = history.takeLast(2),
                userText = userText,
                draft = draft
            )
        }
        return first
    }
}
