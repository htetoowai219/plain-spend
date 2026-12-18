package com.plainsuite.plainspend.util

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeFormatters {

    private val fullMonthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val shortMonthYearFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
    private val dateHeaderFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    fun formatFullMonthYear(yearMonth: YearMonth): String =
        yearMonth.format(fullMonthYearFormatter)

    fun formatShortMonthYear(yearMonth: YearMonth): String =
        yearMonth.format(shortMonthYearFormatter)

    fun formatDateGroupHeader(
        date: LocalDate,
        today: LocalDate = LocalDate.now()
    ): String = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(dateHeaderFormatter)
    }

    fun formatDatePickerPill(
        date: LocalDate,
        today: LocalDate = LocalDate.now()
    ): String = if (date == today) {
        "Today"
    } else {
        date.format(dateHeaderFormatter)
    }

    fun formatTime(timestampMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(timestampMillis).atZone(zoneId).format(timeFormatter)

    fun toLocalDate(timestampMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalDate()

    fun localDateToUtcMidnightMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun utcMidnightMillisToLocalDate(utcMillis: Long): LocalDate =
        Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()

    fun buildExpenseTimestamp(
        selectedDate: LocalDate,
        existingTimestamp: Long? = null,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        if (existingTimestamp != null && toLocalDate(existingTimestamp, zoneId) == selectedDate) {
            return existingTimestamp
        }
        val today = toLocalDate(nowMillis, zoneId)
        if (existingTimestamp == null && selectedDate == today) {
            return nowMillis
        }
        val referenceInstant = Instant.ofEpochMilli(existingTimestamp ?: nowMillis)
        val localTime = referenceInstant.atZone(zoneId).toLocalTime()
        return selectedDate.atTime(localTime).atZone(zoneId).toInstant().toEpochMilli()
    }

    fun monthRangeMillis(
        yearMonth: YearMonth,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Long, Long> {
        val start = yearMonth.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return start to end
    }
}
