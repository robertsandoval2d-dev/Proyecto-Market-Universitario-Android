package com.market.univpe.feature.business.domain.models

data class ProductDraft(
    val name: String? = null,
    val description: String? = null,
    val price: Double? = null,
    val categoryId: String? = null,
    val type: ItemType? = null,
    val stock: Int? = null,
    val tags: List<String> = emptyList()
) {
    fun isEmpty(): Boolean =
        name.isNullOrBlank() &&
            description.isNullOrBlank() &&
            price == null &&
            categoryId.isNullOrBlank() &&
            type == null &&
            stock == null &&
            tags.isEmpty()
}
