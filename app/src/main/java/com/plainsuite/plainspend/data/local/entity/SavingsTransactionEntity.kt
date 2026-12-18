package com.plainsuite.plainspend.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "savings_transactions",
    foreignKeys = [
        ForeignKey(
            entity = SavingsBucketEntity::class,
            parentColumns = ["id"],
            childColumns = ["bucketId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["bucketId"]), Index(value = ["timestamp"])]
)
data class SavingsTransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val bucketId: Long,
    val deltaAmount: Double,
    val timestamp: Long
)
