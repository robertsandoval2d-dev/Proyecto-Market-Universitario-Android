package com.market.univpe.feature.chatbot.ui.chatbot

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.market.univpe.R
import com.market.univpe.core.theme.MarketUniversitarioTheme
import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.content.ChatbotCannedReplies
import com.market.univpe.feature.chatbot.domain.models.ActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.BusinessGateReason
import com.market.univpe.feature.chatbot.domain.models.ChatCard
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatRetry
import com.market.univpe.feature.chatbot.domain.models.ChatRole
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.OrderParticipantRole
import com.market.univpe.feature.chatbot.domain.models.ProductSummary
import com.market.univpe.feature.chatbot.ui.components.ChatInputBar
import com.market.univpe.feature.chatbot.ui.components.ChatMessageBubble
import com.market.univpe.feature.chatbot.ui.components.QuickActionChips
import com.market.univpe.feature.chatbot.ui.components.TypingIndicator
import kotlin.math.ceil
import kotlinx.coroutines.delay

@Composable
fun ChatbotRoute(
    onNavigateBack: () -> Unit,
    onNavigateToProduct: (String) -> Unit,
    onNavigateToOrderChat: (String) -> Unit,
    onNavigateToFeed: () -> Unit,
    onNavigateToOrdersTab: () -> Unit,
    onNavigateToBusinessTab: () -> Unit,
    onNavigateToEditItem: (ItemType, String?) -> Unit,
    viewModel: ChatbotViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val inputFocusRequester = remember { FocusRequester() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Los callbacks pueden cambiar entre recomposiciones sin reiniciar la colección.
    val currentNavigateBack by rememberUpdatedState(onNavigateBack)
    val currentNavigateToProduct by rememberUpdatedState(onNavigateToProduct)
    val currentNavigateToOrderChat by rememberUpdatedState(onNavigateToOrderChat)
    val currentNavigateToFeed by rememberUpdatedState(onNavigateToFeed)
    val currentNavigateToOrdersTab by rememberUpdatedState(onNavigateToOrdersTab)
    val currentNavigateToBusinessTab by rememberUpdatedState(onNavigateToBusinessTab)
    val currentNavigateToEditItem by rememberUpdatedState(onNavigateToEditItem)

    // Los efectos solo se consumen con la pantalla al menos en STARTED; si llegan antes
    // quedan en el canal del ViewModel y se entregan al volver (no se navega en segundo plano).
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    is ChatbotEffect.NavigateToProduct -> currentNavigateToProduct(effect.productId)
                    is ChatbotEffect.NavigateToOrderChat -> currentNavigateToOrderChat(effect.orderId)
                    ChatbotEffect.NavigateToFeed -> currentNavigateToFeed()
                    ChatbotEffect.NavigateToOrdersTab -> currentNavigateToOrdersTab()
                    ChatbotEffect.NavigateToBusinessTab -> currentNavigateToBusinessTab()
                    is ChatbotEffect.NavigateToEditItem -> {
                        currentNavigateToEditItem(effect.itemType, effect.draftId)
                    }
                    ChatbotEffect.NavigateBack -> currentNavigateBack()
                    ChatbotEffect.FocusInput -> {
                        runCatching { inputFocusRequester.requestFocus() }
                    }
                }
            }
        }
    }

    ChatbotScreen(
        state = state,
        onEvent = viewModel::onEvent,
        inputFocusRequester = inputFocusRequester
    )
}

