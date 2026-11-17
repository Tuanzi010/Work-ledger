package com.workledger.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.ReportExport
import com.workledger.app.domain.ReportComparison
import com.workledger.app.domain.ReportMath
import com.workledger.app.domain.ReportMonthRow
import com.workledger.app.domain.ReportPeriod
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkReport
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.WorkLedgerTokens
import java.time.temporal.ChronoUnit
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private enum class ReportMode(val label: String) {
    RANGE("区间报表"),
    ANNUAL("年度概览"),
}

private enum class ReportDateTarget {
    START,
    END,
}

private val reportDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

@Composable
fun ReportScreen(
    state: LedgerUiState,
    records: List<WorkDay>,
    onBack: () -> Unit,
    onExportPdf: (WorkReport, String) -> Unit,
    onExportImage: (WorkReport, String) -> Unit,
    onExportIcs: (WorkReport, String) -> Unit,
) {
    var modeName by rememberSaveable { mutableStateOf(ReportMode.RANGE.name) }
    var startText by rememberSaveable {
        mutableStateOf(state.selectedMonth.atDay(1).toString())
    }
    var endText by rememberSaveable {
        mutableStateOf(state.selectedMonth.atEndOfMonth().toString())
    }
    var yearText by rememberSaveable { mutableStateOf(state.selectedMonth.year.toString()) }
    var dateTargetName by rememberSaveable { mutableStateOf<String?>(null) }

    val mode = ReportMode.entries.firstOrNull { it.name == modeName } ?: ReportMode.RANGE
    val year = yearText.toIntOrNull()?.coerceIn(2000, 2100) ?: state.selectedMonth.year
    val start = if (mode == ReportMode.ANNUAL) {
        LocalDate.of(year, 1, 1)
    } else {
        parseReportDate(startText) ?: state.selectedMonth.atDay(1)
    }
    val end = if (mode == ReportMode.ANNUAL) {
        LocalDate.of(year, 12, 31)
    } else {
        parseReportDate(endText) ?: state.selectedMonth.atEndOfMonth()
    }
    val invalidRange = end.isBefore(start)
    val scheduledWorkdayOverrides = state.calendarOverrides.associate { override ->
        override.date to when {
            override.type.forcesWorkday -> true
            override.isDayOff -> false
            else -> override.date.dayOfWeek in state.settings.workdays
        }
    }
    val report = remember(
        records,
        state.settings,
        state.incomeAdjustments,
        state.holidayPayMultipliers,
        scheduledWorkdayOverrides,
        start,
        end,
        state.today,
    ) {
        ReportMath.build(
            records = records,
            settings = state.settings,
            adjustments = state.incomeAdjustments,
            start = start,
            end = end,
            generatedOn = state.today,
            holidayPayMultipliers = state.holidayPayMultipliers,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
        )
    }
    val previousPeriod = remember(mode, year, start, end) {
        if (mode == ReportMode.ANNUAL) {
            ReportPeriod(
                start = LocalDate.of(year - 1, 1, 1),
                end = LocalDate.of(year - 1, 12, 31),
            )
        } else {
            ReportMath.previousPeriod(start, end)
        }
    }
    val previousReport = remember(
        records,
        state.settings,
        state.incomeAdjustments,
        state.holidayPayMultipliers,
        scheduledWorkdayOverrides,
        previousPeriod,
        state.today,
    ) {
        ReportMath.build(
            records = records,
            settings = state.settings,
            adjustments = state.incomeAdjustments,
            start = previousPeriod.start,
            end = previousPeriod.end,
            generatedOn = state.today,
            holidayPayMultipliers = state.holidayPayMultipliers,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
        )
    }
    val comparison = remember(report, previousReport) {
        ReportMath.compare(report, previousReport)
    }
    val title = ReportExport.title(report)
    val dateTarget = ReportDateTarget.entries
        .firstOrNull { it.name == dateTargetName }

    Column(modifier = Modifier.fillMaxSize().testTag("report_screen")) {
        WorkLedgerTopBar(
            title = "报表与导出",
            subtitle = "自定义区间、年度对比与文件导出",
            testTag = "report_top_bar",
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = WorkLedgerTokens.PageHorizontal),
        ) {
            Spacer(Modifier.height(WorkLedgerTokens.TopBarToContent))
            IosSegmentedControl(
                options = ReportMode.entries,
                selected = mode,
                label = ReportMode::label,
                onSelect = { next ->
                    modeName = next.name
                    if (next == ReportMode.ANNUAL) {
                        yearText = YearMonth.from(end).year.toString()
                    }
                },
                optionTag = { item -> "report_mode_${item.name}" },
            )

            Spacer(Modifier.height(WorkLedgerTokens.SectionGap))
            IosSectionHeader(text = if (mode == ReportMode.RANGE) "时间范围" else "统计年份")
            if (mode == ReportMode.RANGE) {
                IosGroup {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = 14.dp,
                            vertical = 12.dp,
                        ),
                    ) {
                        ReportPresetRow(
                            onThisMonth = {
                                val month = YearMonth.from(state.today)
                                startText = month.atDay(1).toString()
                                endText = month.atEndOfMonth().toString()
                            },
                            onLastThreeMonths = {
                                val month = YearMonth.from(state.today)
                                startText = month.minusMonths(2).atDay(1).toString()
                                endText = month.atEndOfMonth().toString()
                            },
                            onThisYear = {
                                val today = state.today
                                startText = LocalDate.of(today.year, 1, 1).toString()
                                endText = LocalDate.of(today.year, 12, 31).toString()
                            },
                        )
                    }
                    ReportDivider()
                    ReportDateRow(
                        label = "开始日期",
                        value = start,
                        testTag = "report_start_date",
                        onClick = { dateTargetName = ReportDateTarget.START.name },
                    )
                    ReportDivider()
                    ReportDateRow(
                        label = "结束日期",
                        value = end,
                        testTag = "report_end_date",
                        onClick = { dateTargetName = ReportDateTarget.END.name },
                    )
                    ReportDivider()
                    Text(
                        text = if (invalidRange) {
                    "开始日期晚于结束日期，已按交换后的区间生成"
                        } else {
                            "共 ${ChronoUnit.DAYS.between(start, end).toInt() + 1} 天"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (invalidRange) IosOrange else IosSecondaryLabel,
                    )
                }
            } else {
                IosGroup {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "统计年份",
                            modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = IosLabel,
                        )
                        YearArrow("‹", "上一年", "report_year_previous") {
                            yearText = (year - 1).toString()
                        }
                        Text(
                            text = "${year}年",
                            modifier = Modifier.testTag("report_year_value"),
                            style = MaterialTheme.typography.titleMedium,
                            color = IosLabel,
                        )
                        YearArrow("›", "下一年", "report_year_next") {
                            yearText = (year + 1).toString()
                        }
                    }
                }
            }

            Spacer(Modifier.height(WorkLedgerTokens.SectionGap))
            IosSectionHeader(text = "区间汇总")
            ReportSummaryCard(
                report = report,
                title = title,
                comparison = comparison,
                annual = mode == ReportMode.ANNUAL,
            )

            Spacer(Modifier.height(WorkLedgerTokens.SectionGap))
            IosSectionHeader(text = "月度对比")
            ReportMonthlyCard(
                rows = report.monthlyRows,
                maxMinutes = report.monthlyRows.maxOfOrNull { it.totalMinutes } ?: 0,
                prorationTag = PayCycleCopy.prorationTag(state.settings.incomeMode),
            )

            Spacer(Modifier.height(WorkLedgerTokens.SectionGap))
            IosSectionHeader(text = "导出")
            IosGroup {
                Column(modifier = Modifier.padding(WorkLedgerTokens.CardPadding)) {
                    Text(
                text = "文件只保存在你选择的位置",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExportButton(
                            label = "PDF",
                            testTag = "report_export_pdf",
                            primary = true,
                            onClick = { onExportPdf(report, title) },
                        )
                        ExportButton(
                            label = "长图",
                            testTag = "report_export_image",
                            onClick = { onExportImage(report, title) },
                        )
                        ExportButton(
                            label = "ICS",
                            testTag = "report_export_ics",
                            onClick = { onExportIcs(report, title) },
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    Text(
                text = "ICS 可导入系统日历，位置由系统决定",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (dateTarget != null) {
        val initial = if (dateTarget == ReportDateTarget.START) start else end
        LedgerCalendarDatePickerDialog(
            initialDate = initial,
            today = state.today,
            title = if (dateTarget == ReportDateTarget.START) "选择开始日期" else "选择结束日期",
            testTag = if (dateTarget == ReportDateTarget.START) {
                "report_start_picker"
            } else {
                "report_end_picker"
            },
            confirmTag = if (dateTarget == ReportDateTarget.START) {
                "report_start_confirm"
            } else {
                "report_end_confirm"
            },
            onDismiss = { dateTargetName = null },
            onConfirm = { picked ->
                if (dateTarget == ReportDateTarget.START) {
                    startText = picked.toString()
                    if (picked.isAfter(end)) {
                        endText = picked.toString()
                    }
                } else {
                    endText = picked.toString()
                    if (picked.isBefore(start)) {
                        startText = picked.toString()
                    }
                }
                dateTargetName = null
            },
        )
    }
}

@Composable
private fun ReportDateRow(
    label: String,
    value: LocalDate,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = WorkLedgerTokens.RowMinHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = WorkLedgerTokens.CardPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = IosLabel,
        )
        Text(
            text = reportDateFormatter.format(value),
            style = MaterialTheme.typography.bodyLarge,
            color = IosBlue,
        )
        Text(
            text = "  ›",
            style = MaterialTheme.typography.bodyLarge,
            color = IosTertiaryLabel,
        )
    }
}

@Composable
private fun ReportPresetRow(
    onThisMonth: () -> Unit,
    onLastThreeMonths: () -> Unit,
    onThisYear: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ReportPreset("本月", "report_preset_month", onThisMonth)
        ReportPreset("近 3 个月", "report_preset_quarter", onLastThreeMonths)
        ReportPreset("本年", "report_preset_year", onThisYear)
    }
}

@Composable
private fun RowScope.ReportPreset(label: String, testTag: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 44.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(WorkLedgerTokens.InnerRadius),
        color = IosFill,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
            style = MaterialTheme.typography.labelMedium,
            color = IosBlue,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun YearArrow(
    symbol: String,
    description: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .size(WorkLedgerTokens.TouchTarget)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(WorkLedgerTokens.InnerRadius),
        color = IosFill,
    ) {
        Text(
            text = symbol,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            style = MaterialTheme.typography.titleLarge,
            color = IosBlue,
        )
    }
    Spacer(Modifier.width(4.dp))
}

@Composable
private fun ReportSummaryCard(
    report: WorkReport,
    title: String,
    comparison: ReportComparison,
    annual: Boolean,
) {
    var detailsExpanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorkLedgerTokens.PrimaryCardRadius),
        color = ElevatedBackground,
        border = BorderStroke(0.5.dp, IosSeparator.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(WorkLedgerTokens.CardPadding)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 2,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "总工时",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosSecondaryLabel,
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = WorkLedgerMath.formatHours(report.totalMinutes),
                            modifier = Modifier.testTag("report_summary_minutes"),
                            style = MaterialTheme.typography.displayMedium,
                            color = IosLabel,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = " 小时",
                            modifier = Modifier.padding(bottom = 7.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = IosSecondaryLabel,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "预计应发",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosSecondaryLabel,
                    )
                    Text(
                        text = WorkLedgerMath.formatMoney(report.expectedPayCents),
                        modifier = Modifier.testTag("report_summary_pay"),
                        style = MaterialTheme.typography.titleLarge,
                        color = IosGreen,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorkLedgerTokens.InnerRadius),
                color = IosGreenSoft,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    ReportFact("出勤", "${report.workingDays} 天", Modifier.weight(1f))
                    ReportFact("休息", "${report.restDays} 天", Modifier.weight(1f))
                    ReportFact("请假", "${report.leaveDays} 天", Modifier.weight(1f))
                    ReportFact(
                        "加班",
                        WorkLedgerMath.formatHoursWithUnit(report.overtimeMinutes),
                        Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            ReportComparisonStrip(
                comparison = comparison,
                annual = annual,
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "完整周期 ${report.fullCycleCount} 个 · " +
                        "收入构成按当前配置估算",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
                TextButton(
                    onClick = { detailsExpanded = !detailsExpanded },
                    modifier = Modifier
                        .heightIn(min = WorkLedgerTokens.TouchTarget)
                        .testTag("report_income_details"),
                ) {
                    Text(
                        text = if (detailsExpanded) "收起明细" else "查看明细",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosBlue,
                    )
                }
            }
            if (detailsExpanded) {
                IosDivider(startPadding = 0.dp)
                Spacer(Modifier.height(8.dp))
                ReportMoneyLine("逐日工时收入", report.dayIncomeCents)
                ReportMoneyLine("完整周期津贴与全勤", report.allowanceCents)
                ReportMoneyLine("一次性收入", report.oneTimeIncomeCents)
                ReportMoneyLine(
                    "扣款",
                    report.fixedDeductionCents + report.oneTimeDeductionCents,
                    negative = true,
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text = "逐日收入按当前配置估算，不含社保与个税",
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
        }
    }
}

@Composable
private fun ReportFact(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = IosLabel,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
        )
    }
}

