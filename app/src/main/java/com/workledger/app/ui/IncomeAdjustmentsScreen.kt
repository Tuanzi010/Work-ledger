package com.workledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.IncomeAdjustment
import com.workledger.app.domain.IncomeAdjustmentType
import com.workledger.app.domain.PayCycle
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.domain.weeklyCycleIndex
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun IncomeAdjustmentsScreen(
    settings: UserSettings,
    today: LocalDate,
    adjustments: List<IncomeAdjustment>,
    onBack: () -> Unit,
    onSave: (
        Long?,
        PayCycle,
        IncomeAdjustmentType,
        Long,
        String,
    ) -> Unit,
    onDelete: (IncomeAdjustment) -> Unit,
) {
    var selectedCycleStartText by rememberSaveable {
        mutableStateOf(settings.payCycleContaining(today).start.toString())
    }
    val selectedAnchor = runCatching { LocalDate.parse(selectedCycleStartText) }
        .getOrDefault(today)
    val cycle = settings.payCycleContaining(selectedAnchor)
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var typeName by rememberSaveable { mutableStateOf(IncomeAdjustmentType.BONUS.name) }
    val type = IncomeAdjustmentType.entries
        .firstOrNull { it.name == typeName }
        ?: IncomeAdjustmentType.BONUS
    var amountText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var pendingDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current

    val cycleAdjustments = adjustments
        .filter { it.cycleStart == cycle.start && it.cycleEnd == cycle.end }
        .sortedByDescending { it.updatedAt }
    val amountCents = WorkLedgerMath.parseMoneyToCents(
        input = amountText,
        maxCents = WorkLedgerMath.MAX_MONEY_CENTS,
    )?.toLong()
    val canSave = amountCents != null &&
        amountCents > 0L &&
        note.length <= 200

    fun clearForm() {
        editingId = null
        typeName = IncomeAdjustmentType.BONUS.name
        amountText = ""
        note = ""
    }

    fun selectCycle(next: LocalDate) {
        selectedCycleStartText = settings.payCycleContaining(next).start.toString()
        clearForm()
    }

    MiuixExperimentRoot(enabled = settings.miuixExperimentalEnabled) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("income_adjustments_screen"),
        ) {
        WorkLedgerTopBar(
            title = "一次性收入",
            subtitle = "奖金、补贴与扣款按工资周期计入",
            testTag = "income_adjustments_top_bar",
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 28.dp),
        ) {
            PayCyclePicker(
                cycle = cycle,
                title = PayCycleCopy.cycleTitle(
                    mode = settings.incomeMode,
                    cycle = cycle,
                    weeklyIndex = if (settings.incomeMode == IncomeMode.WEEKLY) {
                        weeklyCycleIndex(cycle, settings.weekStartsOn)
                    } else {
                        null
                    },
                ),
                onPrevious = {
                    selectCycle(
                        if (settings.incomeMode == IncomeMode.WEEKLY) {
                            cycle.start.minusWeeks(1)
                        } else {
                            YearMonth.from(cycle.start).minusMonths(1).atDay(1)
                        },
                    )
                },
                onNext = {
                    selectCycle(
                        if (settings.incomeMode == IncomeMode.WEEKLY) {
                            cycle.end.plusDays(1)
                        } else {
                            YearMonth.from(cycle.start).plusMonths(1).atDay(1)
                        },
                    )
                },
            )
            Spacer(Modifier.height(17.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(IosBlueSoft.copy(alpha = 0.62f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "只进入当前工资周期",
                    style = MaterialTheme.typography.titleMedium,
                    color = IosBlue,
                )
                Text(
            text = "相邻周期不重复计算，金额只在本机估算",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
            Spacer(Modifier.height(17.dp))
            Text(
                text = if (editingId == null) "新增一笔" else "编辑这一笔",
                style = MaterialTheme.typography.titleMedium,
                color = IosLabel,
            )
            Spacer(Modifier.height(9.dp))
            IosGroup {
                Column(modifier = Modifier.padding(14.dp)) {
                    IosSegmentedControl(
                        options = IncomeAdjustmentType.entries,
                        selected = type,
                        label = IncomeAdjustmentType::label,
                        onSelect = { typeName = it.name },
                        optionTag = { item -> "adjustment_type_${item.name}" },
                    )
                    Spacer(Modifier.height(13.dp))
                    LedgerTextField(
                        value = amountText,
                        onValueChange = { value ->
                            if (value.length <= 16) amountText = value
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("adjustment_amount_input"),
                        label = "金额（元）",
                        prefixText = "¥",
                        singleLine = true,
                        isError = amountText.isNotBlank() && amountCents == null,
                        supportingText = if (
                            amountText.isNotBlank() &&
                            amountCents == null
                        ) {
                            "请输入有效金额，最多 999,999.99 元"
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                        ),
                    )
                    Spacer(Modifier.height(10.dp))
                    LedgerTextField(
                        value = note,
                        onValueChange = { value -> note = value.take(200) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("adjustment_note_input"),
                        label = "备注（可选）",
                        placeholder = "季度奖金、补发 9 月差额",
                        minLines = 2,
                        maxLines = 4,
                        supportingText = "${note.length}/200",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { keyboard?.hide() },
                        ),
                    )
                    Spacer(Modifier.height(13.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (editingId != null) {
                            TextButton(
                                onClick = ::clearForm,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("取消编辑")
                            }
                        }
                        IosPrimaryButton(
                            label = if (editingId == null) "保存到本周期" else "保存修改",
                            onClick = {
                                val cents = amountCents ?: return@IosPrimaryButton
                                keyboard?.hide()
                                onSave(editingId, cycle, type, cents, note)
                                clearForm()
                            },
                            enabled = canSave,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("adjustment_save"),
                        )
                    }
                }
            }
            Spacer(Modifier.height(21.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "本周期记录",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                )
                Text(
                    text = "${cycleAdjustments.size} 笔",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosSecondaryLabel,
                )
            }
            Spacer(Modifier.height(9.dp))
            if (cycleAdjustments.isEmpty()) {
                IosGroup {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "本周期还没有一次性收入",
                            style = MaterialTheme.typography.titleMedium,
                            color = IosLabel,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
            text = "保存后计入统计页收入构成",
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                        )
                    }
                }
            } else {
                IosGroup {
                    cycleAdjustments.forEachIndexed { index, adjustment ->
                        AdjustmentRow(
                            adjustment = adjustment,
                            onEdit = {
                                editingId = adjustment.id
                                typeName = adjustment.type.name
                                amountText = WorkLedgerMath
                                    .formatMoney(adjustment.amountCents)
                                    .removePrefix("¥")
                                    .replace(",", "")
                                note = adjustment.note
                            },
                            onDelete = { pendingDeleteId = adjustment.id },
                        )
                        if (index != cycleAdjustments.lastIndex) {
                            IosDivider(startPadding = 58.dp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(15.dp))
            Text(
            text = "一次性收入归属当前工资周期，可调整后核对",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                style = MaterialTheme.typography.labelSmall,
                color = IosTertiaryLabel,
            )
            }
        }

        val pendingDelete = cycleAdjustments.firstOrNull { it.id == pendingDeleteId }
        if (pendingDelete != null) {
            LedgerConfirmDialog(
                title = "删除这笔${pendingDelete.type.label}？",
                message = "${WorkLedgerMath.formatMoney(pendingDelete.amountCents)} " +
                "会从 ${cycle.label} 的预计应发中移除",
                confirmLabel = "删除",
                destructive = true,
                onConfirm = {
                    pendingDeleteId = null
                    if (editingId == pendingDelete.id) clearForm()
                    onDelete(pendingDelete)
                },
                onDismiss = { pendingDeleteId = null },
            )
        }
    }
}

@Composable
private fun PayCyclePicker(
    cycle: PayCycle,
    title: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ElevatedBackground, RoundedCornerShape(17.dp))
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CycleArrow(
            symbol = "‹",
            description = "上一个工资周期",
            onClick = onPrevious,
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = IosLabel,
            )
            Text(
                text = cycle.label,
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
            )
        }
        CycleArrow(
            symbol = "›",
            description = "下一个工资周期",
            onClick = onNext,
        )
    }
}

@Composable
private fun CycleArrow(
    symbol: String,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .background(IosFill, CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.headlineMedium,
            color = IosBlue,
        )
    }
}

@Composable
private fun AdjustmentRow(
    adjustment: IncomeAdjustment,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val deduction = adjustment.type.isDeduction
    val accent = if (deduction) IosRed else IosGreen
    val soft = if (deduction) IosOrangeSoft else IosGreenSoft
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("adjustment_row_${adjustment.id}")
            .clickable(
                role = Role.Button,
                onClickLabel = "编辑${adjustment.type.label}",
                onClick = onEdit,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(soft, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = adjustment.type.label.take(1),
                style = MaterialTheme.typography.labelLarge,
                color = accent,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = adjustment.type.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosLabel,
                )
                if (adjustment.note.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = adjustment.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = IosSecondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = if (deduction) "从预计应发中扣除" else "计入预计应发",
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
            )
        }
        Text(
            text = (if (deduction) "-" else "+") +
                WorkLedgerMath.formatMoney(adjustment.amountCents),
            style = MaterialTheme.typography.titleMedium,
            color = accent,
        )
        TextButton(
            onClick = onDelete,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                text = "删",
                style = MaterialTheme.typography.labelSmall,
                color = IosRed,
            )
        }
    }
}

@Composable
private fun incomeFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = IosBlue,
    unfocusedBorderColor = Color.Transparent,
    cursorColor = IosBlue,
    focusedContainerColor = IosFill,
    unfocusedContainerColor = IosFill,
)
