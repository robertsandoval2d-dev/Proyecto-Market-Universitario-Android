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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductCategory
import com.market.univpe.feature.business.domain.models.ProductDraft
import java.util.Locale

@Composable
fun DraftReadyCard(
    draft: ProductDraft,
    onOpenFormClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryName = draft.categoryId?.let {
        try {
            ProductCategory.fromId(it).displayName
        } catch (_: Exception) {
            null
        }
    } ?: "Por elegir en el formulario"
    val typeLabel = when (draft.type) {
        ItemType.SERVICE -> "Servicio"
        ItemType.PRODUCT, null -> "Producto"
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
                text = "Borrador listo para publicar",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Título: ${draft.name.orEmpty()}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )

            val stockSuffix = if (draft.type == ItemType.PRODUCT && draft.stock != null) {
                " · Stock: ${draft.stock}"
            } else {
                ""
            }
            Text(
                text = "Precio: $formattedPrice$stockSuffix",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = "Tipo: $typeLabel · Categoría: $categoryName",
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
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Abrir formulario con estos datos",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            // Decisión D2: La foto es opcional en la creación del producto/servicio
            Text(
                text = "Si deseas, agrega una foto ahí.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
