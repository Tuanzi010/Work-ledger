package com.workledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.ChinaHolidays
import com.workledger.app.domain.CalendarDayContext
import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.CalendarOverrideType
import com.workledger.app.domain.CalendarMarkLevel
import com.workledger.app.domain.HolidayCatalog
import com.workledger.app.domain.HolidaySource
import com.workledger.app.domain.HolidayYearStatus
import com.workledger.app.domain.RotationPlan
import com.workledger.app.domain.RotationSlot
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.WorkLedgerMath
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
import com.workledger.app.ui.theme.IosRedSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTeal
import com.workledger.app.ui.theme.IosTealSoft
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.WorkLedgerTokens
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

data class ShiftPalette(
    val accent: Color,
    val soft: Color,
)

fun ShiftColorKey.palette(): ShiftPalette = when (this) {
    ShiftColorKey.BLUE -> ShiftPalette(IosBlue, IosBlueSoft)
    ShiftColorKey.GREEN -> ShiftPalette(IosGreen, IosGreenSoft)
    ShiftColorKey.INDIGO -> ShiftPalette(IosIndigo, IosIndigoSoft)
    ShiftColorKey.ORANGE -> ShiftPalette(IosOrange, IosOrangeSoft)
    ShiftColorKey.RED -> ShiftPalette(IosRed, IosRedSoft)
    ShiftColorKey.TEAL -> ShiftPalette(IosTeal, IosTealSoft)
}

fun ShiftColorKey.chineseLabel(): String = when (this) {
    ShiftColorKey.BLUE -> "海蓝"
    ShiftColorKey.GREEN -> "薄荷"
    ShiftColorKey.INDIGO -> "夜蓝"
    ShiftColorKey.ORANGE -> "暮橙"
    ShiftColorKey.RED -> "珊瑚"
    ShiftColorKey.TEAL -> "青碧"
}

