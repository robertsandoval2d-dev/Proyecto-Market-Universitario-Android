package com.market.univpe.feature.catalog.domain.models

/**
 * Pregunta frecuente visible para los usuarios en "Ajustes y Soporte".
 */
data class Faq(
    val id: String = "",
    val question: String = "",
    val answer: String = "",
    val category: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    companion object {
        const val QUESTION_MAX_LENGTH = 120
        const val ANSWER_MAX_LENGTH = 1000
    }
}
