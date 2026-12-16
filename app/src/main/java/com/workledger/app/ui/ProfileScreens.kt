package com.workledger.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.workledger.app.BuildConfig
import com.workledger.app.domain.CustomIncomeCadence
import com.workledger.app.domain.CustomIncomeRule
import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.HolidayCatalog
import com.workledger.app.domain.HolidayPaySettings
import com.workledger.app.domain.GoalPeriodMode
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.IncomeAdjustmentType
import com.workledger.app.domain.OvertimeMode
import com.workledger.app.domain.PayCycle
import com.workledger.app.domain.MonthlyPayCycleSchedule
import com.workledger.app.domain.WeeklyPayConfig
import com.workledger.app.domain.WeeklyPayCycleSchedule
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.TimeEntryMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.domain.WorkProfile
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.data.ProfileArchiveImportMode
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.HolidayAccentRoseDark
import com.workledger.app.ui.theme.HolidayAccentRoseLight
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosFillSecondary
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosIndigo
import com.workledger.app.ui.theme.IosIndigoSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosTeal
import com.workledger.app.ui.theme.IosTealSoft
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.LocalLedgerDarkTheme
import com.workledger.app.ui.theme.WorkLedgerTokens
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

data class ProfileYearSnapshot(
    val totalMinutes: Int,
    val expectedPayCents: Long?,
    val recordedDays: Int,
)

@Composable
fun ProfileScreen(
    settings: UserSettings,
    today: LocalDate,
    currentProfile: WorkProfile,
    profileCount: Int,
    onOpenSettings: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenIncomeSettings: () -> Unit,
    onOpenIncomeAdjustments: () -> Unit,
    onOpenOvertimeSettings: () -> Unit,
    onOpenWorkSettings: () -> Unit,
    onOpenShiftTemplates: () -> Unit,
    onOpenRotation: () -> Unit,
    onOpenHolidays: () -> Unit,
    catalog: HolidayCatalog = HolidayCatalog.builtin,
    overrideCount: Int = 0,
    appLockEnabled: Boolean = false,
    shiftTemplateCount: Int = 0,
    closeoutCountThisYear: Int = 0,
    onOpenCloseoutHistory: (() -> Unit)? = null,
    yearSnapshot: ProfileYearSnapshot? = null,
    onOpenGlobalSearch: (() -> Unit)? = null,
) {
    val darkTheme = LocalLedgerDarkTheme.current
    val roseAccent = if (darkTheme) HolidayAccentRoseDark else HolidayAccentRoseLight
    val roseSoft = if (darkTheme) Color(0x26FF6B92) else Color(0xFFFFEDF2)
    val upcomingHolidays = catalog.upcoming(today)
    val activeHoliday = upcomingHolidays.firstOrNull { it.contains(today) }
    val holidaySubtitle = when {
        activeHoliday?.isConfirmed == true ->
            "放假中 · ${activeHoliday.name} · ${
                formatProfileHolidayRange(activeHoliday.start, activeHoliday.end)
            }"

        activeHoliday != null ->
            "${activeHoliday.name} · 放假安排待公布"

        upcomingHolidays.isNotEmpty() -> {
            val next = upcomingHolidays.first()
            val status = if (next.isConfirmed) "下一假期" else "下一节日"
            val pending = if (next.isConfirmed) "" else " · 待公布"
            "$status · ${next.name} · ${
                formatProfileHolidayRange(
                    start = next.start,
                    end = next.end,
                    includeYear = false,
                )
            }$pending"
        }

        else -> "暂无假期，可导入本地更新包"
    }
    val holidayDetail = if (overrideCount > 0) {
        "$holidaySubtitle · 自建 $overrideCount"
    } else {
        holidaySubtitle
    }
    val scrollState = rememberScrollState()
    val pageHorizontal = LocalWorkLedgerWindowSpec.current
        .horizontalPagePaddingDp.dp
    val collapsed = rememberTopBarCollapsed(scrollState)

    Column(modifier = Modifier.fillMaxSize().testTag("profile_screen")) {
        WorkLedgerTopBar(
            title = "我的",
            subtitle = "",
            leadingMark = TopBarMark.PROFILE,
            showLeadingMark = false,
            collapsed = collapsed,
            testTag = "profile_top_bar",
            trailing = {
                if (onOpenGlobalSearch != null) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ElevatedBackground)
                            .testTag("profile_global_search")
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "全库搜索",
                                onClick = onOpenGlobalSearch,
                            )
                            .semantics { contentDescription = "全库搜索" },
                        contentAlignment = Alignment.Center,
                    ) {
                        LedgerSymbolGlyph(
                            symbol = "搜",
                            tint = IosLabel,
                            size = 19.dp,
                        )
                    }
                }
            },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .testTag("profile_scroll")
                .padding(horizontal = pageHorizontal),
        ) {
            Spacer(Modifier.height(4.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_current_work")
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "管理或切换工作档案",
                        onClick = onOpenProfiles,
                    ),
                shape = RoundedCornerShape(WorkLedgerTokens.CardRadius),
                color = ElevatedBackground,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 15.dp, vertical = 11.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF2563EB),
                                            Color(0xFF6941C6),
                                        ),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            LedgerSymbolGlyph(
                                symbol = "工",
                                tint = Color.White,
                                size = 23.dp,
                            )
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentProfile.name,
                                modifier = Modifier.testTag("profile_current_work_name"),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                ),
                                color = IosLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (profileCount > 1) {
                                    "$profileCount 份工作档案 · ${settings.incomeMode.label} · ${
                                        WorkLedgerMath.formatHoursWithUnit(settings.standardMinutes)
                                    }"
                                } else {
                                    "${settings.incomeMode.label} · ${settings.defaultShift.label} ${
                                        WorkLedgerMath.formatHoursWithUnit(settings.standardMinutes)
                                    } · 每周 ${settings.workdays.size} 天"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = IosSecondaryLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = IosFillSecondary,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                LedgerSymbolGlyph(
                                    symbol = "swap",
                                    tint = IosLabel,
                                    size = 14.dp,
                                )
                                Text(
                                    text = "切换",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IosLabel,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (yearSnapshot != null) {
                        Spacer(Modifier.height(9.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(IosSeparator.copy(alpha = 0.7f)),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_year_stats"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ProfileStatCell(
                                modifier = Modifier.weight(1f),
                                label = "今年工时",
                                value = WorkLedgerMath.formatHours(yearSnapshot.totalMinutes),
                                unit = "h",
                            )
                            Box(
                                modifier = Modifier
                                    .width(0.5.dp)
                                    .height(30.dp)
                                    .background(IosSeparator.copy(alpha = 0.7f)),
                            )
                            val formattedAnnualPay = yearSnapshot.expectedPayCents?.let { cents ->
                                if (cents >= 1_000_000L) {
                                    "¥%.1f".format(cents / 100_000.0) to "k"
                                } else {
                                    WorkLedgerMath.formatMoney(cents).removeSuffix(".00") to ""
                                }
                            }
                            ProfileStatCell(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 14.dp),
                                label = "今年预计",
                                value = formattedAnnualPay?.first ?: "未设置",
                                unit = formattedAnnualPay?.second.orEmpty(),
                            )
                            Box(
                                modifier = Modifier
                                    .width(0.5.dp)
                                    .height(30.dp)
                                    .background(IosSeparator.copy(alpha = 0.7f)),
                            )
                            ProfileStatCell(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 14.dp),
                                label = "已记录",
                                value = yearSnapshot.recordedDays.toString(),
                                unit = "天",
                            )
                        }
                    }
                }
            }

        Spacer(Modifier.height(10.dp))
        IosSectionHeader(text = "工作与收入")
        IosGroup {
            ProfileNavigationRow(
                symbol = "¥",
                title = "收入设置",
                subtitle = when {
                    !settings.hasIncomeConfigured -> when (settings.incomeMode) {
                        IncomeMode.HOURLY -> "未设置时薪，收入估算关闭"
                        IncomeMode.DAILY -> "未设置日薪，收入估算关闭"
                        IncomeMode.MONTHLY -> "未设置月薪，收入估算关闭"
                        IncomeMode.WEEKLY -> "未设置周薪，收入估算关闭"
                    }

                    settings.incomeMode == IncomeMode.HOURLY ->
                        "时薪 ¥${WorkLedgerMath.formatHourlyRate(settings.hourlyRateCents)}" +
                            " · ${settings.payCycleStartDay}–${settings.payCycleEndDay}日"

                    settings.incomeMode == IncomeMode.DAILY ->
                        "日薪 ${WorkLedgerMath.formatMoney(settings.dailySalaryCents.toLong())}" +
                            " · ${settings.payCycleStartDay}–${settings.payCycleEndDay}日"

                    settings.incomeMode == IncomeMode.WEEKLY ->
                        "周薪 ${WorkLedgerMath.formatMoney(settings.weeklySalaryCents.toLong())}" +
                            " · 每周${weekStartsOnLabel(settings.weekStartsOn).removePrefix("周")}"

                    else -> "月薪 ${
                        WorkLedgerMath.formatMoney(settings.monthlySalaryCents.toLong())
                    } · ${settings.payCycleStartDay}–${settings.payCycleEndDay}日"
                },
                symbolBackground = IosGreenSoft,
                symbolColor = IosGreen,
                testTag = "profile_income_settings",
                onClick = onOpenIncomeSettings,
            )
            IosDivider(startPadding = 58.dp)
            ProfileNavigationRow(
                symbol = "奖",
                title = "一次性收入",
                subtitle = "奖金、补贴与扣款按周期计入",
                symbolBackground = roseSoft,
                symbolColor = roseAccent,
                testTag = "profile_income_adjustments",
                onClick = onOpenIncomeAdjustments,
            )
            IosDivider(startPadding = 58.dp)
            ProfileNavigationRow(
                symbol = "加",
                title = "加班",
                subtitle = overtimeSettingsSummary(settings),
                symbolBackground = IosOrangeSoft,
                symbolColor = IosOrange,
                testTag = "profile_overtime_settings",
                onClick = onOpenOvertimeSettings,
            )
            IosDivider(startPadding = 58.dp)
            ProfileNavigationRow(
                symbol = "时",
                title = "工时与班次",
                subtitle = "标准 ${
                    WorkLedgerMath.formatHoursWithUnit(settings.standardMinutes)
                } · 每周 ${settings.workdays.size} 天 · ${settings.defaultShift.label}",
                symbolBackground = IosBlueSoft,
                symbolColor = IosBlue,
                testTag = "profile_work_settings",
                onClick = onOpenWorkSettings,
            )
            IosDivider(startPadding = 58.dp)
            ProfileNavigationRow(
                symbol = "班",
                title = "班次模板",
                subtitle = "常用上下班时间、休息与颜色",
                symbolBackground = IosIndigoSoft,
                symbolColor = IosIndigo,
                trailingValue = if (shiftTemplateCount > 0) "$shiftTemplateCount 个" else null,
                testTag = "profile_shift_templates",
                onClick = onOpenShiftTemplates,
            )
            IosDivider(startPadding = 58.dp)
            ProfileNavigationRow(
                symbol = "轮",
                title = "轮班周期",
                subtitle = if (settings.rotationSequence.isEmpty()) {
                    "未设置 · 日历可预览未来班次"
                } else {
                    "每 ${settings.rotationSequence.size} 个工作日循环 · 周末不占位"
                },
                symbolBackground = IosOrangeSoft,
                symbolColor = IosOrange,
                testTag = "profile_rotation",
                onClick = onOpenRotation,
            )
        }

        Spacer(Modifier.height(10.dp))
        IosSectionHeader(text = "工具")
        IosGroup {
            ProfileNavigationRow(
                symbol = "历",
                title = "节假日",
                subtitle = holidayDetail,
                symbolBackground = roseSoft,
                symbolColor = roseAccent,
                testTag = "profile_holidays",
                onClick = onOpenHolidays,
            )
            if (onOpenCloseoutHistory != null) {
                IosDivider(startPadding = 58.dp)
                ProfileNavigationRow(
                    symbol = "receipt",
                    title = "结算历史",
                    subtitle = if (closeoutCountThisYear > 0) {
                        "${today.year} 年已结算 $closeoutCountThisYear 次"
                    } else {
                        "周期工资结算核对与实发归档"
                    },
                    symbolBackground = IosTealSoft,
                    symbolColor = IosTeal,
                    testTag = "profile_closeout_history",
                    onClick = onOpenCloseoutHistory,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        IosSectionHeader(text = "应用设置")
        IosGroup {
            ProfileNavigationRow(
                symbol = "设",
                title = "设置与实验",
                subtitle = profileSettingsSummary(
                    settings = settings,
                    appLockEnabled = appLockEnabled,
                ),
                symbolBackground = IosTealSoft,
                symbolColor = IosTeal,
                testTag = "profile_settings",
                onClick = onOpenSettings,
            )
        }

            // 悬浮底栏会盖住页面底部，给内容留出可滚到胶囊上方的空间。
            Spacer(Modifier.height(144.dp))
        }
    }

}

