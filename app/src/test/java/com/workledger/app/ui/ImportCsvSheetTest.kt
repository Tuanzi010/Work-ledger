package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.workledger.app.data.WorkDayCsv
import com.workledger.app.domain.CsvImportPlanner
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkDay
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ImportCsvSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun previewShowsMappingDuplicateAndSkippedRowReports() {
        val result = WorkDayCsv.decode(
            """
            note,totalMinutes,date,shift,status
            first,480,2026-10-01,DAY,WORKING
            last,500,2026-10-01,DAY,WORKING
            bad-date,480,not-a-date,DAY,WORKING
            """.trimIndent(),
        )
        composeRule.setContent {
            WorkLedgerTheme {
                ImportCsvSheet(
                    preview = CsvImportPreview(
                        sourceName = "records.csv",
                        days = result.days,
                        skippedRows = result.skippedRows,
                        duplicateDates = result.duplicateDates,
                        rowCount = result.rowCount,
                        mapping = result.mapping,
                        rowIssues = result.rowIssues,
                        duplicateDateDetails = result.duplicateDateDetails,
                    ),
                    onDismiss = {},
                    onConfirm = { _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("csv_mapping_summary")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("csv_import_row_2026-10-01")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("第 4 行")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("import_csv_confirm")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun existingDateIsSkippedByDefaultAndOverwriteRequiresConfirmation() {
        val incoming = WorkDayCsv.decode(
            """
            date,status,shift,totalMinutes,overtimeMinutes,note
            2026-11-01,WORKING,DAY,480,0,new
            2026-11-02,WORKING,NIGHT,600,60,changed
            """.trimIndent(),
        )
        val existing = WorkDay(
            date = LocalDate.of(2026, 11, 2),
            status = DayStatus.WORKING,
            shift = ShiftType.DAY,
            totalMinutes = 480,
            regularMinutes = 480,
            overtimeMinutes = 0,
            note = "current",
        )
        val plan = CsvImportPlanner.build(incoming, listOf(existing))
        var confirmed: Set<LocalDate>? = null

        composeRule.setContent {
            WorkLedgerTheme {
                ImportCsvSheet(
                    preview = CsvImportPreview(
                        sourceName = "merge.csv",
                        days = incoming.days,
                        skippedRows = incoming.skippedRows,
                        duplicateDates = incoming.duplicateDates,
                        rowCount = incoming.rowCount,
                        mapping = incoming.mapping,
                        rowIssues = incoming.rowIssues,
                        duplicateDateDetails = incoming.duplicateDateDetails,
                        plan = plan,
                    ),
                    onDismiss = {},
                    onConfirm = { confirmed = it },
                )
            }
        }

        composeRule.onNodeWithTag("csv_count_add").assertTextContains("1")
        composeRule.onNodeWithTag("csv_count_overwrite").assertTextContains("0")
        composeRule.onNodeWithTag("csv_count_skip").assertTextContains("1")

        composeRule.onNodeWithTag("csv_import_overwrite_2026-11-02")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("csv_count_overwrite").assertTextContains("1")

        composeRule.onNodeWithTag("import_csv_confirm")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("ledger_alert_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("ledger_alert_confirm").performClick()

        assertEquals(setOf(LocalDate.of(2026, 11, 2)), confirmed)
    }
}
