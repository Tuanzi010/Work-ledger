package com.workledger.app.domain

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object ReportExport {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val stampFormatter = DateTimeFormatter
        .ofPattern("yyyyMMdd'T'HHmmss'Z'", Locale.ROOT)
        .withZone(ZoneOffset.UTC)

    fun title(report: WorkReport): String {
        val isWholeYear = report.start.monthValue == 1 &&
            report.start.dayOfMonth == 1 &&
            report.end.monthValue == 12 &&
            report.end.dayOfMonth == 31 &&
            report.start.year == report.end.year
        return if (isWholeYear) {
            "${report.start.year} 年工时报表"
        } else {
            "${dateFormatter.format(report.start)} 至 ${dateFormatter.format(report.end)} 工时报表"
        }
    }

    fun plainText(
        report: WorkReport,
        profileName: String,
        incomeMode: IncomeMode = IncomeMode.HOURLY,
    ): String = buildList {
        add(ReportExport.title(report))
        add("工作档案：$profileName")
        add("统计区间：${dateFormatter.format(report.start)} 至 ${dateFormatter.format(report.end)}")
        add("生成日期：${dateFormatter.format(report.generatedOn)}")
        add("")
        add("【总览】")
        add("总工时：${WorkLedgerMath.formatHoursWithUnit(report.totalMinutes)}")
        add("正常工时：${WorkLedgerMath.formatHoursWithUnit(report.regularMinutes)}")
        add("加班工时：${WorkLedgerMath.formatHoursWithUnit(report.overtimeMinutes)}")
        add(
            "出勤 / 休息 / 请假：${report.workingDays} / ${report.restDays} / " +
                "${report.leaveDays} 天",
        )
        if (report.halfLeaveDays > 0) {
            add("其中半天请假：${report.halfLeaveDays} 天")
        }
        add("")
        add("【预计收入】")
        add("预计应发：${WorkLedgerMath.formatMoney(report.expectedPayCents)}")
        add("逐日工时收入：${WorkLedgerMath.formatMoney(report.dayIncomeCents)}")
        add("完整周期津贴与全勤：${WorkLedgerMath.formatMoney(report.allowanceCents)}")
        add("一次性收入：${WorkLedgerMath.formatMoney(report.oneTimeIncomeCents)}")
        add(
            "固定扣款与一次性扣款：" +
                "${WorkLedgerMath.formatMoney(report.fixedDeductionCents + report.oneTimeDeductionCents)}",
        )
        add("范围内完整工资周期：${report.fullCycleCount} 个")
        add("")
        add("【月度对比】")
        val prorationTag = if (incomeMode == IncomeMode.WEEKLY) {
            "（含跨月周分摊）"
        } else {
            ""
        }
        report.monthlyRows.forEach { row ->
            add(
                "${row.month.year}-${"%02d".format(Locale.ROOT, row.month.monthValue)}  " +
                    "${WorkLedgerMath.formatHoursWithUnit(row.totalMinutes)}  " +
                    "出勤 ${row.workingDays} 天  " +
                    "请假 ${row.leaveDays} 天  " +
                    "逐日收入 ${WorkLedgerMath.formatMoney(row.estimatedIncomeCents)}" +
                    prorationTag,
            )
        }
        add("")
        add("【每日明细】")
        if (report.dailyRows.isEmpty()) {
            add("所选区间暂无工时记录")
        } else {
            report.dailyRows.forEach { row ->
                val detail = when (row.status) {
                    DayStatus.WORKING -> {
                        val overtime = if (row.overtimeMinutes > 0) {
                            "，加班 ${WorkLedgerMath.formatHoursWithUnit(row.overtimeMinutes)}"
                        } else {
                            ""
                        }
                        "${WorkLedgerMath.formatHoursWithUnit(row.totalMinutes)}$overtime"
                    }

                    DayStatus.LEAVE ->
                        "${row.statusLabel} ${row.leavePortion.label}"

                    DayStatus.REST -> "休息"
                }
                add(
                    "${dateFormatter.format(row.date)}  ${row.statusLabel}  $detail" +
                        if (row.note.isBlank()) "" else "  备注：${row.note}",
                )
            }
        }
        add("")
        add("【说明】")
        add("逐日收入按当前时薪、月薪或周薪、自定义加班工资或加班倍率和标准工时估算")
        add("固定津贴、全勤奖、餐补、交通补贴和一次性项目只在所选区间完整覆盖工资周期时计入")
        add("估算不含社保、公积金和个税，实际工资以单位结算为准")
    }.joinToString("\n")

    fun toIcs(
        report: WorkReport,
        profileName: String,
        stamp: Instant = Instant.now(),
    ): String {
        val text = StringBuilder()
        text.append("BEGIN:VCALENDAR\r\n")
        text.append("VERSION:2.0\r\n")
        text.append("PRODID:-//Work Ledger//Local Calendar//CN\r\n")
        text.append("CALSCALE:GREGORIAN\r\n")
        text.append("METHOD:PUBLISH\r\n")
        text.append(foldIcs("X-WR-CALNAME:${escapeIcs("记一笔 · $profileName")}"))
        text.append("\r\n")
        report.dailyRows.forEach { row ->
            val nextDate = row.date.plusDays(1)
            val summary = when (row.status) {
                DayStatus.WORKING ->
                    "上班 ${WorkLedgerMath.formatHoursWithUnit(row.totalMinutes)} · ${row.shiftLabel}"

                DayStatus.LEAVE -> "请假 · ${row.statusLabel} ${row.leavePortion.label}"
                DayStatus.REST -> "休息"
            }
            val details = buildList {
                if (row.startMinuteOfDay != null && row.endMinuteOfDay != null) {
                    add(
                        "${WorkLedgerMath.formatMinuteOfDay(row.startMinuteOfDay)}–" +
                            WorkLedgerMath.formatMinuteOfDay(row.endMinuteOfDay),
                    )
                }
                if (row.note.isNotBlank()) add("备注：${row.note}")
                add("由记一笔本地导出")
            }.joinToString("\n")
            text.append("BEGIN:VEVENT\r\n")
            text.append(
                foldIcs(
                    "UID:work-ledger-${row.date}-" +
                        "${profileName.hashCode().toUInt().toString(16)}@local",
                ),
            )
            text.append("\r\n")
            text.append("DTSTAMP:${stampFormatter.format(stamp)}\r\n")
            text.append("DTSTART;VALUE=DATE:${row.date.format(BASIC_DATE)}\r\n")
            text.append("DTEND;VALUE=DATE:${nextDate.format(BASIC_DATE)}\r\n")
            text.append(foldIcs("SUMMARY:${escapeIcs(summary)}"))
            text.append("\r\n")
            text.append(foldIcs("DESCRIPTION:${escapeIcs(details)}"))
            text.append("\r\n")
            text.append("TRANSP:TRANSPARENT\r\n")
            text.append("END:VEVENT\r\n")
        }
        text.append("END:VCALENDAR\r\n")
        return text.toString()
    }

    private val BASIC_DATE = DateTimeFormatter.BASIC_ISO_DATE

    private fun escapeIcs(value: String): String = value
        .replace("\\", "\\\\")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")
        .replace(";", "\\;")
        .replace(",", "\\,")

    private fun foldIcs(line: String): String {
        val builder = StringBuilder()
        var currentBytes = 0
        var firstSegment = true
        line.codePoints().forEach { codePoint ->
            val piece = String(Character.toChars(codePoint))
            val pieceBytes = piece.toByteArray(Charsets.UTF_8).size
            val limit = if (firstSegment) 73 else 72
            if (currentBytes + pieceBytes > limit) {
                builder.append("\r\n ")
                currentBytes = 1
                firstSegment = false
            }
            builder.append(piece)
            currentBytes += pieceBytes
        }
        return builder.toString()
    }
}
