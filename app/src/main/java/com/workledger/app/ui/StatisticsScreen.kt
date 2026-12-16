package com.workledger.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.CustomIncomeAmount
import com.workledger.app.domain.CustomIncomeCadence
import com.workledger.app.domain.CycleForecast
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.IncomeAdjustmentType
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.MonthInsight
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosFillSecondary
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosIndigo
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.LocalReduceMotion
import com.workledger.app.ui.theme.OvertimeAccentBar
import com.workledger.app.ui.theme.WorkLedgerMotion
import com.workledger.app.ui.theme.WorkLedgerTokens
import com.workledger.app.ui.theme.motionSpring
import com.workledger.app.ui.theme.motionTween
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

enum class StatisticsViewScope(val label: String) {
    MONTH("月度"),
    CYCLE("周期"),
    YEAR("年度"),
}

@Composable
fun StatisticsScreen(
    state: LedgerUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
    onOpenIncomeSettings: () -> Unit,
    onOpenIncomeAdjustments: () -> Unit = onOpenIncomeSettings,
    onOpenCloseout: () -> Unit = {},
    onOpenPending: () -> Unit = {},
    onOpenRecords: () -> Unit,
    onOpenReports: () -> Unit,
) {
    val insight = state.selectedInsight
    val goalInsight = state.goalInsight
    val scrollState = rememberScrollState()
    val pageHorizontal = LocalWorkLedgerWindowSpec.current
        .horizontalPagePaddingDp.dp
    val collapsed = rememberTopBarCollapsed(scrollState)
    var scopeName by rememberSaveable { mutableStateOf(StatisticsViewScope.MONTH.name) }
    val viewScope = StatisticsViewScope.entries.firstOrNull { it.name == scopeName }
        ?: StatisticsViewScope.MONTH
    val monthSwitcherLabel = statisticsPeriodProgressLabel(
        settings = state.settings,
        month = state.selectedMonth,
        today = state.today,
        anchorDate = state.selectedDate,
    )
    val forecast = state.cycleForecast ?: CycleForecast(
        cycle = state.cycleInsight.cycle
            ?: state.settings.payCycleFor(state.selectedMonth),
        hasIncome = state.settings.hasIncomeConfigured,
        recordedPayCents = state.cycleInsight.income.expectedPayCents,
        projectedPayCents = state.cycleInsight.income.expectedPayCents
            .takeIf { state.settings.hasIncomeConfigured },
        recordedMinutes = state.cycleInsight.summary.totalMinutes,
        remainingPlannedDays = 0,
        remainingPlannedMinutes = 0,
        assumptions = listOf("按当前收入设置推算", "不含个税社保"),
    )

    Column(modifier = Modifier.fillMaxSize().testTag("statistics_screen")) {
        WorkLedgerTopBar(
            title = "统计",
            subtitle = "",
            leadingMark = TopBarMark.STATISTICS,
            showLeadingMark = false,
            collapsed = collapsed,
            testTag = "statistics_top_bar",
            trailing = {
                StatisticsScopeSegmentedControl(
                    selected = viewScope,
                    onSelect = { scopeName = it.name },
                )
            },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .testTag("statistics_scroll")
                .padding(horizontal = pageHorizontal),
        ) {
            Spacer(Modifier.height(8.dp))
            when (viewScope) {
                StatisticsViewScope.MONTH -> {
                    StatisticsMonthSwitcher(
                        month = state.selectedMonth,
                        currentMonth = YearMonth.from(state.today),
                        cycleLabel = monthSwitcherLabel,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onToday = onToday,
                    )

                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .testTag("payroll_settlement_card")
                            .then(
                                if (state.settings.hasIncomeConfigured) {
                                    Modifier
                                } else {
                                    Modifier
                                        .testTag("statistics_income_setup")
                                        .clickable(
                                            role = Role.Button,
                                            onClickLabel = "设置收入",
                                            onClick = onOpenIncomeSettings,
                                        )
                                },
                            ),
                    ) {
                        CycleSummaryCard(
                            state = state,
                            forecast = forecast,
                            onOpenIncome = onOpenIncomeSettings,
                            onOpenCloseout = onOpenCloseout,
                            onOpenPending = onOpenPending,
                        )
                    }

                    if (state.cycleInsight.income.customIncomeAmounts.any {
                            it.pendingDays > 0
                        }
                    ) {
                        Spacer(Modifier.height(12.dp))
                        CustomIncomePendingCard(
                            amounts = state.cycleInsight.income.customIncomeAmounts,
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    DailyHoursChartCard(
                        month = state.selectedMonth,
                        today = state.today,
                        recordsByDate = state.recordsByDate,
                        standardMinutes = state.settings.standardMinutes,
                        totalMinutes = insight.summary.totalMinutes,
                        targetMinutes = goalInsight.targetMinutes,
                    )

                    Spacer(Modifier.height(18.dp))
                    StatisticsIncomeLinesSection(
                        state = state,
                        onOpenIncomeSettings = onOpenIncomeSettings,
                        onOpenIncomeAdjustments = onOpenIncomeAdjustments,
                    )

                    Spacer(Modifier.height(20.dp))
                    IosSectionHeader(text = goalInsight.goalRange.performanceTitle)
                    TargetCard(
                        insight = goalInsight,
                        onOpenIncomeSettings = onOpenIncomeSettings,
                        incomeMode = state.settings.incomeMode,
                    )

                    Spacer(Modifier.height(20.dp))
                    IosSectionHeader(text = "工时走势")
                    TrendCard(
                        insights = state.insights,
                        selectedMonth = state.selectedMonth,
                        onSelectMonth = onSelectMonth,
                    )

                    Spacer(Modifier.height(20.dp))
                    IosSectionHeader(text = "本月记录")
                    RecordCard(
                        insight = insight,
                        onOpenRecords = onOpenRecords,
                    )

                    Spacer(Modifier.height(10.dp))
                    RhythmCard(insight = insight)

                    Spacer(Modifier.height(20.dp))
                    ReportEntryCard(onOpenReports = onOpenReports)
                }

                StatisticsViewScope.CYCLE -> {
                    StatisticsMonthSwitcher(
                        month = state.selectedMonth,
                        currentMonth = YearMonth.from(state.today),
                        cycleLabel = forecast.cycle.label,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onToday = onToday,
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(modifier = Modifier.testTag("payroll_settlement_card")) {
                        CycleSummaryCard(
                            state = state,
                            forecast = forecast,
                            onOpenIncome = onOpenIncomeSettings,
                            onOpenCloseout = onOpenCloseout,
                            onOpenPending = onOpenPending,
                        )
                    }
                    if (state.cycleInsight.income.customIncomeAmounts.any { it.pendingDays > 0 }) {
                        Spacer(Modifier.height(12.dp))
                        CustomIncomePendingCard(
                            amounts = state.cycleInsight.income.customIncomeAmounts,
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    StatisticsIncomeLinesSection(
                        state = state,
                        onOpenIncomeSettings = onOpenIncomeSettings,
                        onOpenIncomeAdjustments = onOpenIncomeAdjustments,
                    )
                }

                StatisticsViewScope.YEAR -> {
                    StatisticsYearOverviewSection(
                        state = state,
                        onSelectMonth = { month ->
                            onSelectMonth(month)
                            scopeName = StatisticsViewScope.MONTH.name
                        },
                        onOpenReports = onOpenReports,
                    )
                }
            }
            // 悬浮底栏会盖住页面底部，给内容留出可滚到胶囊上方的空间。
            Spacer(Modifier.height(112.dp))
        }
    }
}

private fun statisticsPeriodProgressLabel(
    settings: com.workledger.app.domain.UserSettings,
    month: YearMonth,
    today: LocalDate,
    anchorDate: LocalDate,
): String {
    if (settings.incomeMode == IncomeMode.WEEKLY) {
        return statisticsMonthSwitcherLabel(settings, month, anchorDate)
    }
    val cycle = settings.payCycleFor(month)
    val startStr = "%02d.%02d".format(cycle.start.monthValue, cycle.start.dayOfMonth)
    val endStr = "%02d.%02d".format(cycle.end.monthValue, cycle.end.dayOfMonth)
    return when {
        today.isBefore(cycle.start) -> "$startStr – $endStr · 未开始"
        today.isAfter(cycle.end) -> {
            val totalDays = ChronoUnit.DAYS.between(cycle.start, cycle.end) + 1
            "$startStr – $endStr · 共 $totalDays 天"
        }
        else -> {
            val elapsed = ChronoUnit.DAYS.between(cycle.start, today) + 1
            "$startStr – $endStr · 已过 $elapsed 天"
        }
    }
}

@Composable
private fun StatisticsScopeSegmentedControl(
    selected: StatisticsViewScope,
    onSelect: (StatisticsViewScope) -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(IosFill)
            .padding(3.dp)
            .testTag("statistics_period_pill"),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatisticsViewScope.entries.forEach { scope ->
            val isSelected = scope == selected
            Surface(
                modifier = Modifier
                    .heightIn(min = 30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .testTag("statistics_scope_${scope.name.lowercase()}")
                    .clickable(
                        role = Role.Tab,
                        onClickLabel = "切换到${scope.label}统计",
                        onClick = { onSelect(scope) },
                    )
                    .semantics {
                        this.selected = isSelected
                    },
                shape = RoundedCornerShape(9.dp),
                color = if (isSelected) ElevatedBackground else Color.Transparent,
                shadowElevation = if (isSelected) 1.dp else 0.dp,
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = scope.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) IosLabel else IosSecondaryLabel,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private data class StatisticsIncomeLineEntry(
    val title: String,
    val detail: String,
    val amountCents: Long,
    val isDeduction: Boolean = false,
)

@Composable
private fun StatisticsIncomeLinesSection(
    state: LedgerUiState,
    onOpenIncomeSettings: () -> Unit,
    onOpenIncomeAdjustments: () -> Unit,
) {
    val income = state.cycleInsight.income
    val modeLabel = state.settings.incomeMode.label
    val lines = buildList {
        if (state.settings.hasIncomeConfigured) {
            add(
                StatisticsIncomeLineEntry(
                    title = "基本工资",
                    detail = "${modeLabel}折算 · ${
                        WorkLedgerMath.formatHoursWithUnit(income.regularMinutes)
                    }",
                    amountCents = income.regularPayCents,
                ),
            )
            if (income.leavePayCents > 0L) {
                add(
                    StatisticsIncomeLineEntry(
                        title = "计薪请假",
                        detail = WorkLedgerMath.formatHoursWithUnit(income.paidLeaveMinutes),
                        amountCents = income.leavePayCents,
                    ),
                )
            }
            val totalOtPay = income.workdayOvertimePayCents +
                income.offdayOvertimePayCents +
                income.holidayOvertimePayCents
            if (totalOtPay > 0L || income.overtimeMinutes > 0) {
                add(
                    StatisticsIncomeLineEntry(
                        title = "加班工资",
                        detail = "累计加班 ${
                            WorkLedgerMath.formatHoursWithUnit(income.overtimeMinutes)
                        }",
                        amountCents = totalOtPay,
                    ),
                )
            }
            if (income.fixedAllowanceCents > 0L) {
                add(
                    StatisticsIncomeLineEntry(
                        title = "固定津贴",
                        detail = "每个工资周期",
                        amountCents = income.fixedAllowanceCents,
                    ),
                )
            }
            if (income.attendanceBonusCents > 0L) {
                add(
                    StatisticsIncomeLineEntry(
                        title = "全勤奖",
                        detail = "达标计入",
                        amountCents = income.attendanceBonusCents,
                    ),
                )
            }
            if (income.mealAllowanceCents > 0L) {
                add(
                    StatisticsIncomeLineEntry(
                        title = "餐补",
                        detail = "按出勤日计入",
                        amountCents = income.mealAllowanceCents,
                    ),
                )
            }
            if (income.transportAllowanceCents > 0L) {
                add(
                    StatisticsIncomeLineEntry(
                        title = "交通补贴",
                        detail = "按出勤日计入",
                        amountCents = income.transportAllowanceCents,
                    ),
                )
            }
            income.customIncomeAmounts
                .filter { it.amountCents > 0L }
                .forEach { custom ->
                    add(
                        StatisticsIncomeLineEntry(
                            title = custom.name,
                            detail = custom.cadence.label,
                            amountCents = custom.amountCents,
                            isDeduction = custom.type == IncomeAdjustmentType.DEDUCTION,
                        ),
                    )
                }
            if (income.oneTimeBonusCents > 0L) {
                add(
                    StatisticsIncomeLineEntry(
                        title = "一次性奖金",
                        detail = "本周期增项",
                        amountCents = income.oneTimeBonusCents,
                    ),
                )
            }
            if (income.oneTimeAllowanceCents > 0L) {
                add(
                    StatisticsIncomeLineEntry(
                        title = "一次性补贴",
                        detail = "本周期增项",
                        amountCents = income.oneTimeAllowanceCents,
                    ),
                )
            }
            if (income.backPayCents > 0L) {
                add(
                    StatisticsIncomeLineEntry(
                        title = "补发工资",
                        detail = "本周期增项",
                        amountCents = income.backPayCents,
                    ),
                )
            }
            if (income.deductionCents > 0L) {
                add(
                    StatisticsIncomeLineEntry(
                        title = "固定扣款",
                        detail = "每个工资周期",
                        amountCents = income.deductionCents,
                        isDeduction = true,
                    ),
                )
            }
            if (income.oneTimeDeductionCents > 0L) {
                add(
                    StatisticsIncomeLineEntry(
                        title = "一次性扣款",
                        detail = "本周期扣减",
                        amountCents = income.oneTimeDeductionCents,
                        isDeduction = true,
                    ),
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "收入明细",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Medium,
            ),
            color = IosSecondaryLabel,
        )
        Text(
            text = "管理一次性收入",
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .testTag("statistics_manage_adjustments")
                .clickable(
                    role = Role.Button,
                    onClickLabel = "管理一次性收入",
                    onClick = onOpenIncomeAdjustments,
                )
                .padding(horizontal = 6.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium,
            ),
            color = IosBlue,
        )
    }
    Spacer(Modifier.height(4.dp))
    IosGroup(modifier = Modifier.testTag("statistics_income_lines_card")) {
        if (!state.settings.hasIncomeConfigured) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenIncomeSettings)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "尚未配置薪资标准",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                        color = IosLabel,
                    )
                    Text(
                        text = "设置月薪、时薪、日薪或周薪后自动生成分项账单",
                        style = MaterialTheme.typography.labelSmall,
                        color = IosSecondaryLabel,
                    )
                }
                Text(
                    text = "去设置 ›",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosBlue,
                )
            }
        } else {
            lines.forEachIndexed { index, entry ->
                if (index > 0) {
                    IosDivider(startPadding = 16.dp, endPadding = 16.dp)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = IosLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = entry.detail,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = IosSecondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = if (entry.isDeduction) {
                            "−${WorkLedgerMath.formatMoney(entry.amountCents)}"
                        } else {
                            WorkLedgerMath.formatMoney(entry.amountCents)
                        },
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (entry.isDeduction) IosRed else IosLabel,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatisticsYearOverviewSection(
    state: LedgerUiState,
    onSelectMonth: (YearMonth) -> Unit,
    onOpenReports: () -> Unit,
) {
    val year = state.selectedMonth.year
    val yearInsights = state.insights.filter { it.month.year == year }
    val yearMinutes = yearInsights.sumOf { it.summary.totalMinutes }
    val yearOvertime = yearInsights.sumOf { it.summary.overtimeMinutes }
    val yearDays = yearInsights.sumOf { it.summary.workingDays }
    val yearPay = if (state.settings.hasIncomeConfigured) {
        yearInsights.sumOf { it.income.expectedPayCents }
    } else {
        null
    }

    IosGroup(modifier = Modifier.testTag("statistics_year_overview_card")) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "${year}年累计概览",
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = yearPay?.let(WorkLedgerMath::formatMoney)
                    ?: WorkLedgerMath.formatHoursWithUnit(yearMinutes),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = IosLabel,
            )
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("全年工时", style = MaterialTheme.typography.labelSmall, color = IosSecondaryLabel)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        WorkLedgerMath.formatHoursWithUnit(yearMinutes),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = IosLabel,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("全年加班", style = MaterialTheme.typography.labelSmall, color = IosSecondaryLabel)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        WorkLedgerMath.formatHoursWithUnit(yearOvertime),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (yearOvertime > 0) IosOrange else IosLabel,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("全年出勤", style = MaterialTheme.typography.labelSmall, color = IosSecondaryLabel)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "$yearDays 天",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = IosLabel,
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(18.dp))
    IosSectionHeader(text = "月度走势")
    TrendCard(
        insights = state.insights,
        selectedMonth = state.selectedMonth,
        onSelectMonth = onSelectMonth,
    )
    Spacer(Modifier.height(18.dp))
    ReportEntryCard(onOpenReports = onOpenReports)
}

/**
 * 月份切换器下面那行：周薪只写本月周期数，其它模式写工资周期范围。
 * 与顶栏分工，避免两行重复同一句。
 */
private fun statisticsMonthSwitcherLabel(
    settings: com.workledger.app.domain.UserSettings,
    month: YearMonth,
    anchorDate: java.time.LocalDate,
): String {
    val monthlyCycle = settings.payCycleFor(month)
    if (settings.incomeMode != com.workledger.app.domain.IncomeMode.WEEKLY) {
        return PayCycleCopy.monthSwitcherLabel(
            mode = settings.incomeMode,
            month = month,
            currentCycle = monthlyCycle,
            cyclesInMonth = 1,
        )
    }
    val cycles = settings.payCycleSchedule().cyclesOverlapping(
        start = month.atDay(1),
        end = month.atEndOfMonth(),
    )
    if (cycles.isEmpty()) return monthlyCycle.label
    return PayCycleCopy.monthSwitcherLabel(
        mode = settings.incomeMode,
        month = month,
        currentCycle = settings.payCycleContaining(anchorDate),
        cyclesInMonth = cycles.size,
    )
}

/**
 * 指定日期补贴的待到账明细。
 *
 * 只在有未到期日期时出现，避免平时多一张空卡片。已到账金额已经计入
 * CycleSummaryCard 的应发，这里只解释「还有多少没到账」。
 */
@Composable
private fun CustomIncomePendingCard(
    amounts: List<com.workledger.app.domain.CustomIncomeAmount>,
) {
    val pending = amounts.filter { it.pendingDays > 0 }
    IosGroup(modifier = Modifier.testTag("statistics_pending_custom_income")) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "待到账",
                style = MaterialTheme.typography.titleMedium,
                color = IosLabel,
                maxLines = 1,
            )
            Text(
                text = "指定日期到达后才计入收入，共 ${pending.sumOf { it.pendingDays }} 天",
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            pending.forEachIndexed { index, item ->
                if (index > 0) {
                    Spacer(Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pending_custom_income_${item.ruleId}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = IosLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.pendingDays} 天 · ${
                            WorkLedgerMath.formatMoney(item.pendingAmountCents)
                        }",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosOrange,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyHoursChartCard(
    month: YearMonth,
    today: LocalDate,
    recordsByDate: Map<LocalDate, WorkDay>,
    standardMinutes: Int,
    totalMinutes: Int,
    targetMinutes: Int,
) {
    val daysInMonth = month.lengthOfMonth()
    val defaultSelectedDay = remember(month, today, recordsByDate) {
        if (YearMonth.from(today) == month) {
            today.dayOfMonth
        } else {
            (daysInMonth downTo 1).firstOrNull { d ->
                recordsByDate[month.atDay(d)]?.status == DayStatus.WORKING
            } ?: daysInMonth
        }
    }
    var selectedDay by remember(month) { mutableIntStateOf(defaultSelectedDay) }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val dayMinutes = remember(month, recordsByDate, standardMinutes) {
        (1..daysInMonth).map { day ->
            val rec = recordsByDate[month.atDay(day)]
            if (rec?.status == DayStatus.WORKING && rec.totalMinutes > 0) {
                val ot = (rec.overtimeMinutes ?: (rec.totalMinutes - standardMinutes).coerceAtLeast(0))
                    .coerceIn(0, rec.totalMinutes)
                val reg = (rec.totalMinutes - ot).coerceAtLeast(0)
                Triple(reg, ot, rec.shift == ShiftType.NIGHT)
            } else {
                Triple(0, 0, false)
            }
        }
    }
    val maxDayMinutes = remember(dayMinutes, standardMinutes) {
        val peak = dayMinutes.maxOfOrNull { it.first + it.second } ?: 0
        maxOf(peak, standardMinutes + 90, 600)
    }
    val safeSelected = selectedDay.coerceIn(1, daysInMonth)
    val selectedTriple = dayMinutes[safeSelected - 1]
    val selectedTotal = selectedTriple.first + selectedTriple.second
    val subtitleRight = if (targetMinutes > 0) {
        "${WorkLedgerMath.formatHoursWithUnit(totalMinutes)} / 目标 ${
            WorkLedgerMath.formatHoursWithUnit(targetMinutes)
        }"
    } else {
        "合计 ${WorkLedgerMath.formatHoursWithUnit(totalMinutes)}"
    }

    IosGroup(modifier = Modifier.testTag("statistics_daily_hours_card")) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "每日工时",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                )
                Text(
                    text = subtitleRight,
                    style = MaterialTheme.typography.labelMedium,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(14.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .testTag("statistics_daily_hours_chart"),
            ) {
                val chartWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val topPaddingPx = with(density) { 26.dp.toPx() }
                val bottomAxisPx = with(density) { 18.dp.toPx() }
                val plotHeightPx = (with(density) { 136.dp.toPx() } - topPaddingPx - bottomAxisPx)
                    .coerceAtLeast(1f)
                val slotWidthPx = chartWidthPx / daysInMonth
                val barWidthPx = (slotWidthPx * 0.56f).coerceIn(
                    with(density) { 3.dp.toPx() },
                    with(density) { 8.dp.toPx() },
                )
                val standardY = topPaddingPx + plotHeightPx *
                    (1f - (standardMinutes.toFloat() / maxDayMinutes).coerceIn(0f, 1f))
                val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) }

                val selectAtX: (Float) -> Unit = { x ->
                    val nextDay = ((x / slotWidthPx).toInt() + 1).coerceIn(1, daysInMonth)
                    if (nextDay != selectedDay) {
                        selectedDay = nextDay
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }

                val stubColor = IosFill
                val normalColor = IosBlue.copy(alpha = 0.34f)
                val nightColor = IosIndigo.copy(alpha = 0.38f)
                val selectedNormalColor = IosBlue
                val otColor = OvertimeAccentBar.copy(alpha = 0.58f)
                val selectedOtColor = OvertimeAccentBar
                val lineColor = IosSeparator

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(daysInMonth, chartWidthPx) {
                            detectTapGestures { offset -> selectAtX(offset.x) }
                        }
                        .pointerInput(daysInMonth, chartWidthPx) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                selectAtX(change.position.x)
                            }
                        },
                ) {
                    val plotBottom = size.height - bottomAxisPx
                    drawLine(
                        color = lineColor,
                        start = Offset(0f, standardY),
                        end = Offset(size.width, standardY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect,
                    )
                    val stubHeight = 4.dp.toPx()
                    val gap = 1.5.dp.toPx()
                    val radius = CornerRadius(barWidthPx / 2f, barWidthPx / 2f)

                    dayMinutes.forEachIndexed { idx, (reg, ot, isNight) ->
                        val day = idx + 1
                        val isSel = day == safeSelected
                        val left = idx * slotWidthPx + (slotWidthPx - barWidthPx) / 2f
                        val total = reg + ot
                        if (total <= 0) {
                            drawRoundRect(
                                color = if (isSel) IosBlue.copy(alpha = 0.45f) else stubColor,
                                topLeft = Offset(left, plotBottom - stubHeight),
                                size = Size(barWidthPx, stubHeight),
                                cornerRadius = radius,
                            )
                        } else {
                            val regH = (reg.toFloat() / maxDayMinutes * plotHeightPx)
                                .coerceAtLeast(if (reg > 0) 3.dp.toPx() else 0f)
                            val otH = (ot.toFloat() / maxDayMinutes * plotHeightPx)
                                .coerceAtLeast(if (ot > 0) 3.dp.toPx() else 0f)
                            if (reg > 0) {
                                drawRoundRect(
                                    color = when {
                                        isSel -> selectedNormalColor
                                        isNight -> nightColor
                                        else -> normalColor
                                    },
                                    topLeft = Offset(left, plotBottom - regH),
                                    size = Size(barWidthPx, regH),
                                    cornerRadius = radius,
                                )
                            }
                            if (ot > 0) {
                                val otBottom = if (reg > 0) plotBottom - regH - gap else plotBottom
                                drawRoundRect(
                                    color = if (isSel) selectedOtColor else otColor,
                                    topLeft = Offset(left, (otBottom - otH).coerceAtLeast(topPaddingPx)),
                                    size = Size(barWidthPx, otH),
                                    cornerRadius = radius,
                                )
                            }
                        }
                    }
                }

                // 标准工时参考标签固定靠左，避开右侧气泡提示。
                Text(
                    text = "标准 ${WorkLedgerMath.formatHoursWithUnit(standardMinutes)}",
                    modifier = Modifier.offset {
                        IntOffset(
                            x = 0,
                            y = (standardY - with(density) { 15.dp.toPx() })
                                .roundToInt()
                                .coerceAtLeast(0),
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = IosTertiaryLabel,
                    maxLines = 1,
                )

                // 选中日期悬浮气泡，自动夹紧左右边界防止裁剪。
                val tipWidthDp = 82.dp
                val tipWidthPx = with(density) { tipWidthDp.toPx() }
                val selCenterX = (safeSelected - 0.5f) * slotWidthPx
                val tipX = (selCenterX - tipWidthPx / 2f)
                    .coerceIn(0f, (chartWidthPx - tipWidthPx).coerceAtLeast(0f))
                Box(
                    modifier = Modifier
                        .offset { IntOffset(tipX.roundToInt(), 0) }
                        .width(tipWidthDp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(IosLabel)
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (selectedTotal > 0) {
                            "${safeSelected}日 · ${WorkLedgerMath.formatHoursWithUnit(selectedTotal)}"
                        } else {
                            "${safeSelected}日 · 未记"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = ElevatedBackground,
                        maxLines = 1,
                    )
                }

                // 固定 5 个横轴刻度，避免大字体下拥挤重叠。
                val ticks = listOf(1, 8, 15, 22, minOf(29, daysInMonth))
                ticks.forEach { d ->
                    val cx = (d - 0.5f) * slotWidthPx
                    val labelW = with(density) { 22.dp.toPx() }
                    Text(
                        text = d.toString(),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset {
                                IntOffset(
                                    x = (cx - labelW / 2f)
                                        .coerceIn(0f, (chartWidthPx - labelW).coerceAtLeast(0f))
                                        .roundToInt(),
                                    y = 0,
                                )
                            }
                            .width(22.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (d == safeSelected) IosBlue else IosTertiaryLabel,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportEntryCard(onOpenReports: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpenReports)
            .testTag("statistics_open_reports"),
        shape = RoundedCornerShape(WorkLedgerTokens.CardRadius),
        color = ElevatedBackground,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LedgerIconTile(
                symbol = "表",
                background = IosBlueSoft,
                tint = IosBlue,
                tileSize = 40.dp,
                cornerRadius = 13.dp,
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "区间报表与年度概览",
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosLabel,
                )
                Text(
                text = "自定义区间、月度对比与本地导出",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
            }
            Text(
                text = "›",
                style = MaterialTheme.typography.titleLarge,
                color = IosTertiaryLabel,
            )
        }
    }
}

@Composable
private fun StatisticsMonthSwitcher(
    month: YearMonth,
    currentMonth: YearMonth,
    cycleLabel: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = WorkLedgerMath.formatMonth(month),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = IosLabel,
            )
            Text(
                text = cycleLabel,
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (month != currentMonth) {
            Surface(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .testTag("stats_today")
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "回到本月",
                        onClick = onToday,
                    ),
                shape = CircleShape,
                color = IosBlueSoft,
            ) {
                Text(
                    text = "本月",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = IosBlue,
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = ElevatedBackground,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatisticsMonthArrow(
                    symbol = "‹",
                    description = "统计上一个月",
                    testTag = "stats_previous_month",
                    onClick = onPreviousMonth,
                )
                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .height(16.dp)
                        .background(IosSeparator),
                )
                StatisticsMonthArrow(
                    symbol = "›",
                    description = "统计下一个月",
                    testTag = "stats_next_month",
                    onClick = onNextMonth,
                )
            }
        }
    }
}

@Composable
private fun StatisticsMonthArrow(
    symbol: String,
    description: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .testTag(testTag)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        LedgerSymbolGlyph(
            symbol = if (symbol == "‹") "chevL" else "chevR",
            tint = IosLabel,
            size = 17.dp,
        )
    }
}

@Composable
private fun TrendCard(
    insights: List<MonthInsight>,
    selectedMonth: YearMonth,
    onSelectMonth: (YearMonth) -> Unit,
) {
    val selectedIndex = insights.indexOfFirst { it.month == selectedMonth }
    val visibleStart = (selectedIndex - 5).coerceAtLeast(0)
    val visibleInsights = if (selectedIndex >= 0) {
        insights.subList(visibleStart, selectedIndex + 1)
    } else {
        insights.takeLast(6)
    }
    val maxMinutes = insights.maxOfOrNull { it.summary.totalMinutes }?.coerceAtLeast(1) ?: 1
    val sixMonthTotal = visibleInsights.sumOf { it.summary.totalMinutes }
    val selectedMinutes = insights.getOrNull(selectedIndex)?.summary?.totalMinutes ?: 0
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var rawDragPx by remember { mutableFloatStateOf(0f) }
    var latchedDirection by remember { mutableIntStateOf(0) }
    var snapJob by remember { mutableStateOf<Job?>(null) }
    var showCrosshair by remember { mutableStateOf(false) }
    val flingVelocityPx = with(density) { 720.dp.toPx() }

    fun settleToRest() {
        snapJob?.cancel()
        snapJob = scope.launch {
            animate(
                initialValue = dragOffsetPx,
                targetValue = 0f,
                animationSpec = motionSpring(
                    reduceMotion = reduceMotion,
                    dampingRatio = 0.88f,
                    stiffness = 620f,
                ),
            ) { value, _ ->
                dragOffsetPx = value
            }
        }
    }

    IosGroup {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "工时走势",
                        style = MaterialTheme.typography.titleMedium,
                        color = IosLabel,
                    )
                    Text(
                        text = "六个月合计 ${
                            WorkLedgerMath.formatHoursWithUnit(sixMonthTotal)
                        } · 左右滑动或点月份切换",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
                Text(
                    text = WorkLedgerMath.formatHoursWithUnit(
                        selectedMinutes,
                    ),
                    modifier = Modifier
                        .testTag("insights_total")
                        .background(IosBlueSoft, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = IosBlue,
                )
            }

            Spacer(Modifier.height(18.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clipToBounds()
                    .testTag("insights_trend_chart")
                    .semantics {
                        contentDescription = "工时走势，可左右滑动切换月份"
                    },
            ) {
                val cellWidth = maxWidth / 6
                val cellWidthPx = with(density) { cellWidth.toPx() }.coerceAtLeast(1f)
                val chartWidthPx = with(density) { maxWidth.toPx() }
                val thresholdPx = cellWidthPx * 0.36f
                val firstVisibleIndex = (selectedIndex - 5).coerceAtLeast(0)
                val baseOffsetPx = -firstVisibleIndex * cellWidthPx
                val previewMonth by remember(selectedMonth, thresholdPx) {
                    derivedStateOf {
                        trendPreviewMonth(
                            selectedMonth = selectedMonth,
                            dragOffsetPx = dragOffsetPx,
                            thresholdPx = thresholdPx,
                        )
                    }
                }
                val previewMinutes = remember(insights, previewMonth) {
                    insights
                        .firstOrNull { it.month == previewMonth }
                        ?.summary
                        ?.totalMinutes
                        ?: 0
                }
                val velocityTracker = remember { VelocityTracker() }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(selectedMonth, cellWidthPx) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    snapJob?.cancel()
                                    showCrosshair = true
                                    rawDragPx = dragOffsetPx
                                    latchedDirection = when {
                                        dragOffsetPx > thresholdPx -> -1
                                        dragOffsetPx < -thresholdPx -> 1
                                        else -> 0
                                    }
                                    velocityTracker.resetTracking()
                                },
                                onDragCancel = {
                                    showCrosshair = false
                                    rawDragPx = 0f
                                    latchedDirection = 0
                                    settleToRest()
                                },
                                onDragEnd = {
                                    showCrosshair = false
                                    val velocity = velocityTracker.calculateVelocity().x
                                    val targetMonth = trendSwipeTargetMonth(
                                        selectedMonth = selectedMonth,
                                        dragOffsetPx = dragOffsetPx,
                                        thresholdPx = thresholdPx,
                                        velocityPx = velocity,
                                        flingVelocityPx = flingVelocityPx,
                                    )
                                    if (targetMonth != null) {
                                        if (latchedDirection == 0) {
                                            hapticFeedback.performHapticFeedback(
                                                HapticFeedbackType.TextHandleMove,
                                            )
                                        }
                                        val monthDelta = ChronoUnit.MONTHS.between(
                                            selectedMonth,
                                            targetMonth,
                                        ).toInt()
                                        onSelectMonth(targetMonth)
                                        // The next data window shifts by one cell. Compensate
                                        // before settling so the visible bars stay continuous.
                                        dragOffsetPx += monthDelta * cellWidthPx
                                    }
                                    rawDragPx = 0f
                                    latchedDirection = 0
                                    settleToRest()
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    velocityTracker.addPosition(
                                        change.uptimeMillis,
                                        change.position,
                                    )
                                    rawDragPx += dragAmount
                                    dragOffsetPx = resistedTrendOffset(
                                        value = rawDragPx,
                                        cellWidthPx = cellWidthPx,
                                    )
                                    val direction = when {
                                        dragOffsetPx > thresholdPx -> -1
                                        dragOffsetPx < -thresholdPx -> 1
                                        else -> 0
                                    }
                                    if (direction != latchedDirection) {
                                        if (direction != 0) {
                                            hapticFeedback.performHapticFeedback(
                                                HapticFeedbackType.TextHandleMove,
                                            )
                                        }
                                        latchedDirection = direction
                                    }
                                },
                            )
                        },
                ) {
                    insights.forEachIndexed { index, item ->
                        TrendBar(
                            item = item,
                            maxMinutes = maxMinutes,
                            selected = item.month == previewMonth,
                            modifier = Modifier
                                .width(cellWidth)
                                .height(120.dp)
                                .offset {
                                    IntOffset(
                                        x = (
                                            baseOffsetPx +
                                                index * cellWidthPx +
                                                dragOffsetPx
                                            ).roundToInt(),
                                        y = 0,
                                    )
                                },
                            onClick = {
                                snapJob?.cancel()
                                rawDragPx = 0f
                                dragOffsetPx = 0f
                                latchedDirection = 0
                                onSelectMonth(item.month)
                            },
                        )
                    }
                    val crosshairIndex = insights.indexOfFirst { it.month == previewMonth }
                    if (showCrosshair && crosshairIndex >= 0) {
                        val crosshairBaseX = baseOffsetPx +
                            crosshairIndex * cellWidthPx +
                            cellWidthPx / 2f
                        val tooltipWidth = 88.dp
                        val tooltipWidthPx = with(density) { tooltipWidth.toPx() }
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (crosshairBaseX + dragOffsetPx).roundToInt(),
                                        0,
                                    )
                                }
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(IosBlue.copy(alpha = 0.24f)),
                        )
                        Box(
                            modifier = Modifier
                                .offset {
                                    val crosshairX = crosshairBaseX + dragOffsetPx
                                    val tooltipX = (
                                        crosshairX - tooltipWidthPx / 2f
                                    ).coerceIn(0f, chartWidthPx - tooltipWidthPx)
                                    IntOffset(
                                        tooltipX.roundToInt(),
                                        with(density) { 2.dp.roundToPx() },
                                    )
                                }
                                .width(tooltipWidth)
                                .background(
                                    IosLabel.copy(alpha = 0.92f),
                                    RoundedCornerShape(8.dp),
                                )
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${previewMonth.monthValue}月 · ${
                                    WorkLedgerMath.formatHoursWithUnit(previewMinutes)
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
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
private fun TrendBar(
    item: MonthInsight,
    maxMinutes: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val fraction = item.summary.totalMinutes.toFloat() / maxMinutes
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = motionTween(
            durationMillis = WorkLedgerMotion.EmphasizedMillis,
            reduceMotion = reduceMotion,
        ),
        label = "trend-${item.month}",
    )
    val selectedProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = motionTween(
            durationMillis = WorkLedgerMotion.FastMillis,
            reduceMotion = reduceMotion,
        ),
        label = "trend-selected-${item.month}",
    )
    val barHeight = if (item.summary.totalMinutes > 0) {
        (animatedFraction * 72f).coerceAtLeast(4f)
    } else {
        2f
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 2.5.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                role = Role.Button,
                onClickLabel = "查看${WorkLedgerMath.formatMonth(item.month)}",
                onClick = onClick,
            )
            .semantics {
                this.selected = selected
                contentDescription = buildString {
                    append(WorkLedgerMath.formatMonth(item.month))
                    append("，累计")
                    append(
                        WorkLedgerMath.formatHoursWithUnit(
                            item.summary.totalMinutes,
                        ),
                    )
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (item.summary.totalMinutes > 0) {
                WorkLedgerMath.formatHours(item.summary.totalMinutes)
            } else {
                "—"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) IosBlue else IosSecondaryLabel,
            maxLines = 1,
        )
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .height(72.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .width((22f + 4f * selectedProgress).dp)
                    .height(barHeight.dp)
                    .background(
                        color = when {
                            selected -> IosBlue
                            item.summary.totalMinutes > 0 ->
                                IosBlue.copy(alpha = 0.20f)

                            else -> IosFill
                        },
                        shape = RoundedCornerShape(7.dp),
                    ),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${item.month.monthValue}月",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Medium
                },
            ),
            color = if (selected) IosBlue else IosSecondaryLabel,
        )
    }
}

