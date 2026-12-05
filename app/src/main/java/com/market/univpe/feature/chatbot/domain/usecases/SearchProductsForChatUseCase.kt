package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.auth.domain.usecases.GetCurrentUserIdUseCase
import com.market.univpe.feature.chatbot.data.mappers.toProductSummary
import com.market.univpe.feature.chatbot.domain.content.ChatbotCannedReplies
import com.market.univpe.feature.chatbot.domain.models.ProductSummary
import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy
import com.market.univpe.feature.home.domain.usecases.GetFeedProductsUseCase
import com.market.univpe.feature.home.domain.usecases.SearchProductsUseCase
import com.market.univpe.feature.user.domain.usecases.AddRecentSearchUseCase
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

data class ChatSearchResult(
    val items: List<ProductSummary>,
    val totalCount: Int
)

class SearchProductsForChatUseCase @Inject constructor(
    private val getFeedProductsUseCase: GetFeedProductsUseCase,
    private val searchProductsUseCase: SearchProductsUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val addRecentSearchUseCase: AddRecentSearchUseCase
) {
    suspend operator fun invoke(query: String): Result<ChatSearchResult> {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            return Result.success(ChatSearchResult(items = emptyList(), totalCount = 0))
        }

        val feedResult = runCatching {
            withTimeoutOrNull(ChatbotPolicy.CATALOG_TIMEOUT_MS) {
                getFeedProductsUseCase().first()
            }
        }

        val products = feedResult.getOrNull()
            ?: return Result.failure(IllegalStateException(ChatbotCannedReplies.CATALOG_UNAVAILABLE))

        val matched = searchProductsUseCase(products, cleanQuery)
        val summaries = matched
            .take(ChatbotPolicy.SEARCH_MAX_CARDS)
            .map { it.toProductSummary() }

        val uid = getCurrentUserIdUseCase()
        if (!uid.isNullOrBlank()) {
            runCatching { addRecentSearchUseCase(uid, cleanQuery) }
        }

        return Result.success(
            ChatSearchResult(
                items = summaries,
                totalCount = matched.size
            )
        )
    }
}
