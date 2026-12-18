package com.plainsuite.plainspend.ui.components

import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.plainsuite.plainspend.data.model.ExpenseCategory
import com.plainsuite.plainspend.ui.theme.PlainMotion
import com.plainsuite.plainspend.ui.theme.PlainShapes
import com.plainsuite.plainspend.ui.theme.PlainSpacing
import com.plainsuite.plainspend.ui.theme.PlainTheme
import com.plainsuite.plainspend.util.AmountFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun PlainTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                start = PlainSpacing.pageMargin,
                end = PlainSpacing.pageMargin,
                top = PlainSpacing.xl,
                bottom = PlainSpacing.lg
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.md)
        ) {
            if (navigationIcon != null) {
                navigationIcon()
            }
            Text(
                text = title,
                style = typography.headlineMd,
                color = colors.onBackground
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs),
            content = actions
        )
    }
}

@Composable
fun PlainIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = PlainTheme.colors.mutedText,
    size: Dp = 36.dp,
    iconSize: Dp = 20.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(PlainShapes.md)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun PlainFab(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = PlainIcons.Plus
) {
    val colors = PlainTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        shape = PlainShapes.md,
        color = colors.actionSolid,
        contentColor = colors.onActionSolid,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun PlainCard(
    modifier: Modifier = Modifier,
    shape: Shape = PlainShapes.lg,
    borderColor: Color = PlainTheme.colors.border,
    backgroundColor: Color = PlainTheme.colors.surface,
    contentPadding: PaddingValues = PaddingValues(PlainSpacing.lg),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PlainTheme.colors
    Surface(
        modifier = modifier,
        shape = shape,
        color = backgroundColor,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        val columnModifier = if (onClick != null) {
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(contentPadding)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(contentPadding)
        }
        Column(modifier = columnModifier, content = content)
    }
}

@Composable
fun PlainFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.surface else colors.background,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "pillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.border,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "pillBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.mutedText,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "pillText"
    )

    Box(
        modifier = modifier
            .height(32.dp)
            .clip(PlainShapes.full)
            .background(bgColor)
            .border(1.dp, borderColor, PlainShapes.full)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = PlainSpacing.md),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = typography.labelMd,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun PlainDashedFilterPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val borderColor = colors.border

    Box(
        modifier = modifier
            .height(32.dp)
            .clip(PlainShapes.full)
            .background(colors.background)
            .drawBehind {
                val strokePx = 1.dp.toPx()
                val inset = strokePx / 2f
                val corner = size.height / 2f
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(
                        width = size.width - strokePx,
                        height = size.height - strokePx
                    ),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(
                        width = strokePx,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = PlainSpacing.md),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = typography.labelMd,
            color = colors.mutedText,
            maxLines = 1
        )
    }
}

@Composable
fun PlainPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 48.dp
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(height),
        shape = PlainShapes.md,
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.actionSolid,
            contentColor = colors.onActionSolid,
            disabledContainerColor = colors.border,
            disabledContentColor = colors.mutedText
        ),
        contentPadding = PaddingValues(horizontal = PlainSpacing.xl)
    ) {
        Text(text = text, style = typography.titleMd)
    }
}

@Composable
fun PlainSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(height),
        shape = PlainShapes.md,
        border = BorderStroke(1.dp, colors.border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surface,
            contentColor = colors.onSurface
        ),
        contentPadding = PaddingValues(horizontal = PlainSpacing.lg)
    ) {
        Text(text = text, style = typography.labelMd)
    }
}

@Composable
fun PlainProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 2.dp,
    fillColor: Color = PlainTheme.colors.primary,
    trackColor: Color = PlainTheme.colors.border
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(PlainShapes.full)
            .background(trackColor)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(PlainShapes.full)
                    .background(fillColor)
            )
        }
    }
}

@Composable
fun PlainDivider(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(PlainTheme.colors.border)
    )
}

