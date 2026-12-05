package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductCategory
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.models.ProductDraftPatch
import com.market.univpe.feature.chatbot.domain.policy.DraftField
import com.market.univpe.feature.chatbot.domain.policy.ProductDraftValidator
import java.text.Normalizer
import javax.inject.Inject
import javax.inject.Singleton

data class DraftUpdateResult(
    val draft: ProductDraft,
    val fieldErrors: Map<DraftField, String>,
    val missingFields: List<DraftField>,
    val isComplete: Boolean
)

@Singleton
class ApplyDraftPatchUseCase @Inject constructor(
    private val validator: ProductDraftValidator
) {
    operator fun invoke(
        currentDraft: ProductDraft,
        patch: ProductDraftPatch?
    ): DraftUpdateResult {
        if (patch == null || patch.isEmpty()) {
            val validation = validator.validate(currentDraft)
            return DraftUpdateResult(
                draft = validation.validatedDraft,
                fieldErrors = validation.errors,
                missingFields = validation.missingFields,
                isComplete = validation.isComplete
            )
        }

        val resolvedType = patch.type ?: currentDraft.type
        val candidateStock = if (resolvedType == ItemType.SERVICE) {
            null
        } else {
            patch.stock ?: currentDraft.stock
        }

        val finalResolvedType = if (resolvedType == null && candidateStock != null && candidateStock > 0) {
            ItemType.PRODUCT
        } else {
            resolvedType
        }

        val mergedCandidate = currentDraft.copy(
            name = patch.name ?: currentDraft.name,
            description = patch.description ?: currentDraft.description,
            price = patch.price ?: currentDraft.price,
            categoryId = patch.categoryId ?: currentDraft.categoryId,
            type = finalResolvedType,
            stock = if (finalResolvedType == ItemType.SERVICE) {
                null
            } else {
                candidateStock
            }
        )

        val validation = validator.validate(mergedCandidate)

        // Conservar valores válidos anteriores si un campo nuevo del parche fue rechazado por validación
        val safeDraft = validation.validatedDraft.copy(
            name = if (DraftField.NAME in validation.errors) currentDraft.name else validation.validatedDraft.name,
            description = if (DraftField.DESCRIPTION in validation.errors) currentDraft.description else validation.validatedDraft.description,
            price = if (DraftField.PRICE in validation.errors) currentDraft.price else validation.validatedDraft.price,
            categoryId = if (DraftField.CATEGORY in validation.errors) currentDraft.categoryId else validation.validatedDraft.categoryId,
            stock = if (DraftField.STOCK in validation.errors) currentDraft.stock else validation.validatedDraft.stock
        )

        val suggestedTags = suggestTags(safeDraft)
        val finalDraft = safeDraft.copy(tags = suggestedTags)
        val finalValidation = validator.validate(finalDraft)

        return DraftUpdateResult(
            draft = finalValidation.validatedDraft,
            fieldErrors = validation.errors,
            missingFields = finalValidation.missingFields,
            isComplete = finalValidation.isComplete
        )
    }

    private fun suggestTags(draft: ProductDraft): List<String> {
        val catId = draft.categoryId ?: return emptyList()
        val category = ProductCategory.fromId(catId)
        val haystack = normalizeForMatch("${draft.name.orEmpty()} ${draft.description.orEmpty()}")
        if (haystack.isBlank()) return emptyList()

        return category.tags
            .filter { tag ->
                val normalizedTag = normalizeForMatch(tag)
                normalizedTag.length >= 3 && haystack.contains(normalizedTag)
            }
            .take(2)
    }

    private fun normalizeForMatch(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(DIACRITICS_REGEX, "")
    }

    companion object {
        private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    }
}
