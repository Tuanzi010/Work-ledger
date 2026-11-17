package com.workledger.app.data

import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.CycleCloseout
import com.workledger.app.domain.DefaultShiftTemplates
import com.workledger.app.domain.IncomeAdjustment
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkProfile
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import org.json.JSONObject
import java.security.MessageDigest
import java.time.Instant

/**
 * A portable snapshot of one work profile. It deliberately contains only
 * user-visible work data and per-profile settings; app-lock credentials and
 * device-bound security state are never part of this format.
 */
data class ProfileArchive(
    val appVersion: String,
    val exportedAt: String,
    val profile: WorkProfile,
    val settings: UserSettings,
    val records: List<WorkDay>,
    val shiftTemplates: List<ShiftTemplate>,
    val calendarOverrides: List<CalendarOverride> = emptyList(),
    val holidayEntries: List<ChinaHoliday> = emptyList(),
    val incomeAdjustments: List<IncomeAdjustment> = emptyList(),
    val closeouts: List<CycleCloseout> = emptyList(),
    val schemaVersion: Int = ProfileArchiveCodec.SCHEMA_VERSION,
    val integrity: ProfileArchiveIntegrity? = null,
)

data class ProfileArchiveIntegrity(
    val recordCount: Int,
    val templateCount: Int,
    val overrideCount: Int,
    val holidayCount: Int,
    val adjustmentCount: Int,
    val closeoutCount: Int,
    val dateFrom: String? = null,
    val dateTo: String? = null,
)

class ProfileArchiveFormatException(message: String) : IllegalArgumentException(message)

/**
 * Versioned single-profile container. The nested payload is encoded by the
 * existing backup codec so validation, field defaults and schema compatibility
 * stay in one place. The outer metadata allows inspecting an archive without
 * silently treating it as a whole-database restore.
 */
object ProfileArchiveCodec {
    const val FORMAT = "work-ledger-profile"
    const val SCHEMA_VERSION = 1
    const val MAX_CHARS = 8 * 1024 * 1024

    fun encode(archive: ProfileArchive): String {
        require(archive.profile.id.isNotBlank()) { "工作档案 ID 不能为空" }
        if (archive.schemaVersion != SCHEMA_VERSION) {
            throw ProfileArchiveFormatException("暂不支持这个单工作档案格式版本")
        }

        val integrity = archive.integrity ?: archive.integrity()
        val payload = syntheticBackup(archive)
        val payloadJson = JSONObject(BackupCodec.encode(payload))
        val root = JSONObject()
            .put("format", FORMAT)
            .put("schemaVersion", SCHEMA_VERSION)
            .put("appVersion", archive.appVersion)
            .put("exportedAt", archive.exportedAt)
            .put("profile", profileToJson(archive.profile))
            .put("integrity", integrityToJson(integrity))
            .put("payload", payloadJson)
            .put("payloadSha256", sha256(payloadJson.toString()))
        return root.toString(2)
    }

