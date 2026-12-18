package com.plainsuite.plainspend.ui.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plainspend.data.local.entity.CategoryEntity
import com.plainsuite.plainspend.data.portability.ExportFormat
import com.plainsuite.plainspend.data.preferences.PreferencesRepository
import com.plainsuite.plainspend.data.preferences.SmartEntryMode
import com.plainsuite.plainspend.data.repository.SpendRepository
import com.plainsuite.plainspend.data.scanner.GeminiReceiptScanner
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
    val smartEntryMode: SmartEntryMode = SmartEntryMode.OFF,
    val geminiApiKey: String = "",
    val geminiModel: String = PreferencesRepository.DEFAULT_GEMINI_MODEL,
    val availableModels: List<String> = PreferencesRepository.GEMINI_MODELS
)

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val spendRepository: SpendRepository,
    private val secureApiKeyStorage: SecureApiKeyStorage,
    private val geminiReceiptScanner: GeminiReceiptScanner
) : ViewModel() {

    private val _liveModels = MutableStateFlow<List<String>>(emptyList())

    private val corePrefsFlow = combine(
        preferencesRepository.isDarkTheme,
        preferencesRepository.currencyUnit,
        preferencesRepository.monthlyLimit,
        preferencesRepository.storedSmartEntryMode
    ) { isDark, currency, limit, storedMode ->
        CorePrefsSnapshot(isDark, currency, limit, storedMode)
    }

    private val aiPrefsFlow = combine(
        secureApiKeyStorage.apiKeyFlow,
        preferencesRepository.geminiModel,
        spendRepository.observeCategories(),
        _liveModels
    ) { apiKey, model, categories, liveModels ->
        AiSettingsSnapshot(apiKey, model, categories, liveModels)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        corePrefsFlow,
        aiPrefsFlow
    ) { core, ai ->
        val models = ai.liveModels.ifEmpty { PreferencesRepository.GEMINI_MODELS }.take(6)
        val effectiveMode = PreferencesRepository.resolveEffectiveSmartEntryMode(
            storedMode = core.storedMode,
            hasSavedApiKey = ai.apiKey.isNotBlank()
        )
        SettingsUiState(
            isDarkTheme = core.isDarkTheme,
            currencyUnit = core.currencyUnit,
            monthlyLimit = core.monthlyLimit,
            categories = ai.categories,
            smartEntryMode = effectiveMode,
            geminiApiKey = ai.apiKey,
            geminiModel = ai.model,
            availableModels = models
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState()
    )

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        val currentKey = secureApiKeyStorage.getApiKey()
        if (currentKey.isNotBlank()) {
            refreshAvailableModels(currentKey)
        }
    }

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

    fun setSmartEntryMode(mode: SmartEntryMode) {
        viewModelScope.launch {
            preferencesRepository.setSmartEntryMode(mode)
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
        refreshAvailableModels(trimmed)
    }

    fun clearGeminiApiKey() {
        secureApiKeyStorage.clearApiKey()
        _liveModels.value = emptyList()
        _snackbarMessage.value = "Gemini API key cleared"
    }

    fun refreshAvailableModels(apiKey: String = secureApiKeyStorage.getApiKey()) {
        if (apiKey.isBlank()) return
        viewModelScope.launch {
            val fetched = geminiReceiptScanner.fetchAvailableModels(apiKey)
            if (fetched.isNotEmpty()) {
                _liveModels.value = fetched
                val currentModel = uiState.value.geminiModel
                if (fetched.none { it.equals(currentModel, ignoreCase = true) }) {
                    preferencesRepository.setGeminiModel(fetched.first())
                }
            }
        }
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

    private data class CorePrefsSnapshot(
        val isDarkTheme: Boolean,
        val currencyUnit: String,
        val monthlyLimit: Double?,
        val storedMode: SmartEntryMode?
    )

    private data class AiSettingsSnapshot(
        val apiKey: String,
        val model: String,
        val categories: List<CategoryEntity>,
        val liveModels: List<String>
    )

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val spendRepository: SpendRepository,
        private val secureApiKeyStorage: SecureApiKeyStorage,
        private val geminiReceiptScanner: GeminiReceiptScanner
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(
                preferencesRepository = preferencesRepository,
                spendRepository = spendRepository,
                secureApiKeyStorage = secureApiKeyStorage,
                geminiReceiptScanner = geminiReceiptScanner
            ) as T
    }
}
