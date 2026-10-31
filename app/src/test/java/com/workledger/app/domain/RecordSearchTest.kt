package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecordSearchTest {
    @Test
    fun filter_matchesDateRangeStatusShiftAndNoteKeyword() {
        val records = listOf(
            day("2026-10-01", DayStatus.WORKING, ShiftType.DAY, "项目 A 收尾"),
            day("2026-10-05", DayStatus.REST, ShiftType.NIGHT, "补休"),
            day("2026-10-08", DayStatus.WORKING, ShiftType.NIGHT, "夜班巡检"),
            day("2026-10-12", DayStatus.LEAVE, ShiftType.DAY, "家中有事"),
        )

        val filtered = RecordSearch.filter(
            records = records,
            filter = RecordFilter(
                startDate = LocalDate.of(2026, 10, 5),
                endDate = LocalDate.of(2026, 10, 10),
                statuses = setOf(DayStatus.WORKING),
                shifts = setOf(ShiftType.NIGHT),
                noteQuery = "巡检",
            ),
        )

        assertEquals(listOf(LocalDate.of(2026, 10, 8)), filtered.map(WorkDay::date))
    }

    @Test
    fun filter_isInclusiveAndSortedNewestFirst() {
        val records = listOf(
            day("2026-09-30", DayStatus.WORKING, ShiftType.DAY),
            day("2026-10-01", DayStatus.REST, ShiftType.DAY),
            day("2026-10-31", DayStatus.LEAVE, ShiftType.DAY),
            day("2026-11-01", DayStatus.WORKING, ShiftType.DAY),
        )

        val filtered = RecordSearch.filter(
            records,
            RecordFilter(
                startDate = LocalDate.of(2026, 10, 1),
                endDate = LocalDate.of(2026, 10, 31),
            ),
        )

        assertEquals(
            listOf(LocalDate.of(2026, 10, 31), LocalDate.of(2026, 10, 1)),
            filtered.map(WorkDay::date),
        )
    }

    @Test
    fun normalized_swapsReversedDatesTrimsKeywordAndKeepsInclusiveBoundaries() {
        val filter = RecordFilter(
            startDate = LocalDate.of(2026, 10, 20),
            endDate = LocalDate.of(2026, 10, 2),
            noteQuery = "  巡检  ",
        ).normalized()

        assertEquals(LocalDate.of(2026, 10, 2), filter.startDate)
        assertEquals(LocalDate.of(2026, 10, 20), filter.endDate)
        assertEquals("巡检", filter.noteQuery)
        assertTrue(
            filter.matches(
                day("2026-10-02", DayStatus.WORKING, ShiftType.DAY, note = "巡检"),
            ),
        )
        assertTrue(
            filter.matches(
                day("2026-10-20", DayStatus.WORKING, ShiftType.DAY, note = "巡检"),
            ),
        )
        assertFalse(filter.matches(day("2026-10-21", DayStatus.WORKING, ShiftType.DAY)))
    }

    @Test
    fun emptyCriteriaMatchEverything() {
        val day = day("2026-10-29", DayStatus.WORKING, ShiftType.DAY)

        assertTrue(RecordFilter().matches(day))
        assertFalse(RecordFilter().hasActiveCriteria)
    }

    @Test
    fun batchStatus_normalizesNonWorkingAndRestoresStandardMinutes() {
        val working = day(
            "2026-10-29",
            DayStatus.WORKING,
            ShiftType.NIGHT,
            totalMinutes = 540,
            overtimeMinutes = 60,
        ).copy(
            startMinuteOfDay = 1320,
            endMinuteOfDay = 390,
            breakMinutes = 30,
            shiftTemplateId = "night",
        )

        val rested = RecordBatchEdit.applyStatus(
            records = listOf(working),
            status = DayStatus.REST,
            standardMinutes = 480,
            updatedAt = 200,
        ).single()
        assertEquals(DayStatus.REST, rested.status)
        assertEquals(0, rested.totalMinutes)
        assertEquals(null, rested.overtimeMinutes)
        assertEquals(null, rested.startMinuteOfDay)
        assertEquals(null, rested.shiftTemplateId)
        assertEquals(ShiftType.NIGHT, rested.shift)
        assertEquals(200L, rested.updatedAt)

        val restored = RecordBatchEdit.applyStatus(
            records = listOf(rested),
            status = DayStatus.WORKING,
            standardMinutes = 480,
            updatedAt = 300,
        ).single()
        assertEquals(DayStatus.WORKING, restored.status)
        assertEquals(480, restored.totalMinutes)
        assertEquals(null, restored.overtimeMinutes)
        assertEquals(null, restored.startMinuteOfDay)
        assertEquals(300L, restored.updatedAt)
    }

    @Test
    fun batchShiftOnlyChangesShiftAndTimestamp() {
        val source = day(
            "2026-10-29",
            DayStatus.WORKING,
            ShiftType.DAY,
            totalMinutes = 480,
        )

        val updated = RecordBatchEdit.applyShift(
            records = listOf(source),
            shift = ShiftType.NIGHT,
            updatedAt = 400,
        ).single()

        assertEquals(ShiftType.NIGHT, updated.shift)
        assertEquals(480, updated.totalMinutes)
        assertEquals(source.note, updated.note)
        assertEquals(400L, updated.updatedAt)
    }

    private fun day(
        date: String,
        status: DayStatus,
        shift: ShiftType,
        note: String = "",
        totalMinutes: Int = 0,
        overtimeMinutes: Int? = null,
    ): WorkDay {
        return WorkDay(
            date = LocalDate.parse(date),
            status = status,
            shift = shift,
            totalMinutes = totalMinutes,
            regularMinutes = null,
            overtimeMinutes = overtimeMinutes,
            note = note,
        )
    }
}
