package com.workledger.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.CalendarDayContext
import com.workledger.app.domain.CalendarMarkLevel
import com.workledger.app.domain.MonthSummary
import com.workledger.app.domain.RotationSlot
import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosIndigo
import com.workledger.app.ui.theme.IosIndigoSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.LocalLedgerDarkTheme
import com.workledger.app.ui.theme.LocalReduceMotion
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerMotion
import com.workledger.app.ui.theme.WorkLedgerTokens
import com.workledger.app.ui.theme.motionSpring
import com.workledger.app.ui.theme.motionTween
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.launch

@Composable
fun LedgerScreen(
    state: LedgerUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onOpenToday: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenProfiles: () -> Unit,
) {
    val scrollState = rememberScrollState()
    val pageHorizontal = LocalWorkLedgerWindowSpec.current
        .horizontalPagePaddingDp.dp
    val collapsed = rememberTopBarCollapsed(scrollState)
    val todayRecord = state.recordsByDate[state.today]
        ?: state.todayRecord
    val subtitle = RootTopBarCopy.record(
        selectedMonth = state.selectedMonth,
        today = YearMonth.from(state.today),
        todayRecord = todayRecord,
    )

    Column(modifier = Modifier.fillMaxSize().testTag("record_screen")) {
        WorkLedgerTopBar(
            title = "记时",
            subtitle = subtitle,
            collapsed = collapsed,
            testTag = "record_top_bar",
            trailing = {
                RecordDatePill(today = state.today)
            },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = pageHorizontal),
        ) {
            Spacer(Modifier.height(WorkLedgerTokens.TopBarToContent))
            RecordContextBar(
                name = state.activeProfile?.name ?: "我的工作",
                profileCount = state.profiles.size,
                month = state.selectedMonth,
                onOpenProfiles = onOpenProfiles,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
            )
            Spacer(Modifier.height(WorkLedgerTokens.CardGap))
            MonthStats(
                state = state,
                onTodayClick = onOpenToday,
                onOpenStatistics = onOpenStatistics,
            )
            Spacer(Modifier.height(WorkLedgerTokens.SectionGap))
            IosSectionHeader(text = "本月日历")
            CalendarCard(
                state = state,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onDateSelected = onDateSelected,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "浅色为轮班计划 · 记录只存本机",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = IosTertiaryLabel,
                textAlign = TextAlign.Center,
            )
            // 悬浮底栏会盖住页面底部，给内容留出可滚到胶囊上方的空间。
            Spacer(Modifier.height(WorkLedgerTokens.BottomContentInset))
        }
    }
}

@Composable
internal fun RecordContextBar(
    name: String,
    profileCount: Int,
    month: YearMonth,
    onOpenProfiles: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    val stack = LocalWorkLedgerWindowSpec.current.stackRecordContextBar
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("record_context_bar"),
        shape = RoundedCornerShape(16.dp),
        color = ElevatedBackground,
        border = BorderStroke(0.5.dp, IosSeparator.copy(alpha = 0.38f)),
    ) {
        if (stack) {
            Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                CurrentWorkSelector(
                    modifier = Modifier.fillMaxWidth(),
                    name = name,
                    profileCount = profileCount,
                    onOpenProfiles = onOpenProfiles,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(IosSeparator.copy(alpha = 0.5f)),
                )
                MonthSelector(
                    modifier = Modifier.fillMaxWidth(),
                    month = month,
                    expandLabel = true,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                )
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CurrentWorkSelector(
                    modifier = Modifier.weight(1f),
                    name = name,
                    profileCount = profileCount,
                    onOpenProfiles = onOpenProfiles,
                )
                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .height(24.dp)
                        .background(IosSeparator.copy(alpha = 0.65f)),
                )
                MonthSelector(
                    modifier = Modifier.padding(start = 4.dp),
                    month = month,
                    expandLabel = false,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                )
            }
        }
    }
}

