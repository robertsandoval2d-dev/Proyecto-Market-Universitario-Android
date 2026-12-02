package com.market.univpe.feature.catalog.domain.usecases

import com.market.univpe.feature.catalog.domain.models.Faculty
import com.market.univpe.feature.catalog.domain.repositories.FacultyRepository
import javax.inject.Inject

class FacultyValidationException(
    val field: Field,
    message: String
) : Exception(message) {
    enum class Field { NAME, SHORT_NAME }
}

class SaveFacultyUseCase @Inject constructor(
    private val facultyRepository: FacultyRepository
) {
    suspend operator fun invoke(
        faculty: Faculty,
        existingFaculties: List<Faculty>
    ): Result<Unit> {
        val name = faculty.name.trim().replace(Regex("\\s+"), " ")
        val shortName = faculty.shortName.trim().replace(Regex("\\s+"), " ")

        validate(faculty.id, name, shortName, existingFaculties)?.let { return Result.failure(it) }

        val normalized = faculty.copy(name = name, shortName = shortName)
        return if (faculty.id.isBlank()) {
            facultyRepository.createFaculty(normalized)
        } else {
            facultyRepository.updateFaculty(normalized)
        }
    }

    private fun validate(
        id: String,
        name: String,
        shortName: String,
        existing: List<Faculty>
    ): FacultyValidationException? {
        val others = existing.filter { it.id != id }

        return when {
            name.isBlank() -> FacultyValidationException(
                FacultyValidationException.Field.NAME, "El nombre es obligatorio"
            )
            name.length > Faculty.NAME_MAX_LENGTH -> FacultyValidationException(
                FacultyValidationException.Field.NAME,
                "Máximo ${Faculty.NAME_MAX_LENGTH} caracteres"
            )
            others.any { it.name.equals(name, ignoreCase = true) } -> FacultyValidationException(
                FacultyValidationException.Field.NAME, "Ya existe una facultad con ese nombre"
            )
            shortName.isBlank() -> FacultyValidationException(
                FacultyValidationException.Field.SHORT_NAME, "La sigla o nombre corto es obligatorio"
            )
            shortName.length > Faculty.SHORT_NAME_MAX_LENGTH -> FacultyValidationException(
                FacultyValidationException.Field.SHORT_NAME,
                "Máximo ${Faculty.SHORT_NAME_MAX_LENGTH} caracteres"
            )
            others.any { it.shortName.equals(shortName, ignoreCase = true) } -> FacultyValidationException(
                FacultyValidationException.Field.SHORT_NAME,
                "Ya existe una facultad con la sigla $shortName"
            )
            else -> null
        }
    }
}
