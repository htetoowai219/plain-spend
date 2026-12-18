package com.plainsuite.plainspend.data.scanner

import android.content.ContentResolver
import android.net.Uri
import java.time.LocalDate

class GeminiExpenseExtractor(
    private val contentResolver: ContentResolver,
    private val scanner: GeminiReceiptScanner,
    private val apiKeyProvider: () -> String,
    private val modelProvider: () -> String,
    private val currencyUnitProvider: () -> String,
    private val onModelResolved: suspend (String) -> Unit
) : ExpenseExtractor {

    override suspend fun extractFromReceipt(
        imageUri: Uri,
        availableCategories: List<String>
    ): ExtractedExpense {
        return scanner.scanReceipt(
            contentResolver = contentResolver,
            imageUri = imageUri,
            apiKey = apiKeyProvider(),
            model = modelProvider(),
            availableCategories = availableCategories,
            onModelResolved = onModelResolved
        )
    }

    suspend fun extractFromVoiceAudio(
        base64Mp4: String,
        availableCategories: List<String>,
        today: LocalDate = LocalDate.now()
    ): ExtractedExpense {
        return scanner.extractFromVoice(
            base64Mp4 = base64Mp4,
            apiKey = apiKeyProvider(),
            model = modelProvider(),
            currencyUnit = currencyUnitProvider(),
            availableCategories = availableCategories,
            today = today,
            onModelResolved = onModelResolved
        )
    }
}
