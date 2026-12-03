package com.market.univpe.feature.orders.data.datasources

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.market.univpe.feature.orders.data.models.OrderRoomEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders WHERE buyerId = :buyerId ORDER BY createdAt DESC")
    fun getOrdersByBuyer(buyerId: String): Flow<List<OrderRoomEntity>>

    @Query("SELECT * FROM orders WHERE sellerId = :sellerId ORDER BY createdAt DESC")
    fun getOrdersBySeller(sellerId: String): Flow<List<OrderRoomEntity>>

    @Query("SELECT * FROM orders WHERE id = :orderId")
    suspend fun getOrderById(orderId: String): OrderRoomEntity?

    @Query("SELECT * FROM orders WHERE isSynced = 0")
    suspend fun getUnsyncedOrders(): List<OrderRoomEntity>

    @Query("UPDATE orders SET isSynced = 1 WHERE id = :orderId")
    suspend fun markAsSynced(orderId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrders(orders: List<OrderRoomEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderRoomEntity)

    @Query("""
    UPDATE orders 
    SET meeting_latitude = :latitude,
        meeting_longitude = :longitude,
        meeting_referenceName = :referenceName,
        meeting_addressDetail = :addressDetail,
        meeting_isWithinCampus = :isWithinCampus,
        updatedAt = :updatedAt,
        isSynced = 0
    WHERE id = :orderId
""")
    suspend fun updateMeetingPoint(
        orderId: String,
        latitude: Double,
        longitude: Double,
        referenceName: String,
        addressDetail: String,
        isWithinCampus: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("""
    UPDATE orders 
    SET isPinVerified = 1,
        pinVerifiedAt = :verifiedAt,
        status = 'COMPLETED',
        updatedAt = :verifiedAt,
        isSynced = 0
    WHERE id = :orderId
""")
    suspend fun confirmDeliveryWithPin(
        orderId: String,
        verifiedAt: Long = System.currentTimeMillis()
    )
}
