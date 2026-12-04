package com.market.univpe.feature.catalog.data.datasources

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import com.market.univpe.feature.catalog.data.models.FacultyEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FacultyRemoteDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val facultiesCollection = firestore.collection(COLLECTION)

    fun observeFaculties(): Flow<List<FacultyEntity>> =
        facultiesCollection.snapshots().map { snapshot ->
            snapshot.toObjects(FacultyEntity::class.java)
        }

    suspend fun createFaculty(facultyEntity: FacultyEntity): String {
        val docRef = if (facultyEntity.id.isBlank()) {
            facultiesCollection.document()
        } else {
            facultiesCollection.document(facultyEntity.id)
        }
        val entityToSave = facultyEntity.copy(id = docRef.id)
        docRef.set(entityToSave).await()
        return docRef.id
    }

    suspend fun updateFaculty(facultyEntity: FacultyEntity) {
        facultiesCollection.document(facultyEntity.id)
            .update(
                mapOf(
                    "name" to facultyEntity.name,
                    "shortName" to facultyEntity.shortName,
                    "isActive" to facultyEntity.isActive,
                    "latitude" to facultyEntity.latitude,
                    "longitude" to facultyEntity.longitude,
                    "updatedAt" to facultyEntity.updatedAt
                )
            )
            .await()
    }

    suspend fun setFacultyActive(id: String, isActive: Boolean) {
        facultiesCollection.document(id)
            .update(
                mapOf(
                    "isActive" to isActive,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .await()
    }

    companion object {
        const val COLLECTION = "faculties"
    }
}
