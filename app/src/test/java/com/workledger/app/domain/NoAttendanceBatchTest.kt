package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class NoAttendanceBatchTest {
    private val cycle = PayCycle.forMonth(YearMonth.of(2026, 11), 1, 30)
    private val today = LocalDate.of(2026, 11, 20)

    @Test
    fun createRecords_skipsExistingFutureAndOutOfCycleDates() {
        val records = NoAttendanceBatch.createRecords(
            profileId = "default",
            dates = setOf(
                LocalDate.of(2026, 10, 31),
                LocalDate.of(2026, 11, 2),
                LocalDate.of(2026, 11, 3),
                LocalDate.of(2026, 11, 21),
            ),
            existingDates = setOf(LocalDate.of(2026, 11, 3)),
            cycle = cycle,
            today = today,
            timestamp = 123L,
        )

        assertEquals(listOf(LocalDate.of(2026, 11, 2)), records.map(WorkDay::date))
        val record = records.single()
        assertEquals(DayStatus.REST, record.status)
        assertEquals(0, record.totalMinutes)
        assertEquals(NoAttendanceBatch.NOTE, record.note)
        assertEquals(123L, record.createdAt)
        assertEquals(123L, record.updatedAt)
    }

    @Test
    fun createRecords_isStableAndDeduplicated() {
        val date = LocalDate.of(2026, 11, 4)

        val records = NoAttendanceBatch.createRecords(
            profileId = "default",
            dates = setOf(date, date),
            existingDates = emptySet(),
            cycle = cycle,
            today = today,
            timestamp = 9L,
        )

        assertEquals(1, records.size)
        assertTrue(records.single().status == DayStatus.REST)
    }
}
