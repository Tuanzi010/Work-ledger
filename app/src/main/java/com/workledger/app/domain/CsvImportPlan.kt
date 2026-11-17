package com.workledger.app.domain

import com.workledger.app.data.CsvImportResult
import java.time.LocalDate

enum class CsvImportCategory {
    ADD,
    OVERWRITE,
    SAME,
    SKIP,
    INVALID,
}

/** One parsed CSV date and the decision that will be applied to the current profile. */
data class CsvImportPlanItem(
    val incoming: WorkDay,
    val existing: WorkDay?,
    val selected: Boolean,
    val differenceSummary: String = "",
) {
    val category: CsvImportCategory
        get() = when {
            existing == null -> CsvImportCategory.ADD
            sameCsvContent(existing, incoming) -> CsvImportCategory.SAME
            selected -> CsvImportCategory.OVERWRITE
            else -> CsvImportCategory.SKIP
        }

    val canSelect: Boolean
        get() = existing != null

    val changesExistingRecord: Boolean
        get() = existing != null && !sameCsvContent(existing, incoming)
}

/**
 * Immutable import preview. Existing dates are intentionally unselected until
 * the user opts in, so an old CSV can never replace current records by default.
 */
data class CsvImportPlan(
    val items: List<CsvImportPlanItem>,
    val invalidRowCount: Int,
    val duplicateRowCount: Int,
    val sourceRowCount: Int,
) {
    val addCount: Int
        get() = items.count { it.category == CsvImportCategory.ADD && it.selected }

    val overwriteCount: Int
        get() = items.count { it.category == CsvImportCategory.OVERWRITE }

    val sameCount: Int
        get() = items.count { it.category == CsvImportCategory.SAME }

    val skipCount: Int
        get() = items.count { it.category == CsvImportCategory.SKIP }

    val invalidCount: Int
        get() = invalidRowCount + duplicateRowCount

    val selectedWriteCount: Int
        get() = items.count(CsvImportPlanItem::selected)

    val hasWrites: Boolean
        get() = selectedWriteCount > 0

    val existingDates: Set<LocalDate>
        get() = items.mapNotNull { item -> item.existing?.date }.toSet()

    fun withSelectedOverwriteDates(dates: Set<LocalDate>): CsvImportPlan = copy(
        items = items.map { item ->
            if (item.existing == null) {
                item
            } else {
                item.copy(selected = item.existing.date in dates)
            }
        },
    )

    fun selectedRecords(
        profileId: String,
        timestamp: Long,
    ): List<WorkDay> = items.mapNotNull { item ->
        if (!item.selected) return@mapNotNull null
        item.incoming.copy(
            id = item.existing?.id ?: 0,
            profileId = profileId,
            createdAt = item.existing?.createdAt
                ?: item.incoming.createdAt.takeIf { it > 0 }
                ?: timestamp,
            updatedAt = timestamp,
        )
    }.sortedBy(WorkDay::date)
}

object CsvImportPlanner {
    fun build(
        result: CsvImportResult,
        currentRecords: List<WorkDay>,
        targetProfileId: String = DEFAULT_PROFILE_ID,
    ): CsvImportPlan {
        val existingByDate = currentRecords
            .asSequence()
            .filter { it.profileId == targetProfileId }
            .associateBy(WorkDay::date)
        val items = result.days
            .sortedBy(WorkDay::date)
            .map { incoming ->
                val existing = existingByDate[incoming.date]
                CsvImportPlanItem(
                    incoming = incoming,
                    existing = existing,
                    selected = existing == null,
                    differenceSummary = existing?.let { current ->
                        differenceSummary(current, incoming)
                    }.orEmpty(),
                )
            }
        return CsvImportPlan(
            items = items,
            invalidRowCount = result.skippedRows,
            duplicateRowCount = result.duplicateDates,
            sourceRowCount = result.rowCount,
        )
    }

    private fun differenceSummary(existing: WorkDay, incoming: WorkDay): String {
        if (sameCsvContent(existing, incoming)) return ""
        return buildList {
            if (existing.status != incoming.status) add("状态")
            if (existing.shift != incoming.shift) add("班次")
            if (existing.totalMinutes != incoming.totalMinutes) add("总工时")
            if (existing.overtimeMinutes != incoming.overtimeMinutes) add("加班")
            if (existing.startMinuteOfDay != incoming.startMinuteOfDay ||
                existing.endMinuteOfDay != incoming.endMinuteOfDay
            ) {
                add("起止时间")
            }
            if (existing.breakMinutes != incoming.breakMinutes) add("休息")
            if (existing.timeRoundingMinutes != incoming.timeRoundingMinutes) add("取整")
            if (existing.shiftTemplateId != incoming.shiftTemplateId ||
                existing.shiftTemplateName != incoming.shiftTemplateName ||
                existing.shiftShortLabel != incoming.shiftShortLabel ||
                existing.shiftColorKey != incoming.shiftColorKey
            ) {
                add("班次模板")
            }
            if (existing.leaveType != incoming.leaveType ||
                existing.leavePortion != incoming.leavePortion ||
                existing.leavePaid != incoming.leavePaid
            ) {
                add("请假")
            }
            if (existing.note != incoming.note) add("备注")
        }.joinToString("、")
    }
}

internal fun sameCsvContent(first: WorkDay, second: WorkDay): Boolean =
    first.status == second.status &&
        first.shift == second.shift &&
        first.totalMinutes == second.totalMinutes &&
        first.overtimeMinutes == second.overtimeMinutes &&
        first.startMinuteOfDay == second.startMinuteOfDay &&
        first.endMinuteOfDay == second.endMinuteOfDay &&
        first.breakMinutes == second.breakMinutes &&
        first.timeRoundingMinutes == second.timeRoundingMinutes &&
        first.shiftTemplateId == second.shiftTemplateId &&
        first.shiftTemplateName == second.shiftTemplateName &&
        first.shiftShortLabel == second.shiftShortLabel &&
        first.shiftColorKey == second.shiftColorKey &&
        first.leaveType == second.leaveType &&
        first.leavePortion == second.leavePortion &&
        first.leavePaid == second.leavePaid &&
        first.note == second.note
