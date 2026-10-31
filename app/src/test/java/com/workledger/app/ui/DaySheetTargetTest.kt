package com.workledger.app.ui

import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DaySheetTargetTest {
    private val today = LocalDate.of(2026, 10, 30)

    @Test
    fun emptyPastDateOpensNewEditor() {
        val target = resolveDaySheetTarget(
            date = today.minusDays(1),
            today = today,
            record = null,
        )

        assertTrue(target is DaySheetTarget.New)
        assertNull(target.editorRecord)
    }

    @Test
    fun recordedDateOpensDetailAndOnlyThenCanEdit() {
        val record = recordAt(today.minusDays(1))
        val target = resolveDaySheetTarget(
            date = record.date,
            today = today,
            record = record,
        )

        assertTrue(target is DaySheetTarget.Detail)
        assertNull(target.editorRecord)

        val editing = target.beginEditing()
        assertTrue(editing is DaySheetTarget.Edit)
        assertEquals(record, editing.editorRecord)
    }

    @Test
    fun emptyFutureDateStaysPreview() {
        val target = resolveDaySheetTarget(
            date = today.plusDays(1),
            today = today,
            record = null,
        )

        assertTrue(target is DaySheetTarget.Future)
        assertNull(target.editorRecord)
    }

    @Test
    fun openNewSheetStaysNewEvenAfterRoomPublishesRecord() {
        val date = today.minusDays(2)
        val opened = resolveDaySheetTarget(date = date, today = today, record = null)
        val published = recordAt(date)

        // 保存成功后 Room 会立即推送记录；用户已经打开的面板必须保持新建模式，
        // 不能因为重新查询到记录而变成“保存修改”。
        assertTrue(opened is DaySheetTarget.New)
        assertNull(opened.editorRecord)
        assertTrue(
            resolveDaySheetTarget(date, today, published) is DaySheetTarget.Detail,
        )
    }

    @Test
    fun quickRecordAlwaysOpensEditorForToday() {
        val empty = resolveQuickRecordTarget(today, null)
        assertTrue(empty is DaySheetTarget.New)

        val existing = recordAt(today)
        val editing = resolveQuickRecordTarget(today, existing)
        assertTrue(editing is DaySheetTarget.Edit)
        assertEquals(existing, editing.editorRecord)
    }

    @Test
    fun saveTrackerDeduplicatesOneDateButAllowsDifferentBackfills() {
        val tracker = DaySaveTracker()
        val first = DaySaveKey("profile-a", today.minusDays(2))
        val second = DaySaveKey("profile-a", today.minusDays(1))

        assertTrue(tracker.tryStart(first))
        assertFalse(tracker.tryStart(first))
        assertTrue(tracker.tryStart(second))
        assertEquals(setOf(first, second), tracker.pending.value)

        tracker.finish(first)
        assertTrue(tracker.tryStart(first))
        tracker.finish(first)
        tracker.finish(second)
        assertEquals(emptySet<DaySaveKey>(), tracker.pending.value)
    }

    @Test
    fun targetKindsStayFrozenIndependentlyOfLaterRecordPublication() {
        val date = today.minusDays(1)
        val targets = listOf(
            DaySheetTarget.Future(date),
            DaySheetTarget.Detail(date, recordAt(date)),
            DaySheetTarget.Edit(date, recordAt(date)),
            DaySheetTarget.New(date),
        )

        assertEquals(
            listOf(
                DaySheetTargetKind.FUTURE,
                DaySheetTargetKind.DETAIL,
                DaySheetTargetKind.EDIT,
                DaySheetTargetKind.NEW,
            ),
            targets.map { it.kind },
        )
    }

    private fun recordAt(date: LocalDate) = WorkDay(
        id = 1,
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = 480,
        regularMinutes = 480,
        overtimeMinutes = 0,
    )
}
