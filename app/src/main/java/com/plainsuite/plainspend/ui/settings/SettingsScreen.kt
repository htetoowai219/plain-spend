package com.plainsuite.plainspend.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainspend.R
import com.plainsuite.plainspend.data.local.entity.CategoryEntity
import com.plainsuite.plainspend.data.portability.ExportFormat
import com.plainsuite.plainspend.data.preferences.PreferencesRepository
import com.plainsuite.plainspend.data.preferences.SmartEntryMode
import com.plainsuite.plainspend.ui.components.MonthlyLimitDialog
import com.plainsuite.plainspend.ui.components.PlainCard
import com.plainsuite.plainspend.ui.components.PlainDivider
import com.plainsuite.plainspend.ui.components.PlainFilterPill
import com.plainsuite.plainspend.ui.components.PlainFlatDialog
import com.plainsuite.plainspend.ui.components.PlainIconButton
import com.plainsuite.plainspend.ui.components.PlainIcons
import com.plainsuite.plainspend.ui.components.PlainPrimaryButton
import com.plainsuite.plainspend.ui.components.PlainSecondaryButton
import com.plainsuite.plainspend.ui.components.PlainTextField
import com.plainsuite.plainspend.ui.components.PlainTopBar
import com.plainsuite.plainspend.ui.theme.PlainMotion
import com.plainsuite.plainspend.ui.theme.PlainShapes
import com.plainsuite.plainspend.ui.theme.PlainSpacing
import com.plainsuite.plainspend.ui.theme.PlainTheme
import com.plainsuite.plainspend.util.AmountFormatter
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    var smartEntryExpanded by rememberSaveable { mutableStateOf(false) }
    var showCurrencyPicker by rememberSaveable { mutableStateOf(false) }
    var showLimitDialog by rememberSaveable { mutableStateOf(false) }
    var showCategoriesDialog by rememberSaveable { mutableStateOf(false) }
    var showExportFormatDialog by rememberSaveable { mutableStateOf(false) }
    var pendingExportFormat by rememberSaveable { mutableStateOf(ExportFormat.CSV) }

    var apiKeyInput by rememberSaveable(uiState.geminiApiKey) { mutableStateOf(uiState.geminiApiKey) }
    var showApiKeyText by rememberSaveable { mutableStateOf(false) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportRecords(context.contentResolver, uri, ExportFormat.CSV)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportRecords(context.contentResolver, uri, ExportFormat.JSON)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importRecords(context.contentResolver, uri)
        }
    }

    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            delay(3_000L)
            viewModel.clearSnackbar()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PlainTopBar(
                title = "Settings",
                navigationIcon = {
                    PlainIconButton(
                        icon = PlainIcons.Back,
                        contentDescription = "Back",
                        onClick = onNavigateBack
                    )
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = PlainSpacing.pageMargin,
                        end = PlainSpacing.pageMargin,
                        bottom = PlainSpacing.xxl
                    ),
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)
            ) {
                // App Identity Card
                PlainCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.lg)
                    ) {
                        Image(
                            painter = painterResource(
                                id = if (colors.isDark) {
                                    R.drawable.ic_app_icon_dark
                                } else {
                                    R.drawable.ic_app_icon_light
                                }
                            ),
                            contentDescription = "Plain Spend app icon",
                            modifier = Modifier.size(48.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                            Text(
                                text = "Plain Spend",
                                style = typography.titleMd,
                                color = colors.onSurface
                            )
                            Text(
                                text = "v0.1.1 · Plain Suite",
                                style = typography.monoSm,
                                color = colors.mutedText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(PlainSpacing.xs))

                // Theme Segmented Toggle
                PlainCard(
                    contentPadding = PaddingValues(
                        horizontal = PlainSpacing.lg,
                        vertical = PlainSpacing.md
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Theme",
                            style = typography.bodyMd,
                            color = colors.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .clip(PlainShapes.full)
                                .background(colors.background)
                                .border(1.dp, colors.border, PlainShapes.full)
                                .padding(PlainSpacing.xs),
                            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                        ) {
                            SegmentedPillOption(
                                label = "Dark",
                                selected = uiState.isDarkTheme,
                                onClick = { viewModel.setDarkTheme(true) }
                            )
                            SegmentedPillOption(
                                label = "Light",
                                selected = !uiState.isDarkTheme,
                                onClick = { viewModel.setDarkTheme(false) }
                            )
                        }
                    }
                }

                // Currency Unit Selector
                PlainCard(
                    contentPadding = PaddingValues(
                        horizontal = PlainSpacing.lg,
                        vertical = PlainSpacing.md
                    ),
                    onClick = { showCurrencyPicker = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Currency Unit",
                            style = typography.bodyMd,
                            color = colors.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(PlainShapes.full)
                                .background(colors.background)
                                .border(1.dp, colors.border, PlainShapes.full)
                                .padding(horizontal = PlainSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                        ) {
                            Text(
                                text = uiState.currencyUnit,
                                style = typography.monoSm,
                                color = colors.onSurface
                            )
                            Icon(
                                imageVector = PlainIcons.ChevronDown,
                                contentDescription = "Select currency unit",
                                tint = colors.mutedText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Collapsible Smart Entry Card (folded by default)
                val chevronRotation by animateFloatAsState(
                    targetValue = if (smartEntryExpanded) 180f else 0f,
                    animationSpec = tween(durationMillis = PlainMotion.STATE_CHANGE_MS),
                    label = "smartEntryChevron"
                )
                PlainCard(
                    modifier = Modifier.animateContentSize(
                        animationSpec = tween(durationMillis = PlainMotion.SURFACE_ENTER_MS)
                    ),
                    contentPadding = PaddingValues(
                        horizontal = PlainSpacing.lg,
                        vertical = PlainSpacing.md
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) {
                                smartEntryExpanded = !smartEntryExpanded
                            }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Smart Entry",
                            style = typography.bodyMd,
                            color = colors.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                        ) {
                            Text(
                                text = uiState.smartEntryMode.label,
                                style = typography.monoSm,
                                color = if (uiState.smartEntryMode == SmartEntryMode.OFF) {
                                    colors.mutedText
                                } else {
                                    colors.primary
                                }
                            )
                            Icon(
                                imageVector = PlainIcons.ChevronDown,
                                contentDescription = if (smartEntryExpanded) "Collapse Smart Entry" else "Expand Smart Entry",
                                tint = colors.mutedText,
                                modifier = Modifier
                                    .size(16.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                    }

                    if (smartEntryExpanded) {
                        Spacer(modifier = Modifier.height(PlainSpacing.md))
                        PlainDivider()
                        Spacer(modifier = Modifier.height(PlainSpacing.md))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(PlainShapes.full)
                                .background(colors.background)
                                .border(1.dp, colors.border, PlainShapes.full)
                                .padding(PlainSpacing.xs),
                            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                        ) {
                            SmartEntryMode.entries.forEach { mode ->
                                Box(modifier = Modifier.weight(1f)) {
                                    SegmentedPillOption(
                                        label = mode.label,
                                        selected = uiState.smartEntryMode == mode,
                                        onClick = { viewModel.setSmartEntryMode(mode) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        if (uiState.smartEntryMode == SmartEntryMode.GEMINI) {
                            Spacer(modifier = Modifier.height(PlainSpacing.md))

                            PlainTextField(
                                value = apiKeyInput,
                                onValueChange = { apiKeyInput = it },
                                placeholder = "Gemini API key",
                                textStyle = typography.monoMd,
                                keyboardType = KeyboardType.Password,
                                visualTransformation = if (showApiKeyText) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                trailingIcon = {
                                    PlainIconButton(
                                        icon = if (showApiKeyText) PlainIcons.EyeOff else PlainIcons.Eye,
                                        contentDescription = if (showApiKeyText) "Hide API key" else "Show API key",
                                        onClick = { showApiKeyText = !showApiKeyText },
                                        size = 32.dp,
                                        iconSize = 18.dp
                                    )
                                },
                                onImeAction = {
                                    if (apiKeyInput.trim().isNotEmpty()) {
                                        viewModel.saveGeminiApiKey(apiKeyInput)
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(PlainSpacing.sm))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm, Alignment.End)
                            ) {
                                if (uiState.geminiApiKey.isNotBlank() || apiKeyInput.isNotEmpty()) {
                                    PlainSecondaryButton(
                                        text = "Clear",
                                        height = 40.dp,
                                        onClick = {
                                            apiKeyInput = ""
                                            viewModel.clearGeminiApiKey()
                                        }
                                    )
                                }
                                PlainPrimaryButton(
                                    text = "Save",
                                    enabled = apiKeyInput.trim().isNotEmpty() &&
                                        apiKeyInput.trim() != uiState.geminiApiKey,
                                    height = 40.dp,
                                    onClick = { viewModel.saveGeminiApiKey(apiKeyInput) }
                                )
                            }

                            Spacer(modifier = Modifier.height(PlainSpacing.md))
                            PlainDivider()
                            Spacer(modifier = Modifier.height(PlainSpacing.md))

                            Text(
                                text = "Model",
                                style = typography.labelSm,
                                color = colors.mutedText
                            )
                            Spacer(modifier = Modifier.height(PlainSpacing.sm))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
                            ) {
                                uiState.availableModels.forEach { model ->
                                    PlainFilterPill(
                                        label = model,
                                        selected = uiState.geminiModel == model,
                                        onClick = { viewModel.setGeminiModel(model) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Monthly Limit Row
                PlainCard(
                    contentPadding = PaddingValues(
                        horizontal = PlainSpacing.lg,
                        vertical = PlainSpacing.md
                    ),
                    onClick = { showLimitDialog = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Monthly Limit",
                            style = typography.bodyMd,
                            color = colors.onSurface
                        )
                        val limitBadge = uiState.monthlyLimit?.let {
                            AmountFormatter.formatWithCurrency(it, uiState.currencyUnit)
                        } ?: "Set"
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(PlainShapes.full)
                                .background(colors.background)
                                .border(1.dp, colors.border, PlainShapes.full)
                                .padding(horizontal = PlainSpacing.md),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = limitBadge,
                                style = if (uiState.monthlyLimit != null) typography.monoSm else typography.labelMd,
                                color = colors.onSurface
                            )
                        }
                    }
                }

                // Categories Row
                PlainCard(
                    contentPadding = PaddingValues(
                        horizontal = PlainSpacing.lg,
                        vertical = PlainSpacing.md
                    ),
                    onClick = { showCategoriesDialog = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Categories",
                            style = typography.bodyMd,
                            color = colors.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(PlainShapes.full)
                                .background(colors.background)
                                .border(1.dp, colors.border, PlainShapes.full)
                                .padding(horizontal = PlainSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                        ) {
                            Text(
                                text = "${uiState.categories.size}",
                                style = typography.monoSm,
                                color = colors.onSurface
                            )
                            Icon(
                                imageVector = PlainIcons.ChevronRight,
                                contentDescription = "Manage categories",
                                tint = colors.mutedText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Export Records
                PlainCard(
                    contentPadding = PaddingValues(PlainSpacing.lg),
                    onClick = { showExportFormatDialog = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Export Records (.csv / .json)",
                            style = typography.bodyMd,
                            color = colors.onSurface
                        )
                        Icon(
                            imageVector = PlainIcons.Export,
                            contentDescription = "Export records",
                            tint = colors.mutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Import Records
                PlainCard(
                    contentPadding = PaddingValues(PlainSpacing.lg),
                    onClick = {
                        importLauncher.launch(
                            arrayOf(
                                "text/csv",
                                "text/comma-separated-values",
                                "application/json",
                                "text/plain",
                                "application/octet-stream"
                            )
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Import Records (.csv / .json)",
                            style = typography.bodyMd,
                            color = colors.onSurface
                        )
                        Icon(
                            imageVector = PlainIcons.Import,
                            contentDescription = "Import records",
                            tint = colors.mutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = snackbarMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = PlainSpacing.pageMargin, vertical = PlainSpacing.lg)
        ) {
            PlainCard(
                borderColor = colors.primary,
                contentPadding = PaddingValues(
                    horizontal = PlainSpacing.lg,
                    vertical = PlainSpacing.md
                ),
                onClick = viewModel::clearSnackbar
            ) {
                Text(
                    text = snackbarMessage.orEmpty(),
                    style = typography.monoSm,
                    color = colors.primary
                )
            }
        }
    }

    if (showCurrencyPicker) {
        CurrencyPickerDialog(
            currentCurrency = uiState.currencyUnit,
            onDismiss = { showCurrencyPicker = false },
            onSelect = { selected ->
                viewModel.setCurrencyUnit(selected)
                showCurrencyPicker = false
            }
        )
    }

    if (showLimitDialog) {
        MonthlyLimitDialog(
            currentLimit = uiState.monthlyLimit,
            currencyUnit = uiState.currencyUnit,
            onDismiss = { showLimitDialog = false },
            onSave = { limit ->
                viewModel.setMonthlyLimit(limit)
                showLimitDialog = false
            },
            onClear = {
                viewModel.setMonthlyLimit(null)
                showLimitDialog = false
            }
        )
    }

    if (showCategoriesDialog) {
        ManageCategoriesDialog(
            categories = uiState.categories,
            onDismiss = { showCategoriesDialog = false },
            onAddCategory = viewModel::addCategory,
            onDeleteCategory = viewModel::deleteCustomCategory
        )
    }

    if (showExportFormatDialog) {
        ExportFormatDialog(
            selected = pendingExportFormat,
            onSelectFormat = { pendingExportFormat = it },
            onDismiss = { showExportFormatDialog = false },
            onConfirm = { format ->
                showExportFormatDialog = false
                when (format) {
                    ExportFormat.CSV -> exportCsvLauncher.launch("plain-spend-records.csv")
                    ExportFormat.JSON -> exportJsonLauncher.launch("plain-spend-records.json")
                }
            }
        )
    }
}

@Composable
private fun SegmentedPillOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Box(
        modifier = modifier
            .height(28.dp)
            .clip(PlainShapes.full)
            .background(if (selected) colors.surface else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.dp, colors.primary, PlainShapes.full)
                else Modifier
            )
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = PlainSpacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = typography.labelMd,
            color = if (selected) colors.onSurface else colors.mutedText,
            maxLines = 1
        )
    }
}

@Composable
private fun ManageCategoriesDialog(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    var newCategoryInput by rememberSaveable { mutableStateOf("") }
    val trimmed = newCategoryInput.trim().replace(Regex("\\s+"), " ")
    val canAdd = trimmed.isNotEmpty()

    PlainFlatDialog(onDismissRequest = onDismiss) {
        Text(
            text = "Categories",
            style = typography.titleMd,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(PlainSpacing.md))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlainTextField(
                value = newCategoryInput,
                onValueChange = { newCategoryInput = it.take(24) },
                placeholder = "New category name",
                modifier = Modifier.weight(1f),
                onImeAction = {
                    if (canAdd) {
                        onAddCategory(trimmed)
                        newCategoryInput = ""
                    }
                }
            )
            PlainPrimaryButton(
                text = "Add",
                enabled = canAdd,
                height = 44.dp,
                onClick = {
                    onAddCategory(trimmed)
                    newCategoryInput = ""
                }
            )
        }

        Spacer(modifier = Modifier.height(PlainSpacing.md))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp)
                .verticalScroll(rememberScrollState())
        ) {
            PlainDivider()
            categories.forEach { category ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = PlainSpacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = category.name,
                        style = typography.bodyMd,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (category.isDefault) {
                        Text(
                            text = "Default",
                            style = typography.monoSm,
                            color = colors.mutedText
                        )
                    } else {
                        PlainIconButton(
                            icon = PlainIcons.Trash,
                            contentDescription = "Delete ${category.name}",
                            onClick = { onDeleteCategory(category) },
                            size = 32.dp,
                            iconSize = 18.dp
                        )
                    }
                }
                PlainDivider()
            }
        }

        Spacer(modifier = Modifier.height(PlainSpacing.md))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            PlainSecondaryButton(text = "Done", onClick = onDismiss)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrencyPickerDialog(
    currentCurrency: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    var customInput by rememberSaveable(currentCurrency) { mutableStateOf(currentCurrency) }

    PlainFlatDialog(onDismissRequest = onDismiss) {
        Text(
            text = "Currency Unit",
            style = typography.titleMd,
            color = colors.onSurface
        )

        Spacer(modifier = Modifier.height(PlainSpacing.md))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
        ) {
            PreferencesRepository.COMMON_CURRENCIES.forEach { code ->
                PlainFilterPill(
                    label = code,
                    selected = customInput.trim().equals(code, ignoreCase = true),
                    onClick = { customInput = code }
                )
            }
        }

        Spacer(modifier = Modifier.height(PlainSpacing.md))

        PlainTextField(
            value = customInput,
            onValueChange = { raw ->
                customInput = raw.filter { !it.isWhitespace() }.take(8).uppercase()
            },
            placeholder = "Custom code (e.g. MMK, USD)",
            textStyle = typography.monoMd,
            onImeAction = {
                if (customInput.isNotBlank()) {
                    onSelect(customInput)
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
                text = "Apply",
                enabled = customInput.isNotBlank(),
                height = 44.dp,
                onClick = { onSelect(customInput) }
            )
        }
    }
}

@Composable
private fun ExportFormatDialog(
    selected: ExportFormat,
    onSelectFormat: (ExportFormat) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (ExportFormat) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    PlainFlatDialog(onDismissRequest = onDismiss) {
        Text(
            text = "Export Format",
            style = typography.titleMd,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(PlainSpacing.md))

        Row(horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
            PlainFilterPill(
                label = ".csv",
                selected = selected == ExportFormat.CSV,
                onClick = { onSelectFormat(ExportFormat.CSV) }
            )
            PlainFilterPill(
                label = ".json",
                selected = selected == ExportFormat.JSON,
                onClick = { onSelectFormat(ExportFormat.JSON) }
            )
        }

        Spacer(modifier = Modifier.height(PlainSpacing.lg))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm, Alignment.End)
        ) {
            PlainSecondaryButton(text = "Cancel", onClick = onDismiss)
            PlainPrimaryButton(
                text = "Continue",
                height = 44.dp,
                onClick = { onConfirm(selected) }
            )
        }
    }
}
