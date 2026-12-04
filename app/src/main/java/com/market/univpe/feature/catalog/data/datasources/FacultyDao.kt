package com.market.univpe.feature.catalog.data.datasources

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.market.univpe.feature.catalog.data.models.FacultyRoomEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FacultyDao {
    @Query("SELECT * FROM faculties ORDER BY name ASC")
    fun observeFaculties(): Flow<List<FacultyRoomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFaculties(faculties: List<FacultyRoomEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFaculty(faculty: FacultyRoomEntity)

    @Query("DELETE FROM faculties")
    suspend fun clearFaculties()
}