@StringRes
private fun unavailableBannerRes(error: ChatbotError): Int = when (error) {
    ChatbotError.SessionExpired -> R.string.chatbot_banner_session_expired
    ChatbotError.Forbidden -> R.string.chatbot_banner_restricted
    else -> R.string.chatbot_banner_unavailable
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatbotScreen(
    state: ChatbotState,
    onEvent: (ChatbotEvent) -> Unit,
    inputFocusRequester: FocusRequester = remember { FocusRequester() }
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // Cuenta regresiva mientras exista un bloqueo temporal (429 o cuota local).
    val blockUntilMillis = state.block?.untilMillis
    val remainingBlockSeconds by produceState(
        initialValue = computeRemainingSeconds(blockUntilMillis),
        key1 = blockUntilMillis
    ) {
        if (blockUntilMillis == null) {
            value = 0
            return@produceState
        }
        while (true) {
            val left = computeRemainingSeconds(blockUntilMillis)
            value = left
            if (left <= 0) break
            delay(1_000L)
        }
    }
    val isTemporarilyBlocked = remainingBlockSeconds > 0

    LaunchedEffect(state.messages.size, state.isThinking) {
        val totalItems = state.messages.size + if (state.isThinking) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.chatbot_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.chatbot_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { onEvent(ChatbotEvent.BackClicked) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.chatbot_cd_back)
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.chatbot_cd_options)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chatbot_menu_clear)) },
                                onClick = {
                                    menuExpanded = false
                                    onEvent(ChatbotEvent.ClearConversationClicked)
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                HorizontalDivider()
                QuickActionChips(
                    enabled = !state.isThinking,
                    onActionClick = { action ->
                        onEvent(ChatbotEvent.QuickActionClicked(action))
                    }
                )
                ChatInputBar(
                    input = state.input,
                    isThinking = state.isThinking,
                    isLlmPaused = isTemporarilyBlocked || state.aiUnavailable != null,
                    onInputChanged = { onEvent(ChatbotEvent.InputChanged(it)) },
                    onSendClicked = { onEvent(ChatbotEvent.SendClicked) },
                    focusRequester = inputFocusRequester
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val aiUnavailable = state.aiUnavailable
            val transientBanner = state.banner?.takeIf { it.isNotBlank() }
            val isDailyBlock = state.block?.isDaily == true

            val statusBannerText: String? = when {
                isTemporarilyBlocked && !isDailyBlock ->
                    stringResource(R.string.chatbot_banner_rate_limit, remainingBlockSeconds)
                isTemporarilyBlocked ->
                    stringResource(R.string.chatbot_banner_daily_quota)
                aiUnavailable != null ->
                    stringResource(unavailableBannerRes(aiUnavailable))
                state.isOffline ->
                    stringResource(R.string.chatbot_banner_offline)
                else -> transientBanner
            }
            val isDismissibleBanner = transientBanner != null &&
                statusBannerText == transientBanner

            if (statusBannerText != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = statusBannerText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        if (isDismissibleBanner) {
                            TextButton(onClick = { onEvent(ChatbotEvent.DismissBanner) }) {
                                Text(stringResource(R.string.chatbot_banner_dismiss))
                            }
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(
                    items = state.messages,
                    key = { _, msg -> msg.id }
                ) { index, message ->
                    val isLastMessage = index == state.messages.lastIndex
                    // QUÉ se reintenta lo define el mensaje; aquí solo si es posible reintentar ahora.
                    val canRetry = isLastMessage &&
                        !state.isThinking &&
                        state.aiUnavailable == null &&
                        !isTemporarilyBlocked

                    ChatMessageBubble(
                        message = message,
                        isLastMessage = isLastMessage,
                        canRetry = canRetry,
                        onProductClick = { onEvent(ChatbotEvent.ProductCardClicked(it)) },
                        onOrderClick = { onEvent(ChatbotEvent.OrderCardClicked(it)) },
                        onViewAllFeedClick = { onEvent(ChatbotEvent.ViewAllFeedClicked) },
                        onViewAllOrdersClick = { onEvent(ChatbotEvent.ViewAllOrdersClicked) },
                        onGoToBusinessClick = { onEvent(ChatbotEvent.GoToBusinessClicked) },
                        onOpenDraftInFormClick = { onEvent(ChatbotEvent.OpenDraftInFormClicked(it)) },
                        onOpenEmptyFormClick = { onEvent(ChatbotEvent.OpenEmptyFormClicked(it)) },
                        onRetryClick = { onEvent(ChatbotEvent.RetryClicked(it)) }
                    )
                }

                if (state.isThinking) {
                    item(key = "typing_indicator") {
                        TypingIndicator()
                    }
                }
            }
        }
    }
}

