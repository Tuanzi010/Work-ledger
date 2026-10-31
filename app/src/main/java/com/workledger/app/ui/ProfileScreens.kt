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
import androidx.compose.ui.graphics.Color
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
import com.workledger.app.domain.HolidayCatalog
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.PayCycle
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.TimeEntryMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.domain.WorkProfile
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.ui.theme.ElevatedBackground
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
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.WorkLedgerTokens
import java.time.DayOfWeek
import java.time.LocalDate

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
    onOpenWorkSettings: () -> Unit,
    onOpenShiftTemplates: () -> Unit,
    onOpenRotation: () -> Unit,
    onOpenHolidays: () -> Unit,
    catalog: HolidayCatalog = HolidayCatalog.builtin,
    overrideCount: Int = 0,
    appLockEnabled: Boolean = false,
) {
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
    val topBarSubtitle = RootTopBarCopy.profile(
        profileCount = profileCount,
        profileName = currentProfile.name,
    )

    Column(modifier = Modifier.fillMaxSize().testTag("profile_screen")) {
        WorkLedgerTopBar(
            title = "我的",
            subtitle = topBarSubtitle,
            leadingMark = TopBarMark.PROFILE,
            collapsed = collapsed,
            testTag = "profile_top_bar",
            trailing = {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    modifier = Modifier
                        .background(IosBlueSoft, CircleShape)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = IosBlue,
                    maxLines = 1,
                )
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
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_current_work")
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "管理或切换工作档案",
                        onClick = onOpenProfiles,
                    ),
                shape = RoundedCornerShape(18.dp),
                color = ElevatedBackground,
                border = BorderStroke(0.5.dp, IosSeparator.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(IosBlueSoft, RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "工",
                            style = MaterialTheme.typography.titleMedium,
                            color = IosBlue,
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "当前工作 · ${currentProfile.name}",
                            modifier = Modifier.testTag("profile_current_work_name"),
                            style = MaterialTheme.typography.titleMedium,
                            color = IosLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (profileCount > 1) {
                                "$profileCount 份工作档案 · 记录与收入独立"
                            } else {
                                "点此新建工作档案"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = IosSecondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "›",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IosTertiaryLabel,
                    )
                }
            }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "工作与收入")
        IosGroup {
            ProfileNavigationRow(
                symbol = "¥",
                title = "收入设置",
                subtitle = when {
                    !settings.hasIncomeConfigured && settings.incomeMode ==
                        IncomeMode.HOURLY -> "未设置时薪，收入估算关闭"

                    !settings.hasIncomeConfigured ->
                        "未设置月薪，收入估算关闭"

                    settings.incomeMode == IncomeMode.HOURLY ->
                        "时薪 ¥${WorkLedgerMath.formatHourlyRate(settings.hourlyRateCents)}" +
                            " · ${settings.payCycleStartDay}–${settings.payCycleEndDay}日"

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
                symbolBackground = IosGreenSoft,
                symbolColor = IosGreen,
                testTag = "profile_income_adjustments",
                onClick = onOpenIncomeAdjustments,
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
                    "每 ${settings.rotationSequence.size} 天循环 · 仅作计划提示"
                },
                symbolBackground = IosOrangeSoft,
                symbolColor = IosOrange,
                testTag = "profile_rotation",
                onClick = onOpenRotation,
            )
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "工具")
        IosGroup {
            ProfileNavigationRow(
                symbol = "历",
                title = "节假日",
                subtitle = holidayDetail,
                symbolBackground = IosOrangeSoft,
                symbolColor = IosOrange,
                testTag = "profile_holidays",
                onClick = onOpenHolidays,
            )
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "应用设置", trailing = "全部只存本机")
        IosGroup {
            ProfileNavigationRow(
                symbol = "设",
                title = "设置与实验",
                subtitle = profileSettingsSummary(
                    settings = settings,
                    appLockEnabled = appLockEnabled,
                ),
                symbolBackground = IosGreenSoft,
                symbolColor = IosGreen,
                testTag = "profile_settings",
                onClick = onOpenSettings,
            )
        }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "所有记录和设置都只保存在这台设备",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                style = MaterialTheme.typography.labelSmall,
                color = IosTertiaryLabel,
                textAlign = TextAlign.Center,
            )
            // 悬浮底栏会盖住页面底部，给内容留出可滚到胶囊上方的空间。
            Spacer(Modifier.height(112.dp))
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
        "外观、实验、提醒与安全"
    } else {
        "已开启 ${enabled.size} 项 · 点此管理"
    }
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
    var monthlySalaryText by remember(settings.monthlySalaryCents) {
        mutableStateOf(
            settings.monthlySalaryCents
                .takeIf { it > 0 }
                ?.let { WorkLedgerMath.formatMoney(it.toLong()).removePrefix("¥") }
                .orEmpty(),
        )
    }
    var workdayMultiplier by remember(settings.workdayOvertimeMultiplierBp) {
        mutableIntStateOf(settings.workdayOvertimeMultiplierBp)
    }
    var offdayMultiplier by remember(settings.offdayOvertimeMultiplierBp) {
        mutableIntStateOf(settings.offdayOvertimeMultiplierBp)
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
    var startDayText by remember(settings.payCycleStartDay) {
        mutableStateOf(settings.payCycleStartDay.toString())
    }
    var endDayText by remember(settings.payCycleEndDay) {
        mutableStateOf(settings.payCycleEndDay.toString())
    }

    val parsedHourlyRateCents = parseOptionalMoney(
        hourlyRateText,
        WorkLedgerMath.MAX_HOURLY_RATE_CENTS,
    )
    val parsedMonthlySalaryCents = parseOptionalMoney(
        monthlySalaryText,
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
    val startDay = startDayText.toIntOrNull()?.takeIf { it in 1..31 }
    val endDay = endDayText.toIntOrNull()?.takeIf { it in 1..31 }
    val valid = parsedHourlyRateCents != null &&
        parsedMonthlySalaryCents != null &&
        parsedFixedAllowanceCents != null &&
        parsedAttendanceBonusCents != null &&
        parsedMealAllowanceCents != null &&
        parsedTransportAllowanceCents != null &&
        parsedDeductionCents != null &&
        parsedIncomeTargetCents != null &&
        parsedTargetMinutes != null &&
        startDay != null &&
        endDay != null
    val cyclePreview = if (startDay != null && endDay != null) {
        PayCycle.containing(today, startDay, endDay)
    } else {
        null
    }
    val updatedSettings = settings.copy(
        incomeMode = mode,
        hourlyRateCents = parsedHourlyRateCents ?: settings.hourlyRateCents,
        monthlySalaryCents = parsedMonthlySalaryCents ?: settings.monthlySalaryCents,
        workdayOvertimeMultiplierBp = workdayMultiplier,
        offdayOvertimeMultiplierBp = offdayMultiplier,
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
        payCycleStartDay = startDay ?: settings.payCycleStartDay,
        payCycleEndDay = endDay ?: settings.payCycleEndDay,
    )

    MiuixExperimentRoot(enabled = settings.miuixExperimentalEnabled) {
        SettingsSubpage(
            title = "收入设置",
            subtitle = "时薪与月薪分开保存，按工资周期统计",
            testTag = "income_settings_screen",
            saveEnabled = valid,
            saveTag = "save_income_settings",
            onBack = onBack,
            onSave = { onSave(updatedSettings) },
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
                    text = if (mode == IncomeMode.HOURLY) {
                        "按小时和加班倍率估算，月薪配置保留"
                    } else {
                        "按基本工资、出勤与加班估算，时薪保留"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        if (mode == IncomeMode.HOURLY) {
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
            }
        } else {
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

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "工资周期")
        IosGroup {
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

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "加班倍率")
        IosGroup {
            OvertimeMultiplierRow(
                title = "工作日加班",
                subtitle = "计划工作日超过标准工时的部分",
                selectedBasisPoints = workdayMultiplier,
                onSelect = { workdayMultiplier = it },
                tagPrefix = "workday_multiplier",
            )
            IosDivider(startPadding = 16.dp)
            OvertimeMultiplierRow(
                title = "休息日加班",
                subtitle = "非计划工作日默认全部按加班计算",
                selectedBasisPoints = offdayMultiplier,
                onSelect = { offdayMultiplier = it },
                tagPrefix = "offday_multiplier",
            )
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "津贴与扣款", trailing = "按已记录出勤")
        IosGroup {
            MoneySettingsField(
                title = "固定津贴",
                subtitle = "每周期固定计入，需有出勤",
                value = fixedAllowanceText,
                onValueChange = { fixedAllowanceText = it },
                tag = "fixed_allowance_input",
                suffix = "/ 周期",
                placeholder = "",
                isError = parsedFixedAllowanceCents == null,
                compact = true,
            )
            IosDivider(startPadding = 16.dp)
            MoneySettingsField(
                title = "全勤奖",
                subtitle = "周期内全勤且无请假时计入",
                value = attendanceBonusText,
                onValueChange = { attendanceBonusText = it },
                tag = "attendance_bonus_input",
                suffix = "/ 周期",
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
                subtitle = "每周期固定扣除，需有出勤",
                value = deductionText,
                onValueChange = { deductionText = it },
                tag = "deduction_input",
                suffix = "/ 周期",
                placeholder = "",
                isError = parsedDeductionCents == null,
                compact = true,
            )
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "月度目标", trailing = "可留空")
        IosGroup {
            MoneySettingsField(
                title = "收入目标",
                subtitle = "统计页显示收入完成度",
                value = incomeTargetText,
                onValueChange = { incomeTargetText = it },
                tag = "income_target_input",
                suffix = "/ 周期",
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
                suffixText = "小时 / 周期",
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
                text = "请检查金额、目标与 1–31 的日期",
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
}

private fun moneyText(cents: Int): String =
    cents.takeIf { it > 0 }
        ?.let { WorkLedgerMath.formatMoney(it.toLong()).removePrefix("¥") }
        .orEmpty()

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
                                    Color.White.copy(alpha = 0.72f)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "记一笔",
                            style = MaterialTheme.typography.titleLarge,
                            color = IosLabel,
                        )
                        Text(
                            text = "版本 ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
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
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(role = Role.Button, onClickLabel = title, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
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
        Spacer(Modifier.width(6.dp))
        Text(
            text = "›",
            style = MaterialTheme.typography.titleLarge,
            color = IosTertiaryLabel,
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
            .padding(horizontal = 14.dp, vertical = 11.dp),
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
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
            color = color,
        )
    }
}

@Composable
private fun OvertimeMultiplierRow(
    title: String,
    subtitle: String,
    selectedBasisPoints: Int,
    onSelect: (Int) -> Unit,
    tagPrefix: String,
) {
    val options = listOf(100, 150, 200, 300)
    Column(modifier = Modifier.padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
            )
            Text(
                text = WorkLedgerMath.formatMultiplier(selectedBasisPoints),
                style = MaterialTheme.typography.labelMedium,
                color = IosBlue,
            )
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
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
    }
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
                            .background(Color.White.copy(alpha = 0.72f), CircleShape),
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
                    placeholder = { Text("例如：夜班兼职") },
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
            color = Color(0xFFF9F9F9),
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
