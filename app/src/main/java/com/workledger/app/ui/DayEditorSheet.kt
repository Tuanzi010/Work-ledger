package com.workledger.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.workledger.app.domain.DayDraft
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.DayIncome
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.LeavePortion
import com.workledger.app.domain.LeaveType
import com.workledger.app.domain.OvertimeMode
import com.workledger.app.domain.RotationSlot
import com.workledger.app.domain.RecordTemplate
import com.workledger.app.domain.RecordTemplateManagement
import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.SurfaceOpacity
import com.workledger.app.domain.TimeEntryMode
import com.workledger.app.domain.TodaySuggestion
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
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
import com.workledger.app.ui.theme.LocalLedgerDarkTheme
import com.workledger.app.ui.theme.LocalReduceMotion
import com.workledger.app.ui.theme.WorkLedgerMotion
import com.workledger.app.ui.theme.motionTween
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayEditorSheet(
    date: LocalDate,
    existing: WorkDay?,
    copyCandidate: WorkDay?,
    settings: UserSettings,
    templates: List<ShiftTemplate>,
    recordTemplates: List<RecordTemplate> = emptyList(),
    plannedSlot: RotationSlot?,
    holidayPayMultiplierBp: Int? =
        settings.holidayPay.effectiveMultiplier(date),
    scheduledWorkdayOverrides: Map<LocalDate, Boolean> = emptyMap(),
    isToday: Boolean,
    quickPrefillSource: WorkDay? = null,
    suggestion: TodaySuggestion? = null,
    isSaving: Boolean = false,
    /** 被编辑那天所属工资周期的全部记录；阈值档必须靠它算剩余池子。 */
    cycleRecords: List<WorkDay> = emptyList(),
    /** 真实今天。「已发生」过滤的基准永远是它，不是被编辑那天。 */
    today: LocalDate = LocalDate.now(),
    /** 与收入计算同源的节假日倍率表；它的键决定哪些日期不进池。 */
    holidayPayMultipliers: Map<LocalDate, Int> = settings.holidayPayMultipliers(),
    onSelectDate: ((LocalDate) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (DayDraft) -> Unit,
    onSaveRecordTemplate: (RecordTemplate) -> Unit = {},
    onDelete: (LocalDate) -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val glassProgress = rememberLiquidGlassProgress()
    val glassIntensity = rememberLiquidGlassIntensity()
    val standardGlass = LocalLiquidGlassRenderQuality.current ==
        LiquidGlassRenderQuality.STANDARD
    val darkTheme = LocalLedgerDarkTheme.current
    val configuredSheetOpacity = SurfaceOpacity.normalize(
        settings.sheetBackgroundOpacityPercent,
    ) / 100f
    val sheetSurfaceOpacity =
        1f - (1f - configuredSheetOpacity) * glassProgress
    val plannedTemplate = (plannedSlot as? RotationSlot.Shift)
        ?.let { slot -> templates.firstOrNull { it.id == slot.templateId } }
    val existingTemplate = existing?.shiftTemplateId
        ?.let { id -> templates.firstOrNull { it.id == id } }
    val seed = existing ?: quickPrefillSource
    val seedTemplate = quickPrefillSource?.shiftTemplateId
        ?.takeIf { existing == null }
        ?.let { id -> templates.firstOrNull { it.id == id } }
    val initialTemplate = when {
        existing != null -> existingTemplate
        seedTemplate != null -> seedTemplate
        else -> plannedTemplate
    }
    val initialStartMinute = existing?.startMinuteOfDay
        ?: quickPrefillSource?.startMinuteOfDay
        ?: initialTemplate?.startMinuteOfDay
        ?: DEFAULT_START_MINUTE
    val initialBreakMinutes = existing?.breakMinutes
        ?: quickPrefillSource?.breakMinutes
        ?: initialTemplate?.breakMinutes
        ?: defaultBreakMinutes(settings)
    val initialEndMinute = existing?.endMinuteOfDay
        ?: quickPrefillSource?.endMinuteOfDay
        ?: initialTemplate?.endMinuteOfDay
        ?: defaultEndMinute(
            startMinuteOfDay = initialStartMinute,
            workMinutes = settings.standardMinutes,
            breakMinutes = initialBreakMinutes,
        )
    var status by rememberSaveable(date.toString()) {
        mutableStateOf(
            seed?.status ?: when (plannedSlot) {
                RotationSlot.Rest -> DayStatus.REST
                RotationSlot.Leave -> DayStatus.LEAVE
                else -> DayStatus.WORKING
            },
        )
    }
    var shift by rememberSaveable(date.toString()) {
        mutableStateOf(
            seed?.shift ?: when {
                initialTemplate?.calculation?.crossesMidnight == true -> ShiftType.NIGHT
                else -> settings.defaultShift
            },
        )
    }
    var totalMinutes by rememberSaveable(date.toString()) {
        mutableIntStateOf(
            seed?.totalMinutes
                ?: initialTemplate?.calculation?.roundedMinutes
                ?: settings.standardMinutes,
        )
    }
    var entryMode by rememberSaveable(date.toString()) {
        mutableStateOf(
            seed?.timeEntryMode
                ?: if (initialTemplate != null) {
                    TimeEntryMode.CLOCK
                } else {
                    settings.defaultTimeEntryMode
                },
        )
    }
    var startMinuteOfDay by rememberSaveable(date.toString()) {
        mutableIntStateOf(initialStartMinute)
    }
    var endMinuteOfDay by rememberSaveable(date.toString()) {
        mutableIntStateOf(initialEndMinute)
    }
    var breakMinutes by rememberSaveable(date.toString()) {
        mutableIntStateOf(initialBreakMinutes)
    }
    var timeRoundingMinutes by rememberSaveable(date.toString()) {
        mutableIntStateOf(
            seed?.timeRoundingMinutes
                ?.takeIf { it in WorkLedgerMath.supportedTimeRounding }
                ?: initialTemplate?.timeRoundingMinutes
                    ?.takeIf { it in WorkLedgerMath.supportedTimeRounding }
                ?: settings.timeRoundingMinutes
                    .takeIf { it in WorkLedgerMath.supportedTimeRounding }
                ?: 5,
        )
    }
    val overtimePresets = listOf(0, 30, 60, 90, 120, 180)
    val initialOvertimeChoice = seed?.overtimeMinutes
    var overtimeChoice by rememberSaveable(date.toString()) {
        mutableStateOf(initialOvertimeChoice)
    }
    var overtimeChoiceExplicit by rememberSaveable(date.toString()) {
        mutableStateOf(existing?.status == DayStatus.WORKING)
    }
    var customOvertimeExpanded by rememberSaveable(date.toString()) {
        mutableStateOf(
            initialOvertimeChoice != null &&
                initialOvertimeChoice !in overtimePresets,
        )
    }
    var customOvertimeText by rememberSaveable(date.toString()) {
        mutableStateOf(
            initialOvertimeChoice
                ?.takeIf { it !in overtimePresets }
                ?.let(WorkLedgerMath::formatHours)
                .orEmpty(),
        )
    }
    var leaveType by rememberSaveable(date.toString()) {
        mutableStateOf(
            seed?.leaveType?.takeIf { seed.status == DayStatus.LEAVE }
                ?: if (seed?.status == DayStatus.LEAVE) LeaveType.ANNUAL else null,
        )
    }
    var leavePortion by rememberSaveable(date.toString()) {
        mutableStateOf(
            seed?.leavePortion
                ?.takeIf { seed.status == DayStatus.LEAVE }
                ?: LeavePortion.FULL,
        )
    }
    var leavePaid by rememberSaveable(date.toString()) {
        mutableStateOf(
            seed?.leavePaid == true && seed.status == DayStatus.LEAVE,
        )
    }
    var note by rememberSaveable(date.toString()) {
        mutableStateOf(existing?.note.orEmpty())
    }
    var selectedTemplateId by rememberSaveable(date.toString()) {
        mutableStateOf(seed?.shiftTemplateId ?: initialTemplate?.id)
    }
    var selectedRecordTemplateId by rememberSaveable(date.toString()) {
        mutableStateOf<String?>(null)
    }
    var showRecordTemplateNameDialog by rememberSaveable(date.toString()) {
        mutableStateOf(false)
    }
    val activeRecordTemplates = RecordTemplateManagement.active(recordTemplates)
    LaunchedEffect(settings.recordTemplatesEnabled) {
        if (!settings.recordTemplatesEnabled) {
            showRecordTemplateNameDialog = false
        }
    }
    var showMore by rememberSaveable(date.toString()) {
        mutableStateOf(
            existing != null &&
                (existing.note.isNotBlank() || existing.overtimeMinutes != null),
        )
    }
    var showDeleteConfirmation by rememberSaveable(date.toString()) {
        mutableStateOf(false)
    }
    var suggestionIgnored by rememberSaveable(date.toString()) {
        mutableStateOf(false)
    }
    var temporaryExpanded by rememberSaveable(
        date.toString(),
        settings.dayEditorPresentation,
    ) {
        mutableStateOf(
            settings.dayEditorPresentation == DayEditorPresentation.FULL,
        )
    }
    val sheetHeightFraction by animateFloatAsState(
        targetValue = if (temporaryExpanded) {
            EDITOR_FULL_HEIGHT_FRACTION
        } else {
            EDITOR_HALF_HEIGHT_FRACTION
        },
        animationSpec = motionTween(
            durationMillis = WorkLedgerMotion.StandardMillis,
            reduceMotion = reduceMotion,
        ),
        label = "day-editor-height",
    )
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = ::shouldAcceptDayEditorSheetValue,
    )
    val contentScrollState = rememberScrollState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val working = status == DayStatus.WORKING
    val timedCalculation = if (working && entryMode == TimeEntryMode.CLOCK) {
        WorkLedgerMath.calculateTimedWork(
            startMinuteOfDay = startMinuteOfDay,
            endMinuteOfDay = endMinuteOfDay,
            breakMinutes = breakMinutes,
            timeRoundingMinutes = timeRoundingMinutes,
        )
    } else {
        null
    }
    val effectiveTotalMinutes = if (entryMode == TimeEntryMode.CLOCK) {
        timedCalculation?.roundedMinutes ?: 0
    } else {
        totalMinutes
    }
    val parsedCustomOvertimeMinutes =
        WorkLedgerMath.parseDurationHoursToMinutes(customOvertimeText)
    val overtimeSelectionValid = !customOvertimeExpanded ||
        (
            parsedCustomOvertimeMinutes != null &&
                parsedCustomOvertimeMinutes in 0..effectiveTotalMinutes
            )
    val canSave = (
        !working || when (entryMode) {
            TimeEntryMode.DURATION -> totalMinutes > 0
            TimeEntryMode.CLOCK ->
                timedCalculation != null && timedCalculation.roundedMinutes > 0
        }
        ) && overtimeSelectionValid
    val cycle = settings.payCycleContaining(date)
    val scheduledWorkday = scheduledWorkdayOverrides[date]
        ?: (date.dayOfWeek in settings.workdays)
    val cyclePlannedDays = WorkLedgerMath.plannedDays(
        start = cycle.start,
        end = cycle.end,
        workdays = settings.workdays,
        scheduledWorkdayOverrides = scheduledWorkdayOverrides,
    )
    // 编辑中的草稿：周期内其余天是确定的，只有当天是草稿。
    // 先拿「其余天」算出池子剩余，再用剩余额度估当天，
    // 否则预览金额与保存后的实际金额必然不同。
    val othersAllocation = WorkLedgerMath.cycleOvertimeAllocation(
        days = cycleRecords.filterNot { it.date == date },
        settings = settings,
        cycle = cycle,
        holidayPayMultipliers = holidayPayMultipliers,
        scheduledWorkdayOverrides = scheduledWorkdayOverrides,
        asOf = today,
    )
    val overtimeThreshold = othersAllocation?.thresholdMinutes ?: 0
    val poolRemainingMinutes = othersAllocation?.poolRemainingMinutes ?: 0
    val isHolidayDraft = holidayPayMultiplierBp != null
    val draftEntersPool = othersAllocation != null &&
        !isHolidayDraft &&
        !date.isAfter(today) &&
        (scheduledWorkday || settings.overtimeRestDaysCountTowardThreshold)
    val draftAllocation = when {
        othersAllocation == null -> null
        settings.overtimeMode == OvertimeMode.MANUAL -> {
            // 纯手动：未手填一律按 0 加班，不能退回自动推算。
            val total = effectiveTotalMinutes.coerceAtLeast(0)
            val overtime = (overtimeChoice ?: 0).coerceIn(0, total)
            (total - overtime) to overtime
        }
        !draftEntersPool -> null
        overtimeChoice != null -> null
        else -> {
            val total = effectiveTotalMinutes.coerceAtLeast(0)
            val regular = minOf(total, poolRemainingMinutes)
            regular to (total - regular)
        }
    }
    val effectiveHourlyRate = if (overtimeThreshold > 0) {
        WorkLedgerMath.thresholdDerivedHourlyRateCents(settings, overtimeThreshold)
    } else {
        WorkLedgerMath.derivedHourlyRateCents(
            settings = settings,
            plannedDays = cyclePlannedDays,
        )
    }
    val previewByCycle = othersAllocation != null
    val previewThresholdCaption = if (previewByCycle) {
        if (settings.overtimeMode == OvertimeMode.MANUAL) {
            "纯手动口径：未手填的日子按 0 加班汇总"
        } else {
            "按本周期剩余阈值 " +
                WorkLedgerMath.formatHoursWithUnit(poolRemainingMinutes) +
                " 估算，保存后可能随周期内其他记录变化"
        }
    } else {
        null
    }
    val incomePreview = when {
        working && effectiveTotalMinutes > 0 && settings.hasIncomeConfigured ->
            WorkLedgerMath.calculateDayIncomeForSettings(
                day = WorkDay(
                    date = date,
                    status = status,
                    shift = shift,
                    totalMinutes = effectiveTotalMinutes,
                    regularMinutes = null,
                    overtimeMinutes = overtimeChoice,
                ),
                settings = settings,
                plannedDayCount = cyclePlannedDays,
                holidayPayMultiplierBp = holidayPayMultiplierBp,
                isScheduledWorkday = scheduledWorkday,
                allocation = draftAllocation,
                overtimeThresholdMinutes = overtimeThreshold,
            )

        status == DayStatus.LEAVE &&
            leavePaid &&
            settings.hasIncomeConfigured ->
            WorkLedgerMath.calculateDayIncomeForSettings(
                day = WorkDay(
                    date = date,
                    status = DayStatus.LEAVE,
                    shift = shift,
                    totalMinutes = 0,
                    regularMinutes = null,
                    overtimeMinutes = null,
                    leaveType = leaveType,
                    leavePortion = leavePortion,
                    leavePaid = true,
                ),
                settings = settings,
                plannedDayCount = cyclePlannedDays,
                holidayPayMultiplierBp = holidayPayMultiplierBp,
                isScheduledWorkday = scheduledWorkday,
            )

        else -> null
    }
    fun clampOvertime(nextTotal: Int) {
        val current = overtimeChoice ?: return
        val clamped = current.coerceIn(0, nextTotal)
        if (clamped == current) return
        overtimeChoice = clamped
        if (customOvertimeExpanded) {
            customOvertimeText = WorkLedgerMath.formatHours(clamped)
        }
    }

    fun selectOvertime(next: Int?) {
        overtimeChoice = next
        overtimeChoiceExplicit = true
        customOvertimeExpanded = false
    }

    fun openCustomOvertime() {
        val initial = (overtimeChoice ?: 0)
            .coerceIn(0, effectiveTotalMinutes)
        overtimeChoice = initial
        overtimeChoiceExplicit = true
        customOvertimeExpanded = true
        customOvertimeText = WorkLedgerMath.formatHours(initial)
    }

    fun updateCustomOvertime(next: String) {
        customOvertimeText = next.take(8)
        overtimeChoiceExplicit = true
        val parsed = WorkLedgerMath.parseDurationHoursToMinutes(customOvertimeText)
        if (parsed != null && parsed <= effectiveTotalMinutes) {
            overtimeChoice = parsed
        }
    }

    fun setTotal(next: Int) {
        totalMinutes = next.coerceIn(0, WorkLedgerMath.MAX_DAY_MINUTES)
        clampOvertime(totalMinutes)
    }

    fun applyClockTimes(nextStart: Int, nextEnd: Int) {
        startMinuteOfDay = nextStart.coerceIn(0, WorkLedgerMath.MINUTES_PER_DAY - 1)
        endMinuteOfDay = nextEnd.coerceIn(0, WorkLedgerMath.MINUTES_PER_DAY - 1)
        if (endMinuteOfDay < startMinuteOfDay) {
            shift = ShiftType.NIGHT
        }
        val nextTotal = WorkLedgerMath.calculateTimedWork(
            startMinuteOfDay = startMinuteOfDay,
            endMinuteOfDay = endMinuteOfDay,
            breakMinutes = breakMinutes,
            timeRoundingMinutes = timeRoundingMinutes,
        )?.roundedMinutes ?: 0
        clampOvertime(nextTotal)
    }

    fun applyTemplate(template: ShiftTemplate?) {
        selectedTemplateId = template?.id
        if (template == null) return
        startMinuteOfDay = template.startMinuteOfDay
        endMinuteOfDay = template.endMinuteOfDay
        breakMinutes = template.breakMinutes
        timeRoundingMinutes = template.timeRoundingMinutes
        if (template.calculation?.crossesMidnight == true) {
            shift = ShiftType.NIGHT
        }
        entryMode = TimeEntryMode.CLOCK
        val nextTotal = template.calculation?.roundedMinutes ?: 0
        setTotal(nextTotal)
    }

    fun chooseEntryMode(next: TimeEntryMode) {
        if (next == entryMode) return
        if (next == TimeEntryMode.CLOCK) {
            val targetSpan = (effectiveTotalMinutes + breakMinutes)
                .coerceIn(1, WorkLedgerMath.MINUTES_PER_DAY - 1)
            var targetEnd = (startMinuteOfDay + targetSpan) % WorkLedgerMath.MINUTES_PER_DAY
            if (targetEnd == startMinuteOfDay) {
                targetEnd = (startMinuteOfDay + 1) % WorkLedgerMath.MINUTES_PER_DAY
            }
            applyClockTimes(startMinuteOfDay, targetEnd)
        } else {
            timedCalculation?.let { setTotal(it.roundedMinutes) }
        }
        entryMode = next
    }

    fun chooseStatus(next: DayStatus) {
        status = next
        if (next == DayStatus.WORKING && totalMinutes <= 0) {
            setTotal(settings.standardMinutes)
        }
        if (next == DayStatus.LEAVE) {
            if (leaveType == null) leaveType = LeaveType.ANNUAL
        } else {
            leaveType = null
            leavePaid = false
        }
    }

    fun copyPrevious() {
        val source = copyCandidate ?: return
        status = source.status
        shift = source.shift
        setTotal(source.totalMinutes)
        entryMode = source.timeEntryMode
        if (source.hasClockTimes) {
            startMinuteOfDay = source.startMinuteOfDay ?: DEFAULT_START_MINUTE
            endMinuteOfDay = source.endMinuteOfDay ?: defaultEndMinute(
                startMinuteOfDay = startMinuteOfDay,
                workMinutes = source.totalMinutes,
                breakMinutes = source.breakMinutes ?: 0,
            )
            breakMinutes = source.breakMinutes ?: 0
            timeRoundingMinutes = source.timeRoundingMinutes
                ?.takeIf { it in WorkLedgerMath.supportedTimeRounding }
                ?: settings.timeRoundingMinutes
        }
        overtimeChoice = source.overtimeMinutes
        overtimeChoiceExplicit = true
        customOvertimeExpanded = source.overtimeMinutes != null &&
            source.overtimeMinutes !in overtimePresets
        customOvertimeText = source.overtimeMinutes
            ?.takeIf { customOvertimeExpanded }
            ?.let(WorkLedgerMath::formatHours)
            .orEmpty()
        leaveType = source.leaveType
            ?.takeIf { source.status == DayStatus.LEAVE }
            ?: if (source.status == DayStatus.LEAVE) LeaveType.ANNUAL else null
        leavePortion = source.leavePortion
        leavePaid = source.leavePaid && source.status == DayStatus.LEAVE
        selectedTemplateId = source.shiftTemplateId
            ?.takeIf { id -> templates.any { it.id == id } }
        note = ""
    }

    fun applyRecordTemplate(template: RecordTemplate) {
        selectedRecordTemplateId = template.id
        status = template.status
        shift = template.shift
        entryMode = if (
            template.startMinuteOfDay != null &&
            template.endMinuteOfDay != null
        ) {
            TimeEntryMode.CLOCK
        } else {
            TimeEntryMode.DURATION
        }
        totalMinutes = template.totalMinutes
            .coerceIn(0, WorkLedgerMath.MAX_DAY_MINUTES)
        if (entryMode == TimeEntryMode.CLOCK) {
            startMinuteOfDay = template.startMinuteOfDay
                ?.coerceIn(0, WorkLedgerMath.MINUTES_PER_DAY - 1)
                ?: DEFAULT_START_MINUTE
            endMinuteOfDay = template.endMinuteOfDay
                ?.coerceIn(0, WorkLedgerMath.MINUTES_PER_DAY - 1)
                ?: startMinuteOfDay
            breakMinutes = template.breakMinutes
                ?.coerceIn(0, WorkLedgerMath.MAX_DAY_MINUTES)
                ?: 0
            timeRoundingMinutes = template.timeRoundingMinutes
                ?.takeIf { it in WorkLedgerMath.supportedTimeRounding }
                ?: settings.timeRoundingMinutes
        }
        overtimeChoice = template.overtimeMinutes
            ?.coerceIn(0, template.totalMinutes)
        overtimeChoiceExplicit = template.overtimeMinutes != null
        customOvertimeExpanded = template.overtimeMinutes != null &&
            template.overtimeMinutes !in overtimePresets
        customOvertimeText = template.overtimeMinutes
            ?.takeIf { customOvertimeExpanded }
            ?.let(WorkLedgerMath::formatHours)
            .orEmpty()
        leaveType = template.leaveType
            ?.takeIf { template.status == DayStatus.LEAVE }
            ?: if (template.status == DayStatus.LEAVE) LeaveType.ANNUAL else null
        leavePortion = template.leavePortion
        leavePaid = template.leavePaid && template.status == DayStatus.LEAVE
        selectedTemplateId = template.shiftTemplateId
            ?.takeIf { id -> templates.any { it.id == id } }
        note = template.note
        showMore = template.note.isNotBlank() || template.overtimeMinutes != null
    }

    fun applySuggestion(source: TodaySuggestion) {
        status = source.status
        shift = source.shift
        totalMinutes = source.totalMinutes
            .coerceIn(0, WorkLedgerMath.MAX_DAY_MINUTES)
        entryMode = if (
            source.startMinuteOfDay != null &&
            source.endMinuteOfDay != null
        ) {
            TimeEntryMode.CLOCK
        } else {
            TimeEntryMode.DURATION
        }
        if (entryMode == TimeEntryMode.CLOCK) {
            startMinuteOfDay = source.startMinuteOfDay
                ?.coerceIn(0, WorkLedgerMath.MINUTES_PER_DAY - 1)
                ?: DEFAULT_START_MINUTE
            endMinuteOfDay = source.endMinuteOfDay
                ?.coerceIn(0, WorkLedgerMath.MINUTES_PER_DAY - 1)
                ?: endMinuteOfDay
            breakMinutes = source.breakMinutes.coerceAtLeast(0)
            timeRoundingMinutes = settings.timeRoundingMinutes
        }
        overtimeChoice = null
        overtimeChoiceExplicit = false
        customOvertimeExpanded = false
        customOvertimeText = ""
        leaveType = source.leaveType
            ?.takeIf { source.status == DayStatus.LEAVE }
            ?: if (source.status == DayStatus.LEAVE) LeaveType.ANNUAL else null
        leavePortion = source.leavePortion
        leavePaid = false
        selectedTemplateId = null
        selectedRecordTemplateId = null
        note = source.note.take(200)
        showMore = note.isNotBlank()
        suggestionIgnored = true
    }

    val showSuggestion = existing == null &&
        quickPrefillSource == null &&
        suggestion != null &&
        !suggestionIgnored

    fun submit() {
        if (!canSave || isSaving) return
        keyboardController?.hide()
        val selectedTemplate = templates.firstOrNull { it.id == selectedTemplateId }
        onSave(
            DayDraft(
                date = date,
                status = status,
                shift = shift,
                totalMinutes = if (working) effectiveTotalMinutes else 0,
                overtimeMinutes = overtimeChoice
                    ?.coerceAtMost(effectiveTotalMinutes)
                    ?.takeIf { working },
                note = note.take(200),
                startMinuteOfDay = startMinuteOfDay
                    .takeIf { working && entryMode == TimeEntryMode.CLOCK },
                endMinuteOfDay = endMinuteOfDay
                    .takeIf { working && entryMode == TimeEntryMode.CLOCK },
                breakMinutes = breakMinutes
                    .takeIf { working && entryMode == TimeEntryMode.CLOCK },
                timeRoundingMinutes = timeRoundingMinutes
                    .takeIf { working && entryMode == TimeEntryMode.CLOCK },
                shiftTemplateId = selectedTemplate?.id.takeIf { working },
                shiftTemplateName = selectedTemplate?.name.takeIf { working },
                shiftShortLabel = selectedTemplate?.shortLabel.takeIf { working },
                shiftColorKey = selectedTemplate?.colorKey.takeIf { working },
                leaveType = leaveType.takeIf { status == DayStatus.LEAVE },
                leavePortion = leavePortion,
                leavePaid = leavePaid && status == DayStatus.LEAVE,
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = ElevatedBackground.copy(alpha = sheetSurfaceOpacity),
        scrimColor = Color.Black.copy(
            alpha = 0.32f + 0.10f * (1f - glassProgress),
        ),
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
                .fillMaxHeight(sheetHeightFraction)
                .testTag("day_editor_sheet")
                .drawBehind {
                    if (glassProgress > 0f && standardGlass) {
                        drawRect(
                            brush = liquidGlassFrostBrush(
                                progress = glassProgress,
                                intensity = glassIntensity,
                                dark = darkTheme,
                            ),
                        )
                    }
                }
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "记一笔",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 23.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                        ),
                        color = IosLabel,
                    )
                    Spacer(Modifier.height(3.dp))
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
                            text = "${date.monthValue}月${date.dayOfMonth}日",
                            modifier = Modifier.testTag("day_editor_title"),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                            ),
                            color = IosSecondaryLabel,
                        )
                        Text(
                            text = " ${
                                date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.CHINA)
                                    .replace("星期", "周")
                            }${if (isToday) " · 今天" else ""}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.5.sp,
                                fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (isToday) IosBlue else IosSecondaryLabel,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(CircleShape)
                            .testTag("day_editor_expand_toggle")
                            .clickable(
                                role = Role.Button,
                                onClickLabel = if (temporaryExpanded) "收起" else "展开",
                                onClick = { temporaryExpanded = !temporaryExpanded },
                            ),
                        shape = CircleShape,
                        color = IosFillSecondary,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (temporaryExpanded) "收起" else "展开",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = IosSecondaryLabel,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(IosFillSecondary)
                            .testTag("day_editor_close")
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
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("day_editor_scroll")
                        .verticalScroll(contentScrollState)
                        .padding(top = 4.dp, bottom = 8.dp),
                ) {
                    if (showSuggestion) {
                        DaySuggestionBanner(
                            suggestion = suggestion!!,
                            onApply = { applySuggestion(suggestion) },
                            onIgnore = { suggestionIgnored = true },
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    if (existing == null && copyCandidate != null) {
                        TextButton(
                            onClick = ::copyPrevious,
                            contentPadding =
                                androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 0.dp,
                                    vertical = 4.dp,
                                ),
                        ) {
                            Text(
                                text = "照 ${copyCandidate.date.monthValue}月${
                                    copyCandidate.date.dayOfMonth
                                }日（${
                                    WorkLedgerMath.formatHoursWithUnit(
                                        copyCandidate.totalMinutes,
                                    )
                                }）记  ›",
                                style = MaterialTheme.typography.labelMedium,
                                color = IosBlue,
                            )
                        }
                    }

                    if (existing == null && plannedSlot != null) {
                        PlannedDayNotice(
                            slot = plannedSlot,
                            template = plannedTemplate,
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    Spacer(Modifier.height(10.dp))
                    EditorShiftStatusGrid(
                        status = status,
                        shift = shift,
                        onSelectDayShift = {
                            chooseStatus(DayStatus.WORKING)
                            shift = ShiftType.DAY
                        },
                        onSelectNightShift = {
                            chooseStatus(DayStatus.WORKING)
                            shift = ShiftType.NIGHT
                        },
                        onSelectRest = {
                            chooseStatus(DayStatus.REST)
                        },
                        onSelectLeave = {
                            chooseStatus(DayStatus.LEAVE)
                        },
                    )

                    if (settings.recordTemplatesEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "记录模板",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelMedium,
                                color = IosSecondaryLabel,
                            )
                            TextButton(
                                onClick = { showRecordTemplateNameDialog = true },
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("record_template_save"),
                            ) {
                                Text(
                                    text = "保存当前",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IosBlue,
                                )
                            }
                        }
                        if (activeRecordTemplates.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("record_template_selector")
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                activeRecordTemplates.forEach { template ->
                                    DayTemplateChip(
                                        label = template.name,
                                        shortLabel = template.name.take(1),
                                        accent = IosGreen,
                                        soft = IosGreenSoft,
                                        selected = selectedRecordTemplateId == template.id,
                                        testTag = "record_template_${template.id}",
                                        onClick = { applyRecordTemplate(template) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        } else {
                            Text(
                                text = "保存后可从任意日期一键带入状态、工时、加班与备注",
                                style = MaterialTheme.typography.labelSmall,
                                color = IosTertiaryLabel,
                            )
                        }
                    }

                    Column {
                        if (working) {
                            if (
                                settings.shiftTemplateApplyEnabled &&
                                templates.isNotEmpty()
                            ) {
                                Spacer(Modifier.height(18.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "套用班次",
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IosSecondaryLabel,
                                    )
                                    Text(
                                        text = "一键带入时间",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IosTertiaryLabel,
                                    )
                                }
                                Spacer(Modifier.height(7.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("day_template_selector")
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    DayTemplateChip(
                                        label = "自定义",
                                        shortLabel = "自",
                                        accent = IosBlue,
                                        soft = IosBlueSoft,
                                        selected = selectedTemplateId == null,
                                        testTag = "day_template_none",
                                        onClick = {
                                            selectedTemplateId = null
                                        },
                                    )
                                    templates.forEach { template ->
                                        val palette = template.colorKey.palette()
                                        DayTemplateChip(
                                            label = template.name,
                                            shortLabel = template.shortLabel,
                                            accent = palette.accent,
                                            soft = palette.soft,
                                            selected = selectedTemplateId == template.id,
                                            testTag = "day_template_${template.id}",
                                            onClick = { applyTemplate(template) },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                            } else {
                                Spacer(Modifier.height(14.dp))
                            }
                            EntryModeControl(
                                selected = entryMode,
                                onSelect = ::chooseEntryMode,
                            )
                            Spacer(Modifier.height(14.dp))
                            AnimatedContent(
                                targetState = entryMode,
                                transitionSpec = {
                                    val enteringClock = targetState == TimeEntryMode.CLOCK
                                    val enter = slideInHorizontally(
                                        animationSpec = motionTween(
                                            WorkLedgerMotion.StandardMillis,
                                            reduceMotion,
                                        ),
                                        initialOffsetX = { width ->
                                            if (enteringClock) width / 3 else -width / 3
                                        },
                                    ) + fadeIn(
                                        animationSpec = motionTween(
                                            WorkLedgerMotion.FastMillis,
                                            reduceMotion,
                                        ),
                                    )
                                    val exit = slideOutHorizontally(
                                        animationSpec = motionTween(
                                            WorkLedgerMotion.FastMillis,
                                            reduceMotion,
                                        ),
                                        targetOffsetX = { width ->
                                            if (enteringClock) -width / 4 else width / 4
                                        },
                                    ) + fadeOut(
                                        animationSpec = motionTween(
                                            WorkLedgerMotion.InstantMillis,
                                            reduceMotion,
                                        ),
                                    )
                                    (enter togetherWith exit).using(
                                        SizeTransform(clip = false),
                                    )
                                },
                                label = "entry-mode-panel",
                            ) { mode ->
                                if (mode == TimeEntryMode.CLOCK) {
                                    ClockEntryPanel(
                                        startMinuteOfDay = startMinuteOfDay,
                                        endMinuteOfDay = endMinuteOfDay,
                                        breakMinutes = breakMinutes,
                                        roundingMinutes = timeRoundingMinutes,
                                        calculation = timedCalculation,
                                        isToday = isToday,
                                        showResultCard = false,
                                        onStartChange = { minute ->
                                            applyClockTimes(minute, endMinuteOfDay)
                                        },
                                        onEndChange = { minute ->
                                            applyClockTimes(startMinuteOfDay, minute)
                                        },
                                        onBreakChange = { minutes ->
                                            breakMinutes = minutes
                                            val nextTotal =
                                                WorkLedgerMath.calculateTimedWork(
                                                    startMinuteOfDay = startMinuteOfDay,
                                                    endMinuteOfDay = endMinuteOfDay,
                                                    breakMinutes = minutes,
                                                    timeRoundingMinutes =
                                                        timeRoundingMinutes,
                                                )?.roundedMinutes ?: 0
                                            clampOvertime(nextTotal)
                                        },
                                        onRoundingChange = { minutes ->
                                            timeRoundingMinutes = minutes
                                            val nextTotal =
                                                WorkLedgerMath.calculateTimedWork(
                                                    startMinuteOfDay = startMinuteOfDay,
                                                    endMinuteOfDay = endMinuteOfDay,
                                                    breakMinutes = breakMinutes,
                                                    timeRoundingMinutes = minutes,
                                                )?.roundedMinutes ?: 0
                                            clampOvertime(nextTotal)
                                        },
                                    )
                                } else {
                                    DurationControl(
                                        totalMinutes = totalMinutes,
                                        isToday = isToday,
                                        onDecrease = { setTotal(totalMinutes - 30) },
                                        onIncrease = { setTotal(totalMinutes + 30) },
                                    )
                                }
                            }
                            if (!canSave) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (!overtimeSelectionValid) {
                                        "请输入不超过总工时的自定义加班时长"
                                    } else if (entryMode == TimeEntryMode.CLOCK) {
                                        "扣除休息后工时需大于 0"
                                    } else {
                                        "工时需大于 0；休息请切换状态"
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IosRed,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            val draftOvertimeMinutes = incomePreview?.overtimeMinutes
                                ?: WorkLedgerMath.effectiveOvertimeMinutes(
                                    day = WorkDay(
                                        date = date,
                                        status = status,
                                        shift = shift,
                                        totalMinutes = effectiveTotalMinutes,
                                        regularMinutes = null,
                                        overtimeMinutes = overtimeChoice,
                                    ),
                                    standardMinutes = settings.standardMinutes,
                                    workdays = settings.workdays,
                                    isScheduledWorkday = scheduledWorkday,
                                    allocation = draftAllocation,
                                )
                            val draftRegularMinutes = incomePreview?.regularMinutes
                                ?: (effectiveTotalMinutes - draftOvertimeMinutes).coerceAtLeast(0)
                            EditorWorkResultSummary(
                                entryMode = entryMode,
                                totalMinutes = effectiveTotalMinutes,
                                regularMinutes = draftRegularMinutes,
                                overtimeMinutes = draftOvertimeMinutes,
                                timedCalculationValid = entryMode != TimeEntryMode.CLOCK ||
                                    timedCalculation != null,
                                income = incomePreview,
                                settings = settings,
                                effectiveHourlyRateCents = effectiveHourlyRate,
                                thresholdCaption = previewThresholdCaption,
                            )

                            if (entryMode == TimeEntryMode.DURATION) {
                                Spacer(Modifier.height(18.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "快捷选择",
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IosSecondaryLabel,
                                    )
                                    Text(
                                        text = "半小时一格",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IosTertiaryLabel,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                DurationPad(
                                    totalMinutes = totalMinutes,
                                    onSelect = ::setTotal,
                                )
                            }
                        } else {
                            Spacer(Modifier.height(18.dp))
                            if (status == DayStatus.REST) {
                                StatusPreview(status = status)
                            } else {
                                LeaveEditorPanel(
                                    leaveType = leaveType ?: LeaveType.ANNUAL,
                                    leavePortion = leavePortion,
                                    leavePaid = leavePaid,
                                    onTypeSelected = { leaveType = it },
                                    onPortionSelected = { leavePortion = it },
                                    onPaidChange = { leavePaid = it },
                                )
                            }
                        }

                        if (status == DayStatus.LEAVE && incomePreview != null) {
                            Spacer(Modifier.height(12.dp))
                            EditorIncomeCard(
                                income = incomePreview,
                                settings = settings,
                                effectiveHourlyRateCents = effectiveHourlyRate,
                                thresholdCaption = null,
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        MorePanel(
                            expanded = showMore,
                            working = working,
                            note = note,
                            overtimeChoice = overtimeChoice,
                            overtimeChoiceExplicit = overtimeChoiceExplicit,
                            totalMinutes = effectiveTotalMinutes,
                            automaticOvertimeDescription =
                                if (date.dayOfWeek in settings.workdays) {
                                    "自动：超过标准 ${
                                        WorkLedgerMath.formatHoursWithUnit(
                                            settings.standardMinutes,
                                        )
                                    } 的部分算加班"
                                } else {
                                    "自动：休息日全部工时算加班"
                                },
                            customOvertimeExpanded = customOvertimeExpanded,
                            customOvertimeText = customOvertimeText,
                            customOvertimeValid = overtimeSelectionValid,
                            onToggle = { showMore = !showMore },
                            onNoteChange = { note = it.take(200) },
                            onOvertimeChange = ::selectOvertime,
                            onCustomOvertimeExpand = ::openCustomOvertime,
                            onCustomOvertimeChange = ::updateCustomOvertime,
                        )
                    }

                    if (existing != null) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                keyboardController?.hide()
                                showDeleteConfirmation = true
                            },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .heightIn(min = 48.dp)
                                .testTag("delete_day_button"),
                        ) {
                            Text(
                                text = "删除这条记录",
                                style = MaterialTheme.typography.labelLarge,
                                color = IosRed,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(18.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    ElevatedBackground,
                                ),
                            ),
                        ),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(
                        IosSeparator.copy(
                            alpha = maxOf(0.55f, 0.78f * glassProgress),
                        ),
                    ),
            )
            Spacer(Modifier.height(10.dp))
            IosPrimaryButton(
                label = when {
                    isSaving -> "保存中…"
                    existing == null -> "保存这一笔"
                    else -> "保存修改"
                },
                onClick = ::submit,
                enabled = canSave && !isSaving,
                loading = isSaving,
                modifier = Modifier.testTag("save_day_button"),
            )
        }
    }

    if (showDeleteConfirmation) {
        LedgerConfirmDialog(
            title = "删除这天的记录？",
            message = "${date.monthValue}月${date.dayOfMonth}日的工时和备注会一起删除，删除后可在底部消息里撤销",
            confirmLabel = "删除",
            destructive = true,
            onConfirm = {
                showDeleteConfirmation = false
                onDelete(date)
            },
            onDismiss = { showDeleteConfirmation = false },
        )
    }

    if (showRecordTemplateNameDialog && settings.recordTemplatesEnabled) {
        RecordTemplateNameDialog(
            onDismiss = { showRecordTemplateNameDialog = false },
            onConfirm = { name ->
                showRecordTemplateNameDialog = false
                val selectedTemplate = templates.firstOrNull {
                    it.id == selectedTemplateId
                }
                onSaveRecordTemplate(
                    RecordTemplate(
                        name = name,
                        status = status,
                        shift = shift,
                        totalMinutes = if (working) effectiveTotalMinutes else 0,
                        startMinuteOfDay = startMinuteOfDay.takeIf {
                            working && entryMode == TimeEntryMode.CLOCK
                        },
                        endMinuteOfDay = endMinuteOfDay.takeIf {
                            working && entryMode == TimeEntryMode.CLOCK
                        },
                        breakMinutes = breakMinutes.takeIf {
                            working && entryMode == TimeEntryMode.CLOCK
                        },
                        timeRoundingMinutes = timeRoundingMinutes.takeIf {
                            working && entryMode == TimeEntryMode.CLOCK
                        },
                        shiftTemplateId = selectedTemplate?.id,
                        leaveType = leaveType.takeIf {
                            status == DayStatus.LEAVE
                        },
                        leavePortion = leavePortion,
                        leavePaid = leavePaid && status == DayStatus.LEAVE,
                        overtimeMinutes = overtimeChoice.takeIf {
                            working && overtimeChoiceExplicit
                        },
                        note = note.take(200),
                    ),
                )
            },
        )
    }
}

@Composable
private fun EditorShiftStatusGrid(
    status: DayStatus,
    shift: ShiftType,
    onSelectDayShift: () -> Unit,
    onSelectNightShift: () -> Unit,
    onSelectRest: () -> Unit,
    onSelectLeave: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        EditorShiftTile(
            modifier = Modifier.weight(1f),
            iconSymbol = "sun",
            label = "白班",
            selected = status == DayStatus.WORKING && shift == ShiftType.DAY,
            testTag = "day_status_WORKING",
            onClick = onSelectDayShift,
        )
        EditorShiftTile(
            modifier = Modifier.weight(1f),
            iconSymbol = "moon",
            label = "夜班",
            selected = status == DayStatus.WORKING && shift == ShiftType.NIGHT,
            testTag = "day_shift_NIGHT",
            onClick = onSelectNightShift,
        )
        EditorShiftTile(
            modifier = Modifier.weight(1f),
            iconSymbol = "coffee",
            label = "休息",
            selected = status == DayStatus.REST,
            testTag = "day_status_REST",
            onClick = onSelectRest,
        )
        EditorShiftTile(
            modifier = Modifier.weight(1f),
            iconSymbol = "leave",
            label = "请假",
            selected = status == DayStatus.LEAVE,
            testTag = "day_status_LEAVE",
            onClick = onSelectLeave,
        )
    }
}

@Composable
private fun EditorShiftTile(
    modifier: Modifier,
    iconSymbol: String,
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(66.dp)
            .clip(RoundedCornerShape(18.dp))
            .testTag(testTag)
            .clickable(
                role = Role.RadioButton,
                onClickLabel = "选择$label",
                onClick = onClick,
            )
            .semantics {
                this.selected = selected
                stateDescription = if (selected) "已选中" else "未选中"
            },
        shape = RoundedCornerShape(18.dp),
        color = if (selected) IosBlueSoft else IosFillSecondary,
        border = if (selected) {
            BorderStroke(1.5.dp, IosBlue.copy(alpha = 0.45f))
        } else {
            null
        },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            LedgerSymbolGlyph(
                symbol = iconSymbol,
                tint = if (selected) IosBlue else IosSecondaryLabel,
                size = 21.dp,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) IosBlue else IosSecondaryLabel,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EditorWorkResultSummary(
    entryMode: TimeEntryMode,
    totalMinutes: Int,
    regularMinutes: Int,
    overtimeMinutes: Int,
    timedCalculationValid: Boolean,
    income: DayIncome?,
    settings: UserSettings,
    effectiveHourlyRateCents: Int,
    thresholdCaption: String? = null,
) {
    if (!timedCalculationValid) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(IosRedSoft, RoundedCornerShape(15.dp))
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "上下班时间不能相同，且休息时长需小于在班时长",
                style = MaterialTheme.typography.labelMedium,
                color = IosRed,
            )
        }
        return
    }

    val overtimeBadgeText = if (overtimeMinutes > 0) {
        buildString {
            if (income?.holidayPay == true) {
                append("法定节假日 ")
            } else if (regularMinutes == 0 && income != null) {
                append("休息日 ")
            } else {
                append("加班 ")
            }
            append(WorkLedgerMath.formatHoursWithUnit(overtimeMinutes))
            if (income != null) {
                val fixedRate = income.overtimeHourlyRateCents
                if (fixedRate != null) {
                    append(" × ¥")
                    append(WorkLedgerMath.formatHourlyRate(fixedRate))
                    append("/小时")
                } else {
                    append(" × ")
                    append(WorkLedgerMath.formatMultiplier(income.overtimeMultiplierBp))
                }
            }
        }
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "本次工时",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = WorkLedgerMath.formatHours(totalMinutes),
                        modifier = if (entryMode == TimeEntryMode.CLOCK) {
                            Modifier.testTag("timed_total")
                        } else {
                            Modifier
                        },
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 27.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = IosLabel,
                        maxLines = 1,
                    )
                    Text(
                        text = "h",
                        modifier = Modifier.padding(start = 2.dp, bottom = 3.dp),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = IosSecondaryLabel,
                    )
                }
            }
            if (income != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "预计收入",
                        style = MaterialTheme.typography.labelSmall,
                        color = IosSecondaryLabel,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = WorkLedgerMath.formatMoney(income.totalPayCents),
                        modifier = Modifier.testTag("editor_income"),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = IosGreen,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = IosFillSecondary,
            ) {
                Text(
                    text = "正常 ${WorkLedgerMath.formatHoursWithUnit(regularMinutes)}",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = IosSecondaryLabel,
                    maxLines = 1,
                )
            }
            if (overtimeBadgeText != null) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = IosOrangeSoft,
                ) {
                    Text(
                        text = overtimeBadgeText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                        color = IosOrange,
                        maxLines = 1,
                    )
                }
            }
            if (income != null && settings.incomeMode != IncomeMode.HOURLY && effectiveHourlyRateCents > 0) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = IosFillSecondary,
                ) {
                    Text(
                        text = "${settings.incomeMode.label}折算 ¥${
                            WorkLedgerMath.formatHourlyRate(effectiveHourlyRateCents)
                        }/h",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = IosTertiaryLabel,
                        maxLines = 1,
                    )
                }
            }
        }
        if (thresholdCaption != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = thresholdCaption,
                modifier = Modifier.testTag("editor_income_threshold_caption"),
                style = MaterialTheme.typography.labelSmall,
                color = IosOrange,
            )
        }
    }
}
/**
 * 内容滚动结束后，剩余纵向手势不能把整张记一笔面板拖到隐藏。
 * 关闭仍由顶部“关闭”、返回键或点击遮罩触发。
 */
