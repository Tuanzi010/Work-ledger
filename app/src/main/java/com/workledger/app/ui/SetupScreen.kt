package com.workledger.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.workledger.app.R
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.OvertimeMode
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.LocalReduceMotion
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerMotion
import com.workledger.app.ui.theme.WorkLedgerTokens
import com.workledger.app.ui.theme.motionTween
import java.time.DayOfWeek

@Composable
fun SetupScreen(
    dynamicColorEnabled: Boolean,
    onDynamicColorEnabledChange: (Boolean) -> Unit,
    onComplete: (
        Int,
        Set<DayOfWeek>,
        ShiftType,
        DayEditorPresentation,
        IncomeMode,
        Int,
        Int,
        Int,
        Int,
        DayOfWeek,
        Boolean,
        OvertimeMode,
    ) -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    var standardMinutes by rememberSaveable { mutableIntStateOf(8 * 60) }
    var workdayValues by rememberSaveable { mutableStateOf("1,2,3,4,5") }
    var shiftName by rememberSaveable { mutableStateOf(ShiftType.DAY.name) }
    var presentationName by rememberSaveable {
        mutableStateOf(DayEditorPresentation.HALF.name)
    }
    var incomeModeName by rememberSaveable { mutableStateOf(IncomeMode.HOURLY.name) }
    var hourlyRateText by rememberSaveable { mutableStateOf("") }
    var dailySalaryText by rememberSaveable { mutableStateOf("") }
    var monthlySalaryText by rememberSaveable { mutableStateOf("") }
    var weeklySalaryText by rememberSaveable { mutableStateOf("") }
    var weekStartsOnName by rememberSaveable {
        mutableStateOf(DayOfWeek.MONDAY.name)
    }
    var overtimeModeName by rememberSaveable {
        mutableStateOf(OvertimeMode.FOLLOW_STANDARD.name)
    }
    val selectedWorkdays = workdayValues
        .split(',')
        .mapNotNull(String::toIntOrNull)
        .mapNotNull { value -> DayOfWeek.entries.firstOrNull { it.value == value } }
        .toSet()
    val selectedShift = ShiftType.entries.firstOrNull { it.name == shiftName } ?: ShiftType.DAY
    val selectedPresentation = DayEditorPresentation.entries
        .firstOrNull { it.name == presentationName }
        ?: DayEditorPresentation.HALF
    val selectedIncomeMode = IncomeMode.entries
        .firstOrNull { it.name == incomeModeName }
        ?: IncomeMode.HOURLY
    val selectedWeekStartsOn = DayOfWeek.entries
        .firstOrNull { it.name == weekStartsOnName }
        ?: DayOfWeek.MONDAY
    val selectedOvertimeMode = OvertimeMode.fromStored(overtimeModeName)
    val parsedHourlyRateCents = WorkLedgerMath.parseMoneyToCents(
        hourlyRateText,
        WorkLedgerMath.MAX_HOURLY_RATE_CENTS,
    )
    val parsedMonthlySalaryCents = WorkLedgerMath.parseMoneyToCents(
        monthlySalaryText,
        WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val parsedDailySalaryCents = WorkLedgerMath.parseMoneyToCents(
        dailySalaryText,
        WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val parsedWeeklySalaryCents = WorkLedgerMath.parseMoneyToCents(
        weeklySalaryText,
        WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val incomeAmountValid = when (selectedIncomeMode) {
        IncomeMode.HOURLY ->
            hourlyRateText.isBlank() || parsedHourlyRateCents != null
        IncomeMode.DAILY ->
            dailySalaryText.isBlank() || parsedDailySalaryCents != null
        IncomeMode.MONTHLY ->
            monthlySalaryText.isBlank() || parsedMonthlySalaryCents != null
        IncomeMode.WEEKLY ->
            weeklySalaryText.isBlank() || parsedWeeklySalaryCents != null
    }

    BackHandler(enabled = step > 0) {
        step = (step - 1).coerceAtLeast(0)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SystemBackground),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = WorkLedgerTokens.PageHorizontal),
        ) {
            Spacer(Modifier.height(8.dp))
            SetupNavigation(step)
            Spacer(Modifier.height(24.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val slideEnterSpec = motionTween<IntOffset>(
                        WorkLedgerMotion.StandardMillis,
                        reduceMotion,
                    )
                    val slideExitSpec = motionTween<IntOffset>(
                        WorkLedgerMotion.FastMillis,
                        reduceMotion,
                    )
                    val fadeEnterSpec = motionTween<Float>(
                        WorkLedgerMotion.FastMillis,
                        reduceMotion,
                    )
                    val fadeExitSpec = motionTween<Float>(
                        WorkLedgerMotion.InstantMillis,
                        reduceMotion,
                    )
                    if (targetState > initialState) {
                        (
                            slideInHorizontally(slideEnterSpec) { it / 4 } +
                                fadeIn(fadeEnterSpec)
                            )
                            .togetherWith(
                                slideOutHorizontally(slideExitSpec) { -it / 5 } +
                                    fadeOut(fadeExitSpec),
                            )
                    } else {
                        (
                            slideInHorizontally(slideEnterSpec) { -it / 4 } +
                                fadeIn(fadeEnterSpec)
                            )
                            .togetherWith(
                                slideOutHorizontally(slideExitSpec) { it / 5 } +
                                    fadeOut(fadeExitSpec),
                            )
                    }
                },
                label = "setup-step",
            ) { currentStep ->
                when (currentStep) {
                    0 -> FirstSetupStep(
                        standardMinutes = standardMinutes,
                        onStandardMinutesChange = { standardMinutes = it },
                        selectedPresentation = selectedPresentation,
                        onPresentationChange = { presentationName = it.name },
                        dynamicColorEnabled = dynamicColorEnabled,
                        onDynamicColorEnabledChange = onDynamicColorEnabledChange,
                        onNext = { step = 1 },
                    )

                    1 -> SecondSetupStep(
                        selectedWorkdays = selectedWorkdays,
                        selectedShift = selectedShift,
                        onToggleWorkday = { day ->
                            val next = selectedWorkdays.toMutableSet().apply {
                                if (!add(day)) remove(day)
                            }
                            workdayValues = next
                                .map(DayOfWeek::getValue)
                                .sorted()
                                .joinToString(",")
                        },
                        onShiftChange = { shiftName = it.name },
                        onBack = { step = 0 },
                        onNext = { step = 2 },
                    )

                    2 -> ThirdSetupStep(
                        selectedIncomeMode = selectedIncomeMode,
                        hourlyRateText = hourlyRateText,
                        dailySalaryText = dailySalaryText,
                        monthlySalaryText = monthlySalaryText,
                        weeklySalaryText = weeklySalaryText,
                        weekStartsOn = selectedWeekStartsOn,
                        hourlyRateValid =
                            hourlyRateText.isBlank() || parsedHourlyRateCents != null,
                        dailySalaryValid =
                            dailySalaryText.isBlank() || parsedDailySalaryCents != null,
                        monthlySalaryValid =
                            monthlySalaryText.isBlank() || parsedMonthlySalaryCents != null,
                        weeklySalaryValid =
                            weeklySalaryText.isBlank() || parsedWeeklySalaryCents != null,
                        amountValid = incomeAmountValid,
                        onIncomeModeChange = { incomeModeName = it.name },
                        onHourlyRateChange = { hourlyRateText = it.take(9) },
                        onDailySalaryChange = { dailySalaryText = it.take(12) },
                        onMonthlySalaryChange = { monthlySalaryText = it.take(12) },
                        onWeeklySalaryChange = { weeklySalaryText = it.take(12) },
                        onWeekStartsOnChange = { weekStartsOnName = it.name },
                        onBack = { step = 1 },
                        onNext = { step = 3 },
                    )

                    else -> FourthSetupStep(
                        standardMinutes = standardMinutes,
                        selectedOvertimeMode = selectedOvertimeMode,
                        onOvertimeModeChange = { overtimeModeName = it.name },
                        onBack = { step = 2 },
                        onSkip = {
                            onComplete(
                                standardMinutes,
                                selectedWorkdays,
                                selectedShift,
                                selectedPresentation,
                                selectedIncomeMode,
                                0,
                                0,
                                0,
                                0,
                                selectedWeekStartsOn,
                                dynamicColorEnabled,
                                selectedOvertimeMode,
                            )
                        },
                        onComplete = {
                            onComplete(
                                standardMinutes,
                                selectedWorkdays,
                                selectedShift,
                                selectedPresentation,
                                selectedIncomeMode,
                                parsedHourlyRateCents ?: 0,
                                parsedDailySalaryCents ?: 0,
                                parsedMonthlySalaryCents ?: 0,
                                parsedWeeklySalaryCents ?: 0,
                                selectedWeekStartsOn,
                                dynamicColorEnabled,
                                selectedOvertimeMode,
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SetupNavigation(step: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.app_icon_art),
            contentDescription = null,
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .testTag("setup_app_icon"),
            contentScale = ContentScale.Crop,
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = "记一笔",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = IosLabel,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(4) { index ->
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(4.dp)
                        .background(
                            if (index <= step) IosBlue else IosFill,
                            CircleShape,
                        ),
                )
            }
        }
    }
}

@Composable
private fun FirstSetupStep(
    standardMinutes: Int,
    onStandardMinutesChange: (Int) -> Unit,
    selectedPresentation: DayEditorPresentation,
    onPresentationChange: (DayEditorPresentation) -> Unit,
    dynamicColorEnabled: Boolean,
    onDynamicColorEnabledChange: (Boolean) -> Unit,
    onNext: () -> Unit,
) {
    Column {
        SetupEyebrow("开始使用")
        Spacer(Modifier.height(8.dp))
        Text(
            text = "第一笔，\n从今天开始",
            style = MaterialTheme.typography.displaySmall,
            color = IosLabel,
        )
        Spacer(Modifier.height(12.dp))
        Text(
                text = "不是计时器，下班后用十几秒记下今天做了多久",
            style = MaterialTheme.typography.bodyLarge,
            color = IosSecondaryLabel,
        )

        Spacer(Modifier.height(26.dp))
        IosSectionHeader(text = "先定一个标准")
        IosGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "每天标准工时",
                        style = MaterialTheme.typography.bodyLarge,
                        color = IosLabel,
                    )
                    Spacer(Modifier.height(2.dp))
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
                    onDecrease = {
                        onStandardMinutesChange((standardMinutes - 30).coerceAtLeast(4 * 60))
                    },
                    onIncrease = {
                        onStandardMinutesChange((standardMinutes + 30).coerceAtMost(12 * 60))
                    },
                )
            }
            IosDivider(startPadding = 16.dp)
            Text(
                text = "之后可以在设置里随时修改，已有记录会按新标准重新汇总",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
        }

        Spacer(Modifier.height(24.dp))
        IosSectionHeader(
            text = "记一笔的面板",
            trailing = "默认${selectedPresentation.label}",
        )
        IosGroup {
            Column(modifier = Modifier.padding(WorkLedgerTokens.CardPadding)) {
                EditorPresentationPicker(
                    selected = selectedPresentation,
                    onSelect = onPresentationChange,
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    text = "第一次记一笔会按这个高度打开；以后可在“我的 → 工时与班次”修改",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        IosSectionHeader(text = "外观")
        IosGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.Switch,
                        onClick = {
                            onDynamicColorEnabledChange(!dynamicColorEnabled)
                        },
                    )
                    .testTag("setup_dynamic_color")
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "莫奈动态取色",
                        style = MaterialTheme.typography.bodyLarge,
                        color = IosLabel,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "跟随系统壁纸取色，Android 12 及以上可用",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(12.dp))
                LedgerSwitch(
                    checked = dynamicColorEnabled,
                    onCheckedChange = null,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        IosPrimaryButton(
            label = "下一步",
            onClick = onNext,
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "记录只保存在这台手机，不需要账号",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = IosTertiaryLabel,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SecondSetupStep(
    selectedWorkdays: Set<DayOfWeek>,
    selectedShift: ShiftType,
    onToggleWorkday: (DayOfWeek) -> Unit,
    onShiftChange: (ShiftType) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val weekdays = listOf(
        DayOfWeek.MONDAY to "一",
        DayOfWeek.TUESDAY to "二",
        DayOfWeek.WEDNESDAY to "三",
        DayOfWeek.THURSDAY to "四",
        DayOfWeek.FRIDAY to "五",
        DayOfWeek.SATURDAY to "六",
        DayOfWeek.SUNDAY to "日",
    )

    Column {
        SetupEyebrow("工作日与班次")
        Spacer(Modifier.height(8.dp))
        Text(
            text = "把工作日，\n设成你的节奏",
            style = MaterialTheme.typography.displaySmall,
            color = IosLabel,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "非工作日会在月历里轻轻提示，不会限制你记账",
            style = MaterialTheme.typography.bodyLarge,
            color = IosSecondaryLabel,
        )

        Spacer(Modifier.height(26.dp))
        IosSectionHeader(text = "每周工作日")
        IosGroup {
            Column(modifier = Modifier.padding(WorkLedgerTokens.CardPadding)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    weekdays.forEach { (day, label) ->
                        val selected = day in selectedWorkdays
                        IosChoiceChip(
                            label = label,
                            selected = selected,
                            onClick = { onToggleWorkday(day) },
                            modifier = Modifier
                                .weight(1f)
                                .height(WorkLedgerTokens.TouchTarget),
                            role = Role.Checkbox,
                            onClickLabel = "星期$label",
                            selectedColor = IosBlue,
                            selectedContentColor = ElevatedBackground,
                            unselectedColor = IosFill,
                            unselectedContentColor = IosSecondaryLabel,
                            shape = RoundedCornerShape(WorkLedgerTokens.InnerRadius),
                            minHeight = 0.dp,
                            horizontalPadding = 0.dp,
                            verticalPadding = 0.dp,
                            textStyle = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "至少选择一天；周末也可以设为工作日",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "常用班次")
        IosGroup {
            Column(modifier = Modifier.padding(WorkLedgerTokens.CardPadding)) {
                IosSegmentedControl(
                    options = ShiftType.entries.toList(),
                    selected = selectedShift,
                    label = ShiftType::label,
                    onSelect = onShiftChange,
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    text = "新建记录会默认选中这个班次，单条记录仍可修改",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        IosPrimaryButton(
            label = "下一步",
            onClick = onNext,
            enabled = selectedWorkdays.isNotEmpty(),
        )
        Spacer(Modifier.height(2.dp))
        TextButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(
                text = "返回上一步",
                style = MaterialTheme.typography.labelMedium,
                color = IosBlue,
            )
        }
    }
}

@Composable
private fun ThirdSetupStep(
    selectedIncomeMode: IncomeMode,
    hourlyRateText: String,
    dailySalaryText: String,
    monthlySalaryText: String,
    weeklySalaryText: String,
    weekStartsOn: DayOfWeek,
    hourlyRateValid: Boolean,
    dailySalaryValid: Boolean,
    monthlySalaryValid: Boolean,
    weeklySalaryValid: Boolean,
    amountValid: Boolean,
    onIncomeModeChange: (IncomeMode) -> Unit,
    onHourlyRateChange: (String) -> Unit,
    onDailySalaryChange: (String) -> Unit,
    onMonthlySalaryChange: (String) -> Unit,
    onWeeklySalaryChange: (String) -> Unit,
    onWeekStartsOnChange: (DayOfWeek) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    Column(modifier = Modifier.testTag("setup_income_step")) {
        SetupEyebrow("收入设置（可选）")
        Spacer(Modifier.height(8.dp))
        Text(
            text = "把工资，\n也算得明白",
            style = MaterialTheme.typography.displaySmall,
            color = IosLabel,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "可设时薪、日薪、月薪或周薪，也可以稍后补充",
            style = MaterialTheme.typography.bodyLarge,
            color = IosSecondaryLabel,
        )

        Spacer(Modifier.height(26.dp))
        IosSectionHeader(text = "收入方式", trailing = "之后可修改")
        IosGroup {
            Column(modifier = Modifier.padding(WorkLedgerTokens.CardPadding)) {
                IosSegmentedControl(
                    options = IncomeMode.entries.toList(),
                    selected = selectedIncomeMode,
                    label = IncomeMode::label,
                    onSelect = onIncomeModeChange,
                    optionTag = { mode -> "setup_income_mode_${mode.name}" },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = when (selectedIncomeMode) {
                        IncomeMode.HOURLY -> "按时薪估算每笔工时收入"
                        IncomeMode.DAILY -> "按每天固定日薪估算，不随月天数变化"
                        IncomeMode.MONTHLY -> "按月薪折算计划工作日收入"
                        IncomeMode.WEEKLY -> "按每 7 天结算，周薪独立保存"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
            IosDivider(startPadding = 16.dp)
            Column(modifier = Modifier.padding(WorkLedgerTokens.CardPadding)) {
                when (selectedIncomeMode) {
                    IncomeMode.HOURLY -> LedgerTextField(
                        value = hourlyRateText,
                        onValueChange = onHourlyRateChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_hourly_rate"),
                        label = "每小时收入",
                        placeholder = "30",
                        prefixText = "¥",
                        suffixText = "/ 小时",
                        supportingText = if (!hourlyRateValid) {
                            "请输入有效金额"
                        } else {
                            "留空表示暂不开启收入估算"
                        },
                        isError = !hourlyRateValid,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                    )

                    IncomeMode.DAILY -> LedgerTextField(
                        value = dailySalaryText,
                        onValueChange = onDailySalaryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_daily_salary"),
                        label = "税前日薪",
                        placeholder = "300",
                        prefixText = "¥",
                        suffixText = "/ 天",
                        supportingText = if (!dailySalaryValid) {
                            "请输入有效金额"
                        } else {
                            "上满一天即为一天日薪"
                        },
                        isError = !dailySalaryValid,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                    )

                    IncomeMode.MONTHLY -> LedgerTextField(
                        value = monthlySalaryText,
                        onValueChange = onMonthlySalaryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_monthly_salary"),
                        label = "税前月薪",
                        placeholder = "8000",
                        prefixText = "¥",
                        suffixText = "/ 月",
                        supportingText = if (!monthlySalaryValid) {
                            "请输入有效金额"
                        } else {
                            "留空表示稍后再设置"
                        },
                        isError = !monthlySalaryValid,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                    )

                    IncomeMode.WEEKLY -> Column {
                        LedgerTextField(
                            value = weeklySalaryText,
                            onValueChange = onWeeklySalaryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_weekly_salary"),
                            label = "税前周薪",
                            placeholder = "2000",
                            prefixText = "¥",
                            suffixText = "/ 周",
                            supportingText = if (!weeklySalaryValid) {
                                "请输入有效金额"
                            } else {
                                "每 7 天结算一次"
                            },
                            isError = !weeklySalaryValid,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                            ),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "每周起始日",
                            style = MaterialTheme.typography.labelMedium,
                            color = IosSecondaryLabel,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            setupWeekdayOptions.forEach { (day, label) ->
                                IosChoiceChip(
                                    label = label,
                                    selected = day == weekStartsOn,
                                    onClick = { onWeekStartsOnChange(day) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    testTag = "setup_week_start_${day.value}",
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
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        IosGroup {
            Text(
                text = "仅保存在本机，不上传、不联网",
                modifier = Modifier.padding(
                    horizontal = WorkLedgerTokens.CardPadding,
                    vertical = 14.dp,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
        }

        Spacer(Modifier.height(24.dp))
        IosPrimaryButton(
            label = "下一步",
            onClick = onNext,
            modifier = Modifier.testTag("setup_income_continue"),
            enabled = amountValid,
        )
        TextButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("setup_income_back"),
        ) {
            Text(
                text = "返回上一步",
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
        }
    }
}

/**
 * 引导第 4 步：选加班口径。
 *
 * v1.2.6 只保存选择，阈值档与手动档不参与金额计算，
 * 因此这里不出现任何金额或阈值输入，避免用户以为已经生效。
 */
@Composable
private fun FourthSetupStep(
    standardMinutes: Int,
    selectedOvertimeMode: OvertimeMode,
    onOvertimeModeChange: (OvertimeMode) -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onComplete: () -> Unit,
) {
    Column(modifier = Modifier.testTag("setup_overtime_step")) {
        SetupEyebrow("加班口径（可选）")
        Spacer(Modifier.height(8.dp))
        Text(
            text = "加班怎么算，\n你说了算",
            style = MaterialTheme.typography.displaySmall,
            color = IosLabel,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "选一种口径，之后随时能改",
            style = MaterialTheme.typography.bodyLarge,
            color = IosSecondaryLabel,
        )

        Spacer(Modifier.height(26.dp))
        IosSectionHeader(text = "加班口径")
        IosGroup {
            OvertimeMode.entries.forEachIndexed { index, mode ->
                if (index != 0) IosDivider(startPadding = 16.dp)
                OvertimeModeOptionRow(
                    mode = mode,
                    standardMinutes = standardMinutes,
                    selected = mode == selectedOvertimeMode,
                    onSelect = { onOvertimeModeChange(mode) },
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        IosGroup {
            Text(
                text = "标准工时沿用第 1 步的 ${
                    WorkLedgerMath.formatHoursWithUnit(standardMinutes)
                }；想改去「我的 → 加班」",
                modifier = Modifier
                    .testTag("setup_overtime_hint")
                    .padding(
                        horizontal = WorkLedgerTokens.CardPadding,
                        vertical = 14.dp,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
        }

        Spacer(Modifier.height(20.dp))
        IosGroup {
            Text(
                text = "仅保存在本机，不上传、不联网",
                modifier = Modifier.padding(
                    horizontal = WorkLedgerTokens.CardPadding,
                    vertical = 14.dp,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
        }

        Spacer(Modifier.height(24.dp))
        IosPrimaryButton(
            label = "开始记账",
            onClick = onComplete,
            modifier = Modifier.testTag("setup_overtime_continue"),
        )
        TextButton(
            onClick = onSkip,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("setup_overtime_skip"),
        ) {
            Text(
                text = "跳过，之后再设",
                style = MaterialTheme.typography.labelMedium,
                color = IosBlue,
            )
        }
        TextButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("setup_overtime_back"),
        ) {
            Text(
                text = "返回上一步",
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
        }
    }
}

@Composable
private fun OvertimeModeOptionRow(
    mode: OvertimeMode,
    standardMinutes: Int,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val example = when (mode) {
        OvertimeMode.FOLLOW_STANDARD ->
            "例：标准 ${WorkLedgerMath.formatHoursWithUnit(standardMinutes)}，" +
                "今天做 10h → 加班 2h"

        OvertimeMode.CYCLE_THRESHOLD ->
            "例：阈值 176h，本月做了 182h → 加班 6h"

        OvertimeMode.MANUAL -> "适合按次申报加班的人"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("setup_overtime_mode_${mode.name}")
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(22.dp)
                .border(
                    width = if (selected) 7.dp else 1.5.dp,
                    color = if (selected) IosBlue else IosSeparator,
                    shape = CircleShape,
                ),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mode.label,
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = when (mode) {
                    OvertimeMode.FOLLOW_STANDARD -> "每天超过标准工时的部分算加班"
                    OvertimeMode.CYCLE_THRESHOLD -> "整个工资周期累计超过阈值才算加班"
                    OvertimeMode.MANUAL -> "不自动推算，只认每次手填的加班"
                },
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = example,
                style = MaterialTheme.typography.bodySmall,
                color = IosTertiaryLabel,
            )
            if (mode != OvertimeMode.FOLLOW_STANDARD) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "当前版本只保存选择，金额仍按「跟随工时」汇总",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosOrange,
                )
            }
        }
    }
}

@Composable
private fun SetupEyebrow(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = IosBlue,
    )
}

private val setupWeekdayOptions = listOf(
    DayOfWeek.MONDAY to "一",
    DayOfWeek.TUESDAY to "二",
    DayOfWeek.WEDNESDAY to "三",
    DayOfWeek.THURSDAY to "四",
    DayOfWeek.FRIDAY to "五",
    DayOfWeek.SATURDAY to "六",
    DayOfWeek.SUNDAY to "日",
)
