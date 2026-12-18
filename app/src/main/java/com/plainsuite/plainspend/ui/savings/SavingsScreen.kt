package com.plainsuite.plainspend.ui.savings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainspend.data.local.entity.SavingsBucketEntity
import com.plainsuite.plainspend.ui.components.FormattedCurrencyText
import com.plainsuite.plainspend.ui.components.PlainCard
import com.plainsuite.plainspend.ui.components.PlainDivider
import com.plainsuite.plainspend.ui.components.PlainFlatDialog
import com.plainsuite.plainspend.ui.components.PlainIcons
import com.plainsuite.plainspend.ui.components.PlainModalSheet
import com.plainsuite.plainspend.ui.components.PlainMonospaceKeypad
import com.plainsuite.plainspend.ui.components.PlainPrimaryButton
import com.plainsuite.plainspend.ui.components.PlainProgressBar
import com.plainsuite.plainspend.ui.components.PlainSecondaryButton
import com.plainsuite.plainspend.ui.components.PlainTextField
import com.plainsuite.plainspend.ui.components.PlainTopBar
import com.plainsuite.plainspend.ui.theme.PlainShapes
import com.plainsuite.plainspend.ui.theme.PlainSpacing
import com.plainsuite.plainspend.ui.theme.PlainTheme
import com.plainsuite.plainspend.util.AmountFormatter

private data class BucketAdjustmentRequest(
    val bucket: SavingsBucketEntity,
    val isDeposit: Boolean
)

@Composable
fun SavingsScreen(
    viewModel: SavingsViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    var showNewBucketSheet by rememberSaveable { mutableStateOf(false) }
    var adjustmentRequest by remember { mutableStateOf<BucketAdjustmentRequest?>(null) }
    var editingBucket by remember { mutableStateOf<SavingsBucketEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        PlainTopBar(
            title = "Savings",
            actions = {
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(PlainShapes.md)
                        .background(colors.surface)
                        .border(1.dp, colors.border, PlainShapes.md)
                        .clickable(role = Role.Button) { showNewBucketSheet = true }
                        .padding(horizontal = PlainSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                ) {
                    Icon(
                        imageVector = PlainIcons.Plus,
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "New Bucket",
                        style = typography.labelMd,
                        color = colors.onSurface
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = PlainSpacing.pageMargin,
                end = PlainSpacing.pageMargin,
                bottom = PlainSpacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)
        ) {
            item(key = "total_saved_strip") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = PlainSpacing.lg),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Saved",
                            style = typography.bodySm,
                            color = colors.mutedText
                        )
                        FormattedCurrencyText(
                            amount = uiState.totalSaved,
                            currencyUnit = uiState.currencyUnit,
                            numberStyle = typography.monoHeroMobile,
                            unitStyle = typography.monoSm,
                            numberColor = colors.onBackground,
                            unitColor = colors.mutedText
                        )
                    }
                    PlainDivider()
                    Spacer(modifier = Modifier.height(PlainSpacing.md))
                }
            }

            if (uiState.buckets.isEmpty()) {
                item(key = "empty_buckets") {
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
                                text = "No savings buckets yet",
                                style = typography.titleMd,
                                color = colors.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Tap + New Bucket to start tracking a goal.",
                                style = typography.bodySm,
                                color = colors.mutedText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.buckets,
                    key = { it.id }
                ) { bucket ->
                    SavingsBucketCard(
                        bucket = bucket,
                        currencyUnit = uiState.currencyUnit,
                        onWithdraw = {
                            adjustmentRequest = BucketAdjustmentRequest(bucket, isDeposit = false)
                        },
                        onDeposit = {
                            adjustmentRequest = BucketAdjustmentRequest(bucket, isDeposit = true)
                        },
                        onClick = { editingBucket = bucket }
                    )
                }
            }
        }
    }

    if (showNewBucketSheet) {
        NewBucketSheet(
            currencyUnit = uiState.currencyUnit,
            onDismiss = { showNewBucketSheet = false },
            onCreate = { name, target ->
                viewModel.createBucket(name, target)
                showNewBucketSheet = false
            }
        )
    }

    adjustmentRequest?.let { request ->
        AdjustBucketSheet(
            bucket = request.bucket,
            isDeposit = request.isDeposit,
            currencyUnit = uiState.currencyUnit,
            onDismiss = { adjustmentRequest = null },
            onConfirm = { amount ->
                if (request.isDeposit) {
                    viewModel.deposit(request.bucket.id, amount)
                } else {
                    viewModel.withdraw(request.bucket.id, amount)
                }
                adjustmentRequest = null
            }
        )
    }

    editingBucket?.let { bucket ->
        EditBucketDialog(
            bucket = bucket,
            currencyUnit = uiState.currencyUnit,
            onDismiss = { editingBucket = null },
            onSave = { name, target ->
                viewModel.updateBucket(bucket.id, name, target)
                editingBucket = null
            },
            onDelete = {
                viewModel.deleteBucket(bucket.id)
                editingBucket = null
            }
        )
    }
}

