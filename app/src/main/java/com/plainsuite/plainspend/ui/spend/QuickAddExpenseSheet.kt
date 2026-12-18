package com.plainsuite.plainspend.ui.spend

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.plainsuite.plainspend.data.local.entity.ExpenseEntity
import com.plainsuite.plainspend.data.model.ExpenseCategory
import com.plainsuite.plainspend.ui.components.PlainFilterPill
import com.plainsuite.plainspend.ui.components.PlainModalSheet
import com.plainsuite.plainspend.ui.components.PlainMonospaceKeypad
import com.plainsuite.plainspend.ui.components.PlainPrimaryButton
import com.plainsuite.plainspend.ui.components.PlainSecondaryButton
import com.plainsuite.plainspend.ui.components.PlainTextField
import com.plainsuite.plainspend.ui.theme.PlainSpacing
import com.plainsuite.plainspend.ui.theme.PlainTheme
import com.plainsuite.plainspend.util.AmountFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAddExpenseSheet(
    currencyUnit: String,
    initialExpense: ExpenseEntity? = null,
    onDismiss: () -> Unit,
    onSave: (amount: Double, category: ExpenseCategory, note: String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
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
            if (initialExpense != null) ExpenseCategory.fromLabel(initialExpense.category).name
            else ExpenseCategory.FOOD.name
        )
    }
    var note by rememberSaveable(initialExpense?.id) {
        mutableStateOf(initialExpense?.note.orEmpty())
    }

    val selectedCategory = ExpenseCategory.valueOf(selectedCategoryName)
    val parsedAmount = rawAmount.toDoubleOrNull() ?: 0.0
    val canSave = parsedAmount > 0.0

    PlainModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.lg)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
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
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
            ) {
                ExpenseCategory.entries.forEach { category ->
                    PlainFilterPill(
                        label = category.label,
                        selected = category == selectedCategory,
                        onClick = { selectedCategoryName = category.name }
                    )
                }
            }

            PlainTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = "Add a note (optional)...",
                onImeAction = {
                    if (canSave) {
                        onSave(parsedAmount, selectedCategory, note)
                    }
                }
            )

            PlainMonospaceKeypad(
                onKeyPress = { key ->
                    rawAmount = AmountFormatter.appendKeypadKey(rawAmount, key)
                }
            )

            if (initialExpense != null && onDelete != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
                ) {
                    PlainSecondaryButton(
                        text = "Delete",
                        height = PlainSpacing.xxl + PlainSpacing.lg,
                        onClick = onDelete
                    )
                    PlainPrimaryButton(
                        text = "Save Changes",
                        enabled = canSave,
                        modifier = Modifier.weight(1f),
                        onClick = { onSave(parsedAmount, selectedCategory, note) }
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(PlainSpacing.xs))
                PlainPrimaryButton(
                    text = "Save Expense",
                    enabled = canSave,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSave(parsedAmount, selectedCategory, note) }
                )
            }
        }
    }
}
