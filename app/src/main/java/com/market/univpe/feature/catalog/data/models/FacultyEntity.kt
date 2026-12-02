package com.market.univpe.feature.catalog.data.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.market.univpe.feature.catalog.domain.models.Faculty

data class FacultyEntity(
    @DocumentId val id: String = "",
    val name: String = "",
    val shortName: String = "",
    @get:PropertyName("isActive") @set:PropertyName("isActive")
    var isActive: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

fun Faculty.toEntity() = FacultyEntity(
    id = id,
    name = name,
    shortName = shortName,
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun FacultyEntity.toDomain() = Faculty(
    id = id,
    name = name,
    shortName = shortName,
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt
)
