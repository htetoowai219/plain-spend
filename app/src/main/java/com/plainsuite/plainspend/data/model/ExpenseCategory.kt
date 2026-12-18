package com.plainsuite.plainspend.data.model

enum class ExpenseCategory(val label: String) {
    FOOD("Food"),
    TRANSPORT("Transport"),
    COFFEE("Coffee"),
    BILLS("Bills"),
    GROCERIES("Groceries"),
    MISC("Misc");

    companion object {
        fun fromLabel(raw: String): ExpenseCategory {
            val normalized = raw.trim()
            return entries.firstOrNull {
                it.label.equals(normalized, ignoreCase = true) ||
                    it.name.equals(normalized, ignoreCase = true)
            } ?: MISC
        }

        fun findDefaultOrNull(raw: String): ExpenseCategory? {
            val normalized = raw.trim()
            return entries.firstOrNull {
                it.label.equals(normalized, ignoreCase = true) ||
                    it.name.equals(normalized, ignoreCase = true)
            }
        }

        fun sanitizeLabel(raw: String): String {
            val trimmed = raw.trim().replace(Regex("\\s+"), " ").take(24)
            if (trimmed.isEmpty()) return MISC.label
            return findDefaultOrNull(trimmed)?.label ?: trimmed
        }
    }
}
