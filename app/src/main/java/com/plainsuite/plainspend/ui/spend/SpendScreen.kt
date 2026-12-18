package com.plainsuite.plainspend.ui.spend

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainspend.data.local.entity.ExpenseEntity
import com.plainsuite.plainspend.data.model.ExpenseCategory
import com.plainsuite.plainspend.ui.components.FormattedCurrencyText
import com.plainsuite.plainspend.ui.components.MonthlyLimitDialog
import com.plainsuite.plainspend.ui.components.PlainCard
import com.plainsuite.plainspend.ui.components.PlainDivider
import com.plainsuite.plainspend.ui.components.PlainFab
import com.plainsuite.plainspend.ui.components.PlainFlatDialog
import com.plainsuite.plainspend.ui.components.PlainIconButton
import com.plainsuite.plainspend.ui.components.PlainIcons
import com.plainsuite.plainspend.ui.components.PlainPrimaryButton
import com.plainsuite.plainspend.ui.components.PlainProgressBar
import com.plainsuite.plainspend.ui.components.PlainSecondaryButton
import com.plainsuite.plainspend.ui.components.PlainTopBar
import com.plainsuite.plainspend.ui.components.categoryIconVector
import com.plainsuite.plainspend.ui.theme.PlainSpacing
import com.plainsuite.plainspend.ui.theme.PlainTheme
import com.plainsuite.plainspend.util.AmountFormatter