@Composable
private fun ProfileStatCell(
    modifier: Modifier,
    label: String,
    value: String,
    unit: String,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                ),
                color = IosLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (unit.isNotEmpty()) {
                Text(
                    text = unit,
                    modifier = Modifier.padding(start = 2.dp, bottom = 1.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun profileSettingsSummary(
    settings: UserSettings,
    appLockEnabled: Boolean,
): String {
    val enabled = buildList {
        if (settings.liquidGlassEnabled) add("液态玻璃")
        if (settings.miuixExperimentalEnabled) add("Miuix")
        if (
            settings.endOfDayReminderEnabled ||
            settings.monthEndReminderEnabled ||
            settings.backupReminderEnabled
        ) {
            add("提醒")
        }
        if (appLockEnabled) add("应用锁")
    }
    return if (enabled.isEmpty()) {
        "外观、实验、提醒与安全 · v${BuildConfig.VERSION_NAME}"
    } else {
        "已开启 ${enabled.size} 项 · v${BuildConfig.VERSION_NAME}"
    }
}

/** 我的页「加班」入口的副标题：一行说清当前口径。 */
private fun overtimeSettingsSummary(settings: UserSettings): String =
    when (settings.overtimeMode) {
        OvertimeMode.FOLLOW_STANDARD ->
            "跟随工时 · 每天超 ${WorkLedgerMath.formatHoursWithUnit(
                settings.standardMinutes,
            )} 算加班"

        OvertimeMode.CYCLE_THRESHOLD ->
            "周期阈值 · 周期累计超出阈值算加班"

        OvertimeMode.MANUAL -> "纯手动 · 只认手填的加班"
    }

private fun formatProfileHolidayRange(
    start: LocalDate,
    end: LocalDate,
    includeYear: Boolean = false,
): String {
    val prefix = if (includeYear) "${start.year}年" else ""
    return if (start == end) {
        "$prefix${start.monthValue}月${start.dayOfMonth}日"
    } else {
        "$prefix${start.monthValue}月${start.dayOfMonth}日–${
            end.monthValue
        }月${end.dayOfMonth}日"
    }
}

