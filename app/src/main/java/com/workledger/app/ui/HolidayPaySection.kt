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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.HolidayCatalog
import com.workledger.app.domain.HolidayPaySettings
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.WorkLedgerTokens
import java.time.LocalDate
import java.time.YearMonth

private data class HolidayPayGroup(
    val holiday: ChinaHoliday,
    val dates: List<LocalDate>,
)

/**
 * Income settings section for user-selected statutory holiday dates.
 *
 * The text field is owned by the parent so an invalid multiplier can block the
 * whole income form from being saved instead of silently keeping an old value.
 */
@Composable
internal fun HolidayPaySection(
    settings: HolidayPaySettings,
    multiplierText: String,
    onMultiplierTextChange: (String) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onDatesChange: (Set<LocalDate>) -> Unit,
    catalog: HolidayCatalog = HolidayCatalog.builtin,
    overrides: Map<LocalDate, CalendarOverride> = emptyMap(),
    currentYear: Int = LocalDate.now().year,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val selectedCount = settings.dates.count { it.year == currentYear }
    val outOfYearCount = settings.dates.count { it.year != currentYear }
    val excludedCount = settings.dates.count { date ->
        date.year == currentYear &&
        overrides[date]?.type?.forcesWorkday == true
    }

    IosSectionHeader(
        text = "法定节假日工资",
        trailing = if (settings.enabled) "$selectedCount 天" else "未启用",
    )
    IosGroup {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = WorkLedgerTokens.TouchTarget)
                .testTag("holiday_pay_enabled_row")
                .clickable { onEnabledChange(!settings.enabled) }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "启用节假日工资",
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosLabel,
                )
                Text(
                    text = "仅对已选日期生效，倍率由你决定",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            LedgerSwitch(
                checked = settings.enabled,
                onCheckedChange = onEnabledChange,
                modifier = Modifier.testTag("holiday_pay_enabled"),
            )
        }

        if (settings.enabled) {
            IosDivider(startPadding = 16.dp)
            LedgerTextField(
                value = multiplierText,
                onValueChange = onMultiplierTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("holiday_pay_multiplier_input"),
                singleLine = true,
                isError = WorkLedgerMath.parseHolidayMultiplierToBasisPoints(
                    multiplierText,
                ) == null,
                label = "节假日倍率",
                suffixText = "×",
                placeholder = "3",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
            )
            IosDivider(startPadding = 16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = WorkLedgerTokens.TouchTarget)
                    .testTag("holiday_pay_dates_row")
                    .clickable { showDatePicker = true }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "选择节假日日期",
                        style = MaterialTheme.typography.bodyLarge,
                        color = IosLabel,
                    )
                    Text(
                        text = when {
                            outOfYearCount > 0 && selectedCount == 0 ->
                                "今年未选 · 其他年份保留 $outOfYearCount 天"
                            excludedCount > 0 -> "$selectedCount 天已选 · $excludedCount 天被调休覆盖"
                            selectedCount == 0 -> "今年还没有选择日期"
                            outOfYearCount > 0 ->
                                "今年已选 $selectedCount 天 · 其他年份保留 $outOfYearCount 天"
                            else -> "今年已选 $selectedCount 天 · 点击选择或取消"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (excludedCount > 0) IosOrange else IosSecondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "›",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IosBlue,
                )
            }
        }

        IosDivider(startPadding = 16.dp)
        Text(
            text = "只编辑今年日期，历史年份的选择会保留；调休上班会覆盖已选日期",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodySmall,
            color = IosTertiaryLabel,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }

    if (showDatePicker) {
        HolidayPayDatePickerDialog(
            initialDates = settings.dates,
            catalog = catalog,
            year = currentYear,
            onDismiss = { showDatePicker = false },
            onConfirm = { dates ->
                onDatesChange(dates)
                showDatePicker = false
            },
        )
    }
}

