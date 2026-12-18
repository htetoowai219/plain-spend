package com.plainsuite.plainspend.ui.spend

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.plainsuite.plainspend.data.local.entity.CategoryEntity
import com.plainsuite.plainspend.data.local.entity.ExpenseEntity
import com.plainsuite.plainspend.data.model.ExpenseCategory
import com.plainsuite.plainspend.data.scanner.VoiceAudioRecorder
import com.plainsuite.plainspend.ui.components.PlainDashedFilterPill
import com.plainsuite.plainspend.ui.components.PlainFilterPill
import com.plainsuite.plainspend.ui.components.PlainFlatDialog
import com.plainsuite.plainspend.ui.components.PlainIcons
import com.plainsuite.plainspend.ui.components.PlainModalSheet
import com.plainsuite.plainspend.ui.components.PlainMonospaceKeypad
import com.plainsuite.plainspend.ui.components.PlainPrimaryButton
import com.plainsuite.plainspend.ui.components.PlainSecondaryButton
import com.plainsuite.plainspend.ui.components.PlainTextField
import com.plainsuite.plainspend.ui.theme.PlainShapes
import com.plainsuite.plainspend.ui.theme.PlainSpacing
import com.plainsuite.plainspend.ui.theme.PlainTheme
import com.plainsuite.plainspend.util.AmountFormatter
import com.plainsuite.plainspend.util.DateTimeFormatters
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAddExpenseSheet(
    currencyUnit: String,
    categories: List<CategoryEntity>,
    hasGeminiApiKey: Boolean,
    aiState: AiEntryUiState,
    initialExpense: ExpenseEntity? = null,
    onDismiss: () -> Unit,
    onAddCategory: (name: String, onCreated: (String) -> Unit) -> Unit,
    onScanReceiptUri: (Uri) -> Unit,
    onToggleVoiceRecording: () -> Unit,
    onVoicePermissionDenied: () -> Unit,
    onClearAiError: () -> Unit,
    onDisposeSheet: () -> Unit,
    onSave: (amount: Double, categoryName: String, note: String, timestamp: Long) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    var rawAmount by rememberSaveable(initialExpense?.id) {
        mutableStateOf(
            if (initialExpense != null) AmountFormatter.toEditableRaw(initialExpense.amount)
            else "0"
        )
    }
    var selectedCategoryName by rememberSaveable(initialExpense?.id) {
        mutableStateOf(
            initialExpense?.category?.let { ExpenseCategory.sanitizeLabel(it) }
                ?: ExpenseCategory.FOOD.label
        )
    }
    var selectedDateEpochDay by rememberSaveable(initialExpense?.id) {
        mutableStateOf(
            (if (initialExpense != null) {
                DateTimeFormatters.toLocalDate(initialExpense.timestamp)
            } else {
                LocalDate.now()
            }).toEpochDay()
        )
    }
    var note by rememberSaveable(initialExpense?.id) {
        mutableStateOf(initialExpense?.note.orEmpty())
    }

    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showAddCategoryDialog by rememberSaveable { mutableStateOf(false) }
    var showScanSourceDialog by rememberSaveable { mutableStateOf(false) }
    var pendingPhotoUriString by rememberSaveable { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uriString = pendingPhotoUriString
        pendingPhotoUriString = null
        if (success && uriString != null) {
            onScanReceiptUri(Uri.parse(uriString))
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onScanReceiptUri(uri)
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleVoiceRecording()
        } else {
            onVoicePermissionDenied()
        }
    }

    DisposableEffect(Unit) {
        onDispose { onDisposeSheet() }
    }

    LaunchedEffect(aiState.resultSeq) {
        val result = aiState.lastResult
        if (aiState.resultSeq > 0L && result != null) {
            rawAmount = AmountFormatter.toEditableRaw(result.amount)
            selectedCategoryName = result.category
            if (result.date != null) {
                selectedDateEpochDay = result.date.toEpochDay()
            }
            if (result.note.isNotBlank()) {
                note = result.note
            }
        }
    }

    val selectedDate = LocalDate.ofEpochDay(selectedDateEpochDay)
    val categoryNames = remember(categories, selectedCategoryName) {
        val base = if (categories.isNotEmpty()) {
            categories.map { it.name }
        } else {
            ExpenseCategory.entries.map { it.label }
        }
        if (base.any { it.equals(selectedCategoryName, ignoreCase = true) }) {
            base
        } else {
            base + selectedCategoryName
        }
    }

    val parsedAmount = rawAmount.toDoubleOrNull() ?: 0.0
    val canSave = parsedAmount > 0.0
    val commitSave: () -> Unit = {
        val timestamp = DateTimeFormatters.buildExpenseTimestamp(
            selectedDate = selectedDate,
            existingTimestamp = initialExpense?.timestamp
        )
        onSave(parsedAmount, selectedCategoryName, note, timestamp)
    }

    PlainModalSheet(
        onDismissRequest = onDismiss,
        footer = {
            if (initialExpense != null && onDelete != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
                ) {
                    PlainSecondaryButton(
                        text = "Delete",
                        height = 48.dp,
                        onClick = onDelete
                    )
                    PlainPrimaryButton(
                        text = "Save Changes",
                        enabled = canSave,
                        modifier = Modifier.weight(1f),
                        onClick = commitSave
                    )
                }
            } else {
                PlainPrimaryButton(
                    text = "Save Expense",
                    enabled = canSave,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = commitSave
                )
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransactionDatePill(
                    label = DateTimeFormatters.formatDatePickerPill(selectedDate),
                    onClick = { showDatePicker = true }
                )

                if (hasGeminiApiKey) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VoiceInputIconButton(
                            isRecording = aiState.isRecordingVoice,
                            enabled = aiState.processingMessage == null,
                            onClick = {
                                onClearAiError()
                                if (aiState.isRecordingVoice) {
                                    onToggleVoiceRecording()
                                } else {
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPermission) {
                                        onToggleVoiceRecording()
                                    } else {
                                        recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                        )
                        ScanReceiptButton(
                            enabled = !aiState.isBusy,
                            onClick = {
                                onClearAiError()
                                showScanSourceDialog = true
                            }
                        )
                    }
                }
            }

            if (aiState.isRecordingVoice) {
                AiStatusBanner(
                    text = "Listening... ${VoiceAudioRecorder.formatElapsed(aiState.recordingElapsedSeconds)}",
                    borderColor = colors.primary,
                    textColor = colors.primary
                )
            } else if (aiState.processingMessage != null) {
                AiStatusBanner(
                    text = aiState.processingMessage,
                    borderColor = colors.primary,
                    textColor = colors.primary
                )
            } else if (aiState.errorMessage != null) {
                AiStatusBanner(
                    text = aiState.errorMessage,
                    borderColor = colors.warning,
                    textColor = colors.warning,
                    onClick = onClearAiError
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = AmountFormatter.formatRawKeypadInput(rawAmount),
                    style = typography.monoHeroMobile,
                    color = colors.onSurface,
                    maxLines = 1
                )
                Text(
                    text = currencyUnit,
                    style = typography.monoSm,
                    color = colors.mutedText
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categoryNames.forEach { categoryName ->
                    PlainFilterPill(
                        label = categoryName,
                        selected = categoryName.equals(selectedCategoryName, ignoreCase = true),
                        onClick = { selectedCategoryName = categoryName }
                    )
                }
                PlainDashedFilterPill(
                    label = "+ New",
                    onClick = { showAddCategoryDialog = true }
                )
            }

            PlainTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = "Add a note (optional)...",
                onImeAction = {
                    if (canSave) {
                        commitSave()
                    }
                }
            )

            PlainMonospaceKeypad(
                onKeyPress = { key ->
                    rawAmount = AmountFormatter.appendKeypadKey(rawAmount, key)
                }
            )
        }
    }

    if (showDatePicker) {
        PlainExpenseDatePickerDialog(
            initialDate = selectedDate,
            onDismiss = { showDatePicker = false },
            onDateSelected = { pickedDate ->
                selectedDateEpochDay = pickedDate.toEpochDay()
                showDatePicker = false
            }
        )
    }

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onAdd = { rawName ->
                showAddCategoryDialog = false
                onAddCategory(rawName) { createdName ->
                    selectedCategoryName = createdName
                }
            }
        )
    }

    if (showScanSourceDialog) {
        ScanSourceDialog(
            onDismiss = { showScanSourceDialog = false },
            onTakePhoto = {
                showScanSourceDialog = false
                val photoUri = createTempReceiptUri(context)
                pendingPhotoUriString = photoUri.toString()
                takePictureLauncher.launch(photoUri)
            },
            onChooseGallery = {
                showScanSourceDialog = false
                pickMediaLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        )
    }
}

