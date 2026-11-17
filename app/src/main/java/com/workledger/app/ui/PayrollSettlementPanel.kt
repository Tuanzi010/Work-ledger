package com.workledger.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.PayrollSettlement
import com.workledger.app.domain.PayrollSettlementHistory
import com.workledger.app.domain.PayrollSettlementLine
import com.workledger.app.domain.PayrollSettlementLineCategory
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel
import java.time.LocalDate
import java.time.format.DateTimeParseException

@Composable
fun PayrollSettlementCard(
    settlement: PayrollSettlement?,
    expectedPayCents: Long,
    today: LocalDate,
    onConfirmSettlement: () -> Unit,
    onRecordActual: (Long, LocalDate, String) -> Unit,
) {
    var showConfirmation by rememberSaveable { mutableStateOf(false) }
    var showActualDialog by rememberSaveable { mutableStateOf(false) }
    var breakdownExpanded by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payroll_settlement_card"),
        shape = RoundedCornerShape(18.dp),
        color = ElevatedBackground,
        border = BorderStroke(0.5.dp, IosSeparator.copy(alpha = 0.42f)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "工资结算",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = IosLabel,
                    )
                    Text(
                        text = when {
                            settlement == null -> "确认后冻结本周期收入构成"
                            settlement.isActuallyPaid -> "已结算并登记实发"
                            else -> "已确认应发，待登记实发"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = when {
                        settlement == null -> "待结算"
                        settlement.isActuallyPaid -> "已结算"
                        else -> "待实发"
                    },
                    modifier = Modifier
                        .background(
                            when {
                                settlement == null -> IosOrangeSoft
                                settlement.isActuallyPaid -> IosGreenSoft
                                else -> IosBlueSoft
                            },
                            CircleShape,
                        )
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        settlement == null -> IosOrange
                        settlement.isActuallyPaid -> IosGreen
                        else -> IosBlue
                    },
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (settlement == null) "当前预计应发" else "结算应发",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosSecondaryLabel,
                    )
                    Text(
                        text = WorkLedgerMath.formatMoney(
                            settlement?.expectedPayCents ?: expectedPayCents,
                        ),
                        modifier = Modifier.testTag("payroll_expected_pay"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = IosGreen,
                        maxLines = 1,
                    )
                }
                if (settlement?.isActuallyPaid == true) {
                    Text(
                        text = "实发 ${WorkLedgerMath.formatMoney(
                            settlement.actualPayCents ?: 0L,
                        )}",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosBlue,
                    )
                }
            }

            if (settlement?.isActuallyPaid == true) {
                val difference = settlement.differenceCents ?: 0L
                Text(
                    text = when {
                        difference == 0L -> "实发与结算应发一致"
                        difference > 0L ->
                            "实发比应发多 ${WorkLedgerMath.formatMoney(difference)}"

                        else ->
                            "实发比应发少 ${WorkLedgerMath.formatMoney(-difference)}"
                    },
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .testTag("payroll_difference"),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (difference == 0L) IosGreen else IosOrange,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                settlement.paidDate?.let { paidDate ->
                    Text(
                        text = "实发日期 · $paidDate",
                        style = MaterialTheme.typography.labelSmall,
                        color = IosTertiaryLabel,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (settlement == null) {
                    SettlementActionButton(
                        text = "确认结算",
                        testTag = "payroll_confirm_settlement",
                        onClick = { showConfirmation = true },
                    )
                } else {
                    SettlementActionButton(
                        text = if (settlement.isActuallyPaid) "更新实发" else "登记实发",
                        testTag = "payroll_record_actual",
                        onClick = { showActualDialog = true },
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (settlement != null && settlement.lines.isNotEmpty()) {
                    TextButton(
                        onClick = { breakdownExpanded = !breakdownExpanded },
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .testTag("payroll_breakdown_toggle"),
                    ) {
                        Text(
                            text = if (breakdownExpanded) "收起明细" else "查看明细",
                            style = MaterialTheme.typography.labelMedium,
                            color = IosBlue,
                        )
                    }
                }
            }

            if (breakdownExpanded && settlement != null) {
                Spacer(Modifier.height(5.dp))
                IosDivider(startPadding = 0.dp)
                settlement.lines.forEach { line ->
                    SettlementLineRow(line)
                }
            }
        }
    }

    if (showConfirmation) {
        AlertDialog(
            onDismissRequest = { showConfirmation = false },
            title = {
                Text(
                    text = "确认本周期结算？",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            },
            text = {
                Column {
                    Text(
                        text = "确认后会把当前收入构成和名称冻结为快照。之后修改工资、津贴或记录，不会改写这份结算。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "预计应发 · ${WorkLedgerMath.formatMoney(expectedPayCents)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = IosGreen,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmation = false
                        onConfirmSettlement()
                    },
                    modifier = Modifier.testTag("payroll_confirm_dialog_confirm"),
                ) {
                    Text("确认结算", color = IosGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmation = false }) {
                    Text("取消", color = IosSecondaryLabel)
                }
            },
        )
    }

    if (showActualDialog) {
        ActualPayDialog(
            today = today,
            initial = settlement?.actualPayCents,
            onDismiss = { showActualDialog = false },
            onConfirm = { actual, date, note ->
                showActualDialog = false
                onRecordActual(actual, date, note)
            },
        )
    }
}

@Composable
fun PayrollSettlementHistoryCard(
    settlements: List<PayrollSettlement>,
    year: Int,
) {
    val rows = remember(settlements, year) {
        PayrollSettlementHistory.forYear(settlements, year)
    }
    val summary = remember(settlements, year) {
        PayrollSettlementHistory.summarize(settlements, year)
    }
    if (!summary.hasRecords) return
    var expanded by rememberSaveable(year) { mutableStateOf(false) }
    val visibleRows = if (expanded) rows else rows.take(3)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payroll_history_card"),
        shape = RoundedCornerShape(18.dp),
        color = ElevatedBackground,
        border = BorderStroke(0.5.dp, IosSeparator.copy(alpha = 0.42f)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${summary.year} 年结算记录",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = IosLabel,
                    )
                    Text(
                        text = "已结算 ${summary.totalCount} 个 · 已发 ${summary.paidCount} 个",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = WorkLedgerMath.formatMoney(
                        summary.actualPaidTotalCents.takeIf { summary.paidCount > 0 }
                            ?: summary.expectedTotalCents,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = IosGreen,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        summary.pendingCount > 0 ->
                            "${summary.pendingCount} 个待登记实发"

                        summary.differenceCents == 0L -> "实发合计与结算应发一致"
                        summary.differenceCents > 0L ->
                            "实发合计多 ${WorkLedgerMath.formatMoney(summary.differenceCents)}"

                        else -> "实发合计少 " +
                            WorkLedgerMath.formatMoney(-summary.differenceCents)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("payroll_history_summary"),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (summary.pendingCount > 0) {
                        IosBlue
                    } else if (summary.differenceCents == 0L) {
                        IosGreen
                    } else {
                        IosOrange
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (rows.size > 3) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.testTag("payroll_history_toggle"),
                    ) {
                        Text(
                            text = if (expanded) "收起" else "全部",
                            style = MaterialTheme.typography.labelMedium,
                            color = IosBlue,
                        )
                    }
                }
            }
            visibleRows.forEach { settlement ->
                IosDivider(startPadding = 0.dp)
                PayrollHistoryRow(settlement)
            }
        }
    }
}

@Composable
private fun PayrollHistoryRow(settlement: PayrollSettlement) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp)
            .testTag("payroll_history_${settlement.cycleStart}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${settlement.cycleStart.monthValue}月" +
                    "${settlement.cycleStart.dayOfMonth}日 – " +
                    "${settlement.cycleEnd.monthValue}月" +
                    "${settlement.cycleEnd.dayOfMonth}日",
                style = MaterialTheme.typography.bodyMedium,
                color = IosLabel,
                maxLines = 1,
            )
            Text(
                text = when {
                    !settlement.isActuallyPaid -> "待登记实发"
                    settlement.paidDate != null -> "实发日期 ${settlement.paidDate}"
                    else -> "已登记实发"
                },
                style = MaterialTheme.typography.labelSmall,
                color = IosTertiaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = WorkLedgerMath.formatMoney(
                    settlement.actualPayCents ?: settlement.expectedPayCents,
                ),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                ),
                color = if (settlement.isActuallyPaid) IosGreen else IosBlue,
                maxLines = 1,
            )
            Text(
                text = if (settlement.isActuallyPaid) "已发" else "应发",
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SettlementActionButton(
    text: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(11.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
            .semantics { contentDescription = text },
        shape = RoundedCornerShape(11.dp),
        color = IosGreenSoft,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            style = MaterialTheme.typography.labelMedium,
            color = IosGreen,
        )
    }
}