@Composable
private fun ReportComparisonStrip(
    comparison: ReportComparison,
    annual: Boolean,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_comparison"),
        shape = RoundedCornerShape(WorkLedgerTokens.InnerRadius),
        color = IosBlueSoft.copy(alpha = 0.62f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(
                text = if (annual) "较上年" else "较上期",
                style = MaterialTheme.typography.labelMedium,
                color = IosBlue,
            )
            Text(
                text = "${reportDateFormatter.format(comparison.previousStart)} 至 " +
                    reportDateFormatter.format(comparison.previousEnd),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
            )
            Spacer(Modifier.height(6.dp))
            if (!comparison.hasPreviousData) {
                Text(
                    text = "上期暂无记录，暂不计算变化",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            } else {
                Row(modifier = Modifier.fillMaxWidth()) {
                    ReportComparisonFact(
                        label = "工时",
                        value = comparisonValue(
                            comparison.minutesPercent,
                            comparison.minutesDelta,
                            " 分钟",
                            " 小时",
                        ),
                        positive = comparison.minutesDelta >= 0,
                        modifier = Modifier.weight(1f),
                    )
                    ReportComparisonFact(
                        label = "出勤",
                        value = signedDays(comparison.workingDaysDelta),
                        positive = comparison.workingDaysDelta >= 0,
                        modifier = Modifier.weight(1f),
                    )
                    ReportComparisonFact(
                        label = "逐日收入",
                        value = signedMoney(comparison.dayIncomeDeltaCents),
                        positive = comparison.dayIncomeDeltaCents >= 0,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportComparisonFact(
    label: String,
    value: String,
    positive: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = when {
                value == "持平" -> IosSecondaryLabel
                positive -> IosGreen
                else -> IosOrange
            },
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
            maxLines = 1,
        )
    }
}

private fun comparisonValue(
    percent: Int?,
    delta: Int,
    minuteSuffix: String,
    hourSuffix: String,
): String = when {
    delta == 0 -> "持平"
    percent != null -> {
        val sign = if (percent >= 0) "增加 " else "减少 "
        "$sign${kotlin.math.abs(percent)}%"
    }
    delta > 0 -> "+${delta}$minuteSuffix"
    else -> "${delta}$hourSuffix"
}

private fun signedDays(delta: Int): String = when {
    delta == 0 -> "持平"
    delta > 0 -> "+$delta 天"
    else -> "$delta 天"
}

private fun signedMoney(delta: Long): String = when {
    delta == 0L -> "持平"
    delta > 0 -> "+${WorkLedgerMath.formatMoney(delta)}"
    else -> "-${WorkLedgerMath.formatMoney(-delta)}"
}

@Composable
private fun ReportMoneyLine(
    label: String,
    cents: Long,
    negative: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = IosSecondaryLabel,
        )
        Text(
            text = if (negative && cents > 0) {
                "-${WorkLedgerMath.formatMoney(cents)}"
            } else {
                WorkLedgerMath.formatMoney(cents)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (negative && cents > 0) IosOrange else IosLabel,
        )
    }
}

@Composable
private fun ReportMonthlyCard(
    rows: List<ReportMonthRow>,
    maxMinutes: Int,
    prorationTag: String? = null,
) {
    IosGroup(modifier = Modifier.testTag("report_monthly_card")) {
        if (prorationTag != null) {
            Text(
                text = prorationTag,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_proration_tag")
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelSmall,
                color = IosTertiaryLabel,
                maxLines = 1,
            )
            ReportDivider()
        }
        if (rows.isEmpty()) {
            Text(
                text = "暂无月度数据",
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = IosSecondaryLabel,
                textAlign = TextAlign.Center,
            )
        } else {
            rows.forEachIndexed { index, row ->
                if (index > 0) ReportDivider()
                ReportMonthLine(row = row, maxMinutes = maxMinutes)
            }
        }
    }
}

@Composable
private fun ReportMonthLine(row: ReportMonthRow, maxMinutes: Int) {
    val fraction = if (maxMinutes <= 0) 0f else {
        (row.totalMinutes.toFloat() / maxMinutes).coerceIn(0f, 1f)
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${row.month.year}年${row.month.monthValue}月",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
            )
            Text(
                text = WorkLedgerMath.formatHoursWithUnit(row.totalMinutes),
                style = MaterialTheme.typography.titleSmall,
                color = IosLabel,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = WorkLedgerMath.formatMoney(row.estimatedIncomeCents),
                style = MaterialTheme.typography.labelMedium,
                color = IosGreen,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(IosFill),
            ) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(IosBlue),
                )
            }
        }
        Text(
            text = "出勤 ${row.workingDays} 天 · 请假 ${row.leaveDays} 天",
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
        )
    }
}

@Composable
private fun RowScope.ExportButton(
    label: String,
    testTag: String,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 46.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            0.8.dp,
            if (primary) IosBlue else IosSeparator,
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (primary) IosBlueSoft else ElevatedBackground,
            contentColor = IosBlue,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun ReportDivider() {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp),
        color = IosSeparator.copy(alpha = 0.45f),
    ) {
        Spacer(Modifier.height(0.5.dp))
    }
}

private fun parseReportDate(value: String): LocalDate? =
    runCatching { LocalDate.parse(value) }.getOrNull()
