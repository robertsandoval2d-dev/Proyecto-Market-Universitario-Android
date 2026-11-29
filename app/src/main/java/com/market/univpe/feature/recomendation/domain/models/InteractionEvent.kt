package com.market.univpe.feature.recomendation.domain.models

enum class InteractionType(val weight: Int) {
    VIEW(1),
    FAVORITE(3),
    PURCHASE(5)
}

