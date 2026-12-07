package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.auth.domain.usecases.GetCurrentUserIdUseCase
import com.market.univpe.feature.business.domain.models.Product
import com.market.univpe.feature.business.domain.repositories.ProductRepository
import com.market.univpe.feature.chatbot.domain.mappers.toChatSearchCandidate
import com.market.univpe.feature.chatbot.domain.mappers.toProductSummary
import com.market.univpe.feature.chatbot.domain.models.ChatDataError
import com.market.univpe.feature.chatbot.domain.models.ChatDataException
import com.market.univpe.feature.chatbot.domain.models.ProductSummary
import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy
import com.market.univpe.feature.home.domain.usecases.SearchProductsUseCase
import com.market.univpe.feature.user.domain.repositories.UserRepository
import com.market.univpe.feature.user.domain.usecases.AddRecentSearchUseCase
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull

data class ChatSearchResult(
    val items: List<ProductSummary>,
    val totalCount: Int
)

class SearchProductsForChatUseCase @Inject constructor(
    private val productRepository: ProductRepository,
    private val userRepository: UserRepository,
    private val searchProductsUseCase: SearchProductsUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val addRecentSearchUseCase: AddRecentSearchUseCase
) {
    private class Loaded(
        val ownBusinessId: String?,
        val catalog: Result<List<Product>>
    )

    /** Falla siempre con [ChatDataException]; nunca con el mensaje crudo de una excepción. */
    suspend operator fun invoke(query: String): Result<ChatSearchResult> {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            return Result.success(ChatSearchResult(items = emptyList(), totalCount = 0))
        }

        val uid = getCurrentUserIdUseCase().orEmpty()
        if (uid.isBlank()) {
            return Result.failure(ChatDataException(ChatDataError.NO_SESSION))
        }

        // Una sola lectura acotada (no un listener sobre toda la colección), en paralelo con
        // la consulta del negocio propio; si esta última falla simplemente no se excluye nada.
        val loaded = withTimeoutOrNull(ChatbotPolicy.CATALOG_TIMEOUT_MS) {
            coroutineScope {
                val user = async { userRepository.getUser(uid) }
                val catalog = async { productRepository.getAvailableProducts(ChatbotPolicy.CATALOG_QUERY_LIMIT) }
                Loaded(
                    ownBusinessId = user.await().getOrNull()?.businessId,
                    catalog = catalog.await()
                )
            }
        } ?: return Result.failure(ChatDataException(ChatDataError.TIMEOUT))

        coroutineContext.ensureActive()

        val products = loaded.catalog.getOrElse { error ->
            return Result.failure(ChatDataException(ChatDataError.UNAVAILABLE, error))
        }

        val ownBusinessId = loaded.ownBusinessId
        val candidates = products
            .filter { product ->
                val isNotOwnProduct =
                    ownBusinessId.isNullOrBlank() || product.businessId != ownBusinessId
                isNotOwnProduct && product.isAvailable && (product.stock ?: 1) > 0
            }
            .map { it.toChatSearchCandidate() }

        val matched = searchProductsUseCase(candidates, cleanQuery)
        val summaries = matched
            .take(ChatbotPolicy.SEARCH_MAX_CARDS)
            .map { it.toProductSummary() }

        // Historial de búsquedas: mejor esfuerzo; la cancelación NO se traga.
        try {
            addRecentSearchUseCase(uid, cleanQuery)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // No crítico
        }

        return Result.success(
            ChatSearchResult(
                items = summaries,
                totalCount = matched.size
            )
        )
    }
}
