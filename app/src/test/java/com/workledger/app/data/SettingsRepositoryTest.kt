package com.workledger.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import com.workledger.app.domain.GoalPeriodMode
import com.workledger.app.domain.CustomIncomeCadence
import com.workledger.app.domain.CustomIncomeRule
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.HolidayPaySettings
import com.workledger.app.domain.LiquidGlassIntensity
import com.workledger.app.domain.OvertimeMode
import com.workledger.app.domain.PayrollSettlement
import com.workledger.app.domain.PayrollSettlementLine
import com.workledger.app.domain.PayrollSettlementLineCategory
import com.workledger.app.domain.RecordTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.SurfaceOpacity
import com.workledger.app.domain.ThemeMode
import com.workledger.app.domain.TimeEntryMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkLedgerMath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsRepositoryTest {
    @Test
    fun customMultiplierAndIncomeRulesPersistWithExistingSettingsFlow() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-custom-income-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveSetup(
                standardMinutes = 480,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.DAY,
            )
            val rule = CustomIncomeRule(
                id = "night",
                name = "夜班补贴",
                type = com.workledger.app.domain.IncomeAdjustmentType.ALLOWANCE,
                amountCents = 2_500,
                cadence = CustomIncomeCadence.WORKDAY,
            )

            repository.saveIncomeSettings(
                mode = IncomeMode.HOURLY,
                hourlyRateCents = 3_000,
                monthlySalaryCents = 0,
                workdayOvertimeMultiplierBp = 130,
                offdayOvertimeMultiplierBp = 175,
                fixedAllowanceCents = 0,
                attendanceBonusCents = 0,
                mealAllowanceCents = 0,
                transportAllowanceCents = 0,
                deductionCents = 0,
                monthlyIncomeTargetCents = 0,
                monthlyTargetMinutes = 0,
                payCycleStartDay = 1,
                payCycleEndDay = 31,
                customIncomeRules = listOf(rule),
                workdayOvertimeHourlyRateCents = 2_500,
                offdayOvertimeHourlyRateCents = 3_500,
            )

            val saved = repository.settings.first()
            assertEquals(130, saved.workdayOvertimeMultiplierBp)
            assertEquals(175, saved.offdayOvertimeMultiplierBp)
            assertEquals(2_500, saved.workdayOvertimeHourlyRateCents)
            assertEquals(3_500, saved.offdayOvertimeHourlyRateCents)
            assertEquals(listOf(rule), saved.customIncomeRules)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun holidayPaySelectionPersistsAndSurvivesIncomeSettingsSave() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-holiday-pay-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        val holidayPay = HolidayPaySettings(
            enabled = true,
            multiplierBp = 325,
            dates = setOf(
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 2),
            ),
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveIncomeSettings(
                mode = IncomeMode.HOURLY,
                hourlyRateCents = 3_000,
                monthlySalaryCents = 0,
                workdayOvertimeMultiplierBp = 150,
                offdayOvertimeMultiplierBp = 200,
                fixedAllowanceCents = 0,
                attendanceBonusCents = 0,
                mealAllowanceCents = 0,
                transportAllowanceCents = 0,
                deductionCents = 0,
                monthlyIncomeTargetCents = 0,
                monthlyTargetMinutes = 0,
                payCycleStartDay = 1,
                payCycleEndDay = 31,
                holidayPay = holidayPay,
            )

            val saved = repository.settings.first()

            assertEquals(holidayPay, saved.holidayPay)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun profiles_keepIncomeCycleAndTargetsIndependent() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-profile-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveSetup(
                standardMinutes = 480,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.DAY,
            )
            repository.saveIncomeSettings(
                mode = IncomeMode.HOURLY,
                hourlyRateCents = 3000,
                monthlySalaryCents = 0,
                workdayOvertimeMultiplierBp = 150,
                offdayOvertimeMultiplierBp = 200,
                fixedAllowanceCents = 0,
                attendanceBonusCents = 0,
                mealAllowanceCents = 0,
                transportAllowanceCents = 0,
                deductionCents = 0,
                monthlyIncomeTargetCents = 500_000,
                monthlyTargetMinutes = 160 * 60,
                payCycleStartDay = 1,
                payCycleEndDay = 31,
            )
            val default = repository.settings.first()

            repository.createProfileSettings("work-night", default)
            repository.switchProfile("work-night")
            repository.saveIncomeSettings(
                mode = IncomeMode.MONTHLY,
                hourlyRateCents = 5000,
                monthlySalaryCents = 900_000,
                workdayOvertimeMultiplierBp = 180,
                offdayOvertimeMultiplierBp = 250,
                fixedAllowanceCents = 10_000,
                attendanceBonusCents = 20_000,
                mealAllowanceCents = 2_000,
                transportAllowanceCents = 1_000,
                deductionCents = 3_000,
                monthlyIncomeTargetCents = 1_000_000,
                monthlyTargetMinutes = 180 * 60,
                payCycleStartDay = 26,
                payCycleEndDay = 25,
            )
            val night = repository.settings.first()
            assertEquals(IncomeMode.MONTHLY, night.incomeMode)
            assertEquals(900_000, night.monthlySalaryCents)
            assertEquals(26, night.payCycleStartDay)
            assertEquals(25, night.payCycleEndDay)

            repository.switchProfile(DEFAULT_PROFILE_ID)
            val restoredDefault = repository.settings.first()
            assertEquals(IncomeMode.HOURLY, restoredDefault.incomeMode)
            assertEquals(3000, restoredDefault.hourlyRateCents)
            assertEquals(500_000, restoredDefault.monthlyIncomeTargetCents)
            assertEquals(1, restoredDefault.payCycleStartDay)

            repository.switchProfile("work-night")
            assertEquals(night, repository.settings.first())
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun legacyPreferences_keepV09BehaviourAndNewConfigStaysIndependent() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            store.edit { preferences ->
                preferences[booleanPreferencesKey("onboarding_complete")] = true
                preferences[intPreferencesKey("standard_minutes")] = 480
                preferences[stringPreferencesKey("workdays")] = "1,2,3,4,5"
                preferences[stringPreferencesKey("default_shift")] = "DAY"
                preferences[intPreferencesKey("hourly_rate_cents")] = 3000
                preferences[intPreferencesKey("workday_overtime_multiplier_bp")] = 150
                preferences[intPreferencesKey("offday_overtime_multiplier_bp")] = 200
                preferences[stringPreferencesKey("default_time_entry_mode")] = "DURATION"
                preferences[intPreferencesKey("time_rounding_minutes")] = 5
            }

            val repository = SettingsRepository(store)
            val legacy = repository.settings.first()
            assertEquals(IncomeMode.HOURLY, legacy.incomeMode)
            assertEquals(3000, legacy.hourlyRateCents)
            assertEquals(0, legacy.monthlySalaryCents)
            assertEquals(1, legacy.payCycleStartDay)
            assertEquals(31, legacy.payCycleEndDay)
            assertEquals(0, legacy.fixedAllowanceCents)
            assertEquals(0, legacy.attendanceBonusCents)
            assertEquals(0, legacy.mealAllowanceCents)
            assertEquals(0, legacy.transportAllowanceCents)
            assertEquals(0, legacy.deductionCents)
            assertEquals(0, legacy.monthlyIncomeTargetCents)
            assertEquals(0, legacy.monthlyTargetMinutes)
            assertEquals(GoalPeriodMode.NATURAL_MONTH, legacy.goalPeriodMode)
            assertEquals(DayEditorPresentation.HALF, legacy.dayEditorPresentation)

            repository.saveIncomeSettings(
                mode = IncomeMode.MONTHLY,
                hourlyRateCents = 3200,
                monthlySalaryCents = 800_000,
                workdayOvertimeMultiplierBp = 150,
                offdayOvertimeMultiplierBp = 200,
                fixedAllowanceCents = 30_000,
                attendanceBonusCents = 20_000,
                mealAllowanceCents = 1_500,
                transportAllowanceCents = 1_000,
                deductionCents = 5_000,
                monthlyIncomeTargetCents = 900_000,
                monthlyTargetMinutes = 160 * 60,
                payCycleStartDay = 26,
                payCycleEndDay = 25,
            )

            val monthly = repository.settings.first()
            assertEquals(IncomeMode.MONTHLY, monthly.incomeMode)
            assertEquals(3200, monthly.hourlyRateCents)
            assertEquals(800_000, monthly.monthlySalaryCents)
            assertEquals(26, monthly.payCycleStartDay)
            assertEquals(25, monthly.payCycleEndDay)
            assertEquals(900_000, monthly.monthlyIncomeTargetCents)
            assertEquals(9600, monthly.monthlyTargetMinutes)

            repository.saveIncomeSettings(
                mode = IncomeMode.HOURLY,
                hourlyRateCents = 3500,
                monthlySalaryCents = monthly.monthlySalaryCents,
                workdayOvertimeMultiplierBp = 150,
                offdayOvertimeMultiplierBp = 200,
                fixedAllowanceCents = monthly.fixedAllowanceCents,
                attendanceBonusCents = monthly.attendanceBonusCents,
                mealAllowanceCents = monthly.mealAllowanceCents,
                transportAllowanceCents = monthly.transportAllowanceCents,
                deductionCents = monthly.deductionCents,
                monthlyIncomeTargetCents = monthly.monthlyIncomeTargetCents,
                monthlyTargetMinutes = monthly.monthlyTargetMinutes,
                payCycleStartDay = monthly.payCycleStartDay,
                payCycleEndDay = monthly.payCycleEndDay,
            )
            val switchedBack = repository.settings.first()
            assertEquals(IncomeMode.HOURLY, switchedBack.incomeMode)
            assertEquals(3500, switchedBack.hourlyRateCents)
            assertEquals(800_000, switchedBack.monthlySalaryCents)
            assertEquals(26, switchedBack.payCycleStartDay)

            repository.saveWorkSettings(
                standardMinutes = 510,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.NIGHT,
                defaultTimeEntryMode = TimeEntryMode.CLOCK,
                timeRoundingMinutes = 15,
                dayEditorPresentation = DayEditorPresentation.FULL,
            )
            val workUpdated = repository.settings.first()
            assertEquals(510, workUpdated.standardMinutes)
            assertEquals(ShiftType.NIGHT, workUpdated.defaultShift)
            assertEquals(TimeEntryMode.CLOCK, workUpdated.defaultTimeEntryMode)
            assertEquals(15, workUpdated.timeRoundingMinutes)
            assertEquals(DayEditorPresentation.FULL, workUpdated.dayEditorPresentation)
            assertEquals(3500, workUpdated.hourlyRateCents)
            assertTrue(workUpdated.hasIncomeConfigured)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun goalPeriodModePersistsAcrossRepositoryRecreation() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-goal-period-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveIncomeSettings(
                mode = IncomeMode.HOURLY,
                hourlyRateCents = 3_000,
                monthlySalaryCents = 0,
                workdayOvertimeMultiplierBp = 150,
                offdayOvertimeMultiplierBp = 200,
                fixedAllowanceCents = 0,
                attendanceBonusCents = 0,
                mealAllowanceCents = 0,
                transportAllowanceCents = 0,
                deductionCents = 0,
                monthlyIncomeTargetCents = 0,
                monthlyTargetMinutes = 0,
                payCycleStartDay = 26,
                payCycleEndDay = 25,
                goalPeriodMode = GoalPeriodMode.PAY_CYCLE,
            )

            assertEquals(
                GoalPeriodMode.PAY_CYCLE,
                repository.settings.first().goalPeriodMode,
            )
            assertEquals(
                GoalPeriodMode.PAY_CYCLE,
                SettingsRepository(store).settings.first().goalPeriodMode,
            )
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun restoreAll_writesSettingsRotationAndClearsRotationTogether() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-restore-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            val restored = UserSettings(
                onboardingComplete = true,
                standardMinutes = 510,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.SATURDAY),
                defaultShift = ShiftType.NIGHT,
                incomeMode = IncomeMode.MONTHLY,
                hourlyRateCents = 4200,
                monthlySalaryCents = 900_000,
                fixedAllowanceCents = 30_000,
                attendanceBonusCents = 20_000,
                mealAllowanceCents = 1_500,
                transportAllowanceCents = 800,
                deductionCents = 5_000,
                monthlyIncomeTargetCents = 1_000_000,
                monthlyTargetMinutes = 150 * 60,
                payCycleStartDay = 26,
                payCycleEndDay = 25,
                defaultTimeEntryMode = TimeEntryMode.CLOCK,
                timeRoundingMinutes = 15,
                dayEditorPresentation = DayEditorPresentation.FULL,
                rotationSequence = listOf("SHIFT:builtin-day", "REST"),
                rotationAnchorDate = LocalDate.of(2026, 10, 29),
            )

            repository.restoreAll(restored)
            assertEquals(restored, repository.settings.first())

            repository.restoreAll(
                restored.copy(
                    rotationSequence = emptyList(),
                    rotationAnchorDate = null,
                ),
            )
            val cleared = repository.settings.first()
            assertTrue(cleared.rotationSequence.isEmpty())
            assertEquals(null, cleared.rotationAnchorDate)
            assertEquals(restored.monthlySalaryCents, cleared.monthlySalaryCents)
            assertEquals(restored.hourlyRateCents, cleared.hourlyRateCents)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun saveDayEditorPresentation_changesOnlyThePersistentPanelDefault() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-panel-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            val configured = UserSettings(
                onboardingComplete = true,
                standardMinutes = 510,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.NIGHT,
                incomeMode = IncomeMode.MONTHLY,
                hourlyRateCents = 4200,
                monthlySalaryCents = 900_000,
                defaultTimeEntryMode = TimeEntryMode.CLOCK,
                timeRoundingMinutes = 15,
                dayEditorPresentation = DayEditorPresentation.FULL,
                rotationSequence = listOf("SHIFT:builtin-day", "REST"),
                rotationAnchorDate = LocalDate.of(2026, 10, 29),
            )
            repository.restoreAll(configured)

            repository.saveDayEditorPresentation(DayEditorPresentation.HALF)
            assertEquals(
                configured.copy(dayEditorPresentation = DayEditorPresentation.HALF),
                repository.settings.first(),
            )

            repository.saveDayEditorPresentation(DayEditorPresentation.FULL)
            assertEquals(configured, repository.settings.first())
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun saveSetup_persistsThePanelChosenDuringOnboarding() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-setup-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveSetup(
                standardMinutes = 480,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.DAY,
                dayEditorPresentation = DayEditorPresentation.FULL,
            )

            val saved = repository.settings.first()
            assertEquals(true, saved.onboardingComplete)
            assertEquals(DayEditorPresentation.FULL, saved.dayEditorPresentation)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun saveSetup_persistsIncomeChosenDuringOnboarding() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-setup-income-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveSetup(
                standardMinutes = 480,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.DAY,
                incomeMode = IncomeMode.MONTHLY,
                hourlyRateCents = 3_000,
                monthlySalaryCents = 800_000,
            )

            val saved = repository.settings.first()
            assertEquals(IncomeMode.MONTHLY, saved.incomeMode)
            assertEquals(3_000, saved.hourlyRateCents)
            assertEquals(800_000, saved.monthlySalaryCents)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun reminderSettings_defaultOffAndSurviveOtherSettingsWrites() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-reminders-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveSetup(
                standardMinutes = 480,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.DAY,
            )
            val initial = repository.settings.first()
            assertEquals(false, initial.endOfDayReminderEnabled)
            assertEquals(18 * 60, initial.endOfDayReminderMinuteOfDay)
            assertEquals(true, initial.reminderWorkdaysOnly)
            assertEquals(false, initial.monthEndReminderEnabled)
            assertEquals(false, initial.backupReminderEnabled)
            assertEquals(30, initial.backupReminderIntervalDays)

            repository.saveReminderSettings(
                endOfDayEnabled = true,
                endOfDayMinuteOfDay = 17 * 60 + 30,
                workdaysOnly = false,
                monthEndEnabled = true,
                backupEnabled = true,
                backupIntervalDays = 14,
                backupAnchorEpochDay = LocalDate.of(2026, 10, 30).toEpochDay(),
            )
            val saved = repository.settings.first()
            assertEquals(true, saved.endOfDayReminderEnabled)
            assertEquals(17 * 60 + 30, saved.endOfDayReminderMinuteOfDay)
            assertEquals(false, saved.reminderWorkdaysOnly)
            assertEquals(true, saved.monthEndReminderEnabled)
            assertEquals(true, saved.backupReminderEnabled)
            assertEquals(14, saved.backupReminderIntervalDays)
            assertEquals(
                LocalDate.of(2026, 10, 30).toEpochDay(),
                saved.backupReminderAnchorEpochDay,
            )

            repository.saveWorkSettings(
                standardMinutes = 510,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.SATURDAY),
                defaultShift = ShiftType.NIGHT,
                defaultTimeEntryMode = TimeEntryMode.CLOCK,
                timeRoundingMinutes = 15,
            )
            val afterWorkSettings = repository.settings.first()
            assertEquals(true, afterWorkSettings.endOfDayReminderEnabled)
            assertEquals(17 * 60 + 30, afterWorkSettings.endOfDayReminderMinuteOfDay)
            assertEquals(false, afterWorkSettings.reminderWorkdaysOnly)
            assertEquals(true, afterWorkSettings.monthEndReminderEnabled)
            assertEquals(true, afterWorkSettings.backupReminderEnabled)
            assertEquals(14, afterWorkSettings.backupReminderIntervalDays)
            assertEquals(
                saved.backupReminderAnchorEpochDay,
                afterWorkSettings.backupReminderAnchorEpochDay,
            )
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun reduceMotion_defaultsOffAndSurvivesUnrelatedSettingsWrites() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-motion-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveSetup(
                standardMinutes = 480,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.DAY,
            )
            assertEquals(false, repository.settings.first().reduceMotion)

            repository.saveReduceMotion(true)
            assertEquals(true, repository.settings.first().reduceMotion)

            repository.saveWorkSettings(
                standardMinutes = 510,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.SATURDAY),
                defaultShift = ShiftType.NIGHT,
                defaultTimeEntryMode = TimeEntryMode.CLOCK,
                timeRoundingMinutes = 15,
            )
            repository.saveIncomeSettings(
                mode = IncomeMode.MONTHLY,
                hourlyRateCents = 3000,
                monthlySalaryCents = 800_000,
                workdayOvertimeMultiplierBp = 150,
                offdayOvertimeMultiplierBp = 200,
                fixedAllowanceCents = 0,
                attendanceBonusCents = 0,
                mealAllowanceCents = 0,
                transportAllowanceCents = 0,
                deductionCents = 0,
                monthlyIncomeTargetCents = 0,
                monthlyTargetMinutes = 0,
                payCycleStartDay = 26,
                payCycleEndDay = 25,
            )
            assertEquals(true, repository.settings.first().reduceMotion)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun liquidGlass_defaultsOffAndSurvivesUnrelatedSettingsWrites() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-glass-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveSetup(
                standardMinutes = 480,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.DAY,
            )
            assertEquals(false, repository.settings.first().liquidGlassEnabled)

            repository.saveLiquidGlassEnabled(true)
            assertEquals(true, repository.settings.first().liquidGlassEnabled)

            repository.saveReduceMotion(true)
            repository.saveIncomeSettings(
                mode = IncomeMode.MONTHLY,
                hourlyRateCents = 3000,
                monthlySalaryCents = 800_000,
                workdayOvertimeMultiplierBp = 150,
                offdayOvertimeMultiplierBp = 200,
                fixedAllowanceCents = 0,
                attendanceBonusCents = 0,
                mealAllowanceCents = 0,
                transportAllowanceCents = 0,
                deductionCents = 0,
                monthlyIncomeTargetCents = 0,
                monthlyTargetMinutes = 0,
                payCycleStartDay = 26,
                payCycleEndDay = 25,
            )
            assertEquals(true, repository.settings.first().liquidGlassEnabled)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun legacyGlassOpacityKeysMigrateToBarBackgroundOpacity() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-legacy-glass-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            store.edit { preferences ->
                preferences[
                    intPreferencesKey("liquid_glass_top_opacity_percent")
                ] = 57
                preferences[
                    intPreferencesKey("liquid_glass_bottom_opacity_percent")
                ] = 76
            }
            val repository = SettingsRepository(store)

            val migrated = repository.settings.first()

            assertEquals(57, migrated.topBarBackgroundOpacityPercent)
            assertEquals(76, migrated.bottomBarBackgroundOpacityPercent)
            assertEquals(
                LiquidGlassIntensity.DEFAULT_PERCENT,
                migrated.liquidGlassIntensityPercent,
            )
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun shellBackgroundAndGlassIntensity_areIndependentAndBounded() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-experimental-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveSetup(
                standardMinutes = 480,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.DAY,
            )
            val initial = repository.settings.first()
            assertEquals(
                SurfaceOpacity.DEFAULT_TOP_PERCENT,
                initial.topBarBackgroundOpacityPercent,
            )
            assertEquals(
                SurfaceOpacity.DEFAULT_BOTTOM_PERCENT,
                initial.bottomBarBackgroundOpacityPercent,
            )
            assertEquals(
                SurfaceOpacity.DEFAULT_SHEET_PERCENT,
                initial.sheetBackgroundOpacityPercent,
            )
            assertEquals(
                LiquidGlassIntensity.DEFAULT_PERCENT,
                initial.liquidGlassIntensityPercent,
            )
            assertEquals(false, initial.miuixExperimentalEnabled)

            repository.saveTopBarBackgroundOpacity(57)
            repository.saveBottomBarBackgroundOpacity(76)
            repository.saveSheetBackgroundOpacity(63)
            repository.saveLiquidGlassIntensity(41)
            repository.saveMiuixExperimentalEnabled(true)
            repository.saveIncomeSettings(
                mode = IncomeMode.MONTHLY,
                hourlyRateCents = 3500,
                monthlySalaryCents = 800_000,
                workdayOvertimeMultiplierBp = 150,
                offdayOvertimeMultiplierBp = 200,
                fixedAllowanceCents = 0,
                attendanceBonusCents = 0,
                mealAllowanceCents = 0,
                transportAllowanceCents = 0,
                deductionCents = 0,
                monthlyIncomeTargetCents = 0,
                monthlyTargetMinutes = 0,
                payCycleStartDay = 26,
                payCycleEndDay = 25,
            )
            repository.saveWorkSettings(
                standardMinutes = 510,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.NIGHT,
                defaultTimeEntryMode = TimeEntryMode.CLOCK,
                timeRoundingMinutes = 15,
            )

            val saved = repository.settings.first()
            assertEquals(57, saved.topBarBackgroundOpacityPercent)
            assertEquals(76, saved.bottomBarBackgroundOpacityPercent)
            assertEquals(63, saved.sheetBackgroundOpacityPercent)
            assertEquals(41, saved.liquidGlassIntensityPercent)
            assertEquals(true, saved.miuixExperimentalEnabled)
            assertEquals(800_000, saved.monthlySalaryCents)
            assertEquals(IncomeMode.MONTHLY, saved.incomeMode)

            repository.saveTopBarBackgroundOpacity(0)
            repository.saveBottomBarBackgroundOpacity(999)
            repository.saveSheetBackgroundOpacity(-5)
            repository.saveLiquidGlassIntensity(-4)
            val normalized = repository.settings.first()
            assertEquals(
                SurfaceOpacity.MIN_PERCENT,
                normalized.topBarBackgroundOpacityPercent,
            )
            assertEquals(
                SurfaceOpacity.MAX_PERCENT,
                normalized.bottomBarBackgroundOpacityPercent,
            )
            assertEquals(
                SurfaceOpacity.MIN_PERCENT,
                normalized.sheetBackgroundOpacityPercent,
            )
            assertEquals(
                LiquidGlassIntensity.MIN_PERCENT,
                normalized.liquidGlassIntensityPercent,
            )
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun appearanceAndExperimentsAreSharedAcrossProfiles() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-global-appearance-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveSetup(
                standardMinutes = 480,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.DAY,
            )
            repository.createProfileSettings(
                profileId = "work-night",
                source = repository.settings.first(),
            )
            repository.switchProfile("work-night")

            repository.saveReduceMotion(true)
            repository.saveLiquidGlassEnabled(true)
            repository.saveTopBarBackgroundOpacity(57)
            repository.saveBottomBarBackgroundOpacity(76)
            repository.saveLiquidGlassIntensity(41)
            repository.saveMiuixExperimentalEnabled(true)

            val night = repository.settings.first()
            assertEquals(true, night.reduceMotion)
            assertEquals(true, night.liquidGlassEnabled)
            assertEquals(57, night.topBarBackgroundOpacityPercent)
            assertEquals(76, night.bottomBarBackgroundOpacityPercent)
            assertEquals(41, night.liquidGlassIntensityPercent)
            assertEquals(true, night.miuixExperimentalEnabled)

            repository.switchProfile(DEFAULT_PROFILE_ID)
            val default = repository.settings.first()
            assertEquals(true, default.reduceMotion)
            assertEquals(true, default.liquidGlassEnabled)
            assertEquals(57, default.topBarBackgroundOpacityPercent)
            assertEquals(76, default.bottomBarBackgroundOpacityPercent)
            assertEquals(41, default.liquidGlassIntensityPercent)
            assertEquals(true, default.miuixExperimentalEnabled)

            repository.saveTopBarBackgroundOpacity(61)
            repository.switchProfile("work-night")
            assertEquals(
                61,
                repository.settings.first().topBarBackgroundOpacityPercent,
            )
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun quickEntryFeatureSwitches_defaultOffAndPersistAcrossProfiles() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-quick-entry-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveSetup(
                standardMinutes = 480,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.DAY,
            )
            val initial = repository.settings.first()
            assertEquals(false, initial.recordTemplatesEnabled)
            assertEquals(false, initial.shiftTemplateApplyEnabled)

            repository.createProfileSettings(
                profileId = "work-night",
                source = initial,
            )
            repository.switchProfile("work-night")
            repository.saveRecordTemplatesEnabled(true)
            repository.saveShiftTemplateApplyEnabled(true)

            val night = repository.settings.first()
            assertEquals(true, night.recordTemplatesEnabled)
            assertEquals(true, night.shiftTemplateApplyEnabled)

            repository.switchProfile(DEFAULT_PROFILE_ID)
            val default = repository.settings.first()
            assertEquals(true, default.recordTemplatesEnabled)
            assertEquals(true, default.shiftTemplateApplyEnabled)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun payrollTemplatesAndAutoBackupPersistIndependently() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-planning-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveSetup(
                standardMinutes = 480,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.DAY,
            )
            val settlement = PayrollSettlement(
                cycleStart = LocalDate.of(2026, 10, 1),
                cycleEnd = LocalDate.of(2026, 10, 31),
                expectedPayCents = 500_000,
                lines = listOf(
                    PayrollSettlementLine(
                        label = "基本工资",
                        amountCents = 500_000,
                        category = PayrollSettlementLineCategory.REGULAR,
                    ),
                ),
            )
            val template = RecordTemplate(
                id = "record-night",
                name = "夜班",
                shift = ShiftType.NIGHT,
                totalMinutes = 480,
                overtimeMinutes = 60,
                note = "自动",
            )

            repository.savePayrollSettlements(listOf(settlement))
            repository.saveRecordTemplates(listOf(template))
            repository.saveAutoBackupSettings(
                enabled = true,
                directoryUri = "content://tree/backups",
                intervalDays = 3,
                retentionCount = 14,
            )
            repository.recordAutoBackupResult(
                success = true,
                message = "ok",
                epochMillis = 9_999L,
            )
            repository.saveWorkSettings(
                standardMinutes = 510,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.SATURDAY),
                defaultShift = ShiftType.NIGHT,
                defaultTimeEntryMode = TimeEntryMode.CLOCK,
                timeRoundingMinutes = 15,
            )

            val saved = repository.settings.first()
            assertEquals(listOf(settlement), saved.payrollSettlements)
            assertEquals(listOf(template), saved.recordTemplates)
            assertTrue(saved.autoBackupEnabled)
            assertEquals("content://tree/backups", saved.autoBackupDirectoryUri)
            assertEquals(3, saved.autoBackupIntervalDays)
            assertEquals(14, saved.autoBackupRetentionCount)
            assertEquals(9_999L, saved.autoBackupLastSuccessEpochMillis)
            assertEquals("", saved.autoBackupLastError)
            assertEquals(510, saved.standardMinutes)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun themeModePersistsAcrossProfilesAndSurvivesRecreate() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-theme-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            SettingsRepository(store).apply {
                saveSetup(
                    standardMinutes = 480,
                    workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                    defaultShift = ShiftType.DAY,
                )
                saveThemeMode(ThemeMode.DARK)
            }

            val recreated = SettingsRepository(store)
            assertEquals(ThemeMode.DARK, recreated.settings.first().themeMode)

            val first = recreated.settings.first()
            recreated.createProfileSettings("theme-profile", first)
            recreated.switchProfile("theme-profile")
            assertEquals(ThemeMode.DARK, recreated.settings.first().themeMode)

            recreated.saveThemeMode(ThemeMode.LIGHT)
            recreated.switchProfile(DEFAULT_PROFILE_ID)
            assertEquals(ThemeMode.LIGHT, recreated.settings.first().themeMode)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun weeklyPaySettingsPersistAlongsideHourlyAndMonthlyAndSurviveRecreate() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-weekly-pay-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            SettingsRepository(store).saveSetup(
                standardMinutes = 480,
                workdays = setOf(
                    DayOfWeek.MONDAY,
                    DayOfWeek.TUESDAY,
                    DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY,
                    DayOfWeek.FRIDAY,
                ),
                defaultShift = ShiftType.DAY,
                incomeMode = IncomeMode.WEEKLY,
                hourlyRateCents = 3_000,
                monthlySalaryCents = 500_000,
                weeklySalaryCents = 200_000,
                weekStartsOn = DayOfWeek.SUNDAY,
            )

            val recreated = SettingsRepository(store)
            val saved = recreated.settings.first()
            assertEquals(IncomeMode.WEEKLY, saved.incomeMode)
            assertEquals(3_000, saved.hourlyRateCents)
            assertEquals(500_000, saved.monthlySalaryCents)
            assertEquals(200_000, saved.weeklySalaryCents)
            assertEquals(DayOfWeek.SUNDAY, saved.weekStartsOn)

            recreated.saveIncomeSettings(
                mode = IncomeMode.HOURLY,
                hourlyRateCents = 3_500,
                monthlySalaryCents = 600_000,
                weeklySalaryCents = 210_000,
                weekStartsOn = DayOfWeek.SATURDAY,
                workdayOvertimeMultiplierBp = 150,
                offdayOvertimeMultiplierBp = 200,
                fixedAllowanceCents = 0,
                attendanceBonusCents = 0,
                mealAllowanceCents = 0,
                transportAllowanceCents = 0,
                deductionCents = 0,
                monthlyIncomeTargetCents = 0,
                monthlyTargetMinutes = 0,
                payCycleStartDay = 1,
                payCycleEndDay = 31,
            )

            val switched = recreated.settings.first()
            assertEquals(IncomeMode.HOURLY, switched.incomeMode)
            assertEquals(3_500, switched.hourlyRateCents)
            assertEquals(600_000, switched.monthlySalaryCents)
            assertEquals(210_000, switched.weeklySalaryCents)
            assertEquals(DayOfWeek.SATURDAY, switched.weekStartsOn)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun weeklyPaySettingsDefaultToOffAndMondayWhenKeysAreMissing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-weekly-default-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val settings = SettingsRepository(store).settings.first()

            assertEquals(0, settings.weeklySalaryCents)
            assertEquals(DayOfWeek.MONDAY, settings.weekStartsOn)
            assertEquals(IncomeMode.HOURLY, settings.incomeMode)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun dailyPaySettingsPersistAlongsideOtherModesAndSurviveRecreate() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-daily-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            SettingsRepository(store).saveIncomeSettings(
                mode = IncomeMode.DAILY,
                hourlyRateCents = 3_000,
                dailySalaryCents = 30_000,
                monthlySalaryCents = 500_000,
                weeklySalaryCents = 200_000,
                weekStartsOn = DayOfWeek.SUNDAY,
                workdayOvertimeMultiplierBp = 150,
                offdayOvertimeMultiplierBp = 200,
                fixedAllowanceCents = 0,
                attendanceBonusCents = 0,
                mealAllowanceCents = 0,
                transportAllowanceCents = 0,
                deductionCents = 0,
                monthlyIncomeTargetCents = 0,
                monthlyTargetMinutes = 0,
                payCycleStartDay = 26,
                payCycleEndDay = 25,
            )

            val recreated = SettingsRepository(store)
            val saved = recreated.settings.first()
            assertEquals(IncomeMode.DAILY, saved.incomeMode)
            assertEquals(30_000, saved.dailySalaryCents)
            assertEquals(3_000, saved.hourlyRateCents)
            assertEquals(500_000, saved.monthlySalaryCents)
            assertEquals(200_000, saved.weeklySalaryCents)
            assertEquals(26, saved.payCycleStartDay)
            assertEquals(25, saved.payCycleEndDay)
            assertTrue(saved.hasIncomeConfigured)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun dailySalaryDefaultsToZeroWhenKeyIsMissing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-daily-default-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val settings = SettingsRepository(store).settings.first()

            assertEquals(0, settings.dailySalaryCents)
            assertFalse(settings.copy(dailySalaryCents = 0).hasIncomeConfigured)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun overtimeSettingsPersistAndSurviveRepositoryRecreation() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-overtime-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveSetup(
                standardMinutes = 480,
                workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                defaultShift = ShiftType.DAY,
            )
            repository.saveOvertimeSettings(
                overtimeMode = OvertimeMode.CYCLE_THRESHOLD,
                overtimeCycleThresholdMinutes = 10_560,
                overtimeRestDaysCountTowardThreshold = true,
                workdayOvertimeMultiplierBp = 175,
                offdayOvertimeMultiplierBp = 250,
                workdayOvertimeHourlyRateCents = 2_500,
                offdayOvertimeHourlyRateCents = 3_500,
            )

            val recreated = SettingsRepository(store)
            val saved = recreated.settings.first()
            assertEquals(OvertimeMode.CYCLE_THRESHOLD, saved.overtimeMode)
            assertEquals(10_560, saved.overtimeCycleThresholdMinutes)
            assertTrue(saved.overtimeRestDaysCountTowardThreshold)
            assertEquals(175, saved.workdayOvertimeMultiplierBp)
            assertEquals(250, saved.offdayOvertimeMultiplierBp)
            assertEquals(2_500, saved.workdayOvertimeHourlyRateCents)
            assertEquals(3_500, saved.offdayOvertimeHourlyRateCents)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun overtimeSettingsDefaultToFollowStandardWhenKeysAreMissing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-overtime-default-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val settings = SettingsRepository(store).settings.first()

            assertEquals(OvertimeMode.FOLLOW_STANDARD, settings.overtimeMode)
            assertEquals(0, settings.overtimeCycleThresholdMinutes)
            assertFalse(settings.overtimeRestDaysCountTowardThreshold)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun overtimeSettingsAreClampedToSupportedRanges() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-overtime-clamp-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            repository.saveOvertimeSettings(
                overtimeMode = OvertimeMode.MANUAL,
                overtimeCycleThresholdMinutes = Int.MAX_VALUE,
                overtimeRestDaysCountTowardThreshold = false,
                workdayOvertimeMultiplierBp = 9_999,
                offdayOvertimeMultiplierBp = 0,
                workdayOvertimeHourlyRateCents = Int.MAX_VALUE,
                offdayOvertimeHourlyRateCents = -5,
            )

            val saved = repository.settings.first()
            assertEquals(OvertimeMode.MANUAL, saved.overtimeMode)
            assertEquals(
                WorkLedgerMath.MAX_TARGET_MINUTES,
                saved.overtimeCycleThresholdMinutes,
            )
            assertEquals(500, saved.workdayOvertimeMultiplierBp)
            assertEquals(100, saved.offdayOvertimeMultiplierBp)
            assertEquals(
                WorkLedgerMath.MAX_HOURLY_RATE_CENTS,
                saved.workdayOvertimeHourlyRateCents,
            )
            assertEquals(0, saved.offdayOvertimeHourlyRateCents)
        } finally {
            scope.cancel()
            file.delete()
        }
    }
}
