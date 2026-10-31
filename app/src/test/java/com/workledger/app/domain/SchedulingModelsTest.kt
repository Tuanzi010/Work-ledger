package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class SchedulingModelsTest {
    @Test
    fun rotationPlan_repeatsForwardAndBackwardFromAnchor() {
        val anchor = LocalDate.of(2026, 10, 29)
        val plan = RotationPlan(
            anchorDate = anchor,
            slots = listOf(
                RotationSlot.Shift("day"),
                RotationSlot.Rest,
                RotationSlot.Leave,
            ),
        )

        assertEquals(RotationSlot.Shift("day"), plan.slotFor(anchor))
        assertEquals(RotationSlot.Rest, plan.slotFor(anchor.plusDays(1)))
        assertEquals(RotationSlot.Leave, plan.slotFor(anchor.plusDays(2)))
        assertEquals(RotationSlot.Shift("day"), plan.slotFor(anchor.plusDays(3)))
        assertEquals(RotationSlot.Leave, plan.slotFor(anchor.minusDays(1)))
        assertEquals(RotationSlot.Rest, plan.slotFor(anchor.minusDays(2)))
    }

    @Test
    fun rotationPlan_previewStopsInclusivelyAndHandlesEmptyPlan() {
        val anchor = LocalDate.of(2026, 10, 29)
        val plan = RotationPlan(
            anchorDate = anchor,
            slots = listOf(RotationSlot.Shift("day"), RotationSlot.Rest),
        )

        val preview = plan.preview(anchor, anchor.plusDays(13))

        assertEquals(14, preview.size)
        assertEquals(anchor, preview.first().first)
        assertEquals(anchor.plusDays(13), preview.last().first)
        assertTrue(plan.preview(anchor.plusDays(2), anchor).isEmpty())
        assertTrue(RotationPlan(anchor, emptyList()).preview(anchor, anchor).isEmpty())
        assertNull(RotationPlan(anchor, emptyList()).slotFor(anchor))
    }

    @Test
    fun rotationPlan_upcomingPreviewAlwaysStartsToday() {
        val today = LocalDate.of(2026, 10, 29)
        val plan = RotationPlan(
            anchorDate = LocalDate.of(2026, 11, 10),
            slots = listOf(RotationSlot.Shift("day"), RotationSlot.Rest),
        )

        val preview = plan.upcomingPreview(today)

        assertEquals(14, preview.size)
        assertEquals(today, preview.first().first)
        assertEquals(today.plusDays(13), preview.last().first)
    }

    @Test
    fun rotationSlot_encodingRoundTripsEveryKind() {
        val slots = listOf(
            RotationSlot.Shift("builtin-day"),
            RotationSlot.Rest,
            RotationSlot.Leave,
        )

        assertEquals(
            slots,
            slots.map { slot -> RotationSlot.decode(slot.encode()) },
        )
        assertNull(RotationSlot.decode("SHIFT:"))
        assertNull(RotationSlot.decode("UNKNOWN"))
    }

    @Test
    fun rotationPlan_fromSettingsRejectsIncompleteOrUnknownData() {
        val anchor = LocalDate.of(2026, 10, 29)
        val valid = UserSettings(
            rotationSequence = listOf("SHIFT:day", "REST", "LEAVE"),
            rotationAnchorDate = anchor,
        )

        assertEquals(
            listOf(
                RotationSlot.Shift("day"),
                RotationSlot.Rest,
                RotationSlot.Leave,
            ),
            RotationPlan.fromSettings(valid)?.slots,
        )
        assertNull(
            RotationPlan.fromSettings(
                valid.copy(rotationAnchorDate = null),
            ),
        )
        assertEquals(
            listOf(RotationSlot.Rest),
            RotationPlan.fromSettings(
                valid.copy(rotationSequence = listOf("UNKNOWN", "REST")),
            )?.slots,
        )
        assertNull(
            RotationPlan.fromSettings(
                valid.copy(rotationSequence = listOf("UNKNOWN")),
            ),
        )
    }

    @Test
    fun chinaHolidays_exposesRangesAndMakeupWorkdays() {
        val springFestival = LocalDate.of(2026, 2, 17)
        val nationalDay = LocalDate.of(2026, 10, 3)
        val makeup = LocalDate.of(2026, 10, 10)
        val ordinaryDay = LocalDate.of(2026, 10, 12)

        assertEquals("春节", ChinaHolidays.holidayName(springFestival))
        assertEquals("国庆节", ChinaHolidays.holidayName(nationalDay))
        assertTrue(ChinaHolidays.isMakeupWorkday(makeup))
        assertFalse(ChinaHolidays.isMakeupWorkday(ordinaryDay))
        assertNull(ChinaHolidays.holidayName(ordinaryDay))
        assertEquals(9, ChinaHolidays.daysInMonth(YearMonth.of(2026, 2)))
        assertEquals(7, ChinaHolidays.daysInMonth(YearMonth.of(2026, 10)))
        assertFalse(ChinaHolidays.holidays.first { it.start.year == 2027 }.isConfirmed)
        val pendingSpringFestival = ChinaHolidays.holidayFor(LocalDate.of(2027, 2, 6))
        assertEquals("春节", pendingSpringFestival?.name)
        assertFalse(pendingSpringFestival?.isConfirmed == true)
        assertNull(ChinaHolidays.holidayName(LocalDate.of(2027, 2, 6)))
    }

    @Test
    fun chinaHolidays_upcomingRemovesPastAndSortsNearestFirst() {
        val after2026 = ChinaHolidays.upcoming(LocalDate.of(2026, 10, 29))
        assertEquals(7, after2026.size)
        assertEquals("元旦", after2026.first().name)
        assertEquals(LocalDate.of(2027, 1, 1), after2026.first().start)
        assertTrue(after2026.none(ChinaHoliday::isConfirmed))
        assertEquals(
            listOf("元旦", "春节", "清明节", "劳动节", "端午节", "中秋节", "国庆节"),
            after2026.map(ChinaHoliday::name),
        )
        assertEquals(
            listOf("中秋节", "国庆节"),
            ChinaHolidays.upcoming(LocalDate.of(2026, 9, 26))
                .take(2)
                .map(ChinaHoliday::name),
        )
        assertEquals(
            listOf("元旦", "春节"),
            ChinaHolidays.upcoming(LocalDate.of(2026, 1, 1))
                .take(2)
                .map(ChinaHoliday::name),
        )
        val duringHoliday = ChinaHolidays.upcoming(LocalDate.of(2026, 10, 5))
        assertEquals("国庆节", duringHoliday.first().name)
        assertEquals(LocalDate.of(2026, 10, 7), duringHoliday.first().end)
    }

    @Test
    fun shiftTemplate_calculatesHoursAndValidatesRequiredFields() {
        val template = ShiftTemplate(
            id = "night",
            name = "夜班",
            shortLabel = "夜",
            colorKey = ShiftColorKey.INDIGO,
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 6 * 60 + 30,
            breakMinutes = 30,
            timeRoundingMinutes = 5,
        )

        assertTrue(template.isValid)
        assertEquals(480, template.calculation?.roundedMinutes)
        assertTrue(template.calculation?.crossesMidnight == true)
        assertFalse(template.copy(shortLabel = "").isValid)
        assertFalse(
            template.copy(
                startMinuteOfDay = 9 * 60,
                endMinuteOfDay = 9 * 60,
            ).isValid,
        )
    }
}
