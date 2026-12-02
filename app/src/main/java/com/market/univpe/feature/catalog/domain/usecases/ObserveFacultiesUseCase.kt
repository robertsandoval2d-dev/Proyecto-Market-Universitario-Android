package com.market.univpe.feature.catalog.domain.usecases

import com.market.univpe.feature.catalog.domain.models.Faculty
import com.market.univpe.feature.catalog.domain.repositories.FacultyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ObserveFacultiesUseCase @Inject constructor(
    private val facultyRepository: FacultyRepository
) {
    operator fun invoke(onlyActive: Boolean = false): Flow<List<Faculty>> {
        return facultyRepository.observeFaculties().map { faculties ->
            if (onlyActive) faculties.filter { it.isActive } else faculties
        }
    }
}
