package com.market.univpe.feature.chatbot.ui.chatbot

import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.QuickAction

/** Bloqueo por cuota vigente. La fuente de verdad es `ChatbotQuotaGuard`. */
data class QuotaBlock(
    val untilMillis: Long,
    val isDaily: Boolean
)

data class ChatbotState(
    /** Proviene de la sesión (`ChatbotSessionRepository`), no se duplica en el ViewModel. */
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val isThinking: Boolean = false,
    val isOffline: Boolean = false,
    /** No nulo cuando el asistente no puede usarse (sin configurar, sesión expirada, cuenta restringida). */
    val aiUnavailable: ChatbotError? = null,
    val block: QuotaBlock? = null,
    /** Aviso transitorio y descartable. */
    val banner: String? = null
)

sealed interface ChatbotEvent {
    data class InputChanged(val text: String) : ChatbotEvent
    data object SendClicked : ChatbotEvent
    data class QuickActionClicked(val action: QuickAction) : ChatbotEvent
    data class ProductCardClicked(val productId: String) : ChatbotEvent
    data class OrderCardClicked(val orderId: String) : ChatbotEvent
    data object ViewAllFeedClicked : ChatbotEvent
    data object ViewAllOrdersClicked : ChatbotEvent
    data object GoToBusinessClicked : ChatbotEvent
    data class OpenDraftInFormClicked(val messageId: String) : ChatbotEvent
    data class OpenEmptyFormClicked(val itemType: ItemType) : ChatbotEvent
    data class RetryClicked(val messageId: String) : ChatbotEvent
    data object ClearConversationClicked : ChatbotEvent
    data object DismissBanner : ChatbotEvent
    data object BackClicked : ChatbotEvent
}

sealed interface ChatbotEffect {
    data class NavigateToProduct(val productId: String) : ChatbotEffect
    data class NavigateToOrderChat(val orderId: String) : ChatbotEffect
    data object NavigateToFeed : ChatbotEffect
    data object NavigateToOrdersTab : ChatbotEffect
    data object NavigateToBusinessTab : ChatbotEffect
    data class NavigateToEditItem(val itemType: ItemType, val draftId: String?) : ChatbotEffect
    data object NavigateBack : ChatbotEffect
    data object FocusInput : ChatbotEffect
}