@Composable
private fun SavingsBucketCard(
    bucket: SavingsBucketEntity,
    currencyUnit: String,
    onWithdraw: () -> Unit,
    onDeposit: () -> Unit,
    onClick: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val isCompleted = bucket.targetAmount > 0.0 && bucket.currentAmount >= bucket.targetAmount
    val progress = if (bucket.targetAmount > 0.0) {
        (bucket.currentAmount / bucket.targetAmount).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    PlainCard(
        borderColor = if (isCompleted) colors.primary else colors.border,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = PlainSpacing.md),
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
            ) {
                Text(
                    text = bucket.name,
                    style = typography.titleMd,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${AmountFormatter.formatNumber(bucket.currentAmount)} / ${
                        AmountFormatter.formatWithCurrency(bucket.targetAmount, currencyUnit)
                    }",
                    style = typography.monoSm,
                    color = if (isCompleted) colors.primary else colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                BucketActionSquareButton(
                    icon = PlainIcons.Minus,
                    contentDescription = "Withdraw from ${bucket.name}",
                    onClick = onWithdraw
                )
                BucketActionSquareButton(
                    icon = PlainIcons.Plus,
                    contentDescription = "Deposit to ${bucket.name}",
                    onClick = onDeposit
                )
            }
        }

        Spacer(modifier = Modifier.height(PlainSpacing.md))

        PlainProgressBar(
            progress = progress,
            height = 2.dp,
            fillColor = colors.primary
        )
    }
}

@Composable
private fun BucketActionSquareButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = PlainTheme.colors
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(PlainShapes.md)
            .background(colors.background)
            .border(1.dp, colors.border, PlainShapes.md)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.onSurface,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun NewBucketSheet(
    currencyUnit: String,
    onDismiss: () -> Unit,
    onCreate: (name: String, targetAmount: Double) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    var name by rememberSaveable { mutableStateOf("") }
    var rawTarget by rememberSaveable { mutableStateOf("0") }

    val parsedTarget = rawTarget.toDoubleOrNull() ?: 0.0
    val canCreate = name.isNotBlank() && parsedTarget > 0.0

    PlainModalSheet(
        onDismissRequest = onDismiss,
        footer = {
            PlainPrimaryButton(
                text = "Create Bucket",
                enabled = canCreate,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onCreate(name, parsedTarget) }
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)
        ) {
            Text(
                text = "New Bucket",
                style = typography.titleMd,
                color = colors.onSurface
            )

            PlainTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = "Bucket name (e.g. Emergency)"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
            ) {
                Text(
                    text = "Target Amount ($currencyUnit)",
                    style = typography.labelSm,
                    color = colors.mutedText
                )
                Text(
                    text = AmountFormatter.formatRawKeypadInput(rawTarget),
                    style = typography.monoHeroMobile,
                    color = colors.onSurface,
                    maxLines = 1
                )
            }

            PlainMonospaceKeypad(
                onKeyPress = { key ->
                    rawTarget = AmountFormatter.appendKeypadKey(rawTarget, key)
                }
            )
        }
    }
}

@Composable
private fun AdjustBucketSheet(
    bucket: SavingsBucketEntity,
    isDeposit: Boolean,
    currencyUnit: String,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    var rawAmount by rememberSaveable(bucket.id, isDeposit) { mutableStateOf("0") }
    val parsedAmount = rawAmount.toDoubleOrNull() ?: 0.0
    val canConfirm = parsedAmount > 0.0 && (isDeposit || bucket.currentAmount > 0.0)

    PlainModalSheet(
        onDismissRequest = onDismiss,
        footer = {
            PlainPrimaryButton(
                text = if (isDeposit) "Deposit" else "Withdraw",
                enabled = canConfirm,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onConfirm(parsedAmount) }
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
            ) {
                Text(
                    text = if (isDeposit) "Deposit to ${bucket.name}" else "Withdraw from ${bucket.name}",
                    style = typography.titleMd,
                    color = colors.onSurface
                )
                Text(
                    text = "Current: ${AmountFormatter.formatWithCurrency(bucket.currentAmount, currencyUnit)}",
                    style = typography.monoSm,
                    color = colors.mutedText
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
            ) {
                Text(
                    text = AmountFormatter.formatRawKeypadInput(rawAmount),
                    style = typography.monoHeroMobile,
                    color = if (isDeposit) colors.primary else colors.onSurface,
                    maxLines = 1
                )
                Text(
                    text = currencyUnit,
                    style = typography.monoSm,
                    color = colors.mutedText
                )
            }

            PlainMonospaceKeypad(
                onKeyPress = { key ->
                    rawAmount = AmountFormatter.appendKeypadKey(rawAmount, key)
                }
            )
        }
    }
}

@Composable
private fun EditBucketDialog(
    bucket: SavingsBucketEntity,
    currencyUnit: String,
    onDismiss: () -> Unit,
    onSave: (name: String, targetAmount: Double) -> Unit,
    onDelete: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    var name by rememberSaveable(bucket.id) { mutableStateOf(bucket.name) }
    var targetInput by rememberSaveable(bucket.id) {
        mutableStateOf(AmountFormatter.toEditableRaw(bucket.targetAmount))
    }

    val parsedTarget = targetInput.toDoubleOrNull()
    val canSave = name.isNotBlank() && parsedTarget != null && parsedTarget > 0.0

    PlainFlatDialog(onDismissRequest = onDismiss) {
        Text(
            text = "Edit Bucket",
            style = typography.titleMd,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(PlainSpacing.md))
        PlainTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = "Bucket name"
        )
        Spacer(modifier = Modifier.height(PlainSpacing.sm))
        PlainTextField(
            value = targetInput,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() || it == '.' }
                if (filtered.count { it == '.' } <= 1) {
                    targetInput = filtered
                }
            },
            placeholder = "Target ($currencyUnit)",
            textStyle = typography.monoMd,
            keyboardType = KeyboardType.Decimal
        )
        Spacer(modifier = Modifier.height(PlainSpacing.lg))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlainSecondaryButton(text = "Delete", onClick = onDelete)
            Row(horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                PlainSecondaryButton(text = "Cancel", onClick = onDismiss)
                PlainPrimaryButton(
                    text = "Save",
                    enabled = canSave,
                    height = 44.dp,
                    onClick = {
                        if (parsedTarget != null) {
                            onSave(name, parsedTarget)
                        }
                    }
                )
            }
        }
    }
}
