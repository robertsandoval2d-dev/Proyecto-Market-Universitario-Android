package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.auth.domain.usecases.GetCurrentUserIdUseCase
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.models.BotReply
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.ChatbotException
import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy
import com.market.univpe.feature.chatbot.domain.policy.ChatbotQuotaGuard
import com.market.univpe.feature.chatbot.domain.policy.QuotaDecision
import com.market.univpe.feature.chatbot.domain.policy.ResponseSanitizer
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotRepository
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotSessionRepository
import javax.inject.Inject

class SendChatMessageUseCase @Inject constructor(
    private val repository: ChatbotRepository,
    private val sessionRepository: ChatbotSessionRepository,
    private val quotaGuard: ChatbotQuotaGuard,
    private val sanitizer: ResponseSanitizer,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase
) {
    suspend operator fun invoke(
        userText: String,
        activeDraft: ProductDraft?
    ): Result<BotReply> {
        if (!repository.isAvailable()) {
            return Result.failure(ChatbotException(ChatbotError.NotConfigured))
        }

        val uid = getCurrentUserIdUseCase().orEmpty()
        val nowMillis = System.currentTimeMillis()

        when (val decision = quotaGuard.check(uid = uid, nowMillis = nowMillis)) {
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
            QuotaDecision.Allowed -> Unit
        }

        val cleanUserText = userText.trim().take(ChatbotPolicy.INPUT_MAX_CHARS)
        val fullHistory = sessionRepository.history(uid)

        val firstAttempt = repository.sendMessage(
            history = fullHistory,
            userText = cleanUserText,
            draft = activeDraft
        )

        val finalAttempt = if (
            firstAttempt.isFailure &&
            (firstAttempt.exceptionOrNull() as? ChatbotException)?.error is ChatbotError.RequestTooLarge &&
            fullHistory.size > 2
        ) {
            repository.sendMessage(
                history = fullHistory.takeLast(2),
                userText = cleanUserText,
                draft = activeDraft
            )
        } else {
            firstAttempt
        }

        return finalAttempt.fold(
            onSuccess = { rawReply ->
                quotaGuard.recordCall(uid = uid, nowMillis = System.currentTimeMillis())
                val sanitizedText = sanitizer.sanitize(rawReply.text, rawReply.intent)
                Result.success(rawReply.copy(text = sanitizedText))
            },
            onFailure = { throwable ->
                val botError = (throwable as? ChatbotException)?.error ?: ChatbotError.Unknown
                if (botError is ChatbotError.RateLimited) {
                    quotaGuard.onRateLimited(
                        retryAfterSeconds = botError.retryAfterSeconds,
                        isDaily = botError.isDaily,
                        nowMillis = System.currentTimeMillis()
                    )
                }
                Result.failure(ChatbotException(botError, throwable))
            }
        )
    }
}
