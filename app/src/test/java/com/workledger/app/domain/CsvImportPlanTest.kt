package com.workledger.app.domain

import com.workledger.app.data.WorkDayCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CsvImportPlanTest {
    @Test
    fun existingDatesDefaultToSkipAndIdenticalDatesAreReportedAsSame() {
        val result = WorkDayCsv.decode(
            """
            date,status,shift,totalMinutes,overtimeMinutes,note
            2026-11-01,WORKING,DAY,480,0,new
            2026-11-02,WORKING,DAY,540,0,changed
            2026-11-03,WORKING,DAY,480,0,same
            bad-date,WORKING,DAY,480,0,bad
            """.trimIndent(),
        )

        val plan = CsvImportPlanner.build(
            result = result,
            currentRecords = listOf(
                day(2, 480, "old"),
                day(3, 480, "same"),
            ),
        )

        assertEquals(1, plan.addCount)
        assertEquals(0, plan.overwriteCount)
        assertEquals(1, plan.sameCount)
        assertEquals(1, plan.skipCount)
        assertEquals(1, plan.invalidCount)
        assertEquals(CsvImportCategory.SKIP, plan.items[1].category)
        assertEquals(CsvImportCategory.SAME, plan.items[2].category)
    }

    @Test
    fun selectingAnExistingDateWritesTheIncomingValuesWithoutChangingIdentity() {
        val result = WorkDayCsv.decode(
            """
            date,status,shift,totalMinutes,overtimeMinutes,note
            2026-11-02,WORKING,NIGHT,600,60,new note
            """.trimIndent(),
        )
        val existing = day(2, 480, "old note").copy(id = 42, createdAt = 123)
        val plan = CsvImportPlanner.build(result, listOf(existing))
            .withSelectedOverwriteDates(setOf(existing.date))

        val imported = plan.selectedRecords("profile-a", timestamp = 999).single()

        assertEquals(1, plan.overwriteCount)
        assertEquals(42, imported.id)
        assertEquals("profile-a", imported.profileId)
        assertEquals(123, imported.createdAt)
        assertEquals(999, imported.updatedAt)
        assertEquals(600, imported.totalMinutes)
        assertEquals("new note", imported.note)
    }

    @Test
    fun recordsFromAnotherProfileDoNotMakeAnIncomingDateLookPresent() {
        val result = WorkDayCsv.decode(
            """
            date,status,shift,totalMinutes,overtimeMinutes,note
            2026-11-02,WORKING,DAY,480,0,incoming
            """.trimIndent(),
        )
        val otherProfile = day(2, 480, "other").copy(profileId = "other")

        val plan = CsvImportPlanner.build(
            result = result,
            currentRecords = listOf(otherProfile),
            targetProfileId = "current",
        )

        assertEquals(1, plan.addCount)
        assertEquals(0, plan.skipCount)
        assertEquals(null, plan.items.single().existing)
    }

    @Test
    fun duplicateRowsAndDifferenceSummaryNeverExposeCurrentNoteText() {
        val result = WorkDayCsv.decode(
            """
            date,status,shift,totalMinutes,overtimeMinutes,note
            2026-11-02,WORKING,DAY,480,0,first
            2026-11-02,WORKING,DAY,540,0,second
            """.trimIndent(),
        )
        val plan = CsvImportPlanner.build(
            result = result,
            currentRecords = listOf(day(2, 480, "private current note")),
        )

        assertEquals(1, plan.invalidCount)
        assertTrue(plan.items.single().differenceSummary.contains("总工时"))
        assertTrue(plan.items.single().differenceSummary.contains("备注"))
        assertFalse(plan.items.single().differenceSummary.contains("private current note"))
        assertFalse(plan.items.single().differenceSummary.contains("second"))
    }

    private fun day(dayOfMonth: Int, minutes: Int, note: String): WorkDay = WorkDay(
        date = LocalDate.of(2026, 11, dayOfMonth),
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = minutes,
        regularMinutes = minutes,
        overtimeMinutes = 0,
        note = note,
    )
}
