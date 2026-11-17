package com.workledger.app.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProjectAboutScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent(
        onBack: () -> Unit = {},
        onOpenSourceLicenses: () -> Unit = {},
    ) {
        composeRule.setContent {
            WorkLedgerTheme {
                ProjectAboutScreen(
                    onBack = onBack,
                    onOpenSourceLicenses = onOpenSourceLicenses,
                )
            }
        }
    }

    @Test
    fun projectPageShowsGithubMarkAddressLicenseAndLibraryEntry() {
        setContent()

        composeRule.onNodeWithTag("project_about_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("project_app_icon").assertIsDisplayed()
        composeRule.onNodeWithTag("project_github_backdrop").assertIsDisplayed()
        composeRule.onNodeWithTag("project_repository_row").assertIsDisplayed()
        composeRule.onNodeWithTag("project_license_row").assertIsDisplayed()
        composeRule.onNodeWithTag("project_open_source_row").assertIsDisplayed()
    }

    @Test
    fun licenseRowOpensOfflineSummaryAndLibraryRowNavigates() {
        var openedLibraries = false
        setContent(onOpenSourceLicenses = { openedLibraries = true })

        composeRule.onNodeWithTag("project_license_row")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("project_license_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("project_license_confirm").performClick()
        composeRule.onNodeWithTag("project_open_source_row")
            .performScrollTo()
            .performClick()
        assertTrue(openedLibraries)
    }

    @Test
    fun repositoryRowOpensTheConfiguredGithubAddress() {
        var openedUrl: String? = null
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) {
                openedUrl = uri
            }
        }
        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                WorkLedgerTheme {
                    ProjectAboutScreen(
                        onBack = {},
                        onOpenSourceLicenses = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("project_repository_row")
            .performScrollTo()
            .performClick()

        assertEquals(ProjectAbout.REPOSITORY_URL, openedUrl)
        assertTrue(ProjectAbout.REPOSITORY_URL.startsWith("https://github.com/"))
        assertTrue(ProjectAbout.REPOSITORY_URL.endsWith("/Work-ledger"))
    }

    @Test
    fun buildIdentityShowsOnlyTheVersionWithoutBuildMetadata() {
        setContent()

        composeRule.onNodeWithTag("project_build_identity")
            .assertIsDisplayed()
            .assertTextEquals(BuildIdentity.versionLabel)
        composeRule.onNodeWithText("复制").assertDoesNotExist()
        composeRule.onNodeWithText(BuildIdentity.detail).assertDoesNotExist()
    }
}
