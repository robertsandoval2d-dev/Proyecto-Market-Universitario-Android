package com.market.univpe.feature.catalog.domain.usecases

import com.market.univpe.feature.catalog.domain.models.Faculty
import com.market.univpe.feature.catalog.domain.repositories.FacultyRepository
import com.market.univpe.feature.orders.domain.utils.CampusGeofence
import javax.inject.Inject

class FacultyValidationException(
    val field: Field,
    message: String
) : Exception(message) {
    enum class Field { NAME, SHORT_NAME, LOCATION }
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

        validate(
            id = faculty.id,
            name = name,
            shortName = shortName,
            latitude = faculty.latitude,
            longitude = faculty.longitude,
            existing = existingFaculties
        )?.let { return Result.failure(it) }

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
        latitude: Double?,
        longitude: Double?,
        existing: List<Faculty>
    ): FacultyValidationException? {
        val others = existing.filter { it.id != id }

        if (name.isBlank()) {
            return FacultyValidationException(
                FacultyValidationException.Field.NAME, "El nombre es obligatorio"
            )
        }
        if (name.length > Faculty.NAME_MAX_LENGTH) {
            return FacultyValidationException(
                FacultyValidationException.Field.NAME,
                "Máximo ${Faculty.NAME_MAX_LENGTH} caracteres"
            )
        }
        if (others.any { it.name.equals(name, ignoreCase = true) }) {
            return FacultyValidationException(
                FacultyValidationException.Field.NAME, "Ya existe una facultad con ese nombre"
            )
        }
        if (shortName.isBlank()) {
            return FacultyValidationException(
                FacultyValidationException.Field.SHORT_NAME, "La sigla o nombre corto es obligatorio"
            )
        }
        if (shortName.length > Faculty.SHORT_NAME_MAX_LENGTH) {
            return FacultyValidationException(
                FacultyValidationException.Field.SHORT_NAME,
                "Máximo ${Faculty.SHORT_NAME_MAX_LENGTH} caracteres"
            )
        }
        if (others.any { it.shortName.equals(shortName, ignoreCase = true) }) {
            return FacultyValidationException(
                FacultyValidationException.Field.SHORT_NAME,
                "Ya existe una facultad con la sigla $shortName"
            )
        }

        // Validación opcional de coordenadas
        if (latitude != null || longitude != null) {
            if (latitude == null || longitude == null) {
                return FacultyValidationException(
                    FacultyValidationException.Field.LOCATION,
                    "Debes proporcionar tanto latitud como longitud"
                )
            }
            if (latitude == 0.0 && longitude == 0.0) {
                return FacultyValidationException(
                    FacultyValidationException.Field.LOCATION,
                    "Las coordenadas no pueden ser (0.0, 0.0)"
                )
            }
            if (!CampusGeofence.isInsideUnmsmCampus(latitude, longitude)) {
                return FacultyValidationException(
                    FacultyValidationException.Field.LOCATION,
                    "Las coordenadas deben estar dentro del perímetro de Ciudad Universitaria (UNMSM)"
                )
            }
        }

        return null
    }
}