@Composable
private fun SettlementLineRow(line: PayrollSettlementLine) {
    val deduction = line.category == PayrollSettlementLineCategory.DEDUCTION
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = line.label,
                style = MaterialTheme.typography.bodyMedium,
                color = IosLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (line.detail.isNotBlank()) {
                Text(
                    text = line.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = IosTertiaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = (if (deduction) "-" else "") +
                WorkLedgerMath.formatMoney(line.amountCents),
            style = MaterialTheme.typography.bodyMedium,
            color = if (deduction) IosOrange else IosLabel,
        )
    }
}

@Composable
private fun ActualPayDialog(
    today: LocalDate,
    initial: Long?,
    onDismiss: () -> Unit,
    onConfirm: (Long, LocalDate, String) -> Unit,
) {
    var amountText by rememberSaveable(initial) {
        mutableStateOf(
            initial?.let { value ->
                WorkLedgerMath.formatMoney(value).removePrefix("¥")
            }.orEmpty(),
        )
    }
    var dateText by rememberSaveable(today) {
        mutableStateOf(today.toString())
    }
    var note by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val actual = WorkLedgerMath.parseMoneyToCents(
        amountText,
        WorkLedgerMath.MAX_MONEY_CENTS,
    )
    val paidDate = runCatching { LocalDate.parse(dateText) }.getOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "登记实发",
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.take(14)
                        error = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payroll_actual_amount"),
                    label = { Text("实发金额") },
                    prefix = { Text("¥") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                    ),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = dateText,
                    onValueChange = {
                        dateText = it.take(10)
                        error = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payroll_actual_date"),
                    label = { Text("实发日期 · YYYY-MM-DD") },
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("备注（可选）") },
                    singleLine = true,
                )
                error?.let {
                    Text(
                        text = it,
                        modifier = Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosOrange,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (actual == null) {
                        error = "请输入有效实发金额"
                    } else if (paidDate == null) {
                        error = "日期格式应为 YYYY-MM-DD"
                    } else {
                        onConfirm(actual.toLong(), paidDate, note)
                    }
                },
                modifier = Modifier.testTag("payroll_actual_confirm"),
            ) {
                Text("保存", color = IosBlue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = IosSecondaryLabel)
            }
        },
    )
}
