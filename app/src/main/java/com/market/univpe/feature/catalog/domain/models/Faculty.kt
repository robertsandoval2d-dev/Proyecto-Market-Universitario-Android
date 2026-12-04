package com.market.univpe.feature.catalog.domain.models

data class Faculty(
    val id: String = "",
    val name: String = "",
    val shortName: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val latitude: Double? = null,
    val longitude: Double? = null
) {
    companion object {
        const val SHORT_NAME_MAX_LENGTH = 15
        const val NAME_MAX_LENGTH = 80
    }
}
