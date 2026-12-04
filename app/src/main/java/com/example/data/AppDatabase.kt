package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ExpenseEntity::class,
        CategoryEntity::class,
        FriendEntity::class,
        ExpenseSplitEntity::class,
        FriendSettlementEntity::class,
        BudgetEntity::class,
        UserProfileEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE expense_splits ADD COLUMN categoryName TEXT NOT NULL DEFAULT 'General'")
                db.execSQL("ALTER TABLE expense_splits ADD COLUMN categoryColorHex TEXT NOT NULL DEFAULT '#8B5CF6'")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_profile` (
                        `id` INTEGER NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `profilePhotoPath` TEXT NOT NULL,
                        `contactNumber` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `age` TEXT NOT NULL,
                        `gender` TEXT NOT NULL,
                        `occupation` TEXT NOT NULL,
                        `upiId` TEXT NOT NULL,
                        `paymentNote` TEXT NOT NULL,
                        `paymentQrPath` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pocket_expense_tracker.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
