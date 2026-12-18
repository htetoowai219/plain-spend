package com.plainsuite.plainspend.data.scanner

import com.plainsuite.plainspend.data.model.ExpenseCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    @Test
    fun fallbackModelSelection_prioritizesFlashModelsAndDetectsDeprecation() {
        assertTrue(
            GeminiReceiptScanner.isModelUnavailableError(
                404,
                "This model models/gemini-2.5-flash is no longer available to new users."
            )
        )
        val picked = GeminiReceiptScanner.pickBestFallbackModel(
            availableModels = listOf(
                "gemini-omni-flash-preview",
                "gemini-flash-latest",
                "gemini-3.8-flash",
                "gemini-3.7-flash"
            ),
            excludedModel = "gemini-2.5-flash"
        )
        assertEquals("gemini-3.8-flash", picked)
    }
}
