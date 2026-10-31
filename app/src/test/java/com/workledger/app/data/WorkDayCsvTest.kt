package com.workledger.app.data

import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.LeavePortion
import com.workledger.app.domain.LeaveType
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WorkDayCsvTest {
    @Test
    fun encodeAndDecode_roundTripsNotesAndStatuses() {
        val days = listOf(
            WorkDay(
                date = LocalDate.of(2026, 10, 29),
                status = DayStatus.WORKING,
                shift = ShiftType.NIGHT,
                totalMinutes = 600,
                regularMinutes = 480,
                overtimeMinutes = 120,
                note = "临时顶班, 补 \"半小时\"\n第二行",
            ),
            WorkDay(
                date = LocalDate.of(2026, 10, 28),
                status = DayStatus.REST,
                shift = ShiftType.DAY,
                totalMinutes = 0,
                regularMinutes = null,
                overtimeMinutes = null,
                note = "调休",
            ),
            WorkDay(
                date = LocalDate.of(2026, 10, 27),
                status = DayStatus.LEAVE,
                shift = ShiftType.DAY,
                totalMinutes = 0,
                regularMinutes = null,
                overtimeMinutes = null,
            ),
        )

        val encoded = WorkDayCsv.encode(days)
        val result = WorkDayCsv.decode(encoded)

        assertTrue(encoded.startsWith("\uFEFF${WorkDayCsv.HEADER}"))
        assertEquals(0, result.skippedRows)
        assertEquals(0, result.duplicateDates)
        assertEquals(
            listOf(
                LocalDate.of(2026, 10, 27),
                LocalDate.of(2026, 10, 28),
                LocalDate.of(2026, 10, 29),
            ),
            result.days.map(WorkDay::date),
        )

        val working = result.days.last()
        assertEquals(DayStatus.WORKING, working.status)
        assertEquals(ShiftType.NIGHT, working.shift)
        assertEquals(600, working.totalMinutes)
        assertEquals(480, working.regularMinutes)
        assertEquals(120, working.overtimeMinutes)
        assertEquals("临时顶班, 补 \"半小时\"\n第二行", working.note)
        assertEquals(DayStatus.REST, result.days[1].status)
        assertEquals(DayStatus.LEAVE, result.days.first().status)
    }

    @Test
    fun decode_acceptsChineseHeaderAndLastDuplicateWins() {
        val csv = """
            日期,状态,班次,总分钟,加班分钟,备注
            2026-10-08,上班,夜班,570,90,第一版
            2026-10-08,上班,白班,480,0,后一版覆盖
        """.trimIndent()

        val result = WorkDayCsv.decode(csv)

        assertEquals(1, result.days.size)
        assertEquals(1, result.duplicateDates)
        assertEquals(0, result.skippedRows)
        assertEquals(ShiftType.DAY, result.days.single().shift)
        assertEquals(480, result.days.single().totalMinutes)
        assertEquals("后一版覆盖", result.days.single().note)
    }

    @Test
    fun decode_skipsMalformedRowsAndKeepsValidOnes() {
        val csv = """
            date,status,shift,totalMinutes,overtimeMinutes,note
            not-a-date,WORKING,DAY,480,,坏日期
            2026-10-01,VACATION,DAY,480,,坏状态
            2026-10-02,WORKING,DAY,eight,,坏分钟
            2026-10-03,WORKING,DAY,480,600,加班超总工时
            2026-10-04,WORKING,DAY,0,,上班却零工时
            2026-10-05,REST,DAY,0,,有效休息
        """.trimIndent()

        val result = WorkDayCsv.decode(csv)

        assertEquals(5, result.skippedRows)
        assertEquals(1, result.days.size)
        assertEquals(LocalDate.of(2026, 10, 5), result.days.single().date)
        assertEquals(DayStatus.REST, result.days.single().status)
    }

    @Test
    fun decode_normalizesNonWorkingRowsAndCapsNotes() {
        val longNote = "备".repeat(240)
        val csv = "2026-10-06,休息,白班,600,120,$longNote"

        val result = WorkDayCsv.decode(csv)
        val day = result.days.single()

        assertEquals(0, day.totalMinutes)
        assertEquals(null, day.overtimeMinutes)
        assertEquals(200, day.note.length)
    }

    @Test
    fun timedEntryFields_roundTripAndRecalculateTotal() {
        val day = WorkDay(
            date = LocalDate.of(2026, 10, 30),
            status = DayStatus.WORKING,
            shift = ShiftType.NIGHT,
            totalMinutes = 480,
            regularMinutes = null,
            overtimeMinutes = null,
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 6 * 60 + 30,
            breakMinutes = 30,
            timeRoundingMinutes = 15,
            shiftTemplateId = "builtin-night",
            shiftTemplateName = "夜班",
            shiftShortLabel = "夜",
            shiftColorKey = ShiftColorKey.INDIGO,
            note = "夜班",
        )

        val encoded = WorkDayCsv.encode(listOf(day))
        val decoded = WorkDayCsv.decode(encoded).days.single()

        assertEquals(22 * 60, decoded.startMinuteOfDay)
        assertEquals(6 * 60 + 30, decoded.endMinuteOfDay)
        assertEquals(30, decoded.breakMinutes)
        assertEquals(15, decoded.timeRoundingMinutes)
        assertEquals("builtin-night", decoded.shiftTemplateId)
        assertEquals("夜班", decoded.shiftTemplateName)
        assertEquals("夜", decoded.shiftShortLabel)
        assertEquals(ShiftColorKey.INDIGO, decoded.shiftColorKey)
        assertEquals(480, decoded.totalMinutes)
        assertTrue(encoded.contains("startMinuteOfDay,endMinuteOfDay"))
        assertTrue(encoded.contains("shiftTemplateId,shiftTemplateName"))
    }

    @Test
    fun decode_keepsOldSixColumnCsvCompatible() {
        val csv = """
            date,status,shift,totalMinutes,overtimeMinutes,note
            2026-10-30,WORKING,DAY,510,30,旧版记录
        """.trimIndent()

        val day = WorkDayCsv.decode(csv).days.single()

        assertEquals(510, day.totalMinutes)
        assertEquals("旧版记录", day.note)
        assertEquals(null, day.startMinuteOfDay)
        assertEquals(null, day.endMinuteOfDay)
    }

    @Test
    fun decode_keepsV08TenColumnCsvCompatibleWithoutTemplateSnapshot() {
        val csv = """
            date,status,shift,totalMinutes,overtimeMinutes,note,startMinuteOfDay,endMinuteOfDay,breakMinutes,timeRoundingMinutes
            2026-10-30,WORKING,NIGHT,480,0,v0.8,1320,390,30,5
        """.trimIndent()

        val day = WorkDayCsv.decode(csv).days.single()

        assertEquals(480, day.totalMinutes)
        assertEquals(1320, day.startMinuteOfDay)
        assertEquals(390, day.endMinuteOfDay)
        assertEquals(null, day.shiftTemplateId)
        assertEquals(null, day.shiftColorKey)
    }

    @Test
    fun decode_rejectsUnknownShiftSnapshotColor() {
        val csv = """
            date,status,shift,totalMinutes,overtimeMinutes,note,startMinuteOfDay,endMinuteOfDay,breakMinutes,timeRoundingMinutes,shiftTemplateId,shiftTemplateName,shiftShortLabel,shiftColorKey
            2026-10-30,WORKING,DAY,480,,坏颜色,540,1080,60,5,id,班,班,VIOLET
        """.trimIndent()

        val result = WorkDayCsv.decode(csv)

        assertEquals(1, result.skippedRows)
        assertTrue(result.days.isEmpty())
    }

    @Test
    fun leaveFields_roundTripAndChineseValuesAreAccepted() {
        val leave = WorkDay(
            date = LocalDate.of(2026, 10, 31),
            status = DayStatus.LEAVE,
            shift = ShiftType.DAY,
            totalMinutes = 0,
            regularMinutes = null,
            overtimeMinutes = null,
            leaveType = LeaveType.SICK,
            leavePortion = LeavePortion.AFTERNOON,
            leavePaid = true,
            note = "下午复诊",
        )

        val decoded = WorkDayCsv.decode(WorkDayCsv.encode(listOf(leave))).days.single()
        assertEquals(LeaveType.SICK, decoded.leaveType)
        assertEquals(LeavePortion.AFTERNOON, decoded.leavePortion)
        assertTrue(decoded.leavePaid)

        val chinese = WorkDayCsv.decode(
            """
            date,status,shift,totalMinutes,overtimeMinutes,note,startMinuteOfDay,endMinuteOfDay,breakMinutes,timeRoundingMinutes,shiftTemplateId,shiftTemplateName,shiftShortLabel,shiftColorKey,leaveType,leavePortion,leavePaid
            2026-11-01,请假,白班,0,,调休,,,,,,,,,调休,上午半天,计薪
            """.trimIndent(),
        ).days.single()
        assertEquals(LeaveType.COMP_TIME, chinese.leaveType)
        assertEquals(LeavePortion.MORNING, chinese.leavePortion)
        assertTrue(chinese.leavePaid)
    }

    @Test
    fun oldCsvWithoutLeaveColumnsDefaultsToFullUnpaidLeave() {
        val csv = """
            date,status,shift,totalMinutes,overtimeMinutes,note,startMinuteOfDay,endMinuteOfDay,breakMinutes,timeRoundingMinutes,shiftTemplateId,shiftTemplateName,shiftShortLabel,shiftColorKey
            2026-10-30,LEAVE,DAY,0,,旧请假,,,,,,,
        """.trimIndent()

        val day = WorkDayCsv.decode(csv).days.single()

        assertEquals(DayStatus.LEAVE, day.status)
        assertEquals(null, day.leaveType)
        assertEquals(LeavePortion.FULL, day.leavePortion)
        assertEquals(false, day.leavePaid)
    }

    @Test
    fun malformedLeaveColumnsAreSkipped() {
        val csv = """
            date,status,shift,totalMinutes,overtimeMinutes,note,startMinuteOfDay,endMinuteOfDay,breakMinutes,timeRoundingMinutes,shiftTemplateId,shiftTemplateName,shiftShortLabel,shiftColorKey,leaveType,leavePortion,leavePaid
            2026-10-30,LEAVE,DAY,0,,坏类型,,,,,,,,UNKNOWN,FULL,false
            2026-10-31,LEAVE,DAY,0,,坏时长,,,,,,,,ANNUAL,QUARTER,false
            2026-11-01,LEAVE,DAY,0,,坏计薪,,,,,,,,ANNUAL,FULL,maybe
        """.trimIndent()

        val result = WorkDayCsv.decode(csv)

        assertEquals(3, result.skippedRows)
        assertTrue(result.days.isEmpty())
    }

    @Test
    fun reorderedAndChineseHeadersProduceMappingReport() {
        val csv = """
            备注,总分钟,日期,班次,状态,未知列
            字段重排,510,2026-10-30,夜班,上班,忽略
        """.trimIndent()

        val result = WorkDayCsv.decode(csv)
        val day = result.days.single()

        assertTrue(result.mapping.hasHeader)
        assertEquals(CsvField.DATE, result.mapping.mappedFields[0].field)
        assertEquals(5, result.mapping.mappedCount)
        assertEquals(listOf("未知列"), result.mapping.ignoredHeaders)
        assertEquals("字段重排", day.note)
        assertEquals(510, day.totalMinutes)
        assertEquals(ShiftType.NIGHT, day.shift)
        assertTrue(result.mapping.missingOptionalFields.contains(CsvField.START_MINUTE))
    }

    @Test
    fun reportsBadRowsAndEveryDuplicateDateRow() {
        val csv = """
            date,status,shift,totalMinutes,note
            2026-10-01,WORKING,DAY,480,first
            2026-10-01,WORKING,DAY,500,last
            bad-date,WORKING,DAY,480,bad
            2026-10-02,REST,DAY,0,rest
        """.trimIndent()

        val result = WorkDayCsv.decode(csv)

        assertEquals(2, result.days.size)
        assertEquals(1, result.skippedRows)
        assertEquals(1, result.duplicateDates)
        assertEquals(
            CsvRowIssue(rowNumber = 4, reason = "日期无效"),
            result.rowIssues.single(),
        )
        assertEquals(
            CsvDuplicateDate(
                date = LocalDate.of(2026, 10, 1),
                rowNumbers = listOf(2, 3),
            ),
            result.duplicateDateDetails.single(),
        )
        assertEquals("last", result.days.first().note)
    }

    @Test
    fun missingRequiredHeaderSkipsEveryDataRowWithClearReason() {
        val result = WorkDayCsv.decode(
            """
            date,status,shift,note
            2026-10-01,WORKING,DAY,missing total
            """.trimIndent(),
        )

        assertEquals(1, result.skippedRows)
        assertTrue(result.days.isEmpty())
        assertEquals(listOf(CsvField.TOTAL_MINUTES), result.mapping.missingRequiredFields)
        assertTrue(result.rowIssues.single().reason.contains("总分钟"))
    }
}
