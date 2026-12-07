package com.market.univpe.feature.business.data.datasources

import com.market.univpe.feature.business.data.models.ProductEntity
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Filter
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class ProductRemoteDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {

    suspend fun getProduct(productId: String): ProductEntity? {
        val snapshot = firestore.collection("products").document(productId).get().await()
        return snapshot.toObject(ProductEntity::class.java)
    }

    suspend fun getProductsByBusiness(businessId: String): List<ProductEntity> {
        val snapshot = firestore.collection("products")
            .whereEqualTo("businessId", businessId)
            .get()
            .await()
        return snapshot.documents.mapNotNull { it.toObject(ProductEntity::class.java) }
    }

    suspend fun getProducts(): List<ProductEntity> {
        val snapshot = firestore.collection("products").get().await()
        return snapshot.documents.mapNotNull { it.toObject(ProductEntity::class.java) }
    }

    suspend fun getCandidateProducts(topTags: List<String>): List<ProductEntity> {
        val products = firestore.collection("products")

        val query = if (topTags.isNotEmpty()) {
            val seeds = topTags.take(10)
            products.where(
                Filter.and(
                    Filter.equalTo("isAvailable", true),
                    Filter.or(
                        Filter.arrayContainsAny("tags", seeds),
                        Filter.inArray("category", seeds)
                    )
                )
            )
        } else {
            products.whereEqualTo("isAvailable", true)
        }

        val snapshot = query.limit(30).get().await()
        return snapshot.documents.mapNotNull { it.toObject(ProductEntity::class.java) }
    }

    suspend fun getAvailableProducts(limit: Int): List<ProductEntity> {
        val snapshot = firestore.collection("products")
            .whereEqualTo("isAvailable", true)
            .limit(limit.toLong())
            .get()
            .await()
        return snapshot.documents.mapNotNull { it.toObject(ProductEntity::class.java) }
    }

    suspend fun incrementField(productId: String, field: String) {
        firestore.collection("products")
            .document(productId)
            .update(field, FieldValue.increment(1))
            .await()
    }

    fun observeProducts(): Flow<List<ProductEntity>> = callbackFlow {
        val listener = firestore.collection("products")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val products = snapshot?.documents
                    ?.mapNotNull { it.toObject(ProductEntity::class.java) }
                    ?: emptyList()
                trySend(products)
            }
        awaitClose { listener.remove() }
    }

    suspend fun createProduct(productEntity: ProductEntity): String {
        val docRef = if (productEntity.id.isNotBlank()) {
            firestore.collection("products").document(productEntity.id)
        } else {
            firestore.collection("products").document()
        }
        val entityToSave = productEntity.copy(id = docRef.id)
        docRef.set(entityToSave).await()
        return docRef.id
    }

    suspend fun updateProduct(productEntity: ProductEntity) {
        val updates = mapOf(
            "businessId" to productEntity.businessId,
            "businessName" to productEntity.businessName,
            "name" to productEntity.name,
            "description" to productEntity.description,
            "price" to productEntity.price,
            "type" to productEntity.type,
            "category" to productEntity.category,
            "images" to productEntity.images,
            "stock" to productEntity.stock,
            "tags" to productEntity.tags
        )
        firestore.collection("products")
            .document(productEntity.id)
            .set(updates, SetOptions.merge())
            .await()
    }

    suspend fun updateBusinessNameInProducts(businessId: String, newBusinessName: String) {
        val snapshot = firestore.collection("products")
            .whereEqualTo("businessId", businessId)
            .get()
            .await()

        if (snapshot.documents.isNotEmpty()) {
            val batch = firestore.batch()
            for (doc in snapshot.documents) {
                batch.update(doc.reference, "businessName", newBusinessName)
            }
            batch.commit().await()
        }
    }

    suspend fun deleteProduct(productId: String) {
        firestore.collection("products")
            .document(productId)
            .delete()
            .await()
    }
}
