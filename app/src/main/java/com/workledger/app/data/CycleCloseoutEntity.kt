package com.workledger.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.workledger.app.domain.CloseoutCheckItem
import com.workledger.app.domain.CloseoutStatus
import com.workledger.app.domain.CycleCloseout
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.PayrollSettlementLine
import com.workledger.app.domain.PayrollSettlementLineCategory
import com.workledger.app.domain.PendingSeverity
import com.workledger.app.domain.WorkLedgerMath
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

@Entity(
    tableName = "cycle_closeouts",
    indices = [
        Index(
            value = ["profileId", "cycleStart", "version"],
            unique = true,
            name = "index_cycle_closeouts_profile_cycle_version",
        ),
    ],
)
data class CycleCloseoutEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val profileId: String,
    val cycleStart: String,
    val cycleEnd: String,
    val version: Int,
    val expectedPayCents: Long,
    val actualPayCents: Long?,
    val paidDate: String?,
    val note: String,
    val linesJson: String,
    val checkItemsJson: String,
    val sourceHashesJson: String,
    val fingerprint: String,
    val engineVersion: Int,
    val status: String,
    val closedAt: Long,
    val reopenedAt: Long?,
)

fun CycleCloseout.toEntity(): CycleCloseoutEntity = CycleCloseoutEntity(
    id = id,
    profileId = profileId,
    cycleStart = cycleStart.toString(),
    cycleEnd = cycleEnd.toString(),
    version = version,
    expectedPayCents = expectedPayCents,
    actualPayCents = actualPayCents,
    paidDate = paidDate?.toString(),
    note = note,
    linesJson = CycleCloseoutJson.linesToJson(lines),
    checkItemsJson = CycleCloseoutJson.checkItemsToJson(checkItems),
    sourceHashesJson = CycleCloseoutJson.sourceHashesToJson(
        sourceRecordHashes,
        sourceSettingsHash,
        sourceAdjustmentsHash,
        incomeMode,
    ),
    fingerprint = fingerprint,
    engineVersion = engineVersion,
    status = status.name,
    closedAt = closedAt,
    reopenedAt = reopenedAt,
)

fun CycleCloseoutEntity.toDomainOrNull(): CycleCloseout? = runCatching {
    val parsedHashes = CycleCloseoutJson.sourceHashesFromJson(sourceHashesJson)
    CycleCloseout(
        id = id,
        profileId = profileId,
        cycleStart = LocalDate.parse(cycleStart),
        cycleEnd = LocalDate.parse(cycleEnd),
        version = version,
        expectedPayCents = expectedPayCents,
        actualPayCents = actualPayCents,
        paidDate = paidDate?.let(LocalDate::parse),
        note = note,
        lines = CycleCloseoutJson.linesFromJson(linesJson),
        checkItems = CycleCloseoutJson.checkItemsFromJson(checkItemsJson),
        sourceRecordHashes = parsedHashes.records,
        sourceSettingsHash = parsedHashes.settingsHash,
        sourceAdjustmentsHash = parsedHashes.adjustmentsHash,
        incomeMode = parsedHashes.incomeMode,
        fingerprint = fingerprint,
        engineVersion = engineVersion,
        status = CloseoutStatus.entries.firstOrNull { it.name == status }
            ?: CloseoutStatus.CLOSED,
        closedAt = closedAt,
        reopenedAt = reopenedAt,
    )
}.getOrNull()

internal object CycleCloseoutJson {
    fun linesToJson(lines: List<PayrollSettlementLine>): String =
        JSONArray().apply {
            lines.forEach { line ->
                put(
                    JSONObject()
                        .put("label", line.label)
                        .put("amountCents", line.amountCents)
                        .put("detail", line.detail)
                        .put("category", line.category.name),
                )
            }
        }.toString()

    fun linesFromJson(text: String): List<PayrollSettlementLine> {
        val array = JSONArray(text)
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val amount = item.optLong("amountCents", 0L)
                require(amount in 0..WorkLedgerMath.MAX_MONEY_CENTS.toLong())
                add(
                    PayrollSettlementLine(
                        label = item.optString("label").take(80),
                        amountCents = amount,
                        detail = item.optString("detail").take(120),
                        category = PayrollSettlementLineCategory.entries
                            .firstOrNull { it.name == item.optString("category") }
                            ?: PayrollSettlementLineCategory.REGULAR,
                    ),
                )
            }
        }
    }

    fun checkItemsToJson(items: List<CloseoutCheckItem>): String =
        JSONArray().apply {
            items.forEach { item ->
                put(
                    JSONObject()
                        .put("id", item.id)
                        .put("severity", item.severity.name)
                        .put("title", item.title)
                        .put("detail", item.detail)
                        .put("resolved", item.resolved),
                )
            }
        }.toString()

    fun checkItemsFromJson(text: String): List<CloseoutCheckItem> {
        val array = JSONArray(text)
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(
                    CloseoutCheckItem(
                        id = item.optString("id").take(80),
                        severity = PendingSeverity.entries.firstOrNull {
                            it.name == item.optString("severity")
                        } ?: PendingSeverity.INFO,
                        title = item.optString("title").take(80),
                        detail = item.optString("detail").take(160),
                        resolved = item.optBoolean("resolved", false),
                    ),
                )
            }
        }
    }

    fun sourceHashesToJson(
        records: Map<LocalDate, String>,
        settings: String,
        adjustments: String,
        incomeMode: IncomeMode?,
    ): String = JSONObject()
        .put(
            "records",
            JSONObject().apply {
                records.toSortedMap().forEach { (date, hash) ->
                    put(date.toString(), hash)
                }
            },
        )
        .put("settings", settings)
        .put("adjustments", adjustments)
        .put("incomeMode", incomeMode?.name ?: JSONObject.NULL)
        .toString()

    fun sourceHashesFromJson(
        text: String,
    ): ParsedSourceHashes {
        val root = JSONObject(text)
        val recordJson = root.optJSONObject("records") ?: JSONObject()
        val records = recordJson.keys().asSequence()
            .mapNotNull { key ->
                runCatching {
                    LocalDate.parse(key) to recordJson.optString(key)
                }.getOrNull()
            }
            .toMap()
        val mode = if (root.has("incomeMode") && !root.isNull("incomeMode")) {
            IncomeMode.entries.firstOrNull { it.name == root.optString("incomeMode") }
        } else {
            null
        }
        return ParsedSourceHashes(
            records = records,
            settingsHash = root.optString("settings"),
            adjustmentsHash = root.optString("adjustments"),
            incomeMode = mode,
        )
    }
}

internal data class ParsedSourceHashes(
    val records: Map<LocalDate, String>,
    val settingsHash: String,
    val adjustmentsHash: String,
    val incomeMode: IncomeMode?,
)
