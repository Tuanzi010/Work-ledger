package com.workledger.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.LocalReduceMotion
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerMotion
import com.workledger.app.ui.theme.WorkLedgerTokens
import com.workledger.app.ui.theme.motionTween
import java.time.DayOfWeek

@Composable
fun SetupScreen(
    onComplete: (Int, Set<DayOfWeek>, ShiftType, DayEditorPresentation) -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    var standardMinutes by rememberSaveable { mutableIntStateOf(8 * 60) }
    var workdayValues by rememberSaveable { mutableStateOf("1,2,3,4,5") }
    var shiftName by rememberSaveable { mutableStateOf(ShiftType.DAY.name) }
    var presentationName by rememberSaveable {
        mutableStateOf(DayEditorPresentation.HALF.name)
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

    BackHandler(enabled = step > 0) {
        step = 0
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
                if (currentStep == 0) {
                    FirstSetupStep(
                        standardMinutes = standardMinutes,
                        onStandardMinutesChange = { standardMinutes = it },
                        selectedPresentation = selectedPresentation,
                        onPresentationChange = { presentationName = it.name },
                        onNext = { step = 1 },
                    )
                } else {
                    SecondSetupStep(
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
                        onComplete = {
                            onComplete(
                                standardMinutes,
                                selectedWorkdays,
                                selectedShift,
                                selectedPresentation,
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
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(IosBlue),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "工",
                style = MaterialTheme.typography.labelLarge,
                color = ElevatedBackground,
            )
        }
        Spacer(Modifier.width(9.dp))
        Text(
            text = "记一笔",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = IosLabel,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(2) { index ->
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
    onComplete: () -> Unit,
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
            label = "开始记账",
            onClick = onComplete,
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
private fun SetupEyebrow(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = IosBlue,
    )
}
