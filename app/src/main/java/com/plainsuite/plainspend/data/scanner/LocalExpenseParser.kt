package com.plainsuite.plainspend.data.scanner

import com.plainsuite.plainspend.data.model.ExpenseCategory
import java.time.LocalDate

object LocalExpenseParser {

    private val NUMBER_REGEX = Regex("""(?:\d{1,3}(?:,\d{3})+|\d+)(?:\.\d{1,2})?""")
    private val ISO_DATE_REGEX = Regex("""\b(\d{4})[-/](\d{1,2})[-/](\d{1,2})\b""")
    private val DMY_DATE_REGEX = Regex("""\b(\d{1,2})[-/](\d{1,2})[-/](\d{4})\b""")
    private val RELATIVE_DATE_REGEX = Regex("""\b(yesterday|today)\b""", RegexOption.IGNORE_CASE)

    private val TOTAL_KEYWORDS = listOf("TOTAL", "NET", "AMOUNT", "GRAND")
    private val HEADER_NOISE_KEYWORDS = listOf(
        "RECEIPT",
        "INVOICE",
        "TAX ID",
        "TEL:",
        "PHONE",
        "WWW.",
        "HTTP",
        "DATE",
        "CASHIER",
        "THANK YOU"
    )

    private val CATEGORY_KEYWORDS: Map<String, List<String>> = mapOf(
        "Coffee" to listOf("coffee", "cafe", "espresso", "latte", "americano", "cappuccino", "matcha", "mocha", "boba", "tea"),
        "Transport" to listOf("taxi", "grab", "uber", "bus", "train", "metro", "fuel", "gas", "petrol", "parking", "toll", "ride", "flight", "ticket"),
        "Bills" to listOf("electric", "electricity", "water", "internet", "wifi", "phone", "mobile", "topup", "top-up", "utility", "bill", "rent"),
        "Groceries" to listOf("grocery", "groceries", "supermarket", "market", "mart", "produce", "vegetable", "fruit", "milk", "bread", "eggs"),
        "Food" to listOf("restaurant", "lunch", "dinner", "breakfast", "meal", "food", "noodle", "rice", "burger", "pizza", "kitchen", "bakery", "snack", "eat")
    )

    fun parseReceipt(
        rawText: String,
        availableCategories: List<String>,
        today: LocalDate = LocalDate.now()
    ): ExtractedExpense {
        val lines = rawText
            .lineSequence()
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotEmpty() }
            .toList()

        if (lines.isEmpty()) {
            error("No readable text found on receipt.")
        }

        val parsedDate = extractDate(rawText, today) ?: today
        val amount = extractReceiptAmount(lines)
            ?: error("Could not detect receipt total.")
        val category = matchCategory(rawText, availableCategories)
        val note = extractReceiptNote(lines)

