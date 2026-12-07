package com.market.univpe.feature.chatbot.ui.chatbot

import android.util.Log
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
import com.market.univpe.feature.chatbot.domain.models.ChatDataError
import com.market.univpe.feature.chatbot.domain.models.ChatDataException
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatRetry
import com.market.univpe.feature.chatbot.domain.models.ChatRole
import com.market.univpe.feature.chatbot.domain.models.DraftField
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.ChatbotException
import com.market.univpe.feature.chatbot.domain.models.PublishEligibility
import com.market.univpe.feature.chatbot.domain.models.QuickAction
import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy
import com.market.univpe.feature.chatbot.domain.policy.QuotaDecision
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
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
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
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase
) : ViewModel() {

    // uid dinámico: se relee en cada evento, así nunca se opera con una sesión desactualizada.
    private val uidFlow = MutableStateFlow(getCurrentUserIdUseCase().orEmpty())

    // Estado local de UI (todo lo que NO vive en la sesión).
    private val localState = MutableStateFlow(
        ChatbotState(
            aiUnavailable = if (sendChatMessageUseCase.isAvailable()) null else ChatbotError.NotConfigured,
            block = sendChatMessageUseCase.currentBlock()?.toQuotaBlock()
        )
    )

    // Caché de elegibilidad solo durante la vida del ViewModel.
    private var isEligibleToPublish = false

    @Volatile
    private var turnJob: Job? = null

    private val _effects = Channel<ChatbotEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    // Debe ejecutarse ANTES de construir `state`, para que el primer valor ya incluya el saludo.
    init {
        ensureWelcomeMessage()
    }

    /** Mensajes y borrador provienen de la sesión; combinados con el estado local sin copias manuales. */
    val state: StateFlow<ChatbotState> = uidFlow
        .flatMapLatest { uid -> sessionRepository.observeSession(uid) }
        .combine(localState) { session, local -> local.copy(messages = session.messages) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = localState.value.copy(
                messages = sessionRepository.getSession(uidFlow.value).messages
            )
        )

    fun onEvent(event: ChatbotEvent) {
        syncUid()
        when (event) {
            is ChatbotEvent.InputChanged -> {
                localState.update { it.copy(input = event.text.take(ChatbotPolicy.INPUT_MAX_CHARS)) }
            }
            ChatbotEvent.SendClicked -> handleSend()
            is ChatbotEvent.QuickActionClicked -> handleQuickAction(event.action)
            is ChatbotEvent.ProductCardClicked -> emit(ChatbotEffect.NavigateToProduct(event.productId))
            is ChatbotEvent.OrderCardClicked -> emit(ChatbotEffect.NavigateToOrderChat(event.orderId))
            ChatbotEvent.ViewAllFeedClicked -> emit(ChatbotEffect.NavigateToFeed)
            ChatbotEvent.ViewAllOrdersClicked -> emit(ChatbotEffect.NavigateToOrdersTab)
            ChatbotEvent.GoToBusinessClicked -> emit(ChatbotEffect.NavigateToBusinessTab)
            is ChatbotEvent.OpenDraftInFormClicked -> handleOpenDraft(event.messageId)
            is ChatbotEvent.OpenEmptyFormClicked -> {
                emit(ChatbotEffect.NavigateToEditItem(event.itemType, draftId = null))
            }
            is ChatbotEvent.RetryClicked -> handleRetry(event.messageId)
            ChatbotEvent.ClearConversationClicked -> handleClearConversation()
            ChatbotEvent.DismissBanner -> localState.update { it.copy(banner = null) }
            ChatbotEvent.BackClicked -> emit(ChatbotEffect.NavigateBack)
        }
    }

    // ------------------------------------------------------------------ turnos

    /**
     * Único punto de entrada de trabajo asíncrono. `isThinking` se enciende de forma síncrona,
     * antes de lanzar la corrutina, por lo que dos toques seguidos no pueden iniciar dos turnos.
     * Solo hay un [Job] de turno activo, que "Limpiar conversación" puede cancelar.
     */
    private fun launchTurn(block: suspend () -> Unit): Boolean {
        if (localState.value.isThinking) return false
        localState.update { it.copy(isThinking = true) }

        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error in chatbot turn: ${e.javaClass.simpleName}")
                appendAssistantError(ChatbotCannedReplies.GENERIC_ERROR)
            }
        }
        turnJob = job
        job.invokeOnCompletion {
            // Si el turno fue reemplazado o cancelado por "Limpiar", no se toca el estado del nuevo.
            if (turnJob === job) {
                turnJob = null
                localState.update { it.copy(isThinking = false) }
            }
        }
        job.start()
        return true
    }

    private fun cancelActiveTurn() {
        val running = turnJob
        turnJob = null
        running?.cancel()
        localState.update { it.copy(isThinking = false) }
    }

    // ------------------------------------------------------------------ envío

    private fun handleSend() {
        val current = localState.value
        val text = current.input.trim().take(ChatbotPolicy.INPUT_MAX_CHARS)
        if (text.isEmpty() || current.isThinking) return
        submitUserText(text, appendUserBubble = true)
    }

    private fun submitUserText(text: String, appendUserBubble: Boolean) {
        if (localState.value.isThinking) return
        val intent = resolveLocalIntentUseCase(text)

        if (requiresLlm(intent)) {
            val block = sendChatMessageUseCase.currentBlock()
            if (block != null) {
                // Bloqueado: no se consume nada ni se pierde el texto escrito.
                localState.update { it.copy(block = block.toQuotaBlock()) }
                return
            }
        }

        if (appendUserBubble) {
            appendUserMessage(text)
            localState.update { it.copy(input = "") }
        }
        launchTurn { processUserText(text, intent) }
    }

    private fun requiresLlm(intent: LocalIntent?): Boolean = when (intent) {
        null, is LocalIntent.DraftDescription -> true
        is LocalIntent.PublishStart -> intent.initialText.isNotBlank()
        else -> false
    }

    private suspend fun processUserText(text: String, intent: LocalIntent?) {
        when (intent) {
            is LocalIntent.Search -> handleSearch(intent.query)
            LocalIntent.SearchPrompt -> appendAssistantMessage(ChatbotCannedReplies.SEARCH_PROMPT)
            LocalIntent.ActiveOrders -> handleActiveOrders()
            LocalIntent.HowToOrder -> appendAssistantMessage(ChatbotCannedReplies.HOW_TO_ORDER)
            LocalIntent.SafePoints -> appendAssistantMessage(buildSafePointsReply())
            is LocalIntent.PublishStart -> {
                withEligibility(ChatRetry.Resend(text)) {
                    setPublishFlowActive(true)
                    if (intent.initialText.isBlank()) {
                        appendAssistantMessage(ChatbotCannedReplies.PUBLISH_START)
                    } else {
                        sendToLlm("Quiero publicar: ${intent.initialText}")
                    }
                }
            }
            is LocalIntent.DraftDescription -> {
                withEligibility(ChatRetry.Resend(text)) { sendToLlm(text) }
            }
            null -> sendToLlm(text)
        }
    }

    private fun buildSafePointsReply(): String {
        return ChatbotCannedReplies.safeMeetingPoints(getSafeMeetingPointsUseCase())
    }

    // ------------------------------------------------------------ acciones rápidas

    private fun handleQuickAction(action: QuickAction) {
        if (localState.value.isThinking) return
        when (action) {
            QuickAction.SEARCH_PRODUCT -> prefillInput(action.inputPrefix.orEmpty())
            QuickAction.ACTIVE_ORDERS -> {
                appendUserMessage(ChatbotCannedReplies.USER_ACTIVE_ORDERS)
                launchTurn { handleActiveOrders() }
            }
            QuickAction.HOW_TO_ORDER -> {
                appendUserMessage(ChatbotCannedReplies.USER_HOW_TO_ORDER)
                appendAssistantMessage(ChatbotCannedReplies.HOW_TO_ORDER)
            }
            QuickAction.PUBLISH_PRODUCT -> launchTurn {
                withEligibility(ChatRetry.StartPublish) {
                    setPublishFlowActive(true)
                    prefillInput(action.inputPrefix.orEmpty())
                    appendAssistantMessage(ChatbotCannedReplies.PUBLISH_START)
                }
            }
        }
    }

    private fun prefillInput(prefix: String) {
        // No pisa lo que el usuario ya escribió mientras esperaba.
        if (localState.value.input.isBlank()) {
            localState.update { it.copy(input = prefix) }
        }
        emit(ChatbotEffect.FocusInput)
    }

    // ------------------------------------------------------------------ LLM

    private suspend fun sendToLlm(userText: String) {
        if (localState.value.aiUnavailable != null) {
            appendAssistantError(ChatbotCannedReplies.ASSISTANT_UNAVAILABLE)
            return
        }

        val session = sessionRepository.getSession(uid())
        val activeDraft = if (session.publishFlowActive || !session.draft.isEmpty()) session.draft else null

        val result = sendChatMessageUseCase(userText, activeDraft)
        coroutineContext.ensureActive()

        result.fold(
            onSuccess = { reply ->
                markOnline()
                dispatchBotReply(userText, reply)
            },
            onFailure = { throwable ->
                val error = (throwable as? ChatbotException)?.error ?: ChatbotError.Unknown
                presentLlmError(error, userText)
            }
        )
    }

    private suspend fun dispatchBotReply(userText: String, reply: BotReply) {
        when (reply.intent) {
            BotIntent.CHAT, BotIntent.OUT_OF_SCOPE -> {
                val fallback = if (reply.intent == BotIntent.OUT_OF_SCOPE) {
                    ChatbotCannedReplies.OUT_OF_SCOPE_FALLBACK
                } else {
                    null
                }
                val text = reply.text.ifBlank { fallback.orEmpty() }
                if (text.isBlank()) {
                    appendAssistantError(ChatbotCannedReplies.BAD_RESPONSE, retry = ChatRetry.Resend(userText))
                } else {
                    appendAssistantMessage(text)
                    commitTurn(userText, text)
                }
            }
            BotIntent.SEARCH_PRODUCT -> {
                val query = reply.query.orEmpty()
                if (query.isBlank()) {
                    appendAssistantMessage(ChatbotCannedReplies.SEARCH_PROMPT)
                } else {
                    handleSearch(query.take(ChatbotPolicy.SEARCH_QUERY_MAX_CHARS))
                }
            }
            BotIntent.SHOW_ACTIVE_ORDERS -> handleActiveOrders()
            BotIntent.HOW_TO_ORDER -> appendAssistantMessage(ChatbotCannedReplies.HOW_TO_ORDER)
            BotIntent.SAFE_POINTS -> appendAssistantMessage(buildSafePointsReply())
            BotIntent.DRAFT_PRODUCT -> {
                withEligibility(ChatRetry.Resend(userText)) { applyDraftReply(userText, reply) }
            }
        }
    }

    private fun presentLlmError(error: ChatbotError, userText: String) {
        val retry = ChatRetry.Resend(userText)
        when (error) {
            ChatbotError.NotConfigured -> markUnavailable(error, ChatbotCannedReplies.ASSISTANT_UNAVAILABLE)
            ChatbotError.SessionExpired -> markUnavailable(error, ChatbotCannedReplies.SESSION_EXPIRED)
            ChatbotError.Forbidden -> markUnavailable(error, ChatbotCannedReplies.ACCOUNT_RESTRICTED)

            ChatbotError.AppCheckFailed ->
                appendAssistantError(ChatbotCannedReplies.APP_CHECK_FAILED, retry)

            is ChatbotError.RateLimited -> showQuotaBlock(error.retryAfterSeconds, error.isDaily, retry)
            is ChatbotError.LocalQuotaExceeded -> showQuotaBlock(error.retryAfterSeconds, error.isDaily, retry)

            ChatbotError.Offline -> {
                localState.update { it.copy(isOffline = true) }
                // "Abrir formulario vacío" solo si había una publicación en curso.
                val session = sessionRepository.getSession(uid())
                val manualForm = if (session.publishFlowActive) {
                    session.draft.type ?: ItemType.PRODUCT
                } else {
                    null
                }
                appendAssistantError(ChatbotCannedReplies.OFFLINE, retry, manualForm)
            }

            ChatbotError.Timeout -> appendAssistantError(ChatbotCannedReplies.TIMEOUT, retry)
            ChatbotError.Overloaded -> appendAssistantError(ChatbotCannedReplies.OVERLOADED, retry)
            ChatbotError.ServiceUnavailable ->
                appendAssistantError(ChatbotCannedReplies.ASSISTANT_UNAVAILABLE, retry)
            ChatbotError.RequestTooLarge -> appendAssistantError(ChatbotCannedReplies.REQUEST_TOO_LARGE)
            ChatbotError.BadResponse -> appendAssistantError(ChatbotCannedReplies.BAD_RESPONSE)
            ChatbotError.Unknown -> appendAssistantError(ChatbotCannedReplies.GENERIC_ERROR, retry)
        }
    }

    private fun markUnavailable(error: ChatbotError, message: String) {
        localState.update { it.copy(aiUnavailable = error) }
        appendAssistantError(message)
    }

    /** La fuente de verdad del bloqueo es el guard; solo se usa el dato recibido como respaldo. */
    private fun showQuotaBlock(fallbackSeconds: Int, fallbackIsDaily: Boolean, retry: ChatRetry) {
        val block = sendChatMessageUseCase.currentBlock()?.toQuotaBlock()
            ?: QuotaBlock(
                untilMillis = System.currentTimeMillis() + fallbackSeconds.coerceAtLeast(1) * 1_000L,
                isDaily = fallbackIsDaily
            )
        localState.update { it.copy(block = block) }
        val text = if (block.isDaily) {
            ChatbotCannedReplies.DAILY_QUOTA_EXCEEDED
        } else {
            val seconds = ((block.untilMillis - System.currentTimeMillis()) / 1_000L).toInt()
            ChatbotCannedReplies.shortRateLimit(seconds)
        }
        appendAssistantError(text, retry)
    }

    // ------------------------------------------------------------ herramientas

    private suspend fun handleSearch(query: String) {
        val result = searchProductsForChatUseCase(query)
        coroutineContext.ensureActive()
        result.fold(
            onSuccess = { data ->
                markOnline()
                if (data.items.isEmpty()) {
                    appendAssistantMessage(ChatbotCannedReplies.noSearchResults(query))
                } else {
                    appendAssistantMessage(
                        text = ChatbotCannedReplies.SEARCH_RESULTS_HEADER,
                        cards = listOf(ChatCard.ProductResults(data.items, data.totalCount))
                    )
                }
            },
            onFailure = { throwable ->
                val text = when ((throwable as? ChatDataException)?.error) {
                    ChatDataError.NO_SESSION -> ChatbotCannedReplies.SESSION_EXPIRED
                    ChatDataError.TIMEOUT -> ChatbotCannedReplies.CATALOG_TIMEOUT
                    else -> ChatbotCannedReplies.CATALOG_UNAVAILABLE
                }
                appendAssistantError(text, retry = ChatRetry.Search(query))
            }
        )
    }

    private suspend fun handleActiveOrders() {
        val result = getActiveOrdersForChatUseCase()
        coroutineContext.ensureActive()
        result.fold(
            onSuccess = { data ->
                markOnline()
                if (data.items.isEmpty()) {
                    appendAssistantMessage(ChatbotCannedReplies.NO_ACTIVE_ORDERS)
                } else {
                    appendAssistantMessage(
                        text = ChatbotCannedReplies.ACTIVE_ORDERS_HEADER,
                        cards = listOf(
                            ChatCard.ActiveOrders(
                                items = data.items,
                                extraCount = data.extraCount,
                                pinsVisibleUntilMillis = data.pinsVisibleUntilMillis
                            )
                        )
                    )
                }
            },
            onFailure = { throwable ->
                // Un timeout o un error NUNCA se muestra como "no tienes pedidos".
                val text = when ((throwable as? ChatDataException)?.error) {
                    ChatDataError.NO_SESSION -> ChatbotCannedReplies.SESSION_EXPIRED
                    ChatDataError.TIMEOUT -> ChatbotCannedReplies.ORDERS_TIMEOUT
                    else -> ChatbotCannedReplies.ORDERS_LOAD_FAILED
                }
                appendAssistantError(text, retry = ChatRetry.ActiveOrders)
            }
        )
    }

    // -------------------------------------------------------------- publicación

    private suspend fun ensurePublishEligibility(): PublishEligibility {
        if (isEligibleToPublish) return PublishEligibility.Eligible
        val eligibility = checkPublishEligibilityUseCase()
        coroutineContext.ensureActive()
        if (eligibility == PublishEligibility.Eligible) isEligibleToPublish = true
        return eligibility
    }

    /** Punto único para las 4 rutas de publicación (chip, texto, descripción e intent del LLM). */
    private suspend fun withEligibility(retry: ChatRetry, onEligible: suspend () -> Unit) {
        when (ensurePublishEligibility()) {
            PublishEligibility.Eligible -> onEligible()
            PublishEligibility.NoBusiness -> appendAssistantMessage(
                text = ChatbotCannedReplies.NO_BUSINESS,
                cards = listOf(ChatCard.BusinessGate(BusinessGateReason.NO_BUSINESS))
            )
            PublishEligibility.BusinessSuspended -> appendAssistantMessage(
                text = ChatbotCannedReplies.BUSINESS_SUSPENDED,
                cards = listOf(ChatCard.BusinessGate(BusinessGateReason.SUSPENDED))
            )
            PublishEligibility.Failure -> {
                appendAssistantError(ChatbotCannedReplies.ELIGIBILITY_FAILED, retry = retry)
            }
        }
    }

    private fun applyDraftReply(userText: String, reply: BotReply) {
        val uid = uid()
        val session = sessionRepository.getSession(uid)
        val update = applyDraftPatchUseCase(session.draft, reply.draftPatch)
        sessionRepository.setDraft(uid, update.draft, publishFlowActive = true)

        val onlyMissingDescription = update.missingFields.size == 1 &&
            update.missingFields.first() == DraftField.DESCRIPTION &&
            update.fieldErrors.isEmpty()

        val body = when {
            update.fieldErrors.isNotEmpty() -> update.fieldErrors.values.first()
            update.isComplete -> ChatbotCannedReplies.DRAFT_COMPLETE
            onlyMissingDescription -> ChatbotCannedReplies.ASK_DESCRIPTION_IDEAS
            reply.text.isNotBlank() -> reply.text
            else -> ChatbotCannedReplies.ASK_MORE_DETAILS
        }

        if (onlyMissingDescription) {
            prefillInput(ResolveLocalIntentUseCase.DESCRIPTION_PREFIX)
        }

        val cards = if (update.isComplete) listOf(ChatCard.DraftReady(update.draft)) else emptyList()
        appendAssistantMessage(body, cards)
        commitTurn(userText, body)
    }

    private fun handleOpenDraft(messageId: String) {
        val uid = uid()
        val session = sessionRepository.getSession(uid)
        val card = session.messages
            .firstOrNull { it.id == messageId }
            ?.cards
            ?.filterIsInstance<ChatCard.DraftReady>()
            ?.firstOrNull()
            ?: return
        if (card.isOpened) return

        // Se publica la instantánea de ESA tarjeta, no el borrador "actual" de la sesión.
        stageProductDraftUseCase(card.draft).fold(
            onSuccess = { staged ->
                sessionRepository.markDraftCardOpened(uid, messageId)
                if (session.draft == card.draft) {
                    // El borrador de trabajo ya se entregó: no puede republicarse ni contaminar el siguiente.
                    sessionRepository.setDraft(uid, ProductDraft(), publishFlowActive = false)
                }
                emit(ChatbotEffect.NavigateToEditItem(staged.itemType, staged.draftId))
            },
            onFailure = {
                localState.update { it.copy(banner = ChatbotCannedReplies.DRAFT_INCOMPLETE) }
            }
        )
    }

    // ------------------------------------------------------------------ reintento

    private fun handleRetry(messageId: String) {
        if (localState.value.isThinking) return
        val last = sessionRepository.getSession(uid()).messages.lastOrNull() ?: return
        if (last.id != messageId) return // solo el último mensaje es reintentable
        when (val retry = last.retry ?: return) {
            is ChatRetry.Resend -> submitUserText(retry.userText, appendUserBubble = false)
            is ChatRetry.Search -> launchTurn { handleSearch(retry.query) }
            ChatRetry.ActiveOrders -> launchTurn { handleActiveOrders() }
            ChatRetry.StartPublish -> handleQuickAction(QuickAction.PUBLISH_PRODUCT)
        }
    }

    private fun handleClearConversation() {
        cancelActiveTurn()
        sessionRepository.clear(uid())
        isEligibleToPublish = false
        localState.update { it.copy(input = "", banner = null, isOffline = false) }
        appendAssistantMessage(ChatbotCannedReplies.WELCOME)
    }

    // ------------------------------------------------------------------ utilidades

    private fun syncUid(): String {
        val current = getCurrentUserIdUseCase().orEmpty()
        if (uidFlow.value != current) uidFlow.value = current
        return current
    }

    private fun uid(): String = uidFlow.value

    private fun ensureWelcomeMessage() {
        if (sessionRepository.getSession(uid()).messages.isEmpty()) {
            appendAssistantMessage(ChatbotCannedReplies.WELCOME)
        }
    }

    private fun markOnline() {
        if (localState.value.isOffline) localState.update { it.copy(isOffline = false) }
    }

    private fun setPublishFlowActive(active: Boolean) {
        val uid = uid()
        sessionRepository.setDraft(uid, sessionRepository.getSession(uid).draft, active)
    }

    private fun commitTurn(userText: String, assistantText: String) {
        sessionRepository.commitTurn(uid(), userText, assistantText)
    }

    private fun appendUserMessage(text: String) {
        sessionRepository.appendMessage(uid(), ChatMessage(role = ChatRole.USER, text = text))
    }

    private fun appendAssistantMessage(text: String, cards: List<ChatCard> = emptyList()) {
        sessionRepository.appendMessage(
            uid(),
            ChatMessage(role = ChatRole.ASSISTANT, text = text, cards = cards)
        )
    }

    private fun appendAssistantError(
        text: String,
        retry: ChatRetry? = null,
        manualFormItemType: ItemType? = null
    ) {
        sessionRepository.appendMessage(
            uid(),
            ChatMessage(
                role = ChatRole.ASSISTANT,
                text = text,
                isError = true,
                retry = retry,
                manualFormItemType = manualFormItemType
            )
        )
    }

    private fun emit(effect: ChatbotEffect) {
        _effects.trySend(effect)
    }

    private fun QuotaDecision.Blocked.toQuotaBlock() = QuotaBlock(untilMillis = untilMillis, isDaily = isDaily)

    override fun onCleared() {
        turnJob?.cancel()
        super.onCleared()
    }

    private companion object {
        const val TAG = "ChatbotViewModel"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