@OptIn(ExperimentalMaterial3Api::class)
internal fun shouldAcceptDayEditorSheetValue(value: SheetValue): Boolean =
    value == SheetValue.Expanded

@Composable
private fun EditorIncomeCard(
    income: DayIncome,
    settings: UserSettings,
    effectiveHourlyRateCents: Int,
    thresholdCaption: String? = null,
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
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(IosGreenSoft, RoundedCornerShape(15.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "这一笔预计收入",
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
            )
            Text(
                text = WorkLedgerMath.formatMoney(income.totalPayCents),
                modifier = Modifier.testTag("editor_income"),
                style = MaterialTheme.typography.titleLarge,
                color = IosGreen,
            )
            Text(
                text = breakdown,
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
            )
            if (thresholdCaption != null) {
                Text(
                    text = thresholdCaption,
                    modifier = Modifier.testTag("editor_income_threshold_caption"),
                    style = MaterialTheme.typography.labelSmall,
                    color = IosOrange,
                )
            }
        }
        Text(
            text = if (settings.incomeMode != IncomeMode.HOURLY) {
                "${settings.incomeMode.label}折算"
            } else {
                "估算"
            },
            modifier = Modifier
                .background(ElevatedBackground.copy(alpha = 0.72f), CircleShape)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = IosTertiaryLabel,
        )
    }
}

