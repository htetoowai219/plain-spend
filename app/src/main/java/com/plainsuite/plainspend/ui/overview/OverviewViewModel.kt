package com.plainsuite.plainspend.ui.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
import java.time.YearMonth
import kotlin.math.roundToInt

data class CategoryBreakdownItem(
    val categoryName: String,
    val amount: Double,
    val percentage: Int,
    val fraction: Float
)

data class OverviewUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val monthLabel: String = DateTimeFormatters.formatShortMonthYear(YearMonth.now()),
    val totalSpent: Double = 0.0,
    val addedToSavings: Double = 0.0,
    val currencyUnit: String = PreferencesRepository.DEFAULT_CURRENCY,
    val breakdown: List<CategoryBreakdownItem> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class OverviewViewModel(
    private val spendRepository: SpendRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<OverviewUiState> = combine(
        selectedMonth,
        selectedMonth.flatMapLatest { month -> spendRepository.observeExpensesForMonth(month) },
        selectedMonth.flatMapLatest { month -> spendRepository.observeAddedToSavingsForMonth(month) },
        preferencesRepository.currencyUnit
    ) { month, expenses, addedSavings, currency ->
        val totalSpent = expenses.sumOf { it.amount }
        val breakdown = if (totalSpent <= 0.0) {
            emptyList()
        } else {
            expenses
                .groupBy { ExpenseCategory.sanitizeLabel(it.category).lowercase() }
                .values
                .map { items ->
                    val displayName = ExpenseCategory.sanitizeLabel(items.first().category)
                    val sum = items.sumOf { it.amount }
                    val fraction = (sum / totalSpent).toFloat().coerceIn(0f, 1f)
                    CategoryBreakdownItem(
                        categoryName = displayName,
                        amount = sum,
                        percentage = (fraction * 100f).roundToInt(),
                        fraction = fraction
                    )
                }
                .sortedByDescending { it.amount }
        }

        OverviewUiState(
            selectedMonth = month,
            monthLabel = DateTimeFormatters.formatShortMonthYear(month),
            totalSpent = totalSpent,
            addedToSavings = addedSavings,
            currencyUnit = currency,
            breakdown = breakdown
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = OverviewUiState()
    )

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedMonth.value = selectedMonth.value.plusMonths(1)
    }

    class Factory(
        private val spendRepository: SpendRepository,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            OverviewViewModel(spendRepository, preferencesRepository) as T
    }
}
