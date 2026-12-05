package com.market.univpe.feature.chatbot.ui.chatbot

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.market.univpe.feature.auth.domain.usecases.GetCurrentUserIdUseCase
import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.content.ChatbotCannedReplies
import com.market.univpe.feature.chatbot.domain.models.BotIntent
import com.market.univpe.feature.chatbot.domain.models.BotReply
import com.market.univpe.feature.chatbot.domain.models.BusinessGateReason
import com.market.univpe.feature.chatbot.domain.models.ChatCard
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatRole
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.ChatbotException
import com.market.univpe.feature.chatbot.domain.models.PublishEligibility
import com.market.univpe.feature.chatbot.domain.models.QuickAction
import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy
import com.market.univpe.feature.chatbot.domain.policy.DraftField
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotRepository
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotSessionRepository
import com.market.univpe.feature.chatbot.domain.usecases.ApplyDraftPatchUseCase
import com.market.univpe.feature.chatbot.domain.usecases.CheckPublishEligibilityUseCase
import com.market.univpe.feature.chatbot.domain.usecases.GetActiveOrdersForChatUseCase
import com.market.univpe.feature.chatbot.domain.usecases.GetSafeMeetingPointsUseCase
import com.market.univpe.feature.chatbot.domain.usecases.LocalIntent
import com.market.univpe.feature.chatbot.domain.usecases.ResolveLocalIntentUseCase
import com.market.univpe.feature.chatbot.domain.usecases.SearchProductsForChatUseCase
import com.market.univpe.feature.chatbot.domain.usecases.SendChatMessageUseCase
import com.market.univpe.feature.chatbot.domain.usecases.StageProductDraftUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.ceil