@Composable
private fun DurationControl(
    totalMinutes: Int,
    isToday: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(IosFillSecondary)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DurationStepButton(
                label = "−",
                description = "减少半小时",
                onClick = onDecrease,
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (isToday) "今天做了多久" else "这一天做了多久",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosSecondaryLabel,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = WorkLedgerMath.formatHours(totalMinutes),
                        modifier = Modifier.testTag("duration_display"),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp),
                        color = IosGreen,
                        maxLines = 1,
                    )
                    Text(
                        text = "小时",
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = IosSecondaryLabel,
                    )
                }
            }
            DurationStepButton(
                label = "+",
                description = "增加半小时",
                onClick = onIncrease,
            )
        }
    }
}

@Composable
private fun DurationStepButton(
    label: String,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(ElevatedBackground)
            .clickable(
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineMedium,
            color = IosLabel,
        )
    }
}

@Composable
private fun DurationPad(
    totalMinutes: Int,
    onSelect: (Int) -> Unit,
) {
    val values = (0..29).map { it * 30 }
    Column(modifier = Modifier.fillMaxWidth()) {
        values.chunked(6).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                row.forEach { minutes ->
                    val selected = totalMinutes == minutes
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) com.workledger.app.ui.theme.PrimaryButtonBlue else IosFillSecondary)
                            .clickable(
                                role = Role.RadioButton,
                                onClickLabel = "设为${WorkLedgerMath.formatHours(minutes)}小时",
                            ) { onSelect(minutes) }
                            .testTag("hour_key_${WorkLedgerMath.formatHours(minutes)}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = WorkLedgerMath.formatHours(minutes),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else IosLabel,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun StatusPreview(status: DayStatus) {
    val rest = status == DayStatus.REST
    val accent = if (rest) IosSecondaryLabel else IosOrange
    val background = if (rest) IosFillSecondary else IosOrangeSoft
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(accent.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (rest) "休" else "假",
                style = MaterialTheme.typography.titleMedium,
                color = accent,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = if (rest) "休息一天" else "请假一天",
                style = MaterialTheme.typography.titleMedium,
                color = IosLabel,
            )
            Text(
                text = "不计入本月工时，当天仍会在月历上留下标记",
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
        }
    }
}

