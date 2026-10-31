package com.workledger.app.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewModelScope
import com.workledger.app.AppContainer
import com.workledger.app.BuildConfig
import com.workledger.app.data.BackupCodec
import com.workledger.app.data.BackupComparator
import com.workledger.app.data.BackupImportDiff
import com.workledger.app.data.BackupFormatException
import com.workledger.app.data.BackupScope
import com.workledger.app.data.BackupRepository
import com.workledger.app.data.AppLockRepository
import com.workledger.app.data.CalendarRepository
import com.workledger.app.data.EncryptedBackupCodec
import com.workledger.app.data.EncryptedBackupException
import com.workledger.app.data.HolidayPackFormatException
import com.workledger.app.data.HolidayPackYear
import com.workledger.app.data.HolidayUpdatePack
import com.workledger.app.data.HolidayUpdatePackCodec
import com.workledger.app.data.IncomeAdjustmentRepository
import com.workledger.app.data.ProfileBackup
import com.workledger.app.data.SettingsRepository
import com.workledger.app.data.ShiftTemplateRepository
import com.workledger.app.data.StoredLedgerData
import com.workledger.app.data.WorkDayCsv
import com.workledger.app.data.WorkDayRepository
import com.workledger.app.data.WorkLedgerBackup
import com.workledger.app.data.WorkProfileRepository
import com.workledger.app.data.RestoreApplyOutcome
import com.workledger.app.data.applyWithRollback
import com.workledger.app.domain.CalendarDayContext
import com.workledger.app.domain.AppLockConfig
import com.workledger.app.domain.AppLockCodec
import com.workledger.app.domain.AppLockMethod
import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.CalendarOverrideType
import com.workledger.app.domain.CalendarResolver
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.DayDraft
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.DataHealthAnalyzer
import com.workledger.app.domain.DataHealthReport
import com.workledger.app.domain.HolidayCatalog
import com.workledger.app.domain.IncomeSummary
import com.workledger.app.domain.IncomeAdjustment
import com.workledger.app.domain.IncomeAdjustmentType
import com.workledger.app.domain.LeavePortion
import com.workledger.app.domain.LeaveType
import com.workledger.app.domain.MonthInsight
import com.workledger.app.domain.MonthSummary
import com.workledger.app.domain.PreviousWorkDay
import com.workledger.app.domain.PayCycle
import com.workledger.app.domain.RecordBatchEdit
import com.workledger.app.domain.RecordFilter
import com.workledger.app.domain.RecordSearch
import com.workledger.app.domain.RotationPlan
import com.workledger.app.domain.RotationSlot
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.TimeEntryMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkDayValidator
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.domain.WorkProfile
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID

internal const val SETTINGS_WRITE_SETTLE_DELAY_MS = 90L

data class LedgerUiState(
    val today: LocalDate,
    val selectedMonth: YearMonth,
    val selectedDate: LocalDate,
    val settings: UserSettings,
    val records: List<WorkDay>,
    val summary: MonthSummary,
    val insights: List<MonthInsight>,
    val cycleInsight: MonthInsight,
    val copyCandidate: WorkDay?,
    val todayRecord: WorkDay? = null,
    val shiftTemplates: List<ShiftTemplate> = emptyList(),
    val calendarOverrides: List<CalendarOverride> = emptyList(),
    val holidayCatalog: HolidayCatalog = HolidayCatalog.builtin,
    val profiles: List<WorkProfile> = emptyList(),
    val activeProfileId: String = DEFAULT_PROFILE_ID,
    val incomeAdjustments: List<IncomeAdjustment> = emptyList(),
) {
    val recordsByDate: Map<LocalDate, WorkDay> = records.associateBy(WorkDay::date)
    val selectedInsight: MonthInsight = cycleInsight
    val income: IncomeSummary = cycleInsight.income
    val rotationPlan: RotationPlan? = RotationPlan.fromSettings(settings)
    val overridesByDate: Map<LocalDate, CalendarOverride> =
        calendarOverrides.associateBy(CalendarOverride::date)
    val importedHolidayYears: List<Int> =
        holidayCatalog.entries
            .filter { it.source == com.workledger.app.domain.HolidaySource.IMPORTED }
            .map { it.start.year }
            .distinct()
            .sorted()
    val activeProfile: WorkProfile? =
        profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()

    fun plannedSlot(date: LocalDate): RotationSlot? = rotationPlan?.slotFor(date)

    fun templateById(id: String?): ShiftTemplate? =
        id?.let { templateId -> shiftTemplates.firstOrNull { it.id == templateId } }

    /** 官方假期、导入数据与用户自定义标记合并后的单日日历上下文。 */
    fun dayContext(date: LocalDate): CalendarDayContext =
        CalendarResolver.contextOf(date, holidayCatalog, overridesByDate)

    /** 自定义标记与轮班计划或已有记录冲突时的提示文案，没有冲突返回 null。 */
    fun calendarNotice(date: LocalDate): String? = dayContext(date).conflictNotice(
        plannedSlot = plannedSlot(date),
        record = recordsByDate[date],
        templates = shiftTemplates,
    )
}

data class RecordSearchState(
    val filter: RecordFilter = RecordFilter(),
    val results: List<WorkDay> = emptyList(),
    val summary: MonthSummary = MonthSummary(),
    val totalRecords: Int = 0,
)

data class CsvImportPreview(
    val sourceName: String,
    val days: List<WorkDay>,
    val skippedRows: Int,
    val duplicateDates: Int,
    val rowCount: Int = days.size + skippedRows,
    val mapping: com.workledger.app.data.CsvFieldMappingReport =
        com.workledger.app.data.CsvFieldMappingReport(),
    val rowIssues: List<com.workledger.app.data.CsvRowIssue> = emptyList(),
    val duplicateDateDetails: List<com.workledger.app.data.CsvDuplicateDate> = emptyList(),
)

data class BackupImportPreview(
    val sourceName: String,
    val backup: WorkLedgerBackup,
    val sourceSizeBytes: Long = 0,
    val encrypted: Boolean = false,
    val differences: BackupImportDiff = BackupImportDiff(
        currentRecordCount = 0,
        incomingRecordCount = backup.records.size,
        recordsAdded = 0,
        recordsReplaced = 0,
        recordsRemoved = 0,
        profilesAdded = 0,
        profilesRemoved = 0,
        settingsChanged = false,
        settingsOnly = backup.backupScope == BackupScope.SETTINGS_ONLY,
    ),
) {
    val recordCount: Int = backup.records.size
    val templateCount: Int = backup.shiftTemplates.size
    val rotationDays: Int = backup.settings.rotationSequence.size
    val overrideCount: Int = backup.calendarOverrides.size
    val holidayCount: Int = backup.holidayEntries.size
    val adjustmentCount: Int = backup.incomeAdjustments.size
    val settingsOnly: Boolean = backup.backupScope == BackupScope.SETTINGS_ONLY
    val dateRange = BackupComparator.dateRange(backup.records)
}

enum class SettingsSavePhase {
    IDLE,
    SAVING,
    SAVED,
    FAILED,
}

data class SettingsSaveState(
    val phase: SettingsSavePhase = SettingsSavePhase.IDLE,
    val label: String = "",
    val message: String = "",
)

sealed interface LedgerEvent {
    data class DaySaved(
        val profileId: String,
        val date: LocalDate,
    ) : LedgerEvent
    data class DaySaveFailed(
        val profileId: String,
        val date: LocalDate,
        val message: String,
    ) : LedgerEvent
    data class DayDeleted(val record: WorkDay) : LedgerEvent
    data class DayRestored(val date: LocalDate) : LedgerEvent
    data class RecordsBatchUpdated(val message: String) : LedgerEvent
    data class RecordsBatchDeleted(val records: List<WorkDay>) : LedgerEvent
    data class RecordsBatchRestored(val count: Int) : LedgerEvent
    data class CsvExportReady(
        val content: String,
        val suggestedName: String,
    ) : LedgerEvent

    data class CsvImportReview(val preview: CsvImportPreview) : LedgerEvent
    data class CsvImported(
        val importedDays: Int,
        val skippedRows: Int,
        val duplicateDates: Int,
    ) : LedgerEvent

    data class BackupExportReady(
        val content: String,
        val suggestedName: String,
        val encrypted: Boolean = false,
    ) : LedgerEvent

    data class BackupImportReview(val preview: BackupImportPreview) : LedgerEvent
    data class DiagnosticReady(
        val content: String,
        val suggestedName: String,
    ) : LedgerEvent
    data class BackupImported(
        val recordCount: Int,
        val templateCount: Int,
        val overrideCount: Int = 0,
        val holidayCount: Int = 0,
        val adjustmentCount: Int = 0,
        val settingsOnly: Boolean = false,
    ) : LedgerEvent

    data class SettingsSaveSucceeded(val message: String) : LedgerEvent

    data class ShiftTemplateSaved(val name: String) : LedgerEvent
    data class ShiftTemplateDeleted(val name: String) : LedgerEvent
    data class RotationSaved(val slotCount: Int) : LedgerEvent
    data object RotationCleared : LedgerEvent

    data class CalendarOverrideSaved(val date: LocalDate, val label: String) : LedgerEvent
    data class CalendarOverrideRemoved(val date: LocalDate) : LedgerEvent
    data class HolidayPackImported(val yearCount: Int, val holidayCount: Int) : LedgerEvent
    data class HolidayPackYearRemoved(val year: Int) : LedgerEvent
    data class HolidayPackTemplateReady(
        val content: String,
        val suggestedName: String,
    ) : LedgerEvent

    data class ProfileSwitched(val name: String) : LedgerEvent
    data class ProfileSaved(val name: String) : LedgerEvent
    data class ProfileDeleted(val name: String) : LedgerEvent
    data class IncomeAdjustmentSaved(val typeLabel: String) : LedgerEvent
    data class IncomeAdjustmentDeleted(val typeLabel: String) : LedgerEvent