@Composable
fun IncomeSettingsScreen(
    settings: UserSettings,
    today: LocalDate,
    onBack: () -> Unit,
    onSave: (UserSettings) -> Unit,
    holidayCatalog: HolidayCatalog = HolidayCatalog.builtin,
    calendarOverrides: Map<LocalDate, CalendarOverride> = emptyMap(),
    hasHistoricalCloseouts: Boolean = false,
) {
    var mode by remember(settings.incomeMode) {
        mutableStateOf(settings.incomeMode)
    }
    var hourlyRateText by remember(settings.hourlyRateCents) {
        mutableStateOf(
            settings.hourlyRateCents
                .takeIf { it > 0 }
                ?.let(WorkLedgerMath::formatHourlyRate)
                .orEmpty(),
        )
    }
    var splitShiftRatesEnabled by remember(settings.splitShiftRatesEnabled) {
        mutableStateOf(settings.splitShiftRatesEnabled)
    }
    var dayShiftRateText by remember(settings.dayShiftHourlyRateCents) {
        mutableStateOf(
            settings.dayShiftHourlyRateCents
                .takeIf { it > 0 }
                ?.let(WorkLedgerMath::formatHourlyRate)
                .orEmpty(),
        )
    }
    var nightShiftRateText by remember(settings.nightShiftHourlyRateCents) {
        mutableStateOf(
            settings.nightShiftHourlyRateCents
                .takeIf { it > 0 }
                ?.let(WorkLedgerMath::formatHourlyRate)
                .orEmpty(),
        )
    }
    var dailySalaryText by remember(settings.dailySalaryCents) {
        mutableStateOf(
            settings.dailySalaryCents
                .takeIf { it > 0 }
                ?.let { WorkLedgerMath.formatMoney(it.toLong()).removePrefix("¥") }
                .orEmpty(),
        )
    }
    var monthlySalaryText by remember(settings.monthlySalaryCents) {
        mutableStateOf(
            settings.monthlySalaryCents
                .takeIf { it > 0 }
                ?.let { WorkLedgerMath.formatMoney(it.toLong()).removePrefix("¥") }
                .orEmpty(),
        )
    }
    var weeklySalaryText by remember(settings.weeklySalaryCents) {
        mutableStateOf(
            settings.weeklySalaryCents
                .takeIf { it > 0 }
                ?.let { WorkLedgerMath.formatMoney(it.toLong()).removePrefix("¥") }
                .orEmpty(),
        )
    }
    var weekStartsOnName by remember(settings.weekStartsOn) {
        mutableStateOf(settings.weekStartsOn.name)
    }
    var fixedAllowanceText by remember(settings.fixedAllowanceCents) {
        mutableStateOf(moneyText(settings.fixedAllowanceCents))
    }
    var attendanceBonusText by remember(settings.attendanceBonusCents) {
        mutableStateOf(moneyText(settings.attendanceBonusCents))
    }
    var mealAllowanceText by remember(settings.mealAllowanceCents) {
        mutableStateOf(moneyText(settings.mealAllowanceCents))
    }
    var transportAllowanceText by remember(settings.transportAllowanceCents) {
        mutableStateOf(moneyText(settings.transportAllowanceCents))
    }
    var deductionText by remember(settings.deductionCents) {
        mutableStateOf(moneyText(settings.deductionCents))
    }
    var incomeTargetText by remember(settings.monthlyIncomeTargetCents) {
        mutableStateOf(moneyText(settings.monthlyIncomeTargetCents))
    }
    var hoursTargetText by remember(settings.monthlyTargetMinutes) {
        mutableStateOf(
            settings.monthlyTargetMinutes
                .takeIf { it > 0 }
                ?.let(WorkLedgerMath::formatHours)
                .orEmpty(),
        )
    }
    var goalPeriodMode by remember(settings.goalPeriodMode) {
        mutableStateOf(settings.goalPeriodMode)
    }
    var startDayText by remember(settings.payCycleStartDay) {
        mutableStateOf(settings.payCycleStartDay.toString())
    }
    var endDayText by remember(settings.payCycleEndDay) {
        mutableStateOf(settings.payCycleEndDay.toString())
    }
    var customIncomeRules by remember(settings.customIncomeRules) {
        mutableStateOf(settings.customIncomeRules)
    }
    var holidayPay by remember(settings.holidayPay) {
        mutableStateOf(settings.holidayPay)
    }
    var holidayMultiplierText by remember(settings.holidayPay.multiplierBp) {
        mutableStateOf(
            WorkLedgerMath.formatMultiplier(settings.holidayPay.multiplierBp)
                .removeSuffix("×"),
        )
    }
    var customRuleDialogOpen by remember { mutableStateOf(false) }
    var editingCustomRule by remember { mutableStateOf<CustomIncomeRule?>(null) }
    var deletingCustomRule by remember { mutableStateOf<CustomIncomeRule?>(null) }

    val parsedHourlyRateCents = parseOptionalMoney(
        hourlyRateText,
        WorkLedgerMath.MAX_HOURLY_RATE_CENTS,
    )
    val parsedDayShiftRateCents = parseOptionalMoney(
        dayShiftRateText,
        WorkLedgerMath.MAX_HOURLY_RATE_CENTS,
    )
    val parsedNightShiftRateCents = parseOptionalMoney(
        nightShiftRateText,
        WorkLedgerMath.MAX_HOURLY_RATE_CENTS,
    )
    val parsedMonthlySalaryCents = parseOptionalMoney(
        monthlySalaryText,
        WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val parsedDailySalaryCents = parseOptionalMoney(
        dailySalaryText,
        WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val parsedWeeklySalaryCents = parseOptionalMoney(
        weeklySalaryText,
        WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val parsedFixedAllowanceCents = parseOptionalMoney(
        fixedAllowanceText,
        WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val parsedAttendanceBonusCents = parseOptionalMoney(
        attendanceBonusText,
        WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val parsedMealAllowanceCents = parseOptionalMoney(
        mealAllowanceText,
        WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val parsedTransportAllowanceCents = parseOptionalMoney(
        transportAllowanceText,
        WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val parsedDeductionCents = parseOptionalMoney(
        deductionText,
        WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val parsedIncomeTargetCents = parseOptionalMoney(
        incomeTargetText,
        WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val parsedTargetMinutes = if (hoursTargetText.isBlank()) {
        0
    } else {
        WorkLedgerMath.parseTargetHoursToMinutes(hoursTargetText)
    }
    val parsedHolidayMultiplier =
        WorkLedgerMath.parseHolidayMultiplierToBasisPoints(holidayMultiplierText)
    val startDay = startDayText.toIntOrNull()?.takeIf { it in 1..31 }
    val endDay = endDayText.toIntOrNull()?.takeIf { it in 1..31 }
    val weekStartsOn = DayOfWeek.entries
        .firstOrNull { it.name == weekStartsOnName }
        ?: DayOfWeek.MONDAY
    val weeklyCyclePreview = WeeklyPayCycleSchedule(weekStartsOn)
        .cycleContaining(today)
    val weeklyScheduledOverrides = calendarOverrides.mapValues { (_, marking) ->
        when {
            marking.type.forcesWorkday -> true
            marking.isDayOff -> false
            else -> false
        }
    }
    val weeklyPlannedDays = WorkLedgerMath.plannedDays(
        start = weeklyCyclePreview.start,
        end = weeklyCyclePreview.end,
        workdays = settings.workdays,
        scheduledWorkdayOverrides = weeklyScheduledOverrides,
    )
    val weeklyDerivedHourlyRateCents = WorkLedgerMath.weeklyDerivedHourlyRateCents(
        config = WeeklyPayConfig(
            weeklySalaryCents = parsedWeeklySalaryCents ?: 0,
            weekStartsOn = weekStartsOn,
        ),
        plannedDays = weeklyPlannedDays,
        standardMinutes = settings.standardMinutes,
    )
    val valid = parsedHourlyRateCents != null &&
        parsedDayShiftRateCents != null &&
        parsedNightShiftRateCents != null &&
        parsedDailySalaryCents != null &&
        parsedMonthlySalaryCents != null &&
        parsedWeeklySalaryCents != null &&
        parsedFixedAllowanceCents != null &&
        parsedAttendanceBonusCents != null &&
        parsedMealAllowanceCents != null &&
        parsedTransportAllowanceCents != null &&
        parsedDeductionCents != null &&
        parsedIncomeTargetCents != null &&
        parsedTargetMinutes != null &&
        (!holidayPay.enabled || parsedHolidayMultiplier != null) &&
        holidayPay.dates.size <= HolidayPaySettings.MAX_DATES &&
        (mode == IncomeMode.WEEKLY || (startDay != null && endDay != null))
    val cyclePreview = if (startDay != null && endDay != null) {
        MonthlyPayCycleSchedule(startDay, endDay).cycleContaining(today)
    } else {
        null
    }
    val updatedSettings = settings.copy(
        incomeMode = mode,
        hourlyRateCents = parsedHourlyRateCents ?: settings.hourlyRateCents,
        splitShiftRatesEnabled = splitShiftRatesEnabled,
        dayShiftHourlyRateCents = parsedDayShiftRateCents
            ?: settings.dayShiftHourlyRateCents,
        nightShiftHourlyRateCents = parsedNightShiftRateCents
            ?: settings.nightShiftHourlyRateCents,
        dailySalaryCents = parsedDailySalaryCents ?: settings.dailySalaryCents,
        monthlySalaryCents = parsedMonthlySalaryCents ?: settings.monthlySalaryCents,
        weeklySalaryCents = parsedWeeklySalaryCents ?: settings.weeklySalaryCents,
        weekStartsOn = weekStartsOn,
        fixedAllowanceCents = parsedFixedAllowanceCents ?: settings.fixedAllowanceCents,
        attendanceBonusCents = parsedAttendanceBonusCents
            ?: settings.attendanceBonusCents,
        mealAllowanceCents = parsedMealAllowanceCents ?: settings.mealAllowanceCents,
        transportAllowanceCents = parsedTransportAllowanceCents
            ?: settings.transportAllowanceCents,
        deductionCents = parsedDeductionCents ?: settings.deductionCents,
        monthlyIncomeTargetCents = parsedIncomeTargetCents
            ?: settings.monthlyIncomeTargetCents,
        monthlyTargetMinutes = parsedTargetMinutes ?: settings.monthlyTargetMinutes,
        goalPeriodMode = goalPeriodMode,
        payCycleStartDay = startDay ?: settings.payCycleStartDay,
        payCycleEndDay = endDay ?: settings.payCycleEndDay,
        customIncomeRules = customIncomeRules,
        holidayPay = holidayPay.copy(
            multiplierBp = parsedHolidayMultiplier ?: holidayPay.multiplierBp,
        ),
    )
    // 周期边界一变，历史工资周期就会被重新划分，已结算快照会全部标「依据已变化」。
    // 这里只在实际改动且存在历史结算时拦一次，首次配置不打扰。
    val cycleBoundaryChanged =
        (startDay ?: settings.payCycleStartDay) != settings.payCycleStartDay ||
            (endDay ?: settings.payCycleEndDay) != settings.payCycleEndDay ||
            weekStartsOn != settings.weekStartsOn
    var showCycleChangeDialog by remember { mutableStateOf(false) }

    MiuixExperimentRoot(enabled = settings.miuixExperimentalEnabled) {
        SettingsSubpage(
            title = "收入设置",
            subtitle = "时薪、日薪、月薪与周薪分开保存",
            testTag = "income_settings_screen",
            saveEnabled = valid,
            saveTag = "save_income_settings",
            onBack = onBack,
            onSave = {
                if (cycleBoundaryChanged && hasHistoricalCloseouts) {
                    showCycleChangeDialog = true
                } else {
                    onSave(updatedSettings)
                }
            },
        ) {
        IosSectionHeader(text = "收入模式")
        IosGroup {
            Column(modifier = Modifier.padding(WorkLedgerTokens.CardPadding)) {
                IosSegmentedControl(
                    options = IncomeMode.entries.toList(),
                    selected = mode,
                    label = IncomeMode::label,
                    onSelect = { mode = it },
                    optionTag = { option -> "income_mode_${option.name}" },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = when (mode) {
                        IncomeMode.HOURLY -> "按时薪和加班规则估算，其它收入配置保留"
                        IncomeMode.DAILY -> "按天固定日薪，不随当月计划工作日变化"
                        IncomeMode.MONTHLY -> "按月薪折算，其它收入配置保留"
                        IncomeMode.WEEKLY -> "每 7 天结算一次，其它收入配置保留"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        when (mode) {
            IncomeMode.HOURLY -> {
                IosSectionHeader(text = "时薪")
                IosGroup {
                    MoneySettingsField(
                        title = "每小时收入",
                        subtitle = "留空或填 0 关闭收入展示",
                        value = hourlyRateText,
                        onValueChange = { if (it.length <= 9) hourlyRateText = it },
                        tag = "hourly_rate_input",
                        suffix = "/ 小时",
                        placeholder = "",
                        isError = parsedHourlyRateCents == null,
                    )
                    IosDivider(startPadding = 16.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("split_shift_rates_row")
                            .clickable(
                                role = Role.Switch,
                                onClickLabel = "分班次工价",
                            ) {
                                splitShiftRatesEnabled = !splitShiftRatesEnabled
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "分班次工价",
                                style = MaterialTheme.typography.bodyLarge,
                                color = IosLabel,
                            )
                            Text(
                                text = if (splitShiftRatesEnabled) {
                                    "白班与夜班按各自工价计算"
                                } else {
                                    "白班夜班都按上面的时薪计算"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = IosSecondaryLabel,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        LedgerSwitch(
                            checked = splitShiftRatesEnabled,
                            onCheckedChange = null,
                            modifier = Modifier.testTag("split_shift_rates_switch"),
                        )
                    }
                    if (splitShiftRatesEnabled) {
                        IosDivider(startPadding = 16.dp)
                        MoneySettingsField(
                            title = "白班工价",
                            subtitle = "留空则沿用上面的时薪",
                            value = dayShiftRateText,
                            onValueChange = { if (it.length <= 9) dayShiftRateText = it },
                            tag = "day_shift_rate_input",
                            suffix = "/ 小时",
                            placeholder = "",
                            isError = parsedDayShiftRateCents == null,
                        )
                        IosDivider(startPadding = 16.dp)
                        MoneySettingsField(
                            title = "夜班工价",
                            subtitle = "留空则沿用上面的时薪",
                            value = nightShiftRateText,
                            onValueChange = { if (it.length <= 9) nightShiftRateText = it },
                            tag = "night_shift_rate_input",
                            suffix = "/ 小时",
                            placeholder = "",
                            isError = parsedNightShiftRateCents == null,
                        )
                        IosDivider(startPadding = 16.dp)
                        Text(
                            text = "加班仍按倍率或自定义加班工资计算，" +
                                "班次工价只替换计算基数",
                            modifier = Modifier.padding(
                                horizontal = 16.dp,
                                vertical = 12.dp,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                        )
                    }
                }
            }

            IncomeMode.DAILY -> {
                IosSectionHeader(text = "日薪")
                IosGroup {
                    MoneySettingsField(
                        title = "税前日薪",
                        subtitle = "上满一天即一天日薪，留空关闭收入展示",
                        value = dailySalaryText,
                        onValueChange = { if (it.length <= 12) dailySalaryText = it },
                        tag = "daily_salary_input",
                        suffix = "/ 天",
                        placeholder = "",
                        isError = parsedDailySalaryCents == null,
                    )
                    IosDivider(startPadding = 16.dp)
                    WeeklyPayPreviewRow(
                        label = "折算时薪",
                        value = WorkLedgerMath.formatMoney(
                            WorkLedgerMath.dailyDerivedHourlyRateCents(
                                settings.copy(
                                    dailySalaryCents = parsedDailySalaryCents
                                        ?: settings.dailySalaryCents,
                                ),
                            ).toLong(),
                        ),
                        tag = "daily_derived_hourly_rate",
                    )
                }
            }

            IncomeMode.MONTHLY -> {
                IosSectionHeader(text = "月薪")
                IosGroup {
                    MoneySettingsField(
                        title = "税前月薪",
                        subtitle = "按计划工作日折算，未记满显示预计",
                        value = monthlySalaryText,
                        onValueChange = { if (it.length <= 12) monthlySalaryText = it },
                        tag = "monthly_salary_input",
                        suffix = "/ 月",
                        placeholder = "",
                        isError = parsedMonthlySalaryCents == null,
                    )
                }
            }

            IncomeMode.WEEKLY -> {
                IosSectionHeader(text = "周薪")
                IosGroup {
                    MoneySettingsField(
                        title = "税前周薪",
                        subtitle = "每 7 天固定结算，留空关闭收入展示",
                        value = weeklySalaryText,
                        onValueChange = { if (it.length <= 12) weeklySalaryText = it },
                        tag = "weekly_salary_input",
                        suffix = "/ 周",
                        placeholder = "",
                        isError = parsedWeeklySalaryCents == null,
                    )
                    IosDivider(startPadding = 16.dp)
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "每周起始日",
                            style = MaterialTheme.typography.labelMedium,
                            color = IosSecondaryLabel,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            weekdayOptions.forEach { (day, label) ->
                                IosChoiceChip(
                                    label = label,
                                    selected = day == weekStartsOn,
                                    onClick = { weekStartsOnName = day.name },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    testTag = "week_start_${day.value}",
                                    role = Role.RadioButton,
                                    onClickLabel = "从星期${label}开始",
                                    shape = RoundedCornerShape(10.dp),
                                    minHeight = 0.dp,
                                    horizontalPadding = 0.dp,
                                    verticalPadding = 0.dp,
                                )
                            }
                        }
                    }
                    IosDivider(startPadding = 16.dp)
                    WeeklyPayPreviewRow(
                        label = "计划工作日",
                        value = "$weeklyPlannedDays 天",
                        tag = "weekly_planned_days",
                    )
                    WeeklyPayPreviewRow(
                        label = "折算时薪",
                        value = WorkLedgerMath.formatMoney(
                            weeklyDerivedHourlyRateCents.toLong(),
                        ),
                        tag = "weekly_derived_hourly_rate",
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "工资周期")
        IosGroup {
            if (mode == IncomeMode.WEEKLY) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = "本周期 ${weeklyCyclePreview.label}",
                        modifier = Modifier.testTag("weekly_pay_cycle_current_period"),
                        style = MaterialTheme.typography.titleMedium,
                        color = IosLabel,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "从每${weekStartsOnLabel(weekStartsOn)}开始，固定 7 天",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
                IosDivider(startPadding = 16.dp)
                WeeklyPayPreviewRow(
                    label = "结算方式",
                    value = "每 7 天一次",
                    tag = "weekly_pay_cycle_rule",
                )
            } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = WorkLedgerTokens.CardPadding,
                        vertical = 14.dp,
                    ),
            ) {
                Text(
                    text = "本周期 ${cyclePreview?.label ?: "起止日无效"}",
                    modifier = Modifier.testTag("pay_cycle_current_period"),
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                )
            }
            IosDivider(startPadding = 16.dp)
            PayCycleDayField(
                title = "起始日",
                subtitle = "发薪月的第一天",
                value = startDayText,
                onValueChange = {
                    startDayText = it.filter(Char::isDigit).take(2)
                },
                tag = "pay_cycle_start_input",
                isError = startDay == null,
            )
            IosDivider(startPadding = 16.dp)
            PayCycleDayField(
                title = "结束日",
                subtitle = "结束日早于起始日时自动跨月",
                value = endDayText,
                onValueChange = {
                    endDayText = it.filter(Char::isDigit).take(2)
                },
                tag = "pay_cycle_end_input",
                isError = endDay == null,
            )
            IosDivider(startPadding = 16.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "常用起始日",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(1, 15, 25, 26).forEach { day ->
                        val selected = startDayText.toIntOrNull() == day
                        IosChoiceChip(
                            label = "$day 日",
                            selected = selected,
                            onClick = { startDayText = day.toString() },
                            modifier = Modifier.weight(1f),
                            testTag = "pay_cycle_quick_$day",
                            onClickLabel = "将起始日设为 $day 日",
                            shape = RoundedCornerShape(WorkLedgerTokens.InnerRadius),
                            minHeight = WorkLedgerTokens.TouchTarget,
                            horizontalPadding = 0.dp,
                            verticalPadding = 0.dp,
                        )
                    }
                }
            }
            IosDivider(startPadding = 16.dp)
            Text(
                text = if (cyclePreview != null) {
                    "按月汇总，结束日早于起始日自动跨月"
                } else {
                    "起止日 1–31，短月份按月末处理"
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "加班工资", trailing = "已移到「加班」")
        IosGroup {
            OvertimePaySummaryRow(
                title = "工作日加班",
                basisPoints = settings.workdayOvertimeMultiplierBp,
                fixedHourlyRateCents = settings.workdayOvertimeHourlyRateCents,
                testTag = "income_overtime_workday_summary",
            )
            IosDivider(startPadding = 16.dp)
            OvertimePaySummaryRow(
                title = "休息日加班",
                basisPoints = settings.offdayOvertimeMultiplierBp,
                fixedHourlyRateCents = settings.offdayOvertimeHourlyRateCents,
                testTag = "income_overtime_offday_summary",
            )
            IosDivider(startPadding = 16.dp)
            Text(
                text = "加班口径与加班工资统一在「我的 → 加班」里修改",
                modifier = Modifier
                    .testTag("income_overtime_moved_hint")
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
        }

        Spacer(Modifier.height(20.dp))
        HolidayPaySection(
            settings = holidayPay,
            multiplierText = holidayMultiplierText,
            onMultiplierTextChange = { text ->
                val nextText = text.take(6)
                holidayMultiplierText = nextText
                WorkLedgerMath.parseHolidayMultiplierToBasisPoints(nextText)
                    ?.let { holidayPay = holidayPay.copy(multiplierBp = it) }
            },
            onEnabledChange = { enabled ->
                holidayPay = holidayPay.copy(enabled = enabled)
            },
            onDatesChange = { dates ->
                holidayPay = holidayPay.copy(
                    dates = dates.take(HolidayPaySettings.MAX_DATES).toSet(),
                )
            },
            catalog = holidayCatalog,
            overrides = calendarOverrides,
            currentYear = today.year,
        )

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "津贴与扣款", trailing = "按已记录出勤")
        IosGroup {
            MoneySettingsField(
                title = "固定津贴",
                subtitle = PayCycleCopy.fixedAllowanceSubtitle(mode),
                value = fixedAllowanceText,
                onValueChange = { fixedAllowanceText = it },
                tag = "fixed_allowance_input",
                suffix = PayCycleCopy.cycleUnitSuffix(mode),
                placeholder = "",
                isError = parsedFixedAllowanceCents == null,
                compact = true,
            )
            IosDivider(startPadding = 16.dp)
            MoneySettingsField(
                title = "全勤奖",
                subtitle = PayCycleCopy.attendanceBonusSubtitle(mode),
                value = attendanceBonusText,
                onValueChange = { attendanceBonusText = it },
                tag = "attendance_bonus_input",
                suffix = PayCycleCopy.cycleUnitSuffix(mode),
                placeholder = "",
                isError = parsedAttendanceBonusCents == null,
                compact = true,
            )
            IosDivider(startPadding = 16.dp)
            MoneySettingsField(
                title = "餐补",
                subtitle = "每个出勤日计入",
                value = mealAllowanceText,
                onValueChange = { mealAllowanceText = it },
                tag = "meal_allowance_input",
                suffix = "/ 天",
                placeholder = "",
                isError = parsedMealAllowanceCents == null,
                compact = true,
            )
            IosDivider(startPadding = 16.dp)
            MoneySettingsField(
                title = "交通补贴",
                subtitle = "每个出勤日计入",
                value = transportAllowanceText,
                onValueChange = { transportAllowanceText = it },
                tag = "transport_allowance_input",
                suffix = "/ 天",
                placeholder = "",
                isError = parsedTransportAllowanceCents == null,
                compact = true,
            )
            IosDivider(startPadding = 16.dp)
            MoneySettingsField(
                title = "扣款",
                subtitle = PayCycleCopy.deductionSubtitle(mode),
                value = deductionText,
                onValueChange = { deductionText = it },
                tag = "deduction_input",
                suffix = PayCycleCopy.cycleUnitSuffix(mode),
                placeholder = "",
                isError = parsedDeductionCents == null,
                compact = true,
            )
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(
            text = "自定义津贴与扣款",
            trailing = "${customIncomeRules.size} 项",
        )
        IosGroup {
            if (customIncomeRules.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                ) {
                    Text(
                        text = "还没有自定义项目",
                        style = MaterialTheme.typography.bodyLarge,
                        color = IosLabel,
                    )
                    Text(
                        text = "可设置周期、出勤日、指定日期或仅一次",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                customIncomeRules.forEachIndexed { index, rule ->
                    CustomIncomeRuleRow(
                        rule = rule,
                        onEdit = {
                            editingCustomRule = rule
                            customRuleDialogOpen = true
                        },
                        onDelete = { deletingCustomRule = rule },
                    )
                    if (index != customIncomeRules.lastIndex) {
                        IosDivider(startPadding = 16.dp)
                    }
                }
            }
            IosDivider(startPadding = 16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = WorkLedgerTokens.TouchTarget)
                    .testTag("custom_income_rule_add")
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "新增自定义津贴或扣款",
                    ) {
                        editingCustomRule = null
                        customRuleDialogOpen = true
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "＋ 新增自定义项目",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosBlue,
                )
                Text(
                    text = "支持四种计入方式",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "目标", trailing = "可留空")
        IosGroup {
            Column(
                modifier = Modifier.padding(
                    horizontal = WorkLedgerTokens.CardPadding,
                    vertical = 14.dp,
                ),
            ) {
                IosSegmentedControl(
                    options = GoalPeriodMode.entries.toList(),
                    selected = goalPeriodMode,
                    label = GoalPeriodMode::label,
                    onSelect = { goalPeriodMode = it },
                    optionTag = { option -> "goal_period_${option.name}" },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "统计与小组件共用所选日期范围",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IosDivider(startPadding = 16.dp)
            MoneySettingsField(
                title = "收入目标",
                subtitle = "统计页显示收入完成度",
                value = incomeTargetText,
                onValueChange = { incomeTargetText = it },
                tag = "income_target_input",
                suffix = PayCycleCopy.cycleUnitSuffix(mode),
                placeholder = "",
                isError = parsedIncomeTargetCents == null,
                compact = true,
            )
            IosDivider(startPadding = 16.dp)
            LedgerTextField(
                value = hoursTargetText,
                onValueChange = { if (it.length <= 7) hoursTargetText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("hours_target_input"),
                singleLine = true,
                isError = parsedTargetMinutes == null,
                label = "工时目标",
                suffixText = PayCycleCopy.cycleHoursSuffix(mode),
                placeholder = "",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
            )
        }

        if (!valid) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (mode == IncomeMode.WEEKLY) {
                    "请检查金额与目标"
                } else {
                    "请检查金额、目标与 1–31 的日期"
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelSmall,
                color = IosRed,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(14.dp))
            Text(
                text = "仅按本机记录估算，不含社保与个税",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                textAlign = TextAlign.Center,
            )
        }
    }

    if (showCycleChangeDialog) {
        LedgerConfirmDialog(
            title = "周期会重新划分",
            message = "历史工资周期将按新设置重新划分，已结算记录会标记为「结算依据已变化」，需要重新核对",
            confirmLabel = "仍然保存",
            dismissLabel = "返回修改",
            onConfirm = {
                showCycleChangeDialog = false
                onSave(updatedSettings)
            },
            onDismiss = { showCycleChangeDialog = false },
        )
    }

    if (customRuleDialogOpen) {
        CustomIncomeRuleDialog(
            initial = editingCustomRule,
            cycle = cyclePreview ?: settings.payCycleContaining(today),
            today = today,
            onDismiss = {
                customRuleDialogOpen = false
                editingCustomRule = null
            },
            onConfirm = { rule ->
                customIncomeRules = if (editingCustomRule == null) {
                    customIncomeRules + rule
                } else {
                    customIncomeRules.map { existing ->
                        if (existing.id == rule.id) rule else existing
                    }
                }
                customRuleDialogOpen = false
                editingCustomRule = null
            },
        )
    }

    deletingCustomRule?.let { rule ->
        LedgerConfirmDialog(
            title = "删除“${rule.name}”？",
            message = "删除后不会再计入任何工资周期，保存收入设置后生效",
            confirmLabel = "删除",
            destructive = true,
            onConfirm = {
                customIncomeRules = customIncomeRules.filterNot {
                    it.id == rule.id
                }
                deletingCustomRule = null
            },
            onDismiss = { deletingCustomRule = null },
        )
    }
}

private fun moneyText(cents: Int): String =
    cents.takeIf { it > 0 }
        ?.let { WorkLedgerMath.formatMoney(it.toLong()).removePrefix("¥") }
        .orEmpty()

/**
 * 收入设置页里的加班工资只读摘要。
 *
 * 加班工资在 v1.2.6 移到独立页，这里只回显当前值，避免同一份倍率出现两个编辑入口。
 */
@Composable
private fun OvertimePaySummaryRow(
    title: String,
    basisPoints: Int,
    fixedHourlyRateCents: Int,
    testTag: String,
) {
    val usesFixedRate = fixedHourlyRateCents > 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = IosLabel,
        )
        Spacer(Modifier.width(10.dp))
        Surface(
            shape = CircleShape,
            color = if (usesFixedRate) IosGreenSoft else IosBlueSoft,
            contentColor = if (usesFixedRate) IosGreen else IosBlue,
        ) {
            Text(
                text = if (usesFixedRate) {
                    "固定时薪 ${WorkLedgerMath.formatMoney(
                        fixedHourlyRateCents.toLong(),
                    )}/小时"
                } else {
                    "${WorkLedgerMath.formatMultiplier(basisPoints)} 倍率"
                },
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun parseOptionalMoney(text: String, maxCents: Int): Int? =
    if (text.isBlank()) 0 else WorkLedgerMath.parseMoneyToCents(text, maxCents)

@Composable
private fun MoneySettingsField(
    title: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    suffix: String,
    placeholder: String,
    isError: Boolean,
    compact: Boolean = false,
) {
    Column(
        modifier = Modifier.padding(
            horizontal = 16.dp,
            vertical = if (compact) 10.dp else 14.dp,
        ),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = IosLabel,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = IosSecondaryLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(7.dp))
        LedgerTextField(
            value = value,
            onValueChange = { if (it.length <= 12) onValueChange(it) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag),
            singleLine = true,
            isError = isError,
            prefixText = "¥",
            suffixText = suffix,
            placeholder = placeholder,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
            ),
        )
    }
}

@Composable
private fun PayCycleDayField(
    title: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    isError: Boolean,
) {
    val stack = LocalWorkLedgerWindowSpec.current.stackSectionHeader
    val label: @Composable () -> Unit = {
        Column(modifier = Modifier.testTag("${tag}_label")) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    val input: @Composable () -> Unit = {
        LedgerTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .then(if (stack) Modifier.fillMaxWidth() else Modifier.width(96.dp))
                .testTag(tag),
            singleLine = true,
            isError = isError,
            suffixText = "日",
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
            ),
        )
    }

    if (stack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            label()
            Spacer(Modifier.height(8.dp))
            input()
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                label()
            }
            input()
        }
    }
}

@Composable
private fun incomeFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = IosBlue,
    unfocusedBorderColor = Color.Transparent,
    errorBorderColor = IosRed,
    focusedContainerColor = IosFill,
    unfocusedContainerColor = IosFill,
    errorContainerColor = IosFill,
    cursorColor = IosBlue,
)

/**
 * 加班独立页。
 *
 * v1.2.6 只做信息架构：三档口径可切换并保存，但金额计算仍按「跟随工时」
 * 执行，因此这里没有任何会改动金额的写入。阈值档与手动档的生效留到后续版本。
 */
@Composable
fun OvertimeSettingsScreen(
    settings: UserSettings,
    today: LocalDate,
    onBack: () -> Unit,
    onOpenWorkSettings: () -> Unit,
    onSave: (
        overtimeMode: OvertimeMode,
        overtimeCycleThresholdMinutes: Int,
        overtimeRestDaysCountTowardThreshold: Boolean,
        workdayOvertimeMultiplierBp: Int,
        offdayOvertimeMultiplierBp: Int,
        workdayOvertimeHourlyRateCents: Int,
        offdayOvertimeHourlyRateCents: Int,
    ) -> Unit,
    calendarOverrides: Map<LocalDate, CalendarOverride> = emptyMap(),
    cycleRecords: List<WorkDay> = emptyList(),
) {
    var overtimeMode by remember(settings.overtimeMode) {
        mutableStateOf(settings.overtimeMode)
    }
    var manualThresholdText by remember(settings.overtimeCycleThresholdMinutes) {
        mutableStateOf(
            settings.overtimeCycleThresholdMinutes
                .takeIf { it > 0 }
                ?.let(WorkLedgerMath::formatHours)
                .orEmpty(),
        )
    }
    var restDaysCount by remember(settings.overtimeRestDaysCountTowardThreshold) {
        mutableStateOf(settings.overtimeRestDaysCountTowardThreshold)
    }
    var workdayMultiplier by remember(settings.workdayOvertimeMultiplierBp) {
        mutableIntStateOf(settings.workdayOvertimeMultiplierBp)
    }
    var offdayMultiplier by remember(settings.offdayOvertimeMultiplierBp) {
        mutableIntStateOf(settings.offdayOvertimeMultiplierBp)
    }
    var workdayMultiplierText by remember(settings.workdayOvertimeMultiplierBp) {
        mutableStateOf(
            WorkLedgerMath.formatMultiplier(settings.workdayOvertimeMultiplierBp)
                .removeSuffix("×"),
        )
    }
    var offdayMultiplierText by remember(settings.offdayOvertimeMultiplierBp) {
        mutableStateOf(
            WorkLedgerMath.formatMultiplier(settings.offdayOvertimeMultiplierBp)
                .removeSuffix("×"),
        )
    }
    var workdayOvertimeRateText by remember(
        settings.workdayOvertimeHourlyRateCents,
    ) {
        mutableStateOf(moneyText(settings.workdayOvertimeHourlyRateCents))
    }
    var offdayOvertimeRateText by remember(
        settings.offdayOvertimeHourlyRateCents,
    ) {
        mutableStateOf(moneyText(settings.offdayOvertimeHourlyRateCents))
    }

    val cycle = settings.payCycleContaining(today)
    val scheduledWorkdayOverrides = calendarOverrides.mapValues { (_, marking) ->
        when {
            marking.type.forcesWorkday -> true
            marking.isDayOff -> false
            else -> false
        }
    }
    val plannedDays = WorkLedgerMath.plannedDays(
        start = cycle.start,
        end = cycle.end,
        workdays = settings.workdays,
        scheduledWorkdayOverrides = scheduledWorkdayOverrides,
    )
    val autoThresholdMinutes = plannedDays * settings.standardMinutes
    val parsedManualThreshold = if (manualThresholdText.isBlank()) {
        0
    } else {
        WorkLedgerMath.parseTargetHoursToMinutes(manualThresholdText)
    }
    val parsedWorkdayMultiplier =
        WorkLedgerMath.parseMultiplierToBasisPoints(workdayMultiplierText)
    val parsedOffdayMultiplier =
        WorkLedgerMath.parseMultiplierToBasisPoints(offdayMultiplierText)
    val parsedWorkdayOvertimeRate = parseOptionalMoney(
        workdayOvertimeRateText,
        WorkLedgerMath.MAX_HOURLY_RATE_CENTS,
    )
    val parsedOffdayOvertimeRate = parseOptionalMoney(
        offdayOvertimeRateText,
        WorkLedgerMath.MAX_HOURLY_RATE_CENTS,
    )
    val workdayOvertimeValid =
        (parsedWorkdayOvertimeRate ?: 0) > 0 || parsedWorkdayMultiplier != null
    val offdayOvertimeValid =
        (parsedOffdayOvertimeRate ?: 0) > 0 || parsedOffdayMultiplier != null
    val thresholdValid = parsedManualThreshold != null
    val valid = workdayOvertimeValid && offdayOvertimeValid && thresholdValid

    val usedMinutes = cycleRecords
        .filter { it.status == DayStatus.WORKING }
        .sumOf(WorkDay::totalMinutes)
    val automaticDayCount = cycleRecords.count {
        it.status == DayStatus.WORKING && it.overtimeMinutes == null
    }
    // 阈值档下「已用」必须是真的从池子里拿走的额度，不是总工时：
    // 手填加班、节假日与默认不进池的休息日都不消耗池子。
    val previewSettings = settings.copy(
        overtimeMode = overtimeMode,
        overtimeCycleThresholdMinutes = parsedManualThreshold ?: 0,
        overtimeRestDaysCountTowardThreshold = restDaysCount,
    )
    val previewAllocation = WorkLedgerMath.cycleOvertimeAllocation(
        days = cycleRecords,
        settings = previewSettings,
        cycle = cycle,
        scheduledWorkdayOverrides = scheduledWorkdayOverrides,
        asOf = today,
    )
    val usedBudgetMinutes = when (overtimeMode) {
        OvertimeMode.CYCLE_THRESHOLD ->
            previewAllocation?.poolConsumedMinutes ?: usedMinutes

        else -> usedMinutes
    }

    SettingsSubpage(
        title = "加班",
        subtitle = "怎么算加班、加班给多少",
        testTag = "overtime_settings_screen",
        saveEnabled = valid,
        saveTag = "save_overtime_settings",
        onBack = onBack,
        onSave = {
            onSave(
                overtimeMode,
                parsedManualThreshold ?: 0,
                restDaysCount,
                parsedWorkdayMultiplier ?: settings.workdayOvertimeMultiplierBp,
                parsedOffdayMultiplier ?: settings.offdayOvertimeMultiplierBp,
                parsedWorkdayOvertimeRate ?: settings.workdayOvertimeHourlyRateCents,
                parsedOffdayOvertimeRate ?: settings.offdayOvertimeHourlyRateCents,
            )
        },
    ) {
        IosSectionHeader(text = "加班口径", trailing = "之后可修改")
        IosGroup {
            Column(modifier = Modifier.padding(WorkLedgerTokens.CardPadding)) {
                IosSegmentedControl(
                    options = OvertimeMode.entries.toList(),
                    selected = overtimeMode,
                    label = OvertimeMode::label,
                    onSelect = { overtimeMode = it },
                    optionTag = { option -> "overtime_mode_${option.name}" },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = when (overtimeMode) {
                        OvertimeMode.FOLLOW_STANDARD ->
                            "每天超过标准工时的部分算加班，与现在完全一致"

                        OvertimeMode.CYCLE_THRESHOLD ->
                            "整个工资周期累计超过阈值的那部分算加班"

                        OvertimeMode.MANUAL ->
                            "不自动推算，只认记一笔里手填的加班时长"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }

        if (overtimeMode != OvertimeMode.FOLLOW_STANDARD) {
            Spacer(Modifier.height(12.dp))
            OvertimeNoticeCard(
                mode = overtimeMode,
                automaticDayCount = automaticDayCount,
            )
        }

        Spacer(Modifier.height(20.dp))
        when (overtimeMode) {
            OvertimeMode.FOLLOW_STANDARD -> {
                IosSectionHeader(text = "标准工时", trailing = "来自「工时与班次」")
                IosGroup {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "每天标准工时",
                                style = MaterialTheme.typography.bodyLarge,
                                color = IosLabel,
                            )
                            Text(
                                text = WorkLedgerMath.formatHoursWithUnit(
                                    settings.standardMinutes,
                                ) + " · 超过部分自动算加班",
                                style = MaterialTheme.typography.bodySmall,
                                color = IosSecondaryLabel,
                            )
                        }
                        Text(
                            text = "修改",
                            modifier = Modifier
                                .testTag("overtime_open_work_settings")
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "前往工时与班次修改标准工时",
                                    onClick = onOpenWorkSettings,
                                )
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = IosBlue,
                        )
                    }
                    IosDivider(startPadding = 16.dp)
                    Text(
                        text = "工作日：每周 ${settings.workdays.size} 天 · " +
                            weekdayOptions
                                .filter { (day, _) -> day in settings.workdays }
                                .joinToString("") { (_, label) -> label },
                        modifier = Modifier.padding(
                            horizontal = 16.dp,
                            vertical = 12.dp,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
            }

            OvertimeMode.CYCLE_THRESHOLD -> {
                IosSectionHeader(text = "周期阈值", trailing = cycle.label)
                IosGroup {
                    Column(
                        modifier = Modifier.padding(WorkLedgerTokens.CardPadding),
                    ) {
                        LedgerTextField(
                            value = manualThresholdText,
                            onValueChange = {
                                if (it.length <= 7) manualThresholdText = it
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("overtime_threshold_input"),
                            label = "阈值",
                            suffixText = "小时",
                            placeholder = WorkLedgerMath.formatHours(
                                autoThresholdMinutes,
                            ),
                            supportingText = if (!thresholdValid) {
                                "请输入有效小时数"
                            } else if (parsedManualThreshold == 0) {
                                "留空按 ${WorkLedgerMath.formatHoursWithUnit(
                                    autoThresholdMinutes,
                                )} 自动推算（" +
                                    "${WorkLedgerMath.formatHoursWithUnit(
                                        settings.standardMinutes,
                                    )} × $plannedDays 个计划工作日）"
                            } else {
                                "已固定为 ${WorkLedgerMath.formatHoursWithUnit(
                                    parsedManualThreshold,
                                )}，不再随排班变化"
                            },
                            isError = !thresholdValid,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                            ),
                        )
                    }
                    IosDivider(startPadding = 16.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("overtime_rest_days_row")
                            .clickable(
                                role = Role.Switch,
                                onClickLabel = "休息日工时计入阈值",
                            ) {
                                restDaysCount = !restDaysCount
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "休息日工时计入阈值",
                                style = MaterialTheme.typography.bodyLarge,
                                color = IosLabel,
                            )
                            Text(
                                text = if (restDaysCount) {
                                    "休息日工时也会消耗阈值池"
                                } else {
                                    "默认不进池，仍全额按休息日倍率"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = IosSecondaryLabel,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        LedgerSwitch(
                            checked = restDaysCount,
                            onCheckedChange = null,
                        )
                    }
                    IosDivider(startPadding = 16.dp)
                    Text(
                        text = "法定节假日工时始终不进池，按节假日倍率单独计算",
                        modifier = Modifier.padding(
                            horizontal = 16.dp,
                            vertical = 12.dp,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
            }

            OvertimeMode.MANUAL -> {
                IosSectionHeader(text = "会发生什么")
                IosGroup {
                    Text(
                        text = "记一笔里把「加班」留成自动时，这一天按 0 加班汇总；" +
                            "只有手填的加班时长才会计入收入",
                        modifier = Modifier.padding(
                            horizontal = WorkLedgerTokens.CardPadding,
                            vertical = 14.dp,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "本周期预算", trailing = cycle.label)
        IosGroup {
            OvertimeBudgetBlock(
                usedMinutes = usedBudgetMinutes,
                usedLabel = if (overtimeMode == OvertimeMode.CYCLE_THRESHOLD) {
                    "已用额度"
                } else {
                    "已用工时"
                },
                budgetMinutes = when (overtimeMode) {
                    OvertimeMode.CYCLE_THRESHOLD ->
                        parsedManualThreshold?.takeIf { it > 0 } ?: autoThresholdMinutes

                    else -> autoThresholdMinutes
                },
                caption = when (overtimeMode) {
                    OvertimeMode.FOLLOW_STANDARD ->
                        "按每天 ${WorkLedgerMath.formatHoursWithUnit(
                            settings.standardMinutes,
                        )} × $plannedDays 个计划工作日推算"

                    OvertimeMode.CYCLE_THRESHOLD ->
                        "超出阈值的部分才计为加班，按日期先后分配"

                    OvertimeMode.MANUAL -> "仅用于对照，不影响手填的加班时长"
                },
                testTag = "overtime_budget_block",
            )
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "加班工资", trailing = "固定时薪优先")
        IosGroup {
            OvertimeCompensationRow(
                title = "工作日加班",
                subtitle = when (overtimeMode) {
                    OvertimeMode.FOLLOW_STANDARD -> "计划工作日超过标准工时的部分"
                    OvertimeMode.CYCLE_THRESHOLD -> "周期内超出阈值的部分"
                    OvertimeMode.MANUAL -> "按手填时长计算"
                },
                selectedBasisPoints = workdayMultiplier,
                customValue = workdayMultiplierText,
                fixedHourlyRateValue = workdayOvertimeRateText,
                onSelect = {
                    workdayMultiplier = it
                    workdayMultiplierText =
                        WorkLedgerMath.formatMultiplier(it).removeSuffix("×")
                },
                onCustomValueChange = { text ->
                    workdayMultiplierText = text.take(6)
                    WorkLedgerMath.parseMultiplierToBasisPoints(text)
                        ?.let { workdayMultiplier = it }
                },
                onFixedHourlyRateChange = {
                    workdayOvertimeRateText = it.take(12)
                },
                tagPrefix = "overtime_page_workday_multiplier",
            )
            IosDivider(startPadding = 16.dp)
            OvertimeCompensationRow(
                title = "休息日加班",
                subtitle = when (overtimeMode) {
                    OvertimeMode.FOLLOW_STANDARD -> "非计划工作日默认全部按加班计算"
                    OvertimeMode.CYCLE_THRESHOLD ->
                        if (restDaysCount) "进池后超出部分按倍率" else "不进池，全额按倍率"

                    OvertimeMode.MANUAL -> "按手填时长计算"
                },
                selectedBasisPoints = offdayMultiplier,
                customValue = offdayMultiplierText,
                fixedHourlyRateValue = offdayOvertimeRateText,
                onSelect = {
                    offdayMultiplier = it
                    offdayMultiplierText =
                        WorkLedgerMath.formatMultiplier(it).removeSuffix("×")
                },
                onCustomValueChange = { text ->
                    offdayMultiplierText = text.take(6)
                    WorkLedgerMath.parseMultiplierToBasisPoints(text)
                        ?.let { offdayMultiplier = it }
                },
                onFixedHourlyRateChange = {
                    offdayOvertimeRateText = it.take(12)
                },
                tagPrefix = "overtime_page_offday_multiplier",
            )
        }

        if (!valid) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "请检查加班工资与阈值",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelSmall,
                color = IosRed,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "仅按本机记录估算，不含社保与个税",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodySmall,
            color = IosSecondaryLabel,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * 阈值档与手动档的生效规则说明（v1.2.7 起这两档已参与金额计算）。
 *
 * 阈值档最容易被误解的是「补记某天会让此前所有天的加班归属重排」，
 * 这是按日期先后分配额度的固有性质，必须在这里写明。
 */
@Composable
private fun OvertimeNoticeCard(
    mode: OvertimeMode,
    automaticDayCount: Int,
) {
    val title = when (mode) {
        OvertimeMode.FOLLOW_STANDARD -> ""
        OvertimeMode.CYCLE_THRESHOLD -> "阈值口径已生效"
        OvertimeMode.MANUAL -> "手动口径已生效"
    }
    val detail = when (mode) {
        OvertimeMode.FOLLOW_STANDARD -> ""
        OvertimeMode.CYCLE_THRESHOLD ->
            "额度按日期先后分配。补记或修改周期内任一天，该周期其他天的加班归属会重新计算"

        OvertimeMode.MANUAL ->
            "未手填的日子按 0 加班汇总" +
                if (automaticDayCount > 0) {
                    "。本周期有 $automaticDayCount 天仍是「自动」，这些天不计入加班"
                } else {
                    ""
                }
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("overtime_mode_notice"),
        shape = RoundedCornerShape(WorkLedgerTokens.InnerRadius),
        color = IosOrangeSoft,
        border = BorderStroke(1.dp, IosOrange.copy(alpha = 0.16f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(IosOrange),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "!",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = IosLabel,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
            }
        }
    }
}

@Composable
private fun OvertimeBudgetBlock(
    usedMinutes: Int,
    budgetMinutes: Int,
    caption: String,
    testTag: String,
    usedLabel: String = "已用工时",
) {
    val over = budgetMinutes > 0 && usedMinutes > budgetMinutes
    val fraction = if (budgetMinutes > 0) {
        (usedMinutes.toDouble() / budgetMinutes.toDouble()).coerceIn(0.0, 1.0)
    } else {
        0.0
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .padding(WorkLedgerTokens.CardPadding),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = usedLabel,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
            Text(
                text = WorkLedgerMath.formatHoursWithUnit(usedMinutes),
                style = MaterialTheme.typography.titleMedium,
                color = IosLabel,
            )
            Text(
                text = " / ${WorkLedgerMath.formatHoursWithUnit(budgetMinutes)}",
                style = MaterialTheme.typography.bodyMedium,
                color = IosSecondaryLabel,
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(IosFill),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.toFloat())
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (over) IosOrange else IosBlue),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (over) {
                "已超 ${WorkLedgerMath.formatHoursWithUnit(
                    usedMinutes - budgetMinutes,
                )} · $caption"
            } else {
                "$caption · 还剩 ${WorkLedgerMath.formatHoursWithUnit(
                    (budgetMinutes - usedMinutes).coerceAtLeast(0),
                )}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = IosSecondaryLabel,
        )
    }
}

@Composable
fun WorkSettingsScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onDayEditorPresentationSelected: (DayEditorPresentation) -> Unit,
    onSave: (
        standardMinutes: Int,
        workdays: Set<DayOfWeek>,
        defaultShift: ShiftType,
        defaultTimeEntryMode: TimeEntryMode,
        timeRoundingMinutes: Int,
        dayEditorPresentation: DayEditorPresentation,
    ) -> Unit,
) {
    var standardMinutes by remember(settings.standardMinutes) {
        mutableIntStateOf(settings.standardMinutes)
    }
    var workdays by remember(settings.workdays) {
        mutableStateOf(settings.workdays)
    }
    var defaultShift by remember(settings.defaultShift) {
        mutableStateOf(settings.defaultShift)
    }
    var defaultTimeEntryMode by remember(settings.defaultTimeEntryMode) {
        mutableStateOf(settings.defaultTimeEntryMode)
    }
    var timeRoundingMinutes by remember(settings.timeRoundingMinutes) {
        mutableIntStateOf(settings.timeRoundingMinutes)
    }
    var dayEditorPresentation by remember {
        mutableStateOf(settings.dayEditorPresentation)
    }

    SettingsSubpage(
        title = "工时与班次",
        subtitle = "标准工时决定加班拆分与月计划",
        testTag = "work_settings_screen",
        saveEnabled = workdays.isNotEmpty(),
        saveTag = "save_work_settings",
        onBack = onBack,
        onSave = {
            onSave(
                standardMinutes,
                workdays,
                defaultShift,
                defaultTimeEntryMode,
                timeRoundingMinutes,
                dayEditorPresentation,
            )
        },
    ) {
        IosSectionHeader(text = "标准工时")
        IosGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "每天标准工时",
                        style = MaterialTheme.typography.bodyLarge,
                        color = IosLabel,
                    )
                    Text(
                        text = "超过部分自动算加班",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
                IosStepper(
                    valueLabel = "${WorkLedgerMath.formatHours(standardMinutes)} 小时",
                    decreaseEnabled = standardMinutes > 4 * 60,
                    increaseEnabled = standardMinutes < 12 * 60,
                    decreaseTag = "standard_hours_decrease",
                    increaseTag = "standard_hours_increase",
                    onDecrease = {
                        standardMinutes = (standardMinutes - 30).coerceAtLeast(4 * 60)
                    },
                    onIncrease = {
                        standardMinutes = (standardMinutes + 30).coerceAtMost(12 * 60)
                    },
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "工作日", trailing = "至少选择一天")
        IosGroup {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    weekdayOptions.forEach { (day, label) ->
                        val selected = day in workdays
                        IosChoiceChip(
                            label = label,
                            selected = selected,
                            onClick = {
                                workdays = workdays.toMutableSet().apply {
                                    if (!add(day)) remove(day)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            testTag = "weekday_toggle_${day.value}",
                            role = Role.Checkbox,
                            onClickLabel = "星期$label",
                            selectedColor = IosBlue,
                            selectedContentColor = Color.White,
                            unselectedColor = IosFill,
                            unselectedContentColor = IosSecondaryLabel,
                            shape = RoundedCornerShape(10.dp),
                            minHeight = 0.dp,
                            horizontalPadding = 0.dp,
                            verticalPadding = 0.dp,
                        )
                    }
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    text = "非工作日显示橙色，不限制记账",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
                if (workdays.isEmpty()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "请至少选择一个工作日",
                        style = MaterialTheme.typography.labelSmall,
                        color = IosRed,
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "默认班次")
        IosGroup {
            Column(modifier = Modifier.padding(14.dp)) {
                IosSegmentedControl(
                    options = ShiftType.entries.toList(),
                    selected = defaultShift,
                    label = ShiftType::label,
                    onSelect = { defaultShift = it },
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "默认记录方式")
        IosGroup {
            Column(modifier = Modifier.padding(14.dp)) {
                IosSegmentedControl(
                    options = TimeEntryMode.entries.toList(),
                    selected = defaultTimeEntryMode,
                    label = TimeEntryMode::label,
                    onSelect = { defaultTimeEntryMode = it },
                    optionTag = { mode -> "default_entry_mode_${mode.name}" },
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    text = if (defaultTimeEntryMode == TimeEntryMode.CLOCK) {
                        "新记录先填上下班时间，自动扣除休息"
                    } else {
                        "直接填写总工时，可在编辑时切换"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(
            text = "记一笔的面板",
            trailing = "默认${dayEditorPresentation.label}",
        )
        IosGroup {
            Column(modifier = Modifier.padding(14.dp)) {
                EditorPresentationPicker(
                    selected = dayEditorPresentation,
                    onSelect = { selected ->
                        dayEditorPresentation = selected
                        onDayEditorPresentationSelected(selected)
                    },
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    text = if (dayEditorPresentation == DayEditorPresentation.HALF) {
                        "半屏先展示常用内容，可临时展开"
                    } else {
                        "全屏展示更多内容，可临时收起"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "起止时间取整", trailing = "只影响新记录")
        IosGroup {
            Column(modifier = Modifier.padding(14.dp)) {
                IosSegmentedControl(
                    options = WorkLedgerMath.supportedTimeRounding,
                    selected = timeRoundingMinutes,
                    label = { minutes ->
                        if (minutes == 1) "精确" else "$minutes 分"
                    },
                    onSelect = { timeRoundingMinutes = it },
                    optionTag = { minutes -> "time_rounding_$minutes" },
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    text = "按最近刻度取整，只影响新记录",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }
    }
}

@Composable
internal fun EditorPresentationPicker(
    selected: DayEditorPresentation,
    onSelect: (DayEditorPresentation) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DayEditorPresentation.entries.forEach { option ->
            val isSelected = option == selected
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 112.dp)
                    .testTag("editor_presentation_${option.name}")
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    ),
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) IosBlueSoft else IosFillSecondary,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 0.5.dp,
                    color = if (isSelected) {
                        IosBlue.copy(alpha = 0.72f)
                    } else {
                        IosSecondaryLabel.copy(alpha = 0.16f)
                    },
                ),
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) {
                                    ElevatedBackground.copy(alpha = 0.72f)
                                } else {
                                    IosFill
                                },
                            ),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(
                                    if (option == DayEditorPresentation.HALF) {
                                        28.dp
                                    } else {
                                        43.dp
                                    },
                                )
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 7.dp,
                                        topEnd = 7.dp,
                                    ),
                                )
                                .background(
                                    if (isSelected) {
                                        IosBlue
                                    } else {
                                        IosSecondaryLabel.copy(alpha = 0.32f)
                                    },
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 5.dp)
                                    .size(width = 14.dp, height = 2.dp)
                                    .background(
                                        Color.White.copy(alpha = 0.7f),
                                        CircleShape,
                                    ),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = option.label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isSelected) IosBlue else IosLabel,
                        )
                        if (option == DayEditorPresentation.HALF) {
                            Text(
                                text = "推荐",
                                modifier = Modifier
                                    .background(
                                        if (isSelected) {
                                            IosBlue.copy(alpha = 0.12f)
                                        } else {
                                            IosFill
                                        },
                                        CircleShape,
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) IosBlue else IosSecondaryLabel,
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (option == DayEditorPresentation.HALF) {
                            "好触达 · 可展开"
                        } else {
                            "信息多 · 可收起"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = IosSecondaryLabel,
                    )
                }
            }
        }
    }
}

@Composable
fun AboutPrivacyScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    SettingsSubpage(
        title = "关于与隐私",
        subtitle = "一个轻量、按天记录的记一笔",
        testTag = "about_privacy_screen",
        saveEnabled = true,
        saveTag = null,
        onBack = onBack,
        onSave = null,
    ) {
        IosSectionHeader(text = "应用")
        IosGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LedgerAppIcon(
                        modifier = Modifier.size(48.dp),
                        cornerRadius = 15.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("about_build_identity")
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "复制构建信息",
                                onClick = { BuildIdentity.copy(context) },
                            ),
                    ) {
                        Text(
                            text = "记一笔",
                            style = MaterialTheme.typography.titleLarge,
                            color = IosLabel,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "版本 ${BuildIdentity.compact}",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = IosSecondaryLabel,
                                maxLines = 1,
                            )
                            Text(
                                text = "复制",
                                style = MaterialTheme.typography.labelSmall,
                                color = IosBlue,
                            )
                        }
                        Text(
                            text = BuildIdentity.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = IosTertiaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "只记每天做了多久，月历可看工时与收入",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosSecondaryLabel,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "本地与隐私")
        IosGroup {
            PrivacyLine(
                title = "数据留在本机",
                detail = "工时存 Room，设置存 DataStore，均不上传",
            )
            IosDivider(startPadding = 16.dp)
            PrivacyLine(
                title = "不申请网络权限",
                detail = "无账号、云同步、广告或统计 SDK",
            )
            IosDivider(startPadding = 16.dp)
            PrivacyLine(
                title = "通知与小组件按需使用",
                detail = "仅启用提醒时申请通知权限，小组件只读本机",
            )
            IosDivider(startPadding = 16.dp)
            PrivacyLine(
                title = "备份由你掌控",
                detail = "备份由系统文件选择器保存，请妥善保管",
            )
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "产品说明")
        IosGroup {
            Text(
                text = "clean-room 独立实现，不复用第三方资源",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = IosSecondaryLabel,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SettingsSubpage(
    title: String,
    subtitle: String,
    testTag: String,
    saveEnabled: Boolean,
    saveTag: String?,
    onBack: () -> Unit,
    onSave: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scrollState = rememberScrollState()
    val collapsed = rememberTopBarCollapsed(scrollState)
    Column(modifier = Modifier.fillMaxSize().testTag(testTag)) {
        WorkLedgerTopBar(
            title = title,
            subtitle = subtitle,
            testTag = "${testTag}_top_bar",
            onBack = onBack,
            collapsed = collapsed,
            trailing = {
                if (onSave != null) {
                    TextButton(
                        onClick = onSave,
                        enabled = saveEnabled,
                        modifier = if (saveTag != null) {
                            Modifier.testTag(saveTag)
                        } else {
                            Modifier
                        },
                    ) {
                        Text(
                            text = "保存",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (saveEnabled) IosBlue else IosTertiaryLabel,
                        )
                    }
                }
            },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .imePadding()
                .verticalScroll(scrollState)
                .testTag("${testTag}_content")
                .padding(horizontal = 16.dp)
                .padding(top = WorkLedgerTokens.TopBarToContent, bottom = 28.dp),
            content = content,
        )
    }
}

@Composable
private fun ProfileNavigationRow(
    symbol: String,
    title: String,
    subtitle: String,
    symbolBackground: Color,
    symbolColor: Color,
    testTag: String,
    trailingValue: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(role = Role.Button, onClickLabel = title, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileSymbol(
            symbol = symbol,
            background = symbolBackground,
            color = symbolColor,
        )
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailingValue != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = IosTertiaryLabel,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(6.dp))
        LedgerSymbolGlyph(
            symbol = "chevR",
            tint = IosTertiaryLabel,
            size = 16.dp,
        )
    }
}

@Composable
private fun ProfileActionRow(
    title: String,
    subtitle: String,
    symbol: String,
    symbolBackground: Color,
    symbolColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(role = Role.Button, onClickLabel = title, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileSymbol(
            symbol = symbol,
            background = symbolBackground,
            color = symbolColor,
        )
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = "›",
            style = MaterialTheme.typography.titleLarge,
            color = IosTertiaryLabel,
        )
    }
}

@Composable
private fun ProfileSymbol(
    symbol: String,
    background: Color,
    color: Color,
) {
    LedgerIconTile(
        symbol = symbol,
        background = background,
        tint = color,
        tileSize = 36.dp,
        cornerRadius = 11.dp,
        iconSize = 18.dp,
    )
}

@Composable
private fun OvertimeCompensationRow(
    title: String,
    subtitle: String,
    selectedBasisPoints: Int,
    customValue: String,
    fixedHourlyRateValue: String,
    onSelect: (Int) -> Unit,
    onCustomValueChange: (String) -> Unit,
    onFixedHourlyRateChange: (String) -> Unit,
    tagPrefix: String,
) {
    val options = listOf(100, 150, 200, 300)
    val fixedHourlyRateCents = parseOptionalMoney(
        fixedHourlyRateValue,
        WorkLedgerMath.MAX_HOURLY_RATE_CENTS,
    ) ?: 0
    val usesFixedHourlyRate = fixedHourlyRateCents > 0
    val modeColor = if (usesFixedHourlyRate) IosGreen else IosBlue
    val modeBackground = if (usesFixedHourlyRate) IosGreenSoft else IosBlueSoft

    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics {
                stateDescription = if (usesFixedHourlyRate) {
                    "按自定义加班工资计算，倍率设置已隐藏"
                } else {
                    "按加班倍率计算"
                }
            },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Surface(
                shape = CircleShape,
                color = modeBackground,
                contentColor = modeColor,
            ) {
                Text(
                    text = if (usesFixedHourlyRate) {
                        "固定时薪"
                    } else {
                        "${WorkLedgerMath.formatMultiplier(selectedBasisPoints)} 倍率"
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LedgerTextField(
            value = fixedHourlyRateValue,
            onValueChange = onFixedHourlyRateChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_fixed_hourly_rate"),
            label = "自定义加班工资",
            prefixText = "¥",
            suffixText = "/ 小时",
            placeholder = "留空则按加班倍率计算",
            singleLine = true,
            isError = parseOptionalMoney(
                fixedHourlyRateValue,
                WorkLedgerMath.MAX_HOURLY_RATE_CENTS,
            ) == null,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
            ),
        )
        Spacer(Modifier.height(9.dp))
        if (usesFixedHourlyRate) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${tagPrefix}_fixed_rate_summary"),
                shape = RoundedCornerShape(WorkLedgerTokens.InnerRadius),
                color = IosGreenSoft,
                border = BorderStroke(1.dp, IosGreen.copy(alpha = 0.16f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(IosGreen),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "当前按自定义时薪计算",
                            style = MaterialTheme.typography.labelMedium,
                            color = IosLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${
                                WorkLedgerMath.formatMoney(
                                    fixedHourlyRateCents.toLong(),
                                )
                            } / 小时 × 实际加班时长",
                            style = MaterialTheme.typography.labelSmall,
                            color = IosSecondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            Text(
                text = "未填写固定时薪，继续按下方倍率计算",
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            IosSegmentedControl(
                options = options,
                selected = selectedBasisPoints,
                label = WorkLedgerMath::formatMultiplier,
                onSelect = onSelect,
                optionTag = { basisPoints ->
                    "${tagPrefix}_${basisPoints}"
                },
            )
            Spacer(Modifier.height(10.dp))
            LedgerTextField(
                value = customValue,
                onValueChange = onCustomValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${tagPrefix}_custom"),
                label = "自定义倍率",
                suffixText = "×",
                placeholder = "1.25",
                singleLine = true,
                isError =
                    WorkLedgerMath.parseMultiplierToBasisPoints(customValue) == null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
            )
        }
    }
}

/** 指定日期规则的副标题：不重复时列日期，重复时列「几号」。 */
internal fun dateListDetail(rule: CustomIncomeRule): String {
    if (rule.dates.isEmpty()) return "指定日期 · 未选择"
    if (rule.repeatMonthly) {
        val days = rule.dates.map { it.dayOfMonth }.distinct().sorted()
        val shown = days.take(3).joinToString("/")
        val suffix = if (days.size > 3) " 等 ${days.size} 天" else " 号"
        return "每月 $shown$suffix"
    }
    val count = rule.dates.size
    // 窄屏一行放不下 4 个日期，只列 3 个并注明总数。
    val shown = rule.dates.take(3).joinToString("、") {
        "${it.monthValue}/${it.dayOfMonth}"
    }
    val suffix = if (count > 3) " 等 $count 天" else " · $count 天"
    return "指定日期 $shown$suffix"
}

@Composable
private fun CustomIncomeRuleRow(
    rule: CustomIncomeRule,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val cadenceDetail = when (rule.cadence) {
        CustomIncomeCadence.PAY_CYCLE -> "每个工资周期"
        CustomIncomeCadence.WORKDAY -> "每个出勤日"
        CustomIncomeCadence.ONE_TIME ->
            "仅一次 · ${rule.targetCycleStart ?: "未指定周期"}"
        CustomIncomeCadence.DATE_LIST -> dateListDetail(rule)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = rule.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = WorkLedgerMath.formatMoney(rule.amountCents.toLong()),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (rule.type.isDeduction) IosOrange else IosGreen,
                    maxLines = 1,
                )
            }
            Text(
                text = "${rule.type.label} · $cadenceDetail",
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(
            onClick = onEdit,
            modifier = Modifier
                .heightIn(min = WorkLedgerTokens.TouchTarget)
                .testTag("custom_income_rule_edit_${rule.id}"),
        ) {
            Text(
                text = "修改",
                style = MaterialTheme.typography.labelMedium,
                color = IosBlue,
            )
        }
        TextButton(
            onClick = onDelete,
            modifier = Modifier
                .heightIn(min = WorkLedgerTokens.TouchTarget)
                .testTag("custom_income_rule_delete_${rule.id}"),
        ) {
            Text(
                text = "删除",
                style = MaterialTheme.typography.labelMedium,
                color = IosRed,
            )
        }
    }
}

@Composable
private fun CustomIncomeRuleDialog(
    initial: CustomIncomeRule?,
    cycle: PayCycle,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (CustomIncomeRule) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            color = ElevatedBackground,
            contentColor = IosLabel,
        ) {
            CustomIncomeRuleForm(
                initial = initial,
                cycle = cycle,
                today = today,
                onDismiss = onDismiss,
                onConfirm = onConfirm,
            )
        }
    }
}

/**
 * 弹窗内容单独抽出，便于 Robolectric 直接渲染表单：
 * Compose 的 Dialog 窗口在 Robolectric 下对文本输入会无限重组。
 */
@Composable
internal fun CustomIncomeRuleForm(
    initial: CustomIncomeRule?,
    cycle: PayCycle,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (CustomIncomeRule) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var amountText by remember(initial) {
        mutableStateOf(
            initial?.amountCents
                ?.let { WorkLedgerMath.formatMoney(it.toLong()).removePrefix("¥") }
                .orEmpty(),
        )
    }
    var typeName by remember(initial) {
        mutableStateOf(
            (initial?.type ?: IncomeAdjustmentType.ALLOWANCE).name,
        )
    }
    var cadenceName by remember(initial) {
        mutableStateOf(
            (initial?.cadence ?: CustomIncomeCadence.PAY_CYCLE).name,
        )
    }
    var targetCycleStart by remember(initial) {
        mutableStateOf(initial?.targetCycleStart ?: cycle.start)
    }
    var selectedDates by remember(initial) {
        mutableStateOf(initial?.dates?.toSet().orEmpty())
    }
    var repeatMonthly by remember(initial) {
        mutableStateOf(initial?.repeatMonthly ?: false)
    }
    var datePickerOpen by remember(initial) { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val amountCents = WorkLedgerMath.parseMoneyToCents(
        input = amountText,
        maxCents = WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val type = IncomeAdjustmentType.entries.firstOrNull { it.name == typeName }
        ?: IncomeAdjustmentType.ALLOWANCE
    val cadence = CustomIncomeCadence.entries.firstOrNull {
        it.name == cadenceName
    } ?: CustomIncomeCadence.PAY_CYCLE
    val previewCycle = remember(cadence, targetCycleStart, repeatMonthly) {
        if (cadence == CustomIncomeCadence.DATE_LIST) {
            PayCycle.forMonth(
                month = java.time.YearMonth.from(targetCycleStart),
                startDay = cycle.start.dayOfMonth,
                endDay = cycle.end.dayOfMonth,
            )
        } else {
            null
        }
    }
    val canSave = name.trim().isNotEmpty() &&
        name.trim().length <= 40 &&
        amountCents != null &&
        amountCents > 0 &&
        (cadence != CustomIncomeCadence.DATE_LIST || selectedDates.isNotEmpty())

    Column(
        modifier = Modifier
            .heightIn(max = 680.dp)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
    ) {
                Text(
                    text = if (initial == null) {
                        "新增自定义津贴或扣款"
                    } else {
                        "修改自定义项目"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = IosLabel,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "设置金额与计入方式，保存收入设置后生效",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(14.dp))
                LedgerTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_income_rule_name"),
                    label = "项目名称",
                    placeholder = "夜班补贴",
                    singleLine = true,
                    isError = name.length > 40,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Next,
                    ),
                )
                Spacer(Modifier.height(10.dp))
                IosSegmentedControl(
                    options = listOf(
                        IncomeAdjustmentType.ALLOWANCE,
                        IncomeAdjustmentType.DEDUCTION,
                    ),
                    selected = type,
                    label = IncomeAdjustmentType::label,
                    onSelect = { typeName = it.name },
                    optionTag = { item -> "custom_income_type_${item.name}" },
                )
                Spacer(Modifier.height(10.dp))
                LedgerTextField(
                    value = amountText,
                    onValueChange = { amountText = it.take(16) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_income_rule_amount"),
                    label = "金额",
                    prefixText = "¥",
                    placeholder = "",
                    singleLine = true,
                    isError = amountText.isNotBlank() &&
                        (amountCents == null || amountCents <= 0),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "计入方式",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosSecondaryLabel,
                )
                Spacer(Modifier.height(7.dp))
                // 4 个中文选项在 320dp 下一行会挤压，改成紧凑的 2×2 网格。
                CustomIncomeCadence.entries.chunked(2).forEachIndexed {
                        rowIndex,
                        rowOptions,
                    ->
                    if (rowIndex > 0) {
                        Spacer(Modifier.height(6.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowOptions.forEach { option ->
                            IosChoiceChip(
                                label = option.label,
                                selected = cadence == option,
                                onClick = {
                                    cadenceName = option.name
                                    if (option != CustomIncomeCadence.DATE_LIST) {
                                        selectedDates = emptySet()
                                        repeatMonthly = false
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "custom_income_cadence_${option.name}",
                                horizontalPadding = 4.dp,
                                verticalPadding = 9.dp,
                                minHeight = 40.dp,
                                outlineWhenUnselected = true,
                                shape = RoundedCornerShape(10.dp),
                                textStyle = MaterialTheme.typography.labelSmall,
                            )
                        }
                        if (rowOptions.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                if (cadence == CustomIncomeCadence.DATE_LIST) {
                    Spacer(Modifier.height(14.dp))
                    DateListRuleSection(
                        cycle = previewCycle ?: cycle,
                        today = today,
                        selectedDates = selectedDates,
                        repeatMonthly = repeatMonthly,
                        dailyAmountCents = amountCents?.toLong() ?: 0L,
                        onPickDates = { datePickerOpen = true },
                        onRepeatMonthlyChange = { repeatMonthly = it },
                    )
                }
                if (cadence == CustomIncomeCadence.ONE_TIME) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "生效工资周期",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosSecondaryLabel,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = {
                                targetCycleStart = shiftCycleStart(
                                    targetCycleStart,
                                    -1,
                                )
                            },
                            modifier = Modifier.heightIn(
                                min = WorkLedgerTokens.TouchTarget,
                            ),
                        ) {
                            Text("上个月", color = IosBlue)
                        }
                        Text(
                            text = targetCycleStart.toString(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_income_rule_cycle"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = IosLabel,
                            textAlign = TextAlign.Center,
                        )
                        TextButton(
                            onClick = {
                                targetCycleStart = shiftCycleStart(
                                    targetCycleStart,
                                    1,
                                )
                            },
                            modifier = Modifier.heightIn(
                                min = WorkLedgerTokens.TouchTarget,
                            ),
                        ) {
                            Text("下个月", color = IosBlue)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(
                            min = WorkLedgerTokens.TouchTarget,
                        ),
                    ) {
                        Text("取消", color = IosSecondaryLabel)
                    }
                    IosPrimaryButton(
                        label = "保存项目",
                        enabled = canSave,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_income_rule_save"),
                        onClick = {
                            val cents = amountCents ?: return@IosPrimaryButton
                            keyboard?.hide()
                            onConfirm(
                                CustomIncomeRule(
                                    id = initial?.id
                                        ?: UUID.randomUUID().toString(),
                                    name = name.trim(),
                                    type = type,
                                    amountCents = cents,
                                    cadence = cadence,
                                    targetCycleStart = targetCycleStart
                                        .takeIf {
                                            cadence ==
                                                CustomIncomeCadence.ONE_TIME
                                        },
                                    dates = if (
                                        cadence == CustomIncomeCadence.DATE_LIST
                                    ) {
                                        selectedDates.sorted()
                                    } else {
                                        emptyList()
                                    },
                                    repeatMonthly =
                                        cadence == CustomIncomeCadence.DATE_LIST &&
                                            repeatMonthly,
                                    enabled = initial?.enabled ?: true,
                                ),
                            )
                        },
                    )
                }
    }

    if (datePickerOpen) {
        LedgerDateMultiPickerDialog(
            cycle = previewCycle ?: cycle,
            initialDates = selectedDates,
            repeatMonthly = repeatMonthly,
            today = today,
            dailyAmountCents = amountCents?.toLong() ?: 0L,
            onDismiss = { datePickerOpen = false },
            onConfirm = { picked ->
                selectedDates = picked
                datePickerOpen = false
            },
        )
    }
}

@Composable
private fun DateListRuleSection(
    cycle: PayCycle,
    today: LocalDate,
    selectedDates: Set<LocalDate>,
    repeatMonthly: Boolean,
    dailyAmountCents: Long,
    onPickDates: () -> Unit,
    onRepeatMonthlyChange: (Boolean) -> Unit,
) {
    val arrivedDays = selectedDates.count { !it.isAfter(today) }
    val subtitle = when {
        selectedDates.isEmpty() -> "还没有选择日期"
        repeatMonthly -> dateListDetail(
            CustomIncomeRule(
                id = "preview",
                name = "preview",
                type = IncomeAdjustmentType.ALLOWANCE,
                amountCents = 1,
                cadence = CustomIncomeCadence.DATE_LIST,
                dates = selectedDates.sorted(),
                repeatMonthly = true,
            ),
        )
        else -> "已选 ${selectedDates.size} 天 · 已过 $arrivedDays 天"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = WorkLedgerTokens.TouchTarget)
            .testTag("custom_income_rule_dates")
            .clickable(role = Role.Button, onClickLabel = "选择日期") {
                onPickDates()
            }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "选择日期",
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                modifier = Modifier.testTag("custom_income_rule_dates_detail"),
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = if (selectedDates.isEmpty()) "选择" else "修改",
            style = MaterialTheme.typography.labelMedium,
            color = IosBlue,
            maxLines = 1,
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(IosSeparator.copy(alpha = 0.6f)),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = WorkLedgerTokens.TouchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "每月重复",
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
                maxLines = 1,
            )
            Text(
                text = if (repeatMonthly) {
                    "按所选「几号」每月生效，小月缺日不计"
                } else {
                    "只在 ${cycle.label} 生效"
                },
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        LedgerSwitch(
            checked = repeatMonthly,
            onCheckedChange = onRepeatMonthlyChange,
            modifier = Modifier.testTag("custom_income_rule_repeat"),
        )
    }
    if (!repeatMonthly && selectedDates.isNotEmpty()) {
        val pendingDays = selectedDates.count { it.isAfter(today) }
        Text(
            text = if (pendingDays > 0) {
                "已到账 ${WorkLedgerMath.formatMoney(dailyAmountCents * arrivedDays)} · " +
                    "待到账 ${WorkLedgerMath.formatMoney(dailyAmountCents * pendingDays)}"
            } else {
                "已到账 ${WorkLedgerMath.formatMoney(dailyAmountCents * arrivedDays)}"
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_income_rule_dates_amount"),
            style = MaterialTheme.typography.bodySmall,
            color = IosGreen,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    Spacer(Modifier.height(6.dp))
}

private fun shiftCycleStart(start: LocalDate, months: Long): LocalDate {
    val targetMonth = java.time.YearMonth.from(start).plusMonths(months)
    return targetMonth.atDay(
        start.dayOfMonth.coerceAtMost(targetMonth.lengthOfMonth()),
    )
}

@Composable
private fun PrivacyLine(
    title: String,
    detail: String,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = IosLabel,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = IosSecondaryLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val weekdayOptions = listOf(
    DayOfWeek.MONDAY to "一",
    DayOfWeek.TUESDAY to "二",
    DayOfWeek.WEDNESDAY to "三",
    DayOfWeek.THURSDAY to "四",
    DayOfWeek.FRIDAY to "五",
    DayOfWeek.SATURDAY to "六",
    DayOfWeek.SUNDAY to "日",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkProfilesScreen(
    profiles: List<WorkProfile>,
    activeProfileId: String,
    onBack: () -> Unit,
    onSwitch: (String) -> Unit,
    onCreate: (String, ShiftColorKey) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onExportCurrent: () -> Unit = {},
    onImportArchive: () -> Unit = {},
) {
    var showCreateSheet by remember { mutableStateOf(false) }
    var newName by remember(showCreateSheet) { mutableStateOf("") }
    var newColor by remember(showCreateSheet) { mutableStateOf(ShiftColorKey.BLUE) }
    var renaming by remember { mutableStateOf<WorkProfile?>(null) }
    var deleting by remember { mutableStateOf<WorkProfile?>(null) }
    val createSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_manage_screen"),
    ) {
        WorkLedgerTopBar(
            title = "工作档案",
            subtitle = "每份工作的工时、收入与目标互相独立",
            onBack = onBack,
            testTag = "profile_manage_top_bar",
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .testTag("profile_manage_scroll")
                .padding(horizontal = WorkLedgerTokens.PageHorizontal)
                .padding(top = WorkLedgerTokens.TopBarToContent),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorkLedgerTokens.InnerRadius),
                color = IosBlueSoft.copy(alpha = 0.62f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "i",
                        modifier = Modifier
                            .size(22.dp)
                            .background(
                                ElevatedBackground.copy(alpha = 0.72f),
                                CircleShape,
                            ),
                        style = MaterialTheme.typography.labelMedium,
                        color = IosBlue,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = "切换工作会同步切换日历、统计与收入设置",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosBlue,
                    )
                }
            }

            Spacer(Modifier.height(WorkLedgerTokens.SectionGap))
            IosSectionHeader(text = "工作数据")
            IosGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = WorkLedgerTokens.TouchTarget)
                        .testTag("profile_export_current")
                        .clickable(role = Role.Button, onClickLabel = "导出当前工作") {
                            onExportCurrent()
                        }
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "导出当前工作",
                            style = MaterialTheme.typography.bodyLarge,
                            color = IosLabel,
                        )
                        Text(
                            text = "只包含这份工作的工时、设置和结算",
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text("JSON", style = MaterialTheme.typography.labelMedium, color = IosBlue)
                }
                IosDivider(startPadding = 16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = WorkLedgerTokens.TouchTarget)
                        .testTag("profile_import_archive")
                        .clickable(role = Role.Button, onClickLabel = "导入工作档案") {
                            onImportArchive()
                        }
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "导入工作档案",
                            style = MaterialTheme.typography.bodyLarge,
                            color = IosLabel,
                        )
                        Text(
                            text = "默认新建档案，不会覆盖现有工作",
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text("JSON", style = MaterialTheme.typography.labelMedium, color = IosBlue)
                }
            }

            Spacer(Modifier.height(WorkLedgerTokens.SectionGap))
            IosSectionHeader(
                text = "工作档案",
                trailing = "${profiles.size} / 8",
            )
            IosGroup {
                profiles.forEachIndexed { index, profile ->
                    val active = profile.id == activeProfileId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .testTag("profile_row_${profile.id}")
                            .clickable(
                                role = Role.Button,
                                onClickLabel = if (active) "当前工作" else "切换到${profile.name}",
                                onClick = {
                                    if (!active) onSwitch(profile.id)
                                },
                            )
                            .padding(horizontal = WorkLedgerTokens.CardPadding, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val (background, foreground) = profileColors(profile.colorKey)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(background, RoundedCornerShape(WorkLedgerTokens.InnerRadius)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = profile.name.take(1),
                                style = MaterialTheme.typography.titleMedium,
                                color = foreground,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = IosLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (active) "当前使用中" else "点按切换",
                                modifier = Modifier.testTag("profile_status_${profile.id}"),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (active) IosGreen else IosSecondaryLabel,
                            )
                        }
                        if (active) {
                            Text(
                                text = "当前",
                                modifier = Modifier
                                    .background(IosGreenSoft, CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = IosGreen,
                            )
                        }
                        TextButton(
                            onClick = { renaming = profile },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 8.dp,
                                vertical = 0.dp,
                            ),
                            modifier = Modifier.heightIn(min = WorkLedgerTokens.TouchTarget),
                        ) {
                            Text(
                                "改名",
                                style = MaterialTheme.typography.labelMedium,
                                color = IosSecondaryLabel,
                            )
                        }
                        if (profile.id != DEFAULT_PROFILE_ID && profiles.size > 1) {
                            TextButton(
                                onClick = { deleting = profile },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 8.dp,
                                    vertical = 0.dp,
                                ),
                                modifier = Modifier.heightIn(min = WorkLedgerTokens.TouchTarget),
                            ) {
                                Text(
                                    "删除",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IosRed,
                                )
                            }
                        }
                    }
                    if (index != profiles.lastIndex) {
                        IosDivider(startPadding = 68.dp)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = WorkLedgerTokens.TouchTarget)
                    .testTag("profile_add_work")
                    .clickable(
                        enabled = profiles.size < 8,
                        role = Role.Button,
                        onClickLabel = "新建工作档案",
                    ) { showCreateSheet = true },
                shape = RoundedCornerShape(WorkLedgerTokens.CardRadius),
                color = if (profiles.size < 8) IosBlueSoft else IosFill,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (profiles.size < 8) "＋ 新建工作" else "已达 8 份上限",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (profiles.size < 8) IosBlue else IosSecondaryLabel,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "最多 8 份工作，删除会同时删除其工时",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showCreateSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = createSheetState,
            containerColor = ElevatedBackground,
            contentColor = IosLabel,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "新建工作",
                            style = MaterialTheme.typography.headlineMedium,
                            color = IosLabel,
                        )
                        Text(
                            text = "新档案拥有独立工时、班次与收入",
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                        )
                    }
                    TextButton(
                        onClick = { showCreateSheet = false },
                        modifier = Modifier.heightIn(min = WorkLedgerTokens.TouchTarget),
                    ) {
                        Text("取消", color = IosSecondaryLabel)
                    }
                }
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { value ->
                        if (value.length <= 20) newName = value
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_create_name"),
                    label = { Text("工作名称") },
                    placeholder = { Text("夜班兼职") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    shape = RoundedCornerShape(WorkLedgerTokens.InnerRadius),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "标记颜色",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShiftColorKey.entries.forEach { key ->
                        val (background, foreground) = profileColors(key)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    if (newColor == key) foreground else background,
                                    CircleShape,
                                )
                                .clickable(
                                    role = Role.RadioButton,
                                    onClickLabel = "选择${profileColorLabel(key)}",
                                    onClick = { newColor = key },
                                )
                                .semantics {
                                    selected = newColor == key
                                    stateDescription = if (newColor == key) {
                                        "已选中"
                                    } else {
                                        "未选中"
                                    }
                                    contentDescription = profileColorLabel(key)
                                }
                                .testTag("profile_color_${key.name}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (newColor == key) {
                                Text(
                                    text = "✓",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                IosPrimaryButton(
                    label = "新建并切换",
                    enabled = newName.trim().isNotEmpty() && profiles.size < 8,
                    modifier = Modifier.testTag("profile_create_button"),
                    onClick = {
                        val name = newName.trim()
                        if (name.isNotEmpty()) {
                            onCreate(name, newColor)
                            showCreateSheet = false
                        }
                    },
                )
            }
        }
    }

    renaming?.let { profile ->
        ProfileNameDialog(
            title = "重命名工作",
            initial = profile.name,
            confirmLabel = "保存",
            onDismiss = { renaming = null },
            onConfirm = { name ->
                onRename(profile.id, name)
                renaming = null
            },
        )
    }
    deleting?.let { profile ->
        LedgerConfirmDialog(
            title = "删除“${profile.name}”？",
            message = "该工作的全部工时记录、班次模板和收入设置都会删除，" +
                "且无法撤销，建议先导出完整备份",
            confirmLabel = "删除工作",
            destructive = true,
            onConfirm = {
                onDelete(profile.id)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileArchiveImportSheet(
    preview: ProfileArchiveImportPreview,
    miuixEnabled: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (ProfileArchiveImportMode) -> Unit,
) {
    var mode by remember {
        mutableStateOf(ProfileArchiveImportMode.NEW_PROFILE)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    MiuixExperimentRoot(enabled = miuixEnabled) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = ElevatedBackground,
            contentColor = IosLabel,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_archive_import_sheet")
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 18.dp),
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "导入工作档案",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IosLabel,
                    )
                    Text(
                        text = "${preview.archive.profile.name} · ${preview.recordCount} 条记录",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = WorkLedgerTokens.TouchTarget),
                ) {
                    Text("取消", color = IosSecondaryLabel)
                }
            }
            Spacer(Modifier.height(14.dp))
            ProfileArchiveModeRow(
                title = "新建工作档案",
                detail = "保留现有数据，导入后自动切换",
                testTag = "profile_archive_mode_new",
                selected = mode == ProfileArchiveImportMode.NEW_PROFILE,
                onClick = { mode = ProfileArchiveImportMode.NEW_PROFILE },
            )
            Spacer(Modifier.height(8.dp))
            ProfileArchiveModeRow(
                title = "替换当前工作",
                detail = "只替换 ${preview.targetProfileName}，先创建安全点",
                testTag = "profile_archive_mode_replace",
                selected = mode == ProfileArchiveImportMode.REPLACE_CURRENT,
                onClick = { mode = ProfileArchiveImportMode.REPLACE_CURRENT },
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "日历与节假日采用非覆盖合并，冲突项会保留本机设置",
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = WorkLedgerTokens.TouchTarget)
                    .testTag("profile_archive_import_confirm")
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "确认导入工作档案",
                    ) { onConfirm(mode) },
                shape = RoundedCornerShape(WorkLedgerTokens.CardRadius),
                color = IosBlueSoft,
            ) {
                Text(
                    text = if (mode == ProfileArchiveImportMode.NEW_PROFILE) {
                        "新建并导入"
                    } else {
                        "确认替换当前工作"
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = IosBlue,
                    textAlign = TextAlign.Center,
                )
            }
            if (preview.mergePreview.overridesSkipped > 0 || preview.mergePreview.holidaysSkipped > 0) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "将跳过 ${preview.mergePreview.overridesSkipped} 个日期冲突和 ${preview.mergePreview.holidaysSkipped} 个节假日冲突",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            }
        }
    }
}

@Composable
private fun ProfileArchiveModeRow(
    title: String,
    detail: String,
    testTag: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(WorkLedgerTokens.InnerRadius))
            .background(if (selected) IosBlueSoft else IosFill)
            .clickable(
                role = Role.RadioButton,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (selected) "●" else "○",
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) IosBlue else IosSecondaryLabel,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosLabel,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ProfileNameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(initial) { mutableStateOf(initial) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            shape = RoundedCornerShape(16.dp),
            color = ElevatedBackground,
            contentColor = IosLabel,
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { text ->
                        if (text.length <= 20) value = text
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    TextButton(
                        onClick = { onConfirm(value.trim()) },
                        enabled = value.trim().isNotEmpty(),
                    ) {
                        Text(confirmLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyPayPreviewRow(
    label: String,
    value: String,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = IosSecondaryLabel,
        )
        Text(
            text = value,
            modifier = Modifier.testTag(tag),
            style = MaterialTheme.typography.bodyMedium,
            color = IosLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun weekStartsOnLabel(dayOfWeek: DayOfWeek): String =
    weekdayOptions.firstOrNull { it.first == dayOfWeek }?.second?.let { "周$it" }
        ?: "周一"

private fun profileColors(key: ShiftColorKey): Pair<Color, Color> = when (key) {
    ShiftColorKey.BLUE -> IosBlueSoft to IosBlue
    ShiftColorKey.GREEN -> IosGreenSoft to IosGreen
    ShiftColorKey.INDIGO -> IosIndigoSoft to IosIndigo
    ShiftColorKey.ORANGE -> IosOrangeSoft to IosOrange
    ShiftColorKey.RED -> IosFillSecondary to IosRed
    ShiftColorKey.TEAL -> IosGreenSoft to IosGreen
}

private fun profileColorLabel(key: ShiftColorKey): String = when (key) {
    ShiftColorKey.BLUE -> "蓝色"
    ShiftColorKey.GREEN -> "绿色"
    ShiftColorKey.INDIGO -> "靛蓝"
    ShiftColorKey.ORANGE -> "橙色"
    ShiftColorKey.RED -> "红色"
    ShiftColorKey.TEAL -> "青色"
}
