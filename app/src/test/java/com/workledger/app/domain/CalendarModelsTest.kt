package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarModelsTest {
    private val workdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )

    @Test
    fun builtinCatalog_reportsYearStatusFromPublishedToPending() {
        val catalog = HolidayCatalog.builtin

        assertEquals(HolidayYearStatus.PUBLISHED, catalog.year(2026).status)
        assertEquals(HolidayYearStatus.STATUTORY_ONLY, catalog.year(2027).status)
        assertEquals(HolidayYearStatus.NOT_PUBLISHED, catalog.year(2028).status)
        assertTrue(catalog.year(2026).holidays.isNotEmpty())
        assertTrue(catalog.year(2028).holidays.isEmpty())
    }

    @Test
    fun mergedCatalog_prefersImportedDataOverPlaceholderYear() {
        val imported = ChinaHoliday(
            name = "春节",
            start = LocalDate.of(2027, 2, 5),
            end = LocalDate.of(2027, 2, 11),
            makeupWorkdays = setOf(LocalDate.of(2027, 2, 13)),
            isConfirmed = true,
            source = HolidaySource.IMPORTED,
        )

        val catalog = HolidayCatalog.merged(listOf(imported))
        val springFestival2027 = catalog.entries
            .filter { it.name == "春节" && it.start.year == 2027 }

        assertEquals(1, springFestival2027.size)
        assertTrue(springFestival2027.single().isConfirmed)
        assertEquals(HolidaySource.IMPORTED, springFestival2027.single().source)
        assertEquals(HolidayYearStatus.PUBLISHED, catalog.year(2027).status)
        assertTrue(catalog.isMakeupWorkday(LocalDate.of(2027, 2, 13)))
    }

    @Test
    fun upcoming_dropsPastDatesAndSortsAcrossYearsByStart() {
        val catalog = HolidayCatalog.builtin
        val today = LocalDate.of(2026, 9, 1)

        val upcoming = catalog.upcoming(today)

        assertTrue(upcoming.isNotEmpty())
        assertTrue(upcoming.all { !it.end.isBefore(today) })
        assertEquals(upcoming.sortedBy { it.start }, upcoming)
        assertTrue(upcoming.first().start.year == 2026)
        assertTrue(upcoming.map { it.start.year }.contains(2027))
    }

    @Test
    fun upcoming_keepsOngoingHolidayFirstAndBreaksSameStartTiesStably() {
        val today = LocalDate.of(2026, 10, 3)
        val catalog = HolidayCatalog(
            listOf(
                ChinaHoliday(
                    name = "已结束",
                    start = LocalDate.of(2026, 9, 1),
                    end = LocalDate.of(2026, 10, 2),
                    isConfirmed = true,
                ),
                ChinaHoliday(
                    name = "进行中",
                    start = LocalDate.of(2026, 10, 2),
                    end = LocalDate.of(2026, 10, 4),
                    isConfirmed = true,
                ),
                ChinaHoliday(
                    name = "乙",
                    start = LocalDate.of(2026, 10, 5),
                    end = LocalDate.of(2026, 10, 7),
                    isConfirmed = true,
                ),
                ChinaHoliday(
                    name = "甲",
                    start = LocalDate.of(2026, 10, 5),
                    end = LocalDate.of(2026, 10, 6),
                    isConfirmed = true,
                ),
                ChinaHoliday(
                    name = "甲",
                    start = LocalDate.of(2026, 10, 5),
                    end = LocalDate.of(2026, 10, 6),
                    isConfirmed = false,
                ),
            ),
        )

        val upcoming = catalog.upcoming(today)

        assertEquals(
            listOf("进行中", "甲", "甲", "乙"),
            upcoming.map(ChinaHoliday::name),
        )
        assertEquals(today.minusDays(1), upcoming.first().start)
        assertTrue(upcoming.none { it.name == "已结束" })
    }

    @Test
    fun defaultDisplayYear_usesNextKnownYearAfterCurrentHolidaysEnd() {
        val catalog = HolidayCatalog.builtin

        assertEquals(
            2026,
            catalog.defaultDisplayYear(LocalDate.of(2026, 9, 1)),
        )
        assertEquals(
            2027,
            catalog.defaultDisplayYear(LocalDate.of(2026, 10, 30)),
        )
    }

    @Test
    fun displayYearHelpers_keepCrossYearHolidayAndSortUpcomingNodes() {
        val crossYear = ChinaHoliday(
            name = "跨年检修",
            start = LocalDate.of(2026, 12, 31),
            end = LocalDate.of(2027, 1, 2),
            isConfirmed = true,
        )
        val later = ChinaHoliday(
            name = "春节",
            start = LocalDate.of(2027, 2, 6),
            end = LocalDate.of(2027, 2, 6),
            isConfirmed = false,
        )
        val catalog = HolidayCatalog(listOf(later, crossYear))
        val today = LocalDate.of(2026, 12, 30)

        assertEquals(2026, catalog.defaultDisplayYear(today))
        assertEquals(listOf(2026, 2027, 2028), catalog.displayYears(today))
        assertEquals(
            listOf("跨年检修"),
            catalog.upcomingInYear(today, 2026).map(ChinaHoliday::name),
        )
        assertEquals(
            listOf("跨年检修", "春节"),
            catalog.upcomingInYear(today, 2027).map(ChinaHoliday::name),
        )
        assertEquals(
            listOf("跨年检修", "春节"),
            catalog.upcoming(today).map(ChinaHoliday::name),
        )
    }

    @Test
    fun daysInMonth_handlesLeapFebruaryAndMonthEndWithoutOverflow() {
        val leapDay = ChinaHoliday(
            name = "闰日休息",
            start = LocalDate.of(2028, 2, 29),
            end = LocalDate.of(2028, 2, 29),
            isConfirmed = true,
        )
        val monthEnd = ChinaHoliday(
            name = "月末检修",
            start = LocalDate.of(2028, 3, 31),
            end = LocalDate.of(2028, 3, 31),
            isConfirmed = true,
        )
        val catalog = HolidayCatalog(listOf(leapDay, monthEnd))

        assertEquals(1, catalog.daysInMonth(YearMonth.of(2028, 2)))
        assertEquals(0, catalog.daysInMonth(YearMonth.of(2027, 2)))
        assertEquals(1, catalog.daysInMonth(YearMonth.of(2028, 3)))
        assertEquals(0, catalog.daysInMonth(YearMonth.of(2028, 4)))
    }

    @Test
    fun defaultDisplayYear_fallsBackToCurrentYearWithoutFutureData() {
        val catalog = HolidayCatalog(emptyList())

        assertEquals(
            2028,
            catalog.defaultDisplayYear(LocalDate.of(2028, 6, 1)),
        )
        assertEquals(listOf(2028, 2029), catalog.displayYears(LocalDate.of(2028, 6, 1)))
    }

    @Test
    fun yearStatus_distinguishesPendingNextYearFromEmptyLaterYears() {
        val catalog = HolidayCatalog.builtin

        assertEquals(HolidayYearStatus.PUBLISHED, catalog.year(2026).status)
        assertEquals(HolidayYearStatus.STATUTORY_ONLY, catalog.year(2027).status)
        assertTrue(catalog.year(2027).holidays.all { !it.isConfirmed })
        assertEquals(HolidayYearStatus.NOT_PUBLISHED, catalog.year(2028).status)
        assertTrue(catalog.year(2028).holidays.isEmpty())
    }

    @Test
    fun context_officialHolidayWinsOverWeekdaySetting() {
        val date = LocalDate.of(2026, 10, 1)
        val context = CalendarResolver.contextOf(
            date = date,
            catalog = HolidayCatalog.builtin,
            overrides = emptyMap(),
        )

        assertEquals(CalendarMarkLevel.OFFICIAL, context.mark.level)
        assertTrue(context.mark.isDayOff)
        assertFalse(context.isWorkday(workdays))
    }

    @Test
    fun context_makeupWorkdayForcesWorkOnWeekend() {
        val makeup = LocalDate.of(2026, 10, 10)
        val context = CalendarResolver.contextOf(
            date = makeup,
            catalog = HolidayCatalog.builtin,
            overrides = emptyMap(),
        )

        assertEquals(CalendarMarkLevel.OFFICIAL, context.mark.level)
        assertTrue(context.mark.forcesWorkday)
        assertTrue(context.isWorkday(workdays))
    }

    @Test
    fun context_userOverrideBeatsOfficialHoliday() {
        val date = LocalDate.of(2026, 10, 2)
        val override = CalendarOverride(
            date = date,
            type = CalendarOverrideType.EXTRA_WORK,
            label = "项目上线",
        )
        val context = CalendarResolver.contextOf(
            date = date,
            catalog = HolidayCatalog.builtin,
            overrides = mapOf(date to override),
        )

        assertEquals(CalendarMarkLevel.CUSTOM, context.mark.level)
        assertEquals("项目上线", context.mark.title)
        assertTrue(context.mark.forcesWorkday)
        assertTrue(context.isWorkday(workdays))
    }

    @Test
    fun conflictNotice_explainsOfficialHolidayConflictDeterministically() {
        val date = LocalDate.of(2026, 10, 2)
        val context = CalendarResolver.contextOf(
            date = date,
            catalog = HolidayCatalog.builtin,
            overrides = mapOf(
                date to CalendarOverride(
                    date = date,
                    type = CalendarOverrideType.EXTRA_WORK,
                    label = "项目上线",
                ),
            ),
        )

        val notice = context.conflictNotice(
            plannedSlot = RotationSlot.Shift(DefaultShiftTemplates.day.id),
            record = null,
            templates = listOf(DefaultShiftTemplates.day),
        )

        assertTrue(notice != null && notice.contains("官方国庆节"))
        assertTrue(notice != null && notice.contains("按你的“项目上线”显示"))
    }

    @Test
    fun context_pendingHolidayDoesNotClaimDayOff() {
        val date = LocalDate.of(2027, 1, 1)
        val context = CalendarResolver.contextOf(
            date = date,
            catalog = HolidayCatalog.builtin,
            overrides = emptyMap(),
        )

        assertEquals(CalendarMarkLevel.PENDING, context.mark.level)
        assertFalse(context.mark.isDayOff)
    }

    @Test
    fun conflictNotice_warnsWhenDayOffOverlapsRotationShift() {
        val date = LocalDate.of(2026, 11, 2)
        val context = CalendarDayContext(
            date = date,
            holiday = null,
            makeupWorkday = false,
            override = CalendarOverride(date = date, type = CalendarOverrideType.REST),
        )
        val template = DefaultShiftTemplates.day

        val notice = context.conflictNotice(
            plannedSlot = RotationSlot.Shift(template.id),
            record = null,
            templates = listOf(template),
        )

        assertTrue(notice != null && notice.contains("轮班计划"))
    }

    @Test
    fun conflictNotice_warnsWhenWorkdayMarkOverlapsExistingRestRecord() {
        val date = LocalDate.of(2026, 11, 3)
        val context = CalendarDayContext(
            date = date,
            holiday = null,
            makeupWorkday = false,
            override = CalendarOverride(date = date, type = CalendarOverrideType.MAKEUP_WORK),
        )
        val record = WorkDay(
            date = date,
            status = DayStatus.REST,
            shift = ShiftType.DAY,
            totalMinutes = 0,
            regularMinutes = null,
            overtimeMinutes = null,
        )

        val notice = context.conflictNotice(
            plannedSlot = null,
            record = record,
            templates = DefaultShiftTemplates.all,
        )

        assertTrue(notice != null && notice.contains("休息"))
    }

    @Test
    fun conflictNotice_isNullWithoutOverride() {
        val context = CalendarDayContext(
            date = LocalDate.of(2026, 11, 4),
            holiday = null,
            makeupWorkday = false,
            override = null,
        )

        assertNull(context.conflictNotice(plannedSlot = RotationSlot.Rest, record = null))
        assertFalse(context.mark.isMarked)
    }
}
