package com.savemoney.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.savemoney.app.data.local.dao.*
import com.savemoney.app.data.local.entity.*

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        FundEntity::class,
        SalaryEntity::class,
        MarketPriceEntity::class,
        CommunityPostEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun fundDao(): FundDao
    abstract fun salaryDao(): SalaryDao
    abstract fun marketPriceDao(): MarketPriceDao
    abstract fun communityPostDao(): CommunityPostDao

    companion object {
        const val DATABASE_NAME = "savemoney.db"

        /** Migration v2 → v3: thêm cột fundRole và isSystemFund vào bảng funds */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE funds ADD COLUMN fundRole TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE funds ADD COLUMN isSystemFund INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}