@Composable
private fun HolidayPayDatePickerDialog(
    initialDates: Set<LocalDate>,
    catalog: HolidayCatalog,
    year: Int,
    onDismiss: () -> Unit,
    onConfirm: (Set<LocalDate>) -> Unit,
) {
    val groups = remember(catalog, year) { confirmedHolidayGroups(catalog, year) }
    var selectedDates by remember(initialDates, catalog, year) {
        mutableStateOf(initialDates)
    }
    var limitReached by remember(initialDates, catalog, year) {
        mutableStateOf(false)
    }
    val scrollState = rememberScrollState()
    val overLimit = selectedDates.size > HolidayPaySettings.MAX_DATES
    val selectedCurrentYearCount = selectedDates.count { it.year == year }
    val unknownSelected = selectedDates.count { date ->
        date.year == year && groups.none { group -> date in group.dates }
    }
    val outOfYearSelected = selectedDates.count { it.year != year }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .heightIn(max = 680.dp)
                .testTag("holiday_pay_date_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = ElevatedBackground,
        ) {
            Column(modifier = Modifier.padding(vertical = 14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "选择 $year 年节假日日期",
                            style = MaterialTheme.typography.headlineSmall,
                            color = IosLabel,
                        )
                        Text(
                            text = "只显示今年已公布安排，可整组或逐日选择",
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    TextButton(
                        modifier = Modifier.testTag("holiday_pay_date_cancel"),
                        onClick = onDismiss,
                    ) {
                        Text("取消", color = IosBlue)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "今年 $selectedCurrentYearCount 天 · 累计 " +
                            "${selectedDates.size} / ${HolidayPaySettings.MAX_DATES} 天",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (overLimit) IosRed else IosBlue,
                    )
                    if (selectedCurrentYearCount > 0) {
                        TextButton(
                            modifier = Modifier.testTag("holiday_pay_clear_dates"),
                            onClick = {
                                selectedDates = selectedDates.filterNot { it.year == year }.toSet()
                                limitReached = false
                            },
                        ) {
                            Text("清空", color = IosSecondaryLabel)
                        }
                    }
                }
                if (groups.isEmpty()) {
                    Text(
                        text = "当前没有可选择的已公布节假日",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = IosSecondaryLabel,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        groups.forEach { group ->
                            HolidayPayGroupCard(
                                group = group,
                                selectedDates = selectedDates,
                                onToggleAll = {
                                    val result = toggleGroup(
                                        selectedDates,
                                        group.dates,
                                        HolidayPaySettings.MAX_DATES,
                                    )
                                    selectedDates = result.dates
                                    limitReached = result.limitReached
                                },
                                onToggleDate = { date ->
                                    val result = toggleDate(
                                        selectedDates,
                                        date,
                                        HolidayPaySettings.MAX_DATES,
                                    )
                                    selectedDates = result.dates
                                    limitReached = result.limitReached
                                },
                            )
                        }
                    }
                }
                if (unknownSelected > 0) {
                    Text(
                        text = "另有 $unknownSelected 天来自旧数据，确认后会保留",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = IosOrange,
                        textAlign = TextAlign.Center,
                    )
                }
                if (outOfYearSelected > 0) {
                    Text(
                        text = "另有 $outOfYearSelected 天来自其他年份，确认后会保留",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = IosTertiaryLabel,
                        textAlign = TextAlign.Center,
                    )
                }
                if (overLimit || limitReached) {
                    Text(
                        text = if (overLimit) {
                            "最多选择 ${HolidayPaySettings.MAX_DATES} 天，请取消部分日期"
                        } else {
                            "已达到 ${HolidayPaySettings.MAX_DATES} 天上限"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("holiday_pay_date_limit_error"),
                        style = MaterialTheme.typography.labelSmall,
                        color = IosRed,
                        textAlign = TextAlign.Center,
                    )
                }
                Text(
                        text = "今年安排未公布时暂不提供日期选择",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = IosTertiaryLabel,
                    textAlign = TextAlign.Center,
                )
                IosPrimaryButton(
                    label = "确认选择",
                    enabled = !overLimit,
                    onClick = { onConfirm(selectedDates) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("holiday_pay_date_confirm"),
                )
            }
        }
    }
}

@Composable
private fun HolidayPayGroupCard(
    group: HolidayPayGroup,
    selectedDates: Set<LocalDate>,
    onToggleAll: () -> Unit,
    onToggleDate: (LocalDate) -> Unit,
) {
    val selectedCount = group.dates.count { it in selectedDates }
    val allSelected = selectedCount == group.dates.size
    val partial = selectedCount in 1 until group.dates.size
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = IosFill,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = WorkLedgerTokens.TouchTarget)
                    .testTag("holiday_pay_group_${group.holiday.start}")
                    .clickable(onClick = onToggleAll)
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(IosOrange, CircleShape),
                )
                Spacer(Modifier.size(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.holiday.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = IosLabel,
                    )
                    Text(
                        text = if (partial) {
                            "已选 $selectedCount / ${group.dates.size} 天"
                        } else if (allSelected) {
                            "已全选 ${group.dates.size} 天"
                        } else {
                            "${group.dates.size} 天 · 点击整组选择"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (partial) IosOrange else IosSecondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = if (allSelected) "取消" else "全选",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosBlue,
                )
            }
            Spacer(Modifier.height(3.dp))
            val datesByMonth = group.dates.groupBy(YearMonth::from)
            val crossesMonth = datesByMonth.size > 1
            datesByMonth.forEach { (month, monthDates) ->
                if (crossesMonth) {
                    Text(
                        text = "${month.monthValue} 月",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 2.dp, top = 2.dp, bottom = 3.dp)
                            .testTag(
                                "holiday_pay_month_${group.holiday.start}_" +
                                    month.monthValue,
                            ),
                        style = MaterialTheme.typography.labelSmall,
                        color = IosSecondaryLabel,
                    )
                }
                monthDates.chunked(7).forEach { dates ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        dates.forEach { date ->
                            val selected = date in selectedDates
                            IosChoiceChip(
                                label = date.dayOfMonth.toString(),
                                selected = selected,
                                onClick = { onToggleDate(date) },
                                role = Role.Checkbox,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("holiday_pay_date_$date")
                                    .semantics {
                                        contentDescription =
                                            "${date.monthValue}月${date.dayOfMonth}日"
                                    },
                                minHeight = 40.dp,
                                horizontalPadding = 0.dp,
                                verticalPadding = 0.dp,
                                shape = RoundedCornerShape(10.dp),
                            )
                        }
                        repeat(7 - dates.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

private fun confirmedHolidayGroups(
    catalog: HolidayCatalog,
    year: Int,
): List<HolidayPayGroup> {
    val seen = mutableSetOf<LocalDate>()
    val yearStart = LocalDate.of(year, 1, 1)
    val yearEnd = LocalDate.of(year, 12, 31)
    return catalog.entries
        .filter(ChinaHoliday::isConfirmed)
        .sortedWith(compareBy({ it.start }, { it.end }, { it.name }))
        .mapNotNull { holiday ->
            if (holiday.end.isBefore(holiday.start)) return@mapNotNull null
            val dates = buildList {
                var date = maxOf(holiday.start, yearStart)
                val end = minOf(holiday.end, yearEnd)
                while (!date.isAfter(end)) {
                    if (seen.add(date)) add(date)
                    date = date.plusDays(1)
                }
            }
            if (dates.isEmpty()) {
                null
            } else {
                HolidayPayGroup(holiday = holiday, dates = dates)
            }
        }
}

private data class HolidayDateToggleResult(
    val dates: Set<LocalDate>,
    val limitReached: Boolean = false,
)

private fun toggleGroup(
    selected: Set<LocalDate>,
    groupDates: List<LocalDate>,
    maxDates: Int,
): HolidayDateToggleResult {
    val allSelected = groupDates.all(selected::contains)
    return if (allSelected) {
        HolidayDateToggleResult(selected - groupDates.toSet())
    } else {
        val remaining = (maxDates - selected.size).coerceAtLeast(0)
        val datesToAdd = groupDates
            .filterNot(selected::contains)
            .take(remaining)
        HolidayDateToggleResult(
            dates = selected + datesToAdd,
            limitReached = datesToAdd.size < groupDates.count { it !in selected },
        )
    }
}

private fun toggleDate(
    selected: Set<LocalDate>,
    date: LocalDate,
    maxDates: Int,
): HolidayDateToggleResult = when {
    date in selected -> HolidayDateToggleResult(selected - date)
    selected.size >= maxDates -> HolidayDateToggleResult(selected, limitReached = true)
    else -> HolidayDateToggleResult(selected + date)
}
