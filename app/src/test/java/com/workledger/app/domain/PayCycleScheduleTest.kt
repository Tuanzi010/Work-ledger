package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class PayCycleScheduleTest {
    @Test
    fun monthlySchedule_preservesLegacyGoldenBoundaries() {
        val schedule = MonthlyPayCycleSchedule(startDay = 26, endDay = 25)

        assertEquals(
            PayCycle(
                startMonth = YearMonth.of(2026, 10),
                start = LocalDate.of(2026, 10, 26),
                end = LocalDate.of(2026, 11, 25),
            ),
            schedule.cycleForMonth(YearMonth.of(2026, 10)),
        )
        assertEquals(
            LocalDate.of(2026, 2, 28),
            MonthlyPayCycleSchedule(31, 30)
                .cycleForMonth(YearMonth.of(2026, 2)).start,
        )
        assertEquals(
            LocalDate.of(2026, 2, 27),
            MonthlyPayCycleSchedule(31, 30)
                .cycleForMonth(YearMonth.of(2026, 1)).end,
        )
        assertEquals(
            LocalDate.of(2027, 1, 30),
            MonthlyPayCycleSchedule(31, 30)
                .cycleForMonth(YearMonth.of(2026, 12)).end,
        )
    }

    @Test
    fun monthlySchedule_hasNoGapOrOverlapAcrossAllConfiguredDays() {
        val months = generateSequence(YearMonth.of(2024, 1)) {
            it.plusMonths(1)
        }.take(36).toList()

        for (startDay in 1..31) {
            for (endDay in 1..31) {
                val schedule = MonthlyPayCycleSchedule(startDay, endDay)
                val cycles = months.map(schedule::cycleForMonth)
                cycles.zipWithNext().forEach { (current, next) ->
                    assertFalse(
                        "overlap start=$startDay end=$endDay current=$current next=$next",
                        current.contains(next.start),
                    )
                    // Same-month ranges may intentionally leave unconfigured
                    // dates outside the payroll window. Cross-month and full-
                    // month rules must remain continuous.
                    if (endDay == startDay - 1 || (startDay == 1 && endDay == 31)) {
                        assertEquals(
                            "gap start=$startDay end=$endDay current=$current next=$next",
                            current.end.plusDays(1),
                            next.start,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun weeklySchedule_rollsSevenLocalDatesFromConfiguredWeekday() {
        val monday = WeeklyPayCycleSchedule(DayOfWeek.MONDAY)
        val sunday = WeeklyPayCycleSchedule(DayOfWeek.SUNDAY)

        val mondayCycle = monday.cycleContaining(LocalDate.of(2026, 12, 31))
        assertEquals(LocalDate.of(2026, 12, 28), mondayCycle.start)
        assertEquals(LocalDate.of(2027, 1, 3), mondayCycle.end)
        assertEquals(7, mondayCycle.end.toEpochDay() - mondayCycle.start.toEpochDay() + 1)

        val sundayCycle = sunday.cycleContaining(LocalDate.of(2028, 2, 29))
        assertEquals(LocalDate.of(2028, 2, 27), sundayCycle.start)
        assertEquals(LocalDate.of(2028, 3, 4), sundayCycle.end)
    }

    @Test
    fun weeklySchedule_usesExplicitTimeZoneAtInstantBoundary() {
        val instant = Instant.parse("2026-12-31T16:30:00Z")
        val schedule = WeeklyPayCycleSchedule(DayOfWeek.MONDAY)

        val shanghai = schedule.cycleContaining(
            instant,
            ZoneId.of("Asia/Shanghai"),
        )
        val utc = schedule.cycleContaining(instant, ZoneId.of("UTC"))

        assertEquals(LocalDate.of(2026, 12, 28), shanghai.start)
        assertEquals(LocalDate.of(2026, 12, 28), utc.start)
        assertEquals(LocalDate.of(2027, 1, 3), shanghai.end)
        assertEquals(LocalDate.of(2027, 1, 3), utc.end)
    }

    @Test
    fun cyclesOverlapping_returnsEveryCycleIntersectingRange() {
        val schedule = WeeklyPayCycleSchedule(DayOfWeek.MONDAY)
        val cycles = schedule.cyclesOverlapping(
            start = LocalDate.of(2026, 12, 30),
            end = LocalDate.of(2027, 1, 12),
        )

        assertEquals(3, cycles.size)
        assertEquals(LocalDate.of(2026, 12, 28), cycles.first().start)
        assertEquals(LocalDate.of(2027, 1, 11), cycles.last().start)
        assertTrue(cycles.first().contains(LocalDate.of(2026, 12, 30)))
        assertTrue(cycles.last().contains(LocalDate.of(2027, 1, 12)))
    }

    @Test
    fun userSettingsMonthlyWrappersUseTheSharedSchedule() {
        val settings = UserSettings(
            payCycleStartDay = 26,
            payCycleEndDay = 25,
        )

        assertEquals(
            settings.payCycleSchedule().cycleForMonth(YearMonth.of(2026, 11)),
            settings.payCycleFor(YearMonth.of(2026, 11)),
        )
        assertEquals(
            settings.payCycleSchedule().cycleContaining(LocalDate.of(2027, 1, 10)),
            settings.payCycleContaining(LocalDate.of(2027, 1, 10)),
        )
    }

    @Test
    fun twentyFourMonthWeeklyMatrixIsContinuousAndStressSafe() {
        val start = LocalDate.of(2026, 1, 1)
        val end = start.plusMonths(24).minusDays(1)
        val cycles = WeeklyPayCycleSchedule(DayOfWeek.MONDAY)
            .cyclesOverlapping(start, end)

        assertTrue(cycles.size >= 104)
        assertEquals(LocalDate.of(2025, 12, 29), cycles.first().start)
        cycles.zipWithNext().forEach { (current, next) ->
            assertEquals(7, current.end.toEpochDay() - current.start.toEpochDay() + 1)
            assertEquals(current.end.plusDays(1), next.start)
        }
        assertTrue(cycles.last().contains(end))
    }
}