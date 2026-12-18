package com.plainsuite.plainspend.ui.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainspend.ui.components.FormattedCurrencyText
import com.plainsuite.plainspend.ui.components.PlainCard
import com.plainsuite.plainspend.ui.components.PlainIcons
import com.plainsuite.plainspend.ui.components.PlainProgressBar
import com.plainsuite.plainspend.ui.components.PlainTopBar
import com.plainsuite.plainspend.ui.theme.PlainShapes
import com.plainsuite.plainspend.ui.theme.PlainSpacing
import com.plainsuite.plainspend.ui.theme.PlainTheme
import com.plainsuite.plainspend.util.AmountFormatter
import kotlin.math.abs

@Composable
fun OverviewScreen(
    viewModel: OverviewViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        PlainTopBar(
            title = "Overview",
            actions = {
                MonthSwitcherPill(
                    monthLabel = uiState.monthLabel,
                    onPrevious = viewModel::previousMonth,
                    onNext = viewModel::nextMonth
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
                    bottom = PlainSpacing.xl
                ),
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.lg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.md)
            ) {
                PlainCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = "Total Spent",
                        style = typography.labelSm,
                        color = colors.mutedText
                    )
                    Spacer(modifier = Modifier.height(PlainSpacing.xs))
                    FormattedCurrencyText(
                        amount = uiState.totalSpent,
                        currencyUnit = uiState.currencyUnit,
                        numberStyle = typography.monoLg,
                        unitStyle = typography.monoSm,
                        numberColor = colors.onSurface,
                        unitColor = colors.mutedText
                    )
                }

                PlainCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = "Added to Savings",
                        style = typography.labelSm,
                        color = colors.mutedText
                    )
                    Spacer(modifier = Modifier.height(PlainSpacing.xs))
                    val isNegative = uiState.addedToSavings < 0.0
                    FormattedCurrencyText(
                        amount = abs(uiState.addedToSavings),
                        currencyUnit = uiState.currencyUnit,
                        numberStyle = typography.monoLg,
                        unitStyle = typography.monoSm,
                        numberColor = if (isNegative) colors.warning else colors.primary,
                        unitColor = colors.mutedText,
                        prefix = if (isNegative) "-" else ""
                    )
                }
            }

            PlainCard {
                Text(
                    text = "Category Breakdown",
                    style = typography.labelMd,
                    color = colors.mutedText
                )
                Spacer(modifier = Modifier.height(PlainSpacing.lg))

                if (uiState.breakdown.isEmpty()) {
                    Text(
                        text = "No expenses recorded for ${uiState.monthLabel}.",
                        style = typography.bodySm,
                        color = colors.mutedText
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.lg)) {
                        uiState.breakdown.forEach { item ->
                            CategoryBreakdownRow(
                                item = item,
                                currencyUnit = uiState.currencyUnit
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthSwitcherPill(
    monthLabel: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(PlainShapes.full)
            .background(colors.surface)
            .border(1.dp, colors.border, PlainShapes.full)
            .padding(horizontal = PlainSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(PlainShapes.full)
                .clickable(role = Role.Button, onClick = onPrevious),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = PlainIcons.ChevronLeft,
                contentDescription = "Previous month",
                tint = colors.mutedText,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = monthLabel,
            style = typography.monoSm,
            color = colors.onSurface,
            modifier = Modifier.padding(horizontal = PlainSpacing.xs)
        )
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(PlainShapes.full)
                .clickable(role = Role.Button, onClick = onNext),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = PlainIcons.ChevronRight,
                contentDescription = "Next month",
                tint = colors.mutedText,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun CategoryBreakdownRow(
    item: CategoryBreakdownItem,
    currencyUnit: String
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = item.category.label,
                style = typography.bodyMd,
                color = colors.onSurface
            )
            val rightText = buildAnnotatedString {
                withStyle(SpanStyle(color = colors.onSurface)) {
                    append(AmountFormatter.formatWithCurrency(item.amount, currencyUnit))
                }
                withStyle(SpanStyle(color = colors.mutedText)) {
                    append(" · ${item.percentage}%")
                }
            }
            Text(
                text = rightText,
                style = typography.monoSm
            )
        }

        PlainProgressBar(
            progress = item.fraction,
            height = 4.dp,
            fillColor = colors.primary
        )
    }
}
