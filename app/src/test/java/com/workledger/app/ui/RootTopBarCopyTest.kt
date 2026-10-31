package com.workledger.app.ui

import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkDay
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class RootTopBarCopyTest {
    private val today = LocalDate.of(2026, 10, 30)

    @Test
    fun recordSubtitleExplainsEmptyToday() {
        assertEquals(
            "下班记一笔，月底自然有数",
            RootTopBarCopy.record(
                selectedMonth = YearMonth.from(today),
                today = YearMonth.from(today),
                todayRecord = null,
            ),
        )
    }

    @Test
    fun recordSubtitleUsesSavedHoursAndShift() {
        assertEquals(
            "今天已记 9h · 白班",
            RootTopBarCopy.record(
                selectedMonth = YearMonth.from(today),
                today = YearMonth.from(today),
                todayRecord = WorkDay(
                    date = today,
                    status = DayStatus.WORKING,
                    shift = ShiftType.DAY,
                    totalMinutes = 9 * 60,
                    regularMinutes = 8 * 60,
                    overtimeMinutes = 60,
                ),
            ),
        )
    }

    @Test
    fun recordSubtitleKeepsTodayVisibleWhileBrowsingAnotherMonth() {
        assertEquals(
            "正在查看 9 月 · 今天已记 9h",
            RootTopBarCopy.record(
                selectedMonth = YearMonth.of(2026, 9),
                today = YearMonth.from(today),
                todayRecord = WorkDay(
                    date = today,
                    status = DayStatus.WORKING,
                    shift = ShiftType.DAY,
                    totalMinutes = 9 * 60,
                    regularMinutes = 8 * 60,
                    overtimeMinutes = 60,
                ),
            ),
        )
    }

    @Test
    fun statisticsAndProfileCopyStayContextual() {
        assertEquals(
            "10月26日 – 11月25日 · 月薪",
            RootTopBarCopy.statistics(
                cycleLabel = "10月26日 – 11月25日",
                modeLabel = "月薪",
                hasIncome = true,
            ),
        )
        assertEquals(
            "还没有收入配置 · 去收入设置补充",
            RootTopBarCopy.statistics(
                cycleLabel = "10月26日 – 11月25日",
                modeLabel = "月薪",
                hasIncome = false,
            ),
        )
        assertEquals(
            "3 份工作档案 · 夜班兼职",
            RootTopBarCopy.profile(profileCount = 3, profileName = "夜班兼职"),
        )
    }
}
