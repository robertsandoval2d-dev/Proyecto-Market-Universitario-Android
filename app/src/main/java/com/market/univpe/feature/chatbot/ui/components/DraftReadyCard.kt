package com.market.univpe.feature.chatbot.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.market.univpe.R
import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductCategory
import com.market.univpe.feature.business.domain.models.ProductDraft
import java.util.Locale

@Composable
fun DraftReadyCard(
    draft: ProductDraft,
    isOpened: Boolean,
    onOpenFormClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // `fromId` nunca lanza (devuelve OTHER para ids desconocidos): no hace falta try/catch.
    val categoryName = draft.categoryId
        ?.takeIf { it.isNotBlank() }
        ?.let { ProductCategory.fromId(it).displayName }
        ?: stringResource(R.string.chatbot_draft_category_pending)
    val typeLabel = when (draft.type) {
        ItemType.SERVICE -> stringResource(R.string.chatbot_draft_type_service)
        ItemType.PRODUCT, null -> stringResource(R.string.chatbot_draft_type_product)
    }
    val formattedPrice = draft.price?.let { String.format(Locale.US, "S/ %.2f", it) } ?: "-"

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.chatbot_draft_ready_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = stringResource(R.string.chatbot_draft_name, draft.name.orEmpty()),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )

            val stock = draft.stock
            Text(
                text = if (draft.type == ItemType.PRODUCT && stock != null) {
                    stringResource(R.string.chatbot_draft_price_stock, formattedPrice, stock)
                } else {
                    stringResource(R.string.chatbot_draft_price, formattedPrice)
                },
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = stringResource(R.string.chatbot_draft_type_category, typeLabel, categoryName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!draft.description.isNullOrBlank()) {
                Text(
                    text = draft.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = onOpenFormClick,
                enabled = !isOpened,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = stringResource(
                        if (isOpened) R.string.chatbot_draft_form_opened else R.string.chatbot_draft_open_form
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            // Decisión D2: La foto es opcional en la creación del producto/servicio
            Text(
                text = stringResource(
                    if (isOpened) R.string.chatbot_draft_opened_hint else R.string.chatbot_draft_photo_hint
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
