package com.market.univpe.feature.catalog.domain.repositories

import com.market.univpe.feature.catalog.domain.models.Faculty
import kotlinx.coroutines.flow.Flow

interface FacultyRepository {

    fun observeFaculties(): Flow<List<Faculty>>

    suspend fun createFaculty(faculty: Faculty): Result<Unit>

    suspend fun updateFaculty(faculty: Faculty): Result<Unit>

    suspend fun setFacultyActive(facultyId: String, isActive: Boolean): Result<Unit>
}
