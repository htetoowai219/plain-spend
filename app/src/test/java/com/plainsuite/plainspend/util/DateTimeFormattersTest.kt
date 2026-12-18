package com.plainsuite.plainspend.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class DateTimeFormattersTest {

    @Test
    fun formatDateGroupHeader_handlesTodayYesterdayAndOlder() {
        val today = LocalDate.of(2026, 12, 18)
        assertEquals("Today", DateTimeFormatters.formatDateGroupHeader(today, today))
        assertEquals("Yesterday", DateTimeFormatters.formatDateGroupHeader(today.minusDays(1), today))
        assertEquals("Dec 10, 2026", DateTimeFormatters.formatDateGroupHeader(LocalDate.of(2026, 12, 10), today))
    }

    @Test
    fun monthRangeMillis_coversExactCalendarMonth() {
        val month = YearMonth.of(2026, 12)
        val (start, end) = DateTimeFormatters.monthRangeMillis(month, ZoneOffset.UTC)
        assertEquals(1796083200000L, start) // 2026-12-01T00:00:00Z
        assertEquals(1798761600000L, end)   // 2027-01-01T00:00:00Z
    }

    @Test
    fun formatDatePickerPill_showsTodayOrFormattedDate() {
        val today = LocalDate.of(2026, 12, 18)
        assertEquals("Today", DateTimeFormatters.formatDatePickerPill(today, today))
        assertEquals("Dec 16, 2026", DateTimeFormatters.formatDatePickerPill(LocalDate.of(2026, 12, 16), today))
    }

    @Test
    fun utcMidnightRoundTrip_andBuildExpenseTimestamp_preserveChosenDate() {
        val chosen = LocalDate.of(2026, 12, 16)
        val utcMillis = DateTimeFormatters.localDateToUtcMidnightMillis(chosen)
        assertEquals(chosen, DateTimeFormatters.utcMidnightMillisToLocalDate(utcMillis))

        val nowMillis = LocalDate.of(2026, 12, 18).atTime(14, 30).toInstant(ZoneOffset.UTC).toEpochMilli()
        val built = DateTimeFormatters.buildExpenseTimestamp(
            selectedDate = chosen,
            existingTimestamp = null,
            nowMillis = nowMillis,
            zoneId = ZoneOffset.UTC
        )
        assertEquals(chosen, DateTimeFormatters.toLocalDate(built, ZoneOffset.UTC))
    }
}
