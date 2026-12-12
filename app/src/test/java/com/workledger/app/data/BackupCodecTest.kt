package com.workledger.app.data

import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.DefaultShiftTemplates
import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.CalendarOverrideType
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.CloseoutCheckItem
import com.workledger.app.domain.CloseoutStatus
import com.workledger.app.domain.CycleCloseout
import com.workledger.app.domain.CustomIncomeCadence
import com.workledger.app.domain.CustomIncomeRule
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.GoalPeriodMode
import com.workledger.app.domain.HolidaySource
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
import com.workledger.app.domain.PendingSeverity
import com.workledger.app.domain.RecordTemplate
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
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupCodecTest {
    @Test
    fun weeklyPaySettingsRoundTripInFullAndSettingsOnlyBackups() {
        val base = sampleBackup()
        val settings = base.settings.copy(
            incomeMode = IncomeMode.WEEKLY,
            hourlyRateCents = 3_000,
            monthlySalaryCents = 500_000,
            weeklySalaryCents = 200_000,
            weekStartsOn = DayOfWeek.SUNDAY,
        )

        val full = BackupCodec.decode(
            BackupCodec.encode(base.copy(settings = settings)),
        )
        val settingsOnly = BackupCodec.decode(
            BackupCodec.encode(
                base.copy(
                    settings = settings,
                    backupScope = BackupScope.SETTINGS_ONLY,
                ),
            ),
        )

        assertEquals(IncomeMode.WEEKLY, full.settings.incomeMode)
        assertEquals(200_000, full.settings.weeklySalaryCents)
        assertEquals(DayOfWeek.SUNDAY, full.settings.weekStartsOn)
        assertEquals(3_000, full.settings.hourlyRateCents)
        assertEquals(500_000, full.settings.monthlySalaryCents)
        assertEquals(IncomeMode.WEEKLY, settingsOnly.settings.incomeMode)
        assertEquals(200_000, settingsOnly.settings.weeklySalaryCents)
        assertEquals(DayOfWeek.SUNDAY, settingsOnly.settings.weekStartsOn)
    }

    @Test
    fun encryptedWeeklyPayBackupRoundTripsThroughAesContainer() {
        val backup = sampleBackup().copy(
            settings = sampleBackup().settings.copy(
                incomeMode = IncomeMode.WEEKLY,
                weeklySalaryCents = 321_000,
                weekStartsOn = DayOfWeek.SUNDAY,
            ),
        )
        val passphrase = "weekly backup pass"
        val encrypted = EncryptedBackupCodec.encrypt(
            plaintext = BackupCodec.encode(backup),
            password = passphrase,
        )

        val decoded = BackupCodec.decode(
            EncryptedBackupCodec.decrypt(encrypted, passphrase),
        )

        assertEquals(IncomeMode.WEEKLY, decoded.settings.incomeMode)
        assertEquals(321_000, decoded.settings.weeklySalaryCents)
        assertEquals(DayOfWeek.SUNDAY, decoded.settings.weekStartsOn)
    }

    @Test
    fun legacyCloseoutJsonWithoutIncomeModeRestoresAsUnknownMode() {
        val closeout = CycleCloseout(
            profileId = "default",
            cycleStart = LocalDate.of(2026, 10, 26),
            cycleEnd = LocalDate.of(2026, 11, 1),
            version = 1,
            expectedPayCents = 500_00,
            actualPayCents = null,
            paidDate = null,
            lines = listOf(
                PayrollSettlementLine(
                    label = "周薪",
                    amountCents = 500_00,
                    category = PayrollSettlementLineCategory.REGULAR,
                ),
            ),
            fingerprint = "weekly-fingerprint",
            engineVersion = 1,
            status = CloseoutStatus.CLOSED,
            closedAt = 1_000L,
            incomeMode = IncomeMode.WEEKLY,
        )
        val json = JSONObject(
            BackupCodec.encode(sampleBackup().copy(closeouts = listOf(closeout))),
        )
        json.getJSONArray("closeouts").getJSONObject(0).remove("incomeMode")

        val decoded = BackupCodec.decode(json.toString())

        assertTrue(decoded.closeouts.isNotEmpty())
        assertEquals(null, decoded.closeouts.single().incomeMode)
        assertEquals(closeout.expectedPayCents, decoded.closeouts.single().expectedPayCents)
    }

    @Test
    fun schemaEightWithoutWeeklyPayFieldsDefaultsToOffAndMonday() {
        val root = JSONObject(BackupCodec.encode(sampleBackup()))
            .put("schemaVersion", 8)
        root.getJSONObject("settings").apply {
            remove("weeklySalaryCents")
            remove("weekStartsOn")
        }

        val decoded = BackupCodec.decode(root.toString())

        assertEquals(0, decoded.settings.weeklySalaryCents)
        assertEquals(DayOfWeek.MONDAY, decoded.settings.weekStartsOn)
    }

    @Test
    fun goalPeriodModeRoundTripsInFullAndSettingsOnlyBackups() {
        val base = sampleBackup()
        val settings = base.settings.copy(goalPeriodMode = GoalPeriodMode.PAY_CYCLE)

        val full = BackupCodec.decode(
            BackupCodec.encode(base.copy(settings = settings)),
        )
        val settingsOnly = BackupCodec.decode(
            BackupCodec.encode(
                base.copy(
                    settings = settings,
                    backupScope = BackupScope.SETTINGS_ONLY,
                ),
            ),
        )

        assertEquals(GoalPeriodMode.PAY_CYCLE, full.settings.goalPeriodMode)
        assertEquals(GoalPeriodMode.PAY_CYCLE, settingsOnly.settings.goalPeriodMode)
    }

    @Test
    fun olderBackupWithoutGoalPeriodModeDefaultsToNaturalMonth() {
        val root = JSONObject(BackupCodec.encode(sampleBackup()))
        root.getJSONObject("settings").remove("goalPeriodMode")

        val decoded = BackupCodec.decode(root.toString())

        assertEquals(GoalPeriodMode.NATURAL_MONTH, decoded.settings.goalPeriodMode)
    }

    @Test
    fun roundTrip_preservesHolidayPaySelection() {
        val base = sampleBackup()
        val holidayPay = HolidayPaySettings(
            enabled = true,
            multiplierBp = 350,
            dates = setOf(
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 2),
            ),
        )

        val decoded = BackupCodec.decode(
            BackupCodec.encode(
                base.copy(settings = base.settings.copy(holidayPay = holidayPay)),
            ),
        )

        assertEquals(holidayPay, decoded.settings.holidayPay)
        assertEquals(BackupCodec.SCHEMA_VERSION, decoded.schemaVersion)
    }

    @Test
    fun schemaSevenWithoutHolidayPay_defaultsToDisabled() {
        val root = JSONObject(BackupCodec.encode(sampleBackup()))
            .put("schemaVersion", 7)
        root.getJSONObject("settings").remove("holidayPay")

        val decoded = BackupCodec.decode(root.toString())

        assertEquals(HolidayPaySettings(), decoded.settings.holidayPay)
    }

    @Test
    fun roundTrip_preservesMultipleWorkProfilesAndActiveProfile() {
        val base = sampleBackup()
        val nightSettings = base.settings.copy(
            incomeMode = IncomeMode.HOURLY,
            hourlyRateCents = 5000,
            monthlySalaryCents = 0,
            payCycleStartDay = 1,
            payCycleEndDay = 31,
            rotationSequence = emptyList(),
            rotationAnchorDate = null,
        )
        val nightProfile = WorkProfile(
            id = "work-night",
            name = "夜班兼职",
            colorKey = ShiftColorKey.ORANGE,
            sortOrder = 1,
            createdAt = 50,
            updatedAt = 60,
        )
        val nightTemplate = DefaultShiftTemplates.day.copy(
            profileId = nightProfile.id,
        )
        val backup = base.copy(
            records = base.records.map { day -> day.copy(profileId = "default") } + WorkDay(
                profileId = nightProfile.id,
                date = LocalDate.of(2026, 11, 1),
                status = DayStatus.WORKING,
                shift = ShiftType.NIGHT,
                totalMinutes = 240,
                regularMinutes = 240,
                overtimeMinutes = null,
                createdAt = 500,
                updatedAt = 500,
            ),
            shiftTemplates = base.shiftTemplates.map { it.copy(profileId = "default") } +
                nightTemplate,
            profiles = listOf(
                ProfileBackup(WorkProfile(), base.settings),
                ProfileBackup(nightProfile, nightSettings),
            ),
            activeProfileId = nightProfile.id,
        )

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))

        assertEquals(2, decoded.profiles.size)
        assertEquals(nightProfile.id, decoded.activeProfileId)
        assertEquals(nightSettings, decoded.profiles.first { it.profile.id == nightProfile.id }.settings)
        assertEquals(
            nightProfile.id,
            decoded.records.first { it.date == LocalDate.of(2026, 11, 1) }.profileId,
        )
        assertTrue(
            decoded.shiftTemplates.any {
                it.profileId == nightProfile.id && it.id == "builtin-day"
            },
        )
    }

    @Test
    fun decode_schemaThreeWithoutProfiles_defaultsToSingleProfile() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
            .put("schemaVersion", 3)
        json.remove("profiles")
        json.remove("activeProfileId")

        val decoded = BackupCodec.decode(json.toString())

        assertEquals(1, decoded.profiles.size)
        assertEquals("default", decoded.profiles.single().profile.id)
        assertEquals("default", decoded.activeProfileId)
        assertTrue(decoded.records.all { it.profileId == "default" })
    }

    @Test
    fun olderSettingsWithoutCustomIncomeRulesLoadAsEmpty() {
        val root = JSONObject(BackupCodec.encode(sampleBackup()))
        root.getJSONObject("settings").apply {
            remove("customIncomeRules")
            remove("workdayOvertimeHourlyRateCents")
            remove("offdayOvertimeHourlyRateCents")
        }

        val decoded = BackupCodec.decode(root.toString())

        assertTrue(decoded.settings.customIncomeRules.isEmpty())
        assertEquals(0, decoded.settings.workdayOvertimeHourlyRateCents)
        assertEquals(0, decoded.settings.offdayOvertimeHourlyRateCents)
    }

    @Test
    fun roundTrip_preservesRecordsTemplatesAndEverySetting() {
        val backup = sampleBackup()

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))

        assertEquals(backup.appVersion, decoded.appVersion)
        assertEquals(backup.exportedAt, decoded.exportedAt)
        assertEquals(backup.records, decoded.records)
        assertEquals(backup.shiftTemplates, decoded.shiftTemplates)
        assertEquals(backup.settings, decoded.settings)
        assertEquals(backup.calendarOverrides, decoded.calendarOverrides)
        assertEquals(backup.holidayEntries, decoded.holidayEntries)
        assertEquals(backup.incomeAdjustments, decoded.incomeAdjustments)
        assertTrue(decoded.records.first().note.isEmpty())
    }

    @Test
    fun schemaSevenRoundTrip_preservesCloseoutVersionsAndSourceHashes() {
        val closeout = CycleCloseout(
            profileId = "default",
            cycleStart = LocalDate.of(2026, 10, 1),
            cycleEnd = LocalDate.of(2026, 10, 31),
            version = 2,
            expectedPayCents = 500_00,
            actualPayCents = 480_00,
            paidDate = LocalDate.of(2026, 11, 2),
            note = "已到账",
            lines = listOf(
                PayrollSettlementLine(
                    label = "正常收入",
                    amountCents = 500_00,
                    detail = "80 小时",
                    category = PayrollSettlementLineCategory.REGULAR,
                ),
            ),
            checkItems = listOf(
                CloseoutCheckItem(
                    id = "records-complete",
                    severity = PendingSeverity.WARNING,
                    title = "确认缺记",
                    detail = "有 1 天没有记录",
                    resolved = false,
                ),
            ),
            sourceRecordHashes = mapOf(
                LocalDate.of(2026, 10, 1) to "record-hash",
            ),
            sourceSettingsHash = "settings-hash",
            sourceAdjustmentsHash = "adjustments-hash",
            fingerprint = "fingerprint",
            engineVersion = 1,
            status = CloseoutStatus.CLOSED,
            closedAt = 1_000L,
        )
        val backup = sampleBackup().copy(closeouts = listOf(closeout))

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))

        assertEquals(BackupCodec.SCHEMA_VERSION, decoded.schemaVersion)
        assertEquals(listOf(closeout), decoded.closeouts)
    }

    @Test
    fun schemaSevenCloseoutWithDeduction_usesSignedLineTotal() {
        val closeout = CycleCloseout(
            profileId = "default",
            cycleStart = LocalDate.of(2026, 10, 1),
            cycleEnd = LocalDate.of(2026, 10, 31),
            version = 1,
            expectedPayCents = 480_00,
            actualPayCents = null,
            paidDate = null,
            lines = listOf(
                PayrollSettlementLine(
                    label = "正常收入",
                    amountCents = 500_00,
                    category = PayrollSettlementLineCategory.REGULAR,
                ),
                PayrollSettlementLine(
                    label = "缺勤扣款",
                    amountCents = 20_00,
                    category = PayrollSettlementLineCategory.DEDUCTION,
                ),
            ),
            fingerprint = "fingerprint",
            engineVersion = 1,
            status = CloseoutStatus.CLOSED,
            closedAt = 1_000L,
        )
        val backup = sampleBackup().copy(closeouts = listOf(closeout))

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))

        assertEquals(480_00L, decoded.closeouts.single().expectedPayCents)
        assertEquals(closeout.lines, decoded.closeouts.single().lines)
    }

    @Test
    fun schemaSixWithoutCloseouts_loadsWithAnEmptyList() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
            .put("schemaVersion", 6)
        json.remove("closeouts")
        json.remove("integrity")

        val decoded = BackupCodec.decode(json.toString())

        assertTrue(decoded.closeouts.isEmpty())
    }

    @Test
    fun decode_versionOneWithoutCalendarSections_remainsCompatible() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
            .put("schemaVersion", 1)
        json.remove("integrity")
        json.remove("calendarOverrides")
        json.remove("holidayEntries")
        json.getJSONObject("settings").remove("dayEditorPresentation")

        val decoded = BackupCodec.decode(json.toString())

        assertTrue(decoded.calendarOverrides.isEmpty())
        assertTrue(decoded.holidayEntries.isEmpty())
        assertEquals(3, decoded.records.size)
        assertEquals(
            DayEditorPresentation.HALF,
            decoded.settings.dayEditorPresentation,
        )
        // 缺失的设置必须被列出来，否则用户只会看到“设置 N 类”，
        // 不知道恢复后哪些配置被静默重置了。
        assertTrue(decoded.defaultedFields.isNotEmpty())
        assertTrue(
            "缺少 calendarOverrides 时应列出自定义日历标记",
            decoded.defaultedFields.contains("自定义日历标记"),
        )
        assertTrue(
            "缺少 holidayEntries 时应列出节假日数据",
            decoded.defaultedFields.contains("节假日数据"),
        )
    }

    @Test
    fun decode_currentSchemaBackupReportsNoDefaultedFields() {
        val decoded = BackupCodec.decode(BackupCodec.encode(sampleBackup()))

        assertTrue(
            "当前版本的备份不应有任何被重置的设置：${decoded.defaultedFields}",
            decoded.defaultedFields.isEmpty(),
        )
    }

    @Test
    fun decode_missingReminderFieldsAreListedByReadableName() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
        val settings = json.getJSONObject("settings")
        settings.remove("endOfDayReminderEnabled")
        settings.remove("autoBackupEnabled")

        val decoded = BackupCodec.decode(json.toString())

        assertTrue(decoded.defaultedFields.contains("下班提醒"))
        assertTrue(decoded.defaultedFields.contains("自动备份"))
    }

    @Test
    fun decode_schemaTwoWithoutEditorPresentation_defaultsToHalfScreen() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
            .put("schemaVersion", 2)
        json.getJSONObject("settings").remove("dayEditorPresentation")

        val decoded = BackupCodec.decode(json.toString())

        assertEquals(
            DayEditorPresentation.HALF,
            decoded.settings.dayEditorPresentation,
        )
    }

    @Test
    fun decode_restoresMissingBuiltInTemplates() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
        json.remove("integrity")
        val customOnly = JSONArray().put(
            JSONObject()
                .put("id", "custom")
                .put("name", "项目班")
                .put("shortLabel", "项")
                .put("colorKey", ShiftColorKey.TEAL.name)
                .put("startMinuteOfDay", 600)
                .put("endMinuteOfDay", 1080)
                .put("breakMinutes", 60)
                .put("timeRoundingMinutes", 5)
                .put("builtIn", false)
                .put("sortOrder", 2)
                .put("createdAt", 20)
                .put("updatedAt", 20),
        )
        json.put("shiftTemplates", customOnly)
        json.getJSONObject("settings").put(
            "rotationSequence",
            JSONArray(listOf("SHIFT:custom", "REST")),
        )

        val decoded = BackupCodec.decode(json.toString())

        assertTrue(decoded.shiftTemplates.any { it.id == "builtin-day" })
        assertTrue(decoded.shiftTemplates.any { it.id == "builtin-night" })
        assertTrue(decoded.shiftTemplates.any { it.id == "custom" })
    }

    @Test
    fun decode_rejectsDuplicateDatesAndUnknownRotationTemplate() {
        val duplicateJson = JSONObject(BackupCodec.encode(sampleBackup()))
        val records = duplicateJson.getJSONArray("records")
        records.put(JSONObject(records.getJSONObject(0).toString()))

        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(duplicateJson.toString())
        }

        val unknownTemplateJson = JSONObject(BackupCodec.encode(sampleBackup()))
        unknownTemplateJson.getJSONObject("settings").put(
            "rotationSequence",
            JSONArray(listOf("SHIFT:not-in-backup")),
        )

        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(unknownTemplateJson.toString())
        }
    }

    @Test
    fun decode_rejectsWrongFormatAndOutOfRangeMoney() {
        val wrongFormat = JSONObject(BackupCodec.encode(sampleBackup()))
        wrongFormat.put("format", "something-else")
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(wrongFormat.toString())
        }

        val invalidMoney = JSONObject(BackupCodec.encode(sampleBackup()))
        invalidMoney.getJSONObject("settings").put("monthlySalaryCents", -1)
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(invalidMoney.toString())
        }
    }

    @Test
    fun decode_rejectsUnknownEditorPresentation() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
        json.getJSONObject("settings").put("dayEditorPresentation", "FLOATING")

        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(json.toString())
        }
    }

    @Test
    fun schemaFourBackupWithoutNewFields_importsWithSafeDefaults() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
            .put("schemaVersion", 4)
        json.remove("integrity")
        json.remove("incomeAdjustments")
        json.getJSONArray("records").getJSONObject(2).apply {
            remove("leaveType")
            remove("leavePortion")
            remove("leavePaid")
        }

        val decoded = BackupCodec.decode(json.toString())

        assertTrue(decoded.incomeAdjustments.isEmpty())
        val oldLeave = decoded.records.first { it.status == DayStatus.LEAVE }
        assertEquals(null, oldLeave.leaveType)
        assertEquals(LeavePortion.FULL, oldLeave.leavePortion)
        assertFalse(oldLeave.leavePaid)
    }

    @Test
    fun decode_rejectsInvalidAdjustmentAmountCycleAndProfile() {
        fun altered(block: JSONObject.() -> Unit): JSONObject {
            val json = JSONObject(BackupCodec.encode(sampleBackup()))
            block(json.getJSONArray("incomeAdjustments").getJSONObject(0))
            return json
        }

        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(
                altered { put("amountCents", 0) }.toString(),
            )
        }
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(
                altered {
                    put("cycleStart", "2026-10-31")
                    put("cycleEnd", "2026-10-01")
                }.toString(),
            )
        }
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(
                altered { put("profileId", "missing-profile") }.toString(),
            )
        }
    }

    @Test
    fun roundTrip_preservesReduceMotionPreference() {
        val backup = sampleBackup().copy(
            settings = sampleBackup().settings.copy(reduceMotion = true),
        )

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))

        assertTrue(decoded.settings.reduceMotion)
    }

    @Test
    fun decode_backupWithoutReduceMotion_defaultsToStandardMotion() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
        json.getJSONObject("settings").remove("reduceMotion")

        val decoded = BackupCodec.decode(json.toString())

        assertFalse(decoded.settings.reduceMotion)
    }

    @Test
    fun roundTrip_preservesThemeMode() {
        val backup = sampleBackup().copy(
            settings = sampleBackup().settings.copy(
                themeMode = ThemeMode.DARK,
            ),
        )

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))

        assertEquals(ThemeMode.DARK, decoded.settings.themeMode)
    }

    @Test
    fun decode_backupWithoutThemeMode_defaultsToSystem() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
        json.getJSONObject("settings").remove("themeMode")

        val decoded = BackupCodec.decode(json.toString())

        assertEquals(ThemeMode.SYSTEM, decoded.settings.themeMode)
    }

    @Test
    fun roundTrip_preservesLiquidGlassPreference() {
        val backup = sampleBackup().copy(
            settings = sampleBackup().settings.copy(liquidGlassEnabled = true),
        )

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))

        assertTrue(decoded.settings.liquidGlassEnabled)
    }

    @Test
    fun decode_backupWithoutLiquidGlass_defaultsToPureColorSurfaces() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
        json.getJSONObject("settings").remove("liquidGlassEnabled")

        val decoded = BackupCodec.decode(json.toString())

        assertFalse(decoded.settings.liquidGlassEnabled)
    }

    @Test
    fun roundTrip_preservesBarBackgroundsGlassIntensityAndMiuix() {
        val backup = sampleBackup().copy(
            settings = sampleBackup().settings.copy(
                liquidGlassEnabled = true,
                topBarBackgroundOpacityPercent = 61,
                bottomBarBackgroundOpacityPercent = 77,
                sheetBackgroundOpacityPercent = 68,
                liquidGlassIntensityPercent = 43,
                miuixExperimentalEnabled = true,
            ),
        )

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))

        assertTrue(decoded.settings.liquidGlassEnabled)
        assertEquals(61, decoded.settings.topBarBackgroundOpacityPercent)
        assertEquals(77, decoded.settings.bottomBarBackgroundOpacityPercent)
        assertEquals(68, decoded.settings.sheetBackgroundOpacityPercent)
        assertEquals(43, decoded.settings.liquidGlassIntensityPercent)
        assertTrue(decoded.settings.miuixExperimentalEnabled)
    }

    @Test
    fun decode_backupWithoutNewAppearanceFields_usesSafeDefaults() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
        json.getJSONObject("settings").apply {
            remove("topBarBackgroundOpacityPercent")
            remove("bottomBarBackgroundOpacityPercent")
            remove("sheetBackgroundOpacityPercent")
            remove("liquidGlassIntensityPercent")
            remove("liquidGlassTopOpacityPercent")
            remove("liquidGlassBottomOpacityPercent")
            remove("miuixExperimentalEnabled")
        }

        val decoded = BackupCodec.decode(json.toString())

        assertEquals(
            SurfaceOpacity.DEFAULT_TOP_PERCENT,
            decoded.settings.topBarBackgroundOpacityPercent,
        )
        assertEquals(
            SurfaceOpacity.DEFAULT_BOTTOM_PERCENT,
            decoded.settings.bottomBarBackgroundOpacityPercent,
        )
        assertEquals(
            SurfaceOpacity.DEFAULT_SHEET_PERCENT,
            decoded.settings.sheetBackgroundOpacityPercent,
        )
        assertEquals(
            LiquidGlassIntensity.DEFAULT_PERCENT,
            decoded.settings.liquidGlassIntensityPercent,
        )
        assertFalse(decoded.settings.miuixExperimentalEnabled)
    }

    @Test
    fun roundTrip_preservesQuickEntryFeatureSwitches() {
        val backup = sampleBackup().copy(
            settings = sampleBackup().settings.copy(
                recordTemplatesEnabled = true,
                shiftTemplateApplyEnabled = true,
            ),
        )

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))

        assertTrue(decoded.settings.recordTemplatesEnabled)
        assertTrue(decoded.settings.shiftTemplateApplyEnabled)
    }

    @Test
    fun decode_backupWithoutQuickEntryFeatureSwitches_defaultsBothOff() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
        json.getJSONObject("settings").apply {
            remove("recordTemplatesEnabled")
            remove("shiftTemplateApplyEnabled")
        }

        val decoded = BackupCodec.decode(json.toString())

        assertFalse(decoded.settings.recordTemplatesEnabled)
        assertFalse(decoded.settings.shiftTemplateApplyEnabled)
    }

    @Test
    fun decode_legacyGlassOpacityBackupMigratesToBarBackgrounds() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
        json.getJSONObject("settings").apply {
            remove("topBarBackgroundOpacityPercent")
            remove("bottomBarBackgroundOpacityPercent")
            remove("liquidGlassIntensityPercent")
            put("liquidGlassTopOpacityPercent", 56)
            put("liquidGlassBottomOpacityPercent", 73)
        }

        val decoded = BackupCodec.decode(json.toString())

        assertEquals(56, decoded.settings.topBarBackgroundOpacityPercent)
        assertEquals(73, decoded.settings.bottomBarBackgroundOpacityPercent)
        assertEquals(
            LiquidGlassIntensity.DEFAULT_PERCENT,
            decoded.settings.liquidGlassIntensityPercent,
        )
    }

    @Test
    fun roundTripPreservesSchemaAndSettingsOnlyScope() {
        val base = sampleBackup()
        val backup = base.copy(
            records = emptyList(),
            shiftTemplates = emptyList(),
            calendarOverrides = emptyList(),
            holidayEntries = emptyList(),
            profiles = emptyList(),
            incomeAdjustments = emptyList(),
            settings = base.settings.copy(
                rotationSequence = emptyList(),
                rotationAnchorDate = null,
            ),
            backupScope = BackupScope.SETTINGS_ONLY,
        )

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))

        assertEquals(BackupCodec.SCHEMA_VERSION, decoded.schemaVersion)
        assertEquals(BackupScope.SETTINGS_ONLY, decoded.backupScope)
        assertTrue(decoded.records.isEmpty())
    }

    @Test
    fun olderBackupWithoutScopeDefaultsToFullAndRejectsUnknownScope() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
        json.remove("backupScope")

        assertEquals(
            BackupScope.FULL,
            BackupCodec.decode(json.toString()).backupScope,
        )

        json.put("backupScope", "UNKNOWN")
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(json.toString())
        }
    }

    @Test
    fun roundTripPreservesSettlementsTemplatesAndAutoBackupSettings() {
        val settlement = PayrollSettlement(
            cycleStart = LocalDate.of(2026, 10, 1),
            cycleEnd = LocalDate.of(2026, 10, 31),
            expectedPayCents = 880_000,
            actualPayCents = 875_000,
            paidDate = LocalDate.of(2026, 11, 5),
            note = "银行到账",
            settledAt = 1_234L,
            lines = listOf(
                PayrollSettlementLine(
                    label = "基本工资",
                    amountCents = 800_000,
                    detail = "160小时",
                    category = PayrollSettlementLineCategory.REGULAR,
                ),
                PayrollSettlementLine(
                    label = "餐补",
                    amountCents = 8_000,
                    category = PayrollSettlementLineCategory.ALLOWANCE,
                ),
            ),
        )
        val recordTemplate = RecordTemplate(
            id = "record-night",
            name = "夜班常用",
            enabled = false,
            status = DayStatus.WORKING,
            shift = ShiftType.NIGHT,
            totalMinutes = 480,
            startMinuteOfDay = 20 * 60,
            endMinuteOfDay = 5 * 60,
            breakMinutes = 60,
            timeRoundingMinutes = 5,
            overtimeMinutes = 60,
            note = "门禁卡在前台",
        )
        val backup = sampleBackup().copy(
            settings = sampleBackup().settings.copy(
                payrollSettlements = listOf(settlement),
                recordTemplates = listOf(recordTemplate),
                autoBackupEnabled = true,
                autoBackupDirectoryUri =
                    "content://com.android.externalstorage.documents/tree/primary%3ABackups",
                autoBackupIntervalDays = 3,
                autoBackupRetentionCount = 14,
                autoBackupLastSuccessEpochMillis = 10_000L,
                autoBackupLastError = "",
            ),
        )

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))

        assertEquals(
            backup.settings.payrollSettlements,
            decoded.settings.payrollSettlements,
        )
        assertEquals(
            backup.settings.recordTemplates,
            decoded.settings.recordTemplates,
        )
        assertEquals(true, decoded.settings.autoBackupEnabled)
        assertEquals(3, decoded.settings.autoBackupIntervalDays)
        assertEquals(14, decoded.settings.autoBackupRetentionCount)
        assertEquals(10_000L, decoded.settings.autoBackupLastSuccessEpochMillis)
    }

    @Test
    fun legacyRecordTemplateWithoutEnabledFieldDefaultsToEnabled() {
        val backup = sampleBackup().copy(
            settings = sampleBackup().settings.copy(
                recordTemplates = listOf(
                    RecordTemplate(
                        id = "record-day",
                        name = "工作日",
                        totalMinutes = 480,
                    ),
                ),
            ),
        )
        val json = JSONObject(BackupCodec.encode(backup))
        json.getJSONObject("settings")
            .getJSONArray("recordTemplates")
            .getJSONObject(0)
            .remove("enabled")

        val decoded = BackupCodec.decode(json.toString())

        assertTrue(decoded.settings.recordTemplates.single().enabled)
    }

    @Test
    fun olderBackupWithoutPlanningFieldsUsesSafeDefaults() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
        json.getJSONObject("settings").apply {
            remove("payrollSettlements")
            remove("recordTemplates")
            remove("autoBackupEnabled")
            remove("autoBackupDirectoryUri")
            remove("autoBackupIntervalDays")
            remove("autoBackupRetentionCount")
            remove("autoBackupLastSuccessEpochMillis")
            remove("autoBackupLastError")
        }

        val decoded = BackupCodec.decode(json.toString())

        assertTrue(decoded.settings.payrollSettlements.isEmpty())
        assertTrue(decoded.settings.recordTemplates.isEmpty())
        assertFalse(decoded.settings.autoBackupEnabled)
        assertEquals("", decoded.settings.autoBackupDirectoryUri)
        assertEquals(7, decoded.settings.autoBackupIntervalDays)
        assertEquals(7, decoded.settings.autoBackupRetentionCount)
        assertEquals(null, decoded.settings.autoBackupLastSuccessEpochMillis)
        assertEquals("", decoded.settings.autoBackupLastError)
    }

    private fun sampleBackup(): WorkLedgerBackup {
        val custom = ShiftTemplate(
            id = "custom",
            name = "项目班",
            shortLabel = "项",
            colorKey = ShiftColorKey.TEAL,
            startMinuteOfDay = 10 * 60,
            endMinuteOfDay = 18 * 60,
            breakMinutes = 60,
            timeRoundingMinutes = 5,
            sortOrder = 2,
            createdAt = 20,
            updatedAt = 20,
        )
        return WorkLedgerBackup(
            appVersion = "1.0.0",
            exportedAt = "2026-10-29T09:30:00Z",
            records = listOf(
                WorkDay(
                    date = LocalDate.of(2026, 10, 29),
                    status = DayStatus.WORKING,
                    shift = ShiftType.DAY,
                    totalMinutes = 540,
                    regularMinutes = 480,
                    overtimeMinutes = 60,
                    shiftTemplateId = "custom",
                    shiftTemplateName = "项目班",
                    shiftShortLabel = "项",
                    shiftColorKey = ShiftColorKey.TEAL,
                    createdAt = 100,
                    updatedAt = 200,
                ),
                WorkDay(
                    date = LocalDate.of(2026, 10, 30),
                    status = DayStatus.REST,
                    shift = ShiftType.DAY,
                    totalMinutes = 0,
                    regularMinutes = null,
                    overtimeMinutes = null,
                    createdAt = 100,
                    updatedAt = 100,
                ),
                WorkDay(
                    date = LocalDate.of(2026, 10, 31),
                    status = DayStatus.LEAVE,
                    shift = ShiftType.DAY,
                    totalMinutes = 0,
                    regularMinutes = null,
                    overtimeMinutes = null,
                    leaveType = LeaveType.ANNUAL,
                    leavePortion = LeavePortion.MORNING,
                    leavePaid = true,
                    note = "上午年假",
                    createdAt = 110,
                    updatedAt = 120,
                ),
            ),
            shiftTemplates = DefaultShiftTemplates.all + custom,
            settings = UserSettings(
                onboardingComplete = true,
                standardMinutes = 480,
                workdays = setOf(
                    DayOfWeek.MONDAY,
                    DayOfWeek.TUESDAY,
                    DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY,
                    DayOfWeek.FRIDAY,
                ),
                defaultShift = ShiftType.NIGHT,
                incomeMode = IncomeMode.MONTHLY,
                hourlyRateCents = 3500,
                monthlySalaryCents = 800_000,
                workdayOvertimeMultiplierBp = 150,
                offdayOvertimeMultiplierBp = 200,
                workdayOvertimeHourlyRateCents = 2_500,
                offdayOvertimeHourlyRateCents = 3_500,
                fixedAllowanceCents = 30_000,
                attendanceBonusCents = 20_000,
                mealAllowanceCents = 1_500,
                transportAllowanceCents = 1_000,
                deductionCents = 5_000,
                customIncomeRules = listOf(
                    CustomIncomeRule(
                        id = "night-allowance",
                        name = "夜班补贴",
                        type = IncomeAdjustmentType.ALLOWANCE,
                        amountCents = 2_500,
                        cadence = CustomIncomeCadence.WORKDAY,
                    ),
                ),
                monthlyIncomeTargetCents = 900_000,
                monthlyTargetMinutes = 160 * 60,
                payCycleStartDay = 26,
                payCycleEndDay = 25,
                defaultTimeEntryMode = TimeEntryMode.CLOCK,
                timeRoundingMinutes = 15,
                dayEditorPresentation = DayEditorPresentation.FULL,
                endOfDayReminderEnabled = true,
                endOfDayReminderMinuteOfDay = 17 * 60 + 30,
                reminderWorkdaysOnly = false,
                monthEndReminderEnabled = true,
                backupReminderEnabled = true,
                backupReminderIntervalDays = 14,
                backupReminderAnchorEpochDay =
                    LocalDate.of(2026, 10, 30).toEpochDay(),
                rotationSequence = listOf("SHIFT:custom", "REST"),
                rotationAnchorDate = LocalDate.of(2026, 10, 1),
            ),
            calendarOverrides = listOf(
                CalendarOverride(
                    date = LocalDate.of(2026, 10, 31),
                    type = CalendarOverrideType.COMPANY_HOLIDAY,
                    label = "公司周年庆",
                    note = "全员放假",
                    createdAt = 300,
                    updatedAt = 400,
                ),
            ),
            holidayEntries = listOf(
                ChinaHoliday(
                    name = "春节",
                    start = LocalDate.of(2027, 2, 5),
                    end = LocalDate.of(2027, 2, 11),
                    makeupWorkdays = setOf(
                        LocalDate.of(2027, 2, 13),
                        LocalDate.of(2027, 2, 14),
                    ),
                    isConfirmed = true,
                    source = HolidaySource.IMPORTED,
                ),
            ),
            incomeAdjustments = listOf(
                IncomeAdjustment(
                    id = 7,
                    cycleStart = LocalDate.of(2026, 10, 26),
                    cycleEnd = LocalDate.of(2026, 11, 25),
                    type = IncomeAdjustmentType.BONUS,
                    amountCents = 50_000,
                    note = "季度奖金",
                    createdAt = 600,
                    updatedAt = 700,
                ),
            ),
        )
    }

    @Test
    fun decode_schemaFiveWithoutReminderFields_defaultsToOff() {
        val json = JSONObject(BackupCodec.encode(sampleBackup()))
            .put("schemaVersion", 5)
        val settings = json.getJSONObject("settings")
        listOf(
            "endOfDayReminderEnabled",
            "endOfDayReminderMinuteOfDay",
            "reminderWorkdaysOnly",
            "monthEndReminderEnabled",
            "backupReminderEnabled",
            "backupReminderIntervalDays",
            "backupReminderAnchorEpochDay",
        ).forEach(settings::remove)

        val decoded = BackupCodec.decode(json.toString())

        assertEquals(false, decoded.settings.endOfDayReminderEnabled)
        assertEquals(18 * 60, decoded.settings.endOfDayReminderMinuteOfDay)
        assertEquals(true, decoded.settings.reminderWorkdaysOnly)
        assertEquals(false, decoded.settings.monthEndReminderEnabled)
        assertEquals(false, decoded.settings.backupReminderEnabled)
        assertEquals(30, decoded.settings.backupReminderIntervalDays)
        assertEquals(null, decoded.settings.backupReminderAnchorEpochDay)
    }

    @Test
    fun roundTrip_writesAndVerifiesIntegrityCounts() {
        val source = sampleBackup()
        val encoded = JSONObject(BackupCodec.encode(source))
        val integrity = encoded.getJSONObject("integrity")

        assertEquals(source.records.size, integrity.getInt("records"))
        assertEquals(source.shiftTemplates.size, integrity.getInt("templates"))
        assertEquals(source.profiles.size, integrity.getInt("profiles"))

        val decoded = BackupCodec.decode(encoded.toString())
        assertTrue(decoded.integrity != null)
        assertEquals(source.records.size, decoded.integrity?.recordCount)
    }

    @Test
    fun decode_rejectsTamperedIntegrityCounts() {
        val encoded = JSONObject(BackupCodec.encode(sampleBackup()))
        encoded.getJSONObject("integrity").put("records", 99)

        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(encoded.toString())
        }
    }

    @Test
    fun dateListRuleRoundTripKeepsDatesAndMonthlyRepeat() {
        val rule = CustomIncomeRule(
            id = "night-dates",
            name = "夜班补贴",
            type = IncomeAdjustmentType.ALLOWANCE,
            amountCents = 3_000,
            cadence = CustomIncomeCadence.DATE_LIST,
            dates = listOf(
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 7),
                LocalDate.of(2026, 11, 9),
            ),
            repeatMonthly = true,
        )
        val backup = sampleBackup().let { base ->
            base.copy(
                settings = base.settings.copy(customIncomeRules = listOf(rule)),
            )
        }

        val encoded = BackupCodec.encode(backup)
        val decoded = BackupCodec.decode(encoded)

        assertEquals(10, decoded.schemaVersion)
        assertEquals(listOf(rule), decoded.settings.customIncomeRules)
    }

    @Test
    fun schemaNineBackupWithoutDateFieldsLoadsWithEmptyDates() {
        val rule = CustomIncomeRule(
            id = "legacy-rule",
            name = "全勤奖",
            type = IncomeAdjustmentType.ALLOWANCE,
            amountCents = 10_000,
            cadence = CustomIncomeCadence.PAY_CYCLE,
        )
        val backup = sampleBackup().let { base ->
            base.copy(
                settings = base.settings.copy(customIncomeRules = listOf(rule)),
            )
        }
        val root = JSONObject(BackupCodec.encode(backup)).put("schemaVersion", 9)
        root.getJSONObject("settings")
            .getJSONArray("customIncomeRules")
            .getJSONObject(0)
            .apply {
                remove("dates")
                remove("repeatMonthly")
            }

        val decoded = BackupCodec.decode(root.toString())

        val restored = decoded.settings.customIncomeRules.single()
        assertTrue(restored.dates.isEmpty())
        assertFalse(restored.repeatMonthly)
        assertEquals(CustomIncomeCadence.PAY_CYCLE, restored.cadence)
    }

    @Test
    fun unknownCadenceSkipsOnlyThatRule() {
        val keep = CustomIncomeRule(
            id = "keep",
            name = "餐补",
            type = IncomeAdjustmentType.ALLOWANCE,
            amountCents = 1_500,
            cadence = CustomIncomeCadence.WORKDAY,
        )
        val backup = sampleBackup().let { base ->
            base.copy(
                settings = base.settings.copy(customIncomeRules = listOf(keep)),
            )
        }
        val root = JSONObject(BackupCodec.encode(backup))
        val rules = root.getJSONObject("settings").getJSONArray("customIncomeRules")
        rules.put(
            JSONObject()
                .put("id", "future-rule")
                .put("name", "未来计费方式")
                .put("type", IncomeAdjustmentType.ALLOWANCE.name)
                .put("amountCents", 2_000)
                .put("cadence", "YEARLY_TOTAL")
                .put("enabled", true),
        )

        val decoded = BackupCodec.decode(root.toString())

        assertEquals(listOf(keep), decoded.settings.customIncomeRules)
    }

    @Test
    fun dailySalaryRoundTripsAndStaysOptionalForSchemaNine() {
        val backup = sampleBackup().let { base ->
            base.copy(
                settings = base.settings.copy(
                    incomeMode = IncomeMode.DAILY,
                    dailySalaryCents = 30_000,
                    payCycleStartDay = 26,
                    payCycleEndDay = 25,
                ),
            )
        }

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))
        assertEquals(IncomeMode.DAILY, decoded.settings.incomeMode)
        assertEquals(30_000, decoded.settings.dailySalaryCents)
        assertEquals(26, decoded.settings.payCycleStartDay)

        val legacy = JSONObject(BackupCodec.encode(backup)).put("schemaVersion", 9)
        legacy.getJSONObject("settings").remove("dailySalaryCents")
        val restored = BackupCodec.decode(legacy.toString())
        assertEquals(0, restored.settings.dailySalaryCents)
        assertEquals(IncomeMode.DAILY, restored.settings.incomeMode)
    }

    @Test
    fun overtimeSettingsRoundTripInFullAndSettingsOnlyBackups() {
        val base = sampleBackup()
        val settings = base.settings.copy(
            overtimeMode = OvertimeMode.CYCLE_THRESHOLD,
            overtimeCycleThresholdMinutes = 10_560,
            overtimeRestDaysCountTowardThreshold = true,
        )

        val full = BackupCodec.decode(
            BackupCodec.encode(base.copy(settings = settings)),
        )
        val settingsOnly = BackupCodec.decode(
            BackupCodec.encode(
                base.copy(
                    settings = settings,
                    backupScope = BackupScope.SETTINGS_ONLY,
                ),
            ),
        )

        assertEquals(OvertimeMode.CYCLE_THRESHOLD, full.settings.overtimeMode)
        assertEquals(10_560, full.settings.overtimeCycleThresholdMinutes)
        assertTrue(full.settings.overtimeRestDaysCountTowardThreshold)
        assertEquals(OvertimeMode.CYCLE_THRESHOLD, settingsOnly.settings.overtimeMode)
        assertEquals(10_560, settingsOnly.settings.overtimeCycleThresholdMinutes)
        assertTrue(settingsOnly.settings.overtimeRestDaysCountTowardThreshold)
    }

    @Test
    fun olderBackupWithoutOvertimeSettingsDefaultsToFollowStandard() {
        val root = JSONObject(BackupCodec.encode(sampleBackup()))
        val settings = root.getJSONObject("settings")
        settings.remove("overtimeMode")
        settings.remove("overtimeCycleThresholdMinutes")
        settings.remove("overtimeRestDaysCountTowardThreshold")

        val decoded = BackupCodec.decode(root.toString())

        assertEquals(OvertimeMode.FOLLOW_STANDARD, decoded.settings.overtimeMode)
        assertEquals(0, decoded.settings.overtimeCycleThresholdMinutes)
        assertFalse(decoded.settings.overtimeRestDaysCountTowardThreshold)
        // 缺失的设置要出现在恢复预览里，否则用户不知道口径被静默重置了。
        assertTrue(decoded.defaultedFields.contains("加班口径"))
        assertTrue(decoded.defaultedFields.contains("加班周期阈值"))
        assertTrue(decoded.defaultedFields.contains("休息日计入加班阈值"))
    }

    @Test
    fun decode_rejectsOvertimeThresholdOutOfRange() {
        val root = JSONObject(BackupCodec.encode(sampleBackup()))
        root.getJSONObject("settings")
            .put("overtimeCycleThresholdMinutes", WorkLedgerMath.MAX_TARGET_MINUTES + 1)

        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode(root.toString())
        }
    }
}
