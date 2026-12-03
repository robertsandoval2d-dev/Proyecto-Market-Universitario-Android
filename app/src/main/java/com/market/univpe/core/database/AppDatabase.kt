package com.market.univpe.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.market.univpe.feature.business.data.datasources.BusinessDao
import com.market.univpe.feature.business.data.datasources.ProductDao
import com.market.univpe.feature.business.data.models.BusinessRoomEntity
import com.market.univpe.feature.business.data.models.ProductRoomEntity
import com.market.univpe.feature.orders.data.datasources.MessageDao
import com.market.univpe.feature.orders.data.datasources.OrderDao
import com.market.univpe.feature.orders.data.models.MessageRoomEntity
import com.market.univpe.feature.orders.data.models.OrderRoomEntity
import com.market.univpe.feature.reports.data.datasources.ReportDao
import com.market.univpe.feature.reports.data.models.ReportRoomEntity
import com.market.univpe.feature.reviews.data.datasources.ReviewDao
import com.market.univpe.feature.reviews.data.models.ReviewRoomEntity
import com.market.univpe.feature.user.data.datasources.UserDao
import com.market.univpe.feature.user.data.models.UserRoomEntity

@Database(
    entities = [
        ProductRoomEntity::class,
        BusinessRoomEntity::class,
        UserRoomEntity::class,
        OrderRoomEntity::class,
        ReviewRoomEntity::class,
        MessageRoomEntity::class,
        ReportRoomEntity::class
    ],
    version = 14,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun businessDao(): BusinessDao
    abstract fun userDao(): UserDao
    abstract fun orderDao(): OrderDao
    abstract fun reviewDao(): ReviewDao
    abstract fun messageDao(): MessageDao
    abstract fun reportDao(): ReportDao

    companion object {
        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE orders ADD COLUMN meeting_latitude REAL")
                db.execSQL("ALTER TABLE orders ADD COLUMN meeting_longitude REAL")
                db.execSQL("ALTER TABLE orders ADD COLUMN meeting_referenceName TEXT")
                db.execSQL("ALTER TABLE orders ADD COLUMN meeting_addressDetail TEXT")
                db.execSQL("ALTER TABLE orders ADD COLUMN meeting_isWithinCampus INTEGER")
                db.execSQL("ALTER TABLE orders ADD COLUMN deliveryPin TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE orders ADD COLUMN isPinVerified INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE orders ADD COLUMN pinVerifiedAt INTEGER")
            }
        }
    }
}