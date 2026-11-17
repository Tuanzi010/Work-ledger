package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.workledger.app.data.WorkDayCsv
import com.workledger.app.domain.CsvImportPlanner
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkDay
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CsvImportScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun captureCsvImportPlan() {
        val result = WorkDayCsv.decode(
            """
            date,status,shift,totalMinutes,overtimeMinutes,note
            2026-11-03,WORKING,DAY,480,0,new record
            2026-11-04,WORKING,NIGHT,600,60,updated record
            2026-11-05,WORKING,DAY,480,0,same record
            bad-date,WORKING,DAY,480,0,invalid record
            """.trimIndent(),
        )
        val existing = listOf(
            day(4, 480, ShiftType.DAY, "current record"),
            day(5, 480, ShiftType.DAY, "same record"),
        )
        val plan = CsvImportPlanner.build(result, existing)

        composeRule.setContent {
            WorkLedgerTheme {
                ImportCsvSheet(
                    preview = CsvImportPreview(
                        sourceName = "november-records.csv",
                        days = result.days,
                        skippedRows = result.skippedRows,
                        duplicateDates = result.duplicateDates,
                        rowCount = result.rowCount,
                        mapping = result.mapping,
                        rowIssues = result.rowIssues,
                        duplicateDateDetails = result.duplicateDateDetails,
                        plan = plan,
                    ),
                    onDismiss = {},
                    onConfirm = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("csv_import_summary").assertExists()
        composeRule.onNodeWithTag("csv_import_overwrite_2026-11-04").performClick()
        composeRule.waitForIdle()
        capture("ledger-v115-csv-import.png")
    }

    private fun capture(fileName: String) {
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

    private fun day(
        dayOfMonth: Int,
        minutes: Int,
        shift: ShiftType,
        note: String,
    ): WorkDay = WorkDay(
        date = LocalDate.of(2026, 11, dayOfMonth),
        status = DayStatus.WORKING,
        shift = shift,
        totalMinutes = minutes,
        regularMinutes = minutes,
        overtimeMinutes = 0,
        note = note,
    )
}
