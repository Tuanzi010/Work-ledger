package com.workledger.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalSearchTest {
    @Test
    fun blankQueryReturnsNoGroups() {
        val result = GlobalSearch.search(
            query = "   ",
            records = listOf(record(LocalDate.of(2026, 10, 31), note = "加班")),
            settings = UserSettings(onboardingComplete = true),
            shiftTemplates = emptyList(),
        )

        assertTrue(result.isEmpty)
        assertEquals(0, result.totalCount)
    }

    @Test
    fun recordSearchMatchesDateNoteStatusAndShiftInNewestFirstOrder() {
        val records = listOf(
            record(LocalDate.of(2026, 10, 30), note = "月末加班"),
            record(LocalDate.of(2026, 10, 31), note = "月末加班"),
            record(
                date = LocalDate.of(2026, 10, 29),
                status = DayStatus.REST,
                shift = ShiftType.NIGHT,
                note = "夜间值班",
            ),
        )

        assertEquals(
            listOf(LocalDate.of(2026, 10, 31), LocalDate.of(2026, 10, 30)),
            GlobalSearch.search("加班", records, UserSettings(), emptyList())
                .records
                .map(WorkDay::date),
        )
        assertEquals(
            listOf(LocalDate.of(2026, 10, 31)),
            GlobalSearch.search("10月31日", records, UserSettings(), emptyList())
                .records
                .map(WorkDay::date),
        )
        assertEquals(
            listOf(LocalDate.of(2026, 10, 31), LocalDate.of(2026, 10, 30)),
            GlobalSearch.search("上班", records, UserSettings(), emptyList())
                .records
                .map(WorkDay::date)
        )
        assertEquals(
            listOf(LocalDate.of(2026, 10, 29)),
            GlobalSearch.search("夜班", records, UserSettings(), emptyList())
                .records
                .map(WorkDay::date),
        )
    }

    @Test
    fun recordTemplatesOnlyAppearWhenTheFeatureIsEnabled() {
        val settings = UserSettings(
            onboardingComplete = true,
            recordTemplates = listOf(
                RecordTemplate(
                    id = "late",
                    name = "月末加班模板",
                    note = "财务结账",
                    totalMinutes = 60,
                ),
            ),
        )

        assertTrue(
            GlobalSearch.search("结账", emptyList(), settings, emptyList())
                .recordTemplates
                .isEmpty(),
        )
        assertEquals(
            listOf("late"),
            GlobalSearch.search(
                "结账",
                emptyList(),
                settings.copy(recordTemplatesEnabled = true),
                emptyList(),
            ).recordTemplates.map(RecordTemplate::id),
        )
    }

    @Test
    fun settingsShiftTemplatesAndLicensesAreSearchableTogether() {
        val result = GlobalSearch.search(
            query = "Miuix",
            records = emptyList(),
            settings = UserSettings(onboardingComplete = true),
            shiftTemplates = emptyList(),
        )
        assertEquals(
            listOf(SettingsSearchId.EXPERIMENTAL),
            result.settings.map(SettingsSearchEntry::id),
        )

        val shift = ShiftTemplate(
            id = "night",
            name = "夜班值班",
            shortLabel = "夜",
            colorKey = ShiftColorKey.INDIGO,
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 7 * 60,
            breakMinutes = 60,
            timeRoundingMinutes = 5,
        )
        assertEquals(
            listOf("night"),
            GlobalSearch.search("值班", emptyList(), UserSettings(), listOf(shift))
                .shiftTemplates
                .map(ShiftTemplate::id),
        )

        assertTrue(
            GlobalSearch.search("Compose", emptyList(), UserSettings(), emptyList())
                .licenses
                .isNotEmpty(),
        )
    }

    @Test
    fun eachGroupKeepsItsOwnResultCap() {
        val records = (1..20).map { day ->
            record(LocalDate.of(2026, 10, day), note = "加班")
        }
        val templates = (1..10).map { index ->
            RecordTemplate(
                id = "template-$index",
                name = "加班模板 $index",
                totalMinutes = 60,
            )
        }
        val shifts = (1..10).map { index ->
            ShiftTemplate(
                id = "shift-$index",
                name = "加班班次 $index",
                shortLabel = "加",
                colorKey = ShiftColorKey.BLUE,
                startMinuteOfDay = 9 * 60,
                endMinuteOfDay = 18 * 60,
                breakMinutes = 60,
                timeRoundingMinutes = 5,
            )
        }

        val result = GlobalSearch.search(
            query = "加班",
            records = records,
            settings = UserSettings(
                onboardingComplete = true,
                recordTemplatesEnabled = true,
                recordTemplates = templates,
            ),
            shiftTemplates = shifts,
        )

        assertEquals(GlobalSearch.MAX_RECORDS, result.records.size)
        assertEquals(GlobalSearch.MAX_RECORD_TEMPLATES, result.recordTemplates.size)
        assertEquals(GlobalSearch.MAX_SHIFT_TEMPLATES, result.shiftTemplates.size)
    }

    private fun record(
        date: LocalDate,
        status: DayStatus = DayStatus.WORKING,
        shift: ShiftType = ShiftType.DAY,
        note: String = "",
    ) = WorkDay(
        date = date,
        status = status,
        shift = shift,
        totalMinutes = 480,
        regularMinutes = 480,
        overtimeMinutes = 0,
        note = note,
        updatedAt = date.toEpochDay(),
    )
}
