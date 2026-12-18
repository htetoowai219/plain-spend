package com.plainsuite.plainspend.data.repository

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.room.withTransaction
import com.plainsuite.plainspend.data.local.PlainSpendDatabase
import com.plainsuite.plainspend.data.local.dao.ExpenseDao
import com.plainsuite.plainspend.data.local.dao.SavingsBucketDao
import com.plainsuite.plainspend.data.local.dao.SavingsTransactionDao
import com.plainsuite.plainspend.data.local.entity.ExpenseEntity
import com.plainsuite.plainspend.data.local.entity.SavingsBucketEntity
import com.plainsuite.plainspend.data.local.entity.SavingsTransactionEntity
import com.plainsuite.plainspend.data.model.ExpenseCategory
import com.plainsuite.plainspend.data.portability.ExportFormat
import com.plainsuite.plainspend.data.portability.RecordsBackup
import com.plainsuite.plainspend.data.portability.RecordsSerializer
import com.plainsuite.plainspend.util.DateTimeFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.YearMonth

data class ImportResult(
    val expensesCount: Int,
    val bucketsCount: Int,
    val transactionsCount: Int
) {
    val totalCount: Int
        get() = expensesCount + bucketsCount + transactionsCount
}

class SpendRepository(
    private val database: PlainSpendDatabase,
    private val expenseDao: ExpenseDao,
    private val savingsBucketDao: SavingsBucketDao,
    private val savingsTransactionDao: SavingsTransactionDao
) {

    fun observeExpensesForMonth(yearMonth: YearMonth): Flow<List<ExpenseEntity>> {
        val (startMillis, endMillis) = DateTimeFormatters.monthRangeMillis(yearMonth)
        return expenseDao.observeByRange(startMillis, endMillis)
    }

    fun observeSavingsBuckets(): Flow<List<SavingsBucketEntity>> =
        savingsBucketDao.observeAll()

    fun observeAddedToSavingsForMonth(yearMonth: YearMonth): Flow<Double> {
        val (startMillis, endMillis) = DateTimeFormatters.monthRangeMillis(yearMonth)
        return savingsTransactionDao.observeNetDeltaInRange(startMillis, endMillis)
    }

    suspend fun addExpense(
        amount: Double,
        category: ExpenseCategory,
        note: String,
        timestamp: Long = System.currentTimeMillis()
    ) {
        if (!amount.isFinite() || amount <= 0.0) return
        expenseDao.insert(
            ExpenseEntity(
                amount = amount,
                category = category.label,
                note = note.trim(),
                timestamp = timestamp
            )
        )
    }

    suspend fun updateExpense(
        id: Long,
        amount: Double,
        category: ExpenseCategory,
        note: String,
        timestamp: Long
    ) {
        if (!amount.isFinite() || amount <= 0.0) return
        expenseDao.update(
            ExpenseEntity(
                id = id,
                amount = amount,
                category = category.label,
                note = note.trim(),
                timestamp = timestamp
            )
        )
    }

    suspend fun deleteExpense(id: Long) {
        expenseDao.deleteById(id)
    }

    suspend fun createSavingsBucket(
        name: String,
        targetAmount: Double,
        initialAmount: Double = 0.0,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val trimmed = name.trim()
        if (trimmed.isBlank() || !targetAmount.isFinite() || targetAmount <= 0.0) return
        val safeInitial = initialAmount.takeIf { it.isFinite() && it > 0.0 } ?: 0.0

        database.withTransaction {
            val bucketId = savingsBucketDao.insert(
                SavingsBucketEntity(
                    name = trimmed,
                    currentAmount = safeInitial,
                    targetAmount = targetAmount,
                    createdAt = nowMillis
                )
            )
            if (safeInitial > 0.0) {
                savingsTransactionDao.insert(
                    SavingsTransactionEntity(
                        bucketId = bucketId,
                        deltaAmount = safeInitial,
                        timestamp = nowMillis
                    )
                )
            }
        }
    }

    suspend fun adjustSavingsBucket(
        bucketId: Long,
        deltaAmount: Double,
        timestamp: Long = System.currentTimeMillis()
    ) {
        if (!deltaAmount.isFinite() || deltaAmount == 0.0) return
        database.withTransaction {
            val bucket = savingsBucketDao.getById(bucketId) ?: return@withTransaction
            val newAmount = (bucket.currentAmount + deltaAmount).coerceAtLeast(0.0)
            val actualDelta = newAmount - bucket.currentAmount
            if (actualDelta == 0.0) return@withTransaction

            savingsBucketDao.update(bucket.copy(currentAmount = newAmount))
            savingsTransactionDao.insert(
                SavingsTransactionEntity(
                    bucketId = bucketId,
                    deltaAmount = actualDelta,
                    timestamp = timestamp
                )
            )
        }
    }

    suspend fun updateSavingsBucket(
        bucketId: Long,
        name: String,
        targetAmount: Double
    ) {
        val trimmed = name.trim()
        if (trimmed.isBlank() || !targetAmount.isFinite() || targetAmount <= 0.0) return
        database.withTransaction {
            val bucket = savingsBucketDao.getById(bucketId) ?: return@withTransaction
            savingsBucketDao.update(bucket.copy(name = trimmed, targetAmount = targetAmount))
        }
    }

    suspend fun deleteSavingsBucket(bucketId: Long) {
        savingsBucketDao.deleteById(bucketId)
    }

    suspend fun exportRecords(
        contentResolver: ContentResolver,
        uri: Uri,
        format: ExportFormat
    ): Int = withContext(Dispatchers.IO) {
        val backup = RecordsBackup(
            expenses = expenseDao.getAll(),
            savingsBuckets = savingsBucketDao.getAll(),
            savingsTransactions = savingsTransactionDao.getAll()
        )
        val serialized = when (format) {
            ExportFormat.CSV -> RecordsSerializer.toCsv(backup)
            ExportFormat.JSON -> RecordsSerializer.toJson(backup)
        }
        contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(serialized.toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open output stream")

        backup.totalRecords
    }

    suspend fun importRecords(
        contentResolver: ContentResolver,
        uri: Uri
    ): ImportResult = withContext(Dispatchers.IO) {
        val fileName = resolveDisplayName(contentResolver, uri)
        val content = contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Unable to open input stream")

        val parsed = RecordsSerializer.parse(content, fileName)
        if (parsed.totalRecords == 0) {
            return@withContext ImportResult(0, 0, 0)
        }

        var importedTxCount = 0
        database.withTransaction {
            if (parsed.expenses.isNotEmpty()) {
                expenseDao.insertAll(parsed.expenses.map { it.copy(id = 0L) })
            }

            val bucketIdMap = mutableMapOf<Long, Long>()
            for (bucket in parsed.savingsBuckets) {
                val newId = savingsBucketDao.insert(bucket.copy(id = 0L))
                if (bucket.id != 0L) {
                    bucketIdMap[bucket.id] = newId
                }
            }

            val mappedTransactions = parsed.savingsTransactions.mapNotNull { tx ->
                val targetBucketId = bucketIdMap[tx.bucketId] ?: return@mapNotNull null
                tx.copy(id = 0L, bucketId = targetBucketId)
            }
            if (mappedTransactions.isNotEmpty()) {
                savingsTransactionDao.insertAll(mappedTransactions)
                importedTxCount = mappedTransactions.size
            }
        }

        ImportResult(
            expensesCount = parsed.expenses.size,
            bucketsCount = parsed.savingsBuckets.size,
            transactionsCount = importedTxCount
        )
    }

    private fun resolveDisplayName(contentResolver: ContentResolver, uri: Uri): String? {
        return runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull() ?: uri.lastPathSegment
    }
}
