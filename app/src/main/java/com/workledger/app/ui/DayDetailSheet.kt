package com.workledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.DayIncome
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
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
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailSheet(
    date: LocalDate,
    record: WorkDay,
    settings: UserSettings,
    holidayPayMultiplierBp: Int? =
        settings.holidayPay.effectiveMultiplier(date),
    scheduledWorkdayOverrides: Map<LocalDate, Boolean> = emptyMap(),
    isToday: Boolean,
    allowEdit: Boolean = true,
    /** 被点开那天所属工资周期的全部记录；阈值档必须靠它算周期分配。 */
    cycleRecords: List<WorkDay> = emptyList(),
    /** 真实今天。「已发生」过滤的基准永远是它，不是被点开那天。 */
    today: LocalDate = LocalDate.now(),
    /** 与收入计算同源的节假日倍率表；它的键决定哪些日期不进池。 */
    holidayPayMultipliers: Map<LocalDate, Int> = settings.holidayPayMultipliers(),
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cycle = settings.payCycleContaining(date)
    val scheduledWorkday = scheduledWorkdayOverrides[date]
        ?: (date.dayOfWeek in settings.workdays)
    val plannedDays = WorkLedgerMath.plannedDays(
        start = cycle.start,
        end = cycle.end,
        workdays = settings.workdays,
        scheduledWorkdayOverrides = scheduledWorkdayOverrides,
    )
    // 阈值档下「某天的加班」取决于整周期的分配，不是单日独立计算。
    val allocation = WorkLedgerMath.cycleOvertimeAllocation(
        days = cycleRecords,
        settings = settings,
        cycle = cycle,
        holidayPayMultipliers = holidayPayMultipliers,
        scheduledWorkdayOverrides = scheduledWorkdayOverrides,
        asOf = today,
    )
    val dayAllocation = allocation?.forDate(record.date)
    val overtimeThreshold = allocation?.thresholdMinutes ?: 0
    val overtime = WorkLedgerMath.effectiveOvertimeMinutes(
        day = record,
        standardMinutes = settings.standardMinutes,
        workdays = settings.workdays,
        isScheduledWorkday = scheduledWorkday,
        allocation = dayAllocation,
    )
    val regular = (record.totalMinutes - overtime).coerceAtLeast(0)
    val income = WorkLedgerMath.calculateDayIncomeForSettings(
        day = record,
        settings = settings,
        plannedDayCount = plannedDays,
        holidayPayMultiplierBp = holidayPayMultiplierBp,
        isScheduledWorkday = scheduledWorkday,
        allocation = dayAllocation,
        overtimeThresholdMinutes = overtimeThreshold,
    )
    val effectiveHourlyRate = if (overtimeThreshold > 0) {
        WorkLedgerMath.thresholdDerivedHourlyRateCents(settings, overtimeThreshold)
    } else {
        WorkLedgerMath.derivedHourlyRateCents(
            settings = settings,
            plannedDays = plannedDays,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ElevatedBackground,
        contentColor = IosLabel,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 5.dp)
                    .size(width = 36.dp, height = 5.dp)
                    .background(IosSeparator, CircleShape),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("day_detail_sheet")
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${date.monthValue}月${date.dayOfMonth}日",
                            style = MaterialTheme.typography.headlineLarge,
                            color = IosLabel,
                        )
                        if (isToday) {
                            Spacer(Modifier.width(8.dp))
                            TodayBadge()
                        }
                    }
                    Text(
                        text = "${date.year}年 · ${
                            date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.CHINA)
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "关闭",
                        style = MaterialTheme.typography.labelLarge,
                        color = IosBlue,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            when (record.status) {
                DayStatus.WORKING -> WorkingHero(
                    record = record,
                    overtimeMinutes = overtime,
                )

                DayStatus.REST -> StatusHero(
                    label = "休息",
                    description = "这一天不计入工时，但会留在月历里",
                    accent = IosSecondaryLabel,
                    background = IosFill,
                )

                DayStatus.LEAVE -> StatusHero(
                    label = "请假",
                    description = leaveDescription(record),
                    accent = IosOrange,
                    background = IosOrangeSoft,
                )
            }

            if (record.status == DayStatus.WORKING) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IosFill, RoundedCornerShape(16.dp))
                        .padding(vertical = 14.dp),
                ) {
                    DetailFact(
                        modifier = Modifier.weight(1f),
                        label = "正常工时",
                        value = WorkLedgerMath.formatHoursWithUnit(regular),
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(32.dp)
                            .background(IosSeparator),
                    )
                    DetailFact(
                        modifier = Modifier.weight(1f),
                        label = "加班工时",
                        value = WorkLedgerMath.formatHoursWithUnit(overtime),
                    )
                }
                if (settings.hasIncomeConfigured) {
                    Spacer(Modifier.height(12.dp))
                    DayIncomeCard(
                        income = income,
                        settings = settings,
                        effectiveHourlyRateCents = effectiveHourlyRate,
                        allocatedByCycle = allocation != null,
                    )
                }
            }

            if (record.status == DayStatus.LEAVE) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IosFill, RoundedCornerShape(16.dp))
                        .padding(vertical = 14.dp),
                ) {
                    DetailFact(
                        modifier = Modifier.weight(1f),
                        label = "请假类型",
                        value = record.leaveType?.label ?: "未分类",
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(32.dp)
                            .background(IosSeparator),
                    )
                    DetailFact(
                        modifier = Modifier.weight(1f),
                        label = "请假时长",
                        value = record.leavePortion.label,
                    )
                }
                if (record.leavePaid && settings.hasIncomeConfigured) {
                    Spacer(Modifier.height(12.dp))
                    DayIncomeCard(
                        income = income,
                        settings = settings,
                        effectiveHourlyRateCents = effectiveHourlyRate,
                        allocatedByCycle = false,
                    )
                }
            }

            if (record.note.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "备注",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosSecondaryLabel,
                )
                Spacer(Modifier.height(7.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IosFill, RoundedCornerShape(16.dp))
                        .padding(horizontal = 15.dp, vertical = 13.dp),
                ) {
                    Text(
                        text = record.note,
                        style = MaterialTheme.typography.bodyLarge,
                        color = IosLabel,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            if (allowEdit) {
                IosPrimaryButton(
                    label = "修改这一天的记录",
                    onClick = onEdit,
                    modifier = Modifier.testTag("day_detail_primary"),
                )
            } else {
                Text(
                    text = "这是未来日期的记录，不能在这里修改",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall,
                    color = IosOrange,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "支持总时长和上下班时间两种记法，点日历空白日期可补记",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DayIncomeCard(
    income: DayIncome,
    settings: UserSettings,
    effectiveHourlyRateCents: Int,
    allocatedByCycle: Boolean = false,
) {
    val breakdown = buildString {
        if (income.paidLeaveMinutes > 0) {
            append("计薪请假 ")
            append(WorkLedgerMath.formatHoursWithUnit(income.paidLeaveMinutes))
        }
        if (income.regularMinutes > 0) {
            if (isNotEmpty()) append(" + ")
            append(if (settings.incomeMode != IncomeMode.HOURLY) "基本 " else "正常 ")
            append(WorkLedgerMath.formatHoursWithUnit(income.regularMinutes))
            if (settings.incomeMode == IncomeMode.HOURLY) {
                append(" × ¥")
                append(WorkLedgerMath.formatHourlyRate(settings.hourlyRateCents))
            }
        }
        if (income.overtimeMinutes > 0) {
            if (isNotEmpty()) append(" + ")
            if (income.holidayPay) {
                append("法定节假日 ")
            } else if (income.regularMinutes == 0) {
                append("休息日 ")
            } else {
                append("加班 ")
            }
            append(WorkLedgerMath.formatHoursWithUnit(income.overtimeMinutes))
            val fixedRate = income.overtimeHourlyRateCents
            if (fixedRate != null) {
                append(" × ¥")
                append(WorkLedgerMath.formatHourlyRate(fixedRate))
                append("/小时")
            } else {
                append(" × ")
                append(WorkLedgerMath.formatMultiplier(income.overtimeMultiplierBp))
            }
            if (settings.incomeMode != IncomeMode.HOURLY && fixedRate == null) {
                append("（折算 ¥")
                append(WorkLedgerMath.formatHourlyRate(effectiveHourlyRateCents))
                append("/h）")
            }
        }
        if (isEmpty()) append("没有可估算的工时")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(IosGreenSoft, RoundedCornerShape(16.dp))
            .padding(horizontal = 15.dp, vertical = 13.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "当日预计收入",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosSecondaryLabel,
                )
                Text(
                    text = WorkLedgerMath.formatMoney(income.totalPayCents),
                    modifier = Modifier.testTag("day_income"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = IosGreen,
                )
            }
            Text(
                text = if (settings.incomeMode != IncomeMode.HOURLY) {
                    "${settings.incomeMode.label}折算 ¥${WorkLedgerMath.formatHourlyRate(
                        effectiveHourlyRateCents,
                    )}/h"
                } else {
                    "¥${WorkLedgerMath.formatHourlyRate(settings.hourlyRateCents)}/h"
                },
                modifier = Modifier
                    .background(ElevatedBackground.copy(alpha = 0.72f), CircleShape)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = breakdown,
            style = MaterialTheme.typography.bodySmall,
            color = IosSecondaryLabel,
        )
        Text(
            text = "仅按这一天的工时估算，不含周期津贴、扣款与税费",
            style = MaterialTheme.typography.labelSmall,
            color = IosTertiaryLabel,
        )
        if (allocatedByCycle) {
            Text(
                text = "加班按本周期阈值分配得出，补记或修改周期内任一天会重新计算",
                modifier = Modifier.testTag("day_income_cycle_note"),
                style = MaterialTheme.typography.labelSmall,
                color = IosOrange,
            )
        }
    }
}

private fun leaveDescription(record: WorkDay): String {
    val type = record.leaveType?.label ?: "请假"
    val portion = record.leavePortion.label
    val pay = if (record.leavePaid) "计薪" else "不计薪"
    return "$type · $portion · $pay；当天不计入实际出勤工时"
}

@Composable
private fun WorkingHero(
    record: WorkDay,
    overtimeMinutes: Int,
) {
    val night = record.shift == ShiftType.NIGHT
    val templatePalette = record.shiftColorKey?.palette()
    val accent = templatePalette?.accent ?: if (night) IosIndigo else IosGreen
    val background = templatePalette?.soft ?: if (night) IosIndigoSoft else IosGreenSoft
    val timed = WorkLedgerMath.calculateTimedWork(record)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = background,
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 17.dp)) {
            Text(
                text = "当天工时",
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = WorkLedgerMath.formatHours(record.totalMinutes),
                    modifier = Modifier.testTag("day_detail_hours"),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp),
                    color = accent,
                )
                Text(
                    text = "小时",
                    modifier = Modifier.padding(start = 5.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosSecondaryLabel,
                )
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .background(ElevatedBackground.copy(alpha = 0.78f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(accent, CircleShape),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = record.shiftTemplateName ?: record.shift.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = if (overtimeMinutes > 0) {
                    "其中加班 ${WorkLedgerMath.formatHoursWithUnit(overtimeMinutes)}"
                } else {
                    "没有记加班"
                },
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
            timed?.let { calculation ->
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            ElevatedBackground.copy(alpha = 0.58f),
                            RoundedCornerShape(10.dp),
                        )
                        .testTag("day_detail_time_range")
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = WorkLedgerMath.formatMinuteOfDay(
                            record.startMinuteOfDay ?: 0,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = IosLabel,
                    )
                    Text(
                        text = "  →  ",
                        style = MaterialTheme.typography.labelSmall,
                        color = IosTertiaryLabel,
                    )
                    Text(
                        text = WorkLedgerMath.formatMinuteOfDay(
                            record.endMinuteOfDay ?: 0,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = IosLabel,
                    )
                    if (calculation.crossesMidnight) {
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "次日",
                            modifier = Modifier
                                .background(IosOrangeSoft, CircleShape)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = IosOrange,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "休息 ${
                            WorkLedgerMath.formatHoursWithUnit(calculation.breakMinutes)
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = IosSecondaryLabel,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusHero(
    label: String,
    description: String,
    accent: androidx.compose.ui.graphics.Color,
    background: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(20.dp))
            .padding(horizontal = 18.dp, vertical = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(accent.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label.take(1),
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
            )
        }
        Spacer(Modifier.width(13.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium,
                color = IosLabel,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
        }
    }
}

@Composable
private fun DetailFact(
    modifier: Modifier,
    label: String,
    value: String,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = IosLabel,
        )
    }
}

@Composable
private fun TodayBadge() {
    Box(
        modifier = Modifier
            .background(IosBlueSoft, CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = "今天",
            style = MaterialTheme.typography.labelSmall,
            color = IosBlue,
        )
    }
}
