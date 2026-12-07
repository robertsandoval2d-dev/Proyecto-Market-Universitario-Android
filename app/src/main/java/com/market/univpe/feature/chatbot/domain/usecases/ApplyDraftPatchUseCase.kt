package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductCategory
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.models.DraftField
import com.market.univpe.feature.chatbot.domain.models.ProductDraftPatch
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
    private val allowedCategoryIds: Set<String> =
        ProductCategory.entries.map { it.id }.toSet()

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

        // 1. Borrados explícitos (null en el parche significa "sin cambio", no "borrar").
        val base = applyClears(currentDraft, patch.clearFields)

        // 2. Una categoría inválida del parche se ignora: nunca pisa una categoría válida previa.
        val patchCategory = patch.categoryId
            ?.trim()
            ?.uppercase()
            ?.takeIf { it in allowedCategoryIds }

        val resolvedType = patch.type ?: base.type
        val candidateStock = if (resolvedType == ItemType.SERVICE) {
            null
        } else {
            patch.stock ?: base.stock
        }

        val finalResolvedType = if (resolvedType == null && candidateStock != null && candidateStock > 0) {
            ItemType.PRODUCT
        } else {
            resolvedType
        }

        val mergedCandidate = base.copy(
            name = patch.name ?: base.name,
            description = patch.description ?: base.description,
            price = patch.price ?: base.price,
            categoryId = patchCategory ?: base.categoryId,
            type = finalResolvedType,
            stock = if (finalResolvedType == ItemType.SERVICE) null else candidateStock
        )

        val validation = validator.validate(mergedCandidate)

        // Conserva el valor válido anterior si el valor nuevo del parche fue rechazado.
        val safeDraft = validation.validatedDraft.copy(
            name = if (DraftField.NAME in validation.errors) base.name else validation.validatedDraft.name,
            description = if (DraftField.DESCRIPTION in validation.errors) base.description else validation.validatedDraft.description,
            price = if (DraftField.PRICE in validation.errors) base.price else validation.validatedDraft.price,
            stock = if (DraftField.STOCK in validation.errors) base.stock else validation.validatedDraft.stock
        )

        val finalDraft = safeDraft.copy(tags = suggestTags(safeDraft))
        val finalValidation = validator.validate(finalDraft)

        return DraftUpdateResult(
            draft = finalValidation.validatedDraft,
            fieldErrors = validation.errors,
            missingFields = finalValidation.missingFields,
            isComplete = finalValidation.isComplete
        )
    }

    private fun applyClears(draft: ProductDraft, fields: Set<DraftField>): ProductDraft {
        if (fields.isEmpty()) return draft
        return draft.copy(
            name = if (DraftField.NAME in fields) null else draft.name,
            description = if (DraftField.DESCRIPTION in fields) null else draft.description,
            price = if (DraftField.PRICE in fields) null else draft.price,
            categoryId = if (DraftField.CATEGORY in fields) null else draft.categoryId,
            type = if (DraftField.TYPE in fields) null else draft.type,
            stock = if (DraftField.STOCK in fields) null else draft.stock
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
