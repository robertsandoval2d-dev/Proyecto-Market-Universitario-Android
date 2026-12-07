package com.market.univpe.feature.chatbot.domain.policy

import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductCategory
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.models.DraftField
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class DraftValidationResult(
    val validatedDraft: ProductDraft,
    val errors: Map<DraftField, String>,
    val missingFields: List<DraftField>,
    val isComplete: Boolean
)

@Singleton
class ProductDraftValidator @Inject constructor() {

    private val allowedCategoryIds: Set<String> =
        ProductCategory.entries.map { it.id }.toSet()

    fun validate(draft: ProductDraft): DraftValidationResult {
        val errors = linkedMapOf<DraftField, String>()

        val cleanName = draft.name?.trim()?.takeIf { it.isNotEmpty() }?.let { candidate ->
            if (candidate.length in ChatbotPolicy.DRAFT_NAME_LENGTH) {
                candidate
            } else {
                errors[DraftField.NAME] =
                    "El nombre debe tener entre ${ChatbotPolicy.DRAFT_NAME_LENGTH.first} y ${ChatbotPolicy.DRAFT_NAME_LENGTH.last} caracteres."
                null
            }
        }

        val cleanDescription = draft.description?.trim()?.takeIf { it.isNotEmpty() }?.let { candidate ->
            if (candidate.length in ChatbotPolicy.DRAFT_DESCRIPTION_LENGTH) {
                candidate
            } else {
                errors[DraftField.DESCRIPTION] =
                    "La descripción debe tener entre ${ChatbotPolicy.DRAFT_DESCRIPTION_LENGTH.first} y ${ChatbotPolicy.DRAFT_DESCRIPTION_LENGTH.last} caracteres."
                null
            }
        }

        val cleanPrice = draft.price?.let { candidate ->
            if (candidate.isNaN() || candidate.isInfinite() ||
                candidate < ChatbotPolicy.PRICE_MIN || candidate > ChatbotPolicy.PRICE_MAX
            ) {
                errors[DraftField.PRICE] =
                    "El precio debe estar entre S/ ${money(ChatbotPolicy.PRICE_MIN)} y S/ ${money(ChatbotPolicy.PRICE_MAX)}."
                null
            } else {
                BigDecimal.valueOf(candidate)
                    .setScale(2, RoundingMode.HALF_UP)
                    .toDouble()
            }
        }

        // La categoría es opcional: un id desconocido se descarta sin error visible.
        val cleanCategoryId = draft.categoryId?.trim()?.uppercase()
            ?.takeIf { it in allowedCategoryIds }

        val cleanType = draft.type

        val cleanStock: Int? = when (cleanType) {
            ItemType.SERVICE -> null
            ItemType.PRODUCT, null -> draft.stock?.let { candidate ->
                if (candidate in ChatbotPolicy.STOCK_RANGE) {
                    candidate
                } else {
                    errors[DraftField.STOCK] =
                        "El stock debe estar entre ${ChatbotPolicy.STOCK_RANGE.first} y ${ChatbotPolicy.STOCK_RANGE.last} unidades."
                    null
                }
            }
        }

        val validTags = if (cleanCategoryId != null) {
            val allowedTags = ProductCategory.fromId(cleanCategoryId).tags.toSet()
            draft.tags.filter { it in allowedTags }.take(3)
        } else {
            emptyList()
        }

        val cleanedDraft = ProductDraft(
            name = cleanName,
            description = cleanDescription,
            price = cleanPrice,
            categoryId = cleanCategoryId,
            type = cleanType,
            stock = cleanStock,
            tags = validTags
        )

        val missing = buildList {
            if (cleanedDraft.name == null) add(DraftField.NAME)
            if (cleanedDraft.type == null) add(DraftField.TYPE)
            if (cleanedDraft.price == null) add(DraftField.PRICE)
            if (cleanedDraft.type == ItemType.PRODUCT && cleanedDraft.stock == null) {
                add(DraftField.STOCK)
            }
            if (cleanedDraft.description == null) add(DraftField.DESCRIPTION)
        }

        return DraftValidationResult(
            validatedDraft = cleanedDraft,
            errors = errors,
            missingFields = missing,
            isComplete = missing.isEmpty() && errors.isEmpty()
        )
    }

    private fun money(value: Double): String = String.format(Locale.US, "%.2f", value)
}
