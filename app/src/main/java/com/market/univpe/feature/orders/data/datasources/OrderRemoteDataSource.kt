package com.market.univpe.feature.orders.data.datasources

import android.util.Log
import com.market.univpe.feature.orders.data.models.OrderEntity
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import com.market.univpe.feature.orders.data.models.MeetingPointEntity
import javax.inject.Inject

class OrderRemoteDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
){
    private val ordersCollection = firestore.collection("orders")
    private val productsCollection = firestore.collection("products")

    suspend fun createOrder(orderEntity: OrderEntity): String {
        val orderDocRef = ordersCollection.document()
        val newOrder = orderEntity.copy(id = orderDocRef.id)
        val productDocRef = productsCollection.document(orderEntity.productId)

        firestore.runTransaction { transaction ->
            val productSnapshot = transaction.get(productDocRef)
            if (!productSnapshot.exists()) {
                throw Exception("El producto no existe")
            }

            val currentAvailable = productSnapshot.getLong("stock")
            val currentReserved = productSnapshot.getLong("reservedStock") ?: 0L

            if (currentAvailable != null) {
                // Producto con stock limitado
                if (currentAvailable < orderEntity.quantity) {
                    throw Exception("Stock insuficiente o producto agotado")
                }

                val newAvailable = currentAvailable - orderEntity.quantity
                val newReserved = currentReserved + orderEntity.quantity
                val isAvailable = newAvailable > 0

                transaction.update(productDocRef, "stock", newAvailable)
                transaction.update(productDocRef, "reservedStock", newReserved)
                transaction.update(productDocRef, "isAvailable", isAvailable)
            } else {
                // Stock ilimitado o indefinido -> Servicios
                val newReserved = currentReserved + orderEntity.quantity
                transaction.update(productDocRef, "reservedStock", newReserved)
            }

            transaction.set(orderDocRef, newOrder)
            null
        }.await()

        return orderDocRef.id
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String) {
        Log.d("OrderRemoteDataSource", "updateOrderStatus called for orderId: $orderId with newStatus: $newStatus")
        val orderDocRef = ordersCollection.document(orderId)

        firestore.runTransaction { transaction ->
            val orderSnapshot = transaction.get(orderDocRef)
            if (!orderSnapshot.exists()) {
                Log.e("OrderRemoteDataSource", "Order does not exist: $orderId")
                throw Exception("La orden no existe")
            }

            val currentStatus = orderSnapshot.getString("status") ?: ""
            Log.d("OrderRemoteDataSource", "Order found: $orderId, currentStatus: $currentStatus, targetStatus: $newStatus")
            if (currentStatus == newStatus) {
                Log.d("OrderRemoteDataSource", "Current status equals new status ($newStatus). Skipping update.")
                return@runTransaction null
            }

            val productId = orderSnapshot.getString("productId") ?: ""
            val quantity = (orderSnapshot.getLong("quantity") ?: 1L).toInt()
            Log.d("OrderRemoteDataSource", "Order details - productId: $productId, quantity: $quantity")

            transaction.update(
                orderDocRef,
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to System.currentTimeMillis()
                )
            )

            if (productId.isNotBlank()) {
                val productDocRef = productsCollection.document(productId)
                val productSnapshot = transaction.get(productDocRef)

                if (productSnapshot.exists()) {
                    val currentReserved = productSnapshot.getLong("reservedStock") ?: 0L
                    val currentStock = productSnapshot.getLong("stock")
                    val currentSalesCount = productSnapshot.getLong("salesCount") ?: 0L
                    Log.d("OrderRemoteDataSource", "Product found: $productId, currentReserved: $currentReserved, currentStock: $currentStock, currentSalesCount: $currentSalesCount")

                    when (newStatus) {
                        "COMPLETED" -> {
                            if (currentStatus != "COMPLETED") {
                                val newReserved = maxOf(0L, currentReserved - quantity)
                                val newSalesCount = currentSalesCount + quantity
                                Log.d("OrderRemoteDataSource", "Updating product for COMPLETED - newReserved: $newReserved, newSalesCount: $newSalesCount")
                                transaction.update(
                                    productDocRef,
                                    mapOf(
                                        "reservedStock" to newReserved,
                                        "salesCount" to newSalesCount
                                    )
                                )
                            }
                        }
                        "REJECTED", "CANCELLED" -> {
                            if (currentStatus != "REJECTED" && currentStatus != "CANCELLED") {
                                val newReserved = maxOf(0L, currentReserved - quantity)
                                Log.d("OrderRemoteDataSource", "Updating product for REJECTED/CANCELLED - newReserved: $newReserved")
                                transaction.update(productDocRef, "reservedStock", newReserved)

                                if (currentStock != null) {
                                    val newStock = currentStock + quantity
                                    Log.d("OrderRemoteDataSource", "Restoring stock for REJECTED/CANCELLED - newStock: $newStock")
                                    transaction.update(productDocRef, "stock", newStock)
                                    transaction.update(productDocRef, "isAvailable", true)
                                }
                            }
                        }
                        else -> {
                            Log.d("OrderRemoteDataSource", "Status $newStatus does not trigger stock/reservedStock adjustments.")
                        }
                    }
                } else {
                    Log.w("OrderRemoteDataSource", "Product document does not exist for productId: $productId")
                }
            } else {
                Log.w("OrderRemoteDataSource", "Product ID is blank for orderId: $orderId")
            }
            null
        }.await()
        Log.d("OrderRemoteDataSource", "updateOrderStatus completed successfully for orderId: $orderId")
    }

    fun getOrdersByBuyerFlow(buyerId: String): Flow<List<OrderEntity>> = callbackFlow {
        val subscription = ordersCollection
            .whereEqualTo("buyerId", buyerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val orders = snapshot.toObjects(OrderEntity::class.java)
                    trySend(orders.sortedByDescending { it.createdAt }).isSuccess
                }
            }
        awaitClose { subscription.remove() }
    }

    fun getOrdersBySellerFlow(sellerId: String): Flow<List<OrderEntity>> = callbackFlow {
        val subscription = ordersCollection
            .whereEqualTo("sellerId", sellerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val orders = snapshot.toObjects(OrderEntity::class.java)
                    trySend(orders.sortedByDescending { it.createdAt }).isSuccess
                }
            }
        awaitClose { subscription.remove() }
    }

    suspend fun getOrderById(orderId: String): OrderEntity? {
        val snapshot = ordersCollection.document(orderId).get().await()
        return snapshot.toObject(OrderEntity::class.java)
    }

    fun getOrderFlow(orderId: String): Flow<OrderEntity?> = callbackFlow {
        val subscription = ordersCollection.document(orderId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val order = snapshot.toObject(OrderEntity::class.java)
                    trySend(order).isSuccess
                } else {
                    trySend(null).isSuccess
                }
            }
        awaitClose { subscription.remove() }
    }

    suspend fun updateMeetingPoint(
        orderId: String,
        meetingPoint: MeetingPointEntity,
        updatedAt: Long
    ) {
        ordersCollection.document(orderId).update(
            mapOf(
                "meetingPoint" to meetingPoint,
                "updatedAt" to updatedAt
            )
        ).await()
    }

    suspend fun confirmDeliveryWithPin(
        orderId: String,
        pinVerifiedAt: Long
    ) {
        Log.d("OrderRemoteDataSource", "confirmDeliveryWithPin called for orderId: $orderId")
        val orderDocRef = ordersCollection.document(orderId)

        firestore.runTransaction { transaction ->
            val orderSnapshot = transaction.get(orderDocRef)
            if (!orderSnapshot.exists()) {
                Log.e("OrderRemoteDataSource", "Order does not exist in confirmDeliveryWithPin: $orderId")
                throw Exception("La orden no existe")
            }

            val currentStatus = orderSnapshot.getString("status") ?: ""
            val isAlreadyVerified = orderSnapshot.getBoolean("isPinVerified") ?: false
            Log.d("OrderRemoteDataSource", "Order found in confirmDeliveryWithPin - currentStatus: $currentStatus, isAlreadyVerified: $isAlreadyVerified")

            if (currentStatus == "COMPLETED" && isAlreadyVerified) {
                Log.d("OrderRemoteDataSource", "Order already completed and verified. Skipping.")
                return@runTransaction null
            }

            val productId = orderSnapshot.getString("productId") ?: ""
            val quantity = (orderSnapshot.getLong("quantity") ?: 1L).toInt()
            Log.d("OrderRemoteDataSource", "Order details - productId: $productId, quantity: $quantity")

            transaction.update(
                orderDocRef,
                mapOf(
                    "status" to "COMPLETED",
                    "isPinVerified" to true,
                    "pinVerifiedAt" to pinVerifiedAt,
                    "updatedAt" to pinVerifiedAt
                )
            )

            if (productId.isNotBlank() && currentStatus != "COMPLETED") {
                val productDocRef = productsCollection.document(productId)
                val productSnapshot = transaction.get(productDocRef)

                if (productSnapshot.exists()) {
                    val currentReserved = productSnapshot.getLong("reservedStock") ?: 0L
                    val currentSalesCount = productSnapshot.getLong("salesCount") ?: 0L
                    val newReserved = maxOf(0L, currentReserved - quantity)
                    val newSalesCount = currentSalesCount + quantity
                    Log.d("OrderRemoteDataSource", "Updating product for pin confirmation - newReserved: $newReserved, newSalesCount: $newSalesCount")
                    transaction.update(
                        productDocRef,
                        mapOf(
                            "reservedStock" to newReserved,
                            "salesCount" to newSalesCount
                        )
                    )
                } else {
                    Log.w("OrderRemoteDataSource", "Product document does not exist in confirmDeliveryWithPin for productId: $productId")
                }
            }
            null
        }.await()
        Log.d("OrderRemoteDataSource", "confirmDeliveryWithPin completed successfully for orderId: $orderId")
    }
}
