package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.workledger.app.domain.OpenSourceCatalog
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OpenSourceScreensTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun listSearchesAndOpensDetailCandidates() {
        var openedId: String? = null
        composeRule.setContent {
            WorkLedgerTheme {
                OpenSourceLicensesScreen(
                    onBack = {},
                    onOpenEntry = { openedId = it },
                )
            }
        }

        composeRule.onNodeWithTag("open_source_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("open_source_search").performTextInput("Miuix")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("license_entry_miuix")
            .performScrollTo()
            .performClick()
        assertEquals("miuix", openedId)
    }

    @Test
    fun detailShowsOfflineLicenseTextAndMetadata() {
        val entry = requireNotNull(OpenSourceCatalog.entry("robolectric"))
        composeRule.setContent {
            WorkLedgerTheme {
                OpenSourceLicenseDetailScreen(
                    entry = entry,
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag("license_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("license_text")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
