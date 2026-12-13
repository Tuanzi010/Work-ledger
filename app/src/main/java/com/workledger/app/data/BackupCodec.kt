package com.workledger.app.data

import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.DefaultShiftTemplates
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.CalendarOverrideType
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.CloseoutCheckItem
import com.workledger.app.domain.CloseoutStatus
import com.workledger.app.domain.CustomIncomeCadence
import com.workledger.app.domain.CustomIncomeRule
import com.workledger.app.domain.CycleCloseout
import com.workledger.app.domain.HolidaySource
import com.workledger.app.domain.GoalPeriodMode
import com.workledger.app.domain.HolidayPaySettings
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.IncomeAdjustment
import com.workledger.app.domain.IncomeAdjustmentType
import com.workledger.app.domain.LeavePortion
import com.workledger.app.domain.LeaveType
import com.workledger.app.domain.LiquidGlassIntensity
import com.workledger.app.domain.OvertimeMode
import com.workledger.app.domain.PayrollSettlement
import com.workledger.app.domain.PayrollSettlementLine
import com.workledger.app.domain.PayrollSettlementLineCategory
import com.workledger.app.domain.RecordTemplate
import com.workledger.app.domain.RotationSlot
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.SurfaceOpacity
import com.workledger.app.domain.ThemeMode
import com.workledger.app.domain.TimeEntryMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.domain.WorkProfile
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

data class ProfileBackup(
    val profile: WorkProfile,
    val settings: UserSettings,
)

data class WorkLedgerBackup(
    val appVersion: String,
    val exportedAt: String,
    val records: List<WorkDay>,
    val shiftTemplates: List<ShiftTemplate>,
    val settings: UserSettings,
    val calendarOverrides: List<CalendarOverride> = emptyList(),
    val holidayEntries: List<ChinaHoliday> = emptyList(),
    val profiles: List<ProfileBackup> = emptyList(),
    val activeProfileId: String = DEFAULT_PROFILE_ID,
    val incomeAdjustments: List<IncomeAdjustment> = emptyList(),
    val closeouts: List<CycleCloseout> = emptyList(),
    val schemaVersion: Int = BackupCodec.SCHEMA_VERSION,
    val backupScope: BackupScope = BackupScope.FULL,
    val integrity: BackupIntegrity? = null,
    /**
     * 恢复这份备份时会被静默重置为默认值的设置项。
     *
     * 旧版本备份缺少后来新增的字段，decode 只能回落默认值；这里逐项列出，
     * 让恢复预览能明确告知用户，而不是只显示“设置 N 类”。
     */
    val defaultedFields: List<String> = emptyList(),
)

data class BackupIntegrity(
    val recordCount: Int,
    val templateCount: Int,
    val overrideCount: Int,
    val holidayCount: Int,
    val adjustmentCount: Int,
    val profileCount: Int,
    val closeoutCount: Int = 0,
)

data class StoredLedgerData(
    val records: List<WorkDay>,
    val shiftTemplates: List<ShiftTemplate>,
    val calendarOverrides: List<CalendarOverride> = emptyList(),
    val holidayEntries: List<ChinaHoliday> = emptyList(),
    val profiles: List<WorkProfile> = emptyList(),
    val incomeAdjustments: List<IncomeAdjustment> = emptyList(),
    val closeouts: List<CycleCloseout> = emptyList(),
)

class BackupFormatException(message: String) : IllegalArgumentException(message)

object BackupCodec {
    const val FORMAT = "work-ledger-backup"
    const val SCHEMA_VERSION = 10

