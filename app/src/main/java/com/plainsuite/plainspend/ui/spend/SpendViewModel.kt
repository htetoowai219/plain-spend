package com.plainsuite.plainspend.ui.spend

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plainspend.data.local.entity.CategoryEntity
import com.plainsuite.plainspend.data.local.entity.ExpenseEntity
import com.plainsuite.plainspend.data.model.ExpenseCategory
import com.plainsuite.plainspend.data.preferences.PreferencesRepository
import com.plainsuite.plainspend.data.preferences.SmartEntryMode
import com.plainsuite.plainspend.data.repository.SpendRepository
import com.plainsuite.plainspend.data.scanner.ExpenseExtractor
import com.plainsuite.plainspend.data.scanner.ExtractedExpense
import com.plainsuite.plainspend.data.scanner.GeminiExpenseExtractor
import com.plainsuite.plainspend.data.scanner.GeminiReceiptScanner
import com.plainsuite.plainspend.data.scanner.OnDeviceExpenseExtractor
import com.plainsuite.plainspend.data.scanner.OnDeviceSpeechController
import com.plainsuite.plainspend.data.scanner.VoiceAudioRecorder
import com.plainsuite.plainspend.data.security.SecureApiKeyStorage
import com.plainsuite.plainspend.util.DateTimeFormatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

data class AiEntryUiState(
    val isRecordingVoice: Boolean = false,
    val recordingElapsedSeconds: Int = 0,
    val processingMessage: String? = null,
    val errorMessage: String? = null,
    val lastResult: ExtractedExpense? = null,
    val resultSeq: Long = 0L
) {
    val isBusy: Boolean
        get() = isRecordingVoice || processingMessage != null
}

data class SpendUiState(
    val monthTitle: String = DateTimeFormatters.formatFullMonthYear(YearMonth.now()),
    val totalSpent: Double = 0.0,
    val monthlyLimit: Double? = null,
    val budgetProgress: Float = 0f,
    val isWarningThreshold: Boolean = false,
    val currencyUnit: String = PreferencesRepository.DEFAULT_CURRENCY,
    val groupedExpenses: List<ExpenseDayGroup> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val smartEntryMode: SmartEntryMode = SmartEntryMode.OFF,
    val hasGeminiApiKey: Boolean = false,
    val geminiModel: String = PreferencesRepository.DEFAULT_GEMINI_MODEL
) {
    val showAiEntryButtons: Boolean
        get() = smartEntryMode == SmartEntryMode.ON_DEVICE ||
            (smartEntryMode == SmartEntryMode.GEMINI && hasGeminiApiKey)
}