    data class Error(val message: String) : LedgerEvent
}

private data class HistorySnapshot(
    val endMonth: YearMonth,
    val profileId: String,
    val records: List<WorkDay> = emptyList(),
)

/**
 * 日期切换不应重新计算六个月的收入与工时统计。
 * 只有月份、历史记录、设置或一次性调整变化时才失效。
 */
private data class InsightCacheKey(
    val month: YearMonth,
    val history: List<WorkDay>,
    val settings: UserSettings,
    val adjustments: List<IncomeAdjustment>,
)

private data class ConfiguredState(
    val settings: UserSettings,
    val templates: List<ShiftTemplate>,
    val calendar: CalendarState,
    val profiles: List<WorkProfile>,
    val activeProfileId: String,
    val adjustments: List<IncomeAdjustment> = emptyList(),
)

private data class TodayRecordSnapshot(
    val requestedDate: LocalDate,
    val profileId: String,
    val record: WorkDay?,
)

private data class CalendarState(
    val overrides: List<CalendarOverride>,
    val holidays: List<ChinaHoliday>,
    val catalog: HolidayCatalog,
)

private data class NavigationState(
    val month: YearMonth,
    val date: LocalDate,
    val today: LocalDate,
)

internal data class SelectionAfterTodayChange(
    val month: YearMonth,
    val date: LocalDate,
)

internal fun synchronizeSelectionAfterTodayChange(
    previousToday: LocalDate,
    currentToday: LocalDate,
    selectedMonth: YearMonth,
    selectedDate: LocalDate,
): SelectionAfterTodayChange {
    if (previousToday == currentToday) {
        return SelectionAfterTodayChange(selectedMonth, selectedDate)
    }

    val followedToday = selectedDate == previousToday
    val viewedOldCurrentMonth = selectedMonth == YearMonth.from(previousToday)
    if (!followedToday && !viewedOldCurrentMonth) {
        return SelectionAfterTodayChange(selectedMonth, selectedDate)
    }

    val nextMonth = if (followedToday || viewedOldCurrentMonth) {
        YearMonth.from(currentToday)
    } else {
        selectedMonth
    }
    val nextDate = when {
        followedToday -> currentToday
        nextMonth != selectedMonth ->
            nextMonth.atDay(selectedDate.dayOfMonth.coerceAtMost(nextMonth.lengthOfMonth()))

        else -> selectedDate
    }
    return SelectionAfterTodayChange(nextMonth, nextDate)
}

/**
 * Clock.systemDefaultZone() captures the zone at construction time. Keep the
 * instant and zone providers live so an app resumed after a timezone change
 * still derives today from the current system zone.
 */
internal class FollowingSystemClock(
    private val instantProvider: () -> Instant = Instant::now,
    private val zoneProvider: () -> ZoneId = ZoneId::systemDefault,
) : Clock() {
    override fun getZone(): ZoneId = zoneProvider()

    override fun withZone(zone: ZoneId): Clock = object : Clock() {
        override fun getZone(): ZoneId = zone

        override fun withZone(zone: ZoneId): Clock = this@FollowingSystemClock.withZone(zone)

        override fun instant(): Instant = instantProvider()
    }

    override fun instant(): Instant = instantProvider()
}

