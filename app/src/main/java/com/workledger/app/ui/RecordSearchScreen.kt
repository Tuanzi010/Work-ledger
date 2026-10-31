package com.workledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.RecordFilter
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFill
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
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun RecordSearchScreen(
    state: LedgerUiState,
    search: RecordSearchState,
    onBack: () -> Unit,
    onRecordClick: (WorkDay) -> Unit,
    onFilterChange: (RecordFilter) -> Unit,
    onBatchStatus: (Set<LocalDate>, DayStatus) -> Unit,
    onBatchShift: (Set<LocalDate>, ShiftType) -> Unit,
    onBatchDelete: (Set<LocalDate>) -> Unit,
    onSelectionModeChange: (Boolean) -> Unit,
) {
    val filter = search.filter
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectionKeys by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var dateTarget by rememberSaveable { mutableStateOf<RecordDateTarget?>(null) }
    var showStatusDialog by rememberSaveable { mutableStateOf(false) }
    var showShiftDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    val selectedDates = selectionKeys.mapTo(mutableSetOf(), LocalDate::parse)

    LaunchedEffect(selectionMode) {
        onSelectionModeChange(selectionMode)
    }
    DisposableEffect(Unit) {
        onDispose { onSelectionModeChange(false) }
    }

    LaunchedEffect(search.results) {
        val visibleDates = search.results.mapTo(mutableSetOf(), WorkDay::date)
        selectionKeys = selectionKeys.filter { stored ->
            runCatching { LocalDate.parse(stored) }
                .getOrNull()
                ?.let(visibleDates::contains) == true
        }
    }

    Column(modifier = Modifier.fillMaxSize().testTag("record_search_screen")) {
            WorkLedgerTopBar(
                title = "记录检索",
            subtitle = "按日期、状态、班次与备注查找",
                testTag = "record_search_top_bar",
                onBack = onBack,
                trailing = {
                    if (search.results.isNotEmpty() || selectionMode) {
                        TextButton(
                            onClick = {
                                selectionMode = !selectionMode
                                if (!selectionMode) selectionKeys = emptyList()
                            },
                            modifier = Modifier.testTag("record_search_select_mode"),
                        ) {
                            Text(
                                text = if (selectionMode) "完成" else "选择",
                                style = MaterialTheme.typography.labelLarge,
                                color = IosBlue,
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
                    .verticalScroll(rememberScrollState())
                    .testTag("record_search_scroll")
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(8.dp))
                RecordSummaryCard(search = search)
                Spacer(Modifier.height(18.dp))

                IosSectionHeader(
                    text = "筛选条件",
                    trailing = if (filter.hasActiveCriteria) "已启用" else null,
                )
                RecordFilterCard(
                    filter = filter,
                    selectedMonth = state.selectedMonth,
                    onFilterChange = onFilterChange,
                    onPickStart = { dateTarget = RecordDateTarget.START },
                    onPickEnd = { dateTarget = RecordDateTarget.END },
                )

                Spacer(Modifier.height(20.dp))
                IosSectionHeader(
                    text = "筛选结果",
                    trailing = "${search.results.size} / ${search.totalRecords} 条",
                )
                if (search.results.isEmpty()) {
                    RecordSearchEmptyState(
                        hasActiveCriteria = filter.hasActiveCriteria,
                        onClear = { onFilterChange(RecordFilter()) },
                    )
                } else {
                    IosGroup {
                        search.results.forEachIndexed { index, record ->
                            RecordSearchRow(
                                record = record,
                                selectionMode = selectionMode,
                                selected = record.date in selectedDates,
                                onClick = {
                                    if (selectionMode) {
                                        selectionKeys = selectionKeys.toggle(record.date.toString())
                                    } else {
                                        onRecordClick(record)
                                    }
                                },
                            )
                            if (index != search.results.lastIndex) {
                                IosDivider(startPadding = 16.dp)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }

        if (selectionMode) {
            RecordBatchDock(
                selectedCount = selectedDates.size,
                allSelected = selectedDates.size == search.results.size &&
                    search.results.isNotEmpty(),
                onSelectAll = {
                    selectionKeys = if (selectedDates.size == search.results.size) {
                        emptyList()
                    } else {
                        search.results.map(WorkDay::date).map(LocalDate::toString)
                    }
                },
                onStatus = { showStatusDialog = true },
                onShift = { showShiftDialog = true },
                onDelete = { showDeleteDialog = true },
            )
        }
    }

    dateTarget?.let { target ->
        LedgerCalendarDatePickerDialog(
            initialDate = if (target == RecordDateTarget.START) {
                filter.startDate ?: state.selectedMonth.atDay(1)
            } else {
                filter.endDate ?: state.selectedMonth.atEndOfMonth()
            },
            today = state.today,
            title = if (target == RecordDateTarget.START) "选择开始日期" else "选择结束日期",
            testTag = "record_filter_date_picker",
            confirmTag = "record_filter_date_confirm",
            onDismiss = { dateTarget = null },
            onConfirm = { date ->
                dateTarget = null
                onFilterChange(
                    if (target == RecordDateTarget.START) {
                        filter.copy(startDate = date)
                    } else {
                        filter.copy(endDate = date)
                    },
                )
            },
        )
    }

    if (showStatusDialog) {
        RecordChoiceDialog(
            title = "批量设为",
                    message = "将修改选中的 ${selectedDates.size} 条记录；改为休息或请假会清空工时",
            options = DayStatus.entries.map { status ->
                RecordChoice(
                    label = status.label,
                    detail = when (status) {
                        DayStatus.WORKING -> "按标准工时恢复为上班"
                        DayStatus.REST -> "工时与起止时间清空"
                        DayStatus.LEAVE -> "工时与起止时间清空"
                    },
                    testTag = "record_batch_status_${status.name}",
                ) {
                    showStatusDialog = false
                    selectionKeys = emptyList()
                    onBatchStatus(selectedDates.toSet(), status)
                }
            },
            onDismiss = { showStatusDialog = false },
        )
    }

    if (showShiftDialog) {
        RecordChoiceDialog(
            title = "批量改为",
            message = "只修改选中记录的班次，不会改变工时和备注",
            options = ShiftType.entries.map { shift ->
                RecordChoice(
                    label = shift.label,
                    detail = "保留其余记录内容",
                    testTag = "record_batch_shift_${shift.name}",
                ) {
                    showShiftDialog = false
                    selectionKeys = emptyList()
                    onBatchShift(selectedDates.toSet(), shift)
                }
            },
            onDismiss = { showShiftDialog = false },
        )
    }

    if (showDeleteDialog) {
        IosAlertDialog(
            title = "删除选中的记录？",
                    message = "将删除 ${selectedDates.size} 条记录，可在提示条撤销一次",
            confirmLabel = "删除",
            destructive = true,
            onConfirm = {
                showDeleteDialog = false
                selectionKeys = emptyList()
                onBatchDelete(selectedDates.toSet())
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@Composable
private fun RecordSummaryCard(search: RecordSearchState) {
    val summary = search.summary
    IosGroup {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "当前筛选合计",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosSecondaryLabel,
                    )
                    Text(
                        text = WorkLedgerMath.formatHoursWithUnit(summary.totalMinutes),
                        modifier = Modifier.testTag("record_search_hours"),
                        style = MaterialTheme.typography.displaySmall,
                        color = IosBlue,
                    )
                }
                Text(
                    text = "${search.results.size} 条记录",
                    modifier = Modifier
                        .testTag("record_search_count")
                        .background(IosBlueSoft, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = IosBlue,
                )
            }
            Spacer(Modifier.height(13.dp))
            IosDivider(startPadding = 0.dp)
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                RecordSummaryMetric(
                    modifier = Modifier.weight(1f),
                    label = "出勤",
                    value = "${summary.workingDays} 天",
                    color = IosGreen,
                )
                RecordSummaryMetric(
                    modifier = Modifier.weight(1f),
                    label = "休息 / 请假",
                    value = "${summary.restDays} / ${summary.leaveDays}",
                    color = IosSecondaryLabel,
                )
                RecordSummaryMetric(
                    modifier = Modifier.weight(1f),
                    label = "加班",
                    value = WorkLedgerMath.formatHoursWithUnit(summary.overtimeMinutes),
                    color = IosOrange,
                )
            }
        }
    }
}

@Composable
private fun RecordSummaryMetric(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = color,
        )
    }
}

@Composable
private fun RecordFilterCard(
    filter: RecordFilter,
    selectedMonth: YearMonth,
    onFilterChange: (RecordFilter) -> Unit,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
) {
    IosGroup {
        OutlinedTextField(
            value = filter.noteQuery,
            onValueChange = { value ->
                if (value.length <= 80) {
                    onFilterChange(filter.copy(noteQuery = value))
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("record_filter_note"),
            singleLine = true,
            placeholder = {
                Text(
                    text = "搜索备注关键词",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosTertiaryLabel,
                )
            },
            leadingIcon = {
                Text(
                    text = "⌕",
                    style = MaterialTheme.typography.titleLarge,
                    color = IosSecondaryLabel,
                )
            },
            trailingIcon = if (filter.noteQuery.isNotEmpty()) {
                {
                    Text(
                        text = "×",
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onFilterChange(filter.copy(noteQuery = "")) }
                            .padding(8.dp),
                        style = MaterialTheme.typography.titleLarge,
                        color = IosSecondaryLabel,
                    )
                }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
            ),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = IosBlue,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = IosFill,
                unfocusedContainerColor = IosFill,
                cursorColor = IosBlue,
            ),
        )
        IosDivider(startPadding = 16.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DateFilterButton(
                modifier = Modifier.weight(1f),
                label = "开始日期",
                date = filter.startDate,
                testTag = "record_filter_start_date",
                onClick = onPickStart,
            )
            DateFilterButton(
                modifier = Modifier.weight(1f),
                label = "结束日期",
                date = filter.endDate,
                testTag = "record_filter_end_date",
                onClick = onPickEnd,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            RecordQuickRangeButton(
                label = "本月",
                selected = filter.startDate == selectedMonth.atDay(1) &&
                    filter.endDate == selectedMonth.atEndOfMonth(),
                testTag = "record_filter_this_month",
            ) {
                onFilterChange(
                    filter.copy(
                        startDate = selectedMonth.atDay(1),
                        endDate = selectedMonth.atEndOfMonth(),
                    ),
                )
            }
            RecordQuickRangeButton(
                label = "近 3 个月",
                selected = filter.startDate == selectedMonth.minusMonths(2).atDay(1) &&
                    filter.endDate == selectedMonth.atEndOfMonth(),
                testTag = "record_filter_three_months",
            ) {
                onFilterChange(
                    filter.copy(
                        startDate = selectedMonth.minusMonths(2).atDay(1),
                        endDate = selectedMonth.atEndOfMonth(),
                    ),
                )
            }
            RecordQuickRangeButton(
                label = "全部",
                selected = filter.startDate == null && filter.endDate == null,
                testTag = "record_filter_all_dates",
            ) {
                onFilterChange(filter.copy(startDate = null, endDate = null))
            }
        }
        IosDivider(startPadding = 16.dp)
        FilterChipSection(
            title = "状态",
            values = DayStatus.entries,
            selectedValues = filter.statuses,
            label = DayStatus::label,
            testTag = { "record_filter_status_${it.name}" },
            onToggle = { status ->
                onFilterChange(filter.copy(statuses = filter.statuses.toggle(status)))
            },
        )
        IosDivider(startPadding = 16.dp)
        FilterChipSection(
            title = "班次",
            values = ShiftType.entries,
            selectedValues = filter.shifts,
            label = ShiftType::label,
            testTag = { "record_filter_shift_${it.name}" },
            onToggle = { shift ->
                onFilterChange(filter.copy(shifts = filter.shifts.toggle(shift)))
            },
        )
        if (filter.hasActiveCriteria) {
            IosDivider(startPadding = 16.dp)
            TextButton(
                onClick = { onFilterChange(RecordFilter()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("record_filter_clear"),
            ) {
                Text(
                    text = "清除全部筛选",
                    style = MaterialTheme.typography.labelLarge,
                    color = IosBlue,
                )
            }
        }
    }
}

@Composable
private fun DateFilterButton(
    label: String,
    date: LocalDate?,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(IosFill)
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
        )
        Text(
            text = date?.let {
                "${it.year}.${it.monthValue.toString().padStart(2, '0')}." +
                    it.dayOfMonth.toString().padStart(2, '0')
            } ?: "不限",
            style = MaterialTheme.typography.titleMedium,
            color = IosLabel,
            maxLines = 1,
        )
    }
}

@Composable
private fun <T> FilterChipSection(
    title: String,
    values: List<T>,
    selectedValues: Set<T>,
    label: (T) -> String,
    testTag: (T) -> String,
    onToggle: (T) -> Unit,
) {
    FilterChipSectionLayout(title = title) {
        values.forEach { value ->
            RecordFilterChip(
                label = label(value),
                selected = value in selectedValues,
                testTag = testTag(value),
                onClick = { onToggle(value) },
            )
        }
    }
}

@Composable
private fun FilterChipSectionLayout(
    title: String,
    content: @Composable RowScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
        )
        Spacer(Modifier.height(7.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            content = content,
        )
    }
}

@Composable
private fun RecordFilterChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    IosChoiceChip(
        label = label,
        selected = selected,
        onClick = onClick,
        testTag = testTag,
        role = Role.Checkbox,
        onClickLabel = label,
        selectedColor = IosBlueSoft,
        selectedContentColor = IosBlue,
        unselectedColor = IosFill,
        unselectedContentColor = IosLabel,
        shape = CircleShape,
        minHeight = 0.dp,
        horizontalPadding = 13.dp,
        verticalPadding = 7.dp,
    )
}

@Composable
private fun RowScope.RecordQuickRangeButton(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    IosChoiceChip(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = Modifier.weight(1f),
        testTag = testTag,
        role = Role.RadioButton,
        onClickLabel = label,
        selectedColor = IosBlueSoft,
        selectedContentColor = IosBlue,
        unselectedColor = Color.Transparent,
        unselectedContentColor = IosSecondaryLabel,
        shape = RoundedCornerShape(9.dp),
        minHeight = 0.dp,
        horizontalPadding = 0.dp,
        verticalPadding = 7.dp,
    )
}

@Composable
private fun RecordSearchEmptyState(
    hasActiveCriteria: Boolean,
    onClear: () -> Unit,
) {
    IosGroup {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "⌕",
                style = MaterialTheme.typography.displaySmall,
                color = IosTertiaryLabel,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "没有符合条件的记录",
                style = MaterialTheme.typography.titleMedium,
                color = IosLabel,
            )
            Text(
                text = if (hasActiveCriteria) {
                    "换一个日期范围或放宽筛选条件"
                } else {
                    "记录工时后会在这里显示条目"
                },
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                textAlign = TextAlign.Center,
            )
            if (hasActiveCriteria) {
                Spacer(Modifier.height(12.dp))
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("record_search_empty_clear"),
                ) {
                    Text("清除筛选", color = IosBlue)
                }
            }
        }
    }
}

@Composable
private fun RecordSearchRow(
    record: WorkDay,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val statusColor = when (record.status) {
        DayStatus.WORKING -> IosGreen
        DayStatus.REST -> IosSecondaryLabel
        DayStatus.LEAVE -> IosOrange
    }
    val statusBackground = when (record.status) {
        DayStatus.WORKING -> IosGreenSoft
        DayStatus.REST -> IosFill
        DayStatus.LEAVE -> IosOrangeSoft
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("record_search_row_${record.date}")
            .clickable(
                role = if (selectionMode) Role.Checkbox else Role.Button,
                onClickLabel = if (selectionMode) "选择记录" else "查看记录",
                onClick = onClick,
            )
            .semantics {
                this.selected = selected
                stateDescription = if (selected) "已选中" else "未选中"
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .size(23.dp)
                    .clip(CircleShape)
                    .background(if (selected) IosBlue else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (selected) IosBlue else IosTertiaryLabel,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                }
            }
            Spacer(Modifier.width(11.dp))
        }
        Column(
            modifier = Modifier.width(72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = record.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = IosLabel,
            )
            Text(
                text = "${record.date.monthValue}月 · ${record.date.weekdayShort()}",
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = record.status.label,
                    modifier = Modifier
                        .background(statusBackground, CircleShape)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = record.shiftTemplateName ?: record.shift.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = record.note.ifBlank {
                    if (record.status == DayStatus.WORKING) "未填写备注" else "无工时记录"
                },
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (record.status == DayStatus.WORKING) {
                    WorkLedgerMath.formatHoursWithUnit(record.totalMinutes)
                } else {
                    "—"
                },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (record.status == DayStatus.WORKING) IosLabel else IosTertiaryLabel,
            )
            if (record.status == DayStatus.WORKING && (record.overtimeMinutes ?: 0) > 0) {
                Text(
                    text = "加班 ${WorkLedgerMath.formatHoursWithUnit(
                        record.overtimeMinutes ?: 0,
                    )}",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosOrange,
                )
            }
        }
    }
}

