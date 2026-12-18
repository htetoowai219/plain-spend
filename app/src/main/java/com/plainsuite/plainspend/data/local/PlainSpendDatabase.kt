package com.plainsuite.plainspend.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.plainsuite.plainspend.data.local.dao.ExpenseDao
import com.plainsuite.plainspend.data.local.dao.SavingsBucketDao
import com.plainsuite.plainspend.data.local.dao.SavingsTransactionDao
import com.plainsuite.plainspend.data.local.entity.ExpenseEntity
import com.plainsuite.plainspend.data.local.entity.SavingsBucketEntity
import com.plainsuite.plainspend.data.local.entity.SavingsTransactionEntity

@Database(
    entities = [
        ExpenseEntity::class,
        SavingsBucketEntity::class,
        SavingsTransactionEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class PlainSpendDatabase : RoomDatabase() {

    abstract fun expenseDao(): ExpenseDao
    abstract fun savingsBucketDao(): SavingsBucketDao
    abstract fun savingsTransactionDao(): SavingsTransactionDao

    companion object {
        @Volatile
        private var instance: PlainSpendDatabase? = null

        fun getInstance(context: Context): PlainSpendDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlainSpendDatabase::class.java,
                    "plain_spend.db"
                ).build().also { instance = it }
            }
        }
    }
}