@Composable
fun SpendScreen(
    viewModel: SpendViewModel,
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    var showQuickAdd by rememberSaveable { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var actionTargetExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showLimitDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshCurrentMonth()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PlainTopBar(
                title = uiState.monthTitle,
                actions = {
                    PlainIconButton(
                        icon = PlainIcons.Settings,
                        contentDescription = "Settings",
                        onClick = onNavigateSettings
                    )
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = PlainSpacing.pageMargin,
                    end = PlainSpacing.pageMargin,
                    bottom = 88.dp
                )
            ) {
                item(key = "hero_summary") {
                    HeroSummaryCard(
                        totalSpent = uiState.totalSpent,
                        monthlyLimit = uiState.monthlyLimit,
                        progress = uiState.budgetProgress,
                        isWarning = uiState.isWarningThreshold,
                        currencyUnit = uiState.currencyUnit,
                        onEditLimit = { showLimitDialog = true }
                    )
                    Spacer(modifier = Modifier.height(PlainSpacing.xl))
                }

                if (uiState.groupedExpenses.isEmpty()) {
                    item(key = "empty_state") {
                        PlainCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(PlainSpacing.xl)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                            ) {
                                Text(
                                    text = "No expenses this month",
                                    style = typography.titleMd,
                                    color = colors.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Tap + to record an expense.",
                                    style = typography.bodySm,
                                    color = colors.mutedText,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.groupedExpenses,
                        key = { it.date.toString() }
                    ) { group ->
                        ExpenseDayGroupSection(
                            group = group,
                            currencyUnit = uiState.currencyUnit,
                            onTapExpense = { editingExpense = it },
                            onLongPressExpense = { actionTargetExpense = it }
                        )
                        Spacer(modifier = Modifier.height(PlainSpacing.lg))
                    }
                }
            }
        }

        PlainFab(
            onClick = {
                viewModel.resetAiState()
                showQuickAdd = true
            },
            contentDescription = "Add expense",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = PlainSpacing.pageMargin, bottom = PlainSpacing.lg)
        )
    }

    if (showQuickAdd) {
        QuickAddExpenseSheet(
            currencyUnit = uiState.currencyUnit,
            categories = uiState.categories,
            showAiEntryButtons = uiState.showAiEntryButtons,
            smartEntryMode = uiState.smartEntryMode,
            aiState = aiState,
            onDismiss = {
                viewModel.resetAiState()
                showQuickAdd = false
            },
            onAddCategory = viewModel::addCustomCategory,
            onScanReceiptUri = { uri -> viewModel.scanReceipt(context.contentResolver, uri) },
            onToggleVoiceRecording = { viewModel.toggleVoiceRecording(context.contentResolver) },
            onVoicePermissionDenied = viewModel::onVoicePermissionDenied,
            onClearAiError = viewModel::clearAiError,
            onDisposeSheet = viewModel::resetAiState,
            onSave = { amount, categoryName, note, timestamp ->
                viewModel.addExpense(amount, categoryName, note, timestamp)
                viewModel.resetAiState()
                showQuickAdd = false
            }
        )
    }

    editingExpense?.let { expense ->
        QuickAddExpenseSheet(
            currencyUnit = uiState.currencyUnit,
            categories = uiState.categories,
            showAiEntryButtons = uiState.showAiEntryButtons,
            smartEntryMode = uiState.smartEntryMode,
            aiState = aiState,
            initialExpense = expense,
            onDismiss = {
                viewModel.resetAiState()
                editingExpense = null
            },
            onAddCategory = viewModel::addCustomCategory,
            onScanReceiptUri = { uri -> viewModel.scanReceipt(context.contentResolver, uri) },
            onToggleVoiceRecording = { viewModel.toggleVoiceRecording(context.contentResolver) },
            onVoicePermissionDenied = viewModel::onVoicePermissionDenied,
            onClearAiError = viewModel::clearAiError,
            onDisposeSheet = viewModel::resetAiState,
            onSave = { amount, categoryName, note, timestamp ->
                viewModel.updateExpense(
                    id = expense.id,
                    amount = amount,
                    categoryName = categoryName,
                    note = note,
                    timestamp = timestamp
                )
                viewModel.resetAiState()
                editingExpense = null
            },
            onDelete = {
                viewModel.deleteExpense(expense.id)
                viewModel.resetAiState()
                editingExpense = null
            }
        )
    }

    actionTargetExpense?.let { expense ->
        ExpenseActionDialog(
            expense = expense,
            currencyUnit = uiState.currencyUnit,
            onDismiss = { actionTargetExpense = null },
            onEdit = {
                actionTargetExpense = null
                editingExpense = expense
            },
            onDelete = {
                viewModel.deleteExpense(expense.id)
                actionTargetExpense = null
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
}

@Composable
private fun HeroSummaryCard(
    totalSpent: Double,
    monthlyLimit: Double?,
    progress: Float,
    isWarning: Boolean,
    currencyUnit: String,
    onEditLimit: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    PlainCard {
        Text(
            text = "Spent this month",
            style = typography.labelSm,
            color = colors.mutedText
        )
        Spacer(modifier = Modifier.height(PlainSpacing.sm))
        FormattedCurrencyText(
            amount = totalSpent,
            currencyUnit = currencyUnit,
            numberStyle = typography.monoHeroMobile,
            unitStyle = typography.monoSm,
            numberColor = colors.onSurface,
            unitColor = colors.mutedText
        )
        Spacer(modifier = Modifier.height(PlainSpacing.md))
        PlainProgressBar(
            progress = progress,
            height = 2.dp,
            fillColor = if (isWarning) colors.warning else colors.primary
        )
        Spacer(modifier = Modifier.height(PlainSpacing.sm))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            val captionText = if (monthlyLimit != null) {
                "of ${AmountFormatter.formatWithCurrency(monthlyLimit, currencyUnit)} limit"
            } else {
                "Set monthly limit"
            }
            Text(
                text = captionText,
                style = typography.monoSm,
                color = if (isWarning) colors.warning else colors.mutedText,
                modifier = Modifier
                    .clickable(onClick = onEditLimit)
                    .padding(vertical = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpenseDayGroupSection(
    group: ExpenseDayGroup,
    currencyUnit: String,
    onTapExpense: (ExpenseEntity) -> Unit,
    onLongPressExpense: (ExpenseEntity) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = group.headerLabel,
            style = typography.labelMd,
            color = colors.mutedText,
            modifier = Modifier.padding(bottom = PlainSpacing.sm)
        )
        PlainDivider()
        group.items.forEach { expense ->
            val categoryLabel = ExpenseCategory.sanitizeLabel(expense.category)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = { onTapExpense(expense) },
                        onLongClick = { onLongPressExpense(expense) }
                    )
                    .padding(vertical = PlainSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = PlainSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PlainSpacing.md)
                ) {
                    Icon(
                        imageVector = categoryIconVector(categoryLabel),
                        contentDescription = null,
                        tint = colors.mutedText,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = categoryLabel,
                            style = typography.bodyMd,
                            color = colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (expense.note.isNotBlank()) {
                            Text(
                                text = expense.note,
                                style = typography.bodySm,
                                color = colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                FormattedCurrencyText(
                    amount = expense.amount,
                    currencyUnit = currencyUnit,
                    numberStyle = typography.monoMd,
                    unitStyle = typography.monoSm,
                    numberColor = colors.onBackground,
                    unitColor = colors.mutedText
                )
            }
            PlainDivider()
        }
    }
}

@Composable
private fun ExpenseActionDialog(
    expense: ExpenseEntity,
    currencyUnit: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    PlainFlatDialog(onDismissRequest = onDismiss) {
        Text(
            text = expense.category,
            style = typography.titleMd,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(PlainSpacing.xs))
        Text(
            text = AmountFormatter.formatWithCurrency(expense.amount, currencyUnit),
            style = typography.monoLg,
            color = colors.onSurface
        )
        if (expense.note.isNotBlank()) {
            Spacer(modifier = Modifier.height(PlainSpacing.xs))
            Text(
                text = expense.note,
                style = typography.bodySm,
                color = colors.mutedText
            )
        }
        Spacer(modifier = Modifier.height(PlainSpacing.lg))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm, Alignment.End)
        ) {
            PlainSecondaryButton(text = "Delete", onClick = onDelete)
            PlainPrimaryButton(
                text = "Edit",
                height = 44.dp,
                onClick = onEdit
            )
        }
    }
}
