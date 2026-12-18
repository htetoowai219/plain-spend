package com.plainsuite.plainspend.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.plainsuite.plainspend.data.local.entity.SavingsBucketEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsBucketDao {

    @Query("SELECT * FROM savings_buckets ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<SavingsBucketEntity>>

    @Query("SELECT * FROM savings_buckets ORDER BY createdAt ASC, id ASC")
    suspend fun getAll(): List<SavingsBucketEntity>

    @Query("SELECT * FROM savings_buckets WHERE id = :id")
    suspend fun getById(id: Long): SavingsBucketEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SavingsBucketEntity): Long

    @Update
    suspend fun update(entity: SavingsBucketEntity)

    @Query("DELETE FROM savings_buckets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM savings_buckets")
    suspend fun deleteAll()
}
