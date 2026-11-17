package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SettlementExportTest {
    @Test
    fun csvIncludesSummaryLinesAndEscapesUserText() {
        val closeout = CycleCloseout(
            profileId = "default",
            cycleStart = LocalDate.of(2026, 10, 1),
            cycleEnd = LocalDate.of(2026, 10, 31),
            version = 2,
            expectedPayCents = 123_456L,
            actualPayCents = 120_000L,
            paidDate = LocalDate.of(2026, 11, 1),
            note = "到账,含\"引号\"",
            lines = listOf(
                PayrollSettlementLine(
                    label = "夜班,津贴",
                    amountCents = 123_456L,
                    detail = "跨行\n说明",
                    category = PayrollSettlementLineCategory.ALLOWANCE,
                ),
            ),
            fingerprint = "fingerprint",
            engineVersion = 1,
            status = CloseoutStatus.CLOSED,
            closedAt = 1L,
        )

        val csv = SettlementExport.csv(closeout)

        assertTrue(csv.contains("工资周期,版本,状态,应发,实发,到账日期,备注"))
        assertTrue(csv.contains("2026-10-01 至 2026-10-31,2,已结算"))
        assertTrue(csv.contains("\"¥1,234.56\""))
        assertTrue(csv.contains("\"¥1,200.00\""))
        assertTrue(csv.contains("\"到账,含\"\"引号\"\"\""))
        assertTrue(csv.contains("明细类型,名称,说明,金额"))
        assertTrue(csv.contains("津贴,\"夜班,津贴\",\"跨行\n说明\",\"¥1,234.56\""))
    }

    @Test
    fun suggestedFileNameUsesCycleRange() {
        val closeout = CycleCloseout(
            profileId = "default",
            cycleStart = LocalDate.of(2026, 1, 2),
            cycleEnd = LocalDate.of(2026, 2, 1),
            version = 1,
            expectedPayCents = 1L,
            actualPayCents = null,
            paidDate = null,
            fingerprint = "fingerprint",
            engineVersion = 1,
            status = CloseoutStatus.CLOSED,
            closedAt = 1L,
        )

        assertEquals(
            "记一笔-工资结算-2026-01-02-2026-02-01.csv",
            SettlementExport.suggestedFileName(closeout),
        )
    }
}
