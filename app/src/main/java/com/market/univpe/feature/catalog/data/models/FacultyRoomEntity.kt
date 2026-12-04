package com.market.univpe.feature.catalog.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.market.univpe.feature.catalog.domain.models.Faculty

@Entity(tableName = "faculties")
data class FacultyRoomEntity(
    @PrimaryKey val id: String,
    val name: String,
    val shortName: String,
    val isActive: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val latitude: Double? = null,
    val longitude: Double? = null
)

fun Faculty.toRoomEntity() = FacultyRoomEntity(
    id = id,
    name = name,
    shortName = shortName,
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt,
    latitude = latitude,
    longitude = longitude
)

fun FacultyRoomEntity.toDomain() = Faculty(
    id = id,
    name = name,
    shortName = shortName,
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt,
    latitude = latitude,
    longitude = longitude
)
