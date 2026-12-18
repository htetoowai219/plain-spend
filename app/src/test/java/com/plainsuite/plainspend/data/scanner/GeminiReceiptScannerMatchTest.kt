package com.plainsuite.plainspend.data.scanner

import com.plainsuite.plainspend.data.model.ExpenseCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class GeminiReceiptScannerMatchTest {

    @Test
    fun matchCategory_matchesCaseInsensitivelyAndFallsBackToMisc() {
        val categories = listOf("Food", "Transport", "Coffee", "Bills", "Groceries", "Misc", "Health")
        assertEquals("Coffee", GeminiReceiptScanner.matchCategory("coffee", categories))
        assertEquals("Health", GeminiReceiptScanner.matchCategory("HEALTH", categories))
        assertEquals("Misc", GeminiReceiptScanner.matchCategory("Electronics", categories))
        assertEquals("Misc", GeminiReceiptScanner.matchCategory("", categories))
    }

    @Test
    fun sanitizeLabel_normalizesDefaultsAndPreservesCustomNames() {
        assertEquals("Food", ExpenseCategory.sanitizeLabel("  food "))
        assertEquals("Books & Media", ExpenseCategory.sanitizeLabel("  Books   &  Media "))
        assertEquals("Misc", ExpenseCategory.sanitizeLabel("   "))
    }

    @Test
    fun formatElapsed_formatsMinutesAndSeconds() {
        assertEquals("00:00", VoiceAudioRecorder.formatElapsed(0))
        assertEquals("00:03", VoiceAudioRecorder.formatElapsed(3))
        assertEquals("00:30", VoiceAudioRecorder.formatElapsed(30))
        assertEquals("00:00", VoiceAudioRecorder.formatElapsed(-1))
    }
}
