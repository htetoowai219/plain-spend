package com.plainsuite.plainspend.ui.spend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plainspend.data.local.entity.ExpenseEntity
import com.plainsuite.plainspend.data.model.ExpenseCategory
import com.plainsuite.plainspend.data.preferences.PreferencesRepository
import com.plainsuite.plainspend.data.repository.SpendRepository
import com.plainsuite.plainspend.util.DateTimeFormatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class ExpenseDayGroup(
    val date: LocalDate,
    val headerLabel: String,
    val items: List<ExpenseEntity>
)

data class SpendUiState(
    val monthTitle: String = DateTimeFormatters.formatFullMonthYear(YearMonth.now()),
    val totalSpent: Double = 0.0,
    val monthlyLimit: Double? = null,
    val budgetProgress: Float = 0f,
    val isWarningThreshold: Boolean = false,
    val currencyUnit: String = PreferencesRepository.DEFAULT_CURRENCY,
    val groupedExpenses: List<ExpenseDayGroup> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class SpendViewModel(
    private val spendRepository: SpendRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val currentMonth = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<SpendUiState> = combine(
        currentMonth,
        currentMonth.flatMapLatest { month -> spendRepository.observeExpensesForMonth(month) },
        preferencesRepository.currencyUnit,
        preferencesRepository.monthlyLimit
    ) { month, expenses, currency, limit ->
        val total = expenses.sumOf { it.amount }
        val ratio = if (limit != null && limit > 0.0) total / limit else 0.0
        val today = LocalDate.now()
        val grouped = expenses
            .groupBy { DateTimeFormatters.toLocalDate(it.timestamp) }
            .entries
            .sortedByDescending { it.key }
            .map { (date, items) ->
                ExpenseDayGroup(
                    date = date,
                    headerLabel = DateTimeFormatters.formatDateGroupHeader(date, today),
                    items = items
                )
            }

        SpendUiState(
            monthTitle = DateTimeFormatters.formatFullMonthYear(month),
            totalSpent = total,
            monthlyLimit = limit,
            budgetProgress = ratio.toFloat().coerceIn(0f, 1f),
            isWarningThreshold = limit != null && limit > 0.0 && ratio >= WARNING_RATIO,
            currencyUnit = currency,
            groupedExpenses = grouped
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SpendUiState()
    )

    fun refreshCurrentMonth() {
        val now = YearMonth.now()
        if (currentMonth.value != now) {
            currentMonth.value = now
        }
    }

    fun addExpense(amount: Double, category: ExpenseCategory, note: String) {
        viewModelScope.launch {
            spendRepository.addExpense(
                amount = amount,
                category = category,
                note = note
            )
        }
    }

    fun updateExpense(
        id: Long,
        amount: Double,
        category: ExpenseCategory,
        note: String,
        timestamp: Long
    ) {
        viewModelScope.launch {
            spendRepository.updateExpense(
                id = id,
                amount = amount,
                category = category,
                note = note,
                timestamp = timestamp
            )
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            spendRepository.deleteExpense(id)
        }
    }

    fun setMonthlyLimit(limit: Double?) {
        viewModelScope.launch {
            preferencesRepository.setMonthlyLimit(limit)
        }
    }

    class Factory(
        private val spendRepository: SpendRepository,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SpendViewModel(spendRepository, preferencesRepository) as T
    }

    companion object {
        private const val WARNING_RATIO = 0.85
    }
}