@Composable
private fun LeaveEditorPanel(
    leaveType: LeaveType,
    leavePortion: LeavePortion,
    leavePaid: Boolean,
    onTypeSelected: (LeaveType) -> Unit,
    onPortionSelected: (LeavePortion) -> Unit,
    onPaidChange: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(IosOrangeSoft.copy(alpha = 0.58f), RoundedCornerShape(18.dp))
            .testTag("leave_editor_panel")
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Text(
            text = "请假类型",
            style = MaterialTheme.typography.labelMedium,
            color = IosSecondaryLabel,
        )
        Spacer(Modifier.height(8.dp))
        IosSegmentedControl(
            options = LeaveType.entries,
            selected = leaveType,
            label = LeaveType::label,
            onSelect = onTypeSelected,
            optionTag = { type -> "leave_type_${type.name}" },
        )
        Spacer(Modifier.height(13.dp))
        Text(
            text = "请假时长",
            style = MaterialTheme.typography.labelMedium,
            color = IosSecondaryLabel,
        )
        Spacer(Modifier.height(8.dp))
        IosSegmentedControl(
            options = LeavePortion.entries,
            selected = leavePortion,
            label = LeavePortion::label,
            onSelect = onPortionSelected,
            optionTag = { portion -> "leave_portion_${portion.name}" },
        )
        Spacer(Modifier.height(9.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ElevatedBackground.copy(alpha = 0.76f))
                .clickable(
                    role = Role.Switch,
                    onClickLabel = if (leavePaid) "改为不计薪" else "改为计薪",
                ) { onPaidChange(!leavePaid) }
                .semantics {
                    toggleableState = if (leavePaid) {
                        ToggleableState.On
                    } else {
                        ToggleableState.Off
                    }
                    stateDescription = toggleStateDescription(leavePaid)
                }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "计薪请假",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosLabel,
                )
                Text(
                    text = if (leavePaid) {
                        "按计划工作日与请假时长估算，不影响餐补和交通补贴"
                    } else {
                        "不计入预计应发，也不影响出勤补贴"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
            }
            Switch(
                checked = leavePaid,
                onCheckedChange = onPaidChange,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("leave_paid_toggle"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = IosOrange,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = IosTertiaryLabel.copy(alpha = 0.42f),
                ),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "全天按 1 个工作日计算；上午或下午半天按 50% 计算",
            style = MaterialTheme.typography.labelSmall,
            color = IosTertiaryLabel,
        )
    }
}

