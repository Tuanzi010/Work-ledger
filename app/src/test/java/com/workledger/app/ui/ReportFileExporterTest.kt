package com.workledger.app.ui

import com.workledger.app.domain.ReportMonthRow
import com.workledger.app.domain.WorkReport
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReportFileExporterTest {
    private val report = WorkReport(
        start = LocalDate.of(2026, 10, 1),
        end = LocalDate.of(2026, 10, 31),
        generatedOn = LocalDate.of(2026, 10, 30),
        totalMinutes = 480,
        regularMinutes = 480,
        overtimeMinutes = 0,
        workingDays = 1,
        restDays = 0,
        leaveDays = 0,
        halfLeaveDays = 0,
        dayIncomeCents = 80_000,
        allowanceCents = 0,
        oneTimeIncomeCents = 0,
        fixedDeductionCents = 0,
        oneTimeDeductionCents = 0,
        expectedPayCents = 80_000,
        fullCycleCount = 1,
        dailyRows = emptyList(),
        monthlyRows = listOf(
            ReportMonthRow(YearMonth.of(2026, 10), 480, 1, 0, 80_000),
        ),
    )

    @Test
    fun longImageHasPngHeaderAndContent() {
        val bytes = ReportFileExporter.createLongImage(report, "我的工作")

        assertTrue(bytes.size > 1_000)
        assertTrue(
            bytes.copyOfRange(0, 4)
                .contentEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)),
        )
    }
}