@HiltViewModel
class ChatbotViewModel @Inject constructor(
    private val sendChatMessageUseCase: SendChatMessageUseCase,
    private val resolveLocalIntentUseCase: ResolveLocalIntentUseCase,
    private val searchProductsForChatUseCase: SearchProductsForChatUseCase,
    private val getActiveOrdersForChatUseCase: GetActiveOrdersForChatUseCase,
    private val checkPublishEligibilityUseCase: CheckPublishEligibilityUseCase,
    private val applyDraftPatchUseCase: ApplyDraftPatchUseCase,
    private val stageProductDraftUseCase: StageProductDraftUseCase,
    private val getSafeMeetingPointsUseCase: GetSafeMeetingPointsUseCase,
    private val sessionRepository: ChatbotSessionRepository,
    private val chatbotRepository: ChatbotRepository,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase
) : ViewModel() {

    private val currentUid: String = getCurrentUserIdUseCase().orEmpty()

    private val _state = MutableStateFlow(
        ChatbotState(
            aiUnavailable = if (chatbotRepository.isAvailable()) null else ChatbotError.NotConfigured
        )
    )
    val state: StateFlow<ChatbotState> = _state.asStateFlow()

    private val _effects = Channel<ChatbotEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        observeSessionMessages()
    }

    private fun observeSessionMessages() {
        viewModelScope.launch {
            if (sessionRepository.getMessages(currentUid).isEmpty()) {
                appendAssistantMessage(
                    text = ChatbotCannedReplies.WELCOME,
                    includeInHistory = false
                )
            }
            sessionRepository.observeMessages(currentUid).collect { historyMessages ->
                _state.update { it.copy(messages = historyMessages) }
            }
        }
    }

    fun onEvent(event: ChatbotEvent) {
        when (event) {
            is ChatbotEvent.InputChanged -> {
                val limited = event.text.take(ChatbotPolicy.INPUT_MAX_CHARS)
                _state.update { it.copy(input = limited) }
            }

            ChatbotEvent.SendClicked -> handleSendClicked()

            is ChatbotEvent.QuickActionClicked -> handleQuickAction(event.action)

            is ChatbotEvent.ProductCardClicked -> {
                _effects.trySend(ChatbotEffect.NavigateToProduct(event.productId))
            }

            is ChatbotEvent.OrderCardClicked -> {
                _effects.trySend(ChatbotEffect.NavigateToOrderChat(event.orderId))
            }

            ChatbotEvent.ViewAllFeedClicked -> {
                _effects.trySend(ChatbotEffect.NavigateToFeed)
            }

            ChatbotEvent.ViewAllOrdersClicked -> {
                _effects.trySend(ChatbotEffect.NavigateToOrdersTab)
            }

            ChatbotEvent.GoToBusinessClicked -> {
                _effects.trySend(ChatbotEffect.NavigateToBusinessTab)
            }

            ChatbotEvent.OpenDraftInFormClicked -> handleOpenDraftInForm()

            ChatbotEvent.OpenEmptyFormClicked -> {
                _effects.trySend(
                    ChatbotEffect.NavigateToEditItem(
                        itemType = ItemType.PRODUCT,
                        draftId = null
                    )
                )
            }

            ChatbotEvent.RetryLastClicked -> handleRetryLast()

            ChatbotEvent.ClearConversationClicked -> handleClearConversation()

            ChatbotEvent.DismissBanner -> {
                _state.update { it.copy(banner = null) }
            }

            ChatbotEvent.BackClicked -> {
                _effects.trySend(ChatbotEffect.NavigateBack)
            }
        }
    }

    private fun handleQuickAction(action: QuickAction) {
        when (action) {
            QuickAction.SEARCH_PRODUCT -> {
                val prefix = action.inputPrefix.orEmpty()
                _state.update { it.copy(input = prefix) }
                _effects.trySend(ChatbotEffect.FocusInput)
            }

            QuickAction.ACTIVE_ORDERS -> {
                if (_state.value.isThinking) return
                appendUserMessage(text = "Mis pedidos activos", includeInHistory = false)
                viewModelScope.launch {
                    handleActiveOrders()
                }
            }

            QuickAction.HOW_TO_ORDER -> {
                if (_state.value.isThinking) return
                appendUserMessage(text = "¿Cómo hacer una orden?", includeInHistory = false)
                appendAssistantMessage(
                    text = ChatbotCannedReplies.HOW_TO_ORDER,
                    includeInHistory = false
                )
            }

            QuickAction.PUBLISH_PRODUCT -> {
                if (_state.value.isThinking) return
                viewModelScope.launch {
                    val eligibility = ensurePublishEligibility()
                    when (eligibility) {
                        is PublishEligibility.Eligible -> {
                            val prefix = action.inputPrefix.orEmpty()
                            _state.update {
                                it.copy(
                                    publishFlowActive = true,
                                    input = prefix
                                )
                            }
                            appendAssistantMessage(
                                text = ChatbotCannedReplies.PUBLISH_START,
                                includeInHistory = true
                            )
                            _effects.trySend(ChatbotEffect.FocusInput)
                        }

                        PublishEligibility.NoBusiness -> {
                            appendAssistantMessage(
                                text = ChatbotCannedReplies.NO_BUSINESS,
                                cards = listOf(ChatCard.BusinessGate(BusinessGateReason.NO_BUSINESS)),
                                includeInHistory = false
                            )
                        }

                        PublishEligibility.BusinessSuspended -> {
                            appendAssistantMessage(
                                text = ChatbotCannedReplies.BUSINESS_SUSPENDED,
                                cards = listOf(ChatCard.BusinessGate(BusinessGateReason.SUSPENDED)),
                                includeInHistory = false
                            )
                        }

                        is PublishEligibility.Failure -> {
                            appendAssistantMessage(
                                text = eligibility.message,
                                isError = true,
                                includeInHistory = false
                            )
                        }
                    }
                }
            }
        }
    }

    private fun handleSendClicked() {
        val current = _state.value
        val rawInput = current.input.trim().take(ChatbotPolicy.INPUT_MAX_CHARS)
        if (rawInput.isEmpty() || current.isThinking) return

        val localIntent = resolveLocalIntentUseCase(rawInput)

        // Si es una acción puramente local (búsqueda, pedidos, cómo ordenar, puntos seguros),
        // se ejecuta incluso si la IA remota está bloqueada por cuota.
        if (localIntent != null && localIntent !is LocalIntent.PublishStart && localIntent !is LocalIntent.DraftDescription) {
            _state.update { it.copy(input = "") }
            appendUserMessage(text = rawInput, includeInHistory = false)
            viewModelScope.launch {
                executePureLocalIntent(localIntent)
            }
            return
        }

        // Para rutas que requieren LLM, respetar bloqueos activos
        val now = System.currentTimeMillis()
        val blockedUntil = current.blockedUntilMillis
        if (blockedUntil != null && now < blockedUntil) {
            val remaining = ceil((blockedUntil - now) / 1_000.0).toInt().coerceAtLeast(1)
            val msg = if (current.blockedIsDaily) {
                ChatbotCannedReplies.DAILY_QUOTA_EXCEEDED
            } else {
                ChatbotCannedReplies.shortRateLimit(remaining)
            }
            _state.update { it.copy(banner = msg) }
            return
        }

        _state.update {
            it.copy(
                input = "",
                lastUserText = rawInput,
                banner = null
            )
        }
        appendUserMessage(text = rawInput, includeInHistory = true)

        viewModelScope.launch {
            if (localIntent is LocalIntent.PublishStart) {
                val eligibility = ensurePublishEligibility()
                when (eligibility) {
                    is PublishEligibility.Eligible -> {
                        _state.update { it.copy(publishFlowActive = true) }
                        val detail = localIntent.initialText.trim()
                        if (detail.isEmpty()) {
                            appendAssistantMessage(
                                text = ChatbotCannedReplies.PUBLISH_START,
                                includeInHistory = true
                            )
                        } else {
                            sendToLlm(userText = "Quiero publicar: $detail")
                        }
                    }

                    PublishEligibility.NoBusiness -> {
                        appendAssistantMessage(
                            text = ChatbotCannedReplies.NO_BUSINESS,
                            cards = listOf(ChatCard.BusinessGate(BusinessGateReason.NO_BUSINESS)),
                            includeInHistory = false
                        )
                    }

                    PublishEligibility.BusinessSuspended -> {
                        appendAssistantMessage(
                            text = ChatbotCannedReplies.BUSINESS_SUSPENDED,
                            cards = listOf(ChatCard.BusinessGate(BusinessGateReason.SUSPENDED)),
                            includeInHistory = false
                        )
                    }

                    is PublishEligibility.Failure -> {
                        appendAssistantMessage(
                            text = eligibility.message,
                            isError = true,
                            includeInHistory = false
                        )
                    }
                }
            } else if (localIntent is LocalIntent.DraftDescription) {
                val eligibility = ensurePublishEligibility()
                when (eligibility) {
                    is PublishEligibility.Eligible -> {
                        _state.update { it.copy(publishFlowActive = true) }
                        sendToLlm(userText = rawInput)
                    }

                    PublishEligibility.NoBusiness -> {
                        appendAssistantMessage(
                            text = ChatbotCannedReplies.NO_BUSINESS,
                            cards = listOf(ChatCard.BusinessGate(BusinessGateReason.NO_BUSINESS)),
                            includeInHistory = false
                        )
                    }

                    PublishEligibility.BusinessSuspended -> {
                        appendAssistantMessage(
                            text = ChatbotCannedReplies.BUSINESS_SUSPENDED,
                            cards = listOf(ChatCard.BusinessGate(BusinessGateReason.SUSPENDED)),
                            includeInHistory = false
                        )
                    }

                    is PublishEligibility.Failure -> {
                        appendAssistantMessage(
                            text = eligibility.message,
                            isError = true,
                            includeInHistory = false
                        )
                    }
                }
            } else {
                sendToLlm(userText = rawInput)
            }
        }
    }

    private suspend fun executePureLocalIntent(localIntent: LocalIntent) {
        when (localIntent) {
            is LocalIntent.Search -> handleSearch(localIntent.query)
            LocalIntent.ActiveOrders -> handleActiveOrders()
            LocalIntent.HowToOrder -> {
                appendAssistantMessage(
                    text = ChatbotCannedReplies.HOW_TO_ORDER,
                    includeInHistory = false
                )
            }
            LocalIntent.SafePoints -> {
                val points = getSafeMeetingPointsUseCase()
                appendAssistantMessage(
                    text = ChatbotCannedReplies.safeMeetingPoints(points),
                    includeInHistory = false
                )
            }
            is LocalIntent.PublishStart -> Unit
            is LocalIntent.DraftDescription -> Unit
        }
    }

    private suspend fun sendToLlm(userText: String) {
        val unavailable = _state.value.aiUnavailable
        if (unavailable != null) {
            appendAssistantMessage(
                text = ChatbotCannedReplies.ASSISTANT_UNAVAILABLE,
                isError = true,
                includeInHistory = false
            )
            return
        }

        _state.update { it.copy(isThinking = true) }

        val activeDraft = if (_state.value.publishFlowActive || !_state.value.draft.isEmpty()) {
            _state.value.draft
        } else {
            null
        }

        val result = sendChatMessageUseCase(
            userText = userText,
            activeDraft = activeDraft
        )

        _state.update { it.copy(isThinking = false) }

        result.fold(
            onSuccess = { reply ->
                _state.update { it.copy(isOffline = false, banner = null) }
                dispatchBotReply(reply)
            },
            onFailure = { throwable ->
                val error = (throwable as? ChatbotException)?.error ?: ChatbotError.Unknown
                handleLlmError(error)
            }
        )
    }

    private suspend fun dispatchBotReply(reply: BotReply) {
        when (reply.intent) {
            BotIntent.CHAT -> {
                val text = reply.text.ifBlank { ChatbotCannedReplies.GENERIC_ERROR }
                appendAssistantMessage(text = text, includeInHistory = true)
            }

            BotIntent.OUT_OF_SCOPE -> {
                val text = reply.text.ifBlank { ChatbotCannedReplies.OUT_OF_SCOPE_FALLBACK }
                appendAssistantMessage(text = text, includeInHistory = true)
            }

            BotIntent.SEARCH_PRODUCT -> {
                val query = reply.query?.trim().orEmpty()
                if (query.isEmpty()) {
                    appendAssistantMessage(
                        text = "¿Qué producto deseas buscar? Escríbelo y lo reviso en el catálogo.",
                        includeInHistory = true
                    )
                } else {
                    handleSearch(query)
                }
            }

            BotIntent.SHOW_ACTIVE_ORDERS -> {
                handleActiveOrders()
            }

            BotIntent.HOW_TO_ORDER -> {
                appendAssistantMessage(
                    text = ChatbotCannedReplies.HOW_TO_ORDER,
                    includeInHistory = false
                )
            }

            BotIntent.SAFE_POINTS -> {
                val points = getSafeMeetingPointsUseCase()
                appendAssistantMessage(
                    text = ChatbotCannedReplies.safeMeetingPoints(points),
                    includeInHistory = false
                )
            }

            BotIntent.DRAFT_PRODUCT -> {
                val eligibility = ensurePublishEligibility()
                when (eligibility) {
                    is PublishEligibility.Eligible -> {
                        val updateResult = applyDraftPatchUseCase(
                            currentDraft = _state.value.draft,
                            patch = reply.draftPatch
                        )
                        _state.update {
                            it.copy(
                                publishFlowActive = true,
                                draft = updateResult.draft
                            )
                        }

                        val validationErrorsText = updateResult.fieldErrors.values
                            .joinToString("\n")
                            .trim()

                        val isOnlyMissingDescription = !updateResult.isComplete &&
                            updateResult.missingFields == listOf(DraftField.DESCRIPTION)

                        val replyBody = when {
                            validationErrorsText.isNotEmpty() && reply.text.isNotBlank() ->
                                "$validationErrorsText\n${reply.text}"
                            validationErrorsText.isNotEmpty() ->
                                validationErrorsText
                            isOnlyMissingDescription ->
                                ChatbotCannedReplies.ASK_DESCRIPTION_IDEAS
                            reply.text.isNotBlank() ->
                                reply.text
                            updateResult.isComplete ->
                                "Ya tengo todos los datos listos. Puedes abrir el formulario para revisarlos y publicar."
                            else ->
                                "¿Qué otros detalles tiene tu producto o servicio?"
                        }

                        val cards = if (updateResult.isComplete) {
                            listOf(ChatCard.DraftReady(updateResult.draft))
                        } else {
                            emptyList()
                        }

                        if (isOnlyMissingDescription) {
                            _state.update { it.copy(input = ResolveLocalIntentUseCase.DESCRIPTION_PREFIX) }
                            _effects.trySend(ChatbotEffect.FocusInput)
                        }

                        appendAssistantMessage(
                            text = replyBody,
                            cards = cards,
                            includeInHistory = true
                        )
                    }

                    PublishEligibility.NoBusiness -> {
                        appendAssistantMessage(
                            text = ChatbotCannedReplies.NO_BUSINESS,
                            cards = listOf(ChatCard.BusinessGate(BusinessGateReason.NO_BUSINESS)),
                            includeInHistory = false
                        )
                    }

                    PublishEligibility.BusinessSuspended -> {
                        appendAssistantMessage(
                            text = ChatbotCannedReplies.BUSINESS_SUSPENDED,
                            cards = listOf(ChatCard.BusinessGate(BusinessGateReason.SUSPENDED)),
                            includeInHistory = false
                        )
                    }

                    is PublishEligibility.Failure -> {
                        appendAssistantMessage(
                            text = eligibility.message,
                            isError = true,
                            includeInHistory = false
                        )
                    }
                }
            }
        }
    }

    private suspend fun handleSearch(query: String) {
        _state.update { it.copy(isThinking = true) }
        val searchResult = searchProductsForChatUseCase(query)
        _state.update { it.copy(isThinking = false) }

        searchResult.fold(
            onSuccess = { data ->
                if (data.items.isEmpty()) {
                    appendAssistantMessage(
                        text = ChatbotCannedReplies.noSearchResults(query),
                        includeInHistory = false
                    )
                } else {
                    appendAssistantMessage(
                        text = ChatbotCannedReplies.SEARCH_RESULTS_HEADER,
                        cards = listOf(
                            ChatCard.ProductResults(
                                items = data.items,
                                totalCount = data.totalCount
                            )
                        ),
                        includeInHistory = false
                    )
                }
            },
            onFailure = { throwable ->
                appendAssistantMessage(
                    text = throwable.message ?: ChatbotCannedReplies.CATALOG_UNAVAILABLE,
                    isError = true,
                    includeInHistory = false
                )
            }
        )
    }

    private suspend fun handleActiveOrders() {
        _state.update { it.copy(isThinking = true) }
        val ordersResult = getActiveOrdersForChatUseCase()
        _state.update { it.copy(isThinking = false) }

        ordersResult.fold(
            onSuccess = { data ->
                if (data.items.isEmpty()) {
                    appendAssistantMessage(
                        text = ChatbotCannedReplies.NO_ACTIVE_ORDERS,
                        includeInHistory = false
                    )
                } else {
                    appendAssistantMessage(
                        text = ChatbotCannedReplies.ACTIVE_ORDERS_HEADER,
                        cards = listOf(
                            ChatCard.ActiveOrders(
                                items = data.items,
                                extraCount = data.extraCount
                            )
                        ),
                        includeInHistory = false
                    )
                }
            },
            onFailure = {
                appendAssistantMessage(
                    text = "No pude cargar tus pedidos activos en este momento.",
                    isError = true,
                    includeInHistory = false
                )
            }
        )
    }

    private suspend fun ensurePublishEligibility(): PublishEligibility {
        val cached = _state.value.eligibility
        if (cached is PublishEligibility.Eligible) {
            return cached
        }
        val checked = checkPublishEligibilityUseCase()
        _state.update { it.copy(eligibility = checked) }
        return checked
    }

    private fun handleOpenDraftInForm() {
        val stagedResult = stageProductDraftUseCase(_state.value.draft)
        stagedResult.fold(
            onSuccess = { staged ->
                _effects.trySend(
                    ChatbotEffect.NavigateToEditItem(
                        itemType = staged.itemType,
                        draftId = staged.draftId
                    )
                )
            },
            onFailure = { throwable ->
                _state.update {
                    it.copy(
                        banner = throwable.message
                            ?: "Completa los datos del producto antes de abrir el formulario."
                    )
                }
            }
        )
    }

    private fun handleRetryLast() {
        val lastText = _state.value.lastUserText ?: return
        if (_state.value.isThinking) return
        viewModelScope.launch {
            sendToLlm(userText = lastText)
        }
    }

    private fun handleClearConversation() {
        sessionRepository.clear(currentUid)
        _state.update {
            it.copy(
                draft = ProductDraft(),
                publishFlowActive = false,
                banner = null,
                lastUserText = null
            )
        }
        appendAssistantMessage(
            text = ChatbotCannedReplies.WELCOME,
            includeInHistory = false
        )
    }

    private fun handleLlmError(error: ChatbotError) {
        when (error) {
            ChatbotError.NotConfigured,
            ChatbotError.Unauthorized,
            ChatbotError.ModelUnavailable -> {
                _state.update {
                    it.copy(
                        aiUnavailable = error,
                        banner = ChatbotCannedReplies.ASSISTANT_UNAVAILABLE
                    )
                }
                appendAssistantMessage(
                    text = ChatbotCannedReplies.ASSISTANT_UNAVAILABLE,
                    isError = true,
                    includeInHistory = false
                )
            }

            is ChatbotError.RateLimited -> {
                val until = System.currentTimeMillis() + error.retryAfterSeconds * 1_000L
                val msg = if (error.isDaily) {
                    ChatbotCannedReplies.DAILY_QUOTA_EXCEEDED
                } else {
                    ChatbotCannedReplies.shortRateLimit(error.retryAfterSeconds)
                }
                _state.update {
                    it.copy(
                        blockedUntilMillis = until,
                        blockedIsDaily = error.isDaily,
                        banner = msg
                    )
                }
                appendAssistantMessage(
                    text = msg,
                    isError = true,
                    includeInHistory = false
                )
            }

            is ChatbotError.LocalQuotaExceeded -> {
                val until = System.currentTimeMillis() + error.retryAfterSeconds * 1_000L
                val msg = if (error.isDaily) {
                    ChatbotCannedReplies.DAILY_QUOTA_EXCEEDED
                } else {
                    ChatbotCannedReplies.shortRateLimit(error.retryAfterSeconds)
                }
                _state.update {
                    it.copy(
                        blockedUntilMillis = until,
                        blockedIsDaily = error.isDaily,
                        banner = msg
                    )
                }
                appendAssistantMessage(
                    text = msg,
                    isError = true,
                    includeInHistory = false
                )
            }

            ChatbotError.Offline -> {
                _state.update {
                    it.copy(
                        isOffline = true,
                        banner = ChatbotCannedReplies.OFFLINE
                    )
                }
                appendAssistantMessage(
                    text = ChatbotCannedReplies.OFFLINE,
                    isError = true,
                    includeInHistory = false
                )
            }

            ChatbotError.Timeout -> {
                appendAssistantMessage(
                    text = ChatbotCannedReplies.TIMEOUT,
                    isError = true,
                    includeInHistory = false
                )
            }

            ChatbotError.Overloaded -> {
                appendAssistantMessage(
                    text = ChatbotCannedReplies.OVERLOADED,
                    isError = true,
                    includeInHistory = false
                )
            }

            ChatbotError.RequestTooLarge -> {
                appendAssistantMessage(
                    text = ChatbotCannedReplies.REQUEST_TOO_LARGE,
                    isError = true,
                    includeInHistory = false
                )
            }

            ChatbotError.BadResponse -> {
                appendAssistantMessage(
                    text = ChatbotCannedReplies.BAD_RESPONSE,
                    isError = true,
                    includeInHistory = false
                )
            }

            ChatbotError.Unknown -> {
                appendAssistantMessage(
                    text = ChatbotCannedReplies.GENERIC_ERROR,
                    isError = true,
                    includeInHistory = false
                )
            }
        }
    }

    private fun appendUserMessage(text: String, includeInHistory: Boolean) {
        sessionRepository.append(
            uid = currentUid,
            message = ChatMessage(
                role = ChatRole.USER,
                text = text,
                includeInHistory = includeInHistory
            )
        )
    }

    private fun appendAssistantMessage(
        text: String,
        cards: List<ChatCard> = emptyList(),
        isError: Boolean = false,
        includeInHistory: Boolean = true
    ) {
        sessionRepository.append(
            uid = currentUid,
            message = ChatMessage(
                role = ChatRole.ASSISTANT,
                text = text,
                cards = cards,
                isError = isError,
                includeInHistory = includeInHistory
            )
        )
    }
}