        return ExtractedExpense(
            amount = amount,
            category = category,
            date = parsedDate,
            note = note
        )
    }

    fun parseVoice(
        transcript: String,
        availableCategories: List<String>,
        today: LocalDate = LocalDate.now()
    ): ExtractedExpense {
        val cleaned = transcript.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isEmpty()) {
            error("No speech detected.")
        }

        val (date, matchedDateToken) = extractDateWithToken(cleaned, today)
        val withoutDates = if (matchedDateToken != null) {
            cleaned.replace(matchedDateToken, " ")
        } else {
            cleaned
        }

        val firstNumberMatch = NUMBER_REGEX.find(withoutDates)
            ?: error("Could not detect an amount in \"$cleaned\".")
        val amount = firstNumberMatch.value.replace(",", "").toDoubleOrNull()
            ?.takeIf { it.isFinite() && it > 0.0 }
            ?: error("Could not detect a valid amount.")

        val category = matchCategory(cleaned, availableCategories)
        val note = buildVoiceNote(
            transcript = cleaned,
            amountToken = firstNumberMatch.value,
            dateToken = matchedDateToken
        )

        return ExtractedExpense(
            amount = amount,
            category = category,
            date = date ?: today,
            note = note
        )
    }

    private fun extractReceiptAmount(lines: List<String>): Double? {
        val totalLines = lines.filter { line ->
            val upper = line.uppercase()
            TOTAL_KEYWORDS.any { kw -> upper.contains(kw) }
        }
        val preferredTotalLines = totalLines.filterNot { line ->
            val upper = line.uppercase()
            upper.contains("SUBTOTAL") || upper.contains("SUB-TOTAL") || upper.contains("SUB TOTAL")
        }.ifEmpty { totalLines }

        for (line in preferredTotalLines.asReversed()) {
            val candidates = extractPlausibleNumbers(stripDates(line))
            if (candidates.isNotEmpty()) {
                return candidates.last()
            }
        }

        val allNumbers = lines.flatMap { line ->
            extractPlausibleNumbers(stripDates(line))
        }
        return allNumbers.maxOrNull()
    }

    private fun extractPlausibleNumbers(text: String): List<Double> {
        return NUMBER_REGEX.findAll(text).mapNotNull { match ->
            val raw = match.value
            val normalized = raw.replace(",", "")
            // Skip likely phone numbers or long unformatted numeric IDs (e.g. 09123456789)
            if (!raw.contains(',') && !raw.contains('.') && normalized.length >= 9) {
                return@mapNotNull null
            }
            if (!raw.contains('.') && normalized.length > 1 && normalized.startsWith("0")) {
                return@mapNotNull null
            }
            normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 && it <= 1_000_000_000.0 }
        }.toList()
    }

    private fun extractReceiptNote(lines: List<String>): String {
        val header = lines.firstOrNull { line ->
            val upper = line.uppercase()
            val hasLetter = line.any { it.isLetter() }
            val isDateOnly = ISO_DATE_REGEX.matches(line) || DMY_DATE_REGEX.matches(line)
            val isTotalLine = TOTAL_KEYWORDS.any { upper.contains(it) }
            val isNoise = HEADER_NOISE_KEYWORDS.any { upper.contains(it) } || line.contains("@")
            hasLetter && !isDateOnly && !isTotalLine && !isNoise
        }
        return header.orEmpty().trim().take(40)
    }

    private fun buildVoiceNote(
        transcript: String,
        amountToken: String,
        dateToken: String?
    ): String {
        var result = transcript.replaceFirst(amountToken, " ")
        if (dateToken != null) {
            result = result.replace(dateToken, " ", ignoreCase = true)
        }
        result = RELATIVE_DATE_REGEX.replace(result, " ")
        result = result
            .replace(Regex("""\b(yesterday|today)\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('-', ',', '.', ':', ';')
            .trim()
        return result.take(40)
    }

    fun extractDate(text: String, today: LocalDate = LocalDate.now()): LocalDate? =
        extractDateWithToken(text, today).first

    private fun extractDateWithToken(
        text: String,
        today: LocalDate
    ): Pair<LocalDate?, String?> {
        ISO_DATE_REGEX.find(text)?.let { match ->
            val year = match.groupValues[1].toIntOrNull()
            val month = match.groupValues[2].toIntOrNull()
            val day = match.groupValues[3].toIntOrNull()
            if (year != null && month != null && day != null) {
                val parsed = runCatching { LocalDate.of(year, month, day) }.getOrNull()
                if (parsed != null && !parsed.isAfter(today)) {
                    return parsed to match.value
                }
            }
        }

        DMY_DATE_REGEX.find(text)?.let { match ->
            val first = match.groupValues[1].toIntOrNull()
            val second = match.groupValues[2].toIntOrNull()
            val year = match.groupValues[3].toIntOrNull()
            if (first != null && second != null && year != null) {
                val dmy = runCatching { LocalDate.of(year, second, first) }.getOrNull()
                val mdy = if (dmy == null) runCatching { LocalDate.of(year, first, second) }.getOrNull() else null
                val parsed = dmy ?: mdy
                if (parsed != null && !parsed.isAfter(today)) {
                    return parsed to match.value
                }
            }
        }

        RELATIVE_DATE_REGEX.find(text)?.let { match ->
            val word = match.value.lowercase()
            val parsed = if (word == "yesterday") today.minusDays(1) else today
            return parsed to match.value
        }

        return null to null
    }

    private fun stripDates(text: String): String {
        var stripped = ISO_DATE_REGEX.replace(text, " ")
        stripped = DMY_DATE_REGEX.replace(stripped, " ")
        return stripped
    }

    fun matchCategory(text: String, availableCategories: List<String>): String {
        val choices = availableCategories.ifEmpty { ExpenseCategory.entries.map { it.label } }
        val normalizedText = text.lowercase()

        // 1. Direct match against any user category name (longer names checked first)
        choices.sortedByDescending { it.length }.forEach { category ->
            val trimmed = category.trim()
            if (trimmed.isNotEmpty()) {
                val regex = Regex("""\b${Regex.escape(trimmed.lowercase())}\b""")
                if (regex.containsMatchIn(normalizedText)) {
                    return category
                }
            }
        }

        // 2. Keyword match mapped onto the user's available categories
        for ((defaultCategory, keywords) in CATEGORY_KEYWORDS) {
            val matchedTarget = choices.firstOrNull { it.equals(defaultCategory, ignoreCase = true) }
                ?: continue
            if (keywords.any { kw -> Regex("""\b${Regex.escape(kw)}\b""").containsMatchIn(normalizedText) }) {
                return matchedTarget
            }
        }

        return choices.firstOrNull {
            it.equals(ExpenseCategory.MISC.label, ignoreCase = true)
        } ?: ExpenseCategory.MISC.label
    }
}
