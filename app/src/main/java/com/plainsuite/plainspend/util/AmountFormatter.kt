package com.plainsuite.plainspend.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object AmountFormatter {

    private val usSymbols = DecimalFormatSymbols(Locale.US)
    private val intFormat = DecimalFormat("#,##0", usSymbols)
    private val decimalFormat = DecimalFormat("#,##0.00", usSymbols)

    fun formatNumber(amount: Double): String {
        val safe = if (amount.isFinite()) amount else 0.0
        val rounded = safe.roundToLong().toDouble()
        return if (abs(safe - rounded) < 0.005) {
            intFormat.format(rounded.toLong())
        } else {
            decimalFormat.format(safe)
        }
    }

    fun formatWithCurrency(amount: Double, currencyUnit: String): String {
        val unit = currencyUnit.trim().ifBlank { "MMK" }
        return "${formatNumber(amount)} $unit"
    }

    fun formatRawKeypadInput(raw: String): String {
        if (raw.isBlank()) return "0"
        val dotIndex = raw.indexOf('.')
        val integerPart = if (dotIndex >= 0) raw.substring(0, dotIndex) else raw
        val decimalPart = if (dotIndex >= 0) raw.substring(dotIndex) else ""
        val parsedInt = integerPart.toLongOrNull() ?: 0L
        return intFormat.format(parsedInt) + decimalPart
    }

    fun appendKeypadKey(current: String, key: String, maxIntegerDigits: Int = 10): String {
        return when (key) {
            "BACKSPACE" -> {
                if (current.length <= 1) "0" else current.dropLast(1)
            }
            "." -> {
                if (current.contains('.')) current else "$current."
            }
            in "0".."9" -> {
                val dotIndex = current.indexOf('.')
                if (dotIndex >= 0) {
                    val decimals = current.substring(dotIndex + 1)
                    if (decimals.length >= 2) current else current + key
                } else {
                    if (current == "0") {
                        key
                    } else if (current.length >= maxIntegerDigits) {
                        current
                    } else {
                        current + key
                    }
                }
            }
            else -> current
        }
    }

    fun toEditableRaw(amount: Double): String {
        if (amount <= 0.0 || !amount.isFinite()) return "0"
        val rounded = amount.roundToLong().toDouble()
        return if (abs(amount - rounded) < 0.005) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", amount).trimEnd('0').trimEnd('.')
        }
    }
}
