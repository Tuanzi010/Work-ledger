package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.workledger.app.data.ProfileArchive
import com.workledger.app.data.ProfileArchiveImportMode
import com.workledger.app.data.ProfileArchiveMergeReport
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkProfile
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.io.File
import java.io.FileOutputStream
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h1200dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileArchiveScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun captureProfileArchiveImportWithMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        val preview = preview()

        composeRule.setContent {
            WorkLedgerTheme {
                ProfileArchiveImportSheet(
                    preview = preview,
                    miuixEnabled = miuixEnabled,
                    onDismiss = {},
                    onConfirm = { _: ProfileArchiveImportMode -> },
                )
            }
        }
        composeRule.waitForIdle()
        capture("ledger-v117-profile-archive.png")

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        capture("ledger-v117-profile-archive-miuix.png")
    }

    private fun preview(): ProfileArchiveImportPreview {
        val settings = UserSettings(
            onboardingComplete = true,
            hourlyRateCents = 3_000,
        )
        return ProfileArchiveImportPreview(
            sourceName = "记一笔-夜班兼职-工作档案.json",
            archive = ProfileArchive(
                appVersion = "1.1.7",
                exportedAt = "2026-11-12T12:00:00Z",
                profile = WorkProfile(id = "source", name = "夜班兼职"),
                settings = settings,
                records = emptyList(),
                shiftTemplates = emptyList(),
            ),
            targetProfileId = "default",
            targetProfileName = "我的工作",
            mergePreview = ProfileArchiveMergeReport(
                overridesAdded = 2,
                overridesSkipped = 1,
                holidaysAdded = 1,
            ),
            sourceSizeBytes = 4_096,
        )
    }

    private fun capture(fileName: String) {
        composeRule.waitForIdle()
        val screenshotDir = File("build/screenshots").apply { mkdirs() }
        val dialog = requireNotNull(ShadowDialog.getLatestDialog())
        val decorView = requireNotNull(dialog.window).decorView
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
