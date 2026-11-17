package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.workledger.app.domain.RecordTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecordTemplatesScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyStateExplainsHowToCreateTheFirstTemplate() {
        composeRule.setContent {
            WorkLedgerTheme {
                RecordTemplatesScreen(
                    templates = emptyList(),
                    miuixEnabled = false,
                    onBack = {},
                    onDelete = {},
                )
            }
        }

        composeRule.onNodeWithTag("record_templates_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("record_templates_empty").assertIsDisplayed()
        composeRule.onNodeWithText("还没有记录模板").assertIsDisplayed()
    }

    @Test
    fun deleteRequiresConfirmationAndReportsTheTemplateId() {
        val template = RecordTemplate(
            id = "night",
            name = "夜班常用",
            shift = ShiftType.NIGHT,
            totalMinutes = 480,
            overtimeMinutes = 60,
        )
        var deletedId: String? = null
        composeRule.setContent {
            WorkLedgerTheme {
                RecordTemplatesScreen(
                    templates = listOf(template),
                    miuixEnabled = true,
                    onBack = {},
                    onDelete = { deletedId = it },
                )
            }
        }

        composeRule.onNodeWithText("夜班常用").assertIsDisplayed()
        composeRule.onNodeWithTag("record_template_manage_night").performClick()
        composeRule.onNodeWithTag("record_template_delete_night").performClick()
        composeRule.onNodeWithTag("record_template_delete_confirm")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("record_template_delete_confirm").performClick()

        assertEquals("night", deletedId)
    }

    @Test
    fun manageActionsExposeEnabledMoveAndDuplicateCallbacks() {
        val first = RecordTemplate(
            id = "day",
            name = "工作日",
            totalMinutes = 480,
        )
        val second = RecordTemplate(
            id = "night",
            name = "夜班",
            shift = ShiftType.NIGHT,
            totalMinutes = 480,
        )
        var toggled: Pair<String, Boolean>? = null
        var moved: Pair<String, Int>? = null
        var duplicated: String? = null
        composeRule.setContent {
            WorkLedgerTheme {
                RecordTemplatesScreen(
                    templates = listOf(first, second),
                    miuixEnabled = false,
                    onBack = {},
                    onDelete = {},
                    onToggleEnabled = { id, enabled -> toggled = id to enabled },
                    onMove = { id, offset -> moved = id to offset },
                    onDuplicate = { duplicated = it },
                )
            }
        }

        composeRule.onNodeWithTag("record_template_manage_night").performClick()
        composeRule.onNodeWithTag("record_template_up_night").performClick()
        composeRule.onNodeWithTag("record_template_duplicate_night").performClick()
        composeRule.onNodeWithTag("record_template_enabled_night").performClick()

        assertEquals("night" to -1, moved)
        assertEquals("night", duplicated)
        assertEquals("night" to false, toggled)
    }
}
