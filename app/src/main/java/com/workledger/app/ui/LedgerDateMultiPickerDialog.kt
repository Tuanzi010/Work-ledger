package com.workledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.workledger.app.domain.PayCycle
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosSecondaryLabel
import java.time.LocalDate
import java.time.YearMonth

/**
 * 指定日期补贴的多选月历。
 *
 * 只渲染 [cycle] 覆盖的日期：周期外的格子留空不可点，2 月不会出现 30、31 号，
 * 从输入层就杜绝了「选了一个不存在的日期」。跨月周期（如 26–25）按月分组渲染。
 */
@Composable
internal fun LedgerDateMultiPickerDialog(
    cycle: PayCycle,
    initialDates: Set<LocalDate>,
    repeatMonthly: Boolean,
    today: LocalDate,
    dailyAmountCents: Long,
    onDismiss: () -> Unit,
    onConfirm: (Set<LocalDate>) -> Unit,
) {
    var selected by remember(initialDates) {
        mutableStateOf(initialDates.filter { cycle.contains(it) }.toSet())
    }
    val months = remember(cycle) {
        buildList {
            var month = YearMonth.from(cycle.start)
            val last = YearMonth.from(cycle.end)
            while (!month.isAfter(last)) {
                add(month)
                month = month.plusMonths(1)
            }
        }
    }
    val arrivedDays = selected.count { !it.isAfter(today) }
    val pendingDays = selected.count { it.isAfter(today) }
    val arrivedAmount = dailyAmountCents.coerceAtLeast(0L) * arrivedDays
    val pendingAmount = dailyAmountCents.coerceAtLeast(0L) * pendingDays

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("date_multi_picker"),
            shape = RoundedCornerShape(24.dp),
            color = ElevatedBackground,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "选择日期",
                            style = MaterialTheme.typography.headlineMedium,
                            color = IosLabel,
                        )
                        Text(
                            text = "已选 $arrivedDays 天 · ${cycle.label}",
                            modifier = Modifier.testTag("date_multi_count"),
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    TextButton(
                        onClick = { selected = emptySet() },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("date_multi_clear"),
                    ) {
                        Text("清空", color = IosBlue)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    months.forEachIndexed { index, month ->
                        if (index > 0) Spacer(Modifier.height(10.dp))
                        MonthGrid(
                            month = month,
                            cycle = cycle,
                            today = today,
                            selected = selected,
                            onToggle = { date ->
                                selected = if (date in selected) {
                                    selected - date
                                } else {
                                    selected + date
                                }
                            },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = when {
                        repeatMonthly && selected.isNotEmpty() -> {
                            val days = selected.map { it.dayOfMonth }.distinct().sorted()
                            "每月 ${days.joinToString("/")} 号生效"
                        }
                        repeatMonthly -> "打开每月重复后按「几号」每月生效"
                        else -> "只在当前工资周期生效"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!repeatMonthly) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "已过 $arrivedDays 天 → 立即计入 ${
                            WorkLedgerMath.formatMoney(arrivedAmount)
                        }",
                        modifier = Modifier.testTag("date_multi_arrived"),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (pendingDays > 0) {
                        Text(
                            text = "未来 $pendingDays 天 → 待到账 ${
                                WorkLedgerMath.formatMoney(pendingAmount)
                            }",
                            modifier = Modifier.testTag("date_multi_pending"),
                            style = MaterialTheme.typography.bodySmall,
                            color = IosOrange,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                IosPrimaryButton(
                    label = "确定选择",
                    enabled = selected.isNotEmpty(),
                    modifier = Modifier.testTag("date_multi_confirm"),
                    onClick = { onConfirm(selected) },
                )
            }
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    cycle: PayCycle,
    today: LocalDate,
    selected: Set<LocalDate>,
    onToggle: (LocalDate) -> Unit,
) {
    val leadingBlanks = month.atDay(1).dayOfWeek.value - 1
    val totalCells = ((leadingBlanks + month.lengthOfMonth() + 6) / 7) * 7
    val weekdays = listOf("一", "二", "三", "四", "五", "六", "日")
    Text(
        text = "${month.year}年 ${month.monthValue}月",
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.titleMedium,
        color = IosLabel,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth()) {
        weekdays.forEach { label ->
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                textAlign = TextAlign.Center,
            )
        }
    }
    Spacer(Modifier.height(4.dp))
    repeat(totalCells / 7) { week ->
        Row(modifier = Modifier.fillMaxWidth()) {
            repeat(7) { weekday ->
                val cellIndex = week * 7 + weekday
                val dayNumber = cellIndex - leadingBlanks + 1
                val date = dayNumber
                    .takeIf { it in 1..month.lengthOfMonth() }
                    ?.let(month::atDay)
                if (date != null && cycle.contains(date)) {
                    val isSelected = date in selected
                    val isToday = date == today
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected -> IosBlue
                                    isToday -> IosBlueSoft
                                    else -> Color.Transparent
                                },
                            )
                            .testTag("date_multi_cell_$date")
                            .semantics {
                                contentDescription = "${date.monthValue}月${date.dayOfMonth}日"
                            }
                            .clickable(role = Role.Checkbox) { onToggle(date) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = dayNumber.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                isSelected -> Color.White
                                isToday -> IosBlue
                                else -> IosLabel
                            },
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f).height(44.dp))
                }
            }
        }
    }
}
