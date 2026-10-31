package com.workledger.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.LiquidGlassIntensity
import com.workledger.app.domain.PayCycle
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.SurfaceOpacity
import com.workledger.app.domain.TimeEntryMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkLedgerMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDate

private val Context.settingsDataStore by preferencesDataStore(name = "user_settings")

class SettingsRepository(
    private val dataStore: DataStore<Preferences>,
) {
    constructor(context: Context) : this(context.settingsDataStore)

    val activeProfileId: Flow<String> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            preferences[Keys.ACTIVE_PROFILE_ID]
                ?.takeIf(String::isNotBlank)
                ?: DEFAULT_PROFILE_ID
        }

    val settings: Flow<UserSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            val profileId = preferences[Keys.ACTIVE_PROFILE_ID]
                ?.takeIf(String::isNotBlank)
                ?: DEFAULT_PROFILE_ID
            readSettings(preferences, profileId)
        }

    suspend fun saveSetup(
        standardMinutes: Int,
        workdays: Set<DayOfWeek>,
        defaultShift: ShiftType,
        hourlyRateCents: Int = 0,
        workdayOvertimeMultiplierBp: Int = 150,
        offdayOvertimeMultiplierBp: Int = 200,
        defaultTimeEntryMode: TimeEntryMode = TimeEntryMode.DURATION,
        timeRoundingMinutes: Int = 5,
        dayEditorPresentation: DayEditorPresentation = DayEditorPresentation.HALF,
        onboardingComplete: Boolean = true,
    ) {
        updateSettings { current ->
            current.copy(
                standardMinutes = standardMinutes.coerceIn(30, 24 * 60),
                workdays = safeWorkdays(workdays),
                defaultShift = defaultShift,
                hourlyRateCents = hourlyRateCents
                    .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
                workdayOvertimeMultiplierBp =
                    workdayOvertimeMultiplierBp.coerceIn(100, 500),
                offdayOvertimeMultiplierBp =
                    offdayOvertimeMultiplierBp.coerceIn(100, 500),
                defaultTimeEntryMode = defaultTimeEntryMode,
                timeRoundingMinutes = timeRoundingMinutes
                    .takeIf { it in WorkLedgerMath.supportedTimeRounding }
                    ?: 5,
                dayEditorPresentation = dayEditorPresentation,
                onboardingComplete = onboardingComplete,
            )
        }
    }

    suspend fun saveRotation(
        sequence: List<String>,
        anchorDate: LocalDate,
    ) {
        updateSettings { current ->
            current.copy(
                rotationSequence = sequence,
                rotationAnchorDate = anchorDate,
            )
        }
    }

    suspend fun saveIncomeSettings(
        mode: IncomeMode,
        hourlyRateCents: Int,
        monthlySalaryCents: Int,
        workdayOvertimeMultiplierBp: Int,
        offdayOvertimeMultiplierBp: Int,
        fixedAllowanceCents: Int,
        attendanceBonusCents: Int,
        mealAllowanceCents: Int,
        transportAllowanceCents: Int,
        deductionCents: Int,
        monthlyIncomeTargetCents: Int,
        monthlyTargetMinutes: Int,
        payCycleStartDay: Int,
        payCycleEndDay: Int,
    ) {
        updateSettings { current ->
            current.copy(
                incomeMode = mode,
                hourlyRateCents = hourlyRateCents
                    .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
                monthlySalaryCents = monthlySalaryCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                workdayOvertimeMultiplierBp =
                    workdayOvertimeMultiplierBp.coerceIn(100, 500),
                offdayOvertimeMultiplierBp =
                    offdayOvertimeMultiplierBp.coerceIn(100, 500),
                fixedAllowanceCents = fixedAllowanceCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                attendanceBonusCents = attendanceBonusCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                mealAllowanceCents = mealAllowanceCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                transportAllowanceCents = transportAllowanceCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                deductionCents = deductionCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                monthlyIncomeTargetCents = monthlyIncomeTargetCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                monthlyTargetMinutes = monthlyTargetMinutes
                    .coerceIn(0, WorkLedgerMath.MAX_TARGET_MINUTES),
                payCycleStartDay =
                    payCycleStartDay.coerceIn(PayCycle.MIN_DAY, PayCycle.MAX_DAY),
                payCycleEndDay =
                    payCycleEndDay.coerceIn(PayCycle.MIN_DAY, PayCycle.MAX_DAY),
            )
        }
    }

    suspend fun saveWorkSettings(
        standardMinutes: Int,
        workdays: Set<DayOfWeek>,
        defaultShift: ShiftType,
        defaultTimeEntryMode: TimeEntryMode,
        timeRoundingMinutes: Int,
        dayEditorPresentation: DayEditorPresentation = DayEditorPresentation.HALF,
    ) {
        updateSettings { current ->
            current.copy(
                standardMinutes = standardMinutes.coerceIn(30, 24 * 60),
                workdays = safeWorkdays(workdays),
                defaultShift = defaultShift,
                defaultTimeEntryMode = defaultTimeEntryMode,
                timeRoundingMinutes = timeRoundingMinutes
                    .takeIf { it in WorkLedgerMath.supportedTimeRounding }
                    ?: 5,
                dayEditorPresentation = dayEditorPresentation,
            )
        }
    }

    suspend fun saveDayEditorPresentation(
        presentation: DayEditorPresentation,
    ) {
        updateSettings { current ->
            current.copy(dayEditorPresentation = presentation)
        }
    }

    suspend fun saveReduceMotion(reduceMotion: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.REDUCE_MOTION] = reduceMotion
        }
    }

    suspend fun saveLiquidGlassEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.LIQUID_GLASS_ENABLED] = enabled
        }
    }

    suspend fun saveTopBarBackgroundOpacity(percent: Int) {
        dataStore.edit { preferences ->
            preferences[Keys.TOP_BAR_BACKGROUND_OPACITY_PERCENT] =
                SurfaceOpacity.normalize(percent)
        }
    }

    suspend fun saveBottomBarBackgroundOpacity(percent: Int) {
        dataStore.edit { preferences ->
            preferences[Keys.BOTTOM_BAR_BACKGROUND_OPACITY_PERCENT] =
                SurfaceOpacity.normalize(percent)
        }
    }

    suspend fun saveSheetBackgroundOpacity(percent: Int) {
        dataStore.edit { preferences ->
            preferences[Keys.SHEET_BACKGROUND_OPACITY_PERCENT] =
                SurfaceOpacity.normalize(percent)
        }
    }

    suspend fun saveLiquidGlassIntensity(percent: Int) {
        dataStore.edit { preferences ->
            preferences[Keys.LIQUID_GLASS_INTENSITY_PERCENT] =
                LiquidGlassIntensity.normalize(percent)
        }
    }

    suspend fun saveMiuixExperimentalEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.MIUIX_EXPERIMENTAL_ENABLED] = enabled
        }
    }

    suspend fun saveReminderSettings(
        endOfDayEnabled: Boolean,
        endOfDayMinuteOfDay: Int,
        workdaysOnly: Boolean,
        monthEndEnabled: Boolean,
        backupEnabled: Boolean,
        backupIntervalDays: Int,
        backupAnchorEpochDay: Long?,
    ) {
        updateSettings { current ->
            current.copy(
                endOfDayReminderEnabled = endOfDayEnabled,
                endOfDayReminderMinuteOfDay =
                    endOfDayMinuteOfDay.coerceIn(0, 24 * 60 - 1),
                reminderWorkdaysOnly = workdaysOnly,
                monthEndReminderEnabled = monthEndEnabled,
                backupReminderEnabled = backupEnabled,
                backupReminderIntervalDays = backupIntervalDays.coerceIn(1, 365),
                backupReminderAnchorEpochDay = backupAnchorEpochDay,
            )
        }
    }

    suspend fun clearRotation() {
        updateSettings { current ->
            current.copy(
                rotationSequence = emptyList(),
                rotationAnchorDate = null,
            )
        }
    }

    suspend fun restoreAll(settings: UserSettings) {
        dataStore.edit { preferences ->
            val profileId = preferences[Keys.ACTIVE_PROFILE_ID]
                ?.takeIf(String::isNotBlank)
                ?: DEFAULT_PROFILE_ID
            val updated = settings.copy(workdays = safeWorkdays(settings.workdays))
            writeGlobalAppPreferences(preferences, updated)
            if (profileId == DEFAULT_PROFILE_ID) {
                writeFlatSettings(preferences, updated)
            } else {
                preferences[Keys.profileSettings(profileId)] = BackupCodec
                    .settingsToJson(updated.copy(onboardingComplete = true))
                    .toString()
            }
        }
    }

    suspend fun switchProfile(profileId: String) {
        if (profileId.isBlank()) return
        dataStore.edit { preferences ->
            preferences[Keys.ACTIVE_PROFILE_ID] = profileId
        }
    }

    /**
     * 新档案默认继承当前收入与工时配置，但工时记录从零开始。
     * 默认档案继续使用旧版扁平键，升级后不迁移也能直接读取。
     */
    suspend fun createProfileSettings(
        profileId: String,
        source: UserSettings,
    ) {
        if (profileId == DEFAULT_PROFILE_ID) return
        dataStore.edit { preferences ->
            preferences[Keys.profileSettings(profileId)] = BackupCodec
                .settingsToJson(source.copy(onboardingComplete = true))
                .toString()
        }
    }

    suspend fun settingsFor(profileId: String): UserSettings =
        readSettings(dataStore.data.first(), profileId)

    suspend fun snapshotProfiles(profileIds: List<String>): Map<String, UserSettings> {
        val preferences = dataStore.data.first()
        return profileIds.associateWith { id -> readSettings(preferences, id) }
    }

    suspend fun restoreProfiles(
        profiles: Map<String, UserSettings>,
        activeId: String,
    ) {
        dataStore.edit { preferences ->
            val staleKeys = preferences.asMap().keys
                .filter { key -> key.name.startsWith(Keys.PROFILE_SETTINGS_PREFIX) }
            staleKeys.forEach { key -> preferences.remove(key) }
            val safeProfiles = profiles.ifEmpty {
                mapOf(DEFAULT_PROFILE_ID to UserSettings())
            }
            safeProfiles.forEach { (id, profileSettings) ->
                if (id == DEFAULT_PROFILE_ID) {
                    writeFlatSettings(
                        preferences,
                        profileSettings.copy(
                            workdays = safeWorkdays(profileSettings.workdays),
                        ),
                    )
                } else {
                    preferences[Keys.profileSettings(id)] = BackupCodec
                        .settingsToJson(profileSettings.copy(onboardingComplete = true))
                        .toString()
                }
            }
            preferences[Keys.ACTIVE_PROFILE_ID] =
                activeId.takeIf(safeProfiles::containsKey) ?: DEFAULT_PROFILE_ID
            writeGlobalAppPreferences(
                preferences,
                safeProfiles[activeId]
                    ?: safeProfiles[DEFAULT_PROFILE_ID]
                    ?: UserSettings(),
            )
        }
    }

    suspend fun deleteProfileSettings(profileId: String) {
        if (profileId == DEFAULT_PROFILE_ID) return
        dataStore.edit { preferences ->
            preferences.remove(Keys.profileSettings(profileId))
            if (preferences[Keys.ACTIVE_PROFILE_ID] == profileId) {
                preferences[Keys.ACTIVE_PROFILE_ID] = DEFAULT_PROFILE_ID
            }
        }
    }

    private suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        dataStore.edit { preferences ->
            val profileId = preferences[Keys.ACTIVE_PROFILE_ID]
                ?.takeIf(String::isNotBlank)
                ?: DEFAULT_PROFILE_ID
            val updated = transform(readSettings(preferences, profileId))
            if (profileId == DEFAULT_PROFILE_ID) {
                writeFlatSettings(
                    preferences,
                    updated.copy(workdays = safeWorkdays(updated.workdays)),
                )
            } else {
                preferences[Keys.profileSettings(profileId)] = BackupCodec
                    .settingsToJson(updated.copy(onboardingComplete = true))
                    .toString()
            }
        }
    }

    private fun readSettings(
        preferences: Preferences,
        profileId: String,
    ): UserSettings {
        if (profileId == DEFAULT_PROFILE_ID) return readFlatSettings(preferences)
        val stored = preferences[Keys.profileSettings(profileId)] ?: return UserSettings(
            onboardingComplete = true,
        ).withGlobalAppPreferences(preferences)
        return runCatching {
            BackupCodec.settingsFromJson(JSONObject(stored))
        }.map { settings -> settings.withGlobalAppPreferences(preferences) }
            .getOrElse {
            UserSettings(onboardingComplete = true)
                .withGlobalAppPreferences(preferences)
        }
    }

    private fun readFlatSettings(preferences: Preferences): UserSettings {
        val defaults = UserSettings()
        val workdays = preferences[Keys.WORKDAYS]
            ?.split(',')
            ?.mapNotNull(String::toIntOrNull)
            ?.mapNotNull { value ->
                DayOfWeek.values().firstOrNull { it.value == value }
            }
            ?.toSet()
            ?.takeIf(Set<DayOfWeek>::isNotEmpty)
            ?: defaults.workdays

        return UserSettings(
            onboardingComplete = preferences[Keys.ONBOARDING_COMPLETE] ?: false,
            standardMinutes = preferences[Keys.STANDARD_MINUTES] ?: defaults.standardMinutes,
            workdays = workdays,
            defaultShift = preferences[Keys.DEFAULT_SHIFT]
                ?.let { stored -> ShiftType.values().firstOrNull { it.name == stored } }
                ?: defaults.defaultShift,
            incomeMode = preferences[Keys.INCOME_MODE]
                ?.let { stored -> IncomeMode.values().firstOrNull { it.name == stored } }
                ?: defaults.incomeMode,
            hourlyRateCents = (preferences[Keys.HOURLY_RATE_CENTS] ?: 0)
                .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
            monthlySalaryCents = (preferences[Keys.MONTHLY_SALARY_CENTS] ?: 0)
                .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
            workdayOvertimeMultiplierBp =
                (preferences[Keys.WORKDAY_OVERTIME_MULTIPLIER_BP] ?: 150)
                    .coerceIn(100, 500),
            offdayOvertimeMultiplierBp =
                (preferences[Keys.OFFDAY_OVERTIME_MULTIPLIER_BP] ?: 200)
                    .coerceIn(100, 500),
            fixedAllowanceCents = (preferences[Keys.FIXED_ALLOWANCE_CENTS] ?: 0)
                .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
            attendanceBonusCents = (preferences[Keys.ATTENDANCE_BONUS_CENTS] ?: 0)
                .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
            mealAllowanceCents = (preferences[Keys.MEAL_ALLOWANCE_CENTS] ?: 0)
                .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
            transportAllowanceCents =
                (preferences[Keys.TRANSPORT_ALLOWANCE_CENTS] ?: 0)
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
            deductionCents = (preferences[Keys.DEDUCTION_CENTS] ?: 0)
                .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
            monthlyIncomeTargetCents =
                (preferences[Keys.MONTHLY_INCOME_TARGET_CENTS] ?: 0)
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
            monthlyTargetMinutes =
                (preferences[Keys.MONTHLY_TARGET_MINUTES] ?: 0)
                    .coerceIn(0, WorkLedgerMath.MAX_TARGET_MINUTES),
            payCycleStartDay = (preferences[Keys.PAY_CYCLE_START_DAY] ?: 1)
                .coerceIn(PayCycle.MIN_DAY, PayCycle.MAX_DAY),
            payCycleEndDay = (preferences[Keys.PAY_CYCLE_END_DAY] ?: 31)
                .coerceIn(PayCycle.MIN_DAY, PayCycle.MAX_DAY),
            defaultTimeEntryMode = preferences[Keys.DEFAULT_TIME_ENTRY_MODE]
                ?.let { stored ->
                    TimeEntryMode.values().firstOrNull { it.name == stored }
                }
                ?: defaults.defaultTimeEntryMode,
            timeRoundingMinutes = (preferences[Keys.TIME_ROUNDING_MINUTES] ?: 5)
                .takeIf { it in WorkLedgerMath.supportedTimeRounding }
                ?: defaults.timeRoundingMinutes,
            dayEditorPresentation = preferences[Keys.DAY_EDITOR_PRESENTATION]
                ?.let { stored ->
                    DayEditorPresentation.values().firstOrNull {
                        it.name == stored
                    }
                }
                ?: defaults.dayEditorPresentation,
            reduceMotion = preferences[Keys.REDUCE_MOTION] ?: defaults.reduceMotion,
            liquidGlassEnabled = preferences[Keys.LIQUID_GLASS_ENABLED]
                ?: defaults.liquidGlassEnabled,
            topBarBackgroundOpacityPercent = SurfaceOpacity.normalize(
                preferences[Keys.TOP_BAR_BACKGROUND_OPACITY_PERCENT]
                    ?: preferences[Keys.LEGACY_LIQUID_GLASS_TOP_OPACITY_PERCENT]
                    ?: defaults.topBarBackgroundOpacityPercent,
            ),
            bottomBarBackgroundOpacityPercent = SurfaceOpacity.normalize(
                preferences[Keys.BOTTOM_BAR_BACKGROUND_OPACITY_PERCENT]
                    ?: preferences[
                        Keys.LEGACY_LIQUID_GLASS_BOTTOM_OPACITY_PERCENT
                    ]
                    ?: defaults.bottomBarBackgroundOpacityPercent,
            ),
            sheetBackgroundOpacityPercent = SurfaceOpacity.normalize(
                preferences[Keys.SHEET_BACKGROUND_OPACITY_PERCENT]
                    ?: defaults.sheetBackgroundOpacityPercent,
            ),
            liquidGlassIntensityPercent = LiquidGlassIntensity.normalize(
                preferences[Keys.LIQUID_GLASS_INTENSITY_PERCENT]
                    ?: defaults.liquidGlassIntensityPercent,
            ),
            miuixExperimentalEnabled =
                preferences[Keys.MIUIX_EXPERIMENTAL_ENABLED]
                    ?: defaults.miuixExperimentalEnabled,
            endOfDayReminderEnabled =
                preferences[Keys.END_OF_DAY_REMINDER_ENABLED] ?: false,
            endOfDayReminderMinuteOfDay =
                (preferences[Keys.END_OF_DAY_REMINDER_MINUTE_OF_DAY] ?: 18 * 60)
                    .coerceIn(0, 24 * 60 - 1),
            reminderWorkdaysOnly =
                preferences[Keys.REMINDER_WORKDAYS_ONLY] ?: true,
            monthEndReminderEnabled =
                preferences[Keys.MONTH_END_REMINDER_ENABLED] ?: false,
            backupReminderEnabled =
                preferences[Keys.BACKUP_REMINDER_ENABLED] ?: false,
            backupReminderIntervalDays =
                (preferences[Keys.BACKUP_REMINDER_INTERVAL_DAYS] ?: 30)
                    .coerceIn(1, 365),
            backupReminderAnchorEpochDay =
                preferences[Keys.BACKUP_REMINDER_ANCHOR_EPOCH_DAY],
            rotationSequence = preferences[Keys.ROTATION_SEQUENCE]
                ?.split('|')
                ?.filter(String::isNotBlank)
                .orEmpty(),
            rotationAnchorDate = preferences[Keys.ROTATION_ANCHOR_DATE]
                ?.let { stored ->
                    runCatching { LocalDate.parse(stored) }.getOrNull()
                },
        )
    }

    private fun writeFlatSettings(
        preferences: MutablePreferences,
        settings: UserSettings,
    ) {
        preferences[Keys.ONBOARDING_COMPLETE] = settings.onboardingComplete
        preferences[Keys.STANDARD_MINUTES] =
            settings.standardMinutes.coerceIn(30, 24 * 60)
        preferences[Keys.WORKDAYS] = settings.workdays
            .map(DayOfWeek::getValue)
            .sorted()
            .joinToString(",")
        preferences[Keys.DEFAULT_SHIFT] = settings.defaultShift.name
        preferences[Keys.INCOME_MODE] = settings.incomeMode.name
        preferences[Keys.HOURLY_RATE_CENTS] = settings.hourlyRateCents
            .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS)
        preferences[Keys.MONTHLY_SALARY_CENTS] = settings.monthlySalaryCents
            .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS)
        preferences[Keys.WORKDAY_OVERTIME_MULTIPLIER_BP] =
            settings.workdayOvertimeMultiplierBp.coerceIn(100, 500)
        preferences[Keys.OFFDAY_OVERTIME_MULTIPLIER_BP] =
            settings.offdayOvertimeMultiplierBp.coerceIn(100, 500)
        preferences[Keys.FIXED_ALLOWANCE_CENTS] = settings.fixedAllowanceCents
            .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS)
        preferences[Keys.ATTENDANCE_BONUS_CENTS] =
            settings.attendanceBonusCents.coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS)
        preferences[Keys.MEAL_ALLOWANCE_CENTS] = settings.mealAllowanceCents
            .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS)
        preferences[Keys.TRANSPORT_ALLOWANCE_CENTS] =
            settings.transportAllowanceCents.coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS)
        preferences[Keys.DEDUCTION_CENTS] = settings.deductionCents
            .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS)
        preferences[Keys.MONTHLY_INCOME_TARGET_CENTS] =
            settings.monthlyIncomeTargetCents.coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS)
        preferences[Keys.MONTHLY_TARGET_MINUTES] =
            settings.monthlyTargetMinutes.coerceIn(0, WorkLedgerMath.MAX_TARGET_MINUTES)
        preferences[Keys.PAY_CYCLE_START_DAY] =
            settings.payCycleStartDay.coerceIn(PayCycle.MIN_DAY, PayCycle.MAX_DAY)
        preferences[Keys.PAY_CYCLE_END_DAY] =
            settings.payCycleEndDay.coerceIn(PayCycle.MIN_DAY, PayCycle.MAX_DAY)
        preferences[Keys.DEFAULT_TIME_ENTRY_MODE] = settings.defaultTimeEntryMode.name
        preferences[Keys.TIME_ROUNDING_MINUTES] = settings.timeRoundingMinutes
            .takeIf { it in WorkLedgerMath.supportedTimeRounding }
            ?: 5
        preferences[Keys.DAY_EDITOR_PRESENTATION] =
            settings.dayEditorPresentation.name
        writeGlobalAppPreferences(preferences, settings)
        preferences[Keys.END_OF_DAY_REMINDER_ENABLED] =
            settings.endOfDayReminderEnabled
        preferences[Keys.END_OF_DAY_REMINDER_MINUTE_OF_DAY] =
            settings.endOfDayReminderMinuteOfDay.coerceIn(0, 24 * 60 - 1)
        preferences[Keys.REMINDER_WORKDAYS_ONLY] = settings.reminderWorkdaysOnly
        preferences[Keys.MONTH_END_REMINDER_ENABLED] =
            settings.monthEndReminderEnabled
        preferences[Keys.BACKUP_REMINDER_ENABLED] = settings.backupReminderEnabled
        preferences[Keys.BACKUP_REMINDER_INTERVAL_DAYS] =
            settings.backupReminderIntervalDays.coerceIn(1, 365)
        settings.backupReminderAnchorEpochDay?.let { anchor ->
            preferences[Keys.BACKUP_REMINDER_ANCHOR_EPOCH_DAY] = anchor
        } ?: preferences.remove(Keys.BACKUP_REMINDER_ANCHOR_EPOCH_DAY)
        if (settings.rotationSequence.isEmpty()) {
            preferences.remove(Keys.ROTATION_SEQUENCE)
            preferences.remove(Keys.ROTATION_ANCHOR_DATE)
        } else {
            preferences[Keys.ROTATION_SEQUENCE] =
                settings.rotationSequence.joinToString("|")
            preferences[Keys.ROTATION_ANCHOR_DATE] =
                settings.rotationAnchorDate?.toString().orEmpty()
        }
    }

    private fun safeWorkdays(workdays: Set<DayOfWeek>): Set<DayOfWeek> =
        workdays.takeIf(Set<DayOfWeek>::isNotEmpty) ?: UserSettings().workdays

    /**
     * Appearance and experiments are app-wide. Work-specific values stay in
     * each profile, while these keys are shared by every profile.
     */
    private fun UserSettings.withGlobalAppPreferences(
        preferences: Preferences,
    ): UserSettings = copy(
        reduceMotion = preferences[Keys.REDUCE_MOTION] ?: reduceMotion,
        liquidGlassEnabled =
            preferences[Keys.LIQUID_GLASS_ENABLED] ?: liquidGlassEnabled,
        topBarBackgroundOpacityPercent = SurfaceOpacity.normalize(
            preferences[Keys.TOP_BAR_BACKGROUND_OPACITY_PERCENT]
                ?: preferences[Keys.LEGACY_LIQUID_GLASS_TOP_OPACITY_PERCENT]
                ?: topBarBackgroundOpacityPercent,
        ),
        bottomBarBackgroundOpacityPercent = SurfaceOpacity.normalize(
            preferences[Keys.BOTTOM_BAR_BACKGROUND_OPACITY_PERCENT]
                ?: preferences[Keys.LEGACY_LIQUID_GLASS_BOTTOM_OPACITY_PERCENT]
                ?: bottomBarBackgroundOpacityPercent,
        ),
        sheetBackgroundOpacityPercent = SurfaceOpacity.normalize(
            preferences[Keys.SHEET_BACKGROUND_OPACITY_PERCENT]
                ?: sheetBackgroundOpacityPercent,
        ),
        liquidGlassIntensityPercent = LiquidGlassIntensity.normalize(
            preferences[Keys.LIQUID_GLASS_INTENSITY_PERCENT]
                ?: liquidGlassIntensityPercent,
        ),
        miuixExperimentalEnabled =
            preferences[Keys.MIUIX_EXPERIMENTAL_ENABLED]
                ?: miuixExperimentalEnabled,
    )

    private fun writeGlobalAppPreferences(
        preferences: MutablePreferences,
        settings: UserSettings,
    ) {
        preferences[Keys.REDUCE_MOTION] = settings.reduceMotion
        preferences[Keys.LIQUID_GLASS_ENABLED] = settings.liquidGlassEnabled
        preferences[Keys.TOP_BAR_BACKGROUND_OPACITY_PERCENT] =
            SurfaceOpacity.normalize(settings.topBarBackgroundOpacityPercent)
        preferences[Keys.BOTTOM_BAR_BACKGROUND_OPACITY_PERCENT] =
            SurfaceOpacity.normalize(settings.bottomBarBackgroundOpacityPercent)
        preferences[Keys.SHEET_BACKGROUND_OPACITY_PERCENT] =
            SurfaceOpacity.normalize(settings.sheetBackgroundOpacityPercent)
        preferences[Keys.LIQUID_GLASS_INTENSITY_PERCENT] =
            LiquidGlassIntensity.normalize(settings.liquidGlassIntensityPercent)
        preferences[Keys.MIUIX_EXPERIMENTAL_ENABLED] =
            settings.miuixExperimentalEnabled
    }

    private object Keys {
        const val PROFILE_SETTINGS_PREFIX = "profile_settings_"

        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val STANDARD_MINUTES = intPreferencesKey("standard_minutes")
        val WORKDAYS = stringPreferencesKey("workdays")
        val DEFAULT_SHIFT = stringPreferencesKey("default_shift")
        val INCOME_MODE = stringPreferencesKey("income_mode")
        val HOURLY_RATE_CENTS = intPreferencesKey("hourly_rate_cents")
        val MONTHLY_SALARY_CENTS = intPreferencesKey("monthly_salary_cents")
        val WORKDAY_OVERTIME_MULTIPLIER_BP =
            intPreferencesKey("workday_overtime_multiplier_bp")
        val OFFDAY_OVERTIME_MULTIPLIER_BP =
            intPreferencesKey("offday_overtime_multiplier_bp")
        val FIXED_ALLOWANCE_CENTS = intPreferencesKey("fixed_allowance_cents")
        val ATTENDANCE_BONUS_CENTS = intPreferencesKey("attendance_bonus_cents")
        val MEAL_ALLOWANCE_CENTS = intPreferencesKey("meal_allowance_cents")
        val TRANSPORT_ALLOWANCE_CENTS = intPreferencesKey("transport_allowance_cents")
        val DEDUCTION_CENTS = intPreferencesKey("deduction_cents")
        val MONTHLY_INCOME_TARGET_CENTS =
            intPreferencesKey("monthly_income_target_cents")
        val MONTHLY_TARGET_MINUTES = intPreferencesKey("monthly_target_minutes")
        val PAY_CYCLE_START_DAY = intPreferencesKey("pay_cycle_start_day")
        val PAY_CYCLE_END_DAY = intPreferencesKey("pay_cycle_end_day")
        val DEFAULT_TIME_ENTRY_MODE = stringPreferencesKey("default_time_entry_mode")
        val TIME_ROUNDING_MINUTES = intPreferencesKey("time_rounding_minutes")
        val DAY_EDITOR_PRESENTATION = stringPreferencesKey("day_editor_presentation")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val LIQUID_GLASS_ENABLED = booleanPreferencesKey("liquid_glass_enabled")
        val TOP_BAR_BACKGROUND_OPACITY_PERCENT =
            intPreferencesKey("top_bar_background_opacity_percent")
        val BOTTOM_BAR_BACKGROUND_OPACITY_PERCENT =
            intPreferencesKey("bottom_bar_background_opacity_percent")
        val SHEET_BACKGROUND_OPACITY_PERCENT =
            intPreferencesKey("sheet_background_opacity_percent")
        val LIQUID_GLASS_INTENSITY_PERCENT =
            intPreferencesKey("liquid_glass_intensity_percent")
        val LEGACY_LIQUID_GLASS_TOP_OPACITY_PERCENT =
            intPreferencesKey("liquid_glass_top_opacity_percent")
        val LEGACY_LIQUID_GLASS_BOTTOM_OPACITY_PERCENT =
            intPreferencesKey("liquid_glass_bottom_opacity_percent")
        val MIUIX_EXPERIMENTAL_ENABLED =
            booleanPreferencesKey("miuix_experimental_enabled")
        val END_OF_DAY_REMINDER_ENABLED =
            booleanPreferencesKey("end_of_day_reminder_enabled")
        val END_OF_DAY_REMINDER_MINUTE_OF_DAY =
            intPreferencesKey("end_of_day_reminder_minute_of_day")
        val REMINDER_WORKDAYS_ONLY = booleanPreferencesKey("reminder_workdays_only")
        val MONTH_END_REMINDER_ENABLED =
            booleanPreferencesKey("month_end_reminder_enabled")
        val BACKUP_REMINDER_ENABLED =
            booleanPreferencesKey("backup_reminder_enabled")
        val BACKUP_REMINDER_INTERVAL_DAYS =
            intPreferencesKey("backup_reminder_interval_days")
        val BACKUP_REMINDER_ANCHOR_EPOCH_DAY =
            longPreferencesKey("backup_reminder_anchor_epoch_day")
        val ROTATION_SEQUENCE = stringPreferencesKey("rotation_sequence")
        val ROTATION_ANCHOR_DATE = stringPreferencesKey("rotation_anchor_date")

        fun profileSettings(profileId: String) =
            stringPreferencesKey("$PROFILE_SETTINGS_PREFIX$profileId")
    }
}
