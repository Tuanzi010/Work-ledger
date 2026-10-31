package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.workledger.app.data.WorkDayCsv
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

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
                    onConfirm = {},
                )
            }
        }

        composeRule.onNodeWithTag("csv_mapping_summary")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("2026-10-01")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("第 4 行")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("import_csv_confirm")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
