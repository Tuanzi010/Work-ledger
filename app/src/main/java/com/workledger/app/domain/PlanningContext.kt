package com.workledger.app.domain

import java.time.LocalDate

/**
 * A read-only view of the data needed by the planning engines.
 *
 * Callers pass only the current payroll cycle records for normal screen work.
 * [historyRecords] is deliberately separate and is only used for suggestions.
 */
data class PlanningContext(
    val profile: WorkProfile = WorkProfile(),
    val settings: UserSettings,
    val cycle: PayCycle,
    val today: LocalDate,
    val records: List<WorkDay> = emptyList(),
    val historyRecords: List<WorkDay> = emptyList(),
    val templates: List<ShiftTemplate> = emptyList(),
    val rotationPlan: RotationPlan? = null,
    val holidayCatalog: HolidayCatalog = HolidayCatalog.builtin,
    val calendarOverrides: Map<LocalDate, CalendarOverride> = emptyMap(),
    val adjustments: List<IncomeAdjustment> = emptyList(),
    val closeouts: List<CycleCloseout> = emptyList(),
) {
    val cycleRecords: List<WorkDay>
        get() = records.filter { cycle.contains(it.date) }

    val recordsByDate: Map<LocalDate, WorkDay>
        get() = cycleRecords.associateBy(WorkDay::date)

    val latestCloseout: CycleCloseout?
        get() = closeouts
            .filter { it.cycleStart == cycle.start && it.cycleEnd == cycle.end }
            .maxByOrNull(CycleCloseout::version)

    /**
     * Explicit custom calendar work/rest decisions used by income formulas.
     * Official holiday marks stay separate so monthly base pay is not reduced
     * merely because a statutory holiday falls on a weekday.
     */
    val incomeWorkdayOverrides: Map<LocalDate, Boolean>
        get() = calendarOverrides.values
            .filter { cycle.contains(it.date) }
            .associate { override ->
                override.date to when {
                    override.type.forcesWorkday -> true
                    override.isDayOff -> false
                    else -> override.date.dayOfWeek in settings.workdays
                }
            }
}
