package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DataHealthAnalyzerTest {
    private val today = LocalDate.of(2026, 10, 30)

    private val template = ShiftTemplate(
        id = "builtin-day",
        name = "白班",
        shortLabel = "白",
        colorKey = ShiftColorKey.GREEN,
        startMinuteOfDay = 9 * 60,
        endMinuteOfDay = 18 * 60,
        breakMinutes = 60,
        timeRoundingMinutes = 5,
    )

    private val healthySettings = UserSettings(
        onboardingComplete = true,
        hourlyRateCents = 3000,
    )

    @Test
    fun healthyDataHasNoWarningOrError() {
        val report = DataHealthAnalyzer.analyze(
            records = listOf(workDay(today.minusDays(1), totalMinutes = 480)),
            templates = listOf(template),
            settings = healthySettings,
            today = today,
        )

        assertTrue(report.isHealthy)
        assertEquals(DataHealthSeverity.OK, report.highestSeverity)
        assertEquals(1, report.recordCount)
    }

    @Test
    fun duplicateDatesAreReportedAsError() {
        val duplicate = workDay(today.minusDays(2), totalMinutes = 480)
        val report = DataHealthAnalyzer.analyze(
            records = listOf(duplicate, duplicate.copy(id = 2)),
            templates = listOf(template),
            settings = healthySettings,
            today = today,
        )

        assertTrue(report.issues.any { it.title == "存在重复日期记录" })
        assertEquals(DataHealthSeverity.ERROR, report.highestSeverity)
    }

    @Test
    fun futureDatesAndMissingTemplatesAreWarnings() {
        val report = DataHealthAnalyzer.analyze(
            records = listOf(
                workDay(today.plusDays(3), totalMinutes = 480, templateId = "deleted"),
            ),
            templates = listOf(template),
            settings = healthySettings.copy(
                rotationSequence = listOf("SHIFT:deleted"),
            ),
            today = today,
        )

        assertTrue(report.issues.any { it.title == "存在未来日期记录" })
        assertTrue(report.issues.any { it.title == "班次引用缺失" })
        assertTrue(report.issues.any { it.title == "轮班引用缺失" })
        assertEquals(DataHealthSeverity.WARNING, report.highestSeverity)
    }

    @Test
    fun invalidMinutesAndAdjustmentsAreErrors() {
        val report = DataHealthAnalyzer.analyze(
            records = listOf(
                workDay(today.minusDays(1), totalMinutes = 0),
            ),
            templates = listOf(template),
            settings = healthySettings,
            adjustments = listOf(
                IncomeAdjustment(
                    cycleStart = today,
                    cycleEnd = today.minusDays(1),
                    type = IncomeAdjustmentType.BONUS,
                    amountCents = 0,
                ),
            ),
            today = today,
        )

        assertTrue(report.issues.any { it.title == "工时数值异常" })
        assertTrue(report.issues.any { it.title == "一次性收入数据异常" })
        assertFalse(report.isHealthy)
    }

    @Test
    fun healthyAutomaticBackupSuppressesDuplicateManualBackupReminder() {
        val report = DataHealthAnalyzer.analyze(
            records = listOf(workDay(today.minusDays(1), totalMinutes = 480)),
            templates = listOf(template),
            settings = healthySettings.copy(
                backupReminderEnabled = true,
                backupReminderAnchorEpochDay = today.minusDays(45).toEpochDay(),
            ),
            today = today,
            backupHealth = BackupHealth(
                state = BackupHealthState.HEALTHY,
                lastSuccessDate = today.minusDays(1),
                daysSinceSuccess = 1,
            ),
        )

        assertFalse(report.issues.any { it.title == "备份可能已过期" })
    }

    @Test
    fun diagnosticTextDoesNotContainNotesOrAmounts() {
        val report = DataHealthAnalyzer.analyze(
            records = listOf(
                workDay(
                    today.minusDays(1),
                    totalMinutes = 480,
                    note = "客户名称与私密备注",
                ),
            ),
            templates = listOf(template),
            settings = healthySettings.copy(
                backupReminderEnabled = true,
                backupReminderAnchorEpochDay = today.minusDays(45).toEpochDay(),
            ),
            today = today,
        )

        val text = report.toDiagnosticText("0.19.0")

        assertTrue(text.contains("数据体检摘要"))
        assertTrue(text.contains("记录数：1"))
        assertFalse(text.contains("客户名称与私密备注"))
        assertFalse(text.contains("3000"))
        assertTrue(text.contains("不含工时备注、金额"))
    }

    private fun workDay(
        date: LocalDate,
        totalMinutes: Int,
        templateId: String? = "builtin-day",
        note: String = "",
    ) = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = totalMinutes,
        regularMinutes = null,
        overtimeMinutes = null,
        shiftTemplateId = templateId,
        note = note,
    )
}