@OptIn(ExperimentalCoroutinesApi::class)
class WorkLedgerViewModel(
    private val workDayRepository: WorkDayRepository,
    private val workProfileRepository: WorkProfileRepository,
    private val settingsRepository: SettingsRepository,
    private val appLockRepository: AppLockRepository,
    private val shiftTemplateRepository: ShiftTemplateRepository,
    private val incomeAdjustmentRepository: IncomeAdjustmentRepository,
    private val backupRepository: BackupRepository,
    private val calendarRepository: CalendarRepository,
    private val clock: Clock = FollowingSystemClock(),
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val _today = MutableStateFlow(LocalDate.now(clock))
    private val initialToday = _today.value
    private val initialMonth = savedStateHandle.get<String>(KEY_SELECTED_MONTH)
        ?.let { stored -> runCatching { YearMonth.parse(stored) }.getOrNull() }
        ?: YearMonth.from(initialToday)
    private val initialDate = savedStateHandle.get<String>(KEY_SELECTED_DATE)
        ?.let { stored -> runCatching { LocalDate.parse(stored) }.getOrNull() }
        ?.takeIf { date -> YearMonth.from(date) == initialMonth }
        ?: if (initialMonth == YearMonth.from(initialToday)) {
            initialToday
        } else {
            initialMonth.atDay(1)
        }
    private val _selectedMonth = MutableStateFlow(initialMonth)
    private val _selectedDate = MutableStateFlow(initialDate)
    private val _recordFilter = MutableStateFlow(readInitialRecordFilter())

    private val _events = MutableSharedFlow<LedgerEvent>(extraBufferCapacity = 4)
    val events: MutableSharedFlow<LedgerEvent> = _events
    private var dayEditorPresentationSaveJob: Job? = null
    private var reduceMotionSaveJob: Job? = null
    private var liquidGlassSaveJob: Job? = null
    private var bottomBarBackgroundOpacitySaveJob: Job? = null
    private var sheetBackgroundOpacitySaveJob: Job? = null
    private var liquidGlassIntensitySaveJob: Job? = null
    private var miuixSaveJob: Job? = null
    private var insightCacheKey: InsightCacheKey? = null
    private var insightCache: List<MonthInsight> = emptyList()
    private var cycleInsightCacheKey: InsightCacheKey? = null
    private var cycleInsightCache: MonthInsight? = null
    private val daySaveTracker = DaySaveTracker()
    val pendingDaySaves: StateFlow<Set<DaySaveKey>> = daySaveTracker.pending
    private val _settingsSaveState = MutableStateFlow(SettingsSaveState())
    val settingsSaveState: StateFlow<SettingsSaveState> = _settingsSaveState.asStateFlow()

    private fun beginSettingsSave(label: String) {
        _settingsSaveState.value = SettingsSaveState(
            phase = SettingsSavePhase.SAVING,
            label = label,
            message = "${label}保存中",
        )
    }

    private fun finishSettingsSave(label: String, announce: Boolean = false) {
        _settingsSaveState.value = SettingsSaveState(
            phase = SettingsSavePhase.SAVED,
            label = label,
            message = "$label · 已写入本机",
        )
        if (announce) {
            viewModelScope.launch {
                _events.emit(LedgerEvent.SettingsSaveSucceeded("${label}已保存"))
            }
        }
    }

    private fun failSettingsSave(label: String, message: String) {
        _settingsSaveState.value = SettingsSaveState(
            phase = SettingsSavePhase.FAILED,
            label = label,
            message = message,
        )
    }

    private val activeProfileId = settingsRepository.activeProfileId
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DEFAULT_PROFILE_ID,
        )

    val appLockConfig: StateFlow<AppLockConfig> = appLockRepository.config
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppLockConfig(),
        )

    private val profiles = workProfileRepository.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = listOf(WorkProfile()),
        )

    private val historySnapshot = combine(_selectedMonth, activeProfileId) { month, profileId ->
        month to profileId
    }
        .flatMapLatest { (month, profileId) ->
            workDayRepository.observeRange(
                start = month.minusMonths(6).atDay(1),
                end = month.plusMonths(1).atEndOfMonth(),
                profileId = profileId,
            ).map { records ->
                HistorySnapshot(month, profileId, records)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistorySnapshot(
                _selectedMonth.value,
                DEFAULT_PROFILE_ID,
            ),
        )

    private val settings = settingsRepository.settings
        .map<UserSettings, UserSettings?> { value -> value }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    private val shiftTemplates = activeProfileId
        .flatMapLatest { profileId ->
            shiftTemplateRepository.observeAll(profileId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val archiveRecords: StateFlow<List<WorkDay>> = activeProfileId
        .flatMapLatest { profileId -> workDayRepository.observeAll(profileId) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val widgetRecords: StateFlow<List<WorkDay>> = combine(
        activeProfileId,
        _today,
    ) { profileId, today ->
        profileId to today
    }
        .flatMapLatest { (profileId, today) ->
            workDayRepository.observeRange(
                start = today.minusDays(6),
                end = today,
                profileId = profileId,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val incomeAdjustments = activeProfileId
        .flatMapLatest { profileId ->
            incomeAdjustmentRepository.observeAll(profileId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val dataHealthReport: StateFlow<DataHealthReport> = combine(
        workDayRepository.observeAllProfiles(),
        shiftTemplateRepository.observeAllProfiles(),
        settings,
        incomeAdjustmentRepository.observeAllProfiles(),
        _today,
    ) { records, templates, settingsValue, adjustments, today ->
        settingsValue?.let { configured ->
            DataHealthAnalyzer.analyze(
                records = records,
                templates = templates,
                settings = configured,
                adjustments = adjustments,
                today = today,
                profileCount = profiles.value.size,
            )
        } ?: DataHealthReport(
            issues = emptyList(),
            recordCount = records.size,
            profileCount = profiles.value.size,
            checkedAt = today,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DataHealthReport(
            issues = emptyList(),
            recordCount = 0,
            profileCount = 1,
            checkedAt = _today.value,
        ),
    )

    private val calendarOverrides = calendarRepository.overrides
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val importedHolidays = calendarRepository.importedHolidays
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val calendarState = combine(calendarOverrides, importedHolidays) { rows, holidays ->
        CalendarState(
            overrides = rows,
            holidays = holidays,
            catalog = HolidayCatalog.merged(holidays),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarState(emptyList(), emptyList(), HolidayCatalog.builtin),
    )

    private val configuredState = combine(
        settings,
        shiftTemplates,
        calendarState,
        profiles,
        activeProfileId,
    ) { settingsValue, templates, calendar, profileRows, activeId ->
        settingsValue?.let {
            ConfiguredState(it, templates, calendar, profileRows, activeId)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    private val profileState = combine(
        configuredState,
        incomeAdjustments,
    ) { configured, adjustments ->
        configured?.copy(
            adjustments = adjustments,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    val recordSearch: StateFlow<RecordSearchState> = combine(
        archiveRecords,
        _recordFilter,
        configuredState,
    ) { records, filter, configured ->
        val filtered = RecordSearch.filter(records, filter)
        RecordSearchState(
            filter = filter,
            results = filtered,
            summary = configured?.settings?.let { settingsValue ->
                WorkLedgerMath.summarize(
                    days = filtered,
                    standardMinutes = settingsValue.standardMinutes,
                    workdays = settingsValue.workdays,
                )
            } ?: MonthSummary(),
            totalRecords = records.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecordSearchState(filter = _recordFilter.value),
    )

    private val todayRecord = combine(activeProfileId, _today) { profileId, today ->
        profileId to today
    }
        .flatMapLatest { (profileId, today) ->
            workDayRepository.observeDate(today, profileId).map { record ->
                TodayRecordSnapshot(
                    requestedDate = today,
                    profileId = profileId,
                    record = record,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TodayRecordSnapshot(
                requestedDate = _today.value,
                profileId = DEFAULT_PROFILE_ID,
                record = null,
            ),
        )

    private val previousWorkDay = combine(_selectedDate, activeProfileId) { date, profileId ->
        date to profileId
    }
        .flatMapLatest { (date, profileId) ->
            workDayRepository.observeLatestBefore(date, profileId).map { record ->
                PreviousWorkDay(date, record)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PreviousWorkDay(_selectedDate.value, null),
        )

    private val navigation = combine(
        _selectedMonth,
        _selectedDate,
        _today,
    ) { month, date, today ->
        NavigationState(month, date, today)
    }

    val uiState: StateFlow<LedgerUiState?> = combine(
        navigation,
        historySnapshot,
        profileState,
        previousWorkDay,
        todayRecord,
    ) { navigationState, snapshot, configured, previous, todaySnapshot ->
        if (configured == null) {
            null
        } else {
            val userSettings = configured.settings
            val month = navigationState.month
            val date = navigationState.date
            val history = snapshot.records
                .takeIf {
                    snapshot.endMonth == month &&
                        snapshot.profileId == configured.activeProfileId
                }
                .orEmpty()
            val records = history.filter { YearMonth.from(it.date) == month }
            val actualHistory = history.filter { !it.date.isAfter(navigationState.today) }
            val cacheKey = InsightCacheKey(
                month = month,
                history = actualHistory,
                settings = userSettings,
                adjustments = configured.adjustments,
            )
            // Keep one hidden month on each side so the interactive trend chart
            // always has content to reveal while the user drags.
            if (cacheKey != insightCacheKey) {
                insightCache = (6 downTo -1).map { monthsAgo ->
                    WorkLedgerMath.buildMonthlyInsight(
                        month = month.minusMonths(monthsAgo.toLong()),
                        days = actualHistory,
                        settings = userSettings,
                        adjustments = configured.adjustments,
                    )
                }
                insightCacheKey = cacheKey
            }
            val insights = insightCache
            val selectedMonthInsight = insights.first { it.month == month }
            if (cacheKey != cycleInsightCacheKey) {
                cycleInsightCache = WorkLedgerMath.buildInsight(
                    month = month,
                    days = actualHistory,
                    settings = userSettings,
                    adjustments = configured.adjustments,
                )
                cycleInsightCacheKey = cacheKey
            }
            val cycleInsight = requireNotNull(cycleInsightCache)
            LedgerUiState(
                today = navigationState.today,
                selectedMonth = month,
                selectedDate = date,
                settings = userSettings,
                records = records,
                summary = selectedMonthInsight.summary,
                insights = insights,
                cycleInsight = cycleInsight,
                copyCandidate = previous.workDay
                    ?.takeIf { previous.requestedDate == date },
                todayRecord = todaySnapshot.record
                    ?.takeIf {
                        todaySnapshot.requestedDate == navigationState.today &&
                            todaySnapshot.profileId == configured.activeProfileId
                    },
                shiftTemplates = configured.templates,
                calendarOverrides = configured.calendar.overrides,
                holidayCatalog = configured.calendar.catalog,
                profiles = configured.profiles,
                activeProfileId = configured.activeProfileId,
                incomeAdjustments = configured.adjustments,
            )
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    init {
        viewModelScope.launch {
            while (true) {
                refreshToday()
                val nextMidnight = _today.value
                    .plusDays(1)
                    .atStartOfDay(clock.zone)
                    .toInstant()
                val waitMillis = Duration.between(clock.instant(), nextMidnight)
                    .toMillis()
                    .coerceAtLeast(1_000L)
                delay(waitMillis + 750L)
            }
        }
    }

    fun refreshToday() {
        val previousToday = _today.value
        val currentToday = LocalDate.now(clock)
        if (currentToday == previousToday) return

        val synchronized = synchronizeSelectionAfterTodayChange(
            previousToday = previousToday,
            currentToday = currentToday,
            selectedMonth = _selectedMonth.value,
            selectedDate = _selectedDate.value,
        )
        _today.value = currentToday
        if (synchronized.month != _selectedMonth.value) {
            _selectedMonth.value = synchronized.month
        }
        if (synchronized.date != _selectedDate.value) {
            _selectedDate.value = synchronized.date
        }
        persistSelection()
    }

    fun selectDate(date: LocalDate) {
        val targetMonth = YearMonth.from(date)
        if (targetMonth != _selectedMonth.value) {
            _selectedMonth.value = targetMonth
        }
        _selectedDate.value = date
        persistSelection()
    }

    fun shiftMonth(monthOffset: Long) {
        val nextMonth = _selectedMonth.value.plusMonths(monthOffset)
        val nextDay = _selectedDate.value.dayOfMonth.coerceAtMost(nextMonth.lengthOfMonth())
        _selectedMonth.value = nextMonth
        _selectedDate.value = nextMonth.atDay(nextDay)
        persistSelection()
    }

    fun goToToday() {
        val today = _today.value
        _selectedMonth.value = YearMonth.from(today)
        _selectedDate.value = today
        persistSelection()
    }

    fun goToMonth(month: YearMonth) {
        val nextDay = _selectedDate.value.dayOfMonth.coerceAtMost(month.lengthOfMonth())
        _selectedMonth.value = month
        _selectedDate.value = month.atDay(nextDay)
        persistSelection()
    }

    fun switchProfile(profileId: String) {
        viewModelScope.launch {
            val target = profiles.value.firstOrNull { it.id == profileId }
            if (target == null || profileId == activeProfileId.value) return@launch
            rememberSelection(activeProfileId.value)
            val restored = restoredSelection(profileId)
            settingsRepository.switchProfile(profileId)
            _selectedMonth.value = restored.first
            _selectedDate.value = restored.second
            persistSelection()
            _events.emit(LedgerEvent.ProfileSwitched(target.name))
        }
    }

    fun createProfile(name: String, colorKey: ShiftColorKey) {
        val cleanName = name.trim()
        val error = validateProfileName(cleanName)
        if (error != null) {
            _events.tryEmit(LedgerEvent.Error(error))
            return
        }
        if (profiles.value.size >= MAX_PROFILES) {
            _events.tryEmit(LedgerEvent.Error("最多保留 $MAX_PROFILES 份工作档案"))
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val profile = WorkProfile(
                id = "work-${UUID.randomUUID()}",
                name = cleanName,
                colorKey = colorKey,
                sortOrder = (profiles.value.maxOfOrNull(WorkProfile::sortOrder) ?: -1) + 1,
                createdAt = now,
                updatedAt = now,
            )
            runCatching {
                val sourceSettings = settingsRepository.settings.first()
                rememberSelection(activeProfileId.value)
                workProfileRepository.save(profile)
                shiftTemplateRepository.seedBuiltIns(profile.id)
                settingsRepository.createProfileSettings(profile.id, sourceSettings)
                settingsRepository.switchProfile(profile.id)
                _selectedMonth.value = YearMonth.from(_today.value)
                _selectedDate.value = _today.value
                persistSelection()
            }.onSuccess {
                _events.emit(LedgerEvent.ProfileSaved(profile.name))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                runCatching { workProfileRepository.delete(profile.id) }
                runCatching { shiftTemplateRepository.clearProfile(profile.id) }
                runCatching { settingsRepository.deleteProfileSettings(profile.id) }
                _events.emit(LedgerEvent.Error("新建工作失败，请重试"))
            }
        }
    }

    fun renameProfile(profileId: String, name: String) {
        val cleanName = name.trim()
        val error = validateProfileName(cleanName)
        if (error != null) {
            _events.tryEmit(LedgerEvent.Error(error))
            return
        }
        val profile = profiles.value.firstOrNull { it.id == profileId }
            ?: return
        viewModelScope.launch {
            runCatching {
                workProfileRepository.save(
                    profile.copy(
                        name = cleanName,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
            }.onSuccess {
                _events.emit(LedgerEvent.ProfileSaved(cleanName))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("重命名失败，请重试"))
            }
        }
    }

    fun deleteProfile(profileId: String) {
        if (profileId == DEFAULT_PROFILE_ID) {
            _events.tryEmit(LedgerEvent.Error("默认工作不能删除"))
            return
        }
        val profile = profiles.value.firstOrNull { it.id == profileId } ?: return
        if (profiles.value.size <= 1) {
            _events.tryEmit(LedgerEvent.Error("至少保留一份工作档案"))
            return
        }
        viewModelScope.launch {
            val wasActive = activeProfileId.value == profileId
            runCatching {
                if (wasActive) {
                    settingsRepository.switchProfile(DEFAULT_PROFILE_ID)
                }
                workDayRepository.clearProfile(profileId)
                shiftTemplateRepository.clearProfile(profileId)
                incomeAdjustmentRepository.clearProfile(profileId)
                settingsRepository.deleteProfileSettings(profileId)
                workProfileRepository.delete(profileId)
                if (wasActive) {
                    _selectedMonth.value = YearMonth.from(_today.value)
                    _selectedDate.value = _today.value
                }
                profile.name
            }.onSuccess { name ->
                _events.emit(LedgerEvent.ProfileDeleted(name))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("删除工作失败，请重试"))
            }
        }
    }

    private fun validateProfileName(name: String): String? = when {
        name.isEmpty() -> "请填写工作名称"
        name.length > MAX_PROFILE_NAME -> "工作名称最多 $MAX_PROFILE_NAME 个字"
        profiles.value.any { it.name.equals(name, ignoreCase = true) } ->
            "已有同名工作，请换一个名称"
        else -> null
    }

    private fun rememberSelection(profileId: String) {
        savedStateHandle["profile_month_$profileId"] = _selectedMonth.value.toString()
        savedStateHandle["profile_date_$profileId"] = _selectedDate.value.toString()
    }

    private fun restoredSelection(profileId: String): Pair<YearMonth, LocalDate> {
        val month = savedStateHandle.get<String>("profile_month_$profileId")
            ?.let { stored -> runCatching { YearMonth.parse(stored) }.getOrNull() }
            ?: YearMonth.from(_today.value)
        val date = savedStateHandle.get<String>("profile_date_$profileId")
            ?.let { stored -> runCatching { LocalDate.parse(stored) }.getOrNull() }
            ?.takeIf { YearMonth.from(it) == month }
            ?: if (month == YearMonth.from(_today.value)) {
                _today.value
            } else {
                month.atDay(1)
            }
        return month to date
    }

    private fun persistSelection() {
        savedStateHandle[KEY_SELECTED_MONTH] = _selectedMonth.value.toString()
        savedStateHandle[KEY_SELECTED_DATE] = _selectedDate.value.toString()
    }

    fun saveDay(draft: DayDraft): Boolean {
        val profileId = activeProfileId.value
        val saveKey = DaySaveKey(profileId, draft.date)
        if (!daySaveTracker.tryStart(saveKey)) return false

        viewModelScope.launch {
            try {
                val validationError = WorkDayValidator.validate(draft, _today.value)
                if (validationError != null) {
                    _events.emit(
                        LedgerEvent.DaySaveFailed(
                            profileId = profileId,
                            date = draft.date,
                            message = validationError,
                        ),
                    )
                    return@launch
                }

                runCatching {
                val template = draft.shiftTemplateId
                    ?.let { templateId ->
                        shiftTemplateRepository.findById(templateId, profileId)
                    }
                val now = System.currentTimeMillis()
                val normalizedTotal = if (draft.status == DayStatus.WORKING) {
                    draft.totalMinutes
                } else {
                    0
                }
                val normalizedOvertime = draft.overtimeMinutes
                    ?.takeIf { draft.status == DayStatus.WORKING }
                val normalizedStart = draft.startMinuteOfDay
                    ?.takeIf { draft.status == DayStatus.WORKING }
                val normalizedEnd = draft.endMinuteOfDay
                    ?.takeIf { draft.status == DayStatus.WORKING }
                val normalizedBreak = draft.breakMinutes
                    ?.takeIf { draft.status == DayStatus.WORKING }
                val normalizedRounding = draft.timeRoundingMinutes
                    ?.takeIf { draft.status == DayStatus.WORKING }
                val normalizedLeaveType = if (draft.status == DayStatus.LEAVE) {
                    draft.leaveType ?: LeaveType.PERSONAL
                } else {
                    null
                }
                val normalizedLeavePortion = if (draft.status == DayStatus.LEAVE) {
                    draft.leavePortion
                } else {
                    LeavePortion.FULL
                }
                val day = WorkDay(
                    // WorkDayDao.upsertPreservingId keeps the original id and
                    // createdAt for an existing date, so no pre-query is needed.
                    id = 0,
                    profileId = profileId,
                    date = draft.date,
                    status = draft.status,
                    shift = draft.shift,
                    totalMinutes = normalizedTotal,
                    regularMinutes = normalizedOvertime?.let {
                        (normalizedTotal - it).coerceAtLeast(0)
                    },
                    overtimeMinutes = normalizedOvertime,
                    startMinuteOfDay = normalizedStart,
                    endMinuteOfDay = normalizedEnd,
                    breakMinutes = normalizedBreak,
                    timeRoundingMinutes = normalizedRounding,
                    shiftTemplateId = template?.id
                        ?.takeIf { draft.status == DayStatus.WORKING },
                    shiftTemplateName = template?.name
                        ?.takeIf { draft.status == DayStatus.WORKING },
                    shiftShortLabel = template?.shortLabel
                        ?.takeIf { draft.status == DayStatus.WORKING },
                    shiftColorKey = template?.colorKey
                        ?.takeIf { draft.status == DayStatus.WORKING },
                    leaveType = normalizedLeaveType,
                    leavePortion = normalizedLeavePortion,
                    leavePaid = draft.leavePaid &&
                        draft.status == DayStatus.LEAVE,
                    note = draft.note.trim(),
                    createdAt = now,
                    updatedAt = now,
                )
                workDayRepository.save(day)
                }.onSuccess {
                    _events.emit(
                        LedgerEvent.DaySaved(
                            profileId = profileId,
                            date = draft.date,
                        ),
                    )
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    _events.emit(
                        LedgerEvent.DaySaveFailed(
                            profileId = profileId,
                            date = draft.date,
                            message = "保存失败，请重试",
                        ),
                    )
                }
            } finally {
                daySaveTracker.finish(saveKey)
            }
        }
        return true
    }

    fun deleteDay(date: LocalDate) {
        viewModelScope.launch {
            runCatching {
                val record = workDayRepository.findByDate(date, activeProfileId.value)
                    ?: error("Record not found")
                workDayRepository.delete(date, activeProfileId.value)
                record
            }.onSuccess { record ->
                _events.emit(LedgerEvent.DayDeleted(record))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("删除失败，请重试"))
            }
        }
    }

    fun restoreDay(record: WorkDay) {
        viewModelScope.launch {
            runCatching {
                check(
                    workDayRepository.findByDate(record.date, record.profileId) == null,
                ) {
                    "A newer record exists"
                }
                workDayRepository.save(record.copy(updatedAt = System.currentTimeMillis()))
            }.onSuccess {
                _events.emit(LedgerEvent.DayRestored(record.date))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                val message = if (error is IllegalStateException) {
                    "这一天已有新记录，未执行撤销"
                } else {
                    "恢复失败，请重试"
                }
                _events.emit(LedgerEvent.Error(message))
            }
        }
    }

    /**
     * 一次性收入只写入指定的工资周期，不会按自然月重复进入其它周期。
     */
    fun saveIncomeAdjustment(
        existingId: Long?,
        cycle: PayCycle,
        type: IncomeAdjustmentType,
        amountCents: Long,
        note: String,
    ) {
        viewModelScope.launch {
            val cleanNote = note.trim()
            val validationError = when {
                amountCents !in 1..WorkLedgerMath.MAX_MONEY_CENTS.toLong() ->
                    "请输入有效金额"
                cleanNote.length > MAX_ADJUSTMENT_NOTE ->
                    "备注最多 $MAX_ADJUSTMENT_NOTE 个字"
                cycle.end.isBefore(cycle.start) -> "工资周期无效"
                else -> null
            }
            if (validationError != null) {
                _events.emit(LedgerEvent.Error(validationError))
                return@launch
            }

            runCatching {
                val profileId = activeProfileId.value
                val existing = existingId?.let { id ->
                    incomeAdjustmentRepository.findById(id, profileId)
                        ?: error("Adjustment not found")
                }
                val now = clock.instant().toEpochMilli()
                incomeAdjustmentRepository.save(
                    IncomeAdjustment(
                        id = existing?.id ?: 0,
                        profileId = profileId,
                        cycleStart = cycle.start,
                        cycleEnd = cycle.end,
                        type = type,
                        amountCents = amountCents,
                        note = cleanNote,
                        createdAt = existing?.createdAt ?: now,
                        updatedAt = now,
                    ),
                )
                type.label
            }.onSuccess { label ->
                _events.emit(LedgerEvent.IncomeAdjustmentSaved(label))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("一次性收入保存失败，请重试"))
            }
        }
    }

    fun deleteIncomeAdjustment(adjustment: IncomeAdjustment) {
        viewModelScope.launch {
            runCatching {
                check(
                    incomeAdjustmentRepository.delete(
                        adjustment.id,
                        activeProfileId.value,
                    ),
                ) { "Adjustment not found" }
                adjustment.type.label
            }.onSuccess { label ->
                _events.emit(LedgerEvent.IncomeAdjustmentDeleted(label))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("删除一次性收入失败，请重试"))
            }
        }
    }

    fun prepareRecordSearch(month: YearMonth) {
        if (savedStateHandle.get<Boolean>(KEY_RECORD_FILTER_INITIALIZED) == true) {
            return
        }
        setRecordFilter(
            RecordFilter(
                startDate = month.atDay(1),
                endDate = month.atEndOfMonth(),
            ),
        )
    }

    fun setRecordFilter(filter: RecordFilter) {
        val normalized = filter.normalized()
        _recordFilter.value = normalized
        savedStateHandle[KEY_RECORD_FILTER_INITIALIZED] = true
        savedStateHandle[KEY_RECORD_FILTER_START] = normalized.startDate?.toString()
        savedStateHandle[KEY_RECORD_FILTER_END] = normalized.endDate?.toString()
        savedStateHandle[KEY_RECORD_FILTER_STATUSES] =
            normalized.statuses.joinToString(",") { it.name }
        savedStateHandle[KEY_RECORD_FILTER_SHIFTS] =
            normalized.shifts.joinToString(",") { it.name }
        savedStateHandle[KEY_RECORD_FILTER_QUERY] = normalized.noteQuery
    }

    fun batchUpdateStatus(
        dates: Set<LocalDate>,
        status: DayStatus,
    ) {
        if (dates.isEmpty()) {
            _events.tryEmit(LedgerEvent.Error("请先选择记录"))
            return
        }
        viewModelScope.launch {
            runCatching {
                val settingsValue = settingsRepository.settings.first()
                val records = workDayRepository.getByDates(dates, activeProfileId.value)
                check(records.isNotEmpty()) { "No records" }
                val updated = RecordBatchEdit.applyStatus(
                    records = records,
                    status = status,
                    standardMinutes = settingsValue.standardMinutes,
                    updatedAt = System.currentTimeMillis(),
                )
                workDayRepository.saveAll(updated)
                updated.size
            }.onSuccess { count ->
                _events.emit(
                    LedgerEvent.RecordsBatchUpdated(
                        "已将 $count 条记录设为${status.label}",
                    ),
                )
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("批量修改状态失败，请重试"))
            }
        }
    }

    fun batchUpdateShift(
        dates: Set<LocalDate>,
        shift: ShiftType,
    ) {
        if (dates.isEmpty()) {
            _events.tryEmit(LedgerEvent.Error("请先选择记录"))
            return
        }
        viewModelScope.launch {
            runCatching {
                val records = workDayRepository.getByDates(dates, activeProfileId.value)
                check(records.isNotEmpty()) { "No records" }
                val updated = RecordBatchEdit.applyShift(
                    records = records,
                    shift = shift,
                    updatedAt = System.currentTimeMillis(),
                )
                workDayRepository.saveAll(updated)
                updated.size
            }.onSuccess { count ->
                _events.emit(
                    LedgerEvent.RecordsBatchUpdated(
                        "已将 $count 条记录改为${shift.label}",
                    ),
                )
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("批量修改班次失败，请重试"))
            }
        }
    }

    fun batchDelete(dates: Set<LocalDate>) {
        if (dates.isEmpty()) {
            _events.tryEmit(LedgerEvent.Error("请先选择记录"))
            return
        }
        viewModelScope.launch {
            runCatching {
                val deleted = workDayRepository.deleteAll(dates, activeProfileId.value)
                check(deleted.isNotEmpty()) { "No records" }
                deleted
            }.onSuccess { records ->
                _events.emit(LedgerEvent.RecordsBatchDeleted(records))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("批量删除失败，记录未受影响"))
            }
        }
    }

    fun restoreDeletedRecords(records: List<WorkDay>) {
        if (records.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                workDayRepository.restoreAllIfAbsent(records)
                records.size
            }.onSuccess { count ->
                _events.emit(LedgerEvent.RecordsBatchRestored(count))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                val message = if (error is IllegalStateException) {
                    "部分日期已有新记录，未执行批量撤销"
                } else {
                    "恢复失败，请重试"
                }
                _events.emit(LedgerEvent.Error(message))
            }
        }
    }

    fun prepareCsvExport() {
        viewModelScope.launch {
            runCatching {
                val profileId = activeProfileId.value
                val records = workDayRepository.getAll()
                    .filter { it.profileId == profileId }
                check(records.isNotEmpty()) { "No records" }
                WorkDayCsv.encode(records)
            }.onSuccess { content ->
                _events.emit(
                    LedgerEvent.CsvExportReady(
                        content = content,
                        suggestedName = "记一笔-${_today.value}.csv",
                    ),
                )
            }.onFailure { error ->
                if (error is CancellationException) throw error
                val message = if (error is IllegalStateException) {
                    "还没有可导出的记录"
                } else {
                    "导出准备失败，请重试"
                }
                _events.emit(LedgerEvent.Error(message))
            }
        }
    }

    fun previewCsvImport(sourceName: String, text: String) {
        viewModelScope.launch {
            val result = WorkDayCsv.decode(text)
            if (result.days.isEmpty()) {
                _events.emit(LedgerEvent.Error("没有找到可导入的记录"))
                return@launch
            }
            _events.emit(
                LedgerEvent.CsvImportReview(
                    CsvImportPreview(
                        sourceName = sourceName,
                        days = result.days,
                        skippedRows = result.skippedRows,
                        duplicateDates = result.duplicateDates,
                        rowCount = result.rowCount,
                        mapping = result.mapping,
                        rowIssues = result.rowIssues,
                        duplicateDateDetails = result.duplicateDateDetails,
                    ),
                ),
            )
        }
    }

    fun importCsv(preview: CsvImportPreview) {
        viewModelScope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                val profileId = activeProfileId.value
                val records = preview.days.map { day ->
                    day.copy(
                        profileId = profileId,
                        createdAt = day.createdAt.takeIf { it > 0 } ?: now,
                        updatedAt = now,
                    )
                }
                workDayRepository.saveAll(records)
            }.onSuccess {
                _events.emit(
                    LedgerEvent.CsvImported(
                        importedDays = preview.days.size,
                        skippedRows = preview.skippedRows,
                        duplicateDates = preview.duplicateDates,
                    ),
                )
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("导入失败，原有记录未受影响"))
            }
        }
    }

    fun prepareBackupExport() {
        viewModelScope.launch {
            runCatching {
                buildBackup(BackupScope.FULL)
            }.onSuccess { backup ->
                _events.emit(
                    LedgerEvent.BackupExportReady(
                        content = BackupCodec.encode(backup),
                        suggestedName = "记一笔-完整备份-${_today.value}.json",
                    ),
                )
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("完整备份准备失败，请重试"))
            }
        }
    }

    fun prepareSettingsOnlyBackupExport() {
        viewModelScope.launch {
            runCatching {
                buildBackup(BackupScope.SETTINGS_ONLY)
            }.onSuccess { backup ->
                _events.emit(
                    LedgerEvent.BackupExportReady(
                        content = BackupCodec.encode(backup),
                        suggestedName = "记一笔-设置备份-${_today.value}.json",
                    ),
                )
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("设置备份准备失败，请重试"))
            }
        }
    }

    fun prepareEncryptedBackupExport(password: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.Default) {
                    EncryptedBackupCodec.encrypt(
                        plaintext = BackupCodec.encode(buildBackup(BackupScope.FULL)),
                        password = password,
                    )
                }
            }.onSuccess { content ->
                _events.emit(
                    LedgerEvent.BackupExportReady(
                        content = content,
                        suggestedName = "记一笔-加密备份-${_today.value}.json",
                        encrypted = true,
                    ),
                )
            }.onFailure { error ->
                if (error is CancellationException) throw error
                val message = (error as? EncryptedBackupException)?.message
                    ?: "加密备份准备失败，请重试"
                _events.emit(LedgerEvent.Error(message))
            }
        }
    }

    private suspend fun buildBackup(
        scope: BackupScope = BackupScope.FULL,
    ): WorkLedgerBackup {
        val stored = backupRepository.snapshot()
        val settingsValue = settingsRepository.settings.first()
        val profileSettings = if (scope == BackupScope.FULL) {
            settingsRepository.snapshotProfiles(
                stored.profiles.map(WorkProfile::id),
            )
        } else {
            emptyMap()
        }
        return WorkLedgerBackup(
            appVersion = BuildConfig.VERSION_NAME,
            exportedAt = clock.instant().toString(),
            records = stored.records.takeIf { scope == BackupScope.FULL }.orEmpty(),
            shiftTemplates = stored.shiftTemplates
                .takeIf { scope == BackupScope.FULL }
                .orEmpty(),
            settings = settingsValue,
            calendarOverrides = stored.calendarOverrides
                .takeIf { scope == BackupScope.FULL }
                .orEmpty(),
            holidayEntries = stored.holidayEntries
                .takeIf { scope == BackupScope.FULL }
                .orEmpty(),
            profiles = stored.profiles
                .takeIf { scope == BackupScope.FULL }
                .orEmpty()
                .map { profile ->
                    ProfileBackup(
                        profile = profile,
                        settings = profileSettings[profile.id] ?: settingsValue,
                    )
                },
            activeProfileId = activeProfileId.value,
            incomeAdjustments = stored.incomeAdjustments
                .takeIf { scope == BackupScope.FULL }
                .orEmpty(),
            backupScope = scope,
        )
    }

    fun previewBackupImport(sourceName: String, text: String) {
        viewModelScope.launch {
            runCatching { BackupCodec.decode(text) }
                .onSuccess { backup ->
                    val preview = buildBackupPreview(
                        sourceName = sourceName,
                        sourceSizeBytes = text.toByteArray(Charsets.UTF_8).size.toLong(),
                        encrypted = false,
                        backup = backup,
                    )
                    _events.emit(
                        LedgerEvent.BackupImportReview(
                            preview,
                        ),
                    )
                }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    val message = (error as? BackupFormatException)?.message
                        ?: "备份文件无法读取"
                    _events.emit(LedgerEvent.Error(message))
                }
        }
    }

    fun previewEncryptedBackupImport(
        sourceName: String,
        containerText: String,
        password: String,
    ) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.Default) {
                    val plaintext = EncryptedBackupCodec.decrypt(containerText, password)
                    BackupCodec.decode(plaintext)
                }
            }.onSuccess { backup ->
                val preview = buildBackupPreview(
                    sourceName = sourceName,
                    sourceSizeBytes = containerText.toByteArray(Charsets.UTF_8).size.toLong(),
                    encrypted = true,
                    backup = backup,
                )
                _events.emit(
                    LedgerEvent.BackupImportReview(
                        preview,
                    ),
                )
            }.onFailure { error ->
                if (error is CancellationException) throw error
                val message = (error as? EncryptedBackupException)?.message
                    ?: (error as? BackupFormatException)?.message
                    ?: "加密备份无法读取"
                _events.emit(LedgerEvent.Error(message))
            }
        }
    }

    private suspend fun buildBackupPreview(
        sourceName: String,
        sourceSizeBytes: Long,
        encrypted: Boolean,
        backup: WorkLedgerBackup,
    ): BackupImportPreview {
        val current = backupRepository.snapshot()
        val currentSettings = settingsRepository.settings.first()
        return BackupImportPreview(
            sourceName = sourceName,
            backup = backup,
            sourceSizeBytes = sourceSizeBytes,
            encrypted = encrypted,
            differences = BackupComparator.diff(
                current = current,
                currentSettings = currentSettings,
                currentActiveProfileId = activeProfileId.value,
                incoming = backup,
            ),
        )
    }

    fun prepareDiagnosticExport() {
        viewModelScope.launch {
            runCatching {
                val report = DataHealthAnalyzer.analyze(
                    records = workDayRepository.getAll(),
                    templates = shiftTemplateRepository.getAll(),
                    settings = settingsRepository.settings.first(),
                    adjustments = incomeAdjustmentRepository.getAll(),
                    today = _today.value,
                    profileCount = profiles.value.size,
                )
                report.toDiagnosticText(BuildConfig.VERSION_NAME)
            }.onSuccess { content ->
                _events.emit(
                    LedgerEvent.DiagnosticReady(
                        content = content,
                        suggestedName = "记一笔-诊断摘要-${_today.value}.txt",
                    ),
                )
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("诊断摘要生成失败，请重试"))
            }
        }
    }

    fun restoreBackup(preview: BackupImportPreview) {
        viewModelScope.launch {
            if (preview.settingsOnly) {
                runCatching {
                    settingsRepository.restoreAll(preview.backup.settings)
                }.onSuccess {
                    _events.emit(
                        LedgerEvent.BackupImported(
                            recordCount = 0,
                            templateCount = 0,
                            settingsOnly = true,
                        ),
                    )
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    _events.emit(
                        LedgerEvent.Error("设置恢复失败，原有设置与记录均未改动"),
                    )
                }
                return@launch
            }

            data class PreviousRestoreState(
                val data: StoredLedgerData,
                val settings: Map<String, UserSettings>,
                val activeId: String,
            )

            val outcome = applyWithRollback(
                capture = {
                    val data = backupRepository.snapshot()
                    PreviousRestoreState(
                        data = data,
                        settings = settingsRepository.snapshotProfiles(
                            data.profiles.map(WorkProfile::id),
                        ),
                        activeId = activeProfileId.value,
                    )
                },
                apply = {
                    settingsRepository.restoreProfiles(
                        profiles = preview.backup.profiles.associate { profileBackup ->
                            profileBackup.profile.id to profileBackup.settings
                        },
                        activeId = preview.backup.activeProfileId,
                    )
                    backupRepository.replaceAll(
                        StoredLedgerData(
                            records = preview.backup.records,
                            shiftTemplates = preview.backup.shiftTemplates,
                            calendarOverrides = preview.backup.calendarOverrides,
                            holidayEntries = preview.backup.holidayEntries,
                            profiles = preview.backup.profiles.map(ProfileBackup::profile),
                            incomeAdjustments = preview.backup.incomeAdjustments,
                        ),
                    )
                },
                rollback = { previous ->
                    settingsRepository.restoreProfiles(
                        profiles = previous.settings,
                        activeId = previous.activeId,
                    )
                    backupRepository.replaceAll(previous.data)
                },
            )

            when (outcome) {
                RestoreApplyOutcome.Applied -> {
                    _events.emit(
                        LedgerEvent.BackupImported(
                            recordCount = preview.recordCount,
                            templateCount = preview.templateCount,
                            overrideCount = preview.overrideCount,
                            holidayCount = preview.holidayCount,
                            adjustmentCount = preview.adjustmentCount,
                        ),
                    )
                }

                is RestoreApplyOutcome.CaptureFailed -> {
                    _events.emit(LedgerEvent.Error("无法读取当前数据，恢复已取消"))
                }

                is RestoreApplyOutcome.RolledBack -> {
                    _events.emit(LedgerEvent.Error("恢复失败，原有数据已完整回滚"))
                }

                is RestoreApplyOutcome.RollbackFailed -> {
                    _events.emit(
                        LedgerEvent.Error(
                            "恢复与自动回滚均失败，请立即从另一份备份恢复",
                        ),
                    )
                }
            }
        }
    }

    fun completeSetup(
        standardMinutes: Int,
        workdays: Set<DayOfWeek>,
        defaultShift: ShiftType,
        dayEditorPresentation: DayEditorPresentation,
    ) {
        saveSettings(
            standardMinutes = standardMinutes,
            workdays = workdays,
            defaultShift = defaultShift,
            dayEditorPresentation = dayEditorPresentation,
        )
    }

    /** 保存或替换某一天的自定义标记。日期是主键，重复设置只保留最新一条。 */
    fun saveCalendarOverride(
        date: LocalDate,
        type: CalendarOverrideType,
        label: String = "",
        note: String = "",
    ) {
        viewModelScope.launch {
            val trimmedLabel = label.trim()
            val trimmedNote = note.trim()
            if (trimmedLabel.length > CalendarRepository.MAX_LABEL) {
                _events.emit(
                    LedgerEvent.Error("名称最多 ${CalendarRepository.MAX_LABEL} 个字"),
                )
                return@launch
            }
            if (trimmedNote.length > CalendarRepository.MAX_NOTE) {
                _events.emit(
                    LedgerEvent.Error("备注最多 ${CalendarRepository.MAX_NOTE} 个字"),
                )
                return@launch
            }
            runCatching {
                calendarRepository.saveOverride(
                    date = date,
                    type = type,
                    label = trimmedLabel,
                    note = trimmedNote,
                    timestamp = clock.instant().toEpochMilli(),
                )
            }.onSuccess {
                _events.emit(LedgerEvent.CalendarOverrideSaved(date, type.label))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("保存失败，日期未改动"))
            }
        }
    }

    fun removeCalendarOverride(date: LocalDate) {
        viewModelScope.launch {
            runCatching { calendarRepository.removeOverride(date) }
                .onSuccess { _events.emit(LedgerEvent.CalendarOverrideRemoved(date)) }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    _events.emit(LedgerEvent.Error("移除失败，请稍后重试"))
                }
        }
    }

    /** 导入本地节假日更新包，按年度整年替换，不删除其它年份数据。 */
    fun importHolidayUpdatePack(text: String) {
        viewModelScope.launch {
            val pack = runCatching { HolidayUpdatePackCodec.decode(text) }
                .getOrElse { error ->
                    if (error is CancellationException) throw error
                    _events.emit(
                        LedgerEvent.Error(
                            (error as? HolidayPackFormatException)?.message
                                ?: "更新包无法读取",
                        ),
                    )
                    return@launch
                }
            runCatching { calendarRepository.applyUpdatePack(pack) }
                .onSuccess { holidayCount ->
                    _events.emit(
                        LedgerEvent.HolidayPackImported(
                            yearCount = pack.years.size,
                            holidayCount = holidayCount,
                        ),
                    )
                }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    _events.emit(LedgerEvent.Error("导入失败，原有节假日数据未改动"))
                }
        }
    }

    fun removeImportedHolidayYear(year: Int) {
        viewModelScope.launch {
            runCatching { calendarRepository.removeImportedYear(year) }
                .onSuccess { _events.emit(LedgerEvent.HolidayPackYearRemoved(year)) }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    _events.emit(LedgerEvent.Error("移除失败，请稍后重试"))
                }
        }
    }

    /** 生成可编辑的更新包模板，用户在自己电脑上填好年份后再导入。 */
    fun prepareHolidayPackTemplate(year: Int) {
        viewModelScope.launch {
            val template = HolidayUpdatePack(
                source = "记一笔模板",
                years = listOf(
                    HolidayPackYear(
                        year = year,
                        holidays = listOf(
                            ChinaHoliday(
                                name = "示例假期",
                                start = LocalDate.of(year, 1, 1),
                                end = LocalDate.of(year, 1, 3),
                                makeupWorkdays = setOf(LocalDate.of(year, 1, 4)),
                                isConfirmed = true,
                            ),
                        ),
                    ),
                ),
            )
            _events.emit(
                LedgerEvent.HolidayPackTemplateReady(
                    content = HolidayUpdatePackCodec.encode(template),
                    suggestedName = "记一笔-节假日更新包-$year.json",
                ),
            )
        }
    }

    fun updateIncomeSettings(updated: UserSettings) {
        beginSettingsSave("收入设置")
        viewModelScope.launch {
            runCatching {
                settingsRepository.saveIncomeSettings(
                    mode = updated.incomeMode,
                    hourlyRateCents = updated.hourlyRateCents,
                    monthlySalaryCents = updated.monthlySalaryCents,
                    workdayOvertimeMultiplierBp =
                        updated.workdayOvertimeMultiplierBp,
                    offdayOvertimeMultiplierBp =
                        updated.offdayOvertimeMultiplierBp,
                    fixedAllowanceCents = updated.fixedAllowanceCents,
                    attendanceBonusCents = updated.attendanceBonusCents,
                    mealAllowanceCents = updated.mealAllowanceCents,
                    transportAllowanceCents = updated.transportAllowanceCents,
                    deductionCents = updated.deductionCents,
                    monthlyIncomeTargetCents = updated.monthlyIncomeTargetCents,
                    monthlyTargetMinutes = updated.monthlyTargetMinutes,
                    payCycleStartDay = updated.payCycleStartDay,
                    payCycleEndDay = updated.payCycleEndDay,
                )
            }.onSuccess {
                finishSettingsSave("收入设置", announce = true)
            }.onFailure { error ->
                if (error is CancellationException) throw error
                failSettingsSave("收入设置", "收入设置保存失败，请重试")
                _events.emit(LedgerEvent.Error("收入设置保存失败，请重试"))
            }
        }
    }

    fun updateWorkSettings(
        standardMinutes: Int,
        workdays: Set<DayOfWeek>,
        defaultShift: ShiftType,
        defaultTimeEntryMode: TimeEntryMode,
        timeRoundingMinutes: Int,
        dayEditorPresentation: DayEditorPresentation,
    ) {
        beginSettingsSave("工时设置")
        viewModelScope.launch {
            if (workdays.isEmpty()) {
                failSettingsSave("工时设置", "至少选择一个工作日")
                _events.emit(LedgerEvent.Error("至少选择一个工作日"))
                return@launch
            }
            runCatching {
                settingsRepository.saveWorkSettings(
                    standardMinutes = standardMinutes,
                    workdays = workdays,
                    defaultShift = defaultShift,
                    defaultTimeEntryMode = defaultTimeEntryMode,
                    timeRoundingMinutes = timeRoundingMinutes,
                    dayEditorPresentation = dayEditorPresentation,
                )
            }.onSuccess {
                finishSettingsSave("工时设置", announce = true)
            }.onFailure { error ->
                if (error is CancellationException) throw error
                failSettingsSave("工时设置", "工时设置保存失败，请重试")
                _events.emit(LedgerEvent.Error("工时设置保存失败，请重试"))
            }
        }
    }

    fun updateDayEditorPresentation(presentation: DayEditorPresentation) {
        beginSettingsSave("面板设置")
        dayEditorPresentationSaveJob?.cancel()
        dayEditorPresentationSaveJob = viewModelScope.launch {
            runCatching {
                settingsRepository.saveDayEditorPresentation(presentation)
            }.onSuccess {
                finishSettingsSave("面板设置")
            }.onFailure { error ->
                if (error is CancellationException) throw error
                failSettingsSave("面板设置", "面板设置保存失败，请重试")
                _events.emit(LedgerEvent.Error("面板设置保存失败，请重试"))
            }
        }
    }

    fun updateReduceMotion(reduceMotion: Boolean) {
        beginSettingsSave("动效设置")
        reduceMotionSaveJob?.cancel()
        reduceMotionSaveJob = viewModelScope.launch {
            runCatching {
                settingsRepository.saveReduceMotion(reduceMotion)
            }.onSuccess {
                finishSettingsSave("动效设置")
            }.onFailure { error ->
                if (error is CancellationException) throw error
                failSettingsSave("动效设置", "动效设置保存失败，请重试")
                _events.emit(LedgerEvent.Error("动效设置保存失败，请重试"))
            }
        }
    }

    fun updateLiquidGlassEnabled(enabled: Boolean) {
        beginSettingsSave("外观设置")
        liquidGlassSaveJob?.cancel()
        liquidGlassSaveJob = viewModelScope.launch {
            runCatching {
                settingsRepository.saveLiquidGlassEnabled(enabled)
            }.onSuccess {
                finishSettingsSave("外观设置")
            }.onFailure { error ->
                if (error is CancellationException) throw error
                failSettingsSave("外观设置", "外观设置保存失败，请重试")
                _events.emit(LedgerEvent.Error("外观设置保存失败，请重试"))
            }
        }
    }

    fun updateBottomBarBackgroundOpacity(percent: Int) {
        beginSettingsSave("底栏透明度")
        bottomBarBackgroundOpacitySaveJob?.cancel()
        bottomBarBackgroundOpacitySaveJob = viewModelScope.launch {
            delay(SETTINGS_WRITE_SETTLE_DELAY_MS)
            runCatching {
                settingsRepository.saveBottomBarBackgroundOpacity(percent)
            }.onSuccess {
                finishSettingsSave("底栏透明度")
            }.onFailure { error ->
                if (error is CancellationException) throw error
                failSettingsSave("底栏透明度", "底栏透明度保存失败，请重试")
                _events.emit(LedgerEvent.Error("底栏透明度保存失败，请重试"))
            }
        }
    }

    fun updateSheetBackgroundOpacity(percent: Int) {
        beginSettingsSave("记一笔面板透明度")
        sheetBackgroundOpacitySaveJob?.cancel()
        sheetBackgroundOpacitySaveJob = viewModelScope.launch {
            delay(SETTINGS_WRITE_SETTLE_DELAY_MS)
            runCatching {
                settingsRepository.saveSheetBackgroundOpacity(percent)
            }.onSuccess {
                finishSettingsSave("记一笔面板透明度")
            }.onFailure { error ->
                if (error is CancellationException) throw error
                failSettingsSave(
                    "记一笔面板透明度",
                    "记一笔面板透明度保存失败，请重试",
                )
                _events.emit(
                    LedgerEvent.Error("记一笔面板透明度保存失败，请重试"),
                )
            }
        }
    }

    fun updateLiquidGlassIntensity(percent: Int) {
        beginSettingsSave("液态玻璃透明度")
        liquidGlassIntensitySaveJob?.cancel()
        liquidGlassIntensitySaveJob = viewModelScope.launch {
            delay(SETTINGS_WRITE_SETTLE_DELAY_MS)
            runCatching {
                settingsRepository.saveLiquidGlassIntensity(percent)
            }.onSuccess {
                finishSettingsSave("液态玻璃透明度")
            }.onFailure { error ->
                if (error is CancellationException) throw error
                failSettingsSave("液态玻璃透明度", "液态玻璃透明度保存失败，请重试")
                _events.emit(
                    LedgerEvent.Error("液态玻璃透明度保存失败，请重试"),
                )
            }
        }
    }

    fun updateMiuixExperimentalEnabled(enabled: Boolean) {
        beginSettingsSave("实验功能")
        miuixSaveJob?.cancel()
        miuixSaveJob = viewModelScope.launch {
            runCatching {
                settingsRepository.saveMiuixExperimentalEnabled(enabled)
            }.onSuccess {
                finishSettingsSave("实验功能")
            }.onFailure { error ->
                if (error is CancellationException) throw error
                failSettingsSave("实验功能", "实验功能保存失败，请重试")
                _events.emit(LedgerEvent.Error("实验功能保存失败，请重试"))
            }
        }
    }

    fun updateReminderSettings(updated: UserSettings) {
        beginSettingsSave("提醒设置")
        viewModelScope.launch {
            runCatching {
                settingsRepository.saveReminderSettings(
                    endOfDayEnabled = updated.endOfDayReminderEnabled,
                    endOfDayMinuteOfDay = updated.endOfDayReminderMinuteOfDay,
                    workdaysOnly = updated.reminderWorkdaysOnly,
                    monthEndEnabled = updated.monthEndReminderEnabled,
                    backupEnabled = updated.backupReminderEnabled,
                    backupIntervalDays = updated.backupReminderIntervalDays,
                    backupAnchorEpochDay = updated.backupReminderAnchorEpochDay,
                )
            }.onSuccess {
                finishSettingsSave("提醒设置", announce = true)
            }.onFailure { error ->
                if (error is CancellationException) throw error
                failSettingsSave("提醒设置", "提醒设置保存失败，请重试")
                _events.emit(LedgerEvent.Error("提醒设置保存失败，请重试"))
            }
        }
    }

    fun setAppLockPin(pin: String) {
        viewModelScope.launch {
            runCatching { appLockRepository.setPin(pin) }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    _events.emit(LedgerEvent.Error("应用锁 PIN 保存失败，请重试"))
                }
        }
    }

    fun setAppLockPattern(pattern: String) {
        val points = AppLockCodec.decodePattern(pattern)
        if (points == null || !AppLockCodec.isValidPattern(points)) {
            viewModelScope.launch {
                _events.emit(LedgerEvent.Error("图案至少连接 4 个点，且不能重复"))
            }
            return
        }
        viewModelScope.launch {
            runCatching { appLockRepository.setPattern(points) }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    _events.emit(LedgerEvent.Error("应用锁图案保存失败，请重试"))
                }
        }
    }

    fun setAppLockMethod(method: AppLockMethod) {
        viewModelScope.launch {
            runCatching { appLockRepository.setMethod(method) }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    _events.emit(LedgerEvent.Error("解锁方式切换失败，请重试"))
                }
        }
    }

    fun enableAppLock() {
        viewModelScope.launch {
            runCatching { appLockRepository.setEnabled(true) }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    _events.emit(LedgerEvent.Error("应用锁开启失败，请重试"))
                }
        }
    }

    fun disableAppLock() {
        viewModelScope.launch {
            runCatching { appLockRepository.setEnabled(false) }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    _events.emit(LedgerEvent.Error("应用锁关闭失败，请重试"))
                }
        }
    }

    fun setAppLockBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { appLockRepository.setBiometricEnabled(enabled) }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    _events.emit(LedgerEvent.Error("生物识别设置保存失败，请重试"))
                }
        }
    }

    suspend fun verifyAppLockPin(pin: String): Boolean =
        runCatching { appLockRepository.verifyPin(pin) }.getOrDefault(false)

    suspend fun verifyAppLockPattern(pattern: String): Boolean =
        runCatching { appLockRepository.verifyPattern(pattern) }.getOrDefault(false)

    fun saveShiftTemplate(template: ShiftTemplate) {
        viewModelScope.launch {
            val cleanName = template.name.trim()
            val cleanShortLabel = template.shortLabel.trim()
            val validationError = when {
                cleanName.isEmpty() -> "请填写班次名称"
                cleanName.length > 20 -> "班次名称最多 20 个字"
                cleanShortLabel.isEmpty() -> "请填写日历简称"
                cleanShortLabel.length > 4 -> "日历简称最多 4 个字"
                template.timeRoundingMinutes !in WorkLedgerMath.supportedTimeRounding ->
                    "请选择有效的时间取整规则"
                template.breakMinutes < 0 ||
                    template.breakMinutes > WorkLedgerMath.MAX_DAY_MINUTES ->
                    "休息时长超出范围"
                template.calculation == null ->
                    "上下班时间无效，休息时长需小于在岗时长"
                else -> null
            }
            if (validationError != null) {
                _events.emit(LedgerEvent.Error(validationError))
                return@launch
            }

            runCatching {
                val profileId = activeProfileId.value
                val allTemplates = shiftTemplateRepository.getAll()
                    .filter { it.profileId == profileId }
                if (
                    allTemplates.any { existing ->
                        existing.id != template.id &&
                            existing.name.equals(cleanName, ignoreCase = true)
                    }
                ) {
                    error("已有同名班次")
                }
                val existing = template.id
                    .takeIf(String::isNotBlank)
                    ?.let { id -> allTemplates.firstOrNull { it.id == id } }
                val now = System.currentTimeMillis()
                val saved = template.copy(
                    id = existing?.id
                        ?: template.id.takeIf(String::isNotBlank)
                        ?: "custom-${UUID.randomUUID()}",
                    profileId = profileId,
                    name = cleanName,
                    shortLabel = cleanShortLabel,
                    builtIn = existing?.builtIn ?: template.builtIn,
                    sortOrder = existing?.sortOrder
                        ?: (allTemplates.maxOfOrNull(ShiftTemplate::sortOrder) ?: -1) + 1,
                    createdAt = existing?.createdAt
                        ?: template.createdAt.takeIf { it > 0 }
                        ?: now,
                    updatedAt = now,
                )
                shiftTemplateRepository.save(saved)
                saved.name
            }.onSuccess { name ->
                _events.emit(LedgerEvent.ShiftTemplateSaved(name))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                val message = if (error.message == "已有同名班次") {
                    "已有同名班次，请换一个名称"
                } else {
                    "班次保存失败，请重试"
                }
                _events.emit(LedgerEvent.Error(message))
            }
        }
    }

    fun deleteShiftTemplate(template: ShiftTemplate) {
        viewModelScope.launch {
            if (template.builtIn) {
                _events.emit(LedgerEvent.Error("内置班次可以编辑，但不能删除"))
                return@launch
            }
            runCatching {
                val settingsValue = settingsRepository.settings.first()
                val usedByRotation = RotationPlan.fromSettings(settingsValue)
                    ?.slots
                    ?.any { slot ->
                        slot is RotationSlot.Shift && slot.templateId == template.id
                    }
                    ?: false
                check(!usedByRotation) { "轮班计划正在使用这个班次" }
                shiftTemplateRepository.delete(
                    template.copy(profileId = activeProfileId.value),
                )
                template.name
            }.onSuccess { name ->
                _events.emit(LedgerEvent.ShiftTemplateDeleted(name))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                val message = when (error.message) {
                    "轮班计划正在使用这个班次" -> "轮班计划正在使用该班次，请先调整轮班"
                    else -> "班次删除失败，请重试"
                }
                _events.emit(LedgerEvent.Error(message))
            }
        }
    }

    fun saveRotation(slots: List<RotationSlot>, anchorDate: LocalDate) {
        viewModelScope.launch {
            if (slots.isEmpty()) {
                _events.emit(LedgerEvent.Error("请至少添加一个班次、休息或请假"))
                return@launch
            }
            if (slots.size > 60) {
                _events.emit(LedgerEvent.Error("轮班周期最多 60 项"))
                return@launch
            }
            runCatching {
                val templateIds = shiftTemplateRepository.getAll()
                    .filter { it.profileId == activeProfileId.value }
                    .map(ShiftTemplate::id)
                    .toSet()
                val missing = slots
                    .filterIsInstance<RotationSlot.Shift>()
                    .map(RotationSlot.Shift::templateId)
                    .filterNot(templateIds::contains)
                check(missing.isEmpty()) { "轮班中使用的班次不存在" }
                settingsRepository.saveRotation(
                    sequence = slots.map(RotationSlot::encode),
                    anchorDate = anchorDate,
                )
                slots.size
            }.onSuccess { count ->
                _events.emit(LedgerEvent.RotationSaved(count))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("轮班保存失败，请重试"))
            }
        }
    }

    fun clearRotation() {
        viewModelScope.launch {
            runCatching {
                settingsRepository.clearRotation()
            }.onSuccess {
                _events.emit(LedgerEvent.RotationCleared)
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("清除轮班失败，请重试"))
            }
        }
    }

    private fun saveSettings(
        standardMinutes: Int,
        workdays: Set<DayOfWeek>,
        defaultShift: ShiftType,
        hourlyRateCents: Int = 0,
        workdayOvertimeMultiplierBp: Int = 150,
        offdayOvertimeMultiplierBp: Int = 200,
        defaultTimeEntryMode: TimeEntryMode = TimeEntryMode.DURATION,
        timeRoundingMinutes: Int = 5,
        dayEditorPresentation: DayEditorPresentation = DayEditorPresentation.HALF,
    ) {
        viewModelScope.launch {
            if (workdays.isEmpty()) {
                _events.emit(LedgerEvent.Error("至少选择一个工作日"))
                return@launch
            }
            runCatching {
                settingsRepository.saveSetup(
                    standardMinutes = standardMinutes,
                    workdays = workdays,
                    defaultShift = defaultShift,
                    hourlyRateCents = hourlyRateCents,
                    workdayOvertimeMultiplierBp = workdayOvertimeMultiplierBp,
                    offdayOvertimeMultiplierBp = offdayOvertimeMultiplierBp,
                    defaultTimeEntryMode = defaultTimeEntryMode,
                    timeRoundingMinutes = timeRoundingMinutes,
                    dayEditorPresentation = dayEditorPresentation,
                )
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _events.emit(LedgerEvent.Error("设置保存失败，请重试"))
            }
        }
    }

    private fun readInitialRecordFilter(): RecordFilter {
        if (savedStateHandle.get<Boolean>(KEY_RECORD_FILTER_INITIALIZED) != true) {
            return RecordFilter()
        }
        val startDate = savedStateHandle.get<String>(KEY_RECORD_FILTER_START)
            ?.let { stored -> runCatching { LocalDate.parse(stored) }.getOrNull() }
        val endDate = savedStateHandle.get<String>(KEY_RECORD_FILTER_END)
            ?.let { stored -> runCatching { LocalDate.parse(stored) }.getOrNull() }
        val statuses = savedStateHandle.get<String>(KEY_RECORD_FILTER_STATUSES)
            .orEmpty()
            .split(',')
            .mapNotNull { stored ->
                DayStatus.entries.firstOrNull { it.name == stored }
            }
            .toSet()
        val shifts = savedStateHandle.get<String>(KEY_RECORD_FILTER_SHIFTS)
            .orEmpty()
            .split(',')
            .mapNotNull { stored ->
                ShiftType.entries.firstOrNull { it.name == stored }
            }
            .toSet()
        return RecordFilter(
            startDate = startDate,
            endDate = endDate,
            statuses = statuses,
            shifts = shifts,
            noteQuery = savedStateHandle.get<String>(KEY_RECORD_FILTER_QUERY).orEmpty(),
        ).normalized()
    }

    class Factory(
        private val container: AppContainer,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>,
            extras: CreationExtras,
        ): T {
            if (modelClass.isAssignableFrom(WorkLedgerViewModel::class.java)) {
                return WorkLedgerViewModel(
                    workDayRepository = container.workDayRepository,
                    workProfileRepository = container.workProfileRepository,
                    settingsRepository = container.settingsRepository,
                    appLockRepository = container.appLockRepository,
                    shiftTemplateRepository = container.shiftTemplateRepository,
                    incomeAdjustmentRepository = container.incomeAdjustmentRepository,
                    backupRepository = container.backupRepository,
                    calendarRepository = container.calendarRepository,
                    clock = clockOverride ?: FollowingSystemClock(),
                    savedStateHandle = extras.createSavedStateHandle(),
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(WorkLedgerViewModel::class.java)) {
                return WorkLedgerViewModel(
                    workDayRepository = container.workDayRepository,
                    workProfileRepository = container.workProfileRepository,
                    settingsRepository = container.settingsRepository,
                    appLockRepository = container.appLockRepository,
                    shiftTemplateRepository = container.shiftTemplateRepository,
                    incomeAdjustmentRepository = container.incomeAdjustmentRepository,
                    backupRepository = container.backupRepository,
                    calendarRepository = container.calendarRepository,
                    clock = clockOverride ?: FollowingSystemClock(),
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }

        internal companion object {
            @Volatile
            var clockOverride: Clock? = null
        }
    }

    private companion object {
        const val MAX_PROFILES = 8
        const val MAX_PROFILE_NAME = 20
        const val MAX_ADJUSTMENT_NOTE = 200
        const val KEY_SELECTED_MONTH = "selected_month"
        const val KEY_SELECTED_DATE = "selected_date"
        const val KEY_RECORD_FILTER_INITIALIZED = "record_filter_initialized"
        const val KEY_RECORD_FILTER_START = "record_filter_start"
        const val KEY_RECORD_FILTER_END = "record_filter_end"
        const val KEY_RECORD_FILTER_STATUSES = "record_filter_statuses"
        const val KEY_RECORD_FILTER_SHIFTS = "record_filter_shifts"
        const val KEY_RECORD_FILTER_QUERY = "record_filter_query"
    }
}
