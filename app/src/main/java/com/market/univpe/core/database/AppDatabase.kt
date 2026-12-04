package com.market.univpe.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.market.univpe.feature.business.data.datasources.BusinessDao
import com.market.univpe.feature.business.data.datasources.ProductDao
import com.market.univpe.feature.business.data.models.BusinessRoomEntity
import com.market.univpe.feature.business.data.models.ProductRoomEntity
import com.market.univpe.feature.catalog.data.datasources.FacultyDao
import com.market.univpe.feature.catalog.data.models.FacultyRoomEntity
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
        ReportRoomEntity::class,
        FacultyRoomEntity::class
    ],
    version = 15,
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
    abstract fun facultyDao(): FacultyDao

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

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `faculties` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `shortName` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `latitude` REAL,
                        `longitude` REAL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                try {
                    db.execSQL("ALTER TABLE faculties ADD COLUMN latitude REAL")
                } catch (_: Exception) {}
                try {
                    db.execSQL("ALTER TABLE faculties ADD COLUMN longitude REAL")
                } catch (_: Exception) {}
            }
        }
    }
}
