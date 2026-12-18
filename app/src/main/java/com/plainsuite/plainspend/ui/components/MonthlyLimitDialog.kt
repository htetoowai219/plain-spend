package com.plainsuite.plainspend.ui.components

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.input.KeyboardType
import com.plainsuite.plainspend.ui.theme.PlainSpacing
import com.plainsuite.plainspend.ui.theme.PlainTheme
import com.plainsuite.plainspend.util.AmountFormatter

@Composable
fun MonthlyLimitDialog(
    currentLimit: Double?,
    currencyUnit: String,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
    onClear: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    var input by rememberSaveable(currentLimit) {
        mutableStateOf(currentLimit?.let { AmountFormatter.toEditableRaw(it) } ?: "")
    }
    val validLimit = input.replace(",", "").trim().toDoubleOrNull()
        ?.takeIf { it.isFinite() && it > 0.0 }
    val canSave = validLimit != null

    PlainFlatDialog(onDismissRequest = onDismiss) {
        Text(
            text = "Monthly Spending Limit",
            style = typography.titleMd,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(PlainSpacing.xs))
        Text(
            text = "Turns warning amber at 85% ($currencyUnit)",
            style = typography.bodySm,
            color = colors.mutedText
        )

        Spacer(modifier = Modifier.height(PlainSpacing.lg))

        PlainTextField(
            value = input,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() || it == '.' }
                if (filtered.count { it == '.' } <= 1) {
                    input = filtered
                }
            },
            placeholder = "e.g. 400000",
            textStyle = typography.monoMd,
            keyboardType = KeyboardType.Decimal,
            onImeAction = {
                if (validLimit != null) {
                    onSave(validLimit)
                }
            }
        )

        Spacer(modifier = Modifier.height(PlainSpacing.lg))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentLimit != null) {
                PlainSecondaryButton(
                    text = "Clear",
                    onClick = onClear
                )
            } else {
                Spacer(modifier = Modifier)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                PlainSecondaryButton(
                    text = "Cancel",
                    onClick = onDismiss
                )
                PlainPrimaryButton(
                    text = "Save",
                    enabled = canSave,
                    height = PlainSpacing.xxl + PlainSpacing.md,
                    onClick = {
                        if (validLimit != null) {
                            onSave(validLimit)
                        }
                    }
                )
            }
        }
    }
}
