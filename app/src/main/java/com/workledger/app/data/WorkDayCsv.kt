package com.workledger.app.data

import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.LeavePortion
import com.workledger.app.domain.LeaveType
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkLedgerMath
import java.time.LocalDate
import java.util.Locale

enum class CsvField(
    val canonical: String,
    val label: String,
    val required: Boolean,
    val aliases: Set<String>,
) {
    DATE("date", "日期", true, setOf("date", "日期")),
    STATUS("status", "状态", true, setOf("status", "状态")),
    SHIFT("shift", "班次", true, setOf("shift", "班次")),
    TOTAL_MINUTES(
        "totalMinutes",
        "总分钟",
        true,
        setOf("totalminutes", "总分钟", "总工时", "工时分钟"),
    ),
    OVERTIME_MINUTES(
        "overtimeMinutes",
        "加班分钟",
        false,
        setOf("overtimeminutes", "加班分钟", "加班工时"),
    ),
    NOTE("note", "备注", false, setOf("note", "备注", "说明")),
    START_MINUTE(
        "startMinuteOfDay",
        "开始分钟",
        false,
        setOf("startminuteofday", "开始分钟", "上班分钟"),
    ),
    END_MINUTE(
        "endMinuteOfDay",
        "结束分钟",
        false,
        setOf("endminuteofday", "结束分钟", "下班分钟"),
    ),
    BREAK_MINUTES(
        "breakMinutes",
        "休息分钟",
        false,
        setOf("breakminutes", "休息分钟", "休息时长"),
    ),
    ROUNDING_MINUTES(
        "timeRoundingMinutes",
        "取整分钟",
        false,
        setOf("timeroundingminutes", "取整分钟", "时间取整"),
    ),
    SHIFT_TEMPLATE_ID(
        "shiftTemplateId",
        "班次 ID",
        false,
        setOf("shifttemplateid", "班次id", "模板id"),
    ),
    SHIFT_TEMPLATE_NAME(
        "shiftTemplateName",
        "班次名称",
        false,
        setOf("shifttemplatename", "班次名称", "模板名称"),
    ),
    SHIFT_SHORT_LABEL(
        "shiftShortLabel",
        "班次简称",
        false,
        setOf("shiftshortlabel", "班次简称", "模板简称"),
    ),
    SHIFT_COLOR_KEY(
        "shiftColorKey",
        "班次颜色",
        false,
        setOf("shiftcolorkey", "班次颜色", "颜色"),
    ),
    LEAVE_TYPE(
        "leaveType",
        "请假类型",
        false,
        setOf("leavetype", "请假类型"),
    ),
    LEAVE_PORTION(
        "leavePortion",
        "请假时长",
        false,
        setOf("leaveportion", "请假时长", "请假半天"),
    ),
    LEAVE_PAID(
        "leavePaid",
        "请假计薪",
        false,
        setOf("leavepaid", "请假计薪", "计薪"),
    ),
}

data class CsvMappedField(
    val field: CsvField,
    val columnIndex: Int,
    val sourceHeader: String,
)

data class CsvFieldMappingReport(
    val hasHeader: Boolean = false,
    val mappedFields: List<CsvMappedField> = emptyList(),
    val missingOptionalFields: List<CsvField> = emptyList(),
    val ignoredHeaders: List<String> = emptyList(),
) {
    val mappedCount: Int
        get() = mappedFields.size

    val missingRequiredFields: List<CsvField>
        get() = CsvField.entries.filter { field ->
            field.required && mappedFields.none { it.field == field }
        }

    internal fun columnOf(field: CsvField): Int? =
        mappedFields.firstOrNull { it.field == field }?.columnIndex
}

data class CsvRowIssue(
    val rowNumber: Int,
    val reason: String,
)

data class CsvDuplicateDate(
    val date: LocalDate,
    val rowNumbers: List<Int>,
)