@Composable
private fun CurrentWorkSelector(
    modifier: Modifier,
    name: String,
    profileCount: Int,
    onOpenProfiles: () -> Unit,
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("record_current_work")
            .clickable(
                role = Role.Button,
                onClickLabel = "切换工作档案",
                onClick = onOpenProfiles,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = "$name，$profileCount 份工作，打开工作档案"
            }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(IosBlueSoft, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "工",
                style = MaterialTheme.typography.labelMedium,
                color = IosBlue,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                modifier = Modifier.testTag("record_current_work_name"),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = IosLabel,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (profileCount > 1) {
                    "$profileCount 份工作 · 切换 ›"
                } else {
                    "当前工作 · 切换 ›"
                },
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MonthSelector(
    modifier: Modifier,
    month: YearMonth,
    expandLabel: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("record_month_header"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContextMonthArrow(
            symbol = "‹",
            description = "上一个月",
            onClick = onPreviousMonth,
        )
        Column(
            modifier = if (expandLabel) {
                Modifier.weight(1f)
            } else {
                Modifier.width(64.dp)
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = chineseMonth(month.monthValue),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = IosLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${month.year}年",
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ContextMonthArrow(
            symbol = "›",
            description = "下一个月",
            onClick = onNextMonth,
        )
    }
}

@Composable
private fun ContextMonthArrow(
    symbol: String,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleLarge,
            color = IosBlue,
        )
    }
}

@Composable
fun TodayActionBar(
    state: LedgerUiState,
    onClick: () -> Unit,
) {
    val viewingCurrentMonth = state.selectedMonth == YearMonth.from(state.today)
    val record = state.recordsByDate[state.today]?.takeIf { viewingCurrentMonth }
    val action = when {
        !viewingCurrentMonth -> "回到今天"
        record == null -> "今天记一笔"
        else -> "查看今天"
    }
    val detail = when {
        !viewingCurrentMonth -> "正在查看 ${state.selectedMonth.monthValue} 月"
        record?.status == DayStatus.WORKING ->
            "已记 ${WorkLedgerMath.formatHoursWithUnit(record.totalMinutes)} · ${record.shift.label}"

        record?.status == DayStatus.REST -> "今天休息"
        record?.status == DayStatus.LEAVE -> "今天请假"
        else -> "今天还没记"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 7.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("record_today")
                .clickable(role = Role.Button, onClickLabel = action, onClick = onClick),
            shape = RoundedCornerShape(18.dp),
            color = IosBlue,
            shadowElevation = 5.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(Color.White.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(19.dp)) {
                        drawTodayGlyph(Color.White)
                    }
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = action,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                    )
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.76f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "›",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White.copy(alpha = 0.82f),
                )
            }
        }
    }
}

