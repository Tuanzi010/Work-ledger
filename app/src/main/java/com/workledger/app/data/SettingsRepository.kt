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
import com.workledger.app.domain.CustomIncomeRule
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.GoalPeriodMode
import com.workledger.app.domain.HolidayPaySettings
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.LiquidGlassIntensity
import com.workledger.app.domain.OvertimeMode
import com.workledger.app.domain.PayCycle
import com.workledger.app.domain.PayrollSettlement
import com.workledger.app.domain.RecordTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.SurfaceOpacity
import com.workledger.app.domain.ThemeMode
import com.workledger.app.domain.TimeEntryMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkLedgerMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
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

    /**
     * 读取设置并区分「真的读到了」与「读取失败回落成空配置」。
     *
     * [settings] 在 IOException 时会 emit(emptyPreferences())，提醒调度器
     * 无法分辨用户真的关掉了提醒，还是这次读取失败了——后者会把已经注册
     * 的闹钟 cancel 掉且不再重设，提醒从此静默失效。
     */
    suspend fun readSettingsOrNull(): UserSettings? = try {
        dataStore.data.first().let { preferences ->
            val profileId = preferences[Keys.ACTIVE_PROFILE_ID]
                ?.takeIf(String::isNotBlank)
                ?: DEFAULT_PROFILE_ID
            readSettings(preferences, profileId)
        }
    } catch (error: IOException) {
        null
    }

    suspend fun saveSetup(
        standardMinutes: Int,
        workdays: Set<DayOfWeek>,
        defaultShift: ShiftType,
        incomeMode: IncomeMode = IncomeMode.HOURLY,
        hourlyRateCents: Int = 0,
        dailySalaryCents: Int = 0,
        monthlySalaryCents: Int = 0,
        weeklySalaryCents: Int = 0,
        weekStartsOn: DayOfWeek = DayOfWeek.MONDAY,
        workdayOvertimeMultiplierBp: Int = 150,
        offdayOvertimeMultiplierBp: Int = 200,
        defaultTimeEntryMode: TimeEntryMode = TimeEntryMode.DURATION,
        timeRoundingMinutes: Int = 5,
        dayEditorPresentation: DayEditorPresentation = DayEditorPresentation.HALF,
        dynamicColorEnabled: Boolean = false,
        onboardingComplete: Boolean = true,
        overtimeMode: OvertimeMode? = null,
    ) {
        updateSettings { current ->
            val next = current.copy(
                standardMinutes = standardMinutes.coerceIn(30, 24 * 60),
                workdays = safeWorkdays(workdays),
                defaultShift = defaultShift,
                incomeMode = incomeMode,
                hourlyRateCents = hourlyRateCents
                    .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
                dailySalaryCents = dailySalaryCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                monthlySalaryCents = monthlySalaryCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                weeklySalaryCents = weeklySalaryCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                weekStartsOn = weekStartsOn,
                workdayOvertimeMultiplierBp =
                    workdayOvertimeMultiplierBp.coerceIn(100, 500),
                offdayOvertimeMultiplierBp =
                    offdayOvertimeMultiplierBp.coerceIn(100, 500),
                defaultTimeEntryMode = defaultTimeEntryMode,
                timeRoundingMinutes = timeRoundingMinutes
                    .takeIf { it in WorkLedgerMath.supportedTimeRounding }
                    ?: 5,
                dayEditorPresentation = dayEditorPresentation,
                dynamicColorEnabled = dynamicColorEnabled,
                onboardingComplete = onboardingComplete,
            )
            // 引导第 4 步的加班口径：null 表示调用方没提（沿用现值），
            // 引导流程会显式传入首次选择。
            if (overtimeMode == null) next else next.copy(overtimeMode = overtimeMode)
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
        dailySalaryCents: Int = 0,
        monthlySalaryCents: Int,
        weeklySalaryCents: Int = 0,
        weekStartsOn: DayOfWeek = DayOfWeek.MONDAY,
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
        customIncomeRules: List<CustomIncomeRule> = emptyList(),
        workdayOvertimeHourlyRateCents: Int = 0,
        offdayOvertimeHourlyRateCents: Int = 0,
        splitShiftRatesEnabled: Boolean = false,
        dayShiftHourlyRateCents: Int = 0,
        nightShiftHourlyRateCents: Int = 0,
        holidayPay: HolidayPaySettings = HolidayPaySettings(),
        goalPeriodMode: GoalPeriodMode = GoalPeriodMode.NATURAL_MONTH,
    ) {
        updateSettings { current ->
            current.copy(
                incomeMode = mode,
                hourlyRateCents = hourlyRateCents
                    .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
                dailySalaryCents = dailySalaryCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                monthlySalaryCents = monthlySalaryCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                weeklySalaryCents = weeklySalaryCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                weekStartsOn = weekStartsOn,
                workdayOvertimeMultiplierBp =
                    workdayOvertimeMultiplierBp.coerceIn(100, 500),
                offdayOvertimeMultiplierBp =
                    offdayOvertimeMultiplierBp.coerceIn(100, 500),
                workdayOvertimeHourlyRateCents =
                    workdayOvertimeHourlyRateCents
                        .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
                offdayOvertimeHourlyRateCents =
                    offdayOvertimeHourlyRateCents
                        .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
                splitShiftRatesEnabled = splitShiftRatesEnabled,
                dayShiftHourlyRateCents = dayShiftHourlyRateCents
                    .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
                nightShiftHourlyRateCents = nightShiftHourlyRateCents
                    .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
                holidayPay = normalizeHolidayPay(holidayPay),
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
                customIncomeRules = customIncomeRules
                    .filter { rule ->
                        rule.name.isNotBlank() &&
                            rule.amountCents in 1..WorkLedgerMath.MAX_MONEY_CENTS &&
                            rule.type in setOf(
                                com.workledger.app.domain.IncomeAdjustmentType.ALLOWANCE,
                                com.workledger.app.domain.IncomeAdjustmentType.DEDUCTION,
                            )
                    }
                    .distinctBy(CustomIncomeRule::id)
                    .take(50),
                monthlyIncomeTargetCents = monthlyIncomeTargetCents
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
                monthlyTargetMinutes = monthlyTargetMinutes
                    .coerceIn(0, WorkLedgerMath.MAX_TARGET_MINUTES),
                goalPeriodMode = goalPeriodMode,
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

    /**
     * 保存加班口径设置。
     *
     * v1.2.6 只持久化用户的选择，金额计算仍按「跟随工时」执行，
     * 因此这里不做任何与收入相关的写入。
     */
    suspend fun saveOvertimeSettings(
        overtimeMode: OvertimeMode,
        overtimeCycleThresholdMinutes: Int,
        overtimeRestDaysCountTowardThreshold: Boolean,
        workdayOvertimeMultiplierBp: Int,
        offdayOvertimeMultiplierBp: Int,
        workdayOvertimeHourlyRateCents: Int,
        offdayOvertimeHourlyRateCents: Int,
    ) {
        updateSettings { current ->
            current.copy(
                overtimeMode = overtimeMode,
                overtimeCycleThresholdMinutes = overtimeCycleThresholdMinutes
                    .coerceIn(0, WorkLedgerMath.MAX_TARGET_MINUTES),
                overtimeRestDaysCountTowardThreshold =
                    overtimeRestDaysCountTowardThreshold,
                workdayOvertimeMultiplierBp =
                    workdayOvertimeMultiplierBp.coerceIn(100, 500),
                offdayOvertimeMultiplierBp =
                    offdayOvertimeMultiplierBp.coerceIn(100, 500),
                workdayOvertimeHourlyRateCents = workdayOvertimeHourlyRateCents
                    .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
                offdayOvertimeHourlyRateCents = offdayOvertimeHourlyRateCents
                    .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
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

    suspend fun saveThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun saveDynamicColorEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.DYNAMIC_COLOR_ENABLED] = enabled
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

    suspend fun saveRecordTemplatesEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.RECORD_TEMPLATES_ENABLED] = enabled
        }
    }

    suspend fun saveShiftTemplateApplyEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.SHIFT_TEMPLATE_APPLY_ENABLED] = enabled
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

    suspend fun savePayrollSettlements(
        settlements: List<PayrollSettlement>,
    ) {
        updateSettings { current ->
            current.copy(
                payrollSettlements = settlements
                    .distinctBy { settlement ->
                        settlement.cycleStart to settlement.cycleEnd
                    }
                    .sortedBy(PayrollSettlement::cycleStart)
                    .takeLast(120),
            )
        }
    }

    suspend fun saveRecordTemplates(
        templates: List<RecordTemplate>,
    ) {
        updateSettings { current ->
            current.copy(
                recordTemplates = templates
                    .distinctBy(RecordTemplate::id)
                    .take(30),
            )
        }
    }

    suspend fun saveAutoBackupSettings(
        enabled: Boolean,
        directoryUri: String,
        intervalDays: Int,
        retentionCount: Int,
    ) {
        dataStore.edit { preferences ->
            preferences[Keys.AUTO_BACKUP_ENABLED] = enabled
            val cleanUri = directoryUri.trim().take(2_048)
            if (cleanUri.isEmpty()) {
                preferences.remove(Keys.AUTO_BACKUP_DIRECTORY_URI)
            } else {
                preferences[Keys.AUTO_BACKUP_DIRECTORY_URI] = cleanUri
            }
            preferences[Keys.AUTO_BACKUP_INTERVAL_DAYS] =
                intervalDays.coerceIn(1, 90)
            preferences[Keys.AUTO_BACKUP_RETENTION_COUNT] =
                retentionCount.coerceIn(2, 30)
        }
    }

    suspend fun recordAutoBackupResult(
        success: Boolean,
        message: String,
        epochMillis: Long = System.currentTimeMillis(),
    ) {
        dataStore.edit { preferences ->
            if (success) {
                preferences[Keys.AUTO_BACKUP_LAST_SUCCESS_EPOCH_MILLIS] =
                    epochMillis
                preferences.remove(Keys.AUTO_BACKUP_LAST_ERROR)
            } else {
                preferences[Keys.AUTO_BACKUP_LAST_ERROR] =
                    message.take(200)
            }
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

    suspend fun replaceProfileSettings(
        profileId: String,
        settings: UserSettings,
    ) {
        if (profileId.isBlank()) return
        dataStore.edit { preferences ->
            val safe = settings.copy(
                onboardingComplete = true,
                workdays = safeWorkdays(settings.workdays),
            )
            if (profileId == DEFAULT_PROFILE_ID) {
                writeFlatSettings(preferences, safe)
            } else {
                preferences[Keys.profileSettings(profileId)] = BackupCodec
                    .settingsToJson(safe)
                    .toString()
            }
        }
    }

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
            dailySalaryCents = (preferences[Keys.DAILY_SALARY_CENTS] ?: 0)
                .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
            monthlySalaryCents = (preferences[Keys.MONTHLY_SALARY_CENTS] ?: 0)
                .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
            weeklySalaryCents = (preferences[Keys.WEEKLY_SALARY_CENTS] ?: 0)
                .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
            weekStartsOn = preferences[Keys.WEEK_STARTS_ON]
                ?.let { value ->
                    DayOfWeek.entries.firstOrNull { it.value == value }
                }
                ?: defaults.weekStartsOn,
            workdayOvertimeMultiplierBp =
                (preferences[Keys.WORKDAY_OVERTIME_MULTIPLIER_BP] ?: 150)
                    .coerceIn(100, 500),
            offdayOvertimeMultiplierBp =
                (preferences[Keys.OFFDAY_OVERTIME_MULTIPLIER_BP] ?: 200)
                    .coerceIn(100, 500),
            workdayOvertimeHourlyRateCents =
                (preferences[Keys.WORKDAY_OVERTIME_HOURLY_RATE_CENTS] ?: 0)
                    .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
            offdayOvertimeHourlyRateCents =
                (preferences[Keys.OFFDAY_OVERTIME_HOURLY_RATE_CENTS] ?: 0)
                    .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
            splitShiftRatesEnabled =
                preferences[Keys.SPLIT_SHIFT_RATES_ENABLED] ?: false,
            dayShiftHourlyRateCents =
                (preferences[Keys.DAY_SHIFT_HOURLY_RATE_CENTS] ?: 0)
                    .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
            nightShiftHourlyRateCents =
                (preferences[Keys.NIGHT_SHIFT_HOURLY_RATE_CENTS] ?: 0)
                    .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS),
            overtimeMode = OvertimeMode.fromStored(
                preferences[Keys.OVERTIME_MODE],
            ),
            overtimeCycleThresholdMinutes =
                (preferences[Keys.OVERTIME_CYCLE_THRESHOLD_MINUTES] ?: 0)
                    .coerceIn(0, WorkLedgerMath.MAX_TARGET_MINUTES),
            overtimeRestDaysCountTowardThreshold =
                preferences[Keys.OVERTIME_REST_DAYS_COUNT_TOWARD_THRESHOLD] ?: false,
            holidayPay = HolidayPaySettings(
                enabled = preferences[Keys.HOLIDAY_PAY_ENABLED] ?: false,
                multiplierBp = (preferences[Keys.HOLIDAY_PAY_MULTIPLIER_BP]
                    ?: HolidayPaySettings.DEFAULT_MULTIPLIER_BP).coerceIn(
                    HolidayPaySettings.MIN_MULTIPLIER_BP,
                    HolidayPaySettings.MAX_MULTIPLIER_BP,
                ),
                dates = preferences[Keys.HOLIDAY_PAY_DATES]
                    ?.split(',')
                    ?.mapNotNull { stored ->
                        runCatching { LocalDate.parse(stored) }.getOrNull()
                    }
                    ?.toSet()
                    .orEmpty(),
            ),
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
            customIncomeRules = preferences[Keys.CUSTOM_INCOME_RULES]
                ?.let { stored ->
                    runCatching {
                        BackupCodec.customIncomeRulesFromJson(JSONArray(stored))
                    }.getOrDefault(emptyList())
                }
                .orEmpty(),
            monthlyIncomeTargetCents =
                (preferences[Keys.MONTHLY_INCOME_TARGET_CENTS] ?: 0)
                    .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS),
            monthlyTargetMinutes =
                (preferences[Keys.MONTHLY_TARGET_MINUTES] ?: 0)
                    .coerceIn(0, WorkLedgerMath.MAX_TARGET_MINUTES),
            goalPeriodMode = GoalPeriodMode.fromStored(
                preferences[Keys.GOAL_PERIOD_MODE],
            ),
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
            themeMode = ThemeMode.fromStored(preferences[Keys.THEME_MODE]),
            dynamicColorEnabled = preferences[Keys.DYNAMIC_COLOR_ENABLED]
                ?: defaults.dynamicColorEnabled,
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
            recordTemplatesEnabled =
                preferences[Keys.RECORD_TEMPLATES_ENABLED]
                    ?: defaults.recordTemplatesEnabled,
            shiftTemplateApplyEnabled =
                preferences[Keys.SHIFT_TEMPLATE_APPLY_ENABLED]
                    ?: defaults.shiftTemplateApplyEnabled,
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
            payrollSettlements = preferences[Keys.PAYROLL_SETTLEMENTS]
                ?.let { stored ->
                    runCatching {
                        BackupCodec.payrollSettlementsFromJson(
                            JSONArray(stored),
                        )
                    }.getOrDefault(emptyList())
                }
                .orEmpty(),
            recordTemplates = preferences[Keys.RECORD_TEMPLATES]
                ?.let { stored ->
                    runCatching {
                        BackupCodec.recordTemplatesFromJson(
                            JSONArray(stored),
                        )
                    }.getOrDefault(emptyList())
                }
                .orEmpty(),
            autoBackupEnabled =
                preferences[Keys.AUTO_BACKUP_ENABLED] ?: false,
            autoBackupDirectoryUri =
                preferences[Keys.AUTO_BACKUP_DIRECTORY_URI].orEmpty(),
            autoBackupIntervalDays =
                (preferences[Keys.AUTO_BACKUP_INTERVAL_DAYS] ?: 7)
                    .coerceIn(1, 90),
            autoBackupRetentionCount =
                (preferences[Keys.AUTO_BACKUP_RETENTION_COUNT] ?: 7)
                    .coerceIn(2, 30),
            autoBackupLastSuccessEpochMillis =
                preferences[Keys.AUTO_BACKUP_LAST_SUCCESS_EPOCH_MILLIS],
            autoBackupLastError =
                preferences[Keys.AUTO_BACKUP_LAST_ERROR].orEmpty(),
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
        preferences[Keys.DAILY_SALARY_CENTS] = settings.dailySalaryCents
            .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS)
        preferences[Keys.MONTHLY_SALARY_CENTS] = settings.monthlySalaryCents
            .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS)
        preferences[Keys.WEEKLY_SALARY_CENTS] = settings.weeklySalaryCents
            .coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS)
        preferences[Keys.WEEK_STARTS_ON] = settings.weekStartsOn.value
        preferences[Keys.WORKDAY_OVERTIME_MULTIPLIER_BP] =
            settings.workdayOvertimeMultiplierBp.coerceIn(100, 500)
        preferences[Keys.OFFDAY_OVERTIME_MULTIPLIER_BP] =
            settings.offdayOvertimeMultiplierBp.coerceIn(100, 500)
        preferences[Keys.WORKDAY_OVERTIME_HOURLY_RATE_CENTS] =
            settings.workdayOvertimeHourlyRateCents
                .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS)
        preferences[Keys.OFFDAY_OVERTIME_HOURLY_RATE_CENTS] =
            settings.offdayOvertimeHourlyRateCents
                .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS)
        preferences[Keys.SPLIT_SHIFT_RATES_ENABLED] =
            settings.splitShiftRatesEnabled
        preferences[Keys.DAY_SHIFT_HOURLY_RATE_CENTS] =
            settings.dayShiftHourlyRateCents
                .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS)
        preferences[Keys.NIGHT_SHIFT_HOURLY_RATE_CENTS] =
            settings.nightShiftHourlyRateCents
                .coerceIn(0, WorkLedgerMath.MAX_HOURLY_RATE_CENTS)
        preferences[Keys.OVERTIME_MODE] = settings.overtimeMode.name
        preferences[Keys.OVERTIME_CYCLE_THRESHOLD_MINUTES] =
            settings.overtimeCycleThresholdMinutes
                .coerceIn(0, WorkLedgerMath.MAX_TARGET_MINUTES)
        preferences[Keys.OVERTIME_REST_DAYS_COUNT_TOWARD_THRESHOLD] =
            settings.overtimeRestDaysCountTowardThreshold
        val holidayPay = normalizeHolidayPay(settings.holidayPay)
        preferences[Keys.HOLIDAY_PAY_ENABLED] = holidayPay.enabled
        preferences[Keys.HOLIDAY_PAY_MULTIPLIER_BP] = holidayPay.multiplierBp
        if (holidayPay.dates.isEmpty()) {
            preferences.remove(Keys.HOLIDAY_PAY_DATES)
        } else {
            preferences[Keys.HOLIDAY_PAY_DATES] =
                holidayPay.dates.sorted().joinToString(",") { it.toString() }
        }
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
        if (settings.customIncomeRules.isEmpty()) {
            preferences.remove(Keys.CUSTOM_INCOME_RULES)
        } else {
            preferences[Keys.CUSTOM_INCOME_RULES] = BackupCodec
                .customIncomeRulesToJson(settings.customIncomeRules)
                .toString()
        }
        preferences[Keys.MONTHLY_INCOME_TARGET_CENTS] =
            settings.monthlyIncomeTargetCents.coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS)
        preferences[Keys.MONTHLY_TARGET_MINUTES] =
            settings.monthlyTargetMinutes.coerceIn(0, WorkLedgerMath.MAX_TARGET_MINUTES)
        preferences[Keys.GOAL_PERIOD_MODE] = settings.goalPeriodMode.name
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
        if (settings.payrollSettlements.isEmpty()) {
            preferences.remove(Keys.PAYROLL_SETTLEMENTS)
        } else {
            preferences[Keys.PAYROLL_SETTLEMENTS] = BackupCodec
                .payrollSettlementsToJson(settings.payrollSettlements)
                .toString()
        }
        if (settings.recordTemplates.isEmpty()) {
            preferences.remove(Keys.RECORD_TEMPLATES)
        } else {
            preferences[Keys.RECORD_TEMPLATES] = BackupCodec
                .recordTemplatesToJson(settings.recordTemplates)
                .toString()
        }
        preferences[Keys.AUTO_BACKUP_ENABLED] = settings.autoBackupEnabled
        if (settings.autoBackupDirectoryUri.isBlank()) {
            preferences.remove(Keys.AUTO_BACKUP_DIRECTORY_URI)
        } else {
            preferences[Keys.AUTO_BACKUP_DIRECTORY_URI] =
                settings.autoBackupDirectoryUri.take(2_048)
        }
        preferences[Keys.AUTO_BACKUP_INTERVAL_DAYS] =
            settings.autoBackupIntervalDays.coerceIn(1, 90)
        preferences[Keys.AUTO_BACKUP_RETENTION_COUNT] =
            settings.autoBackupRetentionCount.coerceIn(2, 30)
        settings.autoBackupLastSuccessEpochMillis?.let {
            preferences[Keys.AUTO_BACKUP_LAST_SUCCESS_EPOCH_MILLIS] = it
        } ?: preferences.remove(Keys.AUTO_BACKUP_LAST_SUCCESS_EPOCH_MILLIS)
        if (settings.autoBackupLastError.isBlank()) {
            preferences.remove(Keys.AUTO_BACKUP_LAST_ERROR)
        } else {
            preferences[Keys.AUTO_BACKUP_LAST_ERROR] =
                settings.autoBackupLastError.take(200)
        }
    }

    private fun safeWorkdays(workdays: Set<DayOfWeek>): Set<DayOfWeek> =
        workdays.takeIf(Set<DayOfWeek>::isNotEmpty) ?: UserSettings().workdays

    private fun normalizeHolidayPay(settings: HolidayPaySettings): HolidayPaySettings =
        settings.copy(
            multiplierBp = settings.multiplierBp.coerceIn(
                HolidayPaySettings.MIN_MULTIPLIER_BP,
                HolidayPaySettings.MAX_MULTIPLIER_BP,
            ),
            dates = settings.dates
                .sorted()
                .take(HolidayPaySettings.MAX_DATES)
                .toSet(),
        )

    /**
     * Appearance and experiments are app-wide. Work-specific values stay in
     * each profile, while these keys are shared by every profile.
     */
    private fun UserSettings.withGlobalAppPreferences(
        preferences: Preferences,
    ): UserSettings = copy(
        reduceMotion = preferences[Keys.REDUCE_MOTION] ?: reduceMotion,
        themeMode = ThemeMode.fromStored(preferences[Keys.THEME_MODE]),
        dynamicColorEnabled =
            preferences[Keys.DYNAMIC_COLOR_ENABLED] ?: dynamicColorEnabled,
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
        recordTemplatesEnabled =
            preferences[Keys.RECORD_TEMPLATES_ENABLED]
                ?: recordTemplatesEnabled,
        shiftTemplateApplyEnabled =
            preferences[Keys.SHIFT_TEMPLATE_APPLY_ENABLED]
                ?: shiftTemplateApplyEnabled,
        autoBackupEnabled =
            preferences[Keys.AUTO_BACKUP_ENABLED] ?: autoBackupEnabled,
        autoBackupDirectoryUri =
            preferences[Keys.AUTO_BACKUP_DIRECTORY_URI]
                ?: autoBackupDirectoryUri,
        autoBackupIntervalDays =
            (preferences[Keys.AUTO_BACKUP_INTERVAL_DAYS]
                ?: autoBackupIntervalDays).coerceIn(1, 90),
        autoBackupRetentionCount =
            (preferences[Keys.AUTO_BACKUP_RETENTION_COUNT]
                ?: autoBackupRetentionCount).coerceIn(2, 30),
        autoBackupLastSuccessEpochMillis =
            preferences[Keys.AUTO_BACKUP_LAST_SUCCESS_EPOCH_MILLIS]
                ?: autoBackupLastSuccessEpochMillis,
        autoBackupLastError =
            preferences[Keys.AUTO_BACKUP_LAST_ERROR]
                ?: autoBackupLastError,
    )

    private fun writeGlobalAppPreferences(
        preferences: MutablePreferences,
        settings: UserSettings,
    ) {
        preferences[Keys.REDUCE_MOTION] = settings.reduceMotion
        preferences[Keys.THEME_MODE] = settings.themeMode.name
        preferences[Keys.DYNAMIC_COLOR_ENABLED] = settings.dynamicColorEnabled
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
        preferences[Keys.RECORD_TEMPLATES_ENABLED] =
            settings.recordTemplatesEnabled
        preferences[Keys.SHIFT_TEMPLATE_APPLY_ENABLED] =
            settings.shiftTemplateApplyEnabled
        preferences[Keys.AUTO_BACKUP_ENABLED] = settings.autoBackupEnabled
        if (settings.autoBackupDirectoryUri.isBlank()) {
            preferences.remove(Keys.AUTO_BACKUP_DIRECTORY_URI)
        } else {
            preferences[Keys.AUTO_BACKUP_DIRECTORY_URI] =
                settings.autoBackupDirectoryUri.take(2_048)
        }
        preferences[Keys.AUTO_BACKUP_INTERVAL_DAYS] =
            settings.autoBackupIntervalDays.coerceIn(1, 90)
        preferences[Keys.AUTO_BACKUP_RETENTION_COUNT] =
            settings.autoBackupRetentionCount.coerceIn(2, 30)
        settings.autoBackupLastSuccessEpochMillis?.let {
            preferences[Keys.AUTO_BACKUP_LAST_SUCCESS_EPOCH_MILLIS] = it
        } ?: preferences.remove(Keys.AUTO_BACKUP_LAST_SUCCESS_EPOCH_MILLIS)
        if (settings.autoBackupLastError.isBlank()) {
            preferences.remove(Keys.AUTO_BACKUP_LAST_ERROR)
        } else {
            preferences[Keys.AUTO_BACKUP_LAST_ERROR] =
                settings.autoBackupLastError.take(200)
        }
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
        val WEEKLY_SALARY_CENTS = intPreferencesKey("weekly_salary_cents")
        val DAILY_SALARY_CENTS = intPreferencesKey("daily_salary_cents")
        val WEEK_STARTS_ON = intPreferencesKey("week_starts_on")
        val WORKDAY_OVERTIME_MULTIPLIER_BP =
            intPreferencesKey("workday_overtime_multiplier_bp")
        val OFFDAY_OVERTIME_MULTIPLIER_BP =
            intPreferencesKey("offday_overtime_multiplier_bp")
        val WORKDAY_OVERTIME_HOURLY_RATE_CENTS =
            intPreferencesKey("workday_overtime_hourly_rate_cents")
        val OFFDAY_OVERTIME_HOURLY_RATE_CENTS =
            intPreferencesKey("offday_overtime_hourly_rate_cents")
        val SPLIT_SHIFT_RATES_ENABLED =
            booleanPreferencesKey("split_shift_rates_enabled")
        val DAY_SHIFT_HOURLY_RATE_CENTS =
            intPreferencesKey("day_shift_hourly_rate_cents")
        val NIGHT_SHIFT_HOURLY_RATE_CENTS =
            intPreferencesKey("night_shift_hourly_rate_cents")
        val OVERTIME_MODE = stringPreferencesKey("overtime_mode")
        val OVERTIME_CYCLE_THRESHOLD_MINUTES =
            intPreferencesKey("overtime_cycle_threshold_minutes")
        val OVERTIME_REST_DAYS_COUNT_TOWARD_THRESHOLD =
            booleanPreferencesKey("overtime_rest_days_count_toward_threshold")
        val HOLIDAY_PAY_ENABLED = booleanPreferencesKey("holiday_pay_enabled")
        val HOLIDAY_PAY_MULTIPLIER_BP =
            intPreferencesKey("holiday_pay_multiplier_bp")
        val HOLIDAY_PAY_DATES = stringPreferencesKey("holiday_pay_dates")
        val FIXED_ALLOWANCE_CENTS = intPreferencesKey("fixed_allowance_cents")
        val ATTENDANCE_BONUS_CENTS = intPreferencesKey("attendance_bonus_cents")
        val MEAL_ALLOWANCE_CENTS = intPreferencesKey("meal_allowance_cents")
        val TRANSPORT_ALLOWANCE_CENTS = intPreferencesKey("transport_allowance_cents")
        val DEDUCTION_CENTS = intPreferencesKey("deduction_cents")
        val CUSTOM_INCOME_RULES = stringPreferencesKey("custom_income_rules")
        val MONTHLY_INCOME_TARGET_CENTS =
            intPreferencesKey("monthly_income_target_cents")
        val MONTHLY_TARGET_MINUTES = intPreferencesKey("monthly_target_minutes")
        val GOAL_PERIOD_MODE = stringPreferencesKey("goal_period_mode")
        val PAY_CYCLE_START_DAY = intPreferencesKey("pay_cycle_start_day")
        val PAY_CYCLE_END_DAY = intPreferencesKey("pay_cycle_end_day")
        val DEFAULT_TIME_ENTRY_MODE = stringPreferencesKey("default_time_entry_mode")
        val TIME_ROUNDING_MINUTES = intPreferencesKey("time_rounding_minutes")
        val DAY_EDITOR_PRESENTATION = stringPreferencesKey("day_editor_presentation")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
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
        val RECORD_TEMPLATES_ENABLED =
            booleanPreferencesKey("record_templates_enabled")
        val SHIFT_TEMPLATE_APPLY_ENABLED =
            booleanPreferencesKey("shift_template_apply_enabled")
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
        val PAYROLL_SETTLEMENTS = stringPreferencesKey("payroll_settlements")
        val RECORD_TEMPLATES = stringPreferencesKey("record_templates")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_DIRECTORY_URI =
            stringPreferencesKey("auto_backup_directory_uri")
        val AUTO_BACKUP_INTERVAL_DAYS =
            intPreferencesKey("auto_backup_interval_days")
        val AUTO_BACKUP_RETENTION_COUNT =
            intPreferencesKey("auto_backup_retention_count")
        val AUTO_BACKUP_LAST_SUCCESS_EPOCH_MILLIS =
            longPreferencesKey("auto_backup_last_success_epoch_millis")
        val AUTO_BACKUP_LAST_ERROR =
            stringPreferencesKey("auto_backup_last_error")

        fun profileSettings(profileId: String) =
            stringPreferencesKey("$PROFILE_SETTINGS_PREFIX$profileId")
    }
}
