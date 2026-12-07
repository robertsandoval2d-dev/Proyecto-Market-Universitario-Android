package com.market.univpe.feature.chatbot.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.market.univpe.R
import com.market.univpe.feature.chatbot.domain.models.QuickAction

@StringRes
private fun QuickAction.labelRes(): Int = when (this) {
    QuickAction.SEARCH_PRODUCT -> R.string.chatbot_action_search
    QuickAction.ACTIVE_ORDERS -> R.string.chatbot_action_active_orders
    QuickAction.PUBLISH_PRODUCT -> R.string.chatbot_action_publish
    QuickAction.HOW_TO_ORDER -> R.string.chatbot_action_how_to_order
}

@Composable
fun QuickActionChips(
    onActionClick: (QuickAction) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(
            items = QuickAction.entries,
            key = { it.name }
        ) { action ->
            AssistChip(
                onClick = { onActionClick(action) },
                enabled = enabled,
                label = {
                    Text(
                        text = stringResource(action.labelRes()),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}
