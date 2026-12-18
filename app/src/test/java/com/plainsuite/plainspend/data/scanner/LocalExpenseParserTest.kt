package com.plainsuite.plainspend.data.scanner

import com.plainsuite.plainspend.data.preferences.PreferencesRepository
import com.plainsuite.plainspend.data.preferences.SmartEntryMode
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class LocalExpenseParserTest {

    private val defaultCategories = listOf("Food", "Transport", "Coffee", "Bills", "Groceries", "Misc", "Gym")
    private val today = LocalDate.of(2026, 12, 18)

    @Test
    fun parseReceipt_prioritizesTotalOverSubtotalAndExtractsMerchantAndDate() {
        val raw = """
            CAFE MATCHA
            Yangon, Myanmar
            Date: 2026-12-16
            Iced Latte x1       4,500
            SUBTOTAL            4,500
            Tax                   225
            GRAND TOTAL         4,725
            Thank you!
        """.trimIndent()

        val parsed = LocalExpenseParser.parseReceipt(raw, defaultCategories, today)
        assertEquals(4725.0, parsed.amount, 0.001)
        assertEquals("Coffee", parsed.category)
        assertEquals(LocalDate.of(2026, 12, 16), parsed.date)
        assertEquals("CAFE MATCHA", parsed.note)
    }

    @Test
    fun parseReceipt_fallsBackToLargestPlausibleNumberAndDmyDate() {
        val raw = """
            City Mart Supermarket
            15/12/2026
            Vegetables        3,200.50
            Bread             2,100.00
            Tel 09123456789
        """.trimIndent()

        val parsed = LocalExpenseParser.parseReceipt(raw, defaultCategories, today)
        assertEquals(3200.50, parsed.amount, 0.001)
        assertEquals("Groceries", parsed.category)
        assertEquals(LocalDate.of(2026, 12, 15), parsed.date)
        assertEquals("City Mart Supermarket", parsed.note)
    }

    @Test
    fun parseVoice_extractsAmountCategoryRelativeDateAndStripsPhrase() {
        val parsed = LocalExpenseParser.parseVoice(
            transcript = "4,500 iced latte yesterday",
            availableCategories = defaultCategories,
            today = today
        )
        assertEquals(4500.0, parsed.amount, 0.001)
        assertEquals("Coffee", parsed.category)
        assertEquals(LocalDate.of(2026, 12, 17), parsed.date)
        assertEquals("iced latte", parsed.note)
    }

    @Test
    fun parseVoice_matchesCustomCategoryAndDefaultsToToday() {
        val parsed = LocalExpenseParser.parseVoice(
            transcript = "15000 gym membership",
            availableCategories = defaultCategories,
            today = today
        )
        assertEquals(15000.0, parsed.amount, 0.001)
        assertEquals("Gym", parsed.category)
        assertEquals(today, parsed.date)
        assertEquals("gym membership", parsed.note)
    }

    @Test
    fun resolveEffectiveSmartEntryMode_preservesGeminiOnUpgradeIfKeyExists() {
        assertEquals(
            SmartEntryMode.GEMINI,
            PreferencesRepository.resolveEffectiveSmartEntryMode(storedMode = null, hasSavedApiKey = true)
        )
        assertEquals(
            SmartEntryMode.OFF,
            PreferencesRepository.resolveEffectiveSmartEntryMode(storedMode = null, hasSavedApiKey = false)
        )
        assertEquals(
            SmartEntryMode.ON_DEVICE,
            PreferencesRepository.resolveEffectiveSmartEntryMode(
                storedMode = SmartEntryMode.ON_DEVICE,
                hasSavedApiKey = true
            )
        )
    }
}
