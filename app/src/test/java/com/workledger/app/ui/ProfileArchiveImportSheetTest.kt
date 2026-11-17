package com.workledger.app.ui

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import com.workledger.app.data.ProfileArchive
import com.workledger.app.data.ProfileArchiveMergeReport
import com.workledger.app.data.ProfileArchiveImportMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkProfile
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h1200dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileArchiveImportSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun switchingImportModeUpdatesConfirmationWithoutRebuildingInput() {
        var confirmed: ProfileArchiveImportMode? = null
        val preview = preview()

        composeRule.setContent {
            WorkLedgerTheme {
                ProfileArchiveImportSheet(
                    preview = preview,
                    miuixEnabled = false,
                    onDismiss = {},
                    onConfirm = { confirmed = it },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("新建工作档案").assertIsDisplayed()
        composeRule.onNodeWithText("新建并导入").assertIsDisplayed()
        composeRule.onNodeWithText("替换当前工作")
            .assertHasClickAction()
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("确认替换当前工作").assertExists()
        composeRule.onNodeWithTag("profile_archive_import_confirm")
            .performScrollTo()
            .performClick()

        assertEquals(ProfileArchiveImportMode.REPLACE_CURRENT, confirmed)
    }

    @Test
    fun miuixThemeKeepsTheSameImportModeInteraction() {
        var confirmed: ProfileArchiveImportMode? = null
        val preview = preview()

        composeRule.setContent {
            WorkLedgerTheme {
                ProfileArchiveImportSheet(
                    preview = preview,
                    miuixEnabled = true,
                    onDismiss = {},
                    onConfirm = { confirmed = it },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("替换当前工作")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_archive_import_confirm")
            .performScrollTo()
            .performClick()

        assertEquals(ProfileArchiveImportMode.REPLACE_CURRENT, confirmed)
    }

    private fun preview(): ProfileArchiveImportPreview {
        val settings = UserSettings(onboardingComplete = true)
        return ProfileArchiveImportPreview(
            sourceName = "profile.json",
            archive = ProfileArchive(
                appVersion = "1.1.7",
                exportedAt = "2026-11-12T12:00:00Z",
                profile = WorkProfile(id = "source", name = "Source"),
                settings = settings,
                records = emptyList(),
                shiftTemplates = emptyList(),
            ),
            targetProfileId = "default",
            targetProfileName = "Current",
            mergePreview = ProfileArchiveMergeReport(),
        )
    }
}