@Composable
private fun TargetCard(
    insight: MonthInsight,
    onOpenIncomeSettings: () -> Unit,
    incomeMode: com.workledger.app.domain.IncomeMode = com.workledger.app.domain.IncomeMode.MONTHLY,
) {
    val incomeTarget = insight.targetIncomeCents
    val minutesTarget = insight.targetMinutes
    val hasTarget = incomeTarget > 0 || minutesTarget > 0
    val plannedMinutes = insight.plannedMinutes
    val goalRange = insight.goalRange
    val prorationHint = if (
        goalRange.mode == com.workledger.app.domain.GoalPeriodMode.NATURAL_MONTH
    ) {
        PayCycleCopy.crossMonthProrationHint(incomeMode)
    } else {
        null
    }

    IosGroup(modifier = Modifier.testTag("statistics_targets")) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasTarget) {
                            goalRange.title
                        } else {
                            "还没有${goalRange.title.removeSuffix("目标")}目标"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = IosLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = PayCycleCopy.goalSubtitle(
                            mode = incomeMode,
                            isNaturalMonth = goalRange.mode ==
                                com.workledger.app.domain.GoalPeriodMode.NATURAL_MONTH,
                            periodLabel = goalRange.periodLabel,
                            plannedDays = insight.plannedDays,
                            plannedHours = WorkLedgerMath.formatHoursWithUnit(
                                plannedMinutes,
                            ),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "设置",
                    modifier = Modifier
                        .testTag("insights_target_settings")
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "设置${goalRange.title}",
                            onClick = onOpenIncomeSettings,
                        )
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = IosBlue,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TargetRing(
                    modifier = Modifier.weight(1f),
                    label = "收入目标",
                    valueText = "${WorkLedgerMath.formatMoney(
                        insight.income.expectedPayCents,
                    )} / ${
                        if (incomeTarget > 0) {
                            WorkLedgerMath.formatMoney(incomeTarget)
                        } else {
                            "未设置"
                        }
                    }",
                    completion = WorkLedgerMath.completionPercentage(
                        insight.income.expectedPayCents,
                        incomeTarget,
                    ),
                    accent = IosGreen,
                    testTag = "insights_income_target_percent",
                )
                TargetRing(
                    modifier = Modifier.weight(1f),
                    label = "工时目标",
                    valueText = "${WorkLedgerMath.formatHoursWithUnit(
                        insight.summary.totalMinutes,
                    )} / ${
                        if (minutesTarget > 0) {
                            WorkLedgerMath.formatHoursWithUnit(minutesTarget)
                        } else {
                            "未设置"
                        }
                    }",
                    completion = WorkLedgerMath.completionPercentage(
                        insight.summary.totalMinutes,
                        minutesTarget,
                    ),
                    accent = IosBlue,
                    testTag = "insights_minutes_target_percent",
                )
            }
            if (!hasTarget) {
                Spacer(Modifier.height(9.dp))
                Text(
                text = "填写收入与工时目标后显示完成度",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosTertiaryLabel,
                )
            }
            if (prorationHint != null) {
                Spacer(Modifier.height(9.dp))
                Text(
                    text = prorationHint,
                    modifier = Modifier.testTag("statistics_proration_hint"),
                    style = MaterialTheme.typography.labelSmall,
                    color = IosTertiaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TargetRing(
    modifier: Modifier = Modifier,
    label: String,
    valueText: String,
    completion: Int,
    accent: Color,
    testTag: String,
) {
    val reduceMotion = LocalReduceMotion.current
    val progress by animateFloatAsState(
        targetValue = targetRingFraction(completion),
        animationSpec = motionTween(
            durationMillis = WorkLedgerMotion.EmphasizedMillis,
            reduceMotion = reduceMotion,
        ),
        label = "target-ring-$testTag",
    )
    val overTarget = completion > 100
    val ringColor = if (overTarget) IosOrange else accent
    val unset = completion == 0 && valueText.endsWith("未设置")
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(104.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                val strokeWidth = 9.dp.toPx()
                drawArc(
                    color = IosFill,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                if (progress > 0f) {
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
            }
            Text(
                text = if (unset) "—" else "$completion%",
                modifier = Modifier.testTag(testTag),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = if (unset) IosTertiaryLabel else ringColor,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = IosLabel,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun RecordCard(
    insight: MonthInsight,
    onOpenRecords: () -> Unit,
) {
    val summary = insight.summary
    val overtimePercent = WorkLedgerMath.overtimePercentage(summary)
    val regularPercent = if (summary.totalMinutes > 0) 100 - overtimePercent else 0
    val average = WorkLedgerMath.averageMinutesPerWorkingDay(summary)
    val longest = insight.longestDay
    val recordCount = summary.workingDays + summary.restDays + summary.leaveDays

    IosGroup {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp),
            ) {
                InsightFact(
                    modifier = Modifier.weight(1f),
                    label = "最长一天",
                    value = longest?.let {
                        WorkLedgerMath.formatHoursWithUnit(it.totalMinutes)
                    } ?: "—",
                    detail = longest?.let {
                        "${it.date.monthValue}月${it.date.dayOfMonth}日 · ${it.shift.label}"
                    } ?: "暂无上班记录",
                    accent = IosGreen,
                    testTag = "insights_longest",
                )
                VerticalRule()
                InsightFact(
                    modifier = Modifier.weight(1f),
                    label = "平均每天",
                    value = WorkLedgerMath.formatHoursWithUnit(average),
                    detail = "出勤 ${summary.workingDays} 天",
                )
            }
            IosDivider(startPadding = 0.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp),
            ) {
                InsightFact(
                    modifier = Modifier.weight(1f),
                    label = "正常工时",
                    value = WorkLedgerMath.formatHoursWithUnit(summary.regularMinutes),
                    detail = "占比 $regularPercent%",
                    accent = IosBlue,
                )
                VerticalRule()
                InsightFact(
                    modifier = Modifier.weight(1f),
                    label = "加班工时",
                    value = WorkLedgerMath.formatHoursWithUnit(summary.overtimeMinutes),
                    detail = "占比 $overtimePercent%",
                    accent = if (summary.overtimeMinutes > 0) IosOrange else IosLabel,
                )
            }
            IosDivider(startPadding = 0.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("statistics_open_records")
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "查看全部记录",
                        onClick = onOpenRecords,
                    )
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "查看全部记录",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = IosBlue,
                )
                Text(
                    text = "$recordCount 条 ›",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosSecondaryLabel,
                )
            }
        }
    }
}

