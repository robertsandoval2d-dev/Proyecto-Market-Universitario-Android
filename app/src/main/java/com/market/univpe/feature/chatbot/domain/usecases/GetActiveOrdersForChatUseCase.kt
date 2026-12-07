package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.auth.domain.usecases.GetCurrentUserIdUseCase
import com.market.univpe.feature.chatbot.domain.mappers.toActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.ActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.ChatDataError
import com.market.univpe.feature.chatbot.domain.models.ChatDataException
import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotSessionRepository
import com.market.univpe.feature.orders.domain.models.OrderStatus
import com.market.univpe.feature.orders.domain.usecases.GetOrdersSnapshotUseCase
import javax.inject.Inject
import kotlinx.coroutines.withTimeoutOrNull

data class ChatActiveOrdersResult(
    val items: List<ActiveOrderSummary>,
    val extraCount: Int,
    val pinsVisibleUntilMillis: Long
)

class GetActiveOrdersForChatUseCase @Inject constructor(
    private val getOrdersSnapshotUseCase: GetOrdersSnapshotUseCase,
    private val sessionRepository: ChatbotSessionRepository,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase
) {
    /**
     * Falla con [ChatDataException]: un timeout o un error de red NUNCA se convierte en
     * "sin pedidos" (y por tanto tampoco se cachea como vacío).
     */
    suspend operator fun invoke(
        nowMillis: Long = System.currentTimeMillis()
    ): Result<ChatActiveOrdersResult> {
        val uid = getCurrentUserIdUseCase().orEmpty()
        if (uid.isBlank()) {
            return Result.failure(ChatDataException(ChatDataError.NO_SESSION))
        }

        sessionRepository.getCachedOrders(uid, nowMillis)?.let { cached ->
            return Result.success(slice(cached, nowMillis))
        }

        val snapshot = withTimeoutOrNull(ChatbotPolicy.ORDERS_TIMEOUT_MS) {
            getOrdersSnapshotUseCase()
        } ?: return Result.failure(ChatDataException(ChatDataError.TIMEOUT))

        val orders = snapshot.getOrElse { error ->
            return Result.failure(ChatDataException(ChatDataError.UNAVAILABLE, error))
        }

        val summaries = orders
            .filter { it.status == OrderStatus.PENDING || it.status == OrderStatus.PREPARING }
            .sortedByDescending { it.updatedAt }
            .map { it.toActiveOrderSummary(uid) }

        sessionRepository.putCachedOrders(uid, summaries, nowMillis)
        return Result.success(slice(summaries, nowMillis))
    }

    private fun slice(allActive: List<ActiveOrderSummary>, nowMillis: Long): ChatActiveOrdersResult {
        val shown = allActive.take(ChatbotPolicy.ORDERS_MAX_CARDS)
        return ChatActiveOrdersResult(
            items = shown,
            extraCount = (allActive.size - shown.size).coerceAtLeast(0),
            pinsVisibleUntilMillis = nowMillis + ChatbotPolicy.PIN_VISIBLE_TTL_MS
        )
    }
}
