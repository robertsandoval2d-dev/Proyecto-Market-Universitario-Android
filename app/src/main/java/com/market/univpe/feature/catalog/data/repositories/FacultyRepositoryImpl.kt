package com.market.univpe.feature.catalog.data.repositories

import com.market.univpe.feature.catalog.data.datasources.FacultyLocalDataSource
import com.market.univpe.feature.catalog.data.datasources.FacultyRemoteDataSource
import com.market.univpe.feature.catalog.data.models.toDomain
import com.market.univpe.feature.catalog.data.models.toEntity
import com.market.univpe.feature.catalog.data.models.toRoomEntity
import com.market.univpe.feature.catalog.domain.models.Faculty
import com.market.univpe.feature.catalog.domain.repositories.FacultyRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

class FacultyRepositoryImpl @Inject constructor(
    private val remoteDataSource: FacultyRemoteDataSource,
    private val localDataSource: FacultyLocalDataSource
) : FacultyRepository {

    private val collator = Collator.getInstance(Locale("es", "PE")).apply {
        strength = Collator.PRIMARY
    }

    override fun observeFaculties(): Flow<List<Faculty>> {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                remoteDataSource.observeFaculties().collect { entities ->
                    val roomEntities = entities.map { it.toDomain().toRoomEntity() }
                    localDataSource.saveFaculties(roomEntities)
                }
            } catch (_: Exception) {}
        }

        return localDataSource.observeFaculties().map { roomEntities ->
            roomEntities.map { it.toDomain() }.sortedWith(compareBy(collator) { it.name })
        }
    }

    override suspend fun createFaculty(faculty: Faculty): Result<Unit> =
        runCatchingRemote {
            val now = System.currentTimeMillis()
            val entity = faculty.copy(createdAt = now, updatedAt = now).toEntity()
            val docId = remoteDataSource.createFaculty(entity)
            localDataSource.saveFaculty(
                faculty.copy(id = docId, createdAt = now, updatedAt = now).toRoomEntity()
            )
        }

    override suspend fun updateFaculty(faculty: Faculty): Result<Unit> =
        runCatchingRemote {
            val now = System.currentTimeMillis()
            val updated = faculty.copy(updatedAt = now)
            remoteDataSource.updateFaculty(updated.toEntity())
            localDataSource.saveFaculty(updated.toRoomEntity())
        }

    override suspend fun setFacultyActive(facultyId: String, isActive: Boolean): Result<Unit> =
        runCatchingRemote {
            remoteDataSource.setFacultyActive(facultyId, isActive)
        }

    private inline fun <T> runCatchingRemote(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
}