@Composable
private fun RhythmCard(insight: MonthInsight) {
    val summary = insight.summary
    IosGroup {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                RhythmValue(
                    modifier = Modifier.weight(1f),
                    label = "计划日",
                    value = WorkLedgerMath.formatHoursWithUnit(insight.scheduledMinutes),
                    dotColor = IosBlue,
                )
                RhythmValue(
                    modifier = Modifier.weight(1f),
                    label = "其他日期",
                    value = WorkLedgerMath.formatHoursWithUnit(insight.unscheduledMinutes),
                    dotColor = IosGreen,
                )
            }
            Spacer(Modifier.height(14.dp))
            IosDivider(startPadding = 0.dp)
            Spacer(Modifier.height(13.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                RhythmCount(
                    modifier = Modifier.weight(1f),
                    label = "出勤",
                    value = summary.workingDays,
                    background = IosGreenSoft,
                    color = IosGreen,
                )
                RhythmCount(
                    modifier = Modifier.weight(1f),
                    label = "休息",
                    value = summary.restDays,
                    background = IosFill,
                    color = IosSecondaryLabel,
                )
                RhythmCount(
                    modifier = Modifier.weight(1f),
                    label = "请假",
                    value = summary.leaveDays,
                    background = IosOrangeSoft,
                    color = IosOrange,
                )
            }
        }
    }
}

@Composable
private fun InsightFact(
    modifier: Modifier,
    label: String,
    value: String,
    detail: String,
    accent: Color = IosLabel,
    testTag: String? = null,
) {
    Column(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = accent,
            maxLines = 1,
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
            maxLines = 1,
        )
    }
}

@Composable
private fun VerticalRule() {
    Box(
        modifier = Modifier
            .width(0.5.dp)
            .height(94.dp)
            .background(IosSeparator),
    )
}

@Composable
private fun RhythmValue(
    modifier: Modifier,
    label: String,
    value: String,
    dotColor: Color,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor, CircleShape),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = IosLabel,
        )
    }
}

@Composable
private fun RhythmCount(
    modifier: Modifier,
    label: String,
    value: Int,
    background: Color,
    color: Color,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .background(background, CircleShape)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = "$label $value",
                style = MaterialTheme.typography.labelSmall,
                color = color,
            )
        }
    }
}
