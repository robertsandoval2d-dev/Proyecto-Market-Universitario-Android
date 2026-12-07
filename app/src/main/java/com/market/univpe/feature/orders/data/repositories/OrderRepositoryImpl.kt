package com.market.univpe.feature.orders.data.repositories

import android.content.Context
import android.net.Uri
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.market.univpe.feature.orders.data.datasources.MessageLocalDataSource
import com.market.univpe.feature.orders.data.datasources.MessageRemoteDataSource
import com.market.univpe.feature.orders.data.datasources.OrderLocalDataSource
import com.market.univpe.feature.orders.data.datasources.OrderRemoteDataSource
import com.market.univpe.feature.orders.data.models.OrderEntity
import com.market.univpe.feature.orders.data.models.toDomain
import com.market.univpe.feature.orders.data.models.toEntity
import com.market.univpe.feature.orders.data.models.toRoomEntity
import com.market.univpe.feature.orders.data.workers.SyncOrderWorker
import com.market.univpe.feature.orders.data.workers.SyncMessageWorker
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus
import com.market.univpe.feature.orders.domain.models.Message
import com.market.univpe.feature.orders.domain.repositories.OrderRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import com.market.univpe.feature.orders.domain.models.MeetingPoint

class OrderRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val remoteDataSource: OrderRemoteDataSource,
    private val messageRemoteDataSource: MessageRemoteDataSource,
    private val localDataSource: OrderLocalDataSource,
    private val messageLocalDataSource: MessageLocalDataSource
) : OrderRepository {

    override suspend fun getOrders(): Result<List<Order>> {
        TODO("Not yet implemented")
    }

    override suspend fun createOrder(order: Order): Result<Order> {
        return try {
            val entity = order.toEntity()
            val generatedId = remoteDataSource.createOrder(entity)
            val createdOrder = order.copy(id = generatedId, isSale = false)
            // Guardar localmente solo después de recibir el visto bueno de la nube
            localDataSource.insertOrder(createdOrder.toRoomEntity(isSynced = true))
            Result.success(createdOrder)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getOrdersByBuyer(buyerId: String): Flow<List<Order>> = channelFlow {
        // La sincronización remota vive mientras alguien colecciona el flujo y se cancela con él:
        // ya no queda un listener de Firestore huérfano por cada llamada.
        launch {
            syncRemoteOrders(remoteDataSource.getOrdersByBuyerFlow(buyerId), isSale = false)
        }
        // Consultar siempre desde la base de datos local SQLite (Offline-first)
        localDataSource.getOrdersByBuyer(buyerId)
            .map { entities -> entities.map { it.toDomain() } }
            .collect { send(it) }
    }

    override fun getOrdersBySeller(sellerId: String): Flow<List<Order>> = channelFlow {
        launch {
            syncRemoteOrders(remoteDataSource.getOrdersBySellerFlow(sellerId), isSale = true)
        }
        localDataSource.getOrdersBySeller(sellerId)
            .map { entities -> entities.map { it.toDomain() } }
            .collect { send(it) }
    }

    override suspend fun getOrdersSnapshot(userId: String): Result<List<Order>> {
        return try {
            val (asBuyer, asSeller) = coroutineScope {
                val buyer = async { remoteDataSource.getOrdersByBuyerOnce(userId) }
                val seller = async { remoteDataSource.getOrdersBySellerOnce(userId) }
                buyer.await() to seller.await()
            }
            val orders = (asBuyer.map { reconcile(it, isSale = false) } +
                asSeller.map { reconcile(it, isSale = true) })
                .distinctBy { it.id }
            Result.success(orders)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Devuelve el estado efectivo: el remoto, salvo que haya cambios locales aún sin sincronizar. */
    private suspend fun reconcile(entity: OrderEntity, isSale: Boolean): Order {
        val localEntity = localDataSource.getOrderById(entity.id)
        return if (localEntity == null || localEntity.isSynced) {
            val remoteOrder = entity.toDomain().copy(isSale = isSale)
            localDataSource.insertOrder(remoteOrder.toRoomEntity(isSynced = true))
            remoteOrder
        } else {
            localEntity.toDomain()
        }
    }

    private suspend fun syncRemoteOrders(remote: Flow<List<OrderEntity>>, isSale: Boolean) {
        try {
            remote.collect { entities ->
                for (entity in entities) {
                    val localEntity = localDataSource.getOrderById(entity.id)
                    if (localEntity == null || localEntity.isSynced) {
                        val roomEntity = entity.toDomain().copy(isSale = isSale).toRoomEntity(isSynced = true)
                        localDataSource.insertOrder(roomEntity)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Sin red o permisos: Room sigue siendo la fuente de verdad.
        }
    }

    override suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit> {
        return try {
            val localOrder = localDataSource.getOrderById(orderId)
                ?: return Result.failure(Exception("Pedido no encontrado localmente"))

            // 1. Actualizar localmente primero (Offline-First / Optimistic Update) con isSynced = false
            val updatedOrder = localOrder.copy(
                status = newStatus.name,
                updatedAt = System.currentTimeMillis(),
                isSynced = false
            )
            localDataSource.insertOrder(updatedOrder)

            // 2. Programar WorkManager para sincronizar en segundo plano cuando haya conexión
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<SyncOrderWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "sync_orders_work",
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                workRequest
            )

            // 3. Retornar éxito inmediatamente a la UI
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getOrder(orderId: String): Flow<Order?> {
        return remoteDataSource.getOrderFlow(orderId).map { entity ->
            entity?.toDomain()
        }
    }

    override suspend fun getOrderById(orderId: String): Order? {
        return localDataSource.getOrderById(orderId)?.toDomain()
    }

    override suspend fun getOrderRemote(orderId: String): Result<Order?> {
        return try {
            val remoteEntity = remoteDataSource.getOrderById(orderId)
            Result.success(remoteEntity?.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getMessagesForOrder(orderId: String): Flow<List<Message>> = channelFlow {
        // Misma corrección que en pedidos: la sincronización se cancela con el colector.
        launch {
            try {
                messageRemoteDataSource.getMessages(orderId).collect { entities ->
                    for (entity in entities) {
                        val localEntity = messageLocalDataSource.getMessageById(entity.id)
                        if (localEntity == null || localEntity.isSynced) {
                            val roomEntity = entity.toDomain().toRoomEntity(isSynced = true)
                            messageLocalDataSource.insertMessage(roomEntity)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Sin red: se sigue leyendo de SQLite
            }
        }
        // Leer siempre desde SQLite local (Offline-first)
        messageLocalDataSource.getMessagesForOrder(orderId)
            .map { entities -> entities.map { it.toDomain() } }
            .collect { send(it) }
    }

    override fun getAdminMessagesForOrder(orderId: String): Flow<List<Message>> {
        return messageRemoteDataSource.getMessages(orderId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun sendTextMessage(message: Message): Result<Unit> {
        return try {
            // Guardar localmente con isSynced = false
            val roomEntity = message.toRoomEntity(isSynced = false)
            messageLocalDataSource.insertMessage(roomEntity)

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<SyncMessageWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "sync_messages_work",
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                workRequest
            )

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendVoiceMessage(message: Message, localAudioUri: Uri): Result<Unit> {
        return try {
            // Guardar localmente con la URI local del archivo de audio y isSynced = false
            val roomEntity = message.copy(audioUrl = localAudioUri.toString()).toRoomEntity(isSynced = false)
            messageLocalDataSource.insertMessage(roomEntity)

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<SyncMessageWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "sync_messages_work",
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                workRequest
            )

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateMeetingPoint(
        orderId: String,
        meetingPoint: MeetingPoint
    ): Result<Unit> {
        return try {
            localDataSource.getOrderById(orderId)
                ?: return Result.failure(Exception("Pedido no encontrado localmente"))

            localDataSource.updateMeetingPoint(
                orderId = orderId,
                latitude = meetingPoint.latitude,
                longitude = meetingPoint.longitude,
                referenceName = meetingPoint.referenceName,
                addressDetail = meetingPoint.addressDetail,
                isWithinCampus = meetingPoint.isWithinCampus
            )

            enqueueOrderSyncWorker()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun confirmDeliveryWithPin(orderId: String): Result<Unit> {
        return try {
            localDataSource.getOrderById(orderId)
                ?: return Result.failure(Exception("Pedido no encontrado localmente"))

            localDataSource.confirmDeliveryWithPin(orderId)

            enqueueOrderSyncWorker()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun enqueueOrderSyncWorker() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<SyncOrderWorker>()
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "sync_orders_work",
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            workRequest
        )
    }
}
