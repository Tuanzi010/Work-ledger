package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * v1.2.8 分班次工价（白班 / 夜班单独时薪）。
 *
 * 口径：仅 [IncomeMode.HOURLY] 生效；总开关关闭时一行新逻辑都不走；
 * 班次工价留空（0）沿用原时薪；加班触发、倍率、自定义加班工资全部不变；
 * 节假日不跟班次。
 */
class SplitShiftRatesTest {
    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )

    // 标准工时 8h、时薪 ¥25、白班 ¥30、夜班 ¥35、工作日加班倍率 150%
    private fun settings(
        enabled: Boolean = false,
        dayRateCents: Int = 0,
        nightRateCents: Int = 0,
        workdayOvertimeHourlyRateCents: Int = 0,
        holidayPay: HolidayPaySettings = HolidayPaySettings(),
    ) = UserSettings(
        incomeMode = IncomeMode.HOURLY,
        hourlyRateCents = 2_500,
        standardMinutes = 480,
        workdays = weekdays,
        workdayOvertimeMultiplierBp = 150,
        offdayOvertimeMultiplierBp = 200,
        workdayOvertimeHourlyRateCents = workdayOvertimeHourlyRateCents,
        splitShiftRatesEnabled = enabled,
        dayShiftHourlyRateCents = dayRateCents,
        nightShiftHourlyRateCents = nightRateCents,
        holidayPay = holidayPay,
    )

    private fun day(
        shift: ShiftType,
        totalMinutes: Int = 600,
        overtimeMinutes: Int? = null,
        date: LocalDate = LocalDate.of(2026, 10, 29),
    ) = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = shift,
        totalMinutes = totalMinutes,
        regularMinutes = null,
        overtimeMinutes = overtimeMinutes,
    )

    private fun income(day: WorkDay, settings: UserSettings) =
        WorkLedgerMath.calculateDayIncomeForSettings(day = day, settings = settings)

    // ---------- shiftHourlyRateCents 取数 ----------

    @Test
    fun shiftRate_disabledAlwaysFallsBackToBaseHourlyRate() {
        val settings = settings(enabled = false, dayRateCents = 3_000, nightRateCents = 3_500)

        assertEquals(2_500, WorkLedgerMath.shiftHourlyRateCents(settings, ShiftType.DAY))
        assertEquals(2_500, WorkLedgerMath.shiftHourlyRateCents(settings, ShiftType.NIGHT))
    }

    @Test
    fun shiftRate_enabledUsesSpecificRatePerShift() {
        val settings = settings(enabled = true, dayRateCents = 3_000, nightRateCents = 3_500)

        assertEquals(3_000, WorkLedgerMath.shiftHourlyRateCents(settings, ShiftType.DAY))
        assertEquals(3_500, WorkLedgerMath.shiftHourlyRateCents(settings, ShiftType.NIGHT))
    }

    @Test
    fun shiftRate_enabledWithBlankRateFallsBackToBaseHourlyRate() {
        val dayOnly = settings(enabled = true, dayRateCents = 3_000, nightRateCents = 0)
        assertEquals(3_000, WorkLedgerMath.shiftHourlyRateCents(dayOnly, ShiftType.DAY))
        assertEquals(2_500, WorkLedgerMath.shiftHourlyRateCents(dayOnly, ShiftType.NIGHT))

        val nightOnly = settings(enabled = true, dayRateCents = 0, nightRateCents = 3_500)
        assertEquals(2_500, WorkLedgerMath.shiftHourlyRateCents(nightOnly, ShiftType.DAY))
        assertEquals(3_500, WorkLedgerMath.shiftHourlyRateCents(nightOnly, ShiftType.NIGHT))

        val bothBlank = settings(enabled = true, dayRateCents = 0, nightRateCents = 0)
        assertEquals(2_500, WorkLedgerMath.shiftHourlyRateCents(bothBlank, ShiftType.DAY))
        assertEquals(2_500, WorkLedgerMath.shiftHourlyRateCents(bothBlank, ShiftType.NIGHT))
    }

    // ---------- 计划表 1.3 的 5 行金额 ----------

    @Test
    fun disabled_dayShift10h_keepsBaseRateOnBothLines() {
        val result = income(day(ShiftType.DAY), settings(enabled = false))

        assertEquals(480, result.regularMinutes)
        assertEquals(120, result.overtimeMinutes)
        assertEquals(20_000L, result.regularPayCents)
        assertEquals(7_500L, result.overtimePayCents)
        assertEquals(27_500L, result.totalPayCents)
    }

    @Test
    fun enabled_dayShift10h_appliesDayRateToBothLines() {
        val result = income(
            day(ShiftType.DAY),
            settings(enabled = true, dayRateCents = 3_000, nightRateCents = 3_500),
        )

        assertEquals(24_000L, result.regularPayCents)
        assertEquals(9_000L, result.overtimePayCents)
        assertEquals(33_000L, result.totalPayCents)
    }

    @Test
    fun enabled_nightShift10h_appliesNightRateToBothLines() {
        val result = income(
            day(ShiftType.NIGHT),
            settings(enabled = true, dayRateCents = 3_000, nightRateCents = 3_500),
        )

        assertEquals(28_000L, result.regularPayCents)
        assertEquals(10_500L, result.overtimePayCents)
        assertEquals(38_500L, result.totalPayCents)
    }

    @Test
    fun enabled_blankDayRate_matchesDisabledAmounts() {
        val result = income(
            day(ShiftType.DAY),
            settings(enabled = true, dayRateCents = 0, nightRateCents = 3_500),
        )

        assertEquals(20_000L, result.regularPayCents)
        assertEquals(7_500L, result.overtimePayCents)
        assertEquals(27_500L, result.totalPayCents)
    }

    @Test
    fun enabled_nightShiftWithFixedOvertimeRate_ignoresShiftRateForOvertime() {
        val result = income(
            day(ShiftType.NIGHT),
            settings(
                enabled = true,
                dayRateCents = 3_000,
                nightRateCents = 3_500,
                workdayOvertimeHourlyRateCents = 4_000,
            ),
        )

        assertEquals(28_000L, result.regularPayCents)
        assertEquals(8_000L, result.overtimePayCents)
        assertEquals(36_000L, result.totalPayCents)
    }

    // ---------- 加班触发与倍率不变 ----------

    @Test
    fun enabled_overtimeTriggerAndMultiplierUnchanged() {
        val result = income(
            day(ShiftType.NIGHT),
            settings(enabled = true, dayRateCents = 3_000, nightRateCents = 3_500),
        )

        assertEquals(480, result.regularMinutes)
        assertEquals(120, result.overtimeMinutes)
        assertEquals(150, result.overtimeMultiplierBp)
    }

    @Test
    fun enabled_manualOvertimeStillWins() {
        val result = income(
            day(ShiftType.NIGHT, totalMinutes = 600, overtimeMinutes = 30),
            settings(enabled = true, dayRateCents = 3_000, nightRateCents = 3_500),
        )

        assertEquals(570, result.regularMinutes)
        assertEquals(30, result.overtimeMinutes)
        assertEquals(33_250L, result.regularPayCents)
        assertEquals(2_625L, result.overtimePayCents)
    }

    @Test
    fun enabled_offdayOvertimeUsesOffdayMultiplierOnShiftRate() {
        val result = income(
            day(ShiftType.NIGHT, date = LocalDate.of(2026, 11, 1)),
            settings(enabled = true, dayRateCents = 3_000, nightRateCents = 3_500),
        )

        assertEquals(0, result.regularMinutes)
        assertEquals(600, result.overtimeMinutes)
        assertEquals(200, result.overtimeMultiplierBp)
        assertEquals(70_000L, result.overtimePayCents)
    }

    // ---------- 节假日不跟班次 ----------

    @Test
    fun holiday_nightShift_ignoresShiftRate() {
        val date = LocalDate.of(2026, 10, 4)
        val holiday = HolidayPaySettings(
            enabled = true,
            multiplierBp = 300,
            dates = setOf(date),
        )
        val holidayDay = day(ShiftType.NIGHT, totalMinutes = 480, date = date)

        val disabled = income(
            holidayDay,
            settings(enabled = false, holidayPay = holiday),
        )
        val enabled = income(
            holidayDay,
            settings(
                enabled = true,
                dayRateCents = 3_000,
                nightRateCents = 3_500,
                holidayPay = holiday,
            ),
        )

        assertEquals(true, disabled.holidayPay)
        assertEquals(true, enabled.holidayPay)
        // 8h × ¥25 × 300% = ¥600，两侧都必须停在原时薪上
        assertEquals(60_000L, disabled.overtimePayCents)
        assertEquals(60_000L, enabled.overtimePayCents)
        assertEquals(disabled.totalPayCents, enabled.totalPayCents)
    }

    // ---------- 非时薪模式不生效 ----------

    @Test
    fun nonHourlyModes_ignoreShiftRates() {
        val base = settings(enabled = true, dayRateCents = 3_000, nightRateCents = 3_500)
        val monthly = base.copy(
            incomeMode = IncomeMode.MONTHLY,
            monthlySalaryCents = 1_000_000,
        )
        val dayShift = day(ShiftType.NIGHT, totalMinutes = 480)

        val withSwitch = WorkLedgerMath.calculateDayIncomeForSettings(
            day = dayShift,
            settings = monthly,
        )
        val withoutSwitch = WorkLedgerMath.calculateDayIncomeForSettings(
            day = dayShift,
            settings = monthly.copy(splitShiftRatesEnabled = false),
        )

        assertEquals(withoutSwitch.totalPayCents, withSwitch.totalPayCents)
        assertEquals(withoutSwitch.regularPayCents, withSwitch.regularPayCents)
        assertEquals(withoutSwitch.overtimePayCents, withSwitch.overtimePayCents)
    }
}
