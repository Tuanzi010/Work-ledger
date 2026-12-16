package com.workledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.workledger.app.domain.TimeEntryMode
import com.workledger.app.domain.TimedWorkCalculation
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosFillSecondary
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosRedSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel

@Composable
fun EntryModeControl(
    selected: TimeEntryMode,
    onSelect: (TimeEntryMode) -> Unit,
) {
    IosSegmentedControl(
        options = TimeEntryMode.entries.toList(),
        selected = selected,
        label = TimeEntryMode::label,
        onSelect = onSelect,
        optionTag = { mode -> "entry_mode_${mode.name.lowercase()}" },
    )
}

@Composable
fun ClockEntryPanel(
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    breakMinutes: Int,
    roundingMinutes: Int,
    calculation: TimedWorkCalculation?,
    isToday: Boolean,
    showResultCard: Boolean = true,
    onStartChange: (Int) -> Unit,
    onEndChange: (Int) -> Unit,
    onBreakChange: (Int) -> Unit,
    onRoundingChange: (Int) -> Unit,
) {
    var editingField by remember { mutableStateOf<ClockField?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (showResultCard) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isToday) "今天几点到几点" else "这一天的上下班时间",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosSecondaryLabel,
                    )
                }
                if (calculation?.crossesMidnight == true) {
                    Text(
                        text = "跨日",
                        modifier = Modifier
                            .background(IosOrangeSoft, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = IosOrange,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        // 合并起止时间与休息时长为一张柔和圆角大卡（对齐 board.html 记一笔面板 .tb）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(IosFillSecondary),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LedgerTimeField(
                    modifier = Modifier.weight(1f),
                    label = "上班",
                    minuteOfDay = startMinuteOfDay,
                    testTag = "start_time_field",
                    embedded = true,
                    onClick = { editingField = ClockField.START },
                )
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "→",
                        style = MaterialTheme.typography.titleLarge,
                        color = IosTertiaryLabel,
                    )
                }
                LedgerTimeField(
                    modifier = Modifier.weight(1f),
                    label = if (calculation?.crossesMidnight == true) "下班 · 次日" else "下班",
                    minuteOfDay = endMinuteOfDay,
                    testTag = "end_time_field",
                    accent = calculation?.crossesMidnight == true,
                    embedded = true,
                    alignEnd = true,
                    onClick = { editingField = ClockField.END },
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(IosSeparator.copy(alpha = 0.7f)),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "休息时长",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosSecondaryLabel,
                )
                BreakStepper(
                    breakMinutes = breakMinutes,
                    onDecrease = { onBreakChange((breakMinutes - 15).coerceAtLeast(0)) },
                    onIncrease = { onBreakChange((breakMinutes + 15).coerceAtMost(8 * 60)) },
                )
            }
        }

        if (showResultCard) {
            Spacer(Modifier.height(10.dp))
            TimedResultCard(calculation = calculation)
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(0, 30, 60, 90).forEach { minutes ->
                BreakChip(
                    modifier = Modifier.weight(1f),
                    label = if (minutes == 0) "不休" else "${minutes}分",
                    selected = breakMinutes == minutes,
                    onClick = { onBreakChange(minutes) },
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "时间取整",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
            Text(
                text = "按最近刻度",
                style = MaterialTheme.typography.labelSmall,
                color = IosTertiaryLabel,
            )
        }
        Spacer(Modifier.height(7.dp))
        IosSegmentedControl(
            options = WorkLedgerMath.supportedTimeRounding,
            selected = roundingMinutes,
            label = { minutes -> if (minutes == 1) "精确" else "$minutes 分" },
            onSelect = onRoundingChange,
            optionTag = { minutes -> "entry_rounding_$minutes" },
        )
    }

    editingField?.let { field ->
        LedgerTimePickerDialog(
            title = if (field == ClockField.START) "选择上班时间" else "选择下班时间",
            initialMinuteOfDay = if (field == ClockField.START) {
                startMinuteOfDay
            } else {
                endMinuteOfDay
            },
            onDismiss = { editingField = null },
            onConfirm = { selectedMinute ->
                if (field == ClockField.START) {
                    onStartChange(selectedMinute)
                } else {
                    onEndChange(selectedMinute)
                }
                editingField = null
            },
        )
    }
}

@Composable
fun LedgerTimeField(
    modifier: Modifier,
    label: String,
    minuteOfDay: Int,
    testTag: String,
    accent: Boolean = false,
    embedded: Boolean = false,
    alignEnd: Boolean = false,
    onClick: () -> Unit,
) {
    val background = when {
        embedded -> Color.Transparent
        accent -> IosOrangeSoft
        else -> IosFill
    }
    val foreground = if (accent) IosOrange else IosLabel
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .testTag(testTag)
            .clickable(role = Role.Button, onClickLabel = "修改$label", onClick = onClick)
            .padding(
                horizontal = if (embedded) 4.dp else 13.dp,
                vertical = if (embedded) 4.dp else 11.dp,
            ),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = WorkLedgerMath.formatMinuteOfDay(minuteOfDay),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = if (embedded) 30.sp else 27.sp,
                lineHeight = if (embedded) 34.sp else 31.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = foreground,
            maxLines = 1,
        )
    }
}

