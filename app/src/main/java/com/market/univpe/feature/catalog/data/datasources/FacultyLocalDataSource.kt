package com.market.univpe.feature.catalog.data.datasources

import com.market.univpe.feature.catalog.data.models.FacultyRoomEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class FacultyLocalDataSource @Inject constructor(
    private val facultyDao: FacultyDao
) {
    fun observeFaculties(): Flow<List<FacultyRoomEntity>> = facultyDao.observeFaculties()

    suspend fun saveFaculties(faculties: List<FacultyRoomEntity>) {
        facultyDao.insertFaculties(faculties)
    }

    suspend fun saveFaculty(faculty: FacultyRoomEntity) {
        facultyDao.insertFaculty(faculty)
    }
}
