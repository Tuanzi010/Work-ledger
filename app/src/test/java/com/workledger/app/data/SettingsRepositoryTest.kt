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
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.LiquidGlassIntensity
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.SurfaceOpacity
import com.workledger.app.domain.TimeEntryMode
import com.workledger.app.domain.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
}
