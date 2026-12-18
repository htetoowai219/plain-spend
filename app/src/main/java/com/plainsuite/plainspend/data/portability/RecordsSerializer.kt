package com.plainsuite.plainspend.data.portability

import com.plainsuite.plainspend.data.local.entity.ExpenseEntity
import com.plainsuite.plainspend.data.local.entity.SavingsBucketEntity
import com.plainsuite.plainspend.data.local.entity.SavingsTransactionEntity
import com.plainsuite.plainspend.data.model.ExpenseCategory
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

enum class ExportFormat(val extension: String, val mimeType: String) {
    CSV("csv", "text/csv"),
    JSON("json", "application/json")
}

data class RecordsBackup(
    val expenses: List<ExpenseEntity>,
    val savingsBuckets: List<SavingsBucketEntity>,
    val savingsTransactions: List<SavingsTransactionEntity>
) {
    val totalRecords: Int
        get() = expenses.size + savingsBuckets.size + savingsTransactions.size
}

object RecordsSerializer {

    private const val CSV_HEADER =
        "record_type,id,timestamp,amount,category,note,bucket_id,bucket_name,target_amount"

    fun toJson(backup: RecordsBackup, exportedAt: Long = System.currentTimeMillis()): String {
        val root = JSONObject().apply {
            put("app", "Plain Spend")
            put("version", 1)
            put("exportedAt", exportedAt)
            put("expenses", JSONArray().apply {
                backup.expenses.forEach { expense ->
                    put(JSONObject().apply {
                        put("id", expense.id)
                        put("amount", expense.amount)
                        put("category", expense.category)
                        put("note", expense.note)
                        put("timestamp", expense.timestamp)
                    })
                }
            })
            put("savingsBuckets", JSONArray().apply {
                backup.savingsBuckets.forEach { bucket ->
                    put(JSONObject().apply {
                        put("id", bucket.id)
                        put("name", bucket.name)
                        put("currentAmount", bucket.currentAmount)
                        put("targetAmount", bucket.targetAmount)
                        put("createdAt", bucket.createdAt)
                    })
                }
            })
            put("savingsTransactions", JSONArray().apply {
                backup.savingsTransactions.forEach { tx ->
                    put(JSONObject().apply {
                        put("id", tx.id)
                        put("bucketId", tx.bucketId)
                        put("deltaAmount", tx.deltaAmount)
                        put("timestamp", tx.timestamp)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun toCsv(backup: RecordsBackup): String {
        val sb = StringBuilder()
        sb.appendLine(CSV_HEADER)
        backup.expenses.forEach { e ->
            sb.appendLine(
                listOf(
                    "expense",
                    e.id.toString(),
                    e.timestamp.toString(),
                    e.amount.toString(),
                    escapeCsv(e.category),
                    escapeCsv(e.note),
                    "",
                    "",
                    ""
                ).joinToString(",")
            )
        }
        backup.savingsBuckets.forEach { b ->
            sb.appendLine(
                listOf(
                    "savings_bucket",
                    b.id.toString(),
                    b.createdAt.toString(),
                    b.currentAmount.toString(),
                    "",
                    "",
                    b.id.toString(),
                    escapeCsv(b.name),
                    b.targetAmount.toString()
                ).joinToString(",")
            )
        }
        backup.savingsTransactions.forEach { tx ->
            sb.appendLine(
                listOf(
                    "savings_transaction",
                    tx.id.toString(),
                    tx.timestamp.toString(),
                    tx.deltaAmount.toString(),
                    "",
                    "",
                    tx.bucketId.toString(),
                    "",
                    ""
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun parse(rawContent: String, fileNameHint: String? = null): RecordsBackup {
        val trimmed = rawContent.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) return RecordsBackup(emptyList(), emptyList(), emptyList())

        val looksLikeJson = trimmed.startsWith("{") ||
            trimmed.startsWith("[") ||
            fileNameHint?.endsWith(".json", ignoreCase = true) == true

        return if (looksLikeJson) {
            parseJson(trimmed)
        } else {
            parseCsv(trimmed)
        }
    }

    private fun parseJson(content: String): RecordsBackup {
        if (content.startsWith("[")) {
            val array = JSONArray(content)
            val expenses = parseExpenseArray(array)
            return RecordsBackup(expenses, emptyList(), emptyList())
        }

        val root = JSONObject(content)
        val expenses = parseExpenseArray(root.optJSONArray("expenses") ?: JSONArray())

        val bucketsArray = root.optJSONArray("savingsBuckets") ?: JSONArray()
        val buckets = buildList {
            for (i in 0 until bucketsArray.length()) {
                val obj = bucketsArray.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isBlank()) continue
                add(
                    SavingsBucketEntity(
                        id = obj.optLong("id", 0L),
                        name = name,
                        currentAmount = obj.optDouble("currentAmount", 0.0).coerceAtLeast(0.0),
                        targetAmount = obj.optDouble("targetAmount", 0.0).coerceAtLeast(0.0),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val txArray = root.optJSONArray("savingsTransactions") ?: JSONArray()
        val transactions = buildList {
            for (i in 0 until txArray.length()) {
                val obj = txArray.optJSONObject(i) ?: continue
                val bucketId = obj.optLong("bucketId", 0L)
                val delta = obj.optDouble("deltaAmount", 0.0)
                if (bucketId == 0L || delta == 0.0) continue
                add(
                    SavingsTransactionEntity(
                        id = obj.optLong("id", 0L),
                        bucketId = bucketId,
                        deltaAmount = delta,
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        }

        return RecordsBackup(expenses, buckets, transactions)
    }

    private fun parseExpenseArray(array: JSONArray): List<ExpenseEntity> = buildList {
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val amount = obj.optDouble("amount", Double.NaN)
            if (!amount.isFinite() || amount <= 0.0) continue
            add(
                ExpenseEntity(
                    id = obj.optLong("id", 0L),
                    amount = amount,
                    category = ExpenseCategory.fromLabel(obj.optString("category", "Misc")).label,
                    note = obj.optString("note", "").trim(),
                    timestamp = parseTimestamp(obj.opt("timestamp")?.toString())
                )
            )
        }
    }

    private fun parseCsv(content: String): RecordsBackup {
        val rows = parseCsvRows(content).filter { row -> row.any { it.isNotBlank() } }
        if (rows.isEmpty()) return RecordsBackup(emptyList(), emptyList(), emptyList())

        val firstRowLower = rows.first().map { it.trim().lowercase() }
        val hasHeader = firstRowLower.contains("amount") || firstRowLower.contains("record_type")
        val header = if (hasHeader) firstRowLower else null
        val dataRows = if (hasHeader) rows.drop(1) else rows

        if (header != null && header.contains("record_type")) {
            return parseTypedCsvRows(header, dataRows)
        }

        val expenses = dataRows.mapNotNull { row ->
            parseSimpleExpenseRow(header, row)
        }
        return RecordsBackup(expenses, emptyList(), emptyList())
    }

    private fun parseTypedCsvRows(
        header: List<String>,
        rows: List<List<String>>
    ): RecordsBackup {
        val index = header.withIndex().associate { it.value to it.index }
        fun List<String>.col(name: String): String =
            index[name]?.let { getOrNull(it)?.trim() }.orEmpty()

        val expenses = mutableListOf<ExpenseEntity>()
        val buckets = mutableListOf<SavingsBucketEntity>()
        val transactions = mutableListOf<SavingsTransactionEntity>()

        for (row in rows) {
            when (row.col("record_type").lowercase()) {
                "expense" -> {
                    val amount = row.col("amount").toDoubleOrNull() ?: continue
                    if (amount <= 0.0) continue
                    expenses += ExpenseEntity(
                        id = row.col("id").toLongOrNull() ?: 0L,
                        amount = amount,
                        category = ExpenseCategory.fromLabel(row.col("category")).label,
                        note = row.col("note"),
                        timestamp = parseTimestamp(row.col("timestamp"))
                    )
                }
                "savings_bucket" -> {
                    val name = row.col("bucket_name")
                    if (name.isBlank()) continue
                    buckets += SavingsBucketEntity(
                        id = row.col("bucket_id").toLongOrNull() ?: row.col("id").toLongOrNull() ?: 0L,
                        name = name,
                        currentAmount = (row.col("amount").toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                        targetAmount = (row.col("target_amount").toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                        createdAt = parseTimestamp(row.col("timestamp"))
                    )
                }
                "savings_transaction" -> {
                    val bucketId = row.col("bucket_id").toLongOrNull() ?: continue
                    val delta = row.col("amount").toDoubleOrNull() ?: continue
                    if (delta == 0.0) continue
                    transactions += SavingsTransactionEntity(
                        id = row.col("id").toLongOrNull() ?: 0L,
                        bucketId = bucketId,
                        deltaAmount = delta,
                        timestamp = parseTimestamp(row.col("timestamp"))
                    )
                }
            }
        }
        return RecordsBackup(expenses, buckets, transactions)
    }

    private fun parseSimpleExpenseRow(header: List<String>?, row: List<String>): ExpenseEntity? {
        if (header != null) {
            val index = header.withIndex().associate { it.value to it.index }
            val amountStr = (index["amount"]?.let { row.getOrNull(it) } ?: "").trim()
            val amount = amountStr.toDoubleOrNull() ?: return null
            if (amount <= 0.0) return null
            val category = (index["category"]?.let { row.getOrNull(it) } ?: "Misc").trim()
            val note = (index["note"]?.let { row.getOrNull(it) } ?: "").trim()
            val tsRaw = (index["timestamp"] ?: index["date"])?.let { row.getOrNull(it) }?.trim()
            return ExpenseEntity(
                amount = amount,
                category = ExpenseCategory.fromLabel(category).label,
                note = note,
                timestamp = parseTimestamp(tsRaw)
            )
        }

        // Positional fallback: amount, category, note[, timestamp] or timestamp, amount, category, note
        val firstAsDouble = row.getOrNull(0)?.trim()?.toDoubleOrNull()
        val secondAsDouble = row.getOrNull(1)?.trim()?.toDoubleOrNull()
        return when {
            firstAsDouble != null && firstAsDouble > 0.0 && row.size >= 2 -> {
                ExpenseEntity(
                    amount = firstAsDouble,
                    category = ExpenseCategory.fromLabel(row.getOrNull(1).orEmpty()).label,
                    note = row.getOrNull(2)?.trim().orEmpty(),
                    timestamp = parseTimestamp(row.getOrNull(3)?.trim())
                )
            }
            secondAsDouble != null && secondAsDouble > 0.0 -> {
                ExpenseEntity(
                    amount = secondAsDouble,
                    category = ExpenseCategory.fromLabel(row.getOrNull(2).orEmpty()).label,
                    note = row.getOrNull(3)?.trim().orEmpty(),
                    timestamp = parseTimestamp(row.getOrNull(0)?.trim())
                )
            }
            else -> null
        }
    }

    private fun parseTimestamp(raw: String?): Long {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return System.currentTimeMillis()
        text.toLongOrNull()?.let { return it }
        return runCatching { Instant.parse(text).toEpochMilli() }
            .getOrElse { System.currentTimeMillis() }
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        if (!needsQuotes) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun parseCsvRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < input.length) {
            val ch = input[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < input.length && input[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentField.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                    }
                    '\r' -> {
                        if (i + 1 < input.length && input[i + 1] == '\n') i++
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> currentField.append(ch)
                }
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }
}