@Composable
private fun MorePanel(
    expanded: Boolean,
    working: Boolean,
    note: String,
    overtimeChoice: Int?,
    overtimeChoiceExplicit: Boolean,
    totalMinutes: Int,
    automaticOvertimeDescription: String,
    customOvertimeExpanded: Boolean,
    customOvertimeText: String,
    customOvertimeValid: Boolean,
    onToggle: () -> Unit,
    onNoteChange: (String) -> Unit,
    onOvertimeChange: (Int?) -> Unit,
    onCustomOvertimeExpand: () -> Unit,
    onCustomOvertimeChange: (String) -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val overtimePresets = listOf(0, 30, 60, 90, 120, 180)
    val customOvertimeSelected = customOvertimeExpanded
    val customOvertimeLabel = if (
        customOvertimeSelected &&
        customOvertimeValid &&
        overtimeChoice != null &&
        overtimeChoice !in overtimePresets
    ) {
        WorkLedgerMath.formatHoursWithUnit(overtimeChoice)
    } else {
        "自定义"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(IosFillSecondary),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("day_editor_more_toggle")
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            LedgerSymbolGlyph(
                symbol = "note",
                tint = if (overtimeChoiceExplicit || note.isNotBlank()) {
                    IosBlue
                } else {
                    IosSecondaryLabel
                },
                size = 18.dp,
            )
            Text(
                text = when {
                    note.isNotBlank() -> note
                    working -> "添加备注 · 加班微调"
                    else -> "添加备注"
                },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = if (note.isNotBlank()) IosLabel else IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (expanded) "收起" else "展开",
                style = MaterialTheme.typography.labelMedium,
                color = IosBlue,
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                animationSpec = motionTween(
                    WorkLedgerMotion.StandardMillis,
                    reduceMotion,
                ),
                expandFrom = Alignment.Top,
            ) + fadeIn(
                animationSpec = motionTween(
                    WorkLedgerMotion.FastMillis,
                    reduceMotion,
                ),
            ),
            exit = shrinkVertically(
                animationSpec = motionTween(
                    WorkLedgerMotion.FastMillis,
                    reduceMotion,
                ),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(
                animationSpec = motionTween(
                    WorkLedgerMotion.InstantMillis,
                    reduceMotion,
                ),
            ),
        ) {
            Column(
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            ) {
                if (working) {
                    Text(
                        text = "加班时长（已包含在总工时里）",
                        style = MaterialTheme.typography.labelSmall,
                        color = IosSecondaryLabel,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .testTag("day_editor_overtime_row")
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        OvertimeChip(
                            label = "自动",
                            selected = overtimeChoice == null,
                            enabled = true,
                            testTag = "day_editor_overtime_auto",
                            onClick = { onOvertimeChange(null) },
                        )
                        overtimePresets.forEach { minutes ->
                            OvertimeChip(
                                label = WorkLedgerMath.formatHoursWithUnit(minutes),
                                selected =
                                    !customOvertimeSelected &&
                                        overtimeChoice == minutes,
                                enabled = minutes <= totalMinutes,
                                testTag = "day_editor_overtime_$minutes",
                                onClick = { onOvertimeChange(minutes) },
                            )
                        }
                        OvertimeChip(
                            label = customOvertimeLabel,
                            selected = customOvertimeSelected,
                            enabled = totalMinutes > 0,
                            testTag = "day_editor_overtime_custom",
                            onClick = onCustomOvertimeExpand,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (overtimeChoice == null) {
                            automaticOvertimeDescription
                        } else {
                            "手动填写后，月汇总以这个数为准"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = IosSecondaryLabel,
                    )
                    if (customOvertimeSelected) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = customOvertimeText,
                            onValueChange = onCustomOvertimeChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("day_editor_custom_overtime_input"),
                            label = { Text("自定义加班时长（小时）") },
                            placeholder = { Text("0.75") },
                            singleLine = true,
                            isError = !customOvertimeValid,
                            supportingText = {
                                Text(
                                    if (customOvertimeValid) {
                                        "按分钟保存，不能超过总工时"
                                    } else {
                                        "请输入 0 到 ${
                                            WorkLedgerMath.formatHoursWithUnit(
                                                totalMinutes,
                                            )
                                        } 之间的时长"
                                    },
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IosBlue,
                                unfocusedBorderColor = Color.Transparent,
                                cursorColor = IosBlue,
                                focusedContainerColor = ElevatedBackground,
                                unfocusedContainerColor = ElevatedBackground,
                            ),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = onNoteChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("day_editor_note_input"),
                    minLines = 2,
                    maxLines = 4,
                    placeholder = {
                        Text(
                            text = "备注，比如：临时顶班、补了半天",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IosTertiaryLabel,
                        )
                    },
                    supportingText = {
                        Text(
                            text = "${note.length}/200",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End,
                            color = IosSecondaryLabel,
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {}),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IosBlue,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = IosBlue,
                        focusedContainerColor = ElevatedBackground,
                        unfocusedContainerColor = ElevatedBackground,
                    ),
                )
            }
        }
    }
}

@Composable
private fun OvertimeChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                when {
                    selected -> IosBlue
                    enabled -> ElevatedBackground
                    else -> ElevatedBackground.copy(alpha = 0.45f)
                },
            )
            .clickable(
                enabled = enabled,
                role = Role.RadioButton,
                onClickLabel = label,
                onClick = onClick,
            )
            .then(if (testTag == null) Modifier else Modifier.testTag(testTag))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = when {
                selected -> Color.White
                enabled -> IosLabel
                else -> IosTertiaryLabel
            },
        )
    }
}

