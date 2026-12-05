package com.market.univpe.feature.chatbot.ui.chatbot

import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.PublishEligibility
import com.market.univpe.feature.chatbot.domain.models.QuickAction

data class ChatbotState(
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val isThinking: Boolean = false,
    val isOffline: Boolean = false,
    val aiUnavailable: ChatbotError? = null,
    val blockedUntilMillis: Long? = null,
    val blockedIsDaily: Boolean = false,
    val draft: ProductDraft = ProductDraft(),
    val eligibility: PublishEligibility? = null,
    val publishFlowActive: Boolean = false,
    val banner: String? = null,
    val lastUserText: String? = null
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
    data object OpenDraftInFormClicked : ChatbotEvent
    data object OpenEmptyFormClicked : ChatbotEvent
    data object RetryLastClicked : ChatbotEvent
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
