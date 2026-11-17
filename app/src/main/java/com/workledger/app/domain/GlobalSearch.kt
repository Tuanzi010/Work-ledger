package com.workledger.app.domain

import java.util.Locale

data class GlobalSearchResults(
    val records: List<WorkDay> = emptyList(),
    val settings: List<SettingsSearchEntry> = emptyList(),
    val recordTemplates: List<RecordTemplate> = emptyList(),
    val shiftTemplates: List<ShiftTemplate> = emptyList(),
    val licenses: List<OpenSourceEntry> = emptyList(),
) {
    val totalCount: Int
        get() = records.size +
            settings.size +
            recordTemplates.size +
            shiftTemplates.size +
            licenses.size

    val isEmpty: Boolean
        get() = totalCount == 0
}

/**
 * 全库搜索只在本机数据上运行。结果按类型分组并限制数量，
 * 避免一次查询把整个历史记录铺满搜索结果页。
 */
object GlobalSearch {
    const val MAX_RECORDS = 12
    const val MAX_SETTINGS = 8
    const val MAX_RECORD_TEMPLATES = 6
    const val MAX_SHIFT_TEMPLATES = 6
    const val MAX_LICENSES = 6

    fun search(
        query: String,
        records: List<WorkDay>,
        settings: UserSettings,
        shiftTemplates: List<ShiftTemplate>,
    ): GlobalSearchResults {
        val normalized = normalize(query)
        if (normalized.isBlank()) return GlobalSearchResults()

        val matchingRecords = records
            .asSequence()
            .filter { record -> recordMatches(record, normalized) }
            .sortedWith(
                compareByDescending<WorkDay> { it.date }
                    .thenByDescending { it.updatedAt },
            )
            .take(MAX_RECORDS)
            .toList()

        val matchingRecordTemplates = if (settings.recordTemplatesEnabled) {
            settings.recordTemplates
                .asSequence()
                .filter { template ->
                    matches(
                        normalized,
                        template.name,
                        template.note,
                        template.status.label,
                        template.shift.label,
                    )
                }
                .take(MAX_RECORD_TEMPLATES)
                .toList()
        } else {
            emptyList()
        }

        val matchingShiftTemplates = shiftTemplates
            .asSequence()
            .filter { template ->
                matches(
                    normalized,
                    template.name,
                    template.shortLabel,
                    template.colorKey.name,
                )
            }
            .take(MAX_SHIFT_TEMPLATES)
            .toList()

        return GlobalSearchResults(
            records = matchingRecords,
            settings = SettingsSearch.search(query).take(MAX_SETTINGS),
            recordTemplates = matchingRecordTemplates,
            shiftTemplates = matchingShiftTemplates,
            licenses = OpenSourceCatalog.search(query).take(MAX_LICENSES),
        )
    }

    private fun recordMatches(record: WorkDay, normalizedQuery: String): Boolean {
        val date = record.date
        return matches(
            normalizedQuery,
            date.toString(),
            "${date.year}年${date.monthValue}月${date.dayOfMonth}日",
            "${date.monthValue}月${date.dayOfMonth}日",
            record.note,
            record.status.label,
            record.shift.label,
            record.shiftTemplateName.orEmpty(),
            record.shiftShortLabel.orEmpty(),
            record.leaveType?.label.orEmpty(),
        )
    }

    private fun matches(query: String, vararg values: String): Boolean =
        values.any { value -> normalize(value).contains(query) }

    private fun normalize(value: String): String =
        value.trim().lowercase(Locale.ROOT)
}