    fun decode(text: String): ProfileArchive {
        if (text.isBlank()) throw ProfileArchiveFormatException("工作档案文件为空")
        if (text.length > MAX_CHARS) throw ProfileArchiveFormatException("工作档案文件超过 8 MB")

        return try {
            val root = JSONObject(text)
            if (root.optString("format") != FORMAT) {
                throw ProfileArchiveFormatException("这不是记一笔的单工作档案文件")
            }
            if (root.optInt("schemaVersion", -1) != SCHEMA_VERSION) {
                throw ProfileArchiveFormatException("暂不支持这个单工作档案格式版本")
            }
            val appVersion = root.requiredString("appVersion")
            if (appVersion.length > 40) throw ProfileArchiveFormatException("来源版本信息无效")
            val exportedAt = root.requiredString("exportedAt")
            runCatching { Instant.parse(exportedAt) }
                .getOrElse { throw ProfileArchiveFormatException("导出时间格式无效") }

            val profile = profileFromJson(root.requiredObject("profile"))
            val payloadJson = root.optJSONObject("payload")
                ?: throw ProfileArchiveFormatException("工作档案缺少数据主体")
            val expectedDigest = root.optString("payloadSha256")
                .takeIf(String::isNotBlank)
                ?: throw ProfileArchiveFormatException("工作档案缺少校验值")
            val actualDigest = sha256(payloadJson.toString())
            if (!actualDigest.equals(expectedDigest, ignoreCase = true)) {
                throw ProfileArchiveFormatException("工作档案校验失败，文件可能已损坏")
            }

            val payload = BackupCodec.decode(payloadJson.toString())
            if (payload.profiles.size != 1) {
                throw ProfileArchiveFormatException("单工作档案只能包含一份工作")
            }
            val source = payload.profiles.single()
            if (source.profile.id != DEFAULT_PROFILE_ID) {
                throw ProfileArchiveFormatException("单工作档案的数据主体无效")
            }
            val records = payload.records.map { it.copy(profileId = profile.id) }
            val templates = payload.shiftTemplates.map {
                it.copy(profileId = profile.id)
            }
            val adjustments = payload.incomeAdjustments.map {
                it.copy(profileId = profile.id)
            }
            val closeouts = payload.closeouts.map {
                it.copy(profileId = profile.id)
            }
            val declared = root.optJSONObject("integrity")?.let(::integrityFromJson)
            val actual = ProfileArchiveIntegrity(
                recordCount = records.size,
                templateCount = templates.size,
                overrideCount = payload.calendarOverrides.size,
                holidayCount = payload.holidayEntries.size,
                adjustmentCount = adjustments.size,
                closeoutCount = closeouts.size,
                dateFrom = records.minOfOrNull(WorkDay::date)?.toString(),
                dateTo = records.maxOfOrNull(WorkDay::date)?.toString(),
            )
            if (declared != null && declared != actual) {
                throw ProfileArchiveFormatException("工作档案完整性校验失败")
            }
            ProfileArchive(
                appVersion = appVersion,
                exportedAt = exportedAt,
                profile = profile,
                settings = source.settings,
                records = records.sortedBy(WorkDay::date),
                shiftTemplates = templates.sortedWith(
                    compareBy<ShiftTemplate> { it.sortOrder }.thenBy { it.createdAt },
                ),
                calendarOverrides = payload.calendarOverrides.sortedBy { it.date },
                holidayEntries = payload.holidayEntries.sortedBy { it.start },
                incomeAdjustments = adjustments.sortedWith(
                    compareBy<IncomeAdjustment> { it.cycleStart }.thenBy { it.createdAt },
                ),
                closeouts = closeouts.sortedWith(
                    compareBy<CycleCloseout> { it.cycleStart }.thenBy { it.version },
                ),
                schemaVersion = SCHEMA_VERSION,
                integrity = declared ?: actual,
            )
        } catch (error: ProfileArchiveFormatException) {
            throw error
        } catch (_: Exception) {
            throw ProfileArchiveFormatException("工作档案结构不完整或内容已损坏")
        }
    }

    private fun syntheticBackup(archive: ProfileArchive): WorkLedgerBackup {
        val syntheticProfile = WorkProfile(
            id = DEFAULT_PROFILE_ID,
            name = archive.profile.name,
            colorKey = archive.profile.colorKey,
            sortOrder = 0,
            createdAt = archive.profile.createdAt,
            updatedAt = archive.profile.updatedAt,
        )
        return WorkLedgerBackup(
            appVersion = archive.appVersion,
            exportedAt = archive.exportedAt,
            records = archive.records.map {
                it.copy(id = 0, profileId = DEFAULT_PROFILE_ID)
            },
            shiftTemplates = shiftTemplatesForArchive(archive).map {
                it.copy(profileId = DEFAULT_PROFILE_ID)
            },
            settings = archive.settings.copy(onboardingComplete = true),
            calendarOverrides = archive.calendarOverrides,
            holidayEntries = archive.holidayEntries,
            profiles = listOf(
                ProfileBackup(
                    profile = syntheticProfile,
                    settings = archive.settings.copy(onboardingComplete = true),
                ),
            ),
            activeProfileId = DEFAULT_PROFILE_ID,
            incomeAdjustments = archive.incomeAdjustments.map {
                it.copy(id = 0, profileId = DEFAULT_PROFILE_ID)
            },
            closeouts = archive.closeouts.map {
                it.copy(id = 0, profileId = DEFAULT_PROFILE_ID)
            },
        )
    }

