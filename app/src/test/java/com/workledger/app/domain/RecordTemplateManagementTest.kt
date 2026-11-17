package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordTemplateManagementTest {
    private val templates = listOf(
        RecordTemplate(id = "a", name = "白班", totalMinutes = 480),
        RecordTemplate(
            id = "b",
            name = "夜班",
            shift = ShiftType.NIGHT,
            totalMinutes = 480,
            enabled = false,
        ),
        RecordTemplate(id = "c", name = "休息", status = DayStatus.REST),
    )

    @Test
    fun activeOnlyReturnsSelectableTemplatesInSavedOrder() {
        assertEquals(listOf("a", "c"), RecordTemplateManagement.active(templates).map { it.id })
    }

    @Test
    fun setEnabledKeepsEveryOtherFieldAndOrder() {
        val updated = RecordTemplateManagement.setEnabled(templates, "b", true)

        assertTrue(updated.first { it.id == "b" }.enabled)
        assertEquals(listOf("a", "b", "c"), updated.map { it.id })
    }

    @Test
    fun moveStopsAtListBoundaries() {
        assertEquals(
            listOf("b", "a", "c"),
            RecordTemplateManagement.move(templates, "b", -1).map { it.id },
        )
        assertEquals(
            templates,
            RecordTemplateManagement.move(templates, "a", -1),
        )
        assertEquals(
            templates,
            RecordTemplateManagement.move(templates, "c", 1),
        )
    }

    @Test
    fun duplicateUsesUniqueNameAndEnablesCopy() {
        val duplicated = RecordTemplateManagement.duplicate(
            templates = templates,
            templateId = "b",
            newId = "copy",
        )

        requireNotNull(duplicated)
        val copy = duplicated.last()
        assertEquals("copy", copy.id)
        assertEquals("夜班 副本", copy.name)
        assertTrue(copy.enabled)
        assertEquals(4, duplicated.size)
        assertEquals(
            "夜班 副本 2",
            RecordTemplateManagement.duplicateName(
                source = "夜班",
                existingNames = listOf("夜班", "夜班 副本"),
            ),
        )
    }

    @Test
    fun duplicateReturnsNullForMissingTemplateOrFullList() {
        assertNull(
            RecordTemplateManagement.duplicate(
                templates = templates,
                templateId = "missing",
                newId = "copy",
            ),
        )
        val full = List(RecordTemplateManagement.MAX_TEMPLATES) { index ->
            RecordTemplate(
                id = "id-$index",
                name = "模板$index",
                totalMinutes = 480,
            )
        }
        assertNull(
            RecordTemplateManagement.duplicate(
                templates = full,
                templateId = "id-0",
                newId = "copy",
            ),
        )
    }

    @Test
    fun legacyTemplateDefaultsToEnabled() {
        assertTrue(RecordTemplate(id = "old", name = "旧模板").enabled)
        assertFalse(templates[1].enabled)
    }
}
