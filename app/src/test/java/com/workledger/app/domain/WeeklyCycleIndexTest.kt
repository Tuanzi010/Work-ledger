package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class WeeklyCycleIndexTest {
    private val monday = WeeklyPayCycleSchedule(DayOfWeek.MONDAY)
    private val sunday = WeeklyPayCycleSchedule(DayOfWeek.SUNDAY)

    @Test
    fun firstWeekOfYearIsOneForMondayStart() {
        // 2026-01-01 是周四，属于 2025-12-29（周一）开始的周；该周起始日不在
        // 2026 年，所以 2026 第一个周薪周期从 2026-01-05 起算，序号 1。
        val firstOf2026 = monday.cycleContaining(LocalDate.of(2026, 1, 1))
        assertEquals(LocalDate.of(2025, 12, 29), firstOf2026.start)

        val jan5 = monday.cycleContaining(LocalDate.of(2026, 1, 5))
        assertEquals(1, weeklyCycleIndex(jan5, DayOfWeek.MONDAY))
    }

    @Test
    fun weeksAreContiguousAndUniqueAcrossTheYear() {
        var date = LocalDate.of(2026, 1, 5)
        var expected = 1
        val end = LocalDate.of(2026, 12, 31)
        while (!date.isAfter(end)) {
            val cycle = monday.cycleContaining(date)
            assertEquals("date=$date", expected, weeklyCycleIndex(cycle, DayOfWeek.MONDAY))
            expected += 1
            date = cycle.end.plusDays(1)
        }
        assertTrue("2026 应至少 52 个周期", expected - 1 >= 52)
    }

    @Test
    fun crossYearWeekBelongsToStartYear() {
        // 2026-12-28（周一）–2027-01-03（周日）：起始日在 2026 年。
        val cycle = monday.cycleContaining(LocalDate.of(2026, 12, 28))
        assertEquals(LocalDate.of(2026, 12, 28), cycle.start)
        assertEquals(2027, cycle.end.year)
        val index = weeklyCycleIndex(cycle, DayOfWeek.MONDAY)
        assertTrue("跨年周应有编号: $index", index > 50)
    }

    @Test
    fun sundayStartProducesDifferentButStableIndex() {
        // 周日为首日时，2026 第一个完整周期从 2026-01-04 开始。
        val firstSundayCycle = sunday.cycleContaining(LocalDate.of(2026, 1, 4))
        assertEquals(LocalDate.of(2026, 1, 4), firstSundayCycle.start)
        assertEquals(1, weeklyCycleIndex(firstSundayCycle, DayOfWeek.SUNDAY))

        val next = sunday.cycleContaining(LocalDate.of(2026, 1, 11))
        assertEquals(2, weeklyCycleIndex(next, DayOfWeek.SUNDAY))
    }

    @Test
    fun leapYearKeepsIndexContiguous() {
        val leap = WeeklyPayCycleSchedule(DayOfWeek.MONDAY)
        val cycle = leap.cycleContaining(LocalDate.of(2028, 2, 29))
        val index = weeklyCycleIndex(cycle, DayOfWeek.MONDAY)
        assertTrue(index in 1..54)

        val previous = leap.cycleContaining(cycle.start.minusDays(1))
        assertEquals(index - 1, weeklyCycleIndex(previous, DayOfWeek.MONDAY))
    }

    @Test
    fun yearlyCountMatchesLastCycleIndex() {
        listOf(2026, 2027, 2028).forEach { year ->
            val count = weeklyCycleCountInYear(year, DayOfWeek.MONDAY)
            val rawLast = monday.cycleContaining(LocalDate.of(year, 12, 31)).start
            val lastStart = if (rawLast.year > year) {
                rawLast.minusWeeks(1)
            } else {
                rawLast
            }
            val lastCycle = PayCycle(
                startMonth = YearMonth.from(lastStart),
                start = lastStart,
                end = lastStart.plusDays(6),
            )
            assertEquals(count, weeklyCycleIndex(lastCycle, DayOfWeek.MONDAY))
            assertTrue("$year 周期数应在 52–53 之间: $count", count in 52..54)
        }
    }
}
