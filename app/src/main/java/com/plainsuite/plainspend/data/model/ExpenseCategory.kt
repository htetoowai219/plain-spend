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
    }
}
