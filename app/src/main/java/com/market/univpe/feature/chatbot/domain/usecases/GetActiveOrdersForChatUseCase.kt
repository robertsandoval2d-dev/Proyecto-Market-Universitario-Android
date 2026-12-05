package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.auth.domain.usecases.GetCurrentUserIdUseCase
import com.market.univpe.feature.chatbot.data.mappers.toActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.ActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotSessionRepository
import com.market.univpe.feature.orders.domain.models.OrderStatus
import com.market.univpe.feature.orders.domain.usecases.GetMyPurchasesUseCase
import com.market.univpe.feature.orders.domain.usecases.GetMySalesUseCase
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withTimeoutOrNull

data class ChatActiveOrdersResult(
    val items: List<ActiveOrderSummary>,
    val extraCount: Int
)

class GetActiveOrdersForChatUseCase @Inject constructor(
    private val getMyPurchasesUseCase: GetMyPurchasesUseCase,
    private val getMySalesUseCase: GetMySalesUseCase,
    private val sessionRepository: ChatbotSessionRepository,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase
) {
    suspend operator fun invoke(
        nowMillis: Long = System.currentTimeMillis()
    ): Result<ChatActiveOrdersResult> {
        val uid = getCurrentUserIdUseCase().orEmpty()
        if (uid.isBlank()) {
            return Result.success(ChatActiveOrdersResult(items = emptyList(), extraCount = 0))
        }

        val cached = sessionRepository.getCachedOrders(uid, nowMillis)
        if (cached != null) {
            return Result.success(sliceOrders(cached))
        }

        return runCatching {
            coroutineScope {
                val purchasesDeferred = async {
                    withTimeoutOrNull(ChatbotPolicy.ORDERS_TIMEOUT_MS) {
                        getMyPurchasesUseCase().firstOrNull()
                    }.orEmpty()
                }
                val salesDeferred = async {
                    withTimeoutOrNull(ChatbotPolicy.ORDERS_TIMEOUT_MS) {
                        getMySalesUseCase().firstOrNull()
                    }.orEmpty()
                }

                val mergedOrders = (purchasesDeferred.await() + salesDeferred.await())
                    .distinctBy { it.id }
                    .filter { it.status == OrderStatus.PENDING || it.status == OrderStatus.PREPARING }
                    .sortedByDescending { it.updatedAt }

                val summaries = mergedOrders.map { it.toActiveOrderSummary(uid) }
                sessionRepository.putCachedOrders(uid, summaries, nowMillis)
                sliceOrders(summaries)
            }
        }
    }

    private fun sliceOrders(allActive: List<ActiveOrderSummary>): ChatActiveOrdersResult {
        val shown = allActive.take(ChatbotPolicy.ORDERS_MAX_CARDS)
        val extra = (allActive.size - shown.size).coerceAtLeast(0)
        return ChatActiveOrdersResult(
            items = shown,
            extraCount = extra
        )
    }
}