@Composable
private fun TransactionDatePill(
    label: String,
    onClick: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(PlainShapes.full)
            .background(colors.background)
            .border(1.dp, colors.border, PlainShapes.full)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = PlainSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = PlainIcons.Calendar,
            contentDescription = "Select transaction date",
            tint = colors.mutedText,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = typography.monoSm,
            color = colors.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun VoiceInputIconButton(
    isRecording: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = PlainTheme.colors
    val borderColor = if (isRecording) colors.primary else colors.border
    val iconTint = when {
        isRecording -> colors.primary
        enabled -> colors.primary
        else -> colors.mutedText
    }

    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(PlainShapes.full)
            .background(colors.background)
            .border(1.dp, borderColor, PlainShapes.full)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isRecording) PlainIcons.Stop else PlainIcons.Mic,
            contentDescription = if (isRecording) "Stop voice recording" else "Voice input",
            tint = iconTint,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun ScanReceiptButton(
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(PlainShapes.full)
            .background(colors.background)
            .border(1.dp, colors.border, PlainShapes.full)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = PlainSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = PlainIcons.ScanReceipt,
            contentDescription = "Scan receipt",
            tint = if (enabled) colors.primary else colors.mutedText,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = "Scan Receipt",
            style = typography.labelMd,
            color = if (enabled) colors.onSurface else colors.mutedText,
            maxLines = 1
        )
    }
}

