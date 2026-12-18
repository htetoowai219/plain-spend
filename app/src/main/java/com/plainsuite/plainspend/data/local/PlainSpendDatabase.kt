package com.plainsuite.plainspend.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.plainsuite.plainspend.data.local.dao.CategoryDao
import com.plainsuite.plainspend.data.local.dao.ExpenseDao
import com.plainsuite.plainspend.data.local.dao.SavingsBucketDao
import com.plainsuite.plainspend.data.local.dao.SavingsTransactionDao
import com.plainsuite.plainspend.data.local.entity.CategoryEntity
import com.plainsuite.plainspend.data.local.entity.ExpenseEntity
import com.plainsuite.plainspend.data.local.entity.SavingsBucketEntity
import com.plainsuite.plainspend.data.local.entity.SavingsTransactionEntity
import com.plainsuite.plainspend.data.model.ExpenseCategory

@Database(
    entities = [
        ExpenseEntity::class,
        SavingsBucketEntity::class,
        SavingsTransactionEntity::class,
        CategoryEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class PlainSpendDatabase : RoomDatabase() {

    abstract fun expenseDao(): ExpenseDao
    abstract fun savingsBucketDao(): SavingsBucketDao
    abstract fun savingsTransactionDao(): SavingsTransactionDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var instance: PlainSpendDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                createCategoriesTableAndSeed(db)
            }
        }

        private fun createCategoriesTableAndSeed(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `categories` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `isDefault` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_name` ON `categories` (`name`)"
            )
            seedDefaultCategories(db)
        }

        fun seedDefaultCategories(db: SupportSQLiteDatabase) {
            val baseTimestamp = 1_700_000_000_000L
            ExpenseCategory.entries.forEachIndexed { index, category ->
                db.execSQL(
                    "INSERT OR IGNORE INTO `categories` (`name`, `isDefault`, `createdAt`) VALUES (?, 1, ?)",
                    arrayOf<Any>(category.label, baseTimestamp + index)
                )
            }
        }

        fun getInstance(context: Context): PlainSpendDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlainSpendDatabase::class.java,
                    "plain_spend.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            seedDefaultCategories(db)
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            seedDefaultCategories(db)
                        }
                    })
                    .build()
                    .also { instance = it }
            }
        }
    }
}