@Composable
private fun EditorBadge(text: String) {
    Box(
        modifier = Modifier
            .background(IosBlueSoft, CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = IosBlue,
        )
    }
}

@Composable
private fun PlannedDayNotice(
    slot: RotationSlot,
    template: ShiftTemplate?,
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(soft, RoundedCornerShape(14.dp))
            .testTag("planned_day_notice")
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(27.dp)
                .background(ElevatedBackground.copy(alpha = 0.72f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when (slot) {
                    is RotationSlot.Shift -> template?.shortLabel ?: "班"
                    RotationSlot.Rest -> "休"
                    RotationSlot.Leave -> "假"
                },
                style = MaterialTheme.typography.labelMedium,
                color = accent,
            )
        }
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = when (slot) {
                    is RotationSlot.Shift -> "轮班计划 · ${template?.name ?: "班次"}"
                    RotationSlot.Rest -> "轮班计划 · 休息"
                    RotationSlot.Leave -> "轮班计划 · 请假"
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                ),
                color = IosLabel,
            )
            Text(
                text = when (slot) {
                    is RotationSlot.Shift -> template?.let {
                        "${
                            WorkLedgerMath.formatMinuteOfDay(it.startMinuteOfDay)
                        } – ${
                            WorkLedgerMath.formatMinuteOfDay(it.endMinuteOfDay)
                        } · 保存后才计入工时"
                    } ?: "班次模板已不存在，请重新选择"

                    RotationSlot.Rest -> "可直接保存为休息记录"
                    RotationSlot.Leave -> "可直接保存为请假记录"
                },
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DayTemplateChip(
    label: String,
    shortLabel: String,
    accent: Color,
    soft: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) soft else IosFill)
            .testTag(testTag)
            .clickable(
                role = Role.RadioButton,
                onClickLabel = "套用$label",
                onClick = onClick,
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(19.dp)
                .background(
                    if (selected) accent else IosSecondaryLabel.copy(alpha = 0.22f),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = shortLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (selected) Color.White else IosSecondaryLabel,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else IosLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val DEFAULT_START_MINUTE = 9 * 60
private const val EDITOR_HALF_HEIGHT_FRACTION = 0.68f
private const val EDITOR_FULL_HEIGHT_FRACTION = 0.94f

private fun defaultBreakMinutes(settings: UserSettings): Int = when {
    settings.standardMinutes >= 6 * 60 -> 60
    settings.standardMinutes >= 4 * 60 -> 30
    else -> 0
}

private fun defaultEndMinute(
    startMinuteOfDay: Int,
    workMinutes: Int,
    breakMinutes: Int,
): Int {
    val span = (workMinutes + breakMinutes)
        .coerceIn(1, WorkLedgerMath.MINUTES_PER_DAY - 1)
    val end = (startMinuteOfDay + span) % WorkLedgerMath.MINUTES_PER_DAY
    return if (end == startMinuteOfDay) {
        (startMinuteOfDay + 1) % WorkLedgerMath.MINUTES_PER_DAY
    } else {
        end
    }
}

