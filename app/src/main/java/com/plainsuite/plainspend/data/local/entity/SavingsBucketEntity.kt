package com.plainsuite.plainspend.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "savings_buckets")
data class SavingsBucketEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val currentAmount: Double,
    val targetAmount: Double,
    val createdAt: Long
)