@Composable
private fun AiStatusBanner(
    text: String,
    borderColor: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color,
    onClick: (() -> Unit)? = null
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PlainShapes.md)
            .background(colors.background)
            .border(1.dp, borderColor, PlainShapes.md)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick)
                else Modifier
            )
            .padding(horizontal = PlainSpacing.md, vertical = PlainSpacing.sm)
    ) {
        Text(
            text = text,
            style = typography.monoSm,
            color = textColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlainExpenseDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onDateSelected: (LocalDate) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val todayUtcMillis = remember {
        DateTimeFormatters.localDateToUtcMidnightMillis(LocalDate.now())
    }
    val initialUtcMillis = remember(initialDate) {
        DateTimeFormatters.localDateToUtcMidnightMillis(initialDate).coerceAtMost(todayUtcMillis)
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis <= todayUtcMillis

            override fun isSelectableYear(year: Int): Boolean =
                year <= LocalDate.now().year
        }
    )

    val pickerColors = DatePickerDefaults.colors(
        containerColor = colors.surface,
        titleContentColor = colors.mutedText,
        headlineContentColor = colors.onSurface,
        weekdayContentColor = colors.mutedText,
        subheadContentColor = colors.mutedText,
        navigationContentColor = colors.onSurface,
        yearContentColor = colors.onSurface,
        disabledYearContentColor = colors.mutedText.copy(alpha = 0.4f),
        currentYearContentColor = colors.primary,
        selectedYearContentColor = colors.onPrimary,
        selectedYearContainerColor = colors.primary,
        dayContentColor = colors.onSurface,
        disabledDayContentColor = colors.mutedText.copy(alpha = 0.35f),
        selectedDayContentColor = colors.onPrimary,
        selectedDayContainerColor = colors.primary,
        todayContentColor = colors.primary,
        todayDateBorderColor = colors.primary,
        dividerColor = colors.border
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = PlainShapes.lg,
        tonalElevation = 0.dp,
        colors = pickerColors,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        onDateSelected(DateTimeFormatters.utcMidnightMillisToLocalDate(millis))
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text(
                    text = "Select",
                    style = typography.labelMd,
                    color = colors.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    style = typography.labelMd,
                    color = colors.mutedText
                )
            }
        }
    ) {
        DatePicker(
            state = datePickerState,
            colors = pickerColors,
            showModeToggle = false
        )
    }
}

@Composable
private fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    var nameInput by rememberSaveable { mutableStateOf("") }
    val trimmed = nameInput.trim().replace(Regex("\\s+"), " ")
    val canAdd = trimmed.isNotEmpty()

    PlainFlatDialog(onDismissRequest = onDismiss) {
        Text(
            text = "New Category",
            style = typography.titleMd,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(PlainSpacing.xs))
        Text(
            text = "Added to your category list",
            style = typography.bodySm,
            color = colors.mutedText
        )
        Spacer(modifier = Modifier.height(PlainSpacing.md))
        PlainTextField(
            value = nameInput,
            onValueChange = { nameInput = it.take(24) },
            placeholder = "e.g. Health, Books",
            onImeAction = {
                if (canAdd) {
                    onAdd(trimmed)
                }
            }
        )
        Spacer(modifier = Modifier.height(PlainSpacing.lg))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm, Alignment.End)
        ) {
            PlainSecondaryButton(text = "Cancel", onClick = onDismiss)
            PlainPrimaryButton(
                text = "Add",
                enabled = canAdd,
                height = 44.dp,
                onClick = { onAdd(trimmed) }
            )
        }
    }
}

@Composable
private fun ScanSourceDialog(
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onChooseGallery: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    PlainFlatDialog(onDismissRequest = onDismiss) {
        Text(
            text = "Scan Receipt",
            style = typography.titleMd,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(PlainSpacing.xs))
        Text(
            text = "Pre-fill expense details using Gemini",
            style = typography.bodySm,
            color = colors.mutedText
        )
        Spacer(modifier = Modifier.height(PlainSpacing.lg))
        Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
            PlainPrimaryButton(
                text = "Take Photo",
                height = 44.dp,
                modifier = Modifier.fillMaxWidth(),
                onClick = onTakePhoto
            )
            PlainSecondaryButton(
                text = "Choose from Gallery",
                height = 44.dp,
                modifier = Modifier.fillMaxWidth(),
                onClick = onChooseGallery
            )
        }
    }
}

private fun createTempReceiptUri(context: Context): Uri {
    val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
    val photoFile = File(receiptsDir, "receipt_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        photoFile
    )
}
