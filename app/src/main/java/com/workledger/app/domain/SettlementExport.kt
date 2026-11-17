package com.workledger.app.domain

import java.time.format.DateTimeFormatter

object SettlementExport {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun suggestedFileName(closeout: CycleCloseout): String =
        "记一笔-工资结算-${dateFormatter.format(closeout.cycleStart)}-" +
            "${dateFormatter.format(closeout.cycleEnd)}.csv"

    fun csv(closeout: CycleCloseout): String = buildString {
        appendRow(
            "工资周期",
            "版本",
            "状态",
            "应发",
            "实发",
            "到账日期",
            "备注",
        )
        appendRow(
            closeout.cycleStart.toString() + " 至 " + closeout.cycleEnd.toString(),
            closeout.version.toString(),
            if (closeout.status == CloseoutStatus.CLOSED) "已结算" else "已重新打开",
            WorkLedgerMath.formatMoney(closeout.expectedPayCents),
            closeout.actualPayCents?.let(WorkLedgerMath::formatMoney).orEmpty(),
            closeout.paidDate?.toString().orEmpty(),
            closeout.note,
        )
        appendLine()
        appendRow("明细类型", "名称", "说明", "金额")
        closeout.lines.forEach { line ->
            appendRow(
                line.category.label,
                line.label,
                line.detail,
                WorkLedgerMath.formatMoney(line.amountCents),
            )
        }
    }

    private fun StringBuilder.appendRow(vararg values: String) {
        append(values.joinToString(",") { escape(it) })
        appendLine()
    }

    private fun escape(value: String): String {
        if (value.none { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            return value
        }
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private val PayrollSettlementLineCategory.label: String
        get() = when (this) {
            PayrollSettlementLineCategory.REGULAR -> "正常收入"
            PayrollSettlementLineCategory.OVERTIME -> "加班收入"
            PayrollSettlementLineCategory.LEAVE -> "请假收入"
            PayrollSettlementLineCategory.ALLOWANCE -> "津贴"
            PayrollSettlementLineCategory.ONE_TIME -> "一次性收入"
            PayrollSettlementLineCategory.DEDUCTION -> "扣款"
        }
}