    private fun ProfileArchive.integrity() = ProfileArchiveIntegrity(
        recordCount = records.size,
        templateCount = shiftTemplatesForArchive(this).size,
        overrideCount = calendarOverrides.size,
        holidayCount = holidayEntries.size,
        adjustmentCount = incomeAdjustments.size,
        closeoutCount = closeouts.size,
        dateFrom = records.minOfOrNull(WorkDay::date)?.toString(),
        dateTo = records.maxOfOrNull(WorkDay::date)?.toString(),
    )

    private fun shiftTemplatesForArchive(archive: ProfileArchive): List<ShiftTemplate> {
        val templates = archive.shiftTemplates.toMutableList()
        DefaultShiftTemplates.all.forEach { builtIn ->
            if (templates.none { it.id == builtIn.id }) {
                templates += builtIn.copy(profileId = archive.profile.id)
            }
        }
        return templates
    }

    private fun profileToJson(profile: WorkProfile): JSONObject = JSONObject()
        .put("id", profile.id)
        .put("name", profile.name)
        .put("colorKey", profile.colorKey.name)
        .put("sortOrder", profile.sortOrder)
        .put("createdAt", profile.createdAt)
        .put("updatedAt", profile.updatedAt)

    private fun profileFromJson(json: JSONObject): WorkProfile {
        val id = json.requiredString("id")
        if (id.length > 120) throw ProfileArchiveFormatException("工作档案 ID 无效")
        val name = json.requiredString("name").trim().take(20)
        if (name.isBlank()) throw ProfileArchiveFormatException("工作档案名称为空")
        val color = ShiftColorKey.entries.firstOrNull {
            it.name == json.optString("colorKey")
        } ?: ShiftColorKey.BLUE
        return WorkProfile(
            id = id,
            name = name,
            colorKey = color,
            sortOrder = json.optInt("sortOrder", 0),
            createdAt = json.optLong("createdAt", 0L),
            updatedAt = json.optLong("updatedAt", 0L),
        )
    }

    private fun integrityToJson(integrity: ProfileArchiveIntegrity): JSONObject =
        JSONObject()
            .put("records", integrity.recordCount)
            .put("templates", integrity.templateCount)
            .put("overrides", integrity.overrideCount)
            .put("holidays", integrity.holidayCount)
            .put("adjustments", integrity.adjustmentCount)
            .put("closeouts", integrity.closeoutCount)
            .put("dateFrom", integrity.dateFrom ?: JSONObject.NULL)
            .put("dateTo", integrity.dateTo ?: JSONObject.NULL)

    private fun integrityFromJson(json: JSONObject): ProfileArchiveIntegrity =
        ProfileArchiveIntegrity(
            recordCount = json.optInt("records", -1),
            templateCount = json.optInt("templates", -1),
            overrideCount = json.optInt("overrides", -1),
            holidayCount = json.optInt("holidays", -1),
            adjustmentCount = json.optInt("adjustments", -1),
            closeoutCount = json.optInt("closeouts", -1),
            dateFrom = json.stringOrNull("dateFrom"),
            dateTo = json.stringOrNull("dateTo"),
        )

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }

    private fun JSONObject.requiredString(key: String): String =
        optString(key).takeIf(String::isNotBlank)
            ?: throw ProfileArchiveFormatException("工作档案缺少 $key")

    private fun JSONObject.requiredObject(key: String): JSONObject =
        optJSONObject(key)
            ?: throw ProfileArchiveFormatException("工作档案缺少 $key")

    private fun JSONObject.stringOrNull(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf(String::isNotBlank)
}