@Composable
fun LedgerBottomBar(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
) {
    val tabs = MainTab.entries
    val glassProgress = rememberLiquidGlassProgress()
    val backgroundOpacity = rememberBottomBarBackgroundOpacity()
    val glassIntensity = rememberLiquidGlassIntensity()
    val standardGlass = LocalLiquidGlassRenderQuality.current ==
        LiquidGlassRenderQuality.STANDARD
    val darkTheme = LocalLedgerDarkTheme.current
    val effectiveBackgroundOpacity = effectiveSurfaceOpacity(
        configuredOpacity = backgroundOpacity,
        glassProgress = glassProgress,
    )
    val glassVisualProgress = glassProgress * glassIntensity
    val barShape = RoundedCornerShape(26.dp)
    val barBackgroundColor = ElevatedBackground.copy(
        alpha = effectiveBackgroundOpacity,
    )
    val bottomBarBrush = if (standardGlass) {
        liquidGlassBottomBarBrush(
            progress = glassProgress,
            intensity = glassIntensity,
            dark = darkTheme,
        )
    } else {
        null
    }
    val bottomFrostBrush = if (standardGlass) {
        liquidGlassFrostBrush(
            progress = glassProgress,
            intensity = glassIntensity,
            dark = darkTheme,
        )
    } else {
        null
    }
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val windowSpec = LocalWorkLedgerWindowSpec.current
    val itemHeight = windowSpec.bottomBarItemHeightDp.dp
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    var innerWidthDp by remember { mutableFloatStateOf(0f) }
    val cellWidthDp = BottomBarMetrics.cellWidth(innerWidthDp, tabs.size)
    val cellWidthPx = with(density) { cellWidthDp.dp.toPx() }
    val capsuleOffset = remember { Animatable(0f) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var hapticTarget by remember { mutableIntStateOf(selectedIndex) }
    var capsulePositioned by remember { mutableStateOf(false) }
    val settleSpec = remember(reduceMotion) {
        motionSpring<Float>(
            reduceMotion = reduceMotion,
            dampingRatio = WorkLedgerMotion.SpringDampingRatio,
            stiffness = 620f,
        )
    }

    LaunchedEffect(selectedIndex, cellWidthPx, dragging) {
        if (!dragging && cellWidthPx > 0f) {
            val target = selectedIndex * cellWidthPx
            if (!capsulePositioned) {
                capsuleOffset.snapTo(target)
                capsulePositioned = true
            } else {
                capsuleOffset.animateTo(
                    targetValue = target,
                    animationSpec = settleSpec,
                )
            }
        }
    }

    val dragState = rememberDraggableState { delta ->
        if (cellWidthPx > 0f) {
            dragOffsetPx = BottomBarMetrics.clampDragOffset(
                dragOffsetPx = dragOffsetPx + delta,
                currentIndex = selectedIndex,
                tabCount = tabs.size,
                cellWidthPx = cellWidthPx,
            )
            val target = BottomBarMetrics.targetIndex(
                offsetPx = selectedIndex * cellWidthPx + dragOffsetPx,
                cellWidthPx = cellWidthPx,
                tabCount = tabs.size,
                currentIndex = selectedIndex,
            )
            if (target != hapticTarget) {
                hapticTarget = target
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            scope.launch {
                capsuleOffset.snapTo(
                    BottomBarMetrics.capsuleOffset(
                        index = selectedIndex,
                        tabCount = tabs.size,
                        cellWidthPx = cellWidthPx,
                        dragOffsetPx = dragOffsetPx,
                    ),
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
            )
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.69f)
                .widthIn(min = 228.dp, max = 264.dp)
                .testTag("bottom_bar")
                .shadow(
                    elevation = (if (standardGlass) 7.dp else 2.dp) *
                        glassVisualProgress,
                    shape = barShape,
                    ambientColor = IosBlue.copy(alpha = 0.16f),
                    spotColor = Color.Black.copy(alpha = 0.10f),
                )
                .clip(barShape)
                .background(barBackgroundColor)
                .drawBehind {
                    if (
                        glassProgress > 0f &&
                        bottomBarBrush != null &&
                        bottomFrostBrush != null
                    ) {
                        drawRect(
                            brush = bottomBarBrush,
                        )
                        drawRect(
                            brush = bottomFrostBrush,
                        )
                    }
                }
                .border(
                    width = 0.5.dp + 0.5.dp * glassProgress,
                    color = androidx.compose.ui.graphics.lerp(
                        IosSeparator.copy(alpha = 0.38f),
                        liquidGlassBorderColor(darkTheme),
                        glassVisualProgress,
                    ),
                    shape = barShape,
                )
                .padding(horizontal = 6.dp, vertical = 5.dp)
                .onSizeChanged {
                    innerWidthDp = with(density) { it.width.toDp().value }
                },
        ) {
            // 白色胶囊底栏只占自身宽度；胶囊之外的左右留白完全透明，
            // 页面背景和滚动内容可以透出来，不会被整条灰色底栏截住。
            if (cellWidthDp > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset {
                            IntOffset(
                                x = capsuleOffset.value.toInt(),
                                y = 0,
                            )
                        }
                        .size(width = cellWidthDp.dp, height = itemHeight)
                        .testTag("bottom_bar_capsule")
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            IosBlueSoft.copy(
                                alpha = 0.18f + 0.77f * effectiveBackgroundOpacity,
                            ),
                        )
                        .drawBehind {
                            if (glassProgress > 0f && standardGlass) {
                                drawRect(
                                    brush = liquidGlassSelectionBrush(
                                        progress = glassProgress,
                                        intensity = glassIntensity,
                                        dark = darkTheme,
                                    ),
                                )
                                val highlight = liquidGlassHighlightColor(darkTheme)
                                drawRect(
                                    color = highlight.copy(
                                        alpha = 0.58f * glassVisualProgress,
                                    ),
                                    size = androidx.compose.ui.geometry.Size(
                                        width = size.width,
                                        height = 1.dp.toPx(),
                                    ),
                                )
                            }
                        },
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
                    .draggable(
                        state = dragState,
                        orientation = Orientation.Horizontal,
                        onDragStarted = {
                            dragging = true
                            dragOffsetPx = 0f
                            hapticTarget = selectedIndex
                        },
                        onDragStopped = { velocity ->
                            val target = BottomBarMetrics.settleTarget(
                                currentIndex = selectedIndex,
                                dragOffsetPx = dragOffsetPx,
                                cellWidthPx = cellWidthPx,
                                velocityPxPerSecond = velocity,
                                velocityThresholdPxPerSecond = with(density) {
                                    BottomBarMetrics
                                        .SWITCH_VELOCITY_DP_PER_SECOND.dp.toPx()
                                },
                                tabCount = tabs.size,
                            )
                            dragOffsetPx = 0f
                            dragging = false
                            hapticTarget = target
                            if (target != selectedIndex) {
                                onTabSelected(tabs[target])
                            }
                            if (cellWidthPx > 0f) {
                                capsuleOffset.animateTo(
                                    targetValue = target * cellWidthPx,
                                    animationSpec = settleSpec,
                                )
                            }
                        },
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val selected = tab == selectedTab
                    val interactionSource = remember(tab) { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed) {
                            BottomBarMetrics.PRESS_SCALE
                        } else {
                            1f
                        },
                        animationSpec = motionTween(
                            durationMillis = WorkLedgerMotion.InstantMillis,
                            reduceMotion = reduceMotion,
                        ),
                        label = "bottomBarPress",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(itemHeight)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .testTag(tab.testTag)
                            // indication = null：选中层只由上面的移动胶囊绘制，
                            // 不再叠加组默认高亮与自建圆形底色，修掉两层阴影。
                            .selectable(
                                selected = selected,
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onTabSelected(tab) },
                            )
                            .semantics {
                                contentDescription = "打开${tab.label}页面"
                                stateDescription = tabStateDescription(selected)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            BottomTabIcon(
                                tab = tab,
                                color = if (selected) IosBlue else IosSecondaryLabel,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Medium
                                    },
                                ),
                                color = if (selected) IosBlue else IosSecondaryLabel,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordDatePill(today: LocalDate) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = IosBlueSoft,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "${today.monthValue}月${today.dayOfMonth}日",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = IosBlue,
                maxLines = 1,
            )
            Text(
                text = weekdayShort(today),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MonthHeadline(
    month: YearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("record_month_header"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${month.year}年",
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
            Text(
                text = chineseMonth(month.monthValue),
                style = MaterialTheme.typography.headlineLarge,
                color = IosLabel,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MonthArrow("‹", "上一个月", onPreviousMonth)
            MonthArrow("›", "下一个月", onNextMonth)
        }
    }
}

@Composable
private fun MonthArrow(
    symbol: String,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(IosFill)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.headlineMedium,
            color = IosBlue,
        )
    }
}

@Composable
fun MonthStats(
    state: LedgerUiState,
    onTodayClick: () -> Unit = {},
    onOpenStatistics: () -> Unit,
) {
    val averageMinutes = WorkLedgerMath.averageMinutesPerWorkingDay(state.summary)
    val overtimePercent = WorkLedgerMath.overtimePercentage(state.summary)
    val showIncome = state.settings.hasIncomeConfigured
    val viewingCurrentMonth = state.selectedMonth == YearMonth.from(state.today)
    val todayRecord = state.recordsByDate[state.today]?.takeIf { viewingCurrentMonth }
    val todayAction = when {
        !viewingCurrentMonth -> "回到今天"
        todayRecord == null -> "今天记一笔"
        else -> "查看今天"
    }
    val todayDetail = when {
        !viewingCurrentMonth -> "正在查看 ${state.selectedMonth.monthValue} 月"
        todayRecord?.status == DayStatus.WORKING ->
            "已记 ${WorkLedgerMath.formatHoursWithUnit(todayRecord.totalMinutes)} · " +
                todayRecord.shift.label

        todayRecord?.status == DayStatus.REST -> "今天休息"
        todayRecord?.status == DayStatus.LEAVE -> "今天请假"
        else -> "今天还没记"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("summary_card"),
        shape = RoundedCornerShape(20.dp),
        color = ElevatedBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                text = "本月累计",
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = WorkLedgerMath.formatHours(state.summary.totalMinutes),
                    modifier = Modifier.testTag("summary_total"),
                    style = MaterialTheme.typography.displayLarge,
                    color = IosGreen,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = "小时",
                    modifier = Modifier
                        .padding(start = 5.dp, bottom = 8.dp)
                        .testTag("summary_hours_unit"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Spacer(Modifier.height(11.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SummaryMetric(
                    modifier = Modifier.weight(1f),
                    label = "出勤",
                    value = state.summary.workingDays.toString(),
                    unit = "天",
                    valueTag = "summary_working_days",
                )
                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .height(38.dp)
                        .background(IosSeparator.copy(alpha = 0.7f)),
                )
                SummaryMetric(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp),
                    label = "日均",
                    value = WorkLedgerMath.formatHours(averageMinutes),
                    unit = "h",
                    valueTag = "summary_average",
                )
            }
            Spacer(Modifier.height(12.dp))
            MonthLoadBar(state.summary)
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "正常 ${
                        WorkLedgerMath.formatHoursWithUnit(state.summary.regularMinutes)
                    }",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = when {
                        state.summary.totalMinutes == 0 -> "还没有记录"
                        state.summary.overtimeMinutes == 0 -> "没有加班"
                        else -> "加班 ${
                            WorkLedgerMath.formatHoursWithUnit(state.summary.overtimeMinutes)
                        } · $overtimePercent%"
                    },
                    modifier = Modifier.testTag("summary_overtime"),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.summary.overtimeMinutes > 0) {
                        IosOrange
                    } else {
                        IosSecondaryLabel
                    },
                )
            }
            if (showIncome) {
                Spacer(Modifier.height(10.dp))
                IosDivider(startPadding = 0.dp)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("summary_income_link")
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "查看收入统计",
                            onClick = onOpenStatistics,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "预计应发 ${
                            WorkLedgerMath.formatMoney(state.income.expectedPayCents)
                        }",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("summary_income"),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = IosGreen,
                        maxLines = 1,
                    )
                    Text(
                        text = "查看统计 ›",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosBlue,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("record_today")
                    .clickable(
                        role = Role.Button,
                        onClickLabel = todayAction,
                        onClick = onTodayClick,
                    ),
                shape = RoundedCornerShape(14.dp),
                color = IosBlue,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(Color.White.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.size(17.dp)) {
                            drawTodayGlyph(Color.White)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = todayAction,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color.White,
                            maxLines = 1,
                        )
                        Text(
                            text = todayDetail,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "›",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White.copy(alpha = 0.82f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(
    modifier: Modifier,
    label: String,
    value: String,
    unit: String,
    valueTag: String,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                modifier = Modifier.testTag(valueTag),
                style = MaterialTheme.typography.headlineMedium,
                color = IosLabel,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = unit,
                modifier = Modifier.padding(start = 3.dp, bottom = 3.dp),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MonthLoadBar(summary: MonthSummary) {
    val reduceMotion = LocalReduceMotion.current
    val targetProgress = if (summary.totalMinutes > 0) 1f else 0f
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = motionTween(
            durationMillis = WorkLedgerMotion.EmphasizedMillis,
            reduceMotion = reduceMotion,
        ),
        label = "month-load-progress",
    )
    val regularFraction = if (summary.totalMinutes > 0) {
        summary.regularMinutes.toFloat() / summary.totalMinutes
    } else {
        0f
    }
    val overtimeFraction = if (summary.totalMinutes > 0) {
        summary.overtimeMinutes.toFloat() / summary.totalMinutes
    } else {
        0f
    }
    val regularMinutes = (summary.totalMinutes - summary.overtimeMinutes)
        .coerceAtLeast(0)
    val progressDescription = buildString {
        append("本月工时构成，常规 ")
        append(WorkLedgerMath.formatHoursWithUnit(regularMinutes))
        append("，加班 ")
        append(WorkLedgerMath.formatHoursWithUnit(summary.overtimeMinutes))
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .semantics { contentDescription = progressDescription },
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = IosFill, cornerRadius = radius)
        val regularWidth = size.width * regularFraction * progress
        val overtimeWidth = size.width * overtimeFraction * progress
        if (regularWidth > 0f) {
            drawRoundRect(
                color = IosGreen,
                size = Size(regularWidth, size.height),
                cornerRadius = radius,
            )
        }
        if (overtimeWidth > 0f) {
            drawRoundRect(
                color = IosOrange,
                topLeft = Offset(regularWidth, 0f),
                size = Size(overtimeWidth, size.height),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
private fun CalendarCard(
    state: LedgerUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
) {
    var dragDistance by remember(state.selectedMonth) { mutableFloatStateOf(0f) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(state.selectedMonth) {
                detectHorizontalDragGestures(
                    onDragStart = { dragDistance = 0f },
                    onDragCancel = { dragDistance = 0f },
                    onDragEnd = {
                        if (dragDistance > 72.dp.toPx()) {
                            onPreviousMonth()
                        } else if (dragDistance < -72.dp.toPx()) {
                            onNextMonth()
                        }
                        dragDistance = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragDistance += dragAmount
                    },
                )
            },
        shape = RoundedCornerShape(20.dp),
        color = ElevatedBackground,
    ) {
        Column(
            modifier = Modifier.padding(
                start = 7.dp,
                end = 7.dp,
                top = 11.dp,
                bottom = 8.dp,
            ),
        ) {
            WeekdayHeader(state.settings.workdays)
            Spacer(Modifier.height(4.dp))
            MonthGrid(
                month = state.selectedMonth,
                today = state.today,
                recordsByDate = state.recordsByDate,
                workdays = state.settings.workdays,
                rotationPlan = state.rotationPlan,
                templates = state.shiftTemplates,
                dayContext = state::dayContext,
                onDateSelected = onDateSelected,
            )
            Spacer(Modifier.height(5.dp))
            IosDivider(startPadding = 5.dp, endPadding = 5.dp)
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LegendItem("白班", IosGreen)
                LegendItem("夜班", IosIndigo)
                LegendItem("休息", IosSecondaryLabel)
                LegendItem("请假", IosOrange)
                LegendItem("节假日", IosOrange)
                LegendItem("自定义", IosBlue)
            }
        }
    }
}

@Composable
private fun WeekdayHeader(workdays: Set<DayOfWeek>) {
    val days = listOf(
        DayOfWeek.MONDAY to "一",
        DayOfWeek.TUESDAY to "二",
        DayOfWeek.WEDNESDAY to "三",
        DayOfWeek.THURSDAY to "四",
        DayOfWeek.FRIDAY to "五",
        DayOfWeek.SATURDAY to "六",
        DayOfWeek.SUNDAY to "日",
    )
    Row(modifier = Modifier.fillMaxWidth()) {
        days.forEach { (day, label) ->
            Text(
                text = label,
                modifier = Modifier
                    .weight(1f)
                    .semantics {
                        contentDescription = if (day in workdays) {
                            "周$label，工作日"
                        } else {
                            "周$label，非工作日"
                        }
                    },
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = if (day in workdays) {
                    IosSecondaryLabel
                } else {
                    IosOrange.copy(alpha = 0.82f)
                },
            )
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    today: LocalDate,
    recordsByDate: Map<LocalDate, WorkDay>,
    workdays: Set<DayOfWeek>,
    rotationPlan: com.workledger.app.domain.RotationPlan?,
    templates: List<ShiftTemplate>,
    dayContext: (LocalDate) -> CalendarDayContext,
    onDateSelected: (LocalDate) -> Unit,
) {
    val leadingBlanks = month.atDay(1).dayOfWeek.value - 1
    val totalCells = ((leadingBlanks + month.lengthOfMonth() + 6) / 7) * 7
    val templatesById = templates.associateBy(ShiftTemplate::id)

    Column(modifier = Modifier.fillMaxWidth()) {
        repeat(totalCells / 7) { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(7) { weekday ->
                    val cellIndex = week * 7 + weekday
                    val dayNumber = cellIndex - leadingBlanks + 1
                    if (dayNumber in 1..month.lengthOfMonth()) {
                        val date = month.atDay(dayNumber)
                        val context = dayContext(date)
                        Box(modifier = Modifier.weight(1f)) {
                            CalendarDayCell(
                                date = date,
                                today = date == today,
                                isFuture = date.isAfter(today),
                                isWorkday = context.isWorkday(workdays),
                                context = context,
                                record = recordsByDate[date],
                                plannedSlot = rotationPlan?.slotFor(date),
                                template = (rotationPlan?.slotFor(date) as? RotationSlot.Shift)
                                    ?.let { slot -> templatesById[slot.templateId] },
                                onClick = { onDateSelected(date) },
                            )
                        }
                    } else {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    today: Boolean,
    isFuture: Boolean,
    isWorkday: Boolean,
    context: CalendarDayContext,
    record: WorkDay?,
    plannedSlot: RotationSlot?,
    template: ShiftTemplate?,
    onClick: () -> Unit,
) {
    val badge = recordBadge(record = record, plannedSlot = plannedSlot, template = template)
    val mark = context.mark
    val description = buildString {
        append("${date.monthValue}月${date.dayOfMonth}日")
        when (record?.status) {
            DayStatus.WORKING -> {
                append("，${record.shift.label}")
                append("，${WorkLedgerMath.formatHoursWithUnit(record.totalMinutes)}")
            }

            DayStatus.REST -> append("，休息")
            DayStatus.LEAVE -> append("，请假")
            null -> append("，暂无记录")
        }
        if (record == null) {
            when (plannedSlot) {
                is RotationSlot.Shift -> append("，计划${template?.name ?: "班次"}")
                RotationSlot.Rest -> append("，计划休息")
                RotationSlot.Leave -> append("，计划请假")
                null -> Unit
            }
        }
        if (mark.isMarked) append("，${mark.detail}")
        if (today) append("，今天")
        if (isFuture) append("，未来日期，可预览计划")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 1.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(11.dp))
            .testTag("calendar_day_$date")
            .clickable(
                role = Role.Button,
                onClickLabel = when {
                    record != null -> "查看这一天"
                    isFuture -> "预览计划"
                    else -> "记这一天"
                },
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = description
            }
            .padding(horizontal = 1.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(27.dp)
                .then(
                    if (today) {
                        Modifier.background(IosBlue, CircleShape)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (today) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = when {
                    today -> Color.White
                    mark.level == CalendarMarkLevel.CUSTOM && mark.forcesWorkday -> IosBlue
                    mark.level == CalendarMarkLevel.CUSTOM -> IosGreen
                    mark.level == CalendarMarkLevel.OFFICIAL -> IosOrange
                    mark.level == CalendarMarkLevel.PENDING -> IosOrange.copy(alpha = 0.62f)
                    !isWorkday -> IosOrange
                    else -> IosLabel
                },
                maxLines = 1,
            )
            if (mark.badge != null && !today &&
                (mark.level == CalendarMarkLevel.CUSTOM || mark.forcesWorkday)
            ) {
                val badgeColors = if (mark.forcesWorkday) {
                    IosBlueSoft to IosBlue
                } else {
                    IosGreenSoft to IosGreen
                }
                Text(
                    text = mark.badge,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .background(badgeColors.first, CircleShape)
                        .padding(horizontal = 2.dp, vertical = 0.dp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 7.sp,
                        lineHeight = 8.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = badgeColors.second,
                )
            } else if ((
                    mark.level == CalendarMarkLevel.OFFICIAL ||
                        mark.level == CalendarMarkLevel.PENDING
                    ) && !today
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(5.dp)
                        .background(
                            IosOrange.copy(
                                alpha = if (mark.level == CalendarMarkLevel.PENDING) 0.55f else 1f,
                            ),
                            CircleShape,
                        ),
                )
            }
        }
        Spacer(Modifier.height(1.dp))
        if (badge != null) {
            Box(
                modifier = Modifier
                    .height(14.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(badge.background)
                    .padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badge.text,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = badge.foreground,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

private data class RecordBadge(
    val text: String,
    val foreground: Color,
    val background: Color,
    val planned: Boolean = false,
)

private fun recordBadge(
    record: WorkDay?,
    plannedSlot: RotationSlot?,
    template: ShiftTemplate?,
): RecordBadge? {
    if (record != null) {
        return recordBadge(record)
    }
    return when (plannedSlot) {
        is RotationSlot.Shift -> {
            val palette = template?.colorKey?.palette()
            RecordBadge(
                text = template?.shortLabel ?: "班",
                foreground = (palette?.accent ?: IosBlue).copy(alpha = 0.72f),
                background = (palette?.soft ?: IosBlueSoft).copy(alpha = 0.65f),
                planned = true,
            )
        }

        RotationSlot.Rest -> RecordBadge(
            text = "休",
            foreground = IosSecondaryLabel.copy(alpha = 0.65f),
            background = IosFill.copy(alpha = 0.6f),
            planned = true,
        )

        RotationSlot.Leave -> RecordBadge(
            text = "假",
            foreground = IosOrange.copy(alpha = 0.65f),
            background = IosOrangeSoft.copy(alpha = 0.55f),
            planned = true,
        )

        null -> null
    }
}

private fun recordBadge(record: WorkDay): RecordBadge {
    val templatePalette = record.shiftColorKey?.palette()
    return when (record.status) {
    DayStatus.WORKING -> {
        val hours = WorkLedgerMath.formatHoursWithUnit(record.totalMinutes)
        when {
            templatePalette != null -> RecordBadge(
                text = "${record.shiftShortLabel ?: ""} $hours".trim(),
                foreground = templatePalette.accent,
                background = templatePalette.soft,
            )

            record.shift == ShiftType.NIGHT ->
            RecordBadge("夜 $hours", IosIndigo, IosIndigoSoft)

            else -> RecordBadge(hours, IosGreen, IosGreenSoft)
        }
    }

    DayStatus.REST -> RecordBadge("休", IosSecondaryLabel, IosFill)
    DayStatus.LEAVE -> RecordBadge("假", IosOrange, IosOrangeSoft)
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "图例，$label"
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .background(color, CircleShape),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
            maxLines = 1,
        )
    }
}

@Composable
private fun BottomTabIcon(
    tab: MainTab,
    color: Color,
) {
    Canvas(Modifier.size(21.dp)) {
        when (tab) {
            MainTab.RECORD -> drawRecordIcon(color)
            MainTab.STATISTICS -> drawStatisticsIcon(color)
            MainTab.PROFILE -> drawProfileIcon(color)
        }
    }
}

private fun DrawScope.drawRecordIcon(color: Color) {
    val stroke = 1.7.dp.toPx()
    val inset = 2.5.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset + 2.dp.toPx()),
        size = Size(size.width - inset * 2, size.height - inset * 2 - 2.dp.toPx()),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        style = Stroke(width = stroke, join = StrokeJoin.Round),
    )
    drawLine(
        color = color,
        start = Offset(inset + 4.dp.toPx(), 2.dp.toPx()),
        end = Offset(inset + 4.dp.toPx(), 5.5.dp.toPx()),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = color,
        start = Offset(size.width - inset - 4.dp.toPx(), 2.dp.toPx()),
        end = Offset(size.width - inset - 4.dp.toPx(), 5.5.dp.toPx()),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = color,
        start = Offset(inset, 8.dp.toPx()),
        end = Offset(size.width - inset, 8.dp.toPx()),
        strokeWidth = stroke,
    )
    drawPath(
        path = Path().apply {
            moveTo(size.width * 0.31f, size.height * 0.59f)
            lineTo(size.width * 0.45f, size.height * 0.73f)
            lineTo(size.width * 0.70f, size.height * 0.46f)
        },
        color = color,
        style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawStatisticsIcon(color: Color) {
    val barWidth = 3.2.dp.toPx()
    val radius = CornerRadius(1.6.dp.toPx(), 1.6.dp.toPx())
    val bottom = size.height - 2.5.dp.toPx()
    val left = size.width * 0.22f
    val middle = size.width * 0.45f
    val right = size.width * 0.68f
    drawRoundRect(
        color = color,
        topLeft = Offset(left, size.height * 0.48f),
        size = Size(barWidth, bottom - size.height * 0.48f),
        cornerRadius = radius,
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(middle, size.height * 0.28f),
        size = Size(barWidth, bottom - size.height * 0.28f),
        cornerRadius = radius,
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(right, size.height * 0.38f),
        size = Size(barWidth, bottom - size.height * 0.38f),
        cornerRadius = radius,
    )
}

private fun DrawScope.drawProfileIcon(color: Color) {
    val stroke = 1.7.dp.toPx()
    drawCircle(
        color = color,
        radius = size.minDimension * 0.15f,
        center = Offset(size.width / 2f, size.height * 0.34f),
        style = Stroke(width = stroke),
    )
    drawArc(
        color = color,
        startAngle = 205f,
        sweepAngle = 130f,
        useCenter = false,
        topLeft = Offset(size.width * 0.25f, size.height * 0.50f),
        size = Size(size.width * 0.50f, size.height * 0.42f),
        style = Stroke(width = stroke, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawTodayGlyph(color: Color) {
    val stroke = 1.5.dp.toPx()
    drawCircle(
        color = color,
        radius = size.minDimension * 0.42f,
        style = Stroke(width = stroke),
    )
    drawLine(
        color = color,
        start = Offset(size.width / 2f, size.height * 0.32f),
        end = Offset(size.width / 2f, size.height * 0.52f),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = color,
        start = Offset(size.width / 2f, size.height * 0.52f),
        end = Offset(size.width * 0.64f, size.height * 0.62f),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
}

private fun weekdayShort(date: LocalDate): String = listOf(
    "周一",
    "周二",
    "周三",
    "周四",
    "周五",
    "周六",
    "周日",
)[date.dayOfWeek.value - 1]

private fun chineseMonth(month: Int): String = listOf(
    "一月", "二月", "三月", "四月", "五月", "六月",
    "七月", "八月", "九月", "十月", "十一月", "十二月",
)[month - 1]
