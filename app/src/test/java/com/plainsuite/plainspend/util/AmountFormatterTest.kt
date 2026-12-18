package com.plainsuite.plainspend.util

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountFormatterTest {

    @Test
    fun formatNumber_omitsTrailingZeroDecimals() {
        assertEquals("245,000", AmountFormatter.formatNumber(245000.0))
        assertEquals("1,180,000", AmountFormatter.formatNumber(1180000.0))
        assertEquals("0", AmountFormatter.formatNumber(0.0))
    }

    @Test
    fun formatNumber_keepsSignificantDecimals() {
        assertEquals("12.50", AmountFormatter.formatNumber(12.5))
        assertEquals("1,234.75", AmountFormatter.formatNumber(1234.75))
    }

    @Test
    fun formatWithCurrency_appendsUnit() {
        assertEquals("4,500 MMK", AmountFormatter.formatWithCurrency(4500.0, "MMK"))
        assertEquals("12.50 USD", AmountFormatter.formatWithCurrency(12.5, "USD"))
    }

    @Test
    fun appendKeypadKey_handlesDigitsDecimalsAndBackspace() {
        var input = "0"
        input = AmountFormatter.appendKeypadKey(input, "1")
        input = AmountFormatter.appendKeypadKey(input, "2")
        input = AmountFormatter.appendKeypadKey(input, ".")
        input = AmountFormatter.appendKeypadKey(input, "5")
        input = AmountFormatter.appendKeypadKey(input, ".")
        input = AmountFormatter.appendKeypadKey(input, "9")
        input = AmountFormatter.appendKeypadKey(input, "9") // blocked > 2 decimals
        assertEquals("12.59", input)
        assertEquals("12.59", AmountFormatter.formatRawKeypadInput(input))

        input = AmountFormatter.appendKeypadKey(input, "BACKSPACE")
        assertEquals("12.5", input)
    }

    @Test
    fun formatRawKeypadInput_preservesTrailingDecimalWhileTyping() {
        assertEquals("1,250.", AmountFormatter.formatRawKeypadInput("1250."))
        assertEquals("1,250.0", AmountFormatter.formatRawKeypadInput("1250.0"))
    }
}
