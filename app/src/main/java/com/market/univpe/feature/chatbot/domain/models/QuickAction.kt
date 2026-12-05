package com.market.univpe.feature.chatbot.domain.models

enum class QuickAction(
    val label: String,
    val inputPrefix: String? = null
) {
    SEARCH_PRODUCT(
        label = "🔍 Buscar producto",
        inputPrefix = "Quiero buscar: "
    ),
    ACTIVE_ORDERS(
        label = "📦 Mis pedidos activos"
    ),
    PUBLISH_PRODUCT(
        label = "➕ Publicar producto",
        inputPrefix = "Quiero publicar: "
    ),
    HOW_TO_ORDER(
        label = "❓ ¿Cómo hacer una orden?"
    )
}
