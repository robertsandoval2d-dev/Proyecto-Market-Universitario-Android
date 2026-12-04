package com.market.univpe.feature.business.data.workers

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.market.univpe.feature.business.data.datasources.ProductLocalDataSource
import com.market.univpe.feature.business.data.datasources.ProductRemoteDataSource
import com.market.univpe.feature.business.data.models.toDomain
import com.market.univpe.feature.business.data.models.toEntity
import com.market.univpe.feature.business.domain.repositories.BusinessStorageRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncProductWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val localDataSource: ProductLocalDataSource,
    private val remoteDataSource: ProductRemoteDataSource,
    private val storageRepository: BusinessStorageRepository
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "SyncProductWorker"
    }

    override suspend fun doWork(): Result {
        return try {
            val unsyncedEntities = localDataSource.getUnsyncedProducts()
            Log.d(TAG, "Found ${unsyncedEntities.size} unsynced products to sync.")
            if (unsyncedEntities.isEmpty()) {
                return Result.success()
            }

            for (entity in unsyncedEntities) {
                val product = entity.toDomain()
                var images = product.images

                Log.d(TAG, "Syncing product: ${product.name} (ID: ${product.id}, isNew: ${entity.isNew})")

                // Si NO es un producto nuevo (es una edición de un producto que ya existía en la nube),
                // verificar si fue eliminado en Firestore antes de subir cualquier imagen o dato
                if (!entity.isNew && product.id.isNotBlank()) {
                    val existingRemoteProduct = remoteDataSource.getProduct(product.id)
                    if (existingRemoteProduct == null) {
                        Log.w(TAG, "El producto ${product.id} fue eliminado en Firestore por moderación. Eliminando de Room.")
                        localDataSource.deleteProduct(product.id)
                        continue
                    }
                }

                // Si la imagen es local, subirla a Storage primero
                val localImageUri = images.firstOrNull()
                if (!localImageUri.isNullOrBlank() && !localImageUri.startsWith("http")) {
                    Log.d(TAG, "Uploading local image for product: $localImageUri")
                    val uploadResult = storageRepository.uploadProductImage(product.id, localImageUri)
                    val downloadUrl = uploadResult.getOrNull()
                    if (downloadUrl != null) {
                        images = listOf(downloadUrl)
                        Log.d(TAG, "Image uploaded successfully: $downloadUrl")
                        // Actualizar de inmediato la URL permanente en SQLite local
                        localDataSource.updateProductImageUrl(product.id, downloadUrl)
                    } else {
                        Log.e(TAG, "Failed to upload image for product ${product.id}: ${uploadResult.exceptionOrNull()?.message}")
                        return Result.retry()
                    }
                }

                val productToUpload = product.copy(images = images)

                // Subir a Firestore (creación nueva vs. actualización existente)
                if (entity.isNew) {
                    Log.d(TAG, "Creating new product in Firestore: ${productToUpload.id}")
                    remoteDataSource.createProduct(productToUpload.toEntity())
                } else {
                    Log.d(TAG, "Updating existing product in Firestore: ${productToUpload.id}")
                    remoteDataSource.updateProduct(productToUpload.toEntity())
                }

                // Marcar como sincronizado y ya no nuevo en local (isSynced = 1, isNew = 0)
                localDataSource.markAsSynced(product.id)
                Log.d(TAG, "Product successfully synced and marked in Room: ${product.id}")
            }

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Exception during product synchronization", e)
            Result.retry()
        }
    }
}