@OptIn(ExperimentalCoroutinesApi::class)
class SpendViewModel(
    private val spendRepository: SpendRepository,
    private val preferencesRepository: PreferencesRepository,
    private val secureApiKeyStorage: SecureApiKeyStorage,
    private val geminiReceiptScanner: GeminiReceiptScanner,
    private val voiceAudioRecorder: VoiceAudioRecorder,
    private val onDeviceExpenseExtractor: OnDeviceExpenseExtractor,
    private val onDeviceSpeechController: OnDeviceSpeechController
) : ViewModel() {

    private val currentMonth = MutableStateFlow(YearMonth.now())

    private val baseDataFlow = combine(
        currentMonth,
        currentMonth.flatMapLatest { month -> spendRepository.observeExpensesForMonth(month) },
        spendRepository.observeCategories()
    ) { month, expenses, categories ->
        Triple(month, expenses, categories)
    }

    private val prefsFlow = combine(
        preferencesRepository.currencyUnit,
        preferencesRepository.monthlyLimit,
        preferencesRepository.geminiModel,
        preferencesRepository.storedSmartEntryMode,
        secureApiKeyStorage.apiKeyFlow
    ) { currency, limit, model, storedMode, apiKey ->
        val hasApiKey = apiKey.isNotBlank()
        SpendPrefsSnapshot(
            currencyUnit = currency,
            monthlyLimit = limit,
            geminiModel = model,
            smartEntryMode = PreferencesRepository.resolveEffectiveSmartEntryMode(storedMode, hasApiKey),
            hasApiKey = hasApiKey
        )
    }

    val uiState: StateFlow<SpendUiState> = combine(baseDataFlow, prefsFlow) { (month, expenses, categories), prefs ->
        val total = expenses.sumOf { it.amount }
        val ratio = if (prefs.monthlyLimit != null && prefs.monthlyLimit > 0.0) {
            total / prefs.monthlyLimit
        } else {
            0.0
        }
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
            monthlyLimit = prefs.monthlyLimit,
            budgetProgress = ratio.toFloat().coerceIn(0f, 1f),
            isWarningThreshold = prefs.monthlyLimit != null && prefs.monthlyLimit > 0.0 && ratio >= WARNING_RATIO,
            currencyUnit = prefs.currencyUnit,
            groupedExpenses = grouped,
            categories = categories,
            smartEntryMode = prefs.smartEntryMode,
            hasGeminiApiKey = prefs.hasApiKey,
            geminiModel = prefs.geminiModel
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SpendUiState()
    )

    private val _aiState = MutableStateFlow(AiEntryUiState())
    val aiState: StateFlow<AiEntryUiState> = _aiState.asStateFlow()

    private var recordingTimerJob: Job? = null
    private var activeAiJob: Job? = null

    fun refreshCurrentMonth() {
        val now = YearMonth.now()
        if (currentMonth.value != now) {
            currentMonth.value = now
        }
    }

    fun addExpense(
        amount: Double,
        categoryName: String,
        note: String,
        timestamp: Long
    ) {
        viewModelScope.launch {
            spendRepository.addExpense(
                amount = amount,
                categoryName = categoryName,
                note = note,
                timestamp = timestamp
            )
        }
    }

    fun updateExpense(
        id: Long,
        amount: Double,
        categoryName: String,
        note: String,
        timestamp: Long
    ) {
        viewModelScope.launch {
            spendRepository.updateExpense(
                id = id,
                amount = amount,
                categoryName = categoryName,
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

    fun addCustomCategory(name: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val created = spendRepository.addCategory(name)
            if (created != null) {
                onCreated(created.name)
            }
        }
    }

    fun scanReceipt(contentResolver: ContentResolver, imageUri: Uri) {
        val currentState = uiState.value
        val mode = currentState.smartEntryMode
        if (mode == SmartEntryMode.OFF) return

        val extractor: ExpenseExtractor = when (mode) {
            SmartEntryMode.ON_DEVICE -> onDeviceExpenseExtractor
            SmartEntryMode.GEMINI -> {
                if (!secureApiKeyStorage.hasApiKey()) {
                    _aiState.value = _aiState.value.copy(
                        errorMessage = "Add a Gemini API key in Settings to scan receipts."
                    )
                    return
                }
                createGeminiExtractor(contentResolver)
            }
            SmartEntryMode.OFF -> return
        }

        if (_aiState.value.isBusy) return
        val categoryNames = currentCategoryNames(currentState)

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _aiState.value = _aiState.value.copy(
                processingMessage = "Reading receipt...",
                errorMessage = null
            )
            runCatching {
                extractor.extractFromReceipt(
                    imageUri = imageUri,
                    availableCategories = categoryNames
                )
            }.onSuccess { result ->
                _aiState.value = _aiState.value.copy(
                    processingMessage = null,
                    errorMessage = null,
                    lastResult = result,
                    resultSeq = _aiState.value.resultSeq + 1L
                )
            }.onFailure { error ->
                _aiState.value = _aiState.value.copy(
                    processingMessage = null,
                    errorMessage = error.message ?: "Could not read receipt."
                )
            }
        }
    }

    fun toggleVoiceRecording(contentResolver: ContentResolver) {
        when (uiState.value.smartEntryMode) {
            SmartEntryMode.OFF -> return
            SmartEntryMode.ON_DEVICE -> toggleOnDeviceVoice()
            SmartEntryMode.GEMINI -> toggleGeminiVoice(contentResolver)
        }
    }

    private fun toggleOnDeviceVoice() {
        if (_aiState.value.isRecordingVoice) {
            recordingTimerJob?.cancel()
            recordingTimerJob = null
            _aiState.value = _aiState.value.copy(
                isRecordingVoice = false,
                recordingElapsedSeconds = 0,
                processingMessage = "Processing voice..."
            )
            onDeviceSpeechController.stopListening()
            return
        }

        if (_aiState.value.isBusy) return
        if (!onDeviceSpeechController.isSupported()) {
            _aiState.value = _aiState.value.copy(
                errorMessage = "On-device voice not supported on this phone"
            )
            return
        }

        val categoryNames = currentCategoryNames(uiState.value)
        _aiState.value = _aiState.value.copy(
            isRecordingVoice = true,
            recordingElapsedSeconds = 0,
            processingMessage = null,
            errorMessage = null
        )

        onDeviceSpeechController.startListening(
            onReady = {
                startRecordingTimer {
                    if (_aiState.value.isRecordingVoice) {
                        toggleOnDeviceVoice()
                    }
                }
            },
            onPartialTranscript = { _ -> },
            onFinalTranscript = { transcript ->
                recordingTimerJob?.cancel()
                recordingTimerJob = null
                runCatching {
                    onDeviceExpenseExtractor.parseVoiceTranscript(
                        transcript = transcript,
                        availableCategories = categoryNames
                    )
                }.onSuccess { result ->
                    _aiState.value = _aiState.value.copy(
                        isRecordingVoice = false,
                        recordingElapsedSeconds = 0,
                        processingMessage = null,
                        errorMessage = null,
                        lastResult = result,
                        resultSeq = _aiState.value.resultSeq + 1L
                    )
                }.onFailure { error ->
                    _aiState.value = _aiState.value.copy(
                        isRecordingVoice = false,
                        recordingElapsedSeconds = 0,
                        processingMessage = null,
                        errorMessage = error.message ?: "Could not parse voice expense."
                    )
                }
            },
            onError = { message ->
                recordingTimerJob?.cancel()
                recordingTimerJob = null
                _aiState.value = _aiState.value.copy(
                    isRecordingVoice = false,
                    recordingElapsedSeconds = 0,
                    processingMessage = null,
                    errorMessage = message
                )
            }
        )
    }

    private fun toggleGeminiVoice(contentResolver: ContentResolver) {
        if (_aiState.value.isRecordingVoice) {
            stopGeminiVoiceAndProcess(contentResolver)
        } else {
            startGeminiVoice(contentResolver)
        }
    }

    private fun startGeminiVoice(contentResolver: ContentResolver) {
        if (_aiState.value.isBusy) return
        if (!secureApiKeyStorage.hasApiKey()) {
            _aiState.value = _aiState.value.copy(
                errorMessage = "Add a Gemini API key in Settings to use voice entry."
            )
            return
        }

        val started = runCatching {
            voiceAudioRecorder.startRecording()
        }.onFailure { error ->
            _aiState.value = _aiState.value.copy(
                isRecordingVoice = false,
                recordingElapsedSeconds = 0,
                errorMessage = error.message ?: "Unable to access microphone."
            )
        }.isSuccess

        if (!started) return

        _aiState.value = _aiState.value.copy(
            isRecordingVoice = true,
            recordingElapsedSeconds = 0,
            processingMessage = null,
            errorMessage = null
        )

        startRecordingTimer {
            stopGeminiVoiceAndProcess(contentResolver)
        }
    }

    private fun stopGeminiVoiceAndProcess(contentResolver: ContentResolver) {
        if (!_aiState.value.isRecordingVoice) return
        recordingTimerJob?.cancel()
        recordingTimerJob = null

        val currentState = uiState.value
        val categoryNames = currentCategoryNames(currentState)
        val geminiExtractor = createGeminiExtractor(contentResolver)

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _aiState.value = _aiState.value.copy(
                isRecordingVoice = false,
                recordingElapsedSeconds = 0,
                processingMessage = "Processing voice...",
                errorMessage = null
            )
            runCatching {
                val base64Mp4 = voiceAudioRecorder.stopAndEncodeBase64()
                geminiExtractor.extractFromVoiceAudio(
                    base64Mp4 = base64Mp4,
                    availableCategories = categoryNames
                )
            }.onSuccess { result ->
                _aiState.value = _aiState.value.copy(
                    processingMessage = null,
                    errorMessage = null,
                    lastResult = result,
                    resultSeq = _aiState.value.resultSeq + 1L
                )
            }.onFailure { error ->
                _aiState.value = _aiState.value.copy(
                    processingMessage = null,
                    errorMessage = error.message ?: "Could not process voice input."
                )
            }
        }
    }

    private fun startRecordingTimer(onTimeout: () -> Unit) {
        recordingTimerJob?.cancel()
        recordingTimerJob = viewModelScope.launch {
            for (second in 1..VoiceAudioRecorder.MAX_RECORDING_SECONDS) {
                delay(1_000L)
                if (!_aiState.value.isRecordingVoice) return@launch
                _aiState.value = _aiState.value.copy(recordingElapsedSeconds = second)
            }
            onTimeout()
        }
    }

    private fun createGeminiExtractor(contentResolver: ContentResolver): GeminiExpenseExtractor {
        return GeminiExpenseExtractor(
            contentResolver = contentResolver,
            scanner = geminiReceiptScanner,
            apiKeyProvider = { secureApiKeyStorage.getApiKey() },
            modelProvider = { uiState.value.geminiModel },
            currencyUnitProvider = { uiState.value.currencyUnit },
            onModelResolved = { resolved -> preferencesRepository.setGeminiModel(resolved) }
        )
    }

    fun onVoicePermissionDenied() {
        _aiState.value = _aiState.value.copy(
            errorMessage = "Microphone permission is required for voice entry."
        )
    }

    fun clearAiError() {
        _aiState.value = _aiState.value.copy(errorMessage = null)
    }

    fun resetAiState() {
        recordingTimerJob?.cancel()
        recordingTimerJob = null
        activeAiJob?.cancel()
        activeAiJob = null
        voiceAudioRecorder.cancelAndDelete()
        onDeviceSpeechController.destroy()
        _aiState.value = AiEntryUiState()
    }

    override fun onCleared() {
        super.onCleared()
        recordingTimerJob?.cancel()
        voiceAudioRecorder.cancelAndDelete()
        onDeviceSpeechController.destroy()
    }

    private fun currentCategoryNames(state: SpendUiState): List<String> =
        state.categories.map { it.name }.ifEmpty { ExpenseCategory.entries.map { it.label } }

    private data class SpendPrefsSnapshot(
        val currencyUnit: String,
        val monthlyLimit: Double?,
        val geminiModel: String,
        val smartEntryMode: SmartEntryMode,
        val hasApiKey: Boolean
    )

    class Factory(
        private val spendRepository: SpendRepository,
        private val preferencesRepository: PreferencesRepository,
        private val secureApiKeyStorage: SecureApiKeyStorage,
        private val geminiReceiptScanner: GeminiReceiptScanner,
        private val voiceAudioRecorder: VoiceAudioRecorder,
        private val onDeviceExpenseExtractor: OnDeviceExpenseExtractor,
        private val onDeviceSpeechController: OnDeviceSpeechController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SpendViewModel(
                spendRepository = spendRepository,
                preferencesRepository = preferencesRepository,
                secureApiKeyStorage = secureApiKeyStorage,
                geminiReceiptScanner = geminiReceiptScanner,
                voiceAudioRecorder = voiceAudioRecorder,
                onDeviceExpenseExtractor = onDeviceExpenseExtractor,
                onDeviceSpeechController = onDeviceSpeechController
            ) as T
    }

    companion object {
        private const val WARNING_RATIO = 0.85
    }
}
