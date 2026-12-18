package com.plainsuite.plainspend.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.plainsuite.plainspend.data.local.entity.SavingsTransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsTransactionDao {

    @Query(
        "SELECT COALESCE(SUM(deltaAmount), 0.0) FROM savings_transactions " +
            "WHERE timestamp >= :startMillis AND timestamp < :endMillis"
    )
    fun observeNetDeltaInRange(startMillis: Long, endMillis: Long): Flow<Double>

    @Query("SELECT * FROM savings_transactions ORDER BY timestamp DESC, id DESC")
    suspend fun getAll(): List<SavingsTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SavingsTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SavingsTransactionEntity>)

    @Query("DELETE FROM savings_transactions")
    suspend fun deleteAll()
}
