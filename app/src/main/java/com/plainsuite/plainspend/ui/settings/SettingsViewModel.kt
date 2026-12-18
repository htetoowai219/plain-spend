package com.plainsuite.plainspend.ui.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plainspend.data.local.entity.CategoryEntity
import com.plainsuite.plainspend.data.portability.ExportFormat
import com.plainsuite.plainspend.data.preferences.PreferencesRepository
import com.plainsuite.plainspend.data.repository.SpendRepository
import com.plainsuite.plainspend.data.security.SecureApiKeyStorage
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
    val monthlyLimit: Double? = null,
    val categories: List<CategoryEntity> = emptyList(),
    val geminiApiKey: String = "",
    val geminiModel: String = PreferencesRepository.DEFAULT_GEMINI_MODEL
)

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val spendRepository: SpendRepository,
    private val secureApiKeyStorage: SecureApiKeyStorage
) : ViewModel() {

    private val corePrefsFlow = combine(
        preferencesRepository.isDarkTheme,
        preferencesRepository.currencyUnit,
        preferencesRepository.monthlyLimit
    ) { isDark, currency, limit ->
        Triple(isDark, currency, limit)
    }

    private val aiPrefsFlow = combine(
        secureApiKeyStorage.apiKeyFlow,
        preferencesRepository.geminiModel,
        spendRepository.observeCategories()
    ) { apiKey, model, categories ->
        Triple(apiKey, model, categories)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        corePrefsFlow,
        aiPrefsFlow
    ) { (isDark, currency, limit), (apiKey, model, categories) ->
        SettingsUiState(
            isDarkTheme = isDark,
            currencyUnit = currency,
            monthlyLimit = limit,
            categories = categories,
            geminiApiKey = apiKey,
            geminiModel = model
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

    fun saveGeminiApiKey(rawKey: String) {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            clearGeminiApiKey()
            return
        }
        secureApiKeyStorage.saveApiKey(trimmed)
        _snackbarMessage.value = "Gemini API key saved"
    }

    fun clearGeminiApiKey() {
        secureApiKeyStorage.clearApiKey()
        _snackbarMessage.value = "Gemini API key cleared"
    }

    fun setGeminiModel(model: String) {
        viewModelScope.launch {
            preferencesRepository.setGeminiModel(model)
        }
    }

    fun addCategory(rawName: String) {
        viewModelScope.launch {
            val created = spendRepository.addCategory(rawName)
            if (created != null) {
                _snackbarMessage.value = "Category '${created.name}' ready"
            }
        }
    }

    fun deleteCustomCategory(category: CategoryEntity) {
        if (category.isDefault) return
        viewModelScope.launch {
            if (spendRepository.deleteCustomCategory(category.id)) {
                _snackbarMessage.value = "Removed '${category.name}'"
            }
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
        private val spendRepository: SpendRepository,
        private val secureApiKeyStorage: SecureApiKeyStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(
                preferencesRepository = preferencesRepository,
                spendRepository = spendRepository,
                secureApiKeyStorage = secureApiKeyStorage
            ) as T
    }
}
