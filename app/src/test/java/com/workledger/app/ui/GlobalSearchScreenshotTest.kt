package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.RecordTemplate
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlobalSearchScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun captureGlobalSearchResults() {
        val records = listOf(
            WorkDay(
                date = LocalDate.of(2026, 10, 31),
                status = DayStatus.WORKING,
                shift = ShiftType.DAY,
                totalMinutes = 540,
                regularMinutes = 480,
                overtimeMinutes = 60,
                note = "月末结账加班",
            ),
            WorkDay(
                date = LocalDate.of(2026, 10, 30),
                status = DayStatus.WORKING,
                shift = ShiftType.NIGHT,
                totalMinutes = 480,
                regularMinutes = 480,
                overtimeMinutes = 0,
                note = "夜班交接",
            ),
        )
        composeRule.setContent {
            WorkLedgerTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SystemBackground),
                ) {
                    GlobalSearchScreen(
                        records = records,
                        settings = UserSettings(
                            onboardingComplete = true,
                            recordTemplatesEnabled = true,
                            recordTemplates = listOf(
                                RecordTemplate(
                                    id = "late",
                                    name = "结账加班",
                                    note = "财务月结",
                                    totalMinutes = 60,
                                ),
                            ),
                        ),
                        shiftTemplates = listOf(
                            ShiftTemplate(
                                id = "night",
                                name = "夜班值班",
                                shortLabel = "夜",
                                colorKey = ShiftColorKey.INDIGO,
                                startMinuteOfDay = 22 * 60,
                                endMinuteOfDay = 7 * 60,
                                breakMinutes = 60,
                                timeRoundingMinutes = 5,
                            ),
                        ),
                        onBack = {},
                        onRecordClick = {},
                        onSettingClick = {},
                        onRecordTemplateClick = {},
                        onShiftTemplateClick = {},
                        onLicenseClick = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_field").performTextInput("加班")
        composeRule.waitForIdle()
        capture("ledger-global-search.png")
    }

    private fun capture(fileName: String) {
        val screenshotDir = File("build/screenshots").apply { mkdirs() }
        val decorView = composeRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            decorView.width,
            decorView.height,
            Bitmap.Config.ARGB_8888,
        )
        composeRule.runOnIdle {
            decorView.draw(Canvas(bitmap))
        }
        FileOutputStream(File(screenshotDir, fileName)).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
    }
}