private fun computeRemainingSeconds(blockedUntilMillis: Long?): Int {
    if (blockedUntilMillis == null) return 0
    val diff = blockedUntilMillis - System.currentTimeMillis()
    return if (diff <= 0L) 0 else ceil(diff / 1_000.0).toInt()
}

@Preview(showBackground = true, name = "Chatbot - Bienvenida")
@Composable
private fun ChatbotWelcomePreview() {
    MarketUniversitarioTheme {
        ChatbotScreen(
            state = ChatbotState(
                messages = listOf(
                    ChatMessage(
                        role = ChatRole.ASSISTANT,
                        text = ChatbotCannedReplies.WELCOME
                    )
                )
            ),
            onEvent = {}
        )
    }
}

@Preview(showBackground = true, name = "Chatbot - Productos y Pedidos")
@Composable
private fun ChatbotCardsPreview() {
    MarketUniversitarioTheme {
        ChatbotScreen(
            state = ChatbotState(
                messages = listOf(
                    ChatMessage(
                        role = ChatRole.USER,
                        text = "Quiero buscar: casaca"
                    ),
                    ChatMessage(
                        role = ChatRole.ASSISTANT,
                        text = ChatbotCannedReplies.SEARCH_RESULTS_HEADER,
                        cards = listOf(
                            ChatCard.ProductResults(
                                items = listOf(
                                    ProductSummary(
                                        id = "p1",
                                        name = "Casaca Universitaria UNMSM",
                                        price = 65.0,
                                        imageUrl = null,
                                        businessName = "Merch San Marcos"
                                    )
                                ),
                                totalCount = 4
                            )
                        )
                    ),
                    ChatMessage(
                        role = ChatRole.ASSISTANT,
                        text = ChatbotCannedReplies.ACTIVE_ORDERS_HEADER,
                        cards = listOf(
                            ChatCard.ActiveOrders(
                                items = listOf(
                                    ActiveOrderSummary(
                                        orderId = "o1",
                                        productName = "Guía Cálculo II",
                                        quantity = 1,
                                        totalPrice = 12.0,
                                        statusLabel = "Preparando",
                                        role = OrderParticipantRole.BUYER,
                                        counterpartName = "Copias FIEE",
                                        meetingPointName = "Biblioteca Central",
                                        pin = "0482"
                                    )
                                ),
                                extraCount = 0,
                                pinsVisibleUntilMillis = Long.MAX_VALUE
                            )
                        )
                    )
                )
            ),
            onEvent = {}
        )
    }
}

@Preview(showBackground = true, name = "Chatbot - Sin Negocio y Borrador")
@Composable
private fun ChatbotBusinessAndDraftPreview() {
    MarketUniversitarioTheme {
        ChatbotScreen(
            state = ChatbotState(
                messages = listOf(
                    ChatMessage(
                        role = ChatRole.ASSISTANT,
                        text = ChatbotCannedReplies.NO_BUSINESS,
                        cards = listOf(ChatCard.BusinessGate(BusinessGateReason.NO_BUSINESS))
                    ),
                    ChatMessage(
                        role = ChatRole.ASSISTANT,
                        text = "Ya tengo todos los datos listos.",
                        cards = listOf(
                            ChatCard.DraftReady(
                                ProductDraft(
                                    name = "Polo Facultad Sistemas",
                                    description = "Polo de algodón 100% estampado con logo de la facultad.",
                                    price = 25.0,
                                    categoryId = "ROPA_MERCH",
                                    type = ItemType.PRODUCT,
                                    stock = 15
                                )
                            )
                        )
                    )
                )
            ),
            onEvent = {}
        )
    }
}

@Preview(showBackground = true, name = "Chatbot - Offline en publicación")
@Composable
private fun ChatbotOfflinePreview() {
    MarketUniversitarioTheme {
        ChatbotScreen(
            state = ChatbotState(
                isOffline = true,
                messages = listOf(
                    ChatMessage(
                        role = ChatRole.ASSISTANT,
                        text = ChatbotCannedReplies.OFFLINE,
                        isError = true,
                        retry = ChatRetry.Resend("Quiero publicar: polo a 25 soles"),
                        manualFormItemType = ItemType.PRODUCT
                    )
                )
            ),
            onEvent = {}
        )
    }
}
