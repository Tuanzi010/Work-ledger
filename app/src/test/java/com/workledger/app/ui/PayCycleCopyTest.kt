package com.workledger.app.ui

import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.PayCycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class PayCycleCopyTest {
    private val sameYearCycle = PayCycle(
        startMonth = YearMonth.of(2026, 11),
        start = LocalDate.of(2026, 11, 16),
        end = LocalDate.of(2026, 11, 22),
    )
    private val crossYearCycle = PayCycle(
        startMonth = YearMonth.of(2026, 12),
        start = LocalDate.of(2026, 12, 29),
        end = LocalDate.of(2027, 1, 4),
    )
    private val monthlyCycle = PayCycle(
        startMonth = YearMonth.of(2026, 11),
        start = LocalDate.of(2026, 11, 1),
        end = LocalDate.of(2026, 11, 30),
    )

    @Test
    fun shortRange_omitsYearWithinOneYear() {
        assertEquals("11/16–11/22", PayCycleCopy.shortRange(sameYearCycle))
    }

    @Test
    fun shortRange_keepsYearAcrossYearBoundary() {
        assertEquals("2026/12/29–2027/1/4", PayCycleCopy.shortRange(crossYearCycle))
    }

    @Test
    fun expectedPayLabel_weeklyShowsExplicitSevenDays() {
        assertEquals(
            "本周 11/16–11/22 预计应发",
            PayCycleCopy.expectedPayLabel(IncomeMode.WEEKLY, sameYearCycle),
        )
    }

    @Test
    fun expectedPayLabel_otherModesKeepOriginalWording() {
        listOf(
            IncomeMode.HOURLY,
            IncomeMode.DAILY,
            IncomeMode.MONTHLY,
        ).forEach { mode ->
            assertEquals(
                "本周期预计应发",
                PayCycleCopy.expectedPayLabel(mode, monthlyCycle),
            )
        }
    }

    @Test
    fun statisticsLabel_weeklySeparatesWeekAndMonthScales() {
        assertEquals(
            "本周 11/16–11/22 · 11 月共 5 个周期",
            PayCycleCopy.statisticsLabel(
                mode = IncomeMode.WEEKLY,
                month = YearMonth.of(2026, 11),
                currentCycle = sameYearCycle,
                cyclesInMonth = 5,
            ),
        )
    }

    @Test
    fun statisticsLabel_otherModesReturnMonthlyCycleLabel() {
        assertEquals(
            monthlyCycle.label,
            PayCycleCopy.statisticsLabel(
                mode = IncomeMode.MONTHLY,
                month = YearMonth.of(2026, 11),
                currentCycle = monthlyCycle,
                cyclesInMonth = 1,
            ),
        )
    }

    @Test
    fun statisticsLabel_crossYearWeekKeepsYearInRange() {
        val label = PayCycleCopy.statisticsLabel(
            mode = IncomeMode.WEEKLY,
            month = YearMonth.of(2026, 12),
            currentCycle = crossYearCycle,
            cyclesInMonth = 5,
        )
        assertEquals("本周 2026/12/29–2027/1/4 · 12 月共 5 个周期", label)
    }

    @Test
    fun monthSwitcherLabel_weeklyDropsDuplicatedWeekRange() {
        assertEquals(
            "11 月共 5 个周期",
            PayCycleCopy.monthSwitcherLabel(
                mode = IncomeMode.WEEKLY,
                month = YearMonth.of(2026, 11),
                currentCycle = sameYearCycle,
                cyclesInMonth = 5,
            ),
        )
    }

    @Test
    fun monthSwitcherLabel_otherModesKeepCycleRange() {
        assertEquals(
            "工资周期 ${monthlyCycle.label}",
            PayCycleCopy.monthSwitcherLabel(
                mode = IncomeMode.MONTHLY,
                month = YearMonth.of(2026, 11),
                currentCycle = monthlyCycle,
                cyclesInMonth = 1,
            ),
        )
    }

    @Test
    fun statisticsLabelAndMonthSwitcherLabelNeverCollide() {
        listOf(IncomeMode.HOURLY, IncomeMode.DAILY, IncomeMode.MONTHLY, IncomeMode.WEEKLY)
            .forEach { mode ->
                val topBar = PayCycleCopy.statisticsLabel(
                    mode = mode,
                    month = YearMonth.of(2026, 11),
                    currentCycle = if (mode == IncomeMode.WEEKLY) sameYearCycle else monthlyCycle,
                    cyclesInMonth = 5,
                )
                val switcher = PayCycleCopy.monthSwitcherLabel(
                    mode = mode,
                    month = YearMonth.of(2026, 11),
                    currentCycle = if (mode == IncomeMode.WEEKLY) sameYearCycle else monthlyCycle,
                    cyclesInMonth = 5,
                )
                assertTrue("$mode 顶栏与月份卡片重复：$topBar", topBar != switcher)
            }
    }

    @Test
    fun prorationHint_onlyAppearsForWeeklyNaturalMonth() {
        assertEquals(
            "本月口径含跨月周分摊，与上方本周金额不同",
            PayCycleCopy.crossMonthProrationHint(IncomeMode.WEEKLY),
        )
        assertNull(PayCycleCopy.crossMonthProrationHint(IncomeMode.MONTHLY))
        assertNull(PayCycleCopy.crossMonthProrationHint(IncomeMode.DAILY))
        assertNull(PayCycleCopy.crossMonthProrationHint(IncomeMode.HOURLY))
    }

    @Test
    fun goalScopeLabel_onlyForWeeklyNaturalMonth() {
        assertEquals("自然月口径", PayCycleCopy.goalScopeLabel(IncomeMode.WEEKLY, true))
        assertNull(PayCycleCopy.goalScopeLabel(IncomeMode.WEEKLY, false))
        assertNull(PayCycleCopy.goalScopeLabel(IncomeMode.MONTHLY, true))
    }

    @Test
    fun goalSubtitle_weeklyNaturalMonthFitsOneLine() {
        val subtitle = PayCycleCopy.goalSubtitle(
            mode = IncomeMode.WEEKLY,
            isNaturalMonth = true,
            periodLabel = "11月1日–11月30日",
            plannedDays = 21,
            plannedHours = "160h",
        )
        assertEquals("自然月 · 21 个计划日 · 160h 计划", subtitle)
        var width = 0
        for (ch in subtitle) {
            width += if (ch.code > 0x2E80) 2 else 1
        }
        assertTrue("目标卡副标题超宽: $width", width <= 40)
    }

    @Test
    fun goalSubtitle_otherModesKeepPeriodLabel() {
        assertEquals(
            "11月1日–11月30日 · 21 个计划日 · 160h 计划",
            PayCycleCopy.goalSubtitle(
                mode = IncomeMode.MONTHLY,
                isNaturalMonth = true,
                periodLabel = "11月1日–11月30日",
                plannedDays = 21,
                plannedHours = "160h",
            ),
        )
    }

    @Test
    fun prorationTag_onlyForWeekly() {
        assertEquals("含跨月周分摊", PayCycleCopy.prorationTag(IncomeMode.WEEKLY))
        assertNull(PayCycleCopy.prorationTag(IncomeMode.MONTHLY))
    }

    @Test
    fun cycleTitle_weeklyUsesIndexWhenProvided() {
        assertEquals(
            "第 47 周 · 11/16–11/22",
            PayCycleCopy.cycleTitle(IncomeMode.WEEKLY, sameYearCycle, weeklyIndex = 47),
        )
        assertEquals(
            "11/16–11/22",
            PayCycleCopy.cycleTitle(IncomeMode.WEEKLY, sameYearCycle),
        )
    }

    @Test
    fun cycleTitle_monthlyKeepsLegacyWording() {
        assertEquals(
            "2026年11月工资周期",
            PayCycleCopy.cycleTitle(IncomeMode.MONTHLY, monthlyCycle),
        )
    }

    @Test
    fun anchorInMonth_clampsOversizedDayToMonthEnd() {
        assertEquals(
            LocalDate.of(2026, 2, 28),
            PayCycleCopy.anchorInMonth(YearMonth.of(2026, 2), LocalDate.of(2026, 1, 31)),
        )
        assertEquals(
            LocalDate.of(2026, 11, 16),
            PayCycleCopy.anchorInMonth(YearMonth.of(2026, 11), LocalDate.of(2026, 11, 16)),
        )
    }

    @Test
    fun cycleUnitSuffix_weeklyUsesWeekWording() {
        assertEquals("/ 周", PayCycleCopy.cycleUnitSuffix(IncomeMode.WEEKLY))
        assertEquals("小时 / 周", PayCycleCopy.cycleHoursSuffix(IncomeMode.WEEKLY))
    }

    @Test
    fun cycleUnitSuffix_otherModesKeepPeriodWording() {
        listOf(IncomeMode.HOURLY, IncomeMode.DAILY, IncomeMode.MONTHLY).forEach { mode ->
            assertEquals("/ 周期", PayCycleCopy.cycleUnitSuffix(mode))
            assertEquals("小时 / 周期", PayCycleCopy.cycleHoursSuffix(mode))
        }
    }

    @Test
    fun allowanceSubtitles_weeklyPointOutWeekScope() {
        assertEquals(
            "每周固定计入，需有出勤",
            PayCycleCopy.fixedAllowanceSubtitle(IncomeMode.WEEKLY),
        )
        assertEquals(
            "整周全勤且无请假时计入",
            PayCycleCopy.attendanceBonusSubtitle(IncomeMode.WEEKLY),
        )
        assertEquals(
            "每周固定扣除，需有出勤",
            PayCycleCopy.deductionSubtitle(IncomeMode.WEEKLY),
        )
    }

    @Test
    fun allowanceSubtitles_otherModesKeepOriginalCopy() {
        listOf(IncomeMode.HOURLY, IncomeMode.DAILY, IncomeMode.MONTHLY).forEach { mode ->
            assertEquals(
                "每周期固定计入，需有出勤",
                PayCycleCopy.fixedAllowanceSubtitle(mode),
            )
            assertEquals(
                "周期内全勤且无请假时计入",
                PayCycleCopy.attendanceBonusSubtitle(mode),
            )
            assertEquals(
                "每周期固定扣除，需有出勤",
                PayCycleCopy.deductionSubtitle(mode),
            )
        }
    }

    @Test
    fun weeklySubtitlesFitOneLine() {
        // 单行约束：中文按 2 个宽度估算，上限 20 个汉字（40 半角）。
        listOf(
            PayCycleCopy.fixedAllowanceSubtitle(IncomeMode.WEEKLY),
            PayCycleCopy.attendanceBonusSubtitle(IncomeMode.WEEKLY),
            PayCycleCopy.deductionSubtitle(IncomeMode.WEEKLY),
        ).forEach { text ->
            var width = 0
            for (ch in text) {
                width += if (ch.code > 0x2E80) 2 else 1
            }
            assertTrue("$text 超出单行宽度: $width", width <= 24)
        }
    }
}
