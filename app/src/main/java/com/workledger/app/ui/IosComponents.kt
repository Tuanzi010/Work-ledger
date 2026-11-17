package com.workledger.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosFillSecondary
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.LocalReduceMotion
import com.workledger.app.ui.theme.SnackbarBackground
import com.workledger.app.ui.theme.WorkLedgerMotion
import com.workledger.app.ui.theme.motionSpring
import com.workledger.app.ui.theme.motionTween
import com.workledger.app.ui.theme.WorkLedgerTokens
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun IosGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorkLedgerTokens.CardRadius),
        color = ElevatedBackground,
        contentColor = IosLabel,
    ) {
        Column(content = content)
    }
}

@Composable
fun IosDivider(
    startPadding: Dp = 16.dp,
    endPadding: Dp = 0.dp,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startPadding, end = endPadding)
            .height(0.5.dp)
            .background(IosSeparator.copy(alpha = 0.7f)),
    )
}

@Composable
fun IosSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    val stack = LocalWorkLedgerWindowSpec.current.stackSectionHeader
    if (stack) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = WorkLedgerTokens.SectionTitleGap),
        ) {
            Text(
                text = text,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { heading() },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = IosSecondaryLabel,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailing != null) {
                Text(
                    text = trailing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = WorkLedgerTokens.SectionTitleGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = IosSecondaryLabel,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailing != null) {
                Text(
                    text = trailing,
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .widthIn(max = 180.dp),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = IosSecondaryLabel,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun IosSheetHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String = "完成",
    actionEnabled: Boolean = true,
    onAction: () -> Unit,
) {
    val stack = LocalWorkLedgerWindowSpec.current.stackSectionHeader
    if (stack) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
                color = IosLabel,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                onClick = onAction,
                enabled = actionEnabled,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (actionEnabled) IosBlue else IosTertiaryLabel,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineLarge,
                    color = IosLabel,
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            TextButton(
                onClick = onAction,
                enabled = actionEnabled,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (actionEnabled) IosBlue else IosTertiaryLabel,
                )
            }
        }
    }
}