data class CsvImportResult(
    val days: List<WorkDay>,
    val skippedRows: Int,
    val duplicateDates: Int,
    val rowCount: Int = days.size + skippedRows,
    val mapping: CsvFieldMappingReport = CsvFieldMappingReport(),
    val rowIssues: List<CsvRowIssue> = emptyList(),
    val duplicateDateDetails: List<CsvDuplicateDate> = emptyList(),
)

object WorkDayCsv {
    const val HEADER =
        "date,status,shift,totalMinutes,overtimeMinutes,note," +
            "startMinuteOfDay,endMinuteOfDay,breakMinutes,timeRoundingMinutes," +
            "shiftTemplateId,shiftTemplateName,shiftShortLabel,shiftColorKey," +
            "leaveType,leavePortion,leavePaid"
    private const val UTF8_BOM = "\uFEFF"
    private const val MAX_REPORTED_ISSUES = 50

    fun encode(days: List<WorkDay>): String = buildString {
        // Excel on Windows needs the BOM to open Chinese notes with the right encoding.
        append(UTF8_BOM).append(HEADER).append("\r\n")
        days.sortedBy(WorkDay::date).forEach { day ->
            append(day.date).append(',')
            append(day.status.name).append(',')
            append(day.shift.name).append(',')
            append(day.totalMinutes).append(',')
            append(day.overtimeMinutes?.toString().orEmpty()).append(',')
            append(escape(day.note)).append(',')
            append(day.startMinuteOfDay?.toString().orEmpty()).append(',')
            append(day.endMinuteOfDay?.toString().orEmpty()).append(',')
            append(day.breakMinutes?.toString().orEmpty()).append(',')
            append(day.timeRoundingMinutes?.toString().orEmpty()).append(',')
            append(escape(day.shiftTemplateId.orEmpty())).append(',')
            append(escape(day.shiftTemplateName.orEmpty())).append(',')
            append(escape(day.shiftShortLabel.orEmpty())).append(',')
            append(day.shiftColorKey?.name.orEmpty()).append(',')
            append(day.leaveType?.name.orEmpty()).append(',')
            append(day.leavePortion.name).append(',')
            append(if (day.leavePaid) "true" else "false").append("\r\n")
        }
    }

    fun decode(text: String): CsvImportResult {
        val numberedRows = parseRecords(text.removePrefix(UTF8_BOM))
            .mapIndexed { index, row -> index + 1 to row }
            .filter { (_, row) -> row.any(String::isNotBlank) }
        val layout = parseLayout(numberedRows)
        var skipped = 0
        var duplicates = 0
        val issues = mutableListOf<CsvRowIssue>()
        val byDate = linkedMapOf<LocalDate, WorkDay>()
        val rowsByDate = linkedMapOf<LocalDate, MutableList<Int>>()

        layout.rows.forEach { (rowNumber, row) ->
            when (val parsed = parseRow(row, layout.mapping)) {
                is RowParseResult.Valid -> {
                    byDate[parsed.day.date] = parsed.day
                    rowsByDate.getOrPut(parsed.day.date, ::mutableListOf).add(rowNumber)
                }

                is RowParseResult.Invalid -> {
                    skipped += 1
                    if (issues.size < MAX_REPORTED_ISSUES) {
                        issues += CsvRowIssue(rowNumber, parsed.reason)
                    }
                }
            }
        }

        val duplicateDetails = rowsByDate
            .filterValues { it.size > 1 }
            .map { (date, rows) ->
                duplicates += rows.size - 1
                CsvDuplicateDate(date, rows.toList())
            }
            .sortedBy(CsvDuplicateDate::date)

        return CsvImportResult(
            days = byDate.values.sortedBy(WorkDay::date),
            skippedRows = skipped,
            duplicateDates = duplicates,
            rowCount = layout.rows.size,
            mapping = layout.mapping,
            rowIssues = issues,
            duplicateDateDetails = duplicateDetails,
        )
    }

    private data class CsvLayout(
        val mapping: CsvFieldMappingReport,
        val rows: List<Pair<Int, List<String>>>,
    )

    private sealed interface RowParseResult {
        data class Valid(val day: WorkDay) : RowParseResult
        data class Invalid(val reason: String) : RowParseResult
    }