@Composable
private fun RecordBatchDock(
    selectedCount: Int,
    allSelected: Boolean,
    onSelectAll: () -> Unit,
    onStatus: () -> Unit,
    onShift: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("record_batch_dock"),
        shape = RoundedCornerShape(18.dp),
        color = ElevatedBackground,
        shadowElevation = 8.dp,
        border = androidx.compose.foundation.BorderStroke(
            0.5.dp,
            IosSeparator.copy(alpha = 0.5f),
        ),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (selectedCount == 0) "请选择记录" else "已选 $selectedCount 条",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selectedCount == 0) IosSecondaryLabel else IosLabel,
                )
                TextButton(
                    onClick = onSelectAll,
                    modifier = Modifier.testTag("record_batch_select_all"),
                ) {
                    Text(
                        text = if (allSelected) "取消全选" else "全选",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosBlue,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                BatchDockAction(
                    modifier = Modifier.weight(1f),
                    label = "改状态",
                    enabled = selectedCount > 0,
                    testTag = "record_batch_status",
                    onClick = onStatus,
                )
                BatchDockAction(
                    modifier = Modifier.weight(1f),
                    label = "改班次",
                    enabled = selectedCount > 0,
                    testTag = "record_batch_shift",
                    onClick = onShift,
                )
                BatchDockAction(
                    modifier = Modifier.weight(1f),
                    label = "删除",
                    enabled = selectedCount > 0,
                    destructive = true,
                    testTag = "record_batch_delete",
                    onClick = onDelete,
                )
            }
        }
    }
}

