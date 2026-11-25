package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class CyclePlanningEngineTest {
    private val settings = UserSettings(
        onboardingComplete = true,
        incomeMode = IncomeMode.HOURLY,
        hourlyRateCents = 6_000,
        standardMinutes = 8 * 60,
        workdays = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
        ),
    )

    @Test
    fun scheduleResolver_honorsCustomCalendarBeforeRotation() {
        val date = LocalDate.of(2026, 11, 7)
        val context = context(
            records = emptyList(),
            today = date,
            rotationPlan = RotationPlan(
                anchorDate = date,
                slots = listOf(RotationSlot.Rest),
            ),
            calendarOverrides = mapOf(
                date to CalendarOverride(
                    date = date,
                    type = CalendarOverrideType.MAKEUP_WORK,
                    label = "项目补班",
                ),
            ),
        )

        val resolved = CycleScheduleResolver.resolve(context, date)

        assertTrue(resolved.isPlannedWorkday)
        assertEquals(ScheduleSource.CUSTOM_CALENDAR, resolved.source)
        assertEquals(480, resolved.plannedMinutes)
        assertNull(resolved.conflict)
    }

    @Test
    fun closeoutCheck_treatsCustomMakeupWorkAsScheduledWork() {
        val date = LocalDate.of(2026, 11, 7)
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 11), 1, 30)
        val context = context(
            records = listOf(workDay(date)),
            today = LocalDate.of(2026, 12, 1),
            cycle = cycle,
            calendarOverrides = mapOf(
                date to CalendarOverride(
                    date = date,
                    type = CalendarOverrideType.MAKEUP_WORK,
                    label = "休息日调休上班",
                ),
            ),
        )

        val check = CycleCloseoutEngine.check(context)

        assertFalse(check.items.any { it.id == "calendar-conflict" })
    }

    @Test
    fun closeoutFingerprint_changesWhenOnlyCalendarOverrideChanges() {
        val date = LocalDate.of(2026, 11, 2)
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 11), 1, 30)
        val base = context(
            records = listOf(workDay(date)),
            today = LocalDate.of(2026, 12, 1),
            cycle = cycle,
        )
        val changed = base.copy(
            calendarOverrides = mapOf(
                date to CalendarOverride(
                    date = date,
                    type = CalendarOverrideType.REST,
                    label = "临时休息",
                ),
            ),
        )

        assertFalse(
            CycleCloseoutEngine.fingerprint(base) ==
                CycleCloseoutEngine.fingerprint(changed),
        )
    }

    @Test
    fun scheduleResolver_usesRecordAsResolvedSourceAndExplainsConflict() {
        val date = LocalDate.of(2026, 11, 7)
        val record = workDay(date = date, status = DayStatus.WORKING)
        val context = context(
            records = listOf(record),
            today = date,
            rotationPlan = RotationPlan(
                anchorDate = date,
                slots = listOf(RotationSlot.Rest),
            ),
        )

        val resolved = CycleScheduleResolver.resolve(context, date)

        assertEquals(ScheduleSource.RECORD, resolved.source)
        assertNotNull(resolved.conflict)
        assertEquals(DayStatus.WORKING, resolved.status)
    }

    @Test
    fun pendingConflict_offersCalendarAlignmentForTheExistingRecord() {
        val date = LocalDate.of(2026, 11, 7)
        val context = context(
            records = listOf(workDay(date = date, status = DayStatus.WORKING)),
            today = date,
        )

        val item = PendingItemEngine.pending(context)
            .single { it.kind == PendingKind.CALENDAR_CONFLICT }

        assertEquals(
            listOf(PendingResolution.MAKEUP_WORK, PendingResolution.EDIT_RECORD),
            item.resolutions,
        )
    }

    @Test
    fun pendingConflict_offersRestAlignmentForAnExistingRestRecord() {
        val date = LocalDate.of(2026, 11, 2)
        val context = context(
            records = listOf(workDay(date = date, status = DayStatus.REST, totalMinutes = 0)),
            today = date,
        )

        val item = PendingItemEngine.pending(context)
            .single { it.kind == PendingKind.CALENDAR_CONFLICT }

        assertEquals(
            listOf(PendingResolution.MARK_REST, PendingResolution.EDIT_RECORD),
            item.resolutions,
        )
    }

    @Test
    fun pendingConflict_requiresRecordEditWhenWorkingRecordHasNoMinutes() {
        val date = LocalDate.of(2026, 11, 7)
        val context = context(
            records = listOf(workDay(date = date, status = DayStatus.WORKING, totalMinutes = 0)),
            today = date,
        )

        val item = PendingItemEngine.pending(context)
            .single { it.kind == PendingKind.CALENDAR_CONFLICT }

        assertEquals(listOf(PendingResolution.EDIT_RECORD), item.resolutions)
    }

    @Test
    fun suggestion_prefersRotationTemplateWithoutWritingARecord() {
        val date = LocalDate.of(2026, 11, 11)
        val template = shiftTemplate()
        val context = context(
            records = emptyList(),
            today = date,
            templates = listOf(template),
            rotationPlan = RotationPlan(
                anchorDate = date,
                slots = listOf(RotationSlot.Shift(template.id)),
            ),
        )

        val suggestion = TodaySuggestionEngine.suggest(context, date)

        assertNotNull(suggestion)
        assertEquals(SuggestionSource.ROTATION, suggestion?.source)
        assertEquals(SuggestionConfidence.HIGH, suggestion?.confidence)
        assertEquals(480, suggestion?.totalMinutes)
        assertTrue(context.records.isEmpty())
    }

    @Test
    fun rotationPlan_onlyAdvancesOnConfiguredWorkdays() {
        // 2026-11-02 周一。周一至周五白班，周末不占班次，下周一才切到夜班。
        val monday = LocalDate.of(2026, 11, 2)
        val plan = RotationPlan(
            anchorDate = monday,
            slots = List(5) { RotationSlot.Shift("day") } +
                List(5) { RotationSlot.Shift("night") },
        )

        (0..4).forEach { offset ->
            assertEquals(
                RotationSlot.Shift("day"),
                plan.slotFor(monday.plusDays(offset.toLong())),
            )
        }
        assertNull(plan.slotFor(LocalDate.of(2026, 11, 7)))
        assertNull(plan.slotFor(LocalDate.of(2026, 11, 8)))
        assertEquals(
            RotationSlot.Shift("night"),
            plan.slotFor(LocalDate.of(2026, 11, 9)),
        )
    }

    @Test
    fun suggestion_ignoresStableHistoryWithoutRotationPlan() {
        val date = LocalDate.of(2026, 11, 11)
        val history = listOf(
            workDay(date.minusWeeks(1), totalMinutes = 470),
            workDay(date.minusWeeks(2), totalMinutes = 480),
            workDay(date.minusWeeks(3), totalMinutes = 490),
            workDay(date.minusWeeks(4), totalMinutes = 480),
            workDay(date.minusWeeks(5), totalMinutes = 40),
        )
        val context = context(
            records = emptyList(),
            historyRecords = history,
            today = date,
        )

        val suggestion = TodaySuggestionEngine.suggest(context, date)

        assertNull(suggestion)
    }

    @Test
    fun suggestion_ignoresEnabledRecordTemplateWithoutRotationPlan() {
        val date = LocalDate.of(2026, 11, 11)
        val template = RecordTemplate(
            id = "enabled-template",
            name = "常用白班",
            totalMinutes = 480,
            startMinuteOfDay = 9 * 60,
            endMinuteOfDay = 18 * 60,
            breakMinutes = 60,
        )
        val context = context(
            records = emptyList(),
            today = date,
            settings = settings.copy(
                recordTemplatesEnabled = true,
                recordTemplates = listOf(template),
            ),
        )

        assertNull(TodaySuggestionEngine.suggest(context, date))
    }

    @Test
    fun suggestion_returnsNullWhenTheDayAlreadyHasARecord() {
        val date = LocalDate.of(2026, 11, 11)
        val context = context(
            records = listOf(workDay(date)),
            today = date,
        )

        assertNull(TodaySuggestionEngine.suggest(context, date))
    }

    @Test
    fun suggestion_returnsNullWithoutRotationTemplateOrStableHistory() {
        val date = LocalDate.of(2026, 11, 11)
        val context = context(
            records = emptyList(),
            today = date,
        )

        assertNull(TodaySuggestionEngine.suggest(context, date))
    }

    @Test
    fun suggestion_ignoresSavedTemplatesWhenTemplateFeatureIsDisabled() {
        val date = LocalDate.of(2026, 11, 11)
        val template = RecordTemplate(
            id = "disabled-template",
            name = "已停用功能保留的模板",
            totalMinutes = 480,
        )
        val context = context(
            records = emptyList(),
            today = date,
            settings = settings.copy(
                recordTemplatesEnabled = false,
                recordTemplates = listOf(template),
            ),
        )

        assertNull(TodaySuggestionEngine.suggest(context, date))
    }

    @Test
    fun pendingItemsIgnoreSavedTemplatesWhenTemplateFeatureIsDisabled() {
        val date = LocalDate.of(2026, 11, 11)
        val template = RecordTemplate(
            id = "disabled-template",
            name = "已停用功能保留的模板",
            totalMinutes = 480,
        )
        val context = context(
            records = emptyList(),
            today = date,
            settings = settings.copy(
                hourlyRateCents = 0,
                recordTemplatesEnabled = false,
                recordTemplates = listOf(template),
            ),
        )

        assertFalse(
            PendingItemEngine.pending(context).any {
                it.kind == PendingKind.MISSING_SCHEDULED_DAY
            },
        )
    }

    @Test
    fun pendingItems_haveStableIdsAndSeverityOrdering() {
        val today = LocalDate.of(2026, 11, 10)
        val intervalDays = 7
        val lastBackup = today.minusDays(10)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val context = context(
            records = emptyList(),
            today = today,
            profile = WorkProfile(
                id = DEFAULT_PROFILE_ID,
                createdAt = 1L,
            ),
            settings = settings.copy(
                autoBackupEnabled = true,
                autoBackupIntervalDays = intervalDays,
                autoBackupLastSuccessEpochMillis = lastBackup,
            ),
        )

        val items = PendingItemEngine.pending(context)

        assertTrue(items.any { it.kind == PendingKind.MISSING_SCHEDULED_DAY })
        assertTrue(items.any { it.kind == PendingKind.BACKUP_STALE })
        assertEquals(items.size, items.map(PendingItem::id).distinct().size)
        assertEquals(
            items.sortedWith(
                compareBy<PendingItem> { it.severity.ordinal }
                    .thenBy { it.date ?: LocalDate.MAX }
                    .thenBy { it.id },
            ),
            items,
        )
    }

    @Test
    fun pendingBackup_explainsMissingDirectoryInsteadOfBlamingStaleness() {
        val context = context(
            records = emptyList(),
            today = LocalDate.of(2026, 11, 10),
            settings = settings.copy(
                autoBackupEnabled = true,
                autoBackupDirectoryUri = "",
            ),
        )

        val backup = PendingItemEngine.pending(context)
            .single { it.kind == PendingKind.BACKUP_STALE }

        assertEquals("自动备份未完成", backup.title)
        assertTrue(backup.detail.contains("目录"))
    }

    @Test
    fun pendingBackup_reportsEnabledBackupThatNeverSucceeded() {
        val context = context(
            records = emptyList(),
            today = LocalDate.of(2026, 11, 10),
            settings = settings.copy(
                autoBackupEnabled = true,
                autoBackupDirectoryUri = "content://backup/tree",
            ),
        )

        val backup = PendingItemEngine.pending(context)
            .single { it.kind == PendingKind.BACKUP_STALE }

        assertEquals("自动备份尚未成功", backup.title)
        assertTrue(backup.detail.contains("立即"))
    }

    @Test
    fun pendingBackup_reportsLatestFailure() {
        val context = context(
            records = emptyList(),
            today = LocalDate.of(2026, 11, 10),
            settings = settings.copy(
                autoBackupEnabled = true,
                autoBackupDirectoryUri = "content://backup/tree",
                autoBackupLastError = "目录没有写入权限",
            ),
        )

        val backup = PendingItemEngine.pending(context)
            .single { it.kind == PendingKind.BACKUP_STALE }

        assertEquals("自动备份失败", backup.title)
        assertEquals("目录没有写入权限", backup.detail)
    }

    @Test
    fun pendingBackup_isQuietWhenAutomaticBackupIsHealthy() {
        val today = LocalDate.of(2026, 11, 10)
        val context = context(
            records = emptyList(),
            today = today,
            settings = settings.copy(
                autoBackupEnabled = true,
                autoBackupDirectoryUri = "content://backup/tree",
                autoBackupIntervalDays = 7,
                autoBackupLastSuccessEpochMillis = today.minusDays(3)
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli(),
            ),
        )

        assertFalse(
            PendingItemEngine.pending(context).any {
                it.kind == PendingKind.BACKUP_STALE
            },
        )
    }

    @Test
    fun closeoutCheckUsesTheSameBackupHealthState() {
        val context = context(
            records = emptyList(),
            today = LocalDate.of(2026, 11, 10),
            settings = settings.copy(
                autoBackupEnabled = true,
                autoBackupDirectoryUri = "content://backup/tree",
            ),
        )

        val check = CycleCloseoutEngine.check(context)

        assertTrue(check.items.any { it.id == "backup-status" })
        assertEquals(
            "自动备份尚未成功",
            check.items.single { it.id == "backup-status" }.title,
        )
    }

    @Test
    fun forecast_keepsRecordedAndProjectedAmountsSeparate() {
        val today = LocalDate.of(2026, 11, 10)
        val cycle = settings.payCycleFor(YearMonth.of(2026, 11))
        val actual = listOf(workDay(LocalDate.of(2026, 11, 2)))
        val context = context(
            records = actual,
            today = today,
            cycle = cycle,
        )

        val forecast = CycleForecastEngine.forecast(context)

        assertTrue(forecast.hasIncome)
        assertEquals(48_000L, forecast.recordedPayCents)
        assertTrue((forecast.projectedPayCents ?: 0L) > forecast.recordedPayCents)
        assertTrue(forecast.remainingPlannedDays > 0)
        assertEquals(actual.size, context.records.size)
    }

    @Test
    fun forecast_doesNotInventAnAmountWithoutIncomeSettings() {
        val context = context(
            records = emptyList(),
            today = LocalDate.of(2026, 11, 10),
            settings = settings.copy(hourlyRateCents = 0),
        )

        val forecast = CycleForecastEngine.forecast(context)

        assertFalse(forecast.hasIncome)
        assertNull(forecast.projectedPayCents)
    }

    @Test
    fun closeoutCheck_blocksOpenCycleAndMissingIncome() {
        val today = LocalDate.of(2026, 11, 10)
        val context = context(
            records = emptyList(),
            today = today,
            settings = settings.copy(hourlyRateCents = 0),
        )

        val check = CycleCloseoutEngine.check(context)

        assertFalse(check.canClose)
        assertTrue(check.items.any { it.id == "cycle-ended" })
        assertTrue(check.items.any { it.id == "income-configured" })
    }

    @Test
    fun closeout_isDeterministicAndBecomesStaleAfterRecordChange() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val record = workDay(LocalDate.of(2026, 10, 30), updatedAt = 10)
        val context = context(
            records = listOf(record),
            today = LocalDate.of(2026, 11, 2),
            cycle = cycle,
        )

        assertEquals(
            CycleCloseoutEngine.fingerprint(context),
            CycleCloseoutEngine.fingerprint(context.copy()),
        )
        val check = CycleCloseoutEngine.check(context)
        assertTrue(check.canClose)
        val closeout = CycleCloseoutEngine.close(
            context = context,
            actual = ActualPayInput(
                actualPayCents = 45_000L,
                paidDate = LocalDate.of(2026, 11, 2),
            ),
            closedAtEpochMillis = 1234L,
        )

        assertEquals(1, closeout.engineVersion)
        assertEquals(closeout.expectedPayCents, closeout.lines.sumOf { it.amountCents })
        assertFalse(CycleCloseoutEngine.isStale(closeout, context))

        val changedContext = context.copy(
            records = listOf(record.copy(totalMinutes = 420, updatedAt = 11)),
        )
        val reasons = CycleCloseoutEngine.staleReasons(closeout, changedContext)

        assertTrue(reasons.any { it.kind == StaleReasonKind.RECORD })
    }

    @Test
    fun weeklyCloseoutFreezesIncomeModeAndMonthlyHashIgnoresInactiveWeeklyFields() {
        val monthlySettings = settings.copy(
            incomeMode = IncomeMode.MONTHLY,
            monthlySalaryCents = 500_000,
        )
        val monthlyCycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val monthlyContext = context(
            records = listOf(workDay(LocalDate.of(2026, 10, 30))),
            today = LocalDate.of(2026, 11, 2),
            settings = monthlySettings,
            cycle = monthlyCycle,
        )
        val monthlyCloseout = CycleCloseoutEngine.close(
            context = monthlyContext,
            actual = null,
            closedAtEpochMillis = 100L,
        )
        assertFalse(
            CycleCloseoutEngine.isStale(
                monthlyCloseout,
                monthlyContext.copy(
                    settings = monthlySettings.copy(
                        weeklySalaryCents = 900_000,
                        weekStartsOn = DayOfWeek.SUNDAY,
                    ),
                ),
            ),
        )

        val weeklySettings = settings.copy(
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = 600_000,
            weekStartsOn = DayOfWeek.SUNDAY,
        )
        val weeklyCycle = WeeklyPayCycleSchedule(DayOfWeek.SUNDAY)
            .cycleContaining(LocalDate.of(2026, 10, 26))
        val weeklyContext = context(
            records = listOf(workDay(LocalDate.of(2026, 10, 26))),
            today = LocalDate.of(2026, 11, 2),
            settings = weeklySettings,
            cycle = weeklyCycle,
        )
        val weeklyCloseout = CycleCloseoutEngine.close(
            context = weeklyContext,
            actual = null,
            closedAtEpochMillis = 200L,
        )

        assertEquals(IncomeMode.WEEKLY, weeklyCloseout.incomeMode)
        assertFalse(CycleCloseoutEngine.isStale(weeklyCloseout, weeklyContext))
        assertTrue(
            CycleCloseoutEngine.isStale(
                weeklyCloseout,
                weeklyContext.copy(
                    settings = weeklySettings.copy(weeklySalaryCents = 700_000),
                ),
            ),
        )
    }

    @Test
    fun dailyCloseoutFreezesIncomeModeAndIgnoresInactiveDailySalary() {
        val monthlySettings = settings.copy(
            incomeMode = IncomeMode.MONTHLY,
            monthlySalaryCents = 500_000,
            dailySalaryCents = 30_000,
        )
        val monthlyCycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val monthlyContext = context(
            records = listOf(workDay(LocalDate.of(2026, 10, 30))),
            today = LocalDate.of(2026, 11, 2),
            settings = monthlySettings,
            cycle = monthlyCycle,
        )
        val monthlyCloseout = CycleCloseoutEngine.close(
            context = monthlyContext,
            actual = null,
            closedAtEpochMillis = 300L,
        )
        assertFalse(
            CycleCloseoutEngine.isStale(
                monthlyCloseout,
                monthlyContext.copy(
                    settings = monthlySettings.copy(dailySalaryCents = 99_000),
                ),
            ),
        )

        val dailySettings = settings.copy(
            incomeMode = IncomeMode.DAILY,
            dailySalaryCents = 30_000,
        )
        val dailyContext = context(
            records = listOf(workDay(LocalDate.of(2026, 10, 30))),
            today = LocalDate.of(2026, 11, 2),
            settings = dailySettings,
            cycle = monthlyCycle,
        )
        val dailyCloseout = CycleCloseoutEngine.close(
            context = dailyContext,
            actual = null,
            closedAtEpochMillis = 400L,
        )

        assertEquals(IncomeMode.DAILY, dailyCloseout.incomeMode)
        assertFalse(CycleCloseoutEngine.isStale(dailyCloseout, dailyContext))
        assertTrue(
            CycleCloseoutEngine.isStale(
                dailyCloseout,
                dailyContext.copy(
                    settings = dailySettings.copy(dailySalaryCents = 33_000),
                ),
            ),
        )
    }
    private fun context(
        records: List<WorkDay>,
        today: LocalDate,
        settings: UserSettings = this.settings,
        cycle: PayCycle = settings.payCycleFor(YearMonth.from(today)),
        historyRecords: List<WorkDay> = emptyList(),
        templates: List<ShiftTemplate> = emptyList(),
        rotationPlan: RotationPlan? = null,
        calendarOverrides: Map<LocalDate, CalendarOverride> = emptyMap(),
        profile: WorkProfile = WorkProfile(
            id = DEFAULT_PROFILE_ID,
            createdAt = 1L,
        ),
    ): PlanningContext = PlanningContext(
        profile = profile,
        settings = settings,
        cycle = cycle,
        today = today,
        records = records,
        historyRecords = historyRecords,
        templates = templates,
        rotationPlan = rotationPlan,
        calendarOverrides = calendarOverrides,
    )

    private fun workDay(
        date: LocalDate,
        status: DayStatus = DayStatus.WORKING,
        totalMinutes: Int = 480,
        updatedAt: Long = 1L,
    ): WorkDay = WorkDay(
        date = date,
        status = status,
        shift = ShiftType.DAY,
        totalMinutes = totalMinutes,
        regularMinutes = totalMinutes,
        overtimeMinutes = 0,
        createdAt = 1L,
        updatedAt = updatedAt,
    )

    private fun shiftTemplate(): ShiftTemplate = ShiftTemplate(
        id = "test-day",
        name = "测试白班",
        shortLabel = "测",
        colorKey = ShiftColorKey.GREEN,
        startMinuteOfDay = 9 * 60,
        endMinuteOfDay = 18 * 60,
        breakMinutes = 60,
        timeRoundingMinutes = 5,
    )
}