@Composable
fun PlainTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = PlainTheme.typography.bodySm,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {},
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val colors = PlainTheme.colors
    var isFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) colors.primary else colors.border,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "textFieldBorder"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(PlainShapes.md)
            .background(colors.background)
            .border(1.dp, borderColor, PlainShapes.md)
            .padding(start = PlainSpacing.lg, end = if (trailingIcon != null) PlainSpacing.sm else PlainSpacing.lg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = textStyle,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = textStyle.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                visualTransformation = visualTransformation,
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = imeAction
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onImeAction() }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused }
            )
        }
        if (trailingIcon != null) {
            trailingIcon()
        }
    }
}

@Composable
fun PlainModalSheet(
    onDismissRequest: () -> Unit,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PlainTheme.colors
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 88.dp.toPx() }
    val dragOffsetY = remember { Animatable(0f) }
    var isVisible by remember { mutableStateOf(false) }
    var isDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    val triggerDismiss: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            scope.launch {
                isVisible = false
                delay(PlainMotion.SURFACE_EXIT_MS.toLong() + 10L)
                onDismissRequest()
            }
        }
    }

    val handleDragStop: (Float) -> Unit = { velocity ->
        if (dragOffsetY.value > dismissThresholdPx || velocity > 900f) {
            triggerDismiss()
        } else {
            scope.launch {
                dragOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = PlainMotion.STATE_CHANGE_MS,
                        easing = FastOutSlowInEasing
                    )
                )
            }
        }
    }

    val nestedScrollConnection = remember(dismissThresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && dragOffsetY.value > 0f && available.y < 0f) {
                    val next = (dragOffsetY.value + available.y).coerceAtLeast(0f)
                    val consumedY = next - dragOffsetY.value
                    scope.launch { dragOffsetY.snapTo(next) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    val next = (dragOffsetY.value + available.y).coerceAtLeast(0f)
                    scope.launch { dragOffsetY.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffsetY.value > 0f) {
                    handleDragStop(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    Dialog(
        onDismissRequest = triggerDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            if (window != null) {
                window.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                WindowCompat.setDecorFitsSystemWindows(window, false)
                window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                @Suppress("DEPRECATION")
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    window.attributes = window.attributes.apply {
                        fitInsetsTypes = 0
                    }
                }
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.isAppearanceLightStatusBars = !colors.isDark
                insetsController.isAppearanceLightNavigationBars = !colors.isDark
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(animationSpec = tween(PlainMotion.SCRIM_ENTER_MS)),
                exit = fadeOut(animationSpec = tween(PlainMotion.SCRIM_EXIT_MS))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background.copy(alpha = 0.90f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = triggerDismiss
                        )
                )
            }

            AnimatedVisibility(
                visible = isVisible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .statusBarsPadding(),
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(
                        durationMillis = PlainMotion.SURFACE_ENTER_MS,
                        easing = FastOutSlowInEasing
                    )
                ),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(
                        durationMillis = PlainMotion.SURFACE_EXIT_MS,
                        easing = FastOutLinearInEasing
                    )
                )
            ) {
                val sheetShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                val dragModifier = Modifier.draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        val next = (dragOffsetY.value + delta).coerceAtLeast(0f)
                        scope.launch { dragOffsetY.snapTo(next) }
                    },
                    onDragStopped = { velocity -> handleDragStop(velocity) }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .padding(top = PlainSpacing.sm)
                        .offset { IntOffset(0, dragOffsetY.value.roundToInt()) }
                        .clip(sheetShape)
                        .background(colors.surface)
                        .border(width = 1.dp, color = colors.border, shape = sheetShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .nestedScroll(nestedScrollConnection)
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(
                            horizontal = PlainSpacing.pageMargin,
                            vertical = PlainSpacing.md
                        )
                ) {
                    Box(
                        modifier = dragModifier
                            .fillMaxWidth()
                            .padding(vertical = PlainSpacing.xs),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(4.dp)
                                .clip(PlainShapes.full)
                                .background(colors.border)
                        )
                    }

                    Spacer(modifier = Modifier.height(PlainSpacing.sm))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        content = content
                    )

                    if (footer != null) {
                        Spacer(modifier = Modifier.height(PlainSpacing.md))
                        Column(
                            modifier = dragModifier.fillMaxWidth(),
                            content = footer
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlainFlatDialog(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PlainTheme.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            if (window != null) {
                window.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                WindowCompat.setDecorFitsSystemWindows(window, false)
                window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                @Suppress("DEPRECATION")
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    window.attributes = window.attributes.apply {
                        fitInsetsTypes = 0
                    }
                }
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.isAppearanceLightStatusBars = !colors.isDark
                insetsController.isAppearanceLightNavigationBars = !colors.isDark
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background.copy(alpha = 0.90f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(PlainSpacing.pageMargin),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .clip(PlainShapes.lg)
                    .background(colors.surface)
                    .border(1.dp, colors.border, PlainShapes.lg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(PlainSpacing.lg),
                content = content
            )
        }
    }
}

@Composable
fun PlainMonospaceKeypad(
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val rows = remember {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(".", "0", "BACKSPACE")
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(PlainShapes.md)
                            .background(colors.background)
                            .clickable(role = Role.Button) { onKeyPress(key) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (key == "BACKSPACE") {
                            Icon(
                                imageVector = PlainIcons.Backspace,
                                contentDescription = "Backspace",
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = key,
                                style = typography.monoTitle,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FormattedCurrencyText(
    amount: Double,
    currencyUnit: String,
    numberStyle: TextStyle,
    unitStyle: TextStyle,
    numberColor: Color = PlainTheme.colors.onSurface,
    unitColor: Color = PlainTheme.colors.mutedText,
    modifier: Modifier = Modifier,
    prefix: String = ""
) {
    val formatted = remember(amount) { AmountFormatter.formatNumber(amount) }
    CurrencyValueText(
        formattedValue = formatted,
        currencyUnit = currencyUnit,
        numberStyle = numberStyle,
        unitStyle = unitStyle,
        numberColor = numberColor,
        unitColor = unitColor,
        modifier = modifier,
        prefix = prefix
    )
}

@Composable
fun FormattedRawAmountText(
    rawAmount: String,
    currencyUnit: String,
    numberStyle: TextStyle,
    unitStyle: TextStyle,
    numberColor: Color = PlainTheme.colors.onSurface,
    unitColor: Color = PlainTheme.colors.mutedText,
    modifier: Modifier = Modifier
) {
    val formatted = remember(rawAmount) { AmountFormatter.formatRawKeypadInput(rawAmount) }
    CurrencyValueText(
        formattedValue = formatted,
        currencyUnit = currencyUnit,
        numberStyle = numberStyle,
        unitStyle = unitStyle,
        numberColor = numberColor,
        unitColor = unitColor,
        modifier = modifier
    )
}

@Composable
private fun CurrencyValueText(
    formattedValue: String,
    currencyUnit: String,
    numberStyle: TextStyle,
    unitStyle: TextStyle,
    numberColor: Color,
    unitColor: Color,
    modifier: Modifier = Modifier,
    prefix: String = ""
) {
    val annotated = remember(prefix, formattedValue, currencyUnit, numberColor, unitColor, unitStyle) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = numberColor)) {
                append(prefix)
                append(formattedValue)
            }
            append(" ")
            withStyle(
                SpanStyle(
                    color = unitColor,
                    fontSize = unitStyle.fontSize,
                    fontWeight = unitStyle.fontWeight,
                    fontFamily = unitStyle.fontFamily
                )
            ) {
                append(currencyUnit)
            }
        }
    }
    Text(
        text = annotated,
        style = numberStyle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

fun ExpenseCategory.iconVector(): ImageVector = when (this) {
    ExpenseCategory.COFFEE -> PlainIcons.Coffee
    ExpenseCategory.FOOD -> PlainIcons.Food
    ExpenseCategory.TRANSPORT -> PlainIcons.Transport
    ExpenseCategory.GROCERIES -> PlainIcons.Groceries
    ExpenseCategory.BILLS -> PlainIcons.Bills
    ExpenseCategory.MISC -> PlainIcons.Misc
}

fun categoryIconVector(categoryName: String): ImageVector =
    (ExpenseCategory.findDefaultOrNull(categoryName) ?: ExpenseCategory.MISC).iconVector()