    private fun parseLayout(
        numberedRows: List<Pair<Int, List<String>>>,
    ): CsvLayout {
        val first = numberedRows.firstOrNull()?.second.orEmpty()
        val recognizedInFirst = first.count { resolveField(it) != null }
        val hasHeader = resolveField(first.firstOrNull().orEmpty()) == CsvField.DATE ||
            recognizedInFirst >= 2
        if (!hasHeader) {
            return CsvLayout(
                mapping = CsvFieldMappingReport(
                    hasHeader = false,
                    mappedFields = CsvField.entries.map { field ->
                        CsvMappedField(
                            field = field,
                            columnIndex = field.ordinal,
                            sourceHeader = field.canonical,
                        )
                    },
                ),
                rows = numberedRows,
            )
        }

        val mapped = mutableListOf<CsvMappedField>()
        val ignored = mutableListOf<String>()
        first.forEachIndexed { index, rawHeader ->
            val header = rawHeader.trim()
            val field = resolveField(header)
            if (field == null) {
                if (header.isNotEmpty()) ignored += header
            } else if (mapped.any { it.field == field }) {
                if (header.isNotEmpty()) ignored += "$header（重复列）"
            } else {
                mapped += CsvMappedField(field, index, header)
            }
        }
        val missingOptional = CsvField.entries.filter { field ->
            !field.required && mapped.none { it.field == field }
        }
        return CsvLayout(
            mapping = CsvFieldMappingReport(
                hasHeader = true,
                mappedFields = mapped.sortedBy { it.field.ordinal },
                missingOptionalFields = missingOptional,
                ignoredHeaders = ignored,
            ),
            rows = numberedRows.drop(1),
        )
    }

