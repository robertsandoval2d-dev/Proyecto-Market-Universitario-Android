package com.market.univpe.feature.business.ui.edit_item

import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductCategory

sealed interface EditItemStatus {
    object Idle : EditItemStatus
    object Loading : EditItemStatus
    object Success : EditItemStatus
    data class Error(val message: String) : EditItemStatus
}

data class EditItemState(
    val productId: String? = null,
    val itemType: ItemType = ItemType.PRODUCT,
    
    val name: String = "",
    val description: String = "",
    val price: String = "",
    val stock: String = "",
    val reservedStock: Int = 0,
    val category: String = "",
    val tags: List<String> = emptyList(),
    val photoUrl: String? = null,
    val salesCount: Int = 0,
    val views: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val businessId: String = "",
    val businessName: String = "",
    
    val isEditMode: Boolean = false,
    val isPrefilledByAssistant: Boolean = false,
    val status: EditItemStatus = EditItemStatus.Idle
) {
    val selectedCategoryDisplayName: String
        get() = ProductCategory.fromId(category).displayName

    val availableTags: List<String>
        get() = ProductCategory.fromId(category).tags
}

sealed interface EditItemEvent {
    data class NameChanged(val name: String) : EditItemEvent
    data class DescriptionChanged(val description: String) : EditItemEvent
    data class PriceChanged(val price: String) : EditItemEvent
    data class StockChanged(val stock: String) : EditItemEvent
    data class CategoryChanged(val category: String) : EditItemEvent
    data class TagToggled(val tag: String) : EditItemEvent
    data class PhotoChanged(val url: String?) : EditItemEvent
    
    object SaveItem : EditItemEvent
    object ResetStatus : EditItemEvent
}
