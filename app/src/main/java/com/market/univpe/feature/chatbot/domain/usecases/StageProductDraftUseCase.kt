package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.business.domain.repositories.ProductDraftStore
import com.market.univpe.feature.chatbot.domain.policy.ProductDraftValidator
import javax.inject.Inject

data class StagedDraftResult(
    val draftId: String,
    val itemType: ItemType
)

class StageProductDraftUseCase @Inject constructor(
    private val draftStore: ProductDraftStore,
    private val validator: ProductDraftValidator
) {
    operator fun invoke(draft: ProductDraft): Result<StagedDraftResult> {
        val validation = validator.validate(draft)
        val resolvedType = validation.validatedDraft.type
        if (!validation.isComplete || resolvedType == null) {
            return Result.failure(
                IllegalStateException("El borrador aún no tiene todos los datos obligatorios.")
            )
        }

        val draftId = draftStore.put(validation.validatedDraft)
        return Result.success(
            StagedDraftResult(
                draftId = draftId,
                itemType = resolvedType
            )
        )
    }
}
