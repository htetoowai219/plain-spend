package com.plainsuite.plainspend.data.scanner

import android.net.Uri
import java.time.LocalDate

data class ExtractedExpense(
    val amount: Double,
    val category: String,
    val date: LocalDate?,
    val note: String
)

interface ExpenseExtractor {
    suspend fun extractFromReceipt(
        imageUri: Uri,
        availableCategories: List<String>
    ): ExtractedExpense
}
