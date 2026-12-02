package com.market.univpe.feature.catalog.domain.models

/**
 * Motivo de reporte que el estudiante elige al reportar un pedido.
 * El reporte guardará [id] (reasonId) en lugar del texto.
 */
data class ReportReason(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    companion object {
        const val NAME_MAX_LENGTH = 60
        const val DESCRIPTION_MAX_LENGTH = 150
    }
}