    private fun parseRow(
        row: List<String>,
        mapping: CsvFieldMappingReport,
    ): RowParseResult {
        fun cell(field: CsvField): String {
            val index = mapping.columnOf(field) ?: return ""
            return row.getOrNull(index)?.trim().orEmpty()
        }

        val missingRequired = mapping.missingRequiredFields
        if (missingRequired.isNotEmpty()) {
            return RowParseResult.Invalid(
                "缺少必填列：${missingRequired.joinToString("、", transform = CsvField::label)}",
            )
        }

        val date = runCatching { LocalDate.parse(cell(CsvField.DATE)) }.getOrNull()
            ?: return RowParseResult.Invalid("日期无效")
        val status = parseStatus(cell(CsvField.STATUS))
            ?: return RowParseResult.Invalid("状态无效")
        val shift = parseShift(cell(CsvField.SHIFT))
            ?: return RowParseResult.Invalid("班次无效")
        val total = cell(CsvField.TOTAL_MINUTES).toIntOrNull()
            ?: return RowParseResult.Invalid("总分钟不是有效整数")
        if (total !in 0..WorkLedgerMath.MAX_DAY_MINUTES) {
            return RowParseResult.Invalid("总分钟超出范围")
        }

        val overtimeText = cell(CsvField.OVERTIME_MINUTES)
        val overtime = if (overtimeText.isEmpty()) {
            null
        } else {
            overtimeText.toIntOrNull()
                ?: return RowParseResult.Invalid("加班分钟不是有效整数")
        }
        val startText = cell(CsvField.START_MINUTE)
        val endText = cell(CsvField.END_MINUTE)
        if (startText.isEmpty() != endText.isEmpty()) {
            return RowParseResult.Invalid("开始与结束时间必须同时填写")
        }
        val start = startText.takeIf(String::isNotEmpty)?.toIntOrNull()
        val end = endText.takeIf(String::isNotEmpty)?.toIntOrNull()
        if (startText.isNotEmpty() && (start == null || end == null)) {
            return RowParseResult.Invalid("开始或结束时间不是有效整数")
        }
        if (start != null && start !in 0 until WorkLedgerMath.MINUTES_PER_DAY) {
            return RowParseResult.Invalid("开始分钟超出范围")
        }
        if (end != null && end !in 0 until WorkLedgerMath.MINUTES_PER_DAY) {
            return RowParseResult.Invalid("结束分钟超出范围")
        }

        val breakText = cell(CsvField.BREAK_MINUTES)
        val breakMinutes = breakText.takeIf(String::isNotEmpty)?.toIntOrNull()
        if (breakText.isNotEmpty() && breakMinutes == null) {
            return RowParseResult.Invalid("休息分钟不是有效整数")
        }
        if (breakMinutes != null && breakMinutes !in 0..WorkLedgerMath.MAX_DAY_MINUTES) {
            return RowParseResult.Invalid("休息分钟超出范围")
        }

        val roundingText = cell(CsvField.ROUNDING_MINUTES)
        val rounding = roundingText.takeIf(String::isNotEmpty)?.toIntOrNull()
        if (roundingText.isNotEmpty() && rounding == null) {
            return RowParseResult.Invalid("取整分钟不是有效整数")
        }
        if (rounding != null && rounding !in WorkLedgerMath.supportedTimeRounding) {
            return RowParseResult.Invalid("取整分钟不受支持")
        }

        val colorText = cell(CsvField.SHIFT_COLOR_KEY)
        val colorKey = colorText.takeIf(String::isNotEmpty)?.let { stored ->
            ShiftColorKey.entries.firstOrNull { it.name == stored }
                ?: return RowParseResult.Invalid("班次颜色无效")
        }
        val leaveTypeText = cell(CsvField.LEAVE_TYPE)
        val leaveType = leaveTypeText.takeIf(String::isNotEmpty)?.let { stored ->
            parseLeaveType(stored)
                ?: return RowParseResult.Invalid("请假类型无效")
        }
        val leavePortionText = cell(CsvField.LEAVE_PORTION)
        val leavePortion = leavePortionText.takeIf(String::isNotEmpty)?.let { stored ->
            parseLeavePortion(stored)
                ?: return RowParseResult.Invalid("请假时长无效")
        } ?: LeavePortion.FULL
        val leavePaid = when (cell(CsvField.LEAVE_PAID).lowercase(Locale.ROOT)) {
            "", "false", "0", "否", "不计薪" -> false
            "true", "1", "是", "计薪" -> true
            else -> return RowParseResult.Invalid("请假计薪值无效")
        }

        val timed = if (start != null && end != null) {
            WorkLedgerMath.calculateTimedWork(
                startMinuteOfDay = start,
                endMinuteOfDay = end,
                breakMinutes = breakMinutes ?: 0,
                timeRoundingMinutes = rounding ?: 1,
            ) ?: return RowParseResult.Invalid("起止时间无法计算有效工时")
        } else {
            null
        }
        val normalizedTotal = when {
            status != DayStatus.WORKING -> 0
            timed != null -> timed.roundedMinutes
            else -> total
        }
        if (status == DayStatus.WORKING && normalizedTotal <= 0) {
            return RowParseResult.Invalid("上班记录必须包含有效工时")
        }
        if (
            status == DayStatus.WORKING &&
            overtime != null &&
            overtime !in 0..normalizedTotal
        ) {
            return RowParseResult.Invalid("加班分钟不能超过总工时")
        }
        val normalizedOvertime = overtime.takeIf { status == DayStatus.WORKING }
        val templateId = cell(CsvField.SHIFT_TEMPLATE_ID).take(80)
        val templateName = cell(CsvField.SHIFT_TEMPLATE_NAME).take(40)
        val shortLabel = cell(CsvField.SHIFT_SHORT_LABEL).take(4)

        return RowParseResult.Valid(
            WorkDay(
                date = date,
                status = status,
                shift = shift,
                totalMinutes = normalizedTotal,
                regularMinutes = if (
                    status == DayStatus.WORKING &&
                    normalizedOvertime != null
                ) {
                    normalizedTotal - normalizedOvertime
                } else {
                    null
                },
                overtimeMinutes = normalizedOvertime,
                startMinuteOfDay = start?.takeIf { status == DayStatus.WORKING },
                endMinuteOfDay = end?.takeIf { status == DayStatus.WORKING },
                breakMinutes = (breakMinutes ?: if (timed != null) 0 else null)
                    ?.takeIf { status == DayStatus.WORKING },
                timeRoundingMinutes = (rounding ?: if (timed != null) 1 else null)
                    ?.takeIf { status == DayStatus.WORKING },
                shiftTemplateId = templateId
                    .takeIf { status == DayStatus.WORKING && it.isNotEmpty() },
                shiftTemplateName = templateName
                    .takeIf { status == DayStatus.WORKING && it.isNotEmpty() },
                shiftShortLabel = shortLabel
                    .takeIf { status == DayStatus.WORKING && it.isNotEmpty() },
                shiftColorKey = colorKey.takeIf { status == DayStatus.WORKING },
                leaveType = leaveType.takeIf { status == DayStatus.LEAVE },
                leavePortion = leavePortion.takeIf { status == DayStatus.LEAVE }
                    ?: LeavePortion.FULL,
                leavePaid = leavePaid && status == DayStatus.LEAVE,
                note = cell(CsvField.NOTE).take(200),
            ),
        )
    }

