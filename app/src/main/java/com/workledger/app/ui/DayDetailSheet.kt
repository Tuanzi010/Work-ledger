package com.workledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.workledger.app.domain.DayIncome
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFillSecondary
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
import com.workledger.app.ui.theme.PrimaryButtonBlue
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
    onSelectDate: ((LocalDate) -> Unit)? = null,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val maxSheetHeight = (
        LocalConfiguration.current.screenHeightDp * DAY_DETAIL_MAX_HEIGHT_FRACTION
    ).dp.coerceAtLeast(300.dp)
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
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = ElevatedBackground,
        scrimColor = Color.Black.copy(alpha = 0.42f),
        contentColor = IosLabel,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 5.dp)
                    .background(IosSeparator, CircleShape),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .testTag("day_detail_sheet")
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${date.monthValue}月${date.dayOfMonth}日",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 23.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = IosLabel,
                        )
                        if (isToday) {
                            Spacer(Modifier.width(8.dp))
                            TodayBadge()
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (onSelectDate != null) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = "前一天",
                                        onClick = { onSelectDate(date.minusDays(1)) },
                                    )
                                    .semantics { contentDescription = "前一天" },
                                contentAlignment = Alignment.Center,
                            ) {
                                LedgerSymbolGlyph(
                                    symbol = "chevL",
                                    tint = IosTertiaryLabel,
                                    size = 15.dp,
                                )
                            }
                        }
                        Text(
                            text = "${date.year}年 · ${
                                date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.CHINA)
                            }",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = IosSecondaryLabel,
                        )
                        if (onSelectDate != null) {
                            val canGoNext = !date.plusDays(1).isAfter(today)
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (canGoNext) {
                                            Modifier.clickable(
                                                role = Role.Button,
                                                onClickLabel = "后一天",
                                                onClick = { onSelectDate(date.plusDays(1)) },
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .semantics { contentDescription = "后一天" },
                                contentAlignment = Alignment.Center,
                            ) {
                                LedgerSymbolGlyph(
                                    symbol = "chevR",
                                    tint = if (canGoNext) {
                                        IosTertiaryLabel
                                    } else {
                                        IosTertiaryLabel.copy(alpha = 0.35f)
                                    },
                                    size = 15.dp,
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(IosFillSecondary)
                        .testTag("day_detail_close")
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "关闭",
                            onClick = onDismiss,
                        )
                        .semantics { contentDescription = "关闭" },
                    contentAlignment = Alignment.Center,
                ) {
                    LedgerSymbolGlyph(
                        symbol = "close",
                        tint = IosSecondaryLabel,
                        size = 16.dp,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
            ) {
                when (record.status) {
                    DayStatus.WORKING -> WorkingHero(
                        record = record,
                        regularMinutes = regular,
                        overtimeMinutes = overtime,
                    )

                    DayStatus.REST -> StatusHero(
                        iconSymbol = "coffee",
                        label = "休息",
                        description = "不计入本月工时，当天保留休息标记",
                        accent = IosSecondaryLabel,
                        background = IosFillSecondary,
                    )

                    DayStatus.LEAVE -> StatusHero(
                        iconSymbol = "leave",
                        label = "请假",
                        description = leaveDescription(record),
                        accent = IosOrange,
                        background = IosOrangeSoft,
                    )
                }

                if (record.status == DayStatus.WORKING && settings.hasIncomeConfigured) {
                    Spacer(Modifier.height(10.dp))
                    DayIncomeCard(
                        income = income,
                        settings = settings,
                        effectiveHourlyRateCents = effectiveHourlyRate,
                        allocatedByCycle = allocation != null,
                    )
                }

                if (record.status == DayStatus.LEAVE) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(IosFillSecondary, RoundedCornerShape(18.dp))
                            .padding(vertical = 12.dp),
                    ) {
                        DetailFact(
                            modifier = Modifier.weight(1f),
                            label = "请假类型",
                            value = record.leaveType?.label ?: "未分类",
                        )
                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .height(30.dp)
                                .background(IosSeparator),
                        )
                        DetailFact(
                            modifier = Modifier.weight(1f),
                            label = "请假时长",
                            value = record.leavePortion.label,
                        )
                    }
                    if (record.leavePaid && settings.hasIncomeConfigured) {
                        Spacer(Modifier.height(10.dp))
                        DayIncomeCard(
                            income = income,
                            settings = settings,
                            effectiveHourlyRateCents = effectiveHourlyRate,
                            allocatedByCycle = false,
                        )
                    }
                }

                if (record.note.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(IosFillSecondary, RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        LedgerSymbolGlyph(
                            symbol = "note",
                            tint = IosSecondaryLabel,
                            size = 17.dp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        Text(
                            text = record.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = IosLabel,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            if (allowEdit) {
                IosPrimaryButton(
                    label = "修改记录",
                    onClick = onEdit,
                    containerColor = PrimaryButtonBlue,
                    modifier = Modifier.testTag("day_detail_primary"),
                )
            } else {
                Text(
                    text = "未来日期的计划不可直接修改",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall,
                    color = IosOrange,
                    textAlign = TextAlign.Center,
                )
            }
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
            .background(IosFillSecondary, RoundedCornerShape(18.dp))
            .padding(horizontal = 15.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "当日预计收入",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = WorkLedgerMath.formatMoney(income.totalPayCents),
                    modifier = Modifier.testTag("day_income"),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 23.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = IosGreen,
                )
            }
            Surface(
                shape = CircleShape,
                color = ElevatedBackground,
            ) {
                Text(
                    text = if (settings.incomeMode != IncomeMode.HOURLY) {
                        "${settings.incomeMode.label}折算 ¥${WorkLedgerMath.formatHourlyRate(
                            effectiveHourlyRateCents,
                        )}/h"
                    } else {
                        "¥${WorkLedgerMath.formatHourlyRate(settings.hourlyRateCents)}/h"
                    },
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = IosSecondaryLabel,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = breakdown,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFeatureSettings = "tnum",
            ),
            color = IosSecondaryLabel,
        )
        if (allocatedByCycle) {
            Spacer(Modifier.height(3.dp))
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
    return "$type · $portion · $pay"
}

@Composable
private fun WorkingHero(
    record: WorkDay,
    regularMinutes: Int,
    overtimeMinutes: Int,
) {
    val night = record.shift == ShiftType.NIGHT
    val templatePalette = record.shiftColorKey?.palette()
    val accent = templatePalette?.accent ?: if (night) IosIndigo else IosBlue
    val soft = templatePalette?.soft ?: if (night) IosIndigoSoft else IosBlueSoft
    val timed = WorkLedgerMath.calculateTimedWork(record)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = IosFillSecondary,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LedgerIconTile(
                    symbol = if (night) "moon" else "sun",
                    background = soft,
                    tint = accent,
                    tileSize = 38.dp,
                    cornerRadius = 12.dp,
                    iconSize = 20.dp,
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "本次工时",
                        style = MaterialTheme.typography.labelSmall,
                        color = IosSecondaryLabel,
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = WorkLedgerMath.formatHours(record.totalMinutes),
                            modifier = Modifier.testTag("day_detail_hours"),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 36.sp,
                                lineHeight = 40.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = IosLabel,
                        )
                        Text(
                            text = "小时",
                            modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = soft,
                ) {
                    Text(
                        text = record.shiftTemplateName ?: record.shift.label,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = ElevatedBackground,
                ) {
                    Text(
                        text = "正常 ${WorkLedgerMath.formatHoursWithUnit(regularMinutes)}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = IosSecondaryLabel,
                    )
                }
                if (overtimeMinutes > 0) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = IosOrangeSoft,
                    ) {
                        Text(
                            text = "加班 ${WorkLedgerMath.formatHoursWithUnit(overtimeMinutes)}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = IosOrange,
                        )
                    }
                }
            }
            timed?.let { calculation ->
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            ElevatedBackground,
                            RoundedCornerShape(12.dp),
                        )
                        .testTag("day_detail_time_range")
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = WorkLedgerMath.formatMinuteOfDay(
                            record.startMinuteOfDay ?: 0,
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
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
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = IosLabel,
                    )
                    if (calculation.crossesMidnight) {
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "次日",
                            modifier = Modifier
                                .background(IosOrangeSoft, CircleShape)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = IosOrange,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "休息 ${
                            WorkLedgerMath.formatHoursWithUnit(calculation.breakMinutes)
                        }",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = IosSecondaryLabel,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusHero(
    iconSymbol: String,
    label: String,
    description: String,
    accent: Color,
    background: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LedgerIconTile(
            symbol = iconSymbol,
            background = accent.copy(alpha = 0.14f),
            tint = accent,
            tileSize = 44.dp,
            cornerRadius = 14.dp,
            iconSize = 22.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                ),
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
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = IosBlue,
        )
    }
}

private const val DAY_DETAIL_MAX_HEIGHT_FRACTION = 0.56f
