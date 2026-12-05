package com.market.univpe.feature.business.domain.repositories

import com.market.univpe.feature.business.domain.models.ProductDraft

interface ProductDraftStore {
    fun put(draft: ProductDraft): String
    fun consume(draftId: String): ProductDraft?
}
