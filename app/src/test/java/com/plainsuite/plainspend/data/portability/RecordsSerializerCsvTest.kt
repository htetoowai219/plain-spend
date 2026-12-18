package com.plainsuite.plainspend.data.portability

import com.plainsuite.plainspend.data.local.entity.ExpenseEntity
import com.plainsuite.plainspend.data.local.entity.SavingsBucketEntity
import com.plainsuite.plainspend.data.local.entity.SavingsTransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class RecordsSerializerCsvTest {

    @Test
    fun csvRoundTrip_preservesExpensesBucketsAndTransactions() {
        val backup = RecordsBackup(
            expenses = listOf(
                ExpenseEntity(
                    id = 1L,
                    amount = 4500.0,
                    category = "Coffee",
                    note = "Oat cortado, extra shot",
                    timestamp = 1797571200000L
                )
            ),
            savingsBuckets = listOf(
                SavingsBucketEntity(
                    id = 10L,
                    name = "Emergency \"Fund\"",
                    currentAmount = 650000.0,
                    targetAmount = 1000000.0,
                    createdAt = 1796083200000L
                )
            ),
            savingsTransactions = listOf(
                SavingsTransactionEntity(
                    id = 5L,
                    bucketId = 10L,
                    deltaAmount = 120000.0,
                    timestamp = 1797000000000L
                )
            )
        )

        val csv = RecordsSerializer.toCsv(backup)
        val parsed = RecordsSerializer.parse(csv, "plain-spend-records.csv")

        assertEquals(1, parsed.expenses.size)
        assertEquals(4500.0, parsed.expenses.first().amount, 0.001)
        assertEquals("Coffee", parsed.expenses.first().category)
        assertEquals("Oat cortado, extra shot", parsed.expenses.first().note)

        assertEquals(1, parsed.savingsBuckets.size)
        assertEquals("Emergency \"Fund\"", parsed.savingsBuckets.first().name)
        assertEquals(650000.0, parsed.savingsBuckets.first().currentAmount, 0.001)
        assertEquals(1000000.0, parsed.savingsBuckets.first().targetAmount, 0.001)

        assertEquals(1, parsed.savingsTransactions.size)
        assertEquals(10L, parsed.savingsTransactions.first().bucketId)
        assertEquals(120000.0, parsed.savingsTransactions.first().deltaAmount, 0.001)
    }

    @Test
    fun parseSimpleExpenseCsv_importsRows() {
        val csv = """
            amount,category,note,timestamp
            14000,Food,Ramen lunch,1797571200000
            26500,Groceries,"Market greens, tofu",1797484800000
        """.trimIndent()

        val parsed = RecordsSerializer.parse(csv, "expenses.csv")
        assertEquals(2, parsed.expenses.size)
        assertEquals("Food", parsed.expenses[0].category)
        assertEquals("Market greens, tofu", parsed.expenses[1].note)
    }

    @Test
    fun csvRoundTrip_preservesCustomCategoryNames() {
        val backup = RecordsBackup(
            expenses = listOf(
                ExpenseEntity(
                    id = 2L,
                    amount = 18000.0,
                    category = "Books",
                    note = "Design handbook",
                    timestamp = 1797571200000L
                )
            ),
            savingsBuckets = emptyList(),
            savingsTransactions = emptyList()
        )
        val csv = RecordsSerializer.toCsv(backup)
        val parsed = RecordsSerializer.parse(csv, "plain-spend-records.csv")
        assertEquals(1, parsed.expenses.size)
        assertEquals("Books", parsed.expenses.first().category)
    }
}