    private fun resolveField(header: String): CsvField? {
        val normalized = normalizeAlias(header.removePrefix(UTF8_BOM))
        if (normalized.isEmpty()) return null
        return CsvField.entries.firstOrNull { field ->
            normalized in field.aliases.map(::normalizeAlias)
        }
    }

    private fun normalizeAlias(value: String): String = value
        .trim()
        .lowercase(Locale.ROOT)
        .replace("_", "")
        .replace("-", "")
        .replace(" ", "")

    private fun parseStatus(value: String): DayStatus? =
        when (value.trim().uppercase(Locale.ROOT)) {
            "WORKING", "上班" -> DayStatus.WORKING
            "REST", "休息" -> DayStatus.REST
            "LEAVE", "请假" -> DayStatus.LEAVE
            else -> null
        }

    private fun parseShift(value: String): ShiftType? =
        when (value.trim().uppercase(Locale.ROOT)) {
            "DAY", "白班" -> ShiftType.DAY
            "NIGHT", "夜班" -> ShiftType.NIGHT
            else -> null
        }

    private fun parseLeaveType(value: String): LeaveType? =
        when (value.trim().uppercase(Locale.ROOT)) {
            "ANNUAL", "年假" -> LeaveType.ANNUAL
            "SICK", "病假" -> LeaveType.SICK
            "PERSONAL", "事假" -> LeaveType.PERSONAL
            "COMP_TIME", "COMP", "调休" -> LeaveType.COMP_TIME
            else -> null
        }

    private fun parseLeavePortion(value: String): LeavePortion? =
        when (value.trim().uppercase(Locale.ROOT)) {
            "FULL", "全天" -> LeavePortion.FULL
            "MORNING", "上午半天", "上午" -> LeavePortion.MORNING
            "AFTERNOON", "下午半天", "下午" -> LeavePortion.AFTERNOON
            else -> null
        }

    private fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun parseRecords(text: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var index = 0

        while (index < text.length) {
            val char = text[index]
            when {
                inQuotes -> {
                    if (char == '"') {
                        if (index + 1 < text.length && text[index + 1] == '"') {
                            field.append('"')
                            index += 1
                        } else {
                            inQuotes = false
                        }
                    } else {
                        field.append(char)
                    }
                }

                char == '"' -> inQuotes = true
                char == ',' -> {
                    row += field.toString()
                    field.clear()
                }

                char == '\r' || char == '\n' -> {
                    if (
                        char == '\r' &&
                        index + 1 < text.length &&
                        text[index + 1] == '\n'
                    ) {
                        index += 1
                    }
                    row += field.toString()
                    field.clear()
                    records += row.toList()
                    row.clear()
                }

                else -> field.append(char)
            }
            index += 1
        }

        if (field.isNotEmpty() || row.isNotEmpty()) {
            row += field.toString()
            records += row.toList()
        }
        return records
    }
}
