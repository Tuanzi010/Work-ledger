package com.workledger.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import com.workledger.app.data.ProfileBackup
import com.workledger.app.data.StoredLedgerData
import com.workledger.app.data.WorkLedgerBackup
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkProfile
import com.workledger.app.ui.BackupImportPreview
import com.workledger.app.ui.WorkLedgerViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupRestoreUndoIntegrationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun restoreCreatesSafetyPointAndUndoNeverOverwritesLaterEdits() {
        val application = composeRule.activity.application as WorkLedgerApplication
        val container = application.container
        val oldDate = LocalDate.of(2026, 11, 1)
        val restoredDate = LocalDate.of(2026, 11, 2)
        val laterDate = LocalDate.of(2026, 11, 3)

        runBlocking {
            container.backupRepository.replaceAll(
                StoredLedgerData(
                    records = emptyList(),
                    shiftTemplates = emptyList(),
                    profiles = listOf(WorkProfile()),
                ),
            )
            container.settingsRepository.restoreProfiles(
                profiles = mapOf(
                    DEFAULT_PROFILE_ID to UserSettings(onboardingComplete = true),
                ),
                activeId = DEFAULT_PROFILE_ID,
            )
            container.workDayRepository.save(day(oldDate, note = "恢复前"))
        }
        val viewModel = ViewModelProvider(
            composeRule.activity,
            WorkLedgerViewModel.Factory(container),
        )[WorkLedgerViewModel::class.java]
        val backup = backup(restoredDate)
        val preview = BackupImportPreview(
            sourceName = "restore-undo-test.json",
            backup = backup,
        )

        viewModel.restoreBackup(preview)

        waitForRecords { records ->
            records.any { it.date == restoredDate } && records.none { it.date == oldDate }
        }
        assertTrue(
            runBlocking { container.backupSafetyStore.list().isNotEmpty() },
        )
        waitForText("撤销")
        composeRule.onNodeWithText("撤销").performClick()
        waitForRecords { records ->
            records.any { it.date == oldDate } && records.none { it.date == restoredDate }
        }

        viewModel.restoreBackup(preview)
        waitForRecords { records ->
            records.any { it.date == restoredDate } && records.none { it.date == oldDate }
        }
        waitForText("撤销")
        runBlocking {
            container.workDayRepository.save(day(laterDate, note = "恢复后新编辑"))
        }
        viewModel.undoLastRestore()
        waitForText("恢复后已有新的记录或设置改动，已停止撤销")

        val records = runBlocking { container.workDayRepository.getAll() }
        assertTrue(records.any { it.date == restoredDate })
        assertTrue(records.any { it.date == laterDate })
        assertFalse(records.any { it.date == oldDate })
    }

    private fun waitForRecords(predicate: (List<WorkDay>) -> Boolean) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            runBlocking {
                predicate(
                    (composeRule.activity.application as WorkLedgerApplication)
                        .container
                        .workDayRepository
                        .getAll(),
                )
            }
        }
    }


    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            runCatching {
                composeRule.onNodeWithText(text).assertExists()
            }.isSuccess
        }
    }

    private fun backup(date: LocalDate): WorkLedgerBackup {
        val settings = UserSettings(
            onboardingComplete = true,
            hourlyRateCents = 3_000,
        )
        return WorkLedgerBackup(
            appVersion = "1.1.4",
            exportedAt = "2026-11-12T00:00:00Z",
            records = listOf(day(date, note = "恢复后")),
            shiftTemplates = emptyList(),
            settings = settings,
            profiles = listOf(ProfileBackup(WorkProfile(), settings)),
            activeProfileId = DEFAULT_PROFILE_ID,
        )
    }

    private fun day(date: LocalDate, note: String): WorkDay = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = 480,
        regularMinutes = 480,
        overtimeMinutes = 0,
        note = note,
    )
}