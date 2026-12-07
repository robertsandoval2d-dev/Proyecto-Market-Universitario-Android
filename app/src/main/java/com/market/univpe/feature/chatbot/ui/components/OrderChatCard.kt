package com.market.univpe.feature.chatbot.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.market.univpe.R
import com.market.univpe.feature.chatbot.domain.models.ActiveOrderSummary
import com.market.univpe.feature.chatbot.domain.models.OrderParticipantRole
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun ActiveOrdersSection(
    items: List<ActiveOrderSummary>,
    extraCount: Int,
    pinsVisibleUntilMillis: Long,
    onOrderClick: (String) -> Unit,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // El PIN solo se muestra durante un tiempo limitado, aunque la tarjeta siga en pantalla.
    var pinsVisible by remember(pinsVisibleUntilMillis) {
        mutableStateOf(System.currentTimeMillis() < pinsVisibleUntilMillis)
    }
    LaunchedEffect(pinsVisibleUntilMillis) {
        val remaining = pinsVisibleUntilMillis - System.currentTimeMillis()
        if (remaining > 0) delay(remaining)
        pinsVisible = false
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { order ->
            OrderChatCard(
                order = order,
                showPin = pinsVisible,
                onClick = { onOrderClick(order.orderId) }
            )
        }

        OutlinedButton(
            onClick = onViewAllClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = if (extraCount > 0) {
                    stringResource(R.string.chatbot_view_all_orders_extra, extraCount)
                } else {
                    stringResource(R.string.chatbot_view_all_orders)
                },
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
fun OrderChatCard(
    order: ActiveOrderSummary,
    showPin: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                onClickLabel = stringResource(R.string.chatbot_open_order, order.productName),
                onClick = onClick
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.chatbot_order_title, order.productName, order.quantity),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = order.statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            val formattedTotal = String.format(Locale.US, "S/ %.2f", order.totalPrice)
            Text(
                text = if (order.role == OrderParticipantRole.BUYER) {
                    stringResource(R.string.chatbot_order_seller, order.counterpartName, formattedTotal)
                } else {
                    stringResource(R.string.chatbot_order_buyer, order.counterpartName, formattedTotal)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!order.meetingPointName.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.chatbot_order_meeting_point, order.meetingPointName),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (order.role == OrderParticipantRole.BUYER && showPin && !order.pin.isNullOrBlank()) {
                val spacedPin = order.pin.toCharArray().joinToString(" ")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.chatbot_order_pin_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = spacedPin,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            } else if (order.role == OrderParticipantRole.BUYER && (order.pinHidden || !order.pin.isNullOrBlank())) {
                // El PIN existía pero ya no debe mostrarse (plazo vencido o retirado de memoria).
                Text(
                    text = stringResource(R.string.chatbot_order_pin_hidden),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (order.role == OrderParticipantRole.SELLER) {
                Text(
                    text = stringResource(R.string.chatbot_order_seller_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
