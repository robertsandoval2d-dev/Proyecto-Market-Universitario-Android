package com.market.univpe.feature.catalog.data.repositories

import com.market.univpe.feature.catalog.data.datasources.FacultyRemoteDataSource
import com.market.univpe.feature.catalog.data.models.toDomain
import com.market.univpe.feature.catalog.data.models.toEntity
import com.market.univpe.feature.catalog.domain.models.Faculty
import com.market.univpe.feature.catalog.domain.repositories.FacultyRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

class FacultyRepositoryImpl @Inject constructor(
    private val remoteDataSource: FacultyRemoteDataSource
) : FacultyRepository {

    private val collator = Collator.getInstance(Locale("es", "PE")).apply {
        strength = Collator.PRIMARY
    }

    override fun observeFaculties(): Flow<List<Faculty>> =
        remoteDataSource.observeFaculties()
            .map { entities ->
                entities.map { it.toDomain() }.sortedWith(compareBy(collator) { it.name })
            }

    override suspend fun createFaculty(faculty: Faculty): Result<Unit> =
        runCatchingRemote {
            val now = System.currentTimeMillis()
            remoteDataSource.createFaculty(faculty.copy(createdAt = now, updatedAt = now).toEntity())
        }

    override suspend fun updateFaculty(faculty: Faculty): Result<Unit> =
        runCatchingRemote {
            remoteDataSource.updateFaculty(faculty.copy(updatedAt = System.currentTimeMillis()).toEntity())
        }

    override suspend fun setFacultyActive(facultyId: String, isActive: Boolean): Result<Unit> =
        runCatchingRemote { remoteDataSource.setFacultyActive(facultyId, isActive) }

    private inline fun <T> runCatchingRemote(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
}