@Composable
private fun TimedResultCard(calculation: TimedWorkCalculation?) {
    val background = if (calculation == null) IosRedSoft else IosGreenSoft
    val accent = if (calculation == null) IosRed else IosGreen

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(15.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (calculation == null) {
            Column {
                Text(
                    text = "还不能计算工时",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                )
                Text(
                    text = "上下班时间不能相同，休息时长要小于在班时长",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
            }
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "自动计算",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = WorkLedgerMath.formatHours(calculation.roundedMinutes),
                        modifier = Modifier.testTag("timed_total"),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            lineHeight = 31.sp,
                        ),
                        color = accent,
                        maxLines = 1,
                    )
                    Text(
                        text = "小时",
                        modifier = Modifier.padding(start = 4.dp, bottom = 3.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
                Text(
                    text = "在班 ${
                        WorkLedgerMath.formatHoursWithUnit(calculation.spanMinutes)
                    } · 休息 ${
                        WorkLedgerMath.formatHoursWithUnit(calculation.breakMinutes)
                    }",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
            }
            val difference = calculation.roundingDifferenceMinutes
            if (difference != 0) {
                Text(
                    text = if (difference > 0) "+${difference}分" else "${difference}分",
                    modifier = Modifier
                        .background(ElevatedBackground.copy(alpha = 0.7f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
            }
        }
    }
}

@Composable
private fun BreakStepper(
    breakMinutes: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedBackground,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            CompactStepperButton(
                label = "−",
                description = "减少休息",
                enabled = breakMinutes > 0,
                testTag = "timed_break_decrease",
                onClick = onDecrease,
            )
            Text(
                text = if (breakMinutes == 0) {
                    "不休"
                } else {
                    "${breakMinutes}分"
                },
                modifier = Modifier.widthIn(min = 42.dp),
                style = MaterialTheme.typography.titleMedium,
                color = IosLabel,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            CompactStepperButton(
                label = "+",
                description = "增加休息",
                enabled = breakMinutes < 8 * 60,
                testTag = "timed_break_increase",
                onClick = onIncrease,
            )
        }
    }
}

@Composable
private fun CompactStepperButton(
    label: String,
    description: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .testTag(testTag)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) IosLabel else IosTertiaryLabel,
        )
    }
}

@Composable
private fun BreakChip(
    modifier: Modifier,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) IosBlue else IosFill)
            .clickable(role = Role.RadioButton, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Color.White else IosSecondaryLabel,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
fun LedgerTimePickerDialog(
    title: String,
    initialMinuteOfDay: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var hourText by remember {
        mutableStateOf((initialMinuteOfDay / 60).toString().padStart(2, '0'))
    }
    var minuteText by remember {
        mutableStateOf((initialMinuteOfDay % 60).toString().padStart(2, '0'))
    }
    val hour = hourText.toIntOrNull()
    val minute = minuteText.toIntOrNull()
    val valid = hour != null && hour in 0..23 && minute != null && minute in 0..59

    fun adjustBy(deltaMinutes: Int) {
        val currentHour = hour ?: return
        val currentMinute = minute ?: return
        if (currentHour !in 0..23 || currentMinute !in 0..59) return
        val adjusted = (
            currentHour * 60 +
                currentMinute +
                deltaMinutes +
                WorkLedgerMath.MINUTES_PER_DAY
            ) % WorkLedgerMath.MINUTES_PER_DAY
        hourText = (adjusted / 60).toString().padStart(2, '0')
        minuteText = (adjusted % 60).toString().padStart(2, '0')
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("time_picker_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = ElevatedBackground,
            tonalElevation = 8.dp,
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineMedium,
                        color = IosLabel,
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("time_picker_cancel"),
                    ) {
                        Text(
                            text = "取消",
                            style = MaterialTheme.typography.labelLarge,
                            color = IosBlue,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TimeNumberField(
                        value = hourText,
                        label = "时",
                        testTag = "time_hour_input",
                        onValueChange = { value ->
                            hourText = value.filter(Char::isDigit).take(2)
                        },
                    )
                    Text(
                        text = ":",
                        modifier = Modifier.padding(horizontal = 12.dp),
                        style = MaterialTheme.typography.headlineLarge,
                        color = IosSecondaryLabel,
                    )
                    TimeNumberField(
                        value = minuteText,
                        label = "分",
                        testTag = "time_minute_input",
                        onValueChange = { value ->
                            minuteText = value.filter(Char::isDigit).take(2)
                        },
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TimeAdjustButton(
                        label = "− 15 分钟",
                        enabled = valid,
                        onClick = { adjustBy(-15) },
                    )
                    Spacer(Modifier.width(8.dp))
                    TimeAdjustButton(
                        label = "+ 15 分钟",
                        enabled = valid,
                        onClick = { adjustBy(15) },
                    )
                }
                if (!valid) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "小时填 0–23，分钟填 0–59",
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.labelSmall,
                        color = IosRed,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(14.dp))
                IosPrimaryButton(
                    label = "确定时间",
                    onClick = {
                        if (valid) {
                            onConfirm((hour ?: 0) * 60 + (minute ?: 0))
                        }
                    },
                    enabled = valid,
                    modifier = Modifier.testTag("time_picker_confirm"),
                )
            }
        }
    }
}

@Composable
private fun TimeNumberField(
    value: String,
    label: String,
    testTag: String,
    onValueChange: (String) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .width(112.dp)
                .height(74.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(IosFill)
                .testTag(testTag)
                .padding(horizontal = 8.dp, vertical = 9.dp),
            textStyle = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 38.sp,
                lineHeight = 42.sp,
                textAlign = TextAlign.Center,
                color = IosBlue,
                fontFeatureSettings = "tnum",
            ),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
        )
    }
}

@Composable
private fun TimeAdjustButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(10.dp),
        color = IosBlueSoft,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) IosBlue else IosTertiaryLabel,
        )
    }
}

private enum class ClockField {
    START,
    END,
}
