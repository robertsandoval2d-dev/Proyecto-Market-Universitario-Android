package com.market.univpe.feature.chatbot.domain.models

/** Las etiquetas visibles viven en `strings_chatbot.xml` (ver `QuickActionChips`). */
enum class QuickAction(
    val inputPrefix: String? = null
) {
    SEARCH_PRODUCT(inputPrefix = "Quiero buscar: "),
    ACTIVE_ORDERS,
    PUBLISH_PRODUCT(inputPrefix = "Quiero publicar: "),
    HOW_TO_ORDER
}