@Composable
fun <T> IosSegmentedControl(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionTag: ((T) -> String?)? = null,
    controlTag: String? = null,
) {
    if (options.isEmpty()) return

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    var rowWidthPx by remember { mutableIntStateOf(0) }
    val spacingPx = with(density) { 2.dp.toPx() }
    val cellWidthPx = if (rowWidthPx > 0) {
        (rowWidthPx - spacingPx * (options.size - 1)) / options.size
    } else {
        0f
    }
    val stepPx = if (cellWidthPx > 0f) cellWidthPx + spacingPx else 0f
    val maxOffsetPx = stepPx * (options.size - 1)
    val thumbOffset = remember { Animatable(0f) }
    var positioned by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragRaw by remember { mutableFloatStateOf(0f) }
    var hapticIndex by remember { mutableIntStateOf(selectedIndex) }
    val settleSpec = remember(reduceMotion) {
        motionSpring<Float>(
            reduceMotion = reduceMotion,
            dampingRatio = WorkLedgerMotion.SpringDampingRatio,
            stiffness = WorkLedgerMotion.SpringStiffness,
        )
    }
    val displayOffset = if (dragging) {
        dampedSegmentOffset(dragRaw, maxOffsetPx)
    } else if (!positioned && stepPx > 0f) {
        selectedIndex * stepPx
    } else {
        thumbOffset.value
    }
    val thumbCenter = displayOffset + cellWidthPx / 2f

    LaunchedEffect(selectedIndex, stepPx, reduceMotion) {
        if (stepPx <= 0f) return@LaunchedEffect
        val target = selectedIndex * stepPx
        if (!positioned) {
            thumbOffset.snapTo(target)
            positioned = true
        } else if (!dragging) {
            thumbOffset.animateTo(target, settleSpec)
        }
    }

    val dragState = rememberDraggableState { delta ->
        if (stepPx <= 0f) return@rememberDraggableState
        dragRaw += delta
        val preview = dampedSegmentOffset(dragRaw, maxOffsetPx)
        val nearest = (preview / stepPx)
            .roundToInt()
            .coerceIn(0, options.lastIndex)
        if (nearest != hapticIndex) {
            hapticIndex = nearest
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                controlTag?.let { tag -> Modifier.testTag(tag) } ?: Modifier,
            )
            .clip(RoundedCornerShape(9.dp))
            .background(IosFill)
            .padding(2.dp),
    ) {
        if (cellWidthPx > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset(displayOffset.roundToInt(), 0) }
                    .width(with(density) { cellWidthPx.toDp() })
                    // Match the 48dp segment row. The surrounding control has
                    // a 2dp inset, so the thumb now keeps the same 2dp gap on
                    // top, bottom, left and right instead of 5dp vertically.
                    .height(WorkLedgerTokens.TouchTarget)
                    .clip(RoundedCornerShape(7.dp))
                    .background(IosBlueSoft.copy(alpha = 0.95f))
                    .testTag("segmented_control_selection")
                    .border(
                        width = 0.5.dp,
                        color = IosBlue.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(7.dp),
                    ),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { rowWidthPx = it.width }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStarted = {
                        dragging = true
                        dragRaw = thumbOffset.value
                        hapticIndex = selectedIndex
                    },
                    onDragStopped = { velocity ->
                        if (stepPx > 0f) {
                            val current = dampedSegmentOffset(dragRaw, maxOffsetPx)
                            val projected = current + velocity * 0.06f
                            val targetIndex = (projected / stepPx)
                                .roundToInt()
                                .coerceIn(0, options.lastIndex)
                            dragging = false
                            thumbOffset.snapTo(current.coerceIn(0f, maxOffsetPx))
                            if (targetIndex != selectedIndex) {
                                onSelect(options[targetIndex])
                            } else {
                                thumbOffset.animateTo(
                                    targetValue = targetIndex * stepPx,
                                    animationSpec = settleSpec,
                                )
                            }
                        } else {
                            dragging = false
                        }
                    },
                )
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = option == selected
                val interactionSource = remember(option) { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val pressScale by animateFloatAsState(
                    targetValue = if (pressed) WorkLedgerMotion.PressScale else 1f,
                    animationSpec = motionTween(
                        durationMillis = WorkLedgerMotion.InstantMillis,
                        reduceMotion = reduceMotion,
                    ),
                    label = "segment-press-$index",
                )
                val segmentCenter = index * stepPx + cellWidthPx / 2f
                val selection = if (stepPx > 0f) {
                    (1f - abs(thumbCenter - segmentCenter) / stepPx)
                        .coerceIn(0f, 1f)
                } else if (isSelected) {
                    1f
                } else {
                    0f
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = WorkLedgerTokens.TouchTarget)
                        .then(
                            optionTag?.invoke(option)?.let { tag -> Modifier.testTag(tag) }
                                ?: Modifier,
                        )
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .clip(RoundedCornerShape(7.dp))
                        .selectable(
                            selected = isSelected,
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) },
                        )
                        .semantics {
                            stateDescription = if (isSelected) "已选中" else "未选中"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.labelMedium,
                        color = lerp(IosSecondaryLabel, IosBlue, selection),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun dampedSegmentOffset(raw: Float, max: Float): Float = when {
    raw < 0f -> raw * 0.32f
    raw > max -> max + (raw - max) * 0.32f
    else -> raw
}

/**
 * 选择按钮。保持调用方原有形状，只负责平滑的颜色过渡与按压缩放，
 * 不绘制 ripple，避免点击时出现一块生硬的方框高亮。
 */
@Composable
fun IosChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    role: Role = Role.RadioButton,
    onClickLabel: String? = null,
    selectedColor: Color = IosBlueSoft,
    selectedContentColor: Color = IosBlue,
    unselectedColor: Color = IosFillSecondary,
    unselectedContentColor: Color = IosSecondaryLabel,
    shape: Shape = CircleShape,
    minHeight: Dp = WorkLedgerTokens.TouchTarget,
    horizontalPadding: Dp = 12.dp,
    verticalPadding: Dp = 10.dp,
    textStyle: TextStyle = MaterialTheme.typography.labelMedium,
    /** 未选中时描一条细边，避免浅色底在白卡上完全看不见。 */
    outlineWhenUnselected: Boolean = false,
) {
    val reduceMotion = LocalReduceMotion.current
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) selectedColor else unselectedColor,
        animationSpec = motionTween(WorkLedgerMotion.FastMillis, reduceMotion),
        label = "choice-chip-background",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) selectedContentColor else unselectedContentColor,
        animationSpec = motionTween(WorkLedgerMotion.FastMillis, reduceMotion),
        label = "choice-chip-content",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) WorkLedgerMotion.PressScale else 1f,
        animationSpec = motionTween(WorkLedgerMotion.InstantMillis, reduceMotion),
        label = "choice-chip-press",
    )
    val effectiveMinHeight = maxOf(minHeight, WorkLedgerTokens.TouchTarget)

    Box(
        modifier = modifier
            .heightIn(min = effectiveMinHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(backgroundColor)
            .then(
                if (outlineWhenUnselected && !selected) {
                    Modifier.border(
                        width = 0.8.dp,
                        color = IosSeparator,
                        shape = shape,
                    )
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = onClickLabel,
                role = role,
                onClick = onClick,
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .semantics {
                this.selected = selected
                stateDescription = if (selected) "已选中" else "未选中"
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(
                horizontal = horizontalPadding,
                vertical = verticalPadding,
            ),
            style = textStyle,
            color = contentColor,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun IosStepper(
    valueLabel: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    decreaseEnabled: Boolean = true,
    increaseEnabled: Boolean = true,
    decreaseTag: String? = null,
    increaseTag: String? = null,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StepperButton(
            label = "−",
            description = "减少",
            enabled = decreaseEnabled,
            testTag = decreaseTag,
            onClick = onDecrease,
        )
        Text(
            text = valueLabel,
            modifier = Modifier.widthIn(min = 56.dp),
            style = MaterialTheme.typography.titleMedium,
            color = IosLabel,
            textAlign = TextAlign.Center,
        )
        StepperButton(
            label = "+",
            description = "增加",
            enabled = increaseEnabled,
            testTag = increaseTag,
            onClick = onIncrease,
        )
    }
}

@Composable
private fun StepperButton(
    label: String,
    description: String,
    enabled: Boolean,
    testTag: String?,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(WorkLedgerTokens.TouchTarget)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(IosFill),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                color = if (enabled) IosBlue else IosTertiaryLabel,
            )
        }
    }
}

@Composable
fun IosPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    containerColor: Color = IosBlue,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = WorkLedgerTokens.TouchTarget),
        shape = RoundedCornerShape(WorkLedgerTokens.ButtonRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White,
            disabledContainerColor = containerColor.copy(alpha = 0.3f),
            disabledContentColor = Color.White.copy(alpha = 0.7f),
        ),
        contentPadding = ButtonDefaults.ContentPadding,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = Color.White,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.size(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun IosAlertDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String = "取消",
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val miuix = LocalMiuixExperimentEnabled.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(min = 270.dp, max = 320.dp)
                .fillMaxWidth()
                .testTag("ledger_alert_dialog"),
            shape = RoundedCornerShape(if (miuix) 24.dp else 18.dp),
            color = ElevatedBackground,
            contentColor = IosLabel,
            shadowElevation = 24.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        color = IosLabel,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = message,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                        textAlign = TextAlign.Center,
                        lineHeight = 19.sp,
                    )
                }
                IosDivider(startPadding = 0.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = WorkLedgerTokens.TouchTarget),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = WorkLedgerTokens.TouchTarget)
                            .testTag("ledger_alert_dismiss")
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = dismissLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = IosBlue,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .heightIn(min = WorkLedgerTokens.TouchTarget)
                            .background(IosSeparator.copy(alpha = 0.7f)),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = WorkLedgerTokens.TouchTarget)
                            .testTag("ledger_alert_confirm")
                            .clickable(role = Role.Button, onClick = onConfirm)
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = confirmLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (destructive) IosRed else IosBlue,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IosSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
    ) { data ->
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("snackbar")
                .shadow(10.dp, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = SnackbarBackground,
            contentColor = Color.White,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(start = 16.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = data.visuals.message,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                )
                data.visuals.actionLabel?.let { actionLabel ->
                    TextButton(
                        onClick = { data.performAction() },
                        contentPadding = ButtonDefaults.TextButtonContentPadding,
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF64D2FF),
                        )
                    }
                }
                if (data.visuals.withDismissAction) {
                    Box(
                        modifier = Modifier
                            .size(WorkLedgerTokens.TouchTarget)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = { data.dismiss() })
                            .semantics { contentDescription = "关闭提示" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "×",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White.copy(alpha = 0.55f),
                        )
                    }
                }
            }
        }
    }
}
