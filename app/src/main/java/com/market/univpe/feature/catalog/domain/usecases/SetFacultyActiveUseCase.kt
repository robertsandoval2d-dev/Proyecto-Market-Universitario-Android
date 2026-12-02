package com.market.univpe.feature.catalog.domain.usecases

import com.market.univpe.feature.catalog.domain.repositories.FacultyRepository
import javax.inject.Inject

class SetFacultyActiveUseCase @Inject constructor(
    private val facultyRepository: FacultyRepository
) {
    suspend operator fun invoke(facultyId: String, isActive: Boolean): Result<Unit> {
        if (facultyId.isBlank()) return Result.failure(Exception("Facultad no válida"))
        return facultyRepository.setFacultyActive(facultyId, isActive)
    }
}
