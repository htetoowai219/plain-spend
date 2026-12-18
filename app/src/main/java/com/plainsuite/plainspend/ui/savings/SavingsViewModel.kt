package com.plainsuite.plainspend.ui.savings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plainspend.data.local.entity.SavingsBucketEntity
import com.plainsuite.plainspend.data.preferences.PreferencesRepository
import com.plainsuite.plainspend.data.repository.SpendRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SavingsUiState(
    val totalSaved: Double = 0.0,
    val currencyUnit: String = PreferencesRepository.DEFAULT_CURRENCY,
    val buckets: List<SavingsBucketEntity> = emptyList()
)

class SavingsViewModel(
    private val spendRepository: SpendRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<SavingsUiState> = combine(
        spendRepository.observeSavingsBuckets(),
        preferencesRepository.currencyUnit
    ) { buckets, currency ->
        SavingsUiState(
            totalSaved = buckets.sumOf { it.currentAmount },
            currencyUnit = currency,
            buckets = buckets
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SavingsUiState()
    )

    fun createBucket(name: String, targetAmount: Double) {
        viewModelScope.launch {
            spendRepository.createSavingsBucket(name = name, targetAmount = targetAmount)
        }
    }

    fun deposit(bucketId: Long, amount: Double) {
        viewModelScope.launch {
            spendRepository.adjustSavingsBucket(bucketId = bucketId, deltaAmount = amount)
        }
    }

    fun withdraw(bucketId: Long, amount: Double) {
        viewModelScope.launch {
            spendRepository.adjustSavingsBucket(bucketId = bucketId, deltaAmount = -amount)
        }
    }

    fun updateBucket(bucketId: Long, name: String, targetAmount: Double) {
        viewModelScope.launch {
            spendRepository.updateSavingsBucket(
                bucketId = bucketId,
                name = name,
                targetAmount = targetAmount
            )
        }
    }

    fun deleteBucket(bucketId: Long) {
        viewModelScope.launch {
            spendRepository.deleteSavingsBucket(bucketId)
        }
    }

    class Factory(
        private val spendRepository: SpendRepository,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SavingsViewModel(spendRepository, preferencesRepository) as T
    }
}