@Composable
private fun BatchDockAction(
    label: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
) {
    val color = when {
        !enabled -> IosTertiaryLabel
        destructive -> IosRed
        else -> IosBlue
    }
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (destructive && enabled) IosRedSoft else IosFill)
            .testTag(testTag)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}

private data class RecordChoice(
    val label: String,
    val detail: String,
    val testTag: String,
    val onClick: () -> Unit,
)

@Composable
private fun RecordChoiceDialog(
    title: String,
    message: String,
    options: List<RecordChoice>,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .testTag("record_choice_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFF9F9F9),
        ) {
            Column {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = IosLabel,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                        textAlign = TextAlign.Center,
                    )
                }
                options.forEach { option ->
                    IosDivider(startPadding = 0.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .testTag(option.testTag)
                            .clickable(role = Role.Button, onClick = option.onClick)
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = IosBlue,
                            )
                            Text(
                                text = option.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = IosSecondaryLabel,
                            )
                        }
                        Text(
                            text = "›",
                            style = MaterialTheme.typography.titleLarge,
                            color = IosTertiaryLabel,
                        )
                    }
                }
                IosDivider(startPadding = 0.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "取消",
                        style = MaterialTheme.typography.labelLarge,
                        color = IosBlue,
                    )
                }
            }
        }
    }
}

private enum class RecordDateTarget {
    START,
    END,
}

private fun <T> Set<T>.toggle(value: T): Set<T> =
    if (value in this) this - value else this + value

private fun List<String>.toggle(value: String): List<String> =
    if (value in this) this - value else this + value

private fun LocalDate.weekdayShort(): String = when (dayOfWeek.value) {
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    6 -> "周六"
    else -> "周日"
}