    /** 旧版缺少的日历或编辑器设置按安全默认值读取。 */
    val SUPPORTED_SCHEMA_VERSIONS = setOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)

    /**
     * 缺失后会静默回落默认值的可选设置项：键 → 用户可读名称。
     *
     * 只收录「缺失即取默认值」且默认值会让用户配置丢失的项。
     * 必填键（workdays、payCycleStartDay 等）缺失会直接抛异常，不在此列。
     */
    private val OPTIONAL_SETTINGS_FIELDS = listOf(
        "reduceMotion" to "减弱动效",
        "dynamicColorEnabled" to "动态配色",
        "liquidGlassEnabled" to "液态玻璃",
        "miuixExperimentalEnabled" to "Miuix 实验界面",
        "recordTemplatesEnabled" to "记录模板",
        "shiftTemplateApplyEnabled" to "套用班次模板",
        "endOfDayReminderEnabled" to "下班提醒",
        "endOfDayReminderMinuteOfDay" to "下班提醒时间",
        "reminderWorkdaysOnly" to "仅工作日提醒",
        "monthEndReminderEnabled" to "周期结束提醒",
        "backupReminderEnabled" to "备份提醒",
        "backupReminderIntervalDays" to "备份提醒间隔",
        "autoBackupEnabled" to "自动备份",
        "autoBackupDirectoryUri" to "自动备份目录",
        "autoBackupIntervalDays" to "自动备份间隔",
        "autoBackupRetentionCount" to "自动备份保留份数",
        "dailySalaryCents" to "日薪",
        "weeklySalaryCents" to "周薪",
        "weekStartsOn" to "周起始日",
        "rotationSequence" to "轮班计划",
        "goalPeriodMode" to "目标周期口径",
        "overtimeMode" to "加班口径",
        "overtimeCycleThresholdMinutes" to "加班周期阈值",
        "overtimeRestDaysCountTowardThreshold" to "休息日计入加班阈值",
        "splitShiftRatesEnabled" to "分班次工价",
        "dayShiftHourlyRateCents" to "白班工价",
        "nightShiftHourlyRateCents" to "夜班工价",
        "recordTemplates" to "记录模板数据",
        "payrollSettlements" to "工资结算记录",
        "customIncomeRules" to "自定义津贴与扣款",
    )
    const val MAX_BACKUP_CHARS = 8 * 1024 * 1024

    fun encode(backup: WorkLedgerBackup): String {
        val root = JSONObject()
            .put("format", FORMAT)
            .put("schemaVersion", SCHEMA_VERSION)
            .put("appVersion", backup.appVersion)
            .put("exportedAt", backup.exportedAt)
            .put("backupScope", backup.backupScope.name)
            .put("settings", settingsToJson(backup.settings))
            .put(
                "shiftTemplates",
                JSONArray().apply {
                    backup.shiftTemplates
                        .sortedWith(
                            compareBy<ShiftTemplate> { it.sortOrder }
                                .thenBy { it.createdAt },
                        )
                        .forEach { template -> put(templateToJson(template)) }
                },
            )
            .put(
                "records",
                JSONArray().apply {
                    backup.records.sortedBy(WorkDay::date).forEach { day ->
                        put(recordToJson(day))
                    }
                },
            )
            .put(
                "calendarOverrides",
                JSONArray().apply {
                    backup.calendarOverrides.sortedBy { it.date }.forEach { override ->
                        put(overrideToJson(override))
                    }
                },
            )
            .put(
                "holidayEntries",
                JSONArray().apply {
                    backup.holidayEntries.sortedBy { it.start }.forEach { holiday ->
                        put(holidayToJson(holiday))
                    }
                },
            )
            .put(
                "profiles",
                JSONArray().apply {
                    backup.profiles
                        .sortedWith(
                            compareBy<ProfileBackup> { it.profile.sortOrder }
                                .thenBy { it.profile.createdAt },
                        )
                        .forEach { profileBackup ->
                            put(profileBackupToJson(profileBackup))
                        }
                },
            )
            .put("activeProfileId", backup.activeProfileId)
            .put(
                "incomeAdjustments",
                JSONArray().apply {
                    backup.incomeAdjustments
                        .sortedWith(
                            compareBy<IncomeAdjustment> { it.cycleStart }
                                .thenBy { it.createdAt },
                        )
                        .forEach { adjustment ->
                            put(adjustmentToJson(adjustment))
                        }
                },
            )
            .put(
                "closeouts",
                JSONArray().apply {
                    backup.closeouts
                        .sortedWith(
                            compareBy<CycleCloseout> { it.cycleStart }
                                .thenBy { it.version },
                        )
                        .forEach { closeout ->
                            put(closeoutToJson(closeout))
                        }
                },
            )
            .put(
                "integrity",
                JSONObject()
                    .put("records", backup.records.size)
                    .put("templates", backup.shiftTemplates.size)
                    .put("overrides", backup.calendarOverrides.size)
                    .put("holidays", backup.holidayEntries.size)
                    .put("adjustments", backup.incomeAdjustments.size)
                    .put("profiles", backup.profiles.size)
                    .put("closeouts", backup.closeouts.size),
            )
        return root.toString(2)
    }

    fun decode(text: String): WorkLedgerBackup {
        if (text.isBlank()) {
            throw BackupFormatException("备份文件为空")
        }
        if (text.length > MAX_BACKUP_CHARS) {
            throw BackupFormatException("备份文件超过 8 MB")
        }

        return try {
            decodeInternal(JSONObject(text))
        } catch (error: BackupFormatException) {
            throw error
        } catch (_: Exception) {
            throw BackupFormatException("备份文件结构不完整或内容已损坏")
        }
    }

    private fun decodeInternal(root: JSONObject): WorkLedgerBackup {
        if (root.optString("format") != FORMAT) {
            throw BackupFormatException("这不是记一笔的完整备份文件")
        }
        val schemaVersion = root.optInt("schemaVersion", -1)
        if (schemaVersion !in SUPPORTED_SCHEMA_VERSIONS) {
            throw BackupFormatException("暂不支持这个备份格式版本")
        }
        val appVersion = root.requiredString("appVersion").also {
            if (it.length > 40) throw BackupFormatException("备份版本信息无效")
        }
        val backupScope = root.optString("backupScope", BackupScope.FULL.name)
            .let { stored ->
                BackupScope.entries.firstOrNull { it.name == stored }
                    ?: throw BackupFormatException("备份范围无效")
            }
        val exportedAt = root.requiredString("exportedAt")
        runCatching { Instant.parse(exportedAt) }
            .getOrElse { throw BackupFormatException("备份时间格式无效") }

        val settingsJson = root.requiredObject("settings")
        val settings = settingsFromJson(settingsJson)
        val defaultedFields = buildList {
            addAll(missingSettingsFields(settingsJson))
            if (!root.has("calendarOverrides")) add("自定义日历标记")
            if (!root.has("holidayEntries")) add("节假日数据")
            if (!root.has("incomeAdjustments")) add("一次性收入调整")
            if (!root.has("closeouts")) add("工资结算记录")
        }
        val profilesJson = root.optJSONArray("profiles")
        val profileBackups = if (profilesJson == null || profilesJson.length() == 0) {
            listOf(ProfileBackup(WorkProfile(), settings))
        } else {
            if (profilesJson.length() > 12) {
                throw BackupFormatException("备份中的工作档案过多")
            }
            buildList {
                for (index in 0 until profilesJson.length()) {
                    add(
                        profileBackupFromJson(
                            profilesJson.requiredObject(index, "工作档案"),
                        ),
                    )
                }
            }
        }
        val profileIds = profileBackups.map { it.profile.id }.toSet()
        if (profileIds.size != profileBackups.size) {
            throw BackupFormatException("备份中存在重复的工作档案")
        }
        if (DEFAULT_PROFILE_ID !in profileIds) {
            throw BackupFormatException("备份缺少默认工作档案")
        }

        val templatesJson = root.requiredArray("shiftTemplates")
        if (templatesJson.length() > 500) {
            throw BackupFormatException("备份中的班次模板过多")
        }
        val parsedTemplates = buildList {
            for (index in 0 until templatesJson.length()) {
                add(templateFromJson(templatesJson.requiredObject(index, "班次模板")))
            }
        }
        if (parsedTemplates.any { it.profileId !in profileIds }) {
            throw BackupFormatException("备份中的班次模板引用了不存在的工作档案")
        }
        val duplicateTemplateId = parsedTemplates
            .groupingBy { template -> template.profileId to template.id }
            .eachCount()
            .entries
            .firstOrNull { it.value > 1 }
        if (duplicateTemplateId != null) {
            throw BackupFormatException(
                "备份中存在重复班次“${duplicateTemplateId.key.second}”",
            )
        }
        val templates = ensureBuiltInsForProfiles(parsedTemplates, profileIds).also {
            profileBackups.forEach { profileBackup ->
                val ids = it
                    .filter { template -> template.profileId == profileBackup.profile.id }
                    .map(ShiftTemplate::id)
                    .toSet()
                validateSettingsReferences(profileBackup.settings, ids)
            }
        }

        val recordsJson = root.requiredArray("records")
        if (recordsJson.length() > 100_000) {
            throw BackupFormatException("备份中的工时记录过多")
        }
        val parsedRecords = buildList {
            for (index in 0 until recordsJson.length()) {
                add(recordFromJson(recordsJson.requiredObject(index, "工时记录")))
            }
        }
        val unknownRecordProfile = parsedRecords.firstOrNull {
            it.profileId !in profileIds
        }
        if (unknownRecordProfile != null) {
            throw BackupFormatException("备份中的工时记录引用了不存在的工作档案")
        }
        val duplicateDate = parsedRecords
            .groupingBy { day -> day.profileId to day.date }
            .eachCount()
            .entries
            .firstOrNull { it.value > 1 }
        if (duplicateDate != null) {
            throw BackupFormatException(
                "备份中 ${duplicateDate.key.second} 存在重复记录",
            )
        }

        // v1 备份不含以下小节，缺省即空列表，旧文件继续可导入。
        val overridesJson = root.optJSONArray("calendarOverrides") ?: JSONArray()
        if (overridesJson.length() > 3_000) {
            throw BackupFormatException("备份中的自定义日历过多")
        }
        val parsedOverrides = buildList {
            for (index in 0 until overridesJson.length()) {
                add(
                    overrideFromJson(
                        overridesJson.requiredObject(index, "自定义日历"),
                    ),
                )
            }
        }
        val duplicateOverride = parsedOverrides
            .groupingBy { it.date }
            .eachCount()
            .entries
            .firstOrNull { it.value > 1 }
        if (duplicateOverride != null) {
            throw BackupFormatException("备份中 ${duplicateOverride.key} 有重复的自定义日历标记")
        }

        val holidaysJson = root.optJSONArray("holidayEntries") ?: JSONArray()
        if (holidaysJson.length() > 400) {
            throw BackupFormatException("备份中的节假日数据过多")
        }
        val parsedHolidays = buildList {
            for (index in 0 until holidaysJson.length()) {
                add(
                    holidayFromJson(
                        holidaysJson.requiredObject(index, "节假日数据"),
                    ),
                )
            }
        }

        val adjustmentsJson = root.optJSONArray("incomeAdjustments") ?: JSONArray()
        if (adjustmentsJson.length() > 20_000) {
            throw BackupFormatException("备份中的一次性收入调整过多")
        }
        val parsedAdjustments = buildList {
            for (index in 0 until adjustmentsJson.length()) {
                add(
                    adjustmentFromJson(
                        adjustmentsJson.requiredObject(index, "一次性收入调整"),
                        profileIds,
                    ),
                )
            }
        }
        val duplicateAdjustmentId = parsedAdjustments
            .filter { it.id > 0 }
            .groupingBy(IncomeAdjustment::id)
            .eachCount()
            .entries
            .firstOrNull { it.value > 1 }
        if (duplicateAdjustmentId != null) {
            throw BackupFormatException("备份中存在重复的一次性收入调整")
        }

        val closeoutsJson = root.optJSONArray("closeouts") ?: JSONArray()
        if (closeoutsJson.length() > 10_000) {
            throw BackupFormatException("备份中的工资结算记录过多")
        }
        val parsedCloseouts = buildList {
            for (index in 0 until closeoutsJson.length()) {
                add(
                    closeoutFromJson(
                        closeoutsJson.requiredObject(index, "工资结算记录"),
                        profileIds,
                    ),
                )
            }
        }
        val duplicateCloseoutVersion = parsedCloseouts
            .groupingBy {
                Triple(it.profileId, it.cycleStart, it.version)
            }
            .eachCount()
            .entries
            .firstOrNull { it.value > 1 }
        if (duplicateCloseoutVersion != null) {
            throw BackupFormatException("备份中存在重复的工资结算版本")
        }

        val integrity = root.optJSONObject("integrity")?.let { json ->
            BackupIntegrity(
                recordCount = json.optInt("records", -1),
                templateCount = json.optInt("templates", -1),
                overrideCount = json.optInt("overrides", -1),
                holidayCount = json.optInt("holidays", -1),
                adjustmentCount = json.optInt("adjustments", -1),
                profileCount = json.optInt("profiles", -1),
                closeoutCount = json.optInt("closeouts", 0),
            )
        }
        if (integrity != null) {
            val countsMatch =
                integrity.recordCount == (root.optJSONArray("records")?.length() ?: 0) &&
                    integrity.templateCount ==
                    (root.optJSONArray("shiftTemplates")?.length() ?: 0) &&
                    integrity.overrideCount ==
                    (root.optJSONArray("calendarOverrides")?.length() ?: 0) &&
                    integrity.holidayCount ==
                    (root.optJSONArray("holidayEntries")?.length() ?: 0) &&
                    integrity.adjustmentCount ==
                    (root.optJSONArray("incomeAdjustments")?.length() ?: 0) &&
                    integrity.profileCount ==
                    (root.optJSONArray("profiles")?.length() ?: 0) &&
                    integrity.closeoutCount ==
                    (root.optJSONArray("closeouts")?.length() ?: 0)
            if (!countsMatch) {
                throw BackupFormatException("备份完整性校验失败，文件可能已损坏")
            }
        }

        return WorkLedgerBackup(
            appVersion = appVersion,
            exportedAt = exportedAt,
            records = parsedRecords.sortedBy(WorkDay::date),
            shiftTemplates = templates,
            settings = settings,
            calendarOverrides = parsedOverrides.sortedBy { it.date },
            holidayEntries = parsedHolidays.sortedBy { it.start },
            profiles = profileBackups.sortedWith(
                compareBy<ProfileBackup> { it.profile.sortOrder }
                    .thenBy { it.profile.createdAt },
            ),
            activeProfileId = root.optString("activeProfileId", DEFAULT_PROFILE_ID)
                .takeIf(profileIds::contains)
                ?: DEFAULT_PROFILE_ID,
            incomeAdjustments = parsedAdjustments.sortedWith(
                compareBy<IncomeAdjustment> { it.cycleStart }
                    .thenBy { it.createdAt },
            ),
            closeouts = parsedCloseouts.sortedWith(
                compareBy<CycleCloseout> { it.cycleStart }
                    .thenBy { it.version },
            ),
            schemaVersion = schemaVersion,
            backupScope = backupScope,
            integrity = integrity,
            defaultedFields = defaultedFields,
        )
    }

    internal fun settingsToJson(settings: UserSettings): JSONObject = JSONObject()
        .put("onboardingComplete", settings.onboardingComplete)
        .put("standardMinutes", settings.standardMinutes)
        .put(
            "workdays",
            JSONArray(settings.workdays.map(DayOfWeek::getValue).sorted()),
        )
        .put("defaultShift", settings.defaultShift.name)
        .put("incomeMode", settings.incomeMode.name)
        .put("hourlyRateCents", settings.hourlyRateCents)
        .put("dailySalaryCents", settings.dailySalaryCents)
        .put("monthlySalaryCents", settings.monthlySalaryCents)
        .put("weeklySalaryCents", settings.weeklySalaryCents)
        .put("weekStartsOn", settings.weekStartsOn.value)
        .put("workdayOvertimeMultiplierBp", settings.workdayOvertimeMultiplierBp)
        .put("offdayOvertimeMultiplierBp", settings.offdayOvertimeMultiplierBp)
        .put(
            "workdayOvertimeHourlyRateCents",
            settings.workdayOvertimeHourlyRateCents,
        )
        .put(
            "offdayOvertimeHourlyRateCents",
            settings.offdayOvertimeHourlyRateCents,
        )
        .put("splitShiftRatesEnabled", settings.splitShiftRatesEnabled)
        .put("dayShiftHourlyRateCents", settings.dayShiftHourlyRateCents)
        .put("nightShiftHourlyRateCents", settings.nightShiftHourlyRateCents)
        .put("overtimeMode", settings.overtimeMode.name)
        .put(
            "overtimeCycleThresholdMinutes",
            settings.overtimeCycleThresholdMinutes,
        )
        .put(
            "overtimeRestDaysCountTowardThreshold",
            settings.overtimeRestDaysCountTowardThreshold,
        )
        .put("holidayPay", holidayPayToJson(settings.holidayPay))
        .put("fixedAllowanceCents", settings.fixedAllowanceCents)
        .put("attendanceBonusCents", settings.attendanceBonusCents)
        .put("mealAllowanceCents", settings.mealAllowanceCents)
        .put("transportAllowanceCents", settings.transportAllowanceCents)
        .put("deductionCents", settings.deductionCents)
        .put(
            "customIncomeRules",
            customIncomeRulesToJson(settings.customIncomeRules),
        )
        .put("monthlyIncomeTargetCents", settings.monthlyIncomeTargetCents)
        .put("monthlyTargetMinutes", settings.monthlyTargetMinutes)
        .put("goalPeriodMode", settings.goalPeriodMode.name)
        .put("payCycleStartDay", settings.payCycleStartDay)
        .put("payCycleEndDay", settings.payCycleEndDay)
        .put("defaultTimeEntryMode", settings.defaultTimeEntryMode.name)
        .put("timeRoundingMinutes", settings.timeRoundingMinutes)
        .put("dayEditorPresentation", settings.dayEditorPresentation.name)
        .put("reduceMotion", settings.reduceMotion)
        .put("themeMode", settings.themeMode.name)
        .put("dynamicColorEnabled", settings.dynamicColorEnabled)
        .put("liquidGlassEnabled", settings.liquidGlassEnabled)
        .put(
            "topBarBackgroundOpacityPercent",
            settings.topBarBackgroundOpacityPercent,
        )
        .put(
            "bottomBarBackgroundOpacityPercent",
            settings.bottomBarBackgroundOpacityPercent,
        )
        .put(
            "sheetBackgroundOpacityPercent",
            settings.sheetBackgroundOpacityPercent,
        )
        .put(
            "liquidGlassIntensityPercent",
            settings.liquidGlassIntensityPercent,
        )
        // Keep the v1.0.10 aliases so older versions can still read the
        // migrated base-surface values from a newer backup.
        .put(
            "liquidGlassTopOpacityPercent",
            settings.topBarBackgroundOpacityPercent,
        )
        .put(
            "liquidGlassBottomOpacityPercent",
            settings.bottomBarBackgroundOpacityPercent,
        )
        .put("miuixExperimentalEnabled", settings.miuixExperimentalEnabled)
        .put("recordTemplatesEnabled", settings.recordTemplatesEnabled)
        .put("shiftTemplateApplyEnabled", settings.shiftTemplateApplyEnabled)
        .put("endOfDayReminderEnabled", settings.endOfDayReminderEnabled)
        .put(
            "endOfDayReminderMinuteOfDay",
            settings.endOfDayReminderMinuteOfDay,
        )
        .put("reminderWorkdaysOnly", settings.reminderWorkdaysOnly)
        .put("monthEndReminderEnabled", settings.monthEndReminderEnabled)
        .put("backupReminderEnabled", settings.backupReminderEnabled)
        .put("backupReminderIntervalDays", settings.backupReminderIntervalDays)
        .put(
            "backupReminderAnchorEpochDay",
            settings.backupReminderAnchorEpochDay ?: JSONObject.NULL,
        )
        .put("rotationSequence", JSONArray(settings.rotationSequence))
        .put(
            "rotationAnchorDate",
            settings.rotationAnchorDate?.toString() ?: JSONObject.NULL,
        )
        .put(
            "payrollSettlements",
            payrollSettlementsToJson(settings.payrollSettlements),
        )
        .put(
            "recordTemplates",
            recordTemplatesToJson(settings.recordTemplates),
        )
        .put("autoBackupEnabled", settings.autoBackupEnabled)
        .put("autoBackupDirectoryUri", settings.autoBackupDirectoryUri)
        .put("autoBackupIntervalDays", settings.autoBackupIntervalDays)
        .put("autoBackupRetentionCount", settings.autoBackupRetentionCount)
        .put(
            "autoBackupLastSuccessEpochMillis",
            settings.autoBackupLastSuccessEpochMillis ?: JSONObject.NULL,
        )
        .put("autoBackupLastError", settings.autoBackupLastError)

    private fun holidayPayToJson(settings: HolidayPaySettings): JSONObject =
        JSONObject()
            .put("enabled", settings.enabled)
            .put("multiplierBp", settings.multiplierBp)
            .put(
                "dates",
                JSONArray(settings.dates.sorted().map(LocalDate::toString)),
            )

    private fun holidayPayFromJson(json: JSONObject?): HolidayPaySettings {
        if (json == null) return HolidayPaySettings()
        val datesJson = json.optJSONArray("dates") ?: JSONArray()
        if (datesJson.length() > HolidayPaySettings.MAX_DATES) {
            throw BackupFormatException("备份中的法定节假日日期过多")
        }
        val dates = buildSet {
            for (index in 0 until datesJson.length()) {
                val stored = datesJson.optString(index)
                add(
                    runCatching { LocalDate.parse(stored) }
                        .getOrElse {
                            throw BackupFormatException("备份中的法定节假日日期无效")
                        },
                )
            }
        }
        return HolidayPaySettings(
            enabled = json.optBoolean("enabled", false),
            multiplierBp = json.optInt(
                "multiplierBp",
                HolidayPaySettings.DEFAULT_MULTIPLIER_BP,
            ),
            dates = dates,
        )
    }

    /**
     * 列出这份备份的 settings 里缺失、因而会被回落成默认值的字段。
     *
     * 旧版本备份没有后来新增的键，settingsFromJson 只能静默取默认值。
     * 这里把缺失项收集成可读清单，交给恢复预览页明确告知用户。
     */
    internal fun missingSettingsFields(json: JSONObject): List<String> =
        OPTIONAL_SETTINGS_FIELDS
            .filterNot { (key, _) -> json.has(key) && !json.isNull(key) }
            .map { (_, label) -> label }

    internal fun settingsFromJson(json: JSONObject): UserSettings {
        val workdaysJson = json.requiredArray("workdays")
        val workdays = buildSet {
            for (index in 0 until workdaysJson.length()) {
                val value = workdaysJson.optInt(index, -1)
                val day = DayOfWeek.values().firstOrNull { it.value == value }
                    ?: throw BackupFormatException("备份中的工作日设置无效")
                add(day)
            }
        }
        if (workdays.isEmpty()) {
            throw BackupFormatException("备份中的工作日不能为空")
        }

        val rotationJson = json.requiredArray("rotationSequence")
        if (rotationJson.length() > 60) {
            throw BackupFormatException("备份中的轮班周期最多 60 项")
        }
        val rotation = buildList {
            for (index in 0 until rotationJson.length()) {
                val encoded = rotationJson.optString(index)
                RotationSlot.decode(encoded)
                    ?: throw BackupFormatException("备份中的轮班项目无效")
                add(encoded)
            }
        }
        val anchorText = json.nullableString("rotationAnchorDate")
        val anchor = anchorText?.let { stored ->
            runCatching { LocalDate.parse(stored) }
                .getOrElse { throw BackupFormatException("轮班开始日期无效") }
        }
        if (rotation.isNotEmpty() && anchor == null) {
            throw BackupFormatException("轮班周期缺少开始日期")
        }
        if (rotation.isEmpty() && anchor != null) {
            throw BackupFormatException("轮班开始日期缺少轮班项目")
        }
        val dayEditorPresentation = json.nullableString("dayEditorPresentation")
            ?.let { stored ->
                DayEditorPresentation.values().firstOrNull { it.name == stored }
                    ?: throw BackupFormatException("备份中的记一笔面板设置无效")
            }
            ?: DayEditorPresentation.HALF
        val customIncomeRules = customIncomeRulesFromJson(
            json.optJSONArray("customIncomeRules") ?: JSONArray(),
        )

        val settings = UserSettings(
            onboardingComplete = json.requiredBoolean("onboardingComplete"),
            standardMinutes = json.requiredInt("standardMinutes"),
            workdays = workdays,
            defaultShift = json.requiredEnum("defaultShift"),
            incomeMode = json.requiredEnum("incomeMode"),
            hourlyRateCents = json.requiredInt("hourlyRateCents"),
            dailySalaryCents = json.optInt("dailySalaryCents", 0),
            monthlySalaryCents = json.requiredInt("monthlySalaryCents"),
            weeklySalaryCents = json.optInt("weeklySalaryCents", 0),
            weekStartsOn = json.optInt("weekStartsOn", DayOfWeek.MONDAY.value)
                .takeIf { it in 1..7 }
                ?.let { value ->
                    DayOfWeek.entries.firstOrNull { it.value == value }
                }
                ?: DayOfWeek.MONDAY,
            workdayOvertimeMultiplierBp =
                json.requiredInt("workdayOvertimeMultiplierBp"),
            offdayOvertimeMultiplierBp =
                json.requiredInt("offdayOvertimeMultiplierBp"),
            workdayOvertimeHourlyRateCents =
                json.optInt("workdayOvertimeHourlyRateCents", 0),
            offdayOvertimeHourlyRateCents =
                json.optInt("offdayOvertimeHourlyRateCents", 0),
            splitShiftRatesEnabled =
                json.optBoolean("splitShiftRatesEnabled", false),
            dayShiftHourlyRateCents =
                json.optInt("dayShiftHourlyRateCents", 0),
            nightShiftHourlyRateCents =
                json.optInt("nightShiftHourlyRateCents", 0),
            overtimeMode = OvertimeMode.fromStored(json.optString("overtimeMode")),
            overtimeCycleThresholdMinutes =
                json.optInt("overtimeCycleThresholdMinutes", 0),
            overtimeRestDaysCountTowardThreshold = json.optBoolean(
                "overtimeRestDaysCountTowardThreshold",
                false,
            ),
            holidayPay = holidayPayFromJson(json.optJSONObject("holidayPay")),
            fixedAllowanceCents = json.requiredInt("fixedAllowanceCents"),
            attendanceBonusCents = json.requiredInt("attendanceBonusCents"),
            mealAllowanceCents = json.requiredInt("mealAllowanceCents"),
            transportAllowanceCents = json.requiredInt("transportAllowanceCents"),
            deductionCents = json.requiredInt("deductionCents"),
            customIncomeRules = customIncomeRules,
            monthlyIncomeTargetCents = json.requiredInt("monthlyIncomeTargetCents"),
            monthlyTargetMinutes = json.requiredInt("monthlyTargetMinutes"),
            goalPeriodMode = GoalPeriodMode.fromStored(
                json.optString("goalPeriodMode"),
            ),
            payCycleStartDay = json.requiredInt("payCycleStartDay"),
            payCycleEndDay = json.requiredInt("payCycleEndDay"),
            defaultTimeEntryMode = json.requiredEnum("defaultTimeEntryMode"),
            timeRoundingMinutes = json.requiredInt("timeRoundingMinutes"),
            dayEditorPresentation = dayEditorPresentation,
            reduceMotion = json.optBoolean("reduceMotion", false),
            themeMode = ThemeMode.fromStored(json.optString("themeMode")),
            dynamicColorEnabled = json.optBoolean("dynamicColorEnabled", false),
            liquidGlassEnabled = json.optBoolean("liquidGlassEnabled", false),
            topBarBackgroundOpacityPercent = SurfaceOpacity.normalize(
                json.optInt(
                    "topBarBackgroundOpacityPercent",
                    json.optInt(
                        "liquidGlassTopOpacityPercent",
                        SurfaceOpacity.DEFAULT_TOP_PERCENT,
                    ),
                ),
            ),
            bottomBarBackgroundOpacityPercent = SurfaceOpacity.normalize(
                json.optInt(
                    "bottomBarBackgroundOpacityPercent",
                    json.optInt(
                        "liquidGlassBottomOpacityPercent",
                        SurfaceOpacity.DEFAULT_BOTTOM_PERCENT,
                    ),
                ),
            ),
            sheetBackgroundOpacityPercent = SurfaceOpacity.normalize(
                json.optInt(
                    "sheetBackgroundOpacityPercent",
                    SurfaceOpacity.DEFAULT_SHEET_PERCENT,
                ),
            ),
            liquidGlassIntensityPercent = LiquidGlassIntensity.normalize(
                json.optInt(
                    "liquidGlassIntensityPercent",
                    LiquidGlassIntensity.DEFAULT_PERCENT,
                ),
            ),
            miuixExperimentalEnabled = json.optBoolean(
                "miuixExperimentalEnabled",
                false,
            ),
            recordTemplatesEnabled = json.optBoolean(
                "recordTemplatesEnabled",
                false,
            ),
            shiftTemplateApplyEnabled = json.optBoolean(
                "shiftTemplateApplyEnabled",
                false,
            ),
            endOfDayReminderEnabled =
                json.optBoolean("endOfDayReminderEnabled", false),
            endOfDayReminderMinuteOfDay =
                json.optInt("endOfDayReminderMinuteOfDay", 18 * 60),
            reminderWorkdaysOnly = json.optBoolean("reminderWorkdaysOnly", true),
            monthEndReminderEnabled =
                json.optBoolean("monthEndReminderEnabled", false),
            backupReminderEnabled =
                json.optBoolean("backupReminderEnabled", false),
            backupReminderIntervalDays =
                json.optInt("backupReminderIntervalDays", 30),
            backupReminderAnchorEpochDay = if (
                json.has("backupReminderAnchorEpochDay") &&
                !json.isNull("backupReminderAnchorEpochDay")
            ) {
                json.optLong("backupReminderAnchorEpochDay")
            } else {
                null
            },
            rotationSequence = rotation,
            rotationAnchorDate = anchor,
            payrollSettlements = payrollSettlementsFromJson(
                json.optJSONArray("payrollSettlements") ?: JSONArray(),
            ),
            recordTemplates = recordTemplatesFromJson(
                json.optJSONArray("recordTemplates") ?: JSONArray(),
            ),
            autoBackupEnabled = json.optBoolean("autoBackupEnabled", false),
            autoBackupDirectoryUri = json.optString(
                "autoBackupDirectoryUri",
                "",
            ).take(2_048),
            autoBackupIntervalDays = json.optInt("autoBackupIntervalDays", 7)
                .coerceIn(1, 90),
            autoBackupRetentionCount =
                json.optInt("autoBackupRetentionCount", 7)
                    .coerceIn(2, 30),
            autoBackupLastSuccessEpochMillis = if (
                json.has("autoBackupLastSuccessEpochMillis") &&
                !json.isNull("autoBackupLastSuccessEpochMillis")
            ) {
                json.optLong("autoBackupLastSuccessEpochMillis")
            } else {
                null
            },
            autoBackupLastError = json.optString(
                "autoBackupLastError",
                "",
            ).take(200),
        )
        validateSettings(settings)
        return settings
    }

    private fun validateSettings(settings: UserSettings) {
        if (settings.standardMinutes !in 30..WorkLedgerMath.MAX_DAY_MINUTES) {
            throw BackupFormatException("备份中的标准工时超出范围")
        }
        if (settings.hourlyRateCents !in 0..WorkLedgerMath.MAX_HOURLY_RATE_CENTS) {
            throw BackupFormatException("备份中的时薪超出范围")
        }
        val moneyValues = listOf(
            settings.monthlySalaryCents,
            settings.weeklySalaryCents,
            settings.fixedAllowanceCents,
            settings.attendanceBonusCents,
            settings.mealAllowanceCents,
            settings.transportAllowanceCents,
            settings.deductionCents,
            settings.monthlyIncomeTargetCents,
        )
        if (moneyValues.any { it !in 0..WorkLedgerMath.MAX_MONEY_CENTS }) {
            throw BackupFormatException("备份中的收入金额超出范围")
        }
        if (
            settings.workdayOvertimeMultiplierBp !in 100..500 ||
            settings.offdayOvertimeMultiplierBp !in 100..500
        ) {
            throw BackupFormatException("备份中的加班倍率超出范围")
        }
        if (
            settings.workdayOvertimeHourlyRateCents !in
            0..WorkLedgerMath.MAX_HOURLY_RATE_CENTS ||
            settings.offdayOvertimeHourlyRateCents !in
            0..WorkLedgerMath.MAX_HOURLY_RATE_CENTS
        ) {
            throw BackupFormatException("备份中的自定义加班工资超出范围")
        }
        if (
            settings.dayShiftHourlyRateCents !in
            0..WorkLedgerMath.MAX_HOURLY_RATE_CENTS ||
            settings.nightShiftHourlyRateCents !in
            0..WorkLedgerMath.MAX_HOURLY_RATE_CENTS
        ) {
            throw BackupFormatException("备份中的班次工价超出范围")
        }
        if (settings.overtimeCycleThresholdMinutes !in
            0..WorkLedgerMath.MAX_TARGET_MINUTES
        ) {
            throw BackupFormatException("备份中的加班周期阈值超出范围")
        }
        if (settings.holidayPay.multiplierBp !in
            HolidayPaySettings.MIN_MULTIPLIER_BP..HolidayPaySettings.MAX_MULTIPLIER_BP
        ) {
            throw BackupFormatException("备份中的法定节假日倍率超出范围")
        }
        if (settings.monthlyTargetMinutes !in 0..WorkLedgerMath.MAX_TARGET_MINUTES) {
            throw BackupFormatException("备份中的工时目标超出范围")
        }
        if (settings.endOfDayReminderMinuteOfDay !in 0..(24 * 60 - 1)) {
            throw BackupFormatException("备份中的下班提醒时间无效")
        }
        if (settings.backupReminderIntervalDays !in 1..365) {
            throw BackupFormatException("备份中的备份提醒间隔无效")
        }
        if (
            settings.payCycleStartDay !in 1..31 ||
            settings.payCycleEndDay !in 1..31
        ) {
            throw BackupFormatException("备份中的工资周期日期超出范围")
        }
        if (settings.timeRoundingMinutes !in WorkLedgerMath.supportedTimeRounding) {
            throw BackupFormatException("备份中的时间取整规则无效")
        }
        if (settings.customIncomeRules.size > 50) {
            throw BackupFormatException("备份中的自定义津贴与扣款过多")
        }
        if (settings.payrollSettlements.size > 120) {
            throw BackupFormatException("备份中的工资结算快照过多")
        }
        if (settings.recordTemplates.size > 30) {
            throw BackupFormatException("备份中的记录模板过多")
        }
        if (settings.autoBackupIntervalDays !in 1..90) {
            throw BackupFormatException("备份中的自动备份周期无效")
        }
        if (settings.autoBackupRetentionCount !in 2..30) {
            throw BackupFormatException("备份中的自动备份保留数量无效")
        }
        if (settings.autoBackupDirectoryUri.length > 2_048) {
            throw BackupFormatException("自动备份目录地址过长")
        }
        if (settings.autoBackupLastError.length > 200) {
            throw BackupFormatException("自动备份错误信息过长")
        }
    }

    internal fun customIncomeRulesToJson(
        rules: List<CustomIncomeRule>,
    ): JSONArray = JSONArray().apply {
        rules.take(50).forEach { rule ->
            put(
                JSONObject()
                    .put("id", rule.id)
                    .put("name", rule.name)
                    .put("type", rule.type.name)
                    .put("amountCents", rule.amountCents)
                    .put("cadence", rule.cadence.name)
                    .put(
                        "targetCycleStart",
                        rule.targetCycleStart?.toString() ?: JSONObject.NULL,
                    )
                    .put(
                        "dates",
                        JSONArray().apply {
                            rule.dates
                                .distinct()
                                .sorted()
                                .forEach { date -> put(date.toString()) }
                        },
                    )
                    .put("repeatMonthly", rule.repeatMonthly)
                    .put("enabled", rule.enabled),
            )
        }
    }

    internal fun customIncomeRulesFromJson(
        json: JSONArray,
    ): List<CustomIncomeRule> {
        if (json.length() > 50) {
            throw BackupFormatException("自定义津贴与扣款最多 50 项")
        }
        val rules = buildList {
            for (index in 0 until json.length()) {
                val item = json.requiredObject(index, "自定义津贴与扣款")
                val id = item.requiredString("id").trim()
                val name = item.requiredString("name").trim()
                val type = item.requiredEnum<IncomeAdjustmentType>("type")
                val amount = item.requiredInt("amountCents")
                val cadence = item.enumOrNull<CustomIncomeCadence>("cadence")
                    // 更高版本写入的新计费方式在本版本无法计算，跳过而不是整包失败。
                    ?: continue
                val targetCycleStart = item.nullableString("targetCycleStart")
                    ?.let { stored ->
                        runCatching { LocalDate.parse(stored) }
                            .getOrElse {
                                throw BackupFormatException("自定义项目生效周期无效")
                            }
                    }
                val dates = item.optJSONArray("dates")
                    ?.let { array ->
                        buildList {
                            for (dateIndex in 0 until array.length()) {
                                val stored = array.optString(dateIndex, "")
                                val date = runCatching { LocalDate.parse(stored) }
                                    .getOrNull()
                                if (date != null && date !in this) add(date)
                            }
                        }
                    }
                    .orEmpty()
                if (
                    id.isEmpty() ||
                    id.length > 64 ||
                    name.isEmpty() ||
                    name.length > 40 ||
                    type !in setOf(
                        IncomeAdjustmentType.ALLOWANCE,
                        IncomeAdjustmentType.DEDUCTION,
                    ) ||
                    amount !in 1..WorkLedgerMath.MAX_MONEY_CENTS ||
                    (cadence == CustomIncomeCadence.ONE_TIME &&
                        targetCycleStart == null)
                ) {
                    throw BackupFormatException("自定义津贴与扣款内容无效")
                }
                add(
                    CustomIncomeRule(
                        id = id,
                        name = name,
                        type = type,
                        amountCents = amount,
                        cadence = cadence,
                        targetCycleStart = targetCycleStart
                            ?.takeIf {
                                cadence == CustomIncomeCadence.ONE_TIME
                            },
                        dates = dates
                            .takeIf { cadence == CustomIncomeCadence.DATE_LIST }
                            .orEmpty(),
                        repeatMonthly = item.optBoolean("repeatMonthly", false),
                        enabled = item.optBoolean("enabled", true),
                    ),
                )
            }
        }
        if (rules.map(CustomIncomeRule::id).toSet().size != rules.size) {
            throw BackupFormatException("自定义津贴与扣款存在重复 ID")
        }
        return rules
    }

    internal fun payrollSettlementsToJson(
        settlements: List<PayrollSettlement>,
    ): JSONArray = JSONArray().apply {
        settlements
            .sortedBy(PayrollSettlement::cycleStart)
            .take(120)
            .forEach { settlement ->
                put(
                    JSONObject()
                        .put("cycleStart", settlement.cycleStart.toString())
                        .put("cycleEnd", settlement.cycleEnd.toString())
                        .put("expectedPayCents", settlement.expectedPayCents)
                        .put(
                            "actualPayCents",
                            settlement.actualPayCents ?: JSONObject.NULL,
                        )
                        .put(
                            "paidDate",
                            settlement.paidDate?.toString() ?: JSONObject.NULL,
                        )
                        .put("note", settlement.note)
                        .put("settledAt", settlement.settledAt)
                        .put(
                            "lines",
                            JSONArray().apply {
                                settlement.lines.forEach { line ->
                                    put(
                                        JSONObject()
                                            .put("label", line.label)
                                            .put("amountCents", line.amountCents)
                                            .put("detail", line.detail)
                                            .put("category", line.category.name),
                                    )
                                }
                            },
                        ),
                )
            }
    }

    internal fun payrollSettlementsFromJson(
        json: JSONArray,
    ): List<PayrollSettlement> {
        if (json.length() > 120) {
            throw BackupFormatException("工资结算快照最多 120 条")
        }
        val settlements = buildList {
            for (index in 0 until json.length()) {
                val item = json.requiredObject(index, "工资结算快照")
                val start = parseDate(
                    item.requiredString("cycleStart"),
                    "工资结算开始日期无效",
                )
                val end = parseDate(
                    item.requiredString("cycleEnd"),
                    "工资结算结束日期无效",
                )
                if (end.isBefore(start)) {
                    throw BackupFormatException("工资结算结束日期早于开始日期")
                }
                val expected = item.requiredLong("expectedPayCents")
                if (expected !in 0..WorkLedgerMath.MAX_MONEY_CENTS.toLong()) {
                    throw BackupFormatException("工资结算预计应发金额超出范围")
                }
                val actual = if (
                    item.has("actualPayCents") &&
                    !item.isNull("actualPayCents")
                ) {
                    item.requiredLong("actualPayCents").also { amount ->
                        if (amount !in 0..WorkLedgerMath.MAX_MONEY_CENTS.toLong()) {
                            throw BackupFormatException("实发工资超出范围")
                        }
                    }
                } else {
                    null
                }
                val paidDate = item.nullableString("paidDate")?.let { stored ->
                    parseDate(stored, "实发日期无效")
                }
                if ((actual == null) != (paidDate == null)) {
                    throw BackupFormatException("实发工资与日期必须同时填写")
                }
                val note = item.optString("note", "").take(200)
                val settledAt = item.requiredLong("settledAt")
                if (settledAt < 0) {
                    throw BackupFormatException("工资结算时间无效")
                }
                val linesJson = item.optJSONArray("lines") ?: JSONArray()
                if (linesJson.length() > 100) {
                    throw BackupFormatException("工资结算明细过多")
                }
                val lines = buildList {
                    for (lineIndex in 0 until linesJson.length()) {
                        val line = linesJson.requiredObject(
                            lineIndex,
                            "工资结算明细",
                        )
                        val label = line.requiredString("label").trim()
                        val amount = line.requiredLong("amountCents")
                        val detail = line.optString("detail", "").trim()
                        val category = line.requiredEnum<PayrollSettlementLineCategory>(
                            "category",
                        )
                        if (
                            label.isEmpty() ||
                            label.length > 80 ||
                            detail.length > 120 ||
                            amount !in 0..WorkLedgerMath.MAX_MONEY_CENTS.toLong()
                        ) {
                            throw BackupFormatException("工资结算明细内容无效")
                        }
                        add(
                            PayrollSettlementLine(
                                label = label,
                                amountCents = amount,
                                detail = detail,
                                category = category,
                            ),
                        )
                    }
                }
                add(
                    PayrollSettlement(
                        cycleStart = start,
                        cycleEnd = end,
                        expectedPayCents = expected,
                        actualPayCents = actual,
                        paidDate = paidDate,
                        note = note,
                        settledAt = settledAt,
                        lines = lines,
                    ),
                )
            }
        }
        if (settlements.map(PayrollSettlement::cycleStart).toSet().size !=
            settlements.size
        ) {
            throw BackupFormatException("工资结算快照存在重复周期")
        }
        return settlements.sortedBy(PayrollSettlement::cycleStart)
    }

    internal fun closeoutToJson(closeout: CycleCloseout): JSONObject = JSONObject()
        .put("profileId", closeout.profileId)
        .put("cycleStart", closeout.cycleStart.toString())
        .put("cycleEnd", closeout.cycleEnd.toString())
        .put("version", closeout.version)
        .put("expectedPayCents", closeout.expectedPayCents)
        .put(
            "actualPayCents",
            closeout.actualPayCents ?: JSONObject.NULL,
        )
        .put("paidDate", closeout.paidDate?.toString() ?: JSONObject.NULL)
        .put("note", closeout.note)
        .put(
            "lines",
            JSONArray().apply {
                closeout.lines.forEach { line ->
                    put(
                        JSONObject()
                            .put("label", line.label)
                            .put("amountCents", line.amountCents)
                            .put("detail", line.detail)
                            .put("category", line.category.name),
                    )
                }
            },
        )
        .put(
            "checkItems",
            JSONArray().apply {
                closeout.checkItems.forEach { item ->
                    put(
                        JSONObject()
                            .put("id", item.id)
                            .put("severity", item.severity.name)
                            .put("title", item.title)
                            .put("detail", item.detail)
                            .put("resolved", item.resolved),
                    )
                }
            },
        )
        .put(
            "sourceRecordHashes",
            JSONObject().apply {
                closeout.sourceRecordHashes.toSortedMap().forEach { (date, hash) ->
                    put(date.toString(), hash)
                }
            },
        )
        .put("sourceSettingsHash", closeout.sourceSettingsHash)
        .put("sourceAdjustmentsHash", closeout.sourceAdjustmentsHash)
        .put("incomeMode", closeout.incomeMode?.name ?: JSONObject.NULL)
        .put("fingerprint", closeout.fingerprint)
        .put("engineVersion", closeout.engineVersion)
        .put("status", closeout.status.name)
        .put("closedAt", closeout.closedAt)
        .put(
            "reopenedAt",
            closeout.reopenedAt ?: JSONObject.NULL,
        )

    internal fun closeoutFromJson(
        item: JSONObject,
        profileIds: Set<String>,
    ): CycleCloseout {
        val profileId = item.requiredString("profileId")
        if (profileId !in profileIds) {
            throw BackupFormatException("工资结算记录引用了不存在的工作档案")
        }
        val start = parseDate(
            item.requiredString("cycleStart"),
            "工资结算开始日期无效",
        )
        val end = parseDate(
            item.requiredString("cycleEnd"),
            "工资结算结束日期无效",
        )
        if (end.isBefore(start)) {
            throw BackupFormatException("工资结算结束日期早于开始日期")
        }
        val version = item.requiredInt("version")
        if (version !in 1..1_000_000) {
            throw BackupFormatException("工资结算版本无效")
        }
        val expected = item.requiredLong("expectedPayCents")
        if (expected !in 0..WorkLedgerMath.MAX_MONEY_CENTS.toLong()) {
            throw BackupFormatException("工资结算应发金额超出范围")
        }
        val actual = if (
            item.has("actualPayCents") && !item.isNull("actualPayCents")
        ) {
            item.requiredLong("actualPayCents").also { amount ->
                if (amount !in 0..WorkLedgerMath.MAX_MONEY_CENTS.toLong()) {
                    throw BackupFormatException("工资结算实发金额超出范围")
                }
            }
        } else {
            null
        }
        val paidDate = item.nullableString("paidDate")?.let { stored ->
            parseDate(stored, "工资结算到账日期无效")
        }
        if ((actual == null) != (paidDate == null)) {
            throw BackupFormatException("工资结算实发金额与到账日期必须同时填写")
        }

        val linesJson = item.optJSONArray("lines") ?: JSONArray()
        if (linesJson.length() > 100) {
            throw BackupFormatException("工资结算明细过多")
        }
        val lines = buildList {
            for (index in 0 until linesJson.length()) {
                val line = linesJson.requiredObject(index, "工资结算明细")
                val label = line.requiredString("label").trim()
                val amount = line.requiredLong("amountCents")
                val detail = line.optString("detail", "").trim()
                if (
                    label.isEmpty() ||
                    label.length > 80 ||
                    detail.length > 120 ||
                    amount !in 0..WorkLedgerMath.MAX_MONEY_CENTS.toLong()
                ) {
                    throw BackupFormatException("工资结算明细内容无效")
                }
                add(
                    PayrollSettlementLine(
                        label = label,
                        amountCents = amount,
                        detail = detail,
                        category = line.requiredEnum(
                            "category",
                        ),
                    ),
                )
            }
        }
        val signedLineTotal = lines.fold(0L) { total, line ->
            if (line.category == PayrollSettlementLineCategory.DEDUCTION) {
                total - line.amountCents
            } else {
                total + line.amountCents
            }
        }.coerceAtLeast(0L)
        if (expected != signedLineTotal) {
            throw BackupFormatException("工资结算明细与应发金额不一致")
        }

        val checksJson = item.optJSONArray("checkItems") ?: JSONArray()
        if (checksJson.length() > 20) {
            throw BackupFormatException("工资结算检查项过多")
        }
        val checks = buildList {
            for (index in 0 until checksJson.length()) {
                val check = checksJson.requiredObject(index, "工资结算检查项")
                val id = check.requiredString("id")
                val title = check.requiredString("title")
                val detail = check.optString("detail", "")
                if (id.length !in 1..80 || title.length !in 1..80 || detail.length > 160) {
                    throw BackupFormatException("工资结算检查项无效")
                }
                add(
                    CloseoutCheckItem(
                        id = id,
                        severity = check.requiredEnum("severity"),
                        title = title,
                        detail = detail,
                        resolved = check.optBoolean("resolved", false),
                    ),
                )
            }
        }

        val sourceHashesJson = item.optJSONObject("sourceRecordHashes")
            ?: JSONObject()
        if (sourceHashesJson.length() > 100_000) {
            throw BackupFormatException("工资结算来源记录过多")
        }
        val sourceHashes = sourceHashesJson.keys().asSequence()
            .mapNotNull { key ->
                val parsed = runCatching { LocalDate.parse(key) }.getOrNull()
                    ?: throw BackupFormatException("工资结算来源日期无效")
                val hash = sourceHashesJson.optString(key)
                if (hash.length !in 1..128) {
                    throw BackupFormatException("工资结算来源摘要无效")
                }
                parsed to hash
            }
            .toMap()
        val fingerprint = item.requiredString("fingerprint")
        if (fingerprint.length !in 1..128) {
            throw BackupFormatException("工资结算摘要无效")
        }
        val engineVersion = item.requiredInt("engineVersion")
        if (engineVersion <= 0) {
            throw BackupFormatException("工资结算引擎版本无效")
        }
        val closedAt = item.requiredLong("closedAt")
        val reopenedAt = if (
            item.has("reopenedAt") && !item.isNull("reopenedAt")
        ) {
            item.requiredLong("reopenedAt")
        } else {
            null
        }
        if (closedAt < 0 || reopenedAt?.let { it < 0 } == true) {
            throw BackupFormatException("工资结算时间无效")
        }
        return CycleCloseout(
            profileId = profileId,
            cycleStart = start,
            cycleEnd = end,
            version = version,
            expectedPayCents = expected,
            actualPayCents = actual,
            paidDate = paidDate,
            note = item.optString("note", "").take(200),
            lines = lines,
            checkItems = checks,
            sourceRecordHashes = sourceHashes,
            sourceSettingsHash = item.optString("sourceSettingsHash", "").take(128),
            sourceAdjustmentsHash = item.optString("sourceAdjustmentsHash", "").take(128),
            incomeMode = item.nullableString("incomeMode")?.let { stored ->
                IncomeMode.entries.firstOrNull { it.name == stored }
                    ?: throw BackupFormatException("工资结算收入模式无效")
            },
            fingerprint = fingerprint,
            engineVersion = engineVersion,
            status = item.requiredEnum<CloseoutStatus>("status"),
            closedAt = closedAt,
            reopenedAt = reopenedAt,
        )
    }

    internal fun recordTemplatesToJson(
        templates: List<RecordTemplate>,
    ): JSONArray = JSONArray().apply {
        templates.take(30).forEach { template ->
            put(
                JSONObject()
                    .put("id", template.id)
                    .put("name", template.name)
                    .put("enabled", template.enabled)
                    .put("status", template.status.name)
                    .put("shift", template.shift.name)
                    .put("totalMinutes", template.totalMinutes)
                    .put(
                        "startMinuteOfDay",
                        template.startMinuteOfDay ?: JSONObject.NULL,
                    )
                    .put(
                        "endMinuteOfDay",
                        template.endMinuteOfDay ?: JSONObject.NULL,
                    )
                    .put(
                        "breakMinutes",
                        template.breakMinutes ?: JSONObject.NULL,
                    )
                    .put(
                        "timeRoundingMinutes",
                        template.timeRoundingMinutes ?: JSONObject.NULL,
                    )
                    .put(
                        "shiftTemplateId",
                        template.shiftTemplateId ?: JSONObject.NULL,
                    )
                    .put("leaveType", template.leaveType?.name ?: JSONObject.NULL)
                    .put("leavePortion", template.leavePortion.name)
                    .put("leavePaid", template.leavePaid)
                    .put(
                        "overtimeMinutes",
                        template.overtimeMinutes ?: JSONObject.NULL,
                    )
                    .put("note", template.note),
            )
        }
    }

    internal fun recordTemplatesFromJson(
        json: JSONArray,
    ): List<RecordTemplate> {
        if (json.length() > 30) {
            throw BackupFormatException("记录模板最多 30 个")
        }
        val templates = buildList {
            for (index in 0 until json.length()) {
                val item = json.requiredObject(index, "记录模板")
                val id = item.requiredString("id").trim()
                val name = item.requiredString("name").trim()
                val status = item.requiredEnum<DayStatus>("status")
                val shift = item.requiredEnum<ShiftType>("shift")
                val total = item.requiredInt("totalMinutes")
                val start = item.nullableInt("startMinuteOfDay")
                val end = item.nullableInt("endMinuteOfDay")
                val breakMinutes = item.nullableInt("breakMinutes")
                val rounding = item.nullableInt("timeRoundingMinutes")
                val leaveType = item.nullableString("leaveType")?.let { stored ->
                    LeaveType.entries.firstOrNull { it.name == stored }
                        ?: throw BackupFormatException("记录模板请假类型无效")
                }
                val leavePortion = item.optString(
                    "leavePortion",
                    LeavePortion.FULL.name,
                ).let { stored ->
                    LeavePortion.entries.firstOrNull { it.name == stored }
                        ?: throw BackupFormatException("记录模板请假比例无效")
                }
                val overtime = item.nullableInt("overtimeMinutes")
                val note = item.optString("note", "").take(200)
                if (
                    id.isEmpty() ||
                    id.length > 80 ||
                    name.isEmpty() ||
                    name.length > 20 ||
                    total !in 0..WorkLedgerMath.MAX_DAY_MINUTES ||
                    (start == null) != (end == null) ||
                    (breakMinutes != null &&
                        breakMinutes !in 0..WorkLedgerMath.MAX_DAY_MINUTES) ||
                    (rounding != null &&
                        rounding !in WorkLedgerMath.supportedTimeRounding) ||
                    (overtime != null && overtime !in 0..total)
                ) {
                    throw BackupFormatException("记录模板内容无效")
                }
                if (status == DayStatus.WORKING && total <= 0) {
                    throw BackupFormatException("记录模板缺少有效工时")
                }
                if (status != DayStatus.WORKING && total != 0) {
                    throw BackupFormatException("休息或请假模板不应包含工时")
                }
                if (start != null && end != null) {
                    val calculation = WorkLedgerMath.calculateTimedWork(
                        startMinuteOfDay = start,
                        endMinuteOfDay = end,
                        breakMinutes = breakMinutes ?: 0,
                        timeRoundingMinutes = rounding ?: 1,
                    )
                    if (calculation?.roundedMinutes != total) {
                        throw BackupFormatException("记录模板时间与工时不一致")
                    }
                }
                add(
                    RecordTemplate(
                        id = id,
                        name = name,
                        enabled = item.optBoolean("enabled", true),
                        status = status,
                        shift = shift,
                        totalMinutes = total,
                        startMinuteOfDay = start,
                        endMinuteOfDay = end,
                        breakMinutes = breakMinutes,
                        timeRoundingMinutes = rounding,
                        shiftTemplateId = item.nullableString("shiftTemplateId"),
                        leaveType = leaveType.takeIf {
                            status == DayStatus.LEAVE
                        },
                        leavePortion = leavePortion.takeIf {
                            status == DayStatus.LEAVE
                        } ?: LeavePortion.FULL,
                        leavePaid = item.optBoolean("leavePaid", false) &&
                            status == DayStatus.LEAVE,
                        overtimeMinutes = overtime.takeIf {
                            status == DayStatus.WORKING
                        },
                        note = note,
                    ),
                )
            }
        }
        if (templates.map(RecordTemplate::id).toSet().size != templates.size) {
            throw BackupFormatException("记录模板存在重复 ID")
        }
        return templates
    }

    private fun parseDate(value: String, message: String): LocalDate =
        runCatching { LocalDate.parse(value) }
            .getOrElse { throw BackupFormatException(message) }

    private fun validateSettingsReferences(
        settings: UserSettings,
        templateIds: Set<String>,
    ) {
        val missing = settings.rotationSequence
            .mapNotNull(RotationSlot::decode)
            .filterIsInstance<RotationSlot.Shift>()
            .map(RotationSlot.Shift::templateId)
            .filterNot(templateIds::contains)
        if (missing.isNotEmpty()) {
            throw BackupFormatException("轮班引用了备份中不存在的班次")
        }
    }

    private fun ensureBuiltInsForProfiles(
        templates: List<ShiftTemplate>,
        profileIds: Set<String>,
    ): List<ShiftTemplate> {
        val byKey = templates
            .associateBy { template -> template.profileId to template.id }
            .toMutableMap()
        profileIds.forEach { profileId ->
            DefaultShiftTemplates.all.forEach { builtIn ->
                val key = profileId to builtIn.id
                byKey[key] = byKey[key]?.copy(profileId = profileId, builtIn = true)
                    ?: builtIn.copy(profileId = profileId)
            }
        }
        return byKey.values.sortedWith(
            compareBy<ShiftTemplate> { it.profileId }
                .thenBy { it.sortOrder }
                .thenBy { it.createdAt },
        )
    }

    private fun profileBackupToJson(profileBackup: ProfileBackup): JSONObject = JSONObject()
        .put("id", profileBackup.profile.id)
        .put("name", profileBackup.profile.name)
        .put("colorKey", profileBackup.profile.colorKey.name)
        .put("sortOrder", profileBackup.profile.sortOrder)
        .put("createdAt", profileBackup.profile.createdAt)
        .put("updatedAt", profileBackup.profile.updatedAt)
        .put("settings", settingsToJson(profileBackup.settings))

    private fun profileBackupFromJson(json: JSONObject): ProfileBackup {
        val id = json.requiredString("id")
        if (id.isBlank() || id.length > 80) {
            throw BackupFormatException("工作档案 ID 无效")
        }
        val name = json.requiredString("name").trim()
        if (name.isEmpty() || name.length > 20) {
            throw BackupFormatException("工作档案名称无效")
        }
        val colorKey = json.requiredEnum<ShiftColorKey>("colorKey")
        val sortOrder = json.requiredInt("sortOrder")
        val createdAt = json.requiredLong("createdAt")
        val updatedAt = json.requiredLong("updatedAt")
        if (sortOrder < 0 || createdAt < 0 || updatedAt < 0) {
            throw BackupFormatException("工作档案时间或排序无效")
        }
        return ProfileBackup(
            profile = WorkProfile(
                id = id,
                name = name,
                colorKey = colorKey,
                sortOrder = sortOrder,
                createdAt = createdAt,
                updatedAt = updatedAt,
            ),
            settings = settingsFromJson(json.requiredObject("settings")),
        )
    }

    private fun templateToJson(template: ShiftTemplate): JSONObject = JSONObject()
        .put("id", template.id)
        .put("profileId", template.profileId)
        .put("name", template.name)
        .put("shortLabel", template.shortLabel)
        .put("colorKey", template.colorKey.name)
        .put("startMinuteOfDay", template.startMinuteOfDay)
        .put("endMinuteOfDay", template.endMinuteOfDay)
        .put("breakMinutes", template.breakMinutes)
        .put("timeRoundingMinutes", template.timeRoundingMinutes)
        .put("builtIn", template.builtIn)
        .put("sortOrder", template.sortOrder)
        .put("createdAt", template.createdAt)
        .put("updatedAt", template.updatedAt)

    private fun templateFromJson(json: JSONObject): ShiftTemplate {
        val template = ShiftTemplate(
            id = json.requiredString("id").also {
                if (it.length > 80) throw BackupFormatException("班次 ID 过长")
            },
            profileId = json.optString("profileId", DEFAULT_PROFILE_ID).also {
                if (it.length > 80) throw BackupFormatException("工作档案 ID 过长")
            },
            name = json.requiredString("name"),
            shortLabel = json.requiredString("shortLabel"),
            colorKey = json.requiredEnum("colorKey"),
            startMinuteOfDay = json.requiredInt("startMinuteOfDay"),
            endMinuteOfDay = json.requiredInt("endMinuteOfDay"),
            breakMinutes = json.requiredInt("breakMinutes"),
            timeRoundingMinutes = json.requiredInt("timeRoundingMinutes"),
            builtIn = json.requiredBoolean("builtIn"),
            sortOrder = json.requiredInt("sortOrder"),
            createdAt = json.requiredLong("createdAt"),
            updatedAt = json.requiredLong("updatedAt"),
        )
        if (
            template.name.isBlank() ||
            template.name.length > 20 ||
            template.shortLabel.isBlank() ||
            template.shortLabel.length > 4 ||
            template.calculation == null ||
            template.breakMinutes !in 0..WorkLedgerMath.MAX_DAY_MINUTES ||
            template.timeRoundingMinutes !in WorkLedgerMath.supportedTimeRounding ||
            template.sortOrder < 0 ||
            template.createdAt < 0 ||
            template.updatedAt < 0
        ) {
            throw BackupFormatException("备份中的班次“${template.name}”无效")
        }
        return template
    }

    private fun adjustmentToJson(adjustment: IncomeAdjustment): JSONObject = JSONObject()
        .put("id", adjustment.id)
        .put("profileId", adjustment.profileId)
        .put("cycleStart", adjustment.cycleStart.toString())
        .put("cycleEnd", adjustment.cycleEnd.toString())
        .put("type", adjustment.type.name)
        .put("amountCents", adjustment.amountCents)
        .put("note", adjustment.note)
        .put("createdAt", adjustment.createdAt)
        .put("updatedAt", adjustment.updatedAt)

    private fun adjustmentFromJson(
        json: JSONObject,
        profileIds: Set<String>,
    ): IncomeAdjustment {
        val id = json.optLong("id", 0L)
        if (id < 0) throw BackupFormatException("一次性收入调整 ID 无效")
        val profileId = json.requiredString("profileId")
        if (profileId !in profileIds) {
            throw BackupFormatException("一次性收入调整引用了不存在的工作档案")
        }
        val start = runCatching { LocalDate.parse(json.requiredString("cycleStart")) }
            .getOrElse { throw BackupFormatException("一次性收入调整周期开始日期无效") }
        val end = runCatching { LocalDate.parse(json.requiredString("cycleEnd")) }
            .getOrElse { throw BackupFormatException("一次性收入调整周期结束日期无效") }
        if (end.isBefore(start)) {
            throw BackupFormatException("一次性收入调整周期结束日期早于开始日期")
        }
        val type = json.requiredEnum<IncomeAdjustmentType>("type")
        val amount = json.requiredLong("amountCents")
        if (amount !in 1..WorkLedgerMath.MAX_MONEY_CENTS.toLong()) {
            throw BackupFormatException("一次性收入调整金额超出范围")
        }
        val note = json.stringValue("note")
        if (note.length > 200) {
            throw BackupFormatException("一次性收入调整备注超过 200 个字")
        }
        val createdAt = json.requiredLong("createdAt")
        val updatedAt = json.requiredLong("updatedAt")
        if (createdAt < 0 || updatedAt < 0) {
            throw BackupFormatException("一次性收入调整时间戳无效")
        }
        return IncomeAdjustment(
            id = id,
            profileId = profileId,
            cycleStart = start,
            cycleEnd = end,
            type = type,
            amountCents = amount,
            note = note,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    private fun recordToJson(day: WorkDay): JSONObject = JSONObject()
        .put("profileId", day.profileId)
        .put("date", day.date.toString())
        .put("status", day.status.name)
        .put("shift", day.shift.name)
        .put("totalMinutes", day.totalMinutes)
        .put("regularMinutes", day.regularMinutes ?: JSONObject.NULL)
        .put("overtimeMinutes", day.overtimeMinutes ?: JSONObject.NULL)
        .put("startMinuteOfDay", day.startMinuteOfDay ?: JSONObject.NULL)
        .put("endMinuteOfDay", day.endMinuteOfDay ?: JSONObject.NULL)
        .put("breakMinutes", day.breakMinutes ?: JSONObject.NULL)
        .put("timeRoundingMinutes", day.timeRoundingMinutes ?: JSONObject.NULL)
        .put("shiftTemplateId", day.shiftTemplateId ?: JSONObject.NULL)
        .put("shiftTemplateName", day.shiftTemplateName ?: JSONObject.NULL)
        .put("shiftShortLabel", day.shiftShortLabel ?: JSONObject.NULL)
        .put("shiftColorKey", day.shiftColorKey?.name ?: JSONObject.NULL)
        .put("leaveType", day.leaveType?.name ?: JSONObject.NULL)
        .put("leavePortion", day.leavePortion.name)
        .put("leavePaid", day.leavePaid)
        .put("note", day.note)
        .put("createdAt", day.createdAt)
        .put("updatedAt", day.updatedAt)

    private fun recordFromJson(json: JSONObject): WorkDay {
        val date = runCatching { LocalDate.parse(json.requiredString("date")) }
            .getOrElse { throw BackupFormatException("备份中存在无效日期") }
        val status = json.requiredEnum<DayStatus>("status")
        val shift = json.requiredEnum<ShiftType>("shift")
        val total = json.requiredInt("totalMinutes")
        val regular = json.nullableInt("regularMinutes")
        val overtime = json.nullableInt("overtimeMinutes")
        val start = json.nullableInt("startMinuteOfDay")
        val end = json.nullableInt("endMinuteOfDay")
        val breakMinutes = json.nullableInt("breakMinutes")
        val rounding = json.nullableInt("timeRoundingMinutes")
        val templateId = json.nullableString("shiftTemplateId")
        val templateName = json.nullableString("shiftTemplateName")
        val shortLabel = json.nullableString("shiftShortLabel")
        val colorKey = json.nullableString("shiftColorKey")?.let { stored ->
            ShiftColorKey.values().firstOrNull { it.name == stored }
                ?: throw BackupFormatException("备份中的班次颜色无效")
        }
        val leaveType = json.nullableString("leaveType")?.let { stored ->
            LeaveType.values().firstOrNull { it.name == stored }
                ?: throw BackupFormatException("备份中的请假类型无效")
        }
        val leavePortion = json.optString("leavePortion", LeavePortion.FULL.name)
            .let { stored ->
                LeavePortion.values().firstOrNull { it.name == stored }
                    ?: throw BackupFormatException("备份中的请假时长无效")
            }
        val leavePaid = if (json.has("leavePaid") && !json.isNull("leavePaid")) {
            json.getBoolean("leavePaid")
        } else {
            false
        }
        val note = json.stringValue("note")
        val createdAt = json.requiredLong("createdAt")
        val updatedAt = json.requiredLong("updatedAt")

        if (total !in 0..WorkLedgerMath.MAX_DAY_MINUTES) {
            throw BackupFormatException("$date 的工时超出范围")
        }
        if (status == DayStatus.WORKING && total <= 0) {
            throw BackupFormatException("$date 的上班记录缺少有效工时")
        }
        if (status != DayStatus.WORKING && total != 0) {
            throw BackupFormatException("$date 的休息或请假记录不应包含工时")
        }
        if (regular != null && regular !in 0..total) {
            throw BackupFormatException("$date 的正常工时超出范围")
        }
        if (overtime != null && overtime !in 0..total) {
            throw BackupFormatException("$date 的加班工时超出范围")
        }
        if ((start == null) != (end == null)) {
            throw BackupFormatException("$date 的起止时间不完整")
        }
        if (start != null && end != null) {
            val timed = WorkLedgerMath.calculateTimedWork(
                startMinuteOfDay = start,
                endMinuteOfDay = end,
                breakMinutes = breakMinutes ?: 0,
                timeRoundingMinutes = rounding ?: 1,
            ) ?: throw BackupFormatException("$date 的起止时间无效")
            if (timed.roundedMinutes != total) {
                throw BackupFormatException("$date 的起止时间与总工时不一致")
            }
        }
        if (breakMinutes != null && breakMinutes !in 0..WorkLedgerMath.MAX_DAY_MINUTES) {
            throw BackupFormatException("$date 的休息时长超出范围")
        }
        if (rounding != null && rounding !in WorkLedgerMath.supportedTimeRounding) {
            throw BackupFormatException("$date 的时间取整规则无效")
        }
        if (note.length > 200) {
            throw BackupFormatException("$date 的备注超过 200 个字")
        }
        if (
            (templateId != null && templateId.length > 80) ||
            (templateName != null && templateName.length > 40) ||
            (shortLabel != null && shortLabel.length > 4) ||
            createdAt < 0 ||
            updatedAt < 0
        ) {
            throw BackupFormatException("$date 的班次快照或时间戳无效")
        }

        return WorkDay(
            profileId = json.optString("profileId", DEFAULT_PROFILE_ID).also {
                if (it.length > 80) throw BackupFormatException("$date 的工作档案无效")
            },
            date = date,
            status = status,
            shift = shift,
            totalMinutes = total,
            regularMinutes = regular,
            overtimeMinutes = overtime,
            startMinuteOfDay = start,
            endMinuteOfDay = end,
            breakMinutes = breakMinutes,
            timeRoundingMinutes = rounding,
            shiftTemplateId = templateId,
            shiftTemplateName = templateName,
            shiftShortLabel = shortLabel,
            shiftColorKey = colorKey,
            leaveType = leaveType.takeIf { status == DayStatus.LEAVE },
            leavePortion = leavePortion.takeIf { status == DayStatus.LEAVE }
                ?: LeavePortion.FULL,
            leavePaid = leavePaid && status == DayStatus.LEAVE,
            note = note,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    private fun JSONObject.requiredObject(key: String): JSONObject =
        optJSONObject(key) ?: throw BackupFormatException("备份缺少 $key")

    private fun overrideToJson(override: CalendarOverride): JSONObject = JSONObject()
        .put("date", override.date.toString())
        .put("type", override.type.name)
        .put("label", override.label)
        .put("note", override.note)
        .put("createdAt", override.createdAt)
        .put("updatedAt", override.updatedAt)

    private fun overrideFromJson(json: JSONObject): CalendarOverride {
        val date = runCatching { LocalDate.parse(json.requiredString("date")) }
            .getOrElse { throw BackupFormatException("自定义日历日期无效") }
        val type = enumValues<CalendarOverrideType>().firstOrNull { it.name == json.requiredString("type") }
            ?: throw BackupFormatException("自定义日历类型无效")
        return CalendarOverride(
            date = date,
            type = type,
            label = json.requiredStringOrNull("label").orEmpty().take(CalendarRepository.MAX_LABEL),
            note = json.requiredStringOrNull("note").orEmpty().take(CalendarRepository.MAX_NOTE),
            createdAt = json.requiredLong("createdAt"),
            updatedAt = json.requiredLong("updatedAt"),
        )
    }

    private fun holidayToJson(holiday: ChinaHoliday): JSONObject = JSONObject()
        .put("name", holiday.name)
        .put("start", holiday.start.toString())
        .put("end", holiday.end.toString())
        .put(
            "makeupWorkdays",
            JSONArray(holiday.makeupWorkdays.sorted().map(LocalDate::toString)),
        )
        .put("confirmed", holiday.isConfirmed)

    private fun holidayFromJson(json: JSONObject): ChinaHoliday {
        val name = json.requiredString("name").take(HolidayUpdatePackCodec.MAX_NAME_LENGTH)
        val start = runCatching { LocalDate.parse(json.requiredString("start")) }
            .getOrElse { throw BackupFormatException("节假日开始日期无效") }
        val end = runCatching { LocalDate.parse(json.requiredString("end")) }
            .getOrElse { throw BackupFormatException("节假日结束日期无效") }
        if (end.isBefore(start)) {
            throw BackupFormatException("节假日 $name 的结束日期早于开始日期")
        }
        val makeupJson = json.optJSONArray("makeupWorkdays") ?: JSONArray()
        val makeup = buildSet {
            for (index in 0 until makeupJson.length()) {
                add(
                    runCatching { LocalDate.parse(makeupJson.optString(index)) }
                        .getOrElse { throw BackupFormatException("节假日 $name 的补班日期无效") },
                )
            }
        }
        return ChinaHoliday(
            name = name,
            start = start,
            end = end,
            makeupWorkdays = makeup,
            isConfirmed = json.requiredBoolean("confirmed"),
            source = HolidaySource.IMPORTED,
        )
    }

    private fun JSONObject.requiredStringOrNull(key: String): String? =
        if (!has(key) || isNull(key)) null else getString(key)

    private fun JSONObject.requiredArray(key: String): JSONArray =
        optJSONArray(key) ?: throw BackupFormatException("备份缺少 $key")

    private fun JSONArray.requiredObject(index: Int, label: String): JSONObject =
        optJSONObject(index)
            ?: throw BackupFormatException("备份中的$label 第 ${index + 1} 项无效")

    private fun JSONObject.requiredString(key: String): String =
        optString(key).takeIf(String::isNotBlank)
            ?: throw BackupFormatException("备份缺少 $key")

    private fun JSONObject.stringValue(key: String): String =
        if (has(key) && !isNull(key)) getString(key) else {
            throw BackupFormatException("备份缺少 $key")
        }

    private fun JSONObject.nullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else getString(key)

    private fun JSONObject.requiredBoolean(key: String): Boolean =
        if (has(key) && !isNull(key)) getBoolean(key) else {
            throw BackupFormatException("备份缺少 $key")
        }

    private fun JSONObject.requiredInt(key: String): Int =
        if (has(key) && !isNull(key)) getInt(key) else {
            throw BackupFormatException("备份缺少 $key")
        }

    private fun JSONObject.nullableInt(key: String): Int? =
        if (!has(key) || isNull(key)) null else getInt(key)

    private fun JSONObject.requiredLong(key: String): Long =
        if (has(key) && !isNull(key)) getLong(key) else {
            throw BackupFormatException("备份缺少 $key")
        }

    private inline fun <reified T : Enum<T>> JSONObject.requiredEnum(key: String): T {
        val stored = requiredString(key)
        return enumValues<T>().firstOrNull { it.name == stored }
            ?: throw BackupFormatException("备份中的 $key 无效")
    }

    private inline fun <reified T : Enum<T>> JSONObject.enumOrNull(key: String): T? {
        val stored = optString(key, "")
        if (stored.isEmpty()) return null
        return enumValues<T>().firstOrNull { it.name == stored }
    }
}
