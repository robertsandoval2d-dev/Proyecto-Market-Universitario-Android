package com.market.univpe.feature.chatbot.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.market.univpe.feature.chatbot.domain.models.ChatCard
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatRole

@Composable
fun ChatMessageBubble(
    message: ChatMessage,
    isOffline: Boolean,
    publishFlowActive: Boolean,
    showRetryButton: Boolean,
    onProductClick: (String) -> Unit,
    onOrderClick: (String) -> Unit,
    onViewAllFeedClick: () -> Unit,
    onViewAllOrdersClick: () -> Unit,
    onGoToBusinessClick: () -> Unit,
    onOpenDraftInFormClick: () -> Unit,
    onOpenEmptyFormClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUser = message.role == ChatRole.USER

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        val bubbleShape = if (isUser) {
            RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 4.dp,
                bottomStart = 16.dp,
                bottomEnd = 16.dp
            )
        } else {
            RoundedCornerShape(
                topStart = 4.dp,
                topEnd = 16.dp,
                bottomStart = 16.dp,
                bottomEnd = 16.dp
            )
        }

        val containerColor = when {
            isUser -> MaterialTheme.colorScheme.primary
            message.isError -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        }

        val contentColor = when {
            isUser -> MaterialTheme.colorScheme.onPrimary
            message.isError -> MaterialTheme.colorScheme.onErrorContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = bubbleShape,
            color = containerColor
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val lines = message.text.split("\n")
                lines.forEach { line ->
                    val trimmed = line.trim()
                    if (trimmed.startsWith("• ") || trimmed.startsWith("- ")) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodyMedium,
                                color = contentColor
                            )
                            Text(
                                text = trimmed.removePrefix("• ").removePrefix("- "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = contentColor
                            )
                        }
                    } else if (trimmed.isNotEmpty()) {
                        Text(
                            text = trimmed,
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor
                        )
                    }
                }
            }
        }

        if (message.cards.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier.widthIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                message.cards.forEach { card ->
                    when (card) {
                        is ChatCard.ProductResults -> {
                            ProductResultsSection(
                                items = card.items,
                                totalCount = card.totalCount,
                                onProductClick = onProductClick,
                                onViewAllClick = onViewAllFeedClick
                            )
                        }

                        is ChatCard.ActiveOrders -> {
                            ActiveOrdersSection(
                                items = card.items,
                                extraCount = card.extraCount,
                                onOrderClick = onOrderClick,
                                onViewAllClick = onViewAllOrdersClick
                            )
                        }

                        is ChatCard.BusinessGate -> {
                            BusinessGateCard(
                                reason = card.reason,
                                onGoToBusinessClick = onGoToBusinessClick
                            )
                        }

                        is ChatCard.DraftReady -> {
                            DraftReadyCard(
                                draft = card.draft,
                                onOpenFormClick = onOpenDraftInFormClick
                            )
                        }
                    }
                }
            }
        }

        if (!isUser && message.isError) {
            if (isOffline && publishFlowActive) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onOpenEmptyFormClick,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Abrir formulario vacío",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else if (showRetryButton) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onRetryClick,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Reintentar",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
