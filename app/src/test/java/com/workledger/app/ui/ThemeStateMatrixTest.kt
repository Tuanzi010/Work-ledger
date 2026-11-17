package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.workledger.app.domain.ThemeMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemeStateMatrixTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun settingsPageRemainsStructuredAcrossAllEightThemeCombinations() {
        var current by mutableStateOf(MATRIX.first())
        composeRule.setContent {
            MatrixSettingsPage(current)
        }

        MATRIX.forEach { state ->
            composeRule.runOnIdle { current = state }
            composeRule.waitForIdle()

            val search = composeRule.onNodeWithTag("settings_search_field")
                .assertIsDisplayed()
                .fetchSemanticsNode()
            val hero = composeRule.onNodeWithTag("settings_hero")
                .assertIsDisplayed()
                .fetchSemanticsNode()
            assertTrue(
                "${state.fileName}: search and hero overlap",
                search.boundsInRoot.bottom <= hero.boundsInRoot.top + 1f,
            )
            composeRule.onNodeWithTag("settings_center_screen").assertIsDisplayed()
            capture(state.fileName)
        }
    }

    @androidx.compose.runtime.Composable
    private fun MatrixSettingsPage(state: ThemeMatrixCase) {
        val themeMode = if (state.dark) ThemeMode.DARK else ThemeMode.LIGHT
        WorkLedgerTheme(
            dynamicColorEnabled = state.monet,
            themeMode = themeMode,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SystemBackground),
            ) {
                SettingsCenterScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        themeMode = themeMode,
                        dynamicColorEnabled = state.monet,
                        miuixExperimentalEnabled = state.miuix,
                    ),
                    appLockEnabled = false,
                    refreshRateLabel = "自动选择设备最高刷新率",
                    onBack = {},
                    onOpenExperimental = {},
                    onReduceMotionChanged = {},
                    onOpenProfiles = {},
                    onOpenReminders = {},
                    onOpenSecurity = {},
                    onOpenDataHealth = {},
                    onExportBackup = {},
                    onExportSettingsBackup = {},
                    onExportEncryptedBackup = {},
                    onImportBackup = {},
                    onExportCsv = {},
                    onImportCsv = {},
                    onOpenAbout = {},
                    onOpenProjectAbout = {},
                )
            }
        }
    }

    private fun capture(fileName: String) {
        composeRule.waitForIdle()
        val directory = File("build/screenshots").apply { mkdirs() }
        val decorView = composeRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            decorView.width,
            decorView.height,
            Bitmap.Config.ARGB_8888,
        )
        composeRule.runOnIdle { decorView.draw(Canvas(bitmap)) }
        FileOutputStream(File(directory, fileName)).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
    }

    private data class ThemeMatrixCase(
        val dark: Boolean,
        val monet: Boolean,
        val miuix: Boolean,
    ) {
        val fileName: String
            get() = buildString {
                append("theme-matrix-")
                append(if (dark) "dark" else "light")
                append(if (monet) "-monet-on" else "-monet-off")
                append(if (miuix) "-miuix-on.png" else "-miuix-off.png")
            }
    }

    private companion object {
        val MATRIX = buildList {
            listOf(false, true).forEach { dark ->
                listOf(false, true).forEach { monet ->
                    listOf(false, true).forEach { miuix ->
                        add(ThemeMatrixCase(dark, monet, miuix))
                    }
                }
            }
        }
    }
}