@Composable
fun ShiftTemplatesScreen(
    templates: List<ShiftTemplate>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (ShiftTemplate) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().testTag("shift_templates_screen")) {
        WorkLedgerTopBar(
            title = "班次模板",
            subtitle = "常用班次存为模板，记一笔时套用",
            testTag = "shift_templates_top_bar",
            onBack = onBack,
            trailing = {
                TextButton(
                    onClick = onAdd,
                    modifier = Modifier.testTag("new_shift_template"),
                ) {
                    Text(
                        text = "新增",
                        style = MaterialTheme.typography.labelLarge,
                        color = IosBlue,
                    )
                }
            },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = IosBlue,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(
                                Color.White.copy(alpha = 0.16f),
                                RoundedCornerShape(13.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "班",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "常用班次，点一下就填好",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "模板会带上起止时间、休息、取整与日历颜色",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.76f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            IosSectionHeader(
                text = "全部班次",
                trailing = "${templates.size} 个模板",
            )
            IosGroup {
                templates.forEachIndexed { index, template ->
                    ShiftTemplateRow(
                        template = template,
                        onClick = { onEdit(template) },
                    )
                    if (index != templates.lastIndex) {
                        IosDivider(startPadding = 68.dp)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
            text = "内置班次可改时间与颜色，模板不生成工时",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelSmall,
                color = IosTertiaryLabel,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun ShiftTemplateRow(
    template: ShiftTemplate,
    onClick: () -> Unit,
) {
    val palette = template.colorKey.palette()
    val calculation = template.calculation
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shift_template_${template.id}")
            .clickable(
                role = Role.Button,
                onClickLabel = "编辑${template.name}",
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(palette.soft),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = template.shortLabel,
                style = MaterialTheme.typography.titleMedium,
                color = palette.accent,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = template.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (template.builtIn) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "内置",
                        modifier = Modifier
                            .background(IosFill, CircleShape)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = IosSecondaryLabel,
                    )
                }
            }
            Text(
                text = buildString {
                    append(WorkLedgerMath.formatMinuteOfDay(template.startMinuteOfDay))
                    append(" – ")
                    append(WorkLedgerMath.formatMinuteOfDay(template.endMinuteOfDay))
                    if (calculation?.crossesMidnight == true) append(" · 次日")
                    calculation?.let {
                        append(" · ")
                        append(WorkLedgerMath.formatHoursWithUnit(it.roundedMinutes))
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = "›",
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.titleLarge,
            color = IosTertiaryLabel,
        )
    }
}

@Composable
fun ShiftTemplateEditorScreen(
    existing: ShiftTemplate?,
    onBack: () -> Unit,
    onSave: (ShiftTemplate) -> Unit,
    onDelete: (ShiftTemplate) -> Unit,
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var shortLabel by remember(existing?.id) {
        mutableStateOf(existing?.shortLabel.orEmpty())
    }
    var colorKey by remember(existing?.id) {
        mutableStateOf(existing?.colorKey ?: ShiftColorKey.BLUE)
    }
    var startMinute by remember(existing?.id) {
        mutableIntStateOf(existing?.startMinuteOfDay ?: 9 * 60)
    }
    var endMinute by remember(existing?.id) {
        mutableIntStateOf(existing?.endMinuteOfDay ?: 18 * 60)
    }
    var breakMinutes by remember(existing?.id) {
        mutableIntStateOf(existing?.breakMinutes ?: 60)
    }
    var roundingMinutes by remember(existing?.id) {
        mutableIntStateOf(
            existing?.timeRoundingMinutes
                ?.takeIf { it in WorkLedgerMath.supportedTimeRounding }
                ?: 5,
        )
    }
    var editingTimeField by remember { mutableStateOf<TemplateTimeField?>(null) }
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    val calculation = WorkLedgerMath.calculateTimedWork(
        startMinuteOfDay = startMinute,
        endMinuteOfDay = endMinute,
        breakMinutes = breakMinutes,
        timeRoundingMinutes = roundingMinutes,
    )
    val valid = name.isNotBlank() &&
        name.trim().length <= 20 &&
        shortLabel.isNotBlank() &&
        shortLabel.trim().length <= 4 &&
        calculation != null

    SettingsSubpage(
        title = if (existing == null) "新增班次" else "编辑班次",
        subtitle = "模板只预填编辑器，保存后才生成记录",
        testTag = "template_editor_screen",
        saveEnabled = valid,
        saveTag = "save_shift_template",
        onBack = onBack,
        onSave = {
            onSave(
                ShiftTemplate(
                    id = existing?.id.orEmpty(),
                    name = name.trim(),
                    shortLabel = shortLabel.trim(),
                    colorKey = colorKey,
                    startMinuteOfDay = startMinute,
                    endMinuteOfDay = endMinute,
                    breakMinutes = breakMinutes,
                    timeRoundingMinutes = roundingMinutes,
                    builtIn = existing?.builtIn ?: false,
                    sortOrder = existing?.sortOrder ?: 0,
                    createdAt = existing?.createdAt ?: 0,
                    updatedAt = existing?.updatedAt ?: 0,
                ),
            )
        },
    ) {
        IosSectionHeader(text = "名称与简称")
        IosGroup {
            Column(modifier = Modifier.padding(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(20) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_name_input"),
                    singleLine = true,
                    label = { Text("班次名称") },
                    placeholder = { Text("早班、A 班、行政班") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = RoundedCornerShape(12.dp),
                    colors = templateTextFieldColors(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = shortLabel,
                    onValueChange = { shortLabel = it.take(4) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_short_label_input"),
                    singleLine = true,
                    label = { Text("日历简称") },
                    placeholder = { Text("建议 1–2 个字，如 早、A") },
                    supportingText = {
                        Text(
                            text = "${shortLabel.length}/4",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End,
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    shape = RoundedCornerShape(12.dp),
                    colors = templateTextFieldColors(),
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "日历颜色")
        IosGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShiftColorKey.entries.forEach { key ->
                    val palette = key.palette()
                    val selected = key == colorKey
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("template_color_${key.name}")
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (selected) palette.soft else Color.Transparent)
                            .clickable(
                                role = Role.RadioButton,
                                onClickLabel = key.chineseLabel(),
                            ) { colorKey = key }
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(25.dp)
                                .background(palette.accent, CircleShape)
                                .then(
                                    if (selected) {
                                        Modifier.padding(5.dp)
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(ElevatedBackground, CircleShape),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = key.chineseLabel(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                            ),
                            color = if (selected) palette.accent else IosSecondaryLabel,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "上下班时间")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            LedgerTimeField(
                modifier = Modifier.weight(1f),
                label = "上班",
                minuteOfDay = startMinute,
                testTag = "template_start_time",
                onClick = { editingTimeField = TemplateTimeField.START },
            )
            LedgerTimeField(
                modifier = Modifier.weight(1f),
                label = if (calculation?.crossesMidnight == true) "下班 · 次日" else "下班",
                minuteOfDay = endMinute,
                testTag = "template_end_time",
                accent = calculation?.crossesMidnight == true,
                onClick = { editingTimeField = TemplateTimeField.END },
            )
        }

        Spacer(Modifier.height(12.dp))
        IosGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "休息扣除",
                        style = MaterialTheme.typography.bodyLarge,
                        color = IosLabel,
                    )
                    Text(
                        text = "自动从在班时长中减去",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
                IosStepper(
                    valueLabel = if (breakMinutes == 0) "不休" else "$breakMinutes 分",
                    decreaseEnabled = breakMinutes > 0,
                    increaseEnabled = breakMinutes < 8 * 60,
                    decreaseTag = "template_break_decrease",
                    increaseTag = "template_break_increase",
                    onDecrease = { breakMinutes = (breakMinutes - 15).coerceAtLeast(0) },
                    onIncrease = { breakMinutes = (breakMinutes + 15).coerceAtMost(8 * 60) },
                )
            }
            IosDivider(startPadding = 14.dp)
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "时间取整",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = IosLabel,
                    )
                    Text(
                        text = "按最近刻度",
                        style = MaterialTheme.typography.labelSmall,
                        color = IosTertiaryLabel,
                    )
                }
                Spacer(Modifier.height(9.dp))
                IosSegmentedControl(
                    options = WorkLedgerMath.supportedTimeRounding,
                    selected = roundingMinutes,
                    label = { minutes -> if (minutes == 1) "精确" else "$minutes 分" },
                    onSelect = { roundingMinutes = it },
                    optionTag = { minutes -> "template_rounding_$minutes" },
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        TemplateCalculationCard(
            calculation = calculation,
            crossesMidnight = calculation?.crossesMidnight == true,
        )

        if (!valid) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = when {
                    name.isBlank() -> "请填写班次名称"
                    shortLabel.isBlank() -> "请填写日历简称"
                    calculation == null -> "上下班时间无效，休息时长需小于在班时长"
                    else -> "请检查名称和简称长度"
                },
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = IosRed,
                textAlign = TextAlign.Center,
            )
        }

        if (existing != null && !existing.builtIn) {
            Spacer(Modifier.height(18.dp))
            TextButton(
                onClick = { showDeleteConfirmation = true },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("delete_shift_template"),
            ) {
                Text(
                    text = "删除这个班次",
                    style = MaterialTheme.typography.labelLarge,
                    color = IosRed,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    editingTimeField?.let { field ->
        LedgerTimePickerDialog(
            title = if (field == TemplateTimeField.START) {
                "选择模板上班时间"
            } else {
                "选择模板下班时间"
            },
            initialMinuteOfDay = if (field == TemplateTimeField.START) {
                startMinute
            } else {
                endMinute
            },
            onDismiss = { editingTimeField = null },
            onConfirm = { selectedMinute ->
                if (field == TemplateTimeField.START) {
                    startMinute = selectedMinute
                } else {
                    endMinute = selectedMinute
                }
                editingTimeField = null
            },
        )
    }

    if (showDeleteConfirmation && existing != null) {
        LedgerConfirmDialog(
            title = "删除“${existing.name}”？",
            message = "历史记录会保留当时的班次快照；轮班周期使用中时无法删除",
            confirmLabel = "删除",
            destructive = true,
            onConfirm = {
                showDeleteConfirmation = false
                onDelete(existing)
            },
            onDismiss = { showDeleteConfirmation = false },
        )
    }
}

@Composable
private fun TemplateCalculationCard(
    calculation: com.workledger.app.domain.TimedWorkCalculation?,
    crossesMidnight: Boolean,
) {
    val background = if (calculation == null) IosRedSoft else IosGreenSoft
    val accent = if (calculation == null) IosRed else IosGreen
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(17.dp))
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "套用后的净工时",
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
            )
            if (calculation == null) {
                Text(
                    text = "时间无效",
                    style = MaterialTheme.typography.titleLarge,
                    color = accent,
                )
                Text(
                    text = "上班和下班不能相同，休息需小于在班时长",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = WorkLedgerMath.formatHours(calculation.roundedMinutes),
                        modifier = Modifier.testTag("template_net_hours"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = accent,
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
        }
        if (crossesMidnight) {
            Text(
                text = "跨日",
                modifier = Modifier
                    .background(IosOrangeSoft, CircleShape)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = IosOrange,
            )
        }
    }
}

@Composable
private fun templateTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = IosBlue,
    unfocusedBorderColor = Color.Transparent,
    focusedContainerColor = IosFill,
    unfocusedContainerColor = IosFill,
    cursorColor = IosBlue,
)

@Composable
fun RotationPlanScreen(
    templates: List<ShiftTemplate>,
    initialPlan: RotationPlan?,
    today: LocalDate,
    workdays: Set<java.time.DayOfWeek>,
    onBack: () -> Unit,
    onSave: (List<RotationSlot>, LocalDate) -> Unit,
    onClear: () -> Unit,
) {
    val firstTemplateId = templates.firstOrNull()?.id
    var slots by remember(initialPlan, firstTemplateId) {
        mutableStateOf(
            initialPlan?.slots?.toList()
                ?: firstTemplateId
                    ?.let { listOf(RotationSlot.Shift(it), RotationSlot.Rest) }
                ?: listOf(RotationSlot.Rest),
        )
    }
    var anchorDate by remember(initialPlan) {
        mutableStateOf(initialPlan?.anchorDate ?: today)
    }
    var showingDatePicker by rememberSaveable { mutableStateOf(false) }
    var showingClearConfirmation by rememberSaveable { mutableStateOf(false) }
    val templateById = templates.associateBy(ShiftTemplate::id)
    val previewPlan = RotationPlan(
        anchorDate = anchorDate,
        slots = slots,
        workdays = workdays,
    )
    val preview = previewPlan
        .upcomingPreview(today = today, dayCount = 14)
    val effectiveStart = previewPlan.effectiveStart()
    val cycleCalendarDays = previewPlan.calendarDaysPerCycle()

    SettingsSubpage(
        title = "轮班周期",
        subtitle = "未来日期只显示计划，不写入工时",
        testTag = "rotation_screen",
        saveEnabled = slots.isNotEmpty(),
        saveTag = "save_rotation_cycle",
        onBack = onBack,
        onSave = { onSave(slots, anchorDate) },
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = IosBlueSoft,
        ) {
            Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp)) {
                Text(
                    text = "计划与记录分开",
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                )
                Text(
                    text = "日历以浅色显示计划，仍需当天确认保存",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = rotationWorkdayExplanation(workdays),
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "周期起点")
        IosGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${anchorDate.year}年${anchorDate.monthValue}月${
                            anchorDate.dayOfMonth
                        }日",
                        style = MaterialTheme.typography.titleMedium,
                        color = IosLabel,
                    )
                    Text(
                        text = if (effectiveStart == anchorDate) {
                            "${weekdayName(anchorDate)} · 从这天开始按顺序循环"
                        } else {
                            "${weekdayName(anchorDate)} 不是工作日 · " +
                                "实际从 ${effectiveStart.monthValue}月" +
                                "${effectiveStart.dayOfMonth}日 起算"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
                TextButton(
                    onClick = { showingDatePicker = true },
                    modifier = Modifier.testTag("rotation_anchor_date"),
                ) {
                    Text(
                        text = "更改",
                        style = MaterialTheme.typography.labelLarge,
                        color = IosBlue,
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(
            text = "周期顺序",
            trailing = when {
                slots.isEmpty() -> "至少一项"
                else -> "每 ${slots.size} 个工作日 · 约 $cycleCalendarDays 天"
            },
        )
        IosGroup {
            if (slots.isEmpty()) {
                Text(
            text = "还没有轮班项，请从下方添加",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosSecondaryLabel,
                )
            } else {
                slots.forEachIndexed { index, slot ->
                    RotationSlotRow(
                        index = index,
                        slot = slot,
                        template = (slot as? RotationSlot.Shift)
                            ?.let { templateById[it.templateId] },
                        canMoveUp = index > 0,
                        canMoveDown = index < slots.lastIndex,
                        onMoveUp = {
                            slots = slots.toMutableList().apply {
                                val item = removeAt(index)
                                add(index - 1, item)
                            }
                        },
                        onMoveDown = {
                            slots = slots.toMutableList().apply {
                                val item = removeAt(index)
                                add(index + 1, item)
                            }
                        },
                        onRemove = {
                            slots = slots.toMutableList().apply { removeAt(index) }
                        },
                    )
                    if (index != slots.lastIndex) {
                        IosDivider(startPadding = 58.dp)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        IosGroup {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "添加班次",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosSecondaryLabel,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    templates.forEach { template ->
                        AddSlotChip(
                            label = template.name,
                            color = template.colorKey.palette().accent,
                            testTag = "rotation_add_${template.id}",
                        ) {
                            if (slots.size < 60) {
                                slots = slots + RotationSlot.Shift(template.id)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AddSlotChip(
                        label = "添加休息",
                        color = IosSecondaryLabel,
                        modifier = Modifier.weight(1f),
                        testTag = "rotation_add_rest",
                    ) {
                        if (slots.size < 60) slots = slots + RotationSlot.Rest
                    }
                    AddSlotChip(
                        label = "添加请假",
                        color = IosOrange,
                        modifier = Modifier.weight(1f),
                        testTag = "rotation_add_leave",
                    ) {
                        if (slots.size < 60) slots = slots + RotationSlot.Leave
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "未来 14 天预览")
        IosGroup {
            Column(modifier = Modifier.padding(14.dp)) {
                RotationPreviewGrid(
                    preview = preview,
                    templates = templateById,
                )
            }
        }

        if (initialPlan != null) {
            Spacer(Modifier.height(18.dp))
            TextButton(
                onClick = { showingClearConfirmation = true },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("clear_rotation_cycle"),
            ) {
                Text(
                    text = "清除当前轮班",
                    style = MaterialTheme.typography.labelLarge,
                    color = IosRed,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showingDatePicker) {
        LedgerCalendarDatePickerDialog(
            initialDate = anchorDate,
            today = today,
            onDismiss = { showingDatePicker = false },
            onConfirm = { selected ->
                anchorDate = selected
                showingDatePicker = false
            },
        )
    }

    if (showingClearConfirmation) {
        LedgerConfirmDialog(
            title = "清除轮班周期？",
            message = "未来日期不再显示轮班，已有记录保留",
            confirmLabel = "清除",
            destructive = true,
            onConfirm = {
                showingClearConfirmation = false
                onClear()
            },
            onDismiss = { showingClearConfirmation = false },
        )
    }
}

@Composable
private fun RotationSlotRow(
    index: Int,
    slot: RotationSlot,
    template: ShiftTemplate?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val accent = when (slot) {
        is RotationSlot.Shift -> template?.colorKey?.palette()?.accent ?: IosBlue
        RotationSlot.Rest -> IosSecondaryLabel
        RotationSlot.Leave -> IosOrange
    }
    val soft = when (slot) {
        is RotationSlot.Shift -> template?.colorKey?.palette()?.soft ?: IosBlueSoft
        RotationSlot.Rest -> IosFill
        RotationSlot.Leave -> IosOrangeSoft
    }
    val title = when (slot) {
        is RotationSlot.Shift -> template?.name ?: "班次已删除"
        RotationSlot.Rest -> "休息"
        RotationSlot.Leave -> "请假"
    }
    val detail = when (slot) {
        is RotationSlot.Shift -> template?.let {
            "${
                WorkLedgerMath.formatMinuteOfDay(it.startMinuteOfDay)
            } – ${
                WorkLedgerMath.formatMinuteOfDay(it.endMinuteOfDay)
            } · ${
                WorkLedgerMath.formatHoursWithUnit(
                    it.calculation?.roundedMinutes ?: 0,
                )
            }"
        } ?: "请重新选择班次"

        RotationSlot.Rest -> "计划休息，不计工时"
        RotationSlot.Leave -> "计划请假，不计工时"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${index + 1}",
            modifier = Modifier.width(22.dp),
            style = MaterialTheme.typography.labelSmall,
            color = IosTertiaryLabel,
            textAlign = TextAlign.Center,
        )
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(soft),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when (slot) {
                    is RotationSlot.Shift -> template?.shortLabel ?: "?"
                    RotationSlot.Rest -> "休"
                    RotationSlot.Leave -> "假"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                color = accent,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = IosLabel,
                maxLines = 1,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            SlotControl(
                label = "↑",
                description = "上移第 ${index + 1} 项",
                enabled = canMoveUp,
                onClick = onMoveUp,
            )
            SlotControl(
                label = "↓",
                description = "下移第 ${index + 1} 项",
                enabled = canMoveDown,
                onClick = onMoveDown,
            )
            SlotControl(
                label = "×",
                description = "删除第 ${index + 1} 项",
                enabled = true,
                destructive = true,
                onClick = onRemove,
            )
        }
    }
}

@Composable
private fun SlotControl(
    label: String,
    description: String,
    enabled: Boolean,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (destructive) IosRedSoft else IosFill)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = when {
                !enabled -> IosTertiaryLabel
                destructive -> IosRed
                else -> IosSecondaryLabel
            },
        )
    }
}

@Composable
private fun AddSlotChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(IosFill)
            .testTag(testTag)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color, CircleShape),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "+ $label",
            style = MaterialTheme.typography.labelMedium,
            color = IosLabel,
            maxLines = 1,
        )
    }
}

@Composable
private fun RotationPreviewGrid(
    preview: List<Pair<LocalDate, RotationSlot?>>,
    templates: Map<String, ShiftTemplate>,
) {
    preview.chunked(7).forEachIndexed { weekIndex, week ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            week.forEach { (date, slot) ->
                val accent = when (slot) {
                    is RotationSlot.Shift ->
                        templates[slot.templateId]?.colorKey?.palette()?.accent ?: IosBlue

                    RotationSlot.Rest -> IosSecondaryLabel
                    RotationSlot.Leave -> IosOrange
                    null -> IosTertiaryLabel
                }
                val soft = when (slot) {
                    is RotationSlot.Shift ->
                        templates[slot.templateId]?.colorKey?.palette()?.soft ?: IosBlueSoft

                    RotationSlot.Rest -> IosFill
                    RotationSlot.Leave -> IosOrangeSoft
                    null -> Color.Transparent
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(soft)
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "${date.monthValue}/${date.dayOfMonth}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            lineHeight = 10.sp,
                        ),
                        color = IosSecondaryLabel,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = when (slot) {
                            is RotationSlot.Shift ->
                                templates[slot.templateId]?.shortLabel ?: "?"

                            RotationSlot.Rest -> "休"
                            RotationSlot.Leave -> "假"
                            null -> "·"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = accent,
                        maxLines = 1,
                    )
                }
            }
            repeat(7 - week.size) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
        if (weekIndex < (preview.size - 1) / 7) {
            Spacer(Modifier.height(5.dp))
        }
    }
}

@Composable
fun HolidaysScreen(
    today: LocalDate,
    catalog: HolidayCatalog,
    overrides: List<CalendarOverride>,
    importedYears: List<Int>,
    dayContextFor: (LocalDate) -> CalendarDayContext,
    noticeFor: (LocalDate) -> String?,
    onSaveOverride: (LocalDate, CalendarOverrideType, String, String) -> Unit,
    onRemoveOverride: (LocalDate) -> Unit,
    onImportPack: () -> Unit,
    onPrepareTemplate: (Int) -> Unit,
    onRemoveImportedYear: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val yearOptions = remember(catalog, overrides, importedYears, today) {
        (
            catalog.displayYears(today) +
                overrides.map { it.date.year } +
                importedYears
            )
            .distinct()
            .sorted()
    }
    val initialYear = remember(catalog, today) { catalog.defaultDisplayYear(today) }
    var selectedYear by rememberSaveable { mutableIntStateOf(initialYear) }
    if (selectedYear !in yearOptions) {
        selectedYear = yearOptions.first()
    }
    LaunchedEffect(today.year, catalog) {
        if (selectedYear < today.year) {
            selectedYear = catalog.defaultDisplayYear(today)
        }
    }
    val nextYear = yearOptions.firstOrNull { it > selectedYear }
    val nextYearStatus = nextYear?.let { catalog.year(it).status }
    val yearData = catalog.year(selectedYear)
    val upcomingInYear = remember(catalog, today, selectedYear) {
        catalog.upcomingInYear(today, selectedYear)
    }
    val yearOverrides = overrides
        .filter { it.date.year == selectedYear }
        .sortedBy(CalendarOverride::date)

    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editorDate by rememberSaveable { mutableStateOf<String?>(null) }
    var editorType by rememberSaveable { mutableStateOf(CalendarOverrideType.REST.name) }
    var editorLabel by rememberSaveable { mutableStateOf("") }
    var editorNote by rememberSaveable { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var pendingRemovalOverride by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRemovalYear by rememberSaveable { mutableIntStateOf(0) }

    val pickedDate = editorDate?.let { stored ->
        runCatching { LocalDate.parse(stored) }.getOrNull()
    }
    val chosenType = CalendarOverrideType.entries.firstOrNull { it.name == editorType }
        ?: CalendarOverrideType.REST

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("holidays_screen"),
    ) {
        WorkLedgerTopBar(
            title = "日历与节假日",
            subtitle = "按年查看假期，可自建休息与补班日",
            testTag = "holidays_top_bar",
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                yearOptions.forEach { year ->
                    HolidayYearChip(
                        year = year,
                        status = catalog.year(year).status,
                        selected = year == selectedYear,
                        onClick = { selectedYear = year },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = IosOrangeSoft,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = "${selectedYear} 年 · ${yearData.status.label}",
                        modifier = Modifier.testTag("holiday_year_status"),
                        style = MaterialTheme.typography.titleMedium,
                        color = IosLabel,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = yearData.status.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HolidayLegend("官方假期", IosOrange, IosOrangeSoft)
                        HolidayLegend("自定义", IosGreen, IosGreenSoft)
                        HolidayLegend("待公布", IosTertiaryLabel, IosFillSecondary)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            IosSectionHeader(
                text = "近期安排",
                trailing = if (upcomingInYear.isEmpty()) {
                    "暂无"
                } else {
                    "${upcomingInYear.size} 个节点"
                },
            )
            IosGroup {
                if (upcomingInYear.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("holidays_empty")
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                    ) {
                        Text(
                            text = if (selectedYear == today.year) {
                                "今年假期已结束"
                            } else {
                                "${selectedYear} 年暂无可展示的后续节日"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = IosLabel,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when {
                                selectedYear == today.year && nextYear != null ->
            "今年假期已结束，可查看 $nextYear 年安排"
            nextYear != null -> "已过去的假期自动收起，可切换到 $nextYear 年"
            else -> "已过去的假期自动收起，可导入更新包"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                        )
                        if (nextYear != null) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = IosBlueSoft,
                                modifier = Modifier
                                    .testTag("holiday_next_year")
                                    .clickable(role = Role.Button) { selectedYear = nextYear },
                            ) {
                                Text(
                                    text = if (nextYearStatus == HolidayYearStatus.NOT_PUBLISHED) {
                                        "查看 $nextYear 年（待公布）"
                                    } else {
                                        "看 $nextYear 年假期"
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IosBlue,
                                )
                            }
                        }
                    }
                } else {
                    upcomingInYear.forEachIndexed { index, holiday ->
                        HolidayRow(
                            holiday = holiday,
                            isActive = holiday.contains(today),
                            contextFor = dayContextFor,
                        )
                        if (index != upcomingInYear.lastIndex) {
                            IosDivider(startPadding = 16.dp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            IosSectionHeader(
                text = "自定义标记",
                trailing = "${yearOverrides.size} 条",
            )
            IosGroup {
                if (yearOverrides.isEmpty()) {
                    Text(
                        text = "还没有 $selectedYear 年的自定义日期",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("override_empty")
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = IosSecondaryLabel,
                    )
                } else {
                    yearOverrides.forEachIndexed { index, override ->
                        CalendarOverrideRow(
                            override = override,
                            notice = noticeFor(override.date),
                            confirmRemove = pendingRemovalOverride == override.date.toString(),
                            onEdit = {
                                showEditor = true
                                editorDate = override.date.toString()
                                editorType = override.type.name
                                editorLabel = override.label
                                editorNote = override.note
                            },
                            onAskRemove = {
                                pendingRemovalOverride = override.date.toString()
                            },
                            onKeep = {
                                pendingRemovalOverride = null
                            },
                            onRemove = {
                                onRemoveOverride(override.date)
                                pendingRemovalOverride = null
                            },
                        )
                        if (index != yearOverrides.lastIndex) {
                            IosDivider(startPadding = 16.dp)
                        }
                    }
                }
                IosDivider(startPadding = 16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(if (showEditor) "override_cancel_entry" else "override_add")
                        .clickable(
                            role = Role.Button,
                            onClick = {
                                showEditor = !showEditor
                                if (!showEditor) {
                                    editorDate = null
                                    editorLabel = ""
                                    editorNote = ""
                                } else if (editorDate == null) {
                                    editorDate = defaultOverrideDate(
                                        today = today,
                                        selectedYear = selectedYear,
                                    ).toString()
                                }
                            },
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (showEditor) "收起添加面板" else "添加自定义日期",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = IosBlue,
                    )
                    Text(
                        text = if (showEditor) "–" else "+",
                        style = MaterialTheme.typography.titleMedium,
                        color = IosBlue,
                    )
                }
                if (showEditor) {
                    CalendarOverrideEditor(
                        today = today,
                        date = pickedDate ?: today,
                        type = chosenType,
                        label = editorLabel,
                        note = editorNote,
                        notice = pickedDate?.let(noticeFor),
                        onPickDate = { showDatePicker = true },
                        onTypeChange = { editorType = it.name },
                        onLabelChange = { editorLabel = it },
                        onNoteChange = { editorNote = it },
                        onSave = {
                            val target = pickedDate ?: today
                            onSaveOverride(target, chosenType, editorLabel, editorNote)
                            selectedYear = target.year
                            showEditor = false
                            editorDate = null
                            editorLabel = ""
                            editorNote = ""
                        },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            IosSectionHeader(
                text = "本地更新包",
                trailing = if (importedYears.isEmpty()) "未导入" else "${importedYears.size} 年",
            )
            IosGroup {
                HolidayPackActionRow(
                    testTag = "holiday_pack_import",
                    title = "导入更新包 JSON",
            detail = "选择本机文件导入，不会自动下载",
                    action = "选择",
                    onClick = onImportPack,
                )
                IosDivider(startPadding = 16.dp)
                HolidayPackActionRow(
                    testTag = "holiday_pack_template",
                    title = "导出 $selectedYear 年模板",
            detail = "先导出模板，填好日期后再导入",
                    action = "导出",
                    onClick = { onPrepareTemplate(selectedYear) },
                )
                if (importedYears.isNotEmpty()) {
                    IosDivider(startPadding = 16.dp)
                    importedYears.forEach { year ->
                        HolidayPackYearRow(
                            year = year,
                            holidayCount = catalog.entries.count {
                                it.start.year == year && it.source == HolidaySource.IMPORTED
                            },
                            confirmRemove = pendingRemovalYear == year,
                            onAskRemove = { pendingRemovalYear = year },
                            onKeep = { pendingRemovalYear = 0 },
                            onRemove = {
                                onRemoveImportedYear(year)
                                pendingRemovalYear = 0
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
            text = "内置假期依据已公布安排，未公布年份只列节日",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelSmall,
                color = IosTertiaryLabel,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showDatePicker) {
        LedgerCalendarDatePickerDialog(
            initialDate = pickedDate ?: today,
            today = today,
            title = "选择自定义日期",
            testTag = "override_date_picker",
            confirmTag = "override_date_confirm",
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                editorDate = picked.toString()
                selectedYear = picked.year
                showDatePicker = false
            },
        )
    }
}

/**
 * 在某个年度添加自定义日期时，沿用今天的月日作为起点，
 * 避免用户正在看下一年却被默认带回今年。短月份会收敛到月末。
 */
internal fun defaultOverrideDate(today: LocalDate, selectedYear: Int): LocalDate {
    val month = YearMonth.of(selectedYear, today.monthValue)
    return month.atDay(minOf(today.dayOfMonth, month.lengthOfMonth()))
}

@Composable
private fun HolidayYearChip(
    year: Int,
    status: HolidayYearStatus,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(104.dp)
            .testTag("holiday_year_$year")
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(WorkLedgerTokens.CardRadius),
        color = if (selected) IosBlueSoft else ElevatedBackground,
        contentColor = if (selected) IosBlue else IosSecondaryLabel,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = "$year",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) IosBlue else IosLabel,
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) IosBlue else IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HolidayLegend(
    label: String,
    accent: Color,
    soft: Color,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(soft, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(accent, CircleShape),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
        )
    }
}

@Composable
private fun CalendarOverrideRow(
    override: CalendarOverride,
    notice: String?,
    confirmRemove: Boolean,
    onEdit: () -> Unit,
    onAskRemove: () -> Unit,
    onKeep: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("override_${override.date}")
            .clickable(role = Role.Button, onClick = onEdit)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${override.date.monthValue}月${override.date.dayOfMonth}日 · " +
                        weekdayName(override.date),
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosLabel,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = override.displayName +
                        if (override.note.isNotBlank()) " · ${override.note}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
            Text(
                text = override.type.shortLabel,
                modifier = Modifier
                    .background(
                        if (override.type.forcesWorkday) IosBlueSoft else IosGreenSoft,
                        CircleShape,
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (override.type.forcesWorkday) IosBlue else IosGreen,
            )
        }
        if (notice != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = notice,
                style = MaterialTheme.typography.labelSmall,
                color = IosOrange,
            )
        }
        if (confirmRemove) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "移除这条自定义标记？",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = IosLabel,
                )
                TextButton(
                    onClick = onKeep,
                    modifier = Modifier.testTag("override_keep_${override.date}"),
                ) {
                    Text(text = "保留", style = MaterialTheme.typography.labelLarge, color = IosBlue)
                }
                TextButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("override_remove_${override.date}"),
                ) {
                    Text(text = "移除", style = MaterialTheme.typography.labelLarge, color = IosRed)
                }
            }
        } else {
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onAskRemove,
                modifier = Modifier
                    .testTag("override_ask_remove_${override.date}")
                    .padding(start = 0.dp),
            ) {
                Text(
                    text = "移除标记",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosSecondaryLabel,
                )
            }
        }
    }
}

@Composable
private fun CalendarOverrideEditor(
    today: LocalDate,
    date: LocalDate,
    type: CalendarOverrideType,
    label: String,
    note: String,
    notice: String?,
    onPickDate: () -> Unit,
    onTypeChange: (CalendarOverrideType) -> Unit,
    onLabelChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("override_editor")
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(IosFillSecondary, RoundedCornerShape(14.dp))
                    .testTag("override_date_field")
                    .clickable(role = Role.Button, onClick = onPickDate)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "${date.year}年${date.monthValue}月${date.dayOfMonth}日",
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosLabel,
                )
                Text(
                    text = weekdayName(date) + if (date == today) " · 今天" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CalendarOverrideType.entries.forEach { option ->
                val selected = option == type
                Surface(
                    modifier = Modifier
                        .testTag("override_type_${option.name}")
                        .clickable(role = Role.Button) { onTypeChange(option) }
                        .semantics { this.selected = option == type },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                        if (option.forcesWorkday) IosBlueSoft else IosGreenSoft
                    } else {
                        IosFillSecondary
                    },
                ) {
                    Text(
                        text = option.label,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = when {
                            selected && option.forcesWorkday -> IosBlue
                            selected -> IosGreen
                            else -> IosSecondaryLabel
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = label,
            onValueChange = onLabelChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("override_label_field"),
            label = { Text(text = "名称（可选）") },
            placeholder = { Text(text = type.label) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            shape = RoundedCornerShape(14.dp),
            colors = templateTextFieldColors(),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = note,
            onValueChange = onNoteChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("override_note_field"),
            label = { Text(text = "备注（可选）") },
            placeholder = { Text(text = "司庆放假、月底补班") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            shape = RoundedCornerShape(14.dp),
            colors = templateTextFieldColors(),
        )
        if (notice != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = notice,
                style = MaterialTheme.typography.labelSmall,
                color = IosOrange,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "同一日期重复保存会直接替换",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = IosTertiaryLabel,
            )
            TextButton(
                onClick = onSave,
                modifier = Modifier.testTag("override_save"),
            ) {
                Text(
                    text = "保存标记",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = IosBlue,
                )
            }
        }
    }
}

@Composable
private fun HolidayPackActionRow(
    testTag: String,
    title: String,
    detail: String,
    action: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
        }
        Text(
            text = action,
            style = MaterialTheme.typography.labelLarge,
            color = IosBlue,
        )
    }
}

@Composable
private fun HolidayPackYearRow(
    year: Int,
    holidayCount: Int,
    confirmRemove: Boolean,
    onAskRemove: () -> Unit,
    onKeep: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("holiday_pack_year_$year")
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$year 年更新包",
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosLabel,
                )
                Text(
                    text = "$holidayCount 条节假日安排",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
            if (!confirmRemove) {
                TextButton(
                    onClick = onAskRemove,
                    modifier = Modifier.testTag("holiday_pack_remove_$year"),
                ) {
                    Text(
                        text = "移除",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosSecondaryLabel,
                    )
                }
            }
        }
        if (confirmRemove) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "移除后该年份回到待公布状态",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
                TextButton(
                    onClick = onKeep,
                    modifier = Modifier.testTag("holiday_pack_keep_$year"),
                ) {
                    Text(text = "保留", style = MaterialTheme.typography.labelLarge, color = IosBlue)
                }
                TextButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("holiday_pack_confirm_$year"),
                ) {
                    Text(text = "确认移除", style = MaterialTheme.typography.labelLarge, color = IosRed)
                }
            }
        }
    }
}

@Composable
private fun HolidayRow(
    holiday: ChinaHoliday,
    isActive: Boolean,
    contextFor: (LocalDate) -> CalendarDayContext,
) {
    val days = ChronoUnit.DAYS.between(holiday.start, holiday.end).toInt() + 1
    val customCount = (0L..days.toLong() - 1L)
        .map { holiday.start.plusDays(it) }
        .count { contextFor(it).mark.level == CalendarMarkLevel.CUSTOM }
    val badge = when {
        !holiday.isConfirmed -> "待公布"
        isActive -> "放假中 · $days 天"
        else -> "$days 天"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("holiday_${holiday.start}")
            .heightIn(min = 64.dp)
            .padding(horizontal = WorkLedgerTokens.CardPadding, vertical = 11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(7.dp)
                .background(
                    if (holiday.isConfirmed) IosOrange else IosTertiaryLabel,
                    CircleShape,
                ),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = holiday.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosLabel,
                )
                if (holiday.source == HolidaySource.IMPORTED) {
                    Text(
                        text = "更新包",
                        modifier = Modifier
                            .background(IosBlueSoft, CircleShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = IosBlue,
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = badge,
                    modifier = Modifier
                        .background(IosOrangeSoft, CircleShape)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = IosOrange,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (holiday.start == holiday.end) {
                    formatHolidayDate(holiday.start)
                } else {
                    "${formatHolidayDate(holiday.start)} – ${formatHolidayDate(holiday.end)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
            when {
                holiday.makeupWorkdays.isNotEmpty() && holiday.isConfirmed -> {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "调休上班：${
                            holiday.makeupWorkdays.sorted().joinToString("、") {
                                "${it.monthValue}月${it.dayOfMonth}日"
                            }
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = IosBlue,
                    )
                }
            }
            if (customCount > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "这段区间里有 $customCount 天被自定义标记覆盖",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosGreen,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FutureDaySheet(
    date: LocalDate,
    slot: RotationSlot?,
    template: ShiftTemplate?,
    dayContext: CalendarDayContext? = null,
    notice: String? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val holiday = dayContext?.holiday ?: ChinaHolidays.holidayFor(date)
    val makeupWorkday = dayContext?.makeupWorkday ?: ChinaHolidays.isMakeupWorkday(date)
    val customMark = dayContext?.mark?.takeIf { it.level == CalendarMarkLevel.CUSTOM }
    val accent = when (slot) {
        is RotationSlot.Shift -> template?.colorKey?.palette()?.accent ?: IosBlue
        RotationSlot.Rest -> IosSecondaryLabel
        RotationSlot.Leave -> IosOrange
        null -> IosBlue
    }
    val soft = when (slot) {
        is RotationSlot.Shift -> template?.colorKey?.palette()?.soft ?: IosBlueSoft
        RotationSlot.Rest -> IosFill
        RotationSlot.Leave -> IosOrangeSoft
        null -> IosBlueSoft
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
                .testTag("future_plan_sheet")
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${date.monthValue}月${date.dayOfMonth}日",
                        style = MaterialTheme.typography.headlineLarge,
                        color = IosLabel,
                    )
                    Text(
                        text = "${date.year}年 · ${weekdayName(date)} · 未来日期",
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
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = soft,
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 17.dp)) {
                    Text(
                        text = "轮班计划",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosSecondaryLabel,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = when (slot) {
                                is RotationSlot.Shift -> template?.name ?: "未命名班次"
                                RotationSlot.Rest -> "休息"
                                RotationSlot.Leave -> "请假"
                                null -> "暂无安排"
                            },
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.headlineMedium,
                            color = accent,
                        )
                        if (slot is RotationSlot.Shift && template != null) {
                            Text(
                                text = template.shortLabel,
                                modifier = Modifier
                                    .background(
                                        ElevatedBackground.copy(alpha = 0.72f),
                                        CircleShape,
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                            )
                        }
                    }
                    val detail = when (slot) {
                        is RotationSlot.Shift -> template?.let {
                            val calculation = it.calculation
                            buildString {
                                append(WorkLedgerMath.formatMinuteOfDay(it.startMinuteOfDay))
                                append(" – ")
                                append(WorkLedgerMath.formatMinuteOfDay(it.endMinuteOfDay))
                                if (calculation?.crossesMidnight == true) append(" · 次日")
                                append(" · 净 ")
                                append(
                                    WorkLedgerMath.formatHoursWithUnit(
                                        calculation?.roundedMinutes ?: 0,
                                    ),
                                )
                            }
                        } ?: "该模板已不存在"

            RotationSlot.Rest -> "按轮班周期安排休息，不计工时"
            RotationSlot.Leave -> "按轮班周期安排请假，不计工时"
            null -> "设置轮班周期后，可提前看到未来班次"
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (customMark != null || holiday != null || makeupWorkday) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IosOrangeSoft, RoundedCornerShape(15.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(
                                if (customMark != null) IosGreen else IosOrange,
                                CircleShape,
                            ),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            customMark != null -> "自定义${customMark.title}"
                            holiday?.isConfirmed == true -> "${holiday.name} 假期"
                            holiday != null -> "${holiday.name} · 放假待公布"
                            else -> "调休上班日"
                        },
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = IosLabel,
                    )
                    Text(
                        text = when {
                            customMark != null -> "自定义"
                            holiday?.isConfirmed == false -> "待公布"
                            else -> "日历提示"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (customMark != null) IosGreen else IosOrange,
                    )
                }
            }

            if (notice != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = notice,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("future_plan_notice"),
                    style = MaterialTheme.typography.labelSmall,
                    color = IosBlue,
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
            text = "未来日期不能保存实际工时，到当天再确认",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = IosTertiaryLabel,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            IosPrimaryButton(
                label = "知道了",
                onClick = onDismiss,
                modifier = Modifier.testTag("future_plan_dismiss"),
            )
        }
    }
}

@Composable
internal fun LedgerCalendarDatePickerDialog(
    initialDate: LocalDate,
    today: LocalDate,
    title: String = "选择周期起点",
    testTag: String = "rotation_date_picker",
    confirmTag: String = "rotation_date_confirm",
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    var visibleMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
    var selectedDate by remember { mutableStateOf(initialDate) }
    val leadingBlanks = visibleMonth.atDay(1).dayOfWeek.value - 1
    val totalCells = ((leadingBlanks + visibleMonth.lengthOfMonth() + 6) / 7) * 7
    val weekdays = listOf("一", "二", "三", "四", "五", "六", "日")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag(testTag),
            shape = RoundedCornerShape(24.dp),
            color = ElevatedBackground,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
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
                    TextButton(onClick = onDismiss) {
                        Text("取消", color = IosBlue)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CalendarArrow("‹", "上个月") {
                        visibleMonth = visibleMonth.minusMonths(1)
                    }
                    Text(
                        text = "${visibleMonth.year}年 ${visibleMonth.monthValue}月",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        color = IosLabel,
                        textAlign = TextAlign.Center,
                    )
                    CalendarArrow("›", "下个月") {
                        visibleMonth = visibleMonth.plusMonths(1)
                    }
                }
                Spacer(Modifier.height(9.dp))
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
                            if (dayNumber in 1..visibleMonth.lengthOfMonth()) {
                                val date = visibleMonth.atDay(dayNumber)
                                val selected = date == selectedDate
                                val isToday = date == today
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                selected -> IosBlue
                                                isToday -> IosBlueSoft
                                                else -> Color.Transparent
                                            },
                                        )
                                        .clickable(
                                            role = Role.RadioButton,
                                            onClickLabel = "${date.monthValue}月${
                                                date.dayOfMonth
                                            }日",
                                        ) { selectedDate = date },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = dayNumber.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = when {
                                            selected -> Color.White
                                            isToday -> IosBlue
                                            else -> IosLabel
                                        },
                                    )
                                }
                            } else {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            visibleMonth = YearMonth.from(today)
                            selectedDate = today
                        },
                    ) {
                        Text("今天", color = IosBlue)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${selectedDate.year}年${selectedDate.monthValue}月${
                            selectedDate.dayOfMonth
                        }日",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
                Spacer(Modifier.height(8.dp))
                IosPrimaryButton(
                    label = "使用这一天",
                    onClick = { onConfirm(selectedDate) },
                    modifier = Modifier.testTag(confirmTag),
                )
            }
        }
    }
}

@Composable
private fun CalendarArrow(
    symbol: String,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(IosFill)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.headlineMedium,
            color = IosBlue,
        )
    }
}

private enum class TemplateTimeField {
    START,
    END,
}

private fun weekdayName(date: LocalDate): String =
    date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.CHINA)

/** 轮班页的工作日说明：把「只在工作日推进」这条规则讲清楚。 */
private fun rotationWorkdayExplanation(workdays: Set<java.time.DayOfWeek>): String {
    if (workdays.isEmpty()) return "未设置工作日，轮班按自然日循环"
    val order = listOf(
        java.time.DayOfWeek.MONDAY,
        java.time.DayOfWeek.TUESDAY,
        java.time.DayOfWeek.WEDNESDAY,
        java.time.DayOfWeek.THURSDAY,
        java.time.DayOfWeek.FRIDAY,
        java.time.DayOfWeek.SATURDAY,
        java.time.DayOfWeek.SUNDAY,
    )
    val labels = mapOf(
        java.time.DayOfWeek.MONDAY to "一",
        java.time.DayOfWeek.TUESDAY to "二",
        java.time.DayOfWeek.WEDNESDAY to "三",
        java.time.DayOfWeek.THURSDAY to "四",
        java.time.DayOfWeek.FRIDAY to "五",
        java.time.DayOfWeek.SATURDAY to "六",
        java.time.DayOfWeek.SUNDAY to "日",
    )
    val sorted = order.filter { it in workdays }
    val isStandardWeek = sorted.size == 5 && sorted == order.take(5)
    val dayText = if (isStandardWeek) {
        "周一至周五"
    } else {
        "周" + sorted.joinToString("、周") { labels.getValue(it) }
    }
    return "轮班只在${dayText}推进，周末与休息日不占班次"
}

private fun formatHolidayDate(date: LocalDate): String =
    "${date.year}年${date.monthValue}月${date.dayOfMonth}日 ${
        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.CHINA)
    }"
