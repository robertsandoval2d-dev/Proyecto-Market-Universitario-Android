package com.market.univpe.feature.orders.domain.models

enum class OrderStatus(val displayName: String) {
    PENDING("Pendiente"),
    PREPARING("En preparación"),
    COMPLETED("Completado"),
    REJECTED("Rechazado")
}
