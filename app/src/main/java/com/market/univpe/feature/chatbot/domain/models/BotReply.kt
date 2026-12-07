package com.market.univpe.feature.chatbot.domain.models

import com.market.univpe.feature.business.domain.models.ItemType

data class BotReply(
    val intent: BotIntent,
    val text: String,
    val query: String? = null,
    val draftPatch: ProductDraftPatch? = null
)

/**
 * Parche sobre el borrador. `null` en un campo significa "sin cambio";
 * para borrar un campo se lista en [clearFields].
 */
data class ProductDraftPatch(
    val name: String? = null,
    val description: String? = null,
    val price: Double? = null,
    val categoryId: String? = null,
    val type: ItemType? = null,
    val stock: Int? = null,
    val clearFields: Set<DraftField> = emptySet()
) {
    fun isEmpty(): Boolean =
        name == null &&
            description == null &&
            price == null &&
            categoryId == null &&
            type == null &&
            stock == null &&
            clearFields.isEmpty()
}
