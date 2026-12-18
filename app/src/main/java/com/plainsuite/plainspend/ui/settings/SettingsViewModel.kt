package com.plainsuite.plainspend.ui.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plainspend.data.portability.ExportFormat
import com.plainsuite.plainspend.data.preferences.PreferencesRepository
import com.plainsuite.plainspend.data.repository.SpendRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isDarkTheme: Boolean = true,
    val currencyUnit: String = PreferencesRepository.DEFAULT_CURRENCY,
    val monthlyLimit: Double? = null
)

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val spendRepository: SpendRepository
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.isDarkTheme,
        preferencesRepository.currencyUnit,
        preferencesRepository.monthlyLimit
    ) { isDark, currency, limit ->
        SettingsUiState(
            isDarkTheme = isDark,
            currencyUnit = currency,
            monthlyLimit = limit
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState()
    )

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDarkTheme(isDark)
        }
    }

    fun setCurrencyUnit(unit: String) {
        viewModelScope.launch {
            preferencesRepository.setCurrencyUnit(unit)
        }
    }

    fun setMonthlyLimit(limit: Double?) {
        viewModelScope.launch {
            preferencesRepository.setMonthlyLimit(limit)
        }
    }

    fun exportRecords(
        contentResolver: ContentResolver,
        uri: Uri,
        format: ExportFormat
    ) {
        viewModelScope.launch {
            runCatching {
                spendRepository.exportRecords(contentResolver, uri, format)
            }.onSuccess { count ->
                val noun = if (count == 1) "record" else "records"
                _snackbarMessage.value = "Exported $count $noun (${format.extension.uppercase()})"
            }.onFailure { error ->
                _snackbarMessage.value = error.message ?: "Export failed"
            }
        }
    }

    fun importRecords(
        contentResolver: ContentResolver,
        uri: Uri
    ) {
        viewModelScope.launch {
            runCatching {
                spendRepository.importRecords(contentResolver, uri)
            }.onSuccess { result ->
                _snackbarMessage.value = if (result.totalCount == 0) {
                    "No valid records found in file"
                } else {
                    "Imported ${result.expensesCount} expenses, ${result.bucketsCount} buckets"
                }
            }.onFailure { error ->
                _snackbarMessage.value = error.message ?: "Import failed"
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val spendRepository: SpendRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(preferencesRepository, spendRepository) as T
    }
}
