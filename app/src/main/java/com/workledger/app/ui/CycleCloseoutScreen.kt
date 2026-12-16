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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.CloseoutCheckItem
import com.workledger.app.domain.CloseoutScreenState
import com.workledger.app.domain.CloseoutUiState
import com.workledger.app.domain.PayrollSettlement
import com.workledger.app.domain.PayrollSettlementLine
import com.workledger.app.domain.PayrollSettlementLineCategory
import com.workledger.app.domain.PendingItem
import com.workledger.app.domain.PendingSeverity
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosRedSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel
import java.time.LocalDate

@Composable
fun CycleCloseoutScreen(
    screen: CloseoutScreenState?,
    onBack: () -> Unit,
    onOpenIncome: () -> Unit,
    onOpenPending: () -> Unit,
    onOpenPendingItem: (PendingItem) -> Unit = { onOpenPending() },
    onOpenToday: () -> Unit = {},
    onOpenDay: (LocalDate) -> Unit,
    onConfirm: () -> Unit,
    onReopen: () -> Unit,
    onRecordActual: (Long, LocalDate, String) -> Unit,
    onSelectCycle: (com.workledger.app.domain.PayCycle) -> Unit = {},
    onExport: (com.workledger.app.domain.CycleCloseout) -> Unit = {},
    incomeMode: com.workledger.app.domain.IncomeMode =
        com.workledger.app.domain.IncomeMode.MONTHLY,
    weekStartsOn: java.time.DayOfWeek = java.time.DayOfWeek.MONDAY,
) {
    if (screen == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            WorkLedgerTopBar(
                title = "工资结算",
                subtitle = "正在读取本周期",
                onBack = onBack,
                leadingMark = TopBarMark.STATISTICS,
                testTag = "closeout_top_bar",
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = IosBlue)
            }
        }
        return
    }
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    var showReopen by rememberSaveable { mutableStateOf(false) }
    var showActual by rememberSaveable { mutableStateOf(false) }
    var linesExpanded by rememberSaveable { mutableStateOf(false) }
    var cycleMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var checkFilter by rememberSaveable { mutableStateOf(CloseoutCheckFilter.ALL) }
    val snapshot = screen.snapshot
    val cycleNotEnded = screen.check.items.any {
        it.id == "cycle-ended" && !it.resolved
    }
    val noIncome = screen.check.items.any {
        it.id == "income-configured" && !it.resolved
    }
    val noRecords = snapshot == null && screen.recordsByDate.isEmpty()
    val firstRecordableDate = screen.pendingItems
        .firstOrNull {
            it.kind == com.workledger.app.domain.PendingKind.MISSING_SCHEDULED_DAY &&
                it.date != null
        }
        ?.date
        ?: screen.cycle.start
    val primaryLabel = when {
        screen.uiState == CloseoutUiState.STALE -> "重新打开并核对"
        screen.uiState == CloseoutUiState.REOPENED -> "确认结算"
        snapshot != null && snapshot.actualPayCents == null -> "登记实发"
        snapshot != null -> "更新实发"
        cycleNotEnded -> "周期未结束"
        noRecords -> "去记一笔"
        noIncome -> "去配置收入"
        screen.check.blockers > 0 -> "去处理 ${screen.check.blockers} 项"
        else -> "确认结算"
    }
    val primaryEnabled = when {
        screen.uiState == CloseoutUiState.STALE -> true
        screen.uiState == CloseoutUiState.REOPENED -> screen.check.blockers == 0
        snapshot != null -> true
        cycleNotEnded -> false
        else -> true
    }
    val statusLabel = when (screen.uiState) {
        CloseoutUiState.DRAFT -> "待处理"
        CloseoutUiState.READY -> "可结算"
        CloseoutUiState.CLOSED -> "已结算"
        CloseoutUiState.STALE -> "已结算"
        CloseoutUiState.REOPENED -> "待重新结算"
    }
    val statusColor = when (screen.uiState) {
        CloseoutUiState.READY,
        CloseoutUiState.CLOSED,
        CloseoutUiState.STALE,
        -> IosGreen
        CloseoutUiState.DRAFT -> IosRed
        CloseoutUiState.REOPENED -> IosBlue
    }
    val statusSoft = when (screen.uiState) {
        CloseoutUiState.READY,
        CloseoutUiState.CLOSED,
        CloseoutUiState.STALE,
        -> IosGreenSoft
        CloseoutUiState.DRAFT -> IosRedSoft
        CloseoutUiState.REOPENED -> IosBlueSoft
    }
    val principalLabel = if (snapshot?.actualPayCents != null) "实发" else "应发工资"
    val principalCents = snapshot?.actualPayCents ?: snapshot?.expectedPayCents
        ?: screen.forecast.projectedPayCents
    val pagePadding = LocalWorkLedgerWindowSpec.current.horizontalPagePaddingDp
    val firstBlocker = screen.pendingItems.firstOrNull {
        it.severity == PendingSeverity.BLOCKER
    }
    val visibleLines = snapshot?.lines ?: screen.previewLines

    Column(modifier = Modifier.fillMaxSize().testTag("closeout_screen")) {
        WorkLedgerTopBar(
            title = "工资结算",
            subtitle = buildString {
                if (incomeMode == com.workledger.app.domain.IncomeMode.WEEKLY) {
                    append(
                        "第 ${com.workledger.app.domain.weeklyCycleIndex(
                            screen.cycle,
                            weekStartsOn,
                        )} 周 · ",
                    )
                }
                append(screen.cycle.label)
                snapshot?.incomeMode?.let { append(" · ${it.label}") }
            },
            onBack = onBack,
            leadingMark = TopBarMark.STATISTICS,
            testTag = "closeout_top_bar",
            trailing = {
                TextButton(
                    onClick = { snapshot?.let(onExport) },
                    enabled = snapshot != null,
                    modifier = Modifier.testTag("closeout_export"),
                ) {
                    Text(
                        text = "导出",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (snapshot != null) IosBlue else IosTertiaryLabel,
                    )
                }
            },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = pagePadding.dp)
                .padding(top = 12.dp),
        ) {
            Box {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("closeout_cycle_selector")
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "选择工资周期",
                            onClick = { cycleMenuExpanded = true },
                        ),
                    shape = RoundedCornerShape(com.workledger.app.ui.theme.WorkLedgerTokens.CardRadius),
                    color = ElevatedBackground,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "工资周期",
                                style = MaterialTheme.typography.labelSmall,
                                color = IosSecondaryLabel,
                            )
                            Text(
                                text = screen.cycle.label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = IosLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        LedgerSymbolGlyph(
                            symbol = "chevD",
                            tint = IosSecondaryLabel,
                            size = 15.dp,
                        )
                    }
                }
                DropdownMenu(
                    expanded = cycleMenuExpanded,
                    onDismissRequest = { cycleMenuExpanded = false },
                ) {
                    screen.availableCycles.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.label,
                                    modifier = Modifier.testTag(
                                        "closeout_cycle_${option.start}",
                                    ),
                                    color = if (option.start == screen.cycle.start) {
                                        IosBlue
                                    } else {
                                        IosLabel
                                    },
                                )
                            },
                            onClick = {
                                cycleMenuExpanded = false
                                if (option.start != screen.cycle.start) {
                                    onSelectCycle(option)
                                }
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (screen.uiState == CloseoutUiState.STALE) {
                StaleBanner()
                Spacer(Modifier.height(10.dp))
            }
            IosGroup(modifier = Modifier.testTag("closeout_principal_card")) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = statusSoft,
                        ) {
                            Text(
                                text = statusLabel,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = principalLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = IosSecondaryLabel,
                    )
                    Text(
                        text = principalCents?.let(WorkLedgerMath::formatMoney)
                            ?: "未配置收入",
                        modifier = Modifier.testTag("closeout_principal_amount"),
                        style = MaterialTheme.typography.displaySmall,
                        color = if (principalCents != null) IosGreen else IosLabel,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = snapshot?.let {
                            "按本周期 ${screen.forecast.recordedMinutes / 60} 小时记录计算"
                        } ?: "按当前记录与收入设置计算",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                    if (snapshot?.actualPayCents != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "应发 ${WorkLedgerMath.formatMoney(snapshot.expectedPayCents)}" +
                                snapshot.differenceCents?.let {
                                    " · ${differenceLabel(it)}"
                                }.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if ((snapshot.differenceCents ?: 0) < 0) {
                                IosOrange
                            } else {
                                IosSecondaryLabel
                            },
                        )
                        snapshot.paidDate?.let { paidDate ->
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "实发日期 ${paidDate.monthValue}月" +
                                    "${paidDate.dayOfMonth}日",
                                style = MaterialTheme.typography.labelMedium,
                                color = IosSecondaryLabel,
                            )
                        }
                    } else if (snapshot == null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "实发 未登记",
                            style = MaterialTheme.typography.labelMedium,
                            color = IosSecondaryLabel,
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            IosSectionHeader(
                text = "结算检查",
                trailing = "${screen.check.blockers} 阻断 · " +
                    "${screen.check.warnings} 提示",
            )
            CloseoutCheckFilterBar(
                selected = checkFilter,
                blockers = screen.check.blockers,
                warnings = screen.check.warnings,
                onSelected = { checkFilter = it },
            )
            Spacer(Modifier.height(8.dp))
            val filteredItems = screen.check.items.filter(checkFilter::matches)
            if (filteredItems.isEmpty()) {
                IosGroup {
                    Text(
                        text = if (screen.check.items.isEmpty()) {
                            "没有需要处理的检查项"
                        } else {
                            "当前筛选没有检查项"
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
            } else {
                val blockerItems = filteredItems.filter {
                    it.severity == PendingSeverity.BLOCKER
                }
                val attentionItems = filteredItems.filter {
                    it.severity != PendingSeverity.BLOCKER
                }
                if (blockerItems.isNotEmpty()) {
                    CheckoutCheckGroup(
                        title = if (checkFilter == CloseoutCheckFilter.ALL) {
                            "阻断结算"
                        } else {
                            null
                        },
                        items = blockerItems,
                        onItemClick = { item ->
                            when (item.id) {
                                "income-configured" -> onOpenIncome()
                                "cycle-ended" -> Unit
                                else -> onOpenPending()
                            }
                        },
                    )
                }
                if (blockerItems.isNotEmpty() && attentionItems.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                }
                if (attentionItems.isNotEmpty()) {
                    CheckoutCheckGroup(
                        title = if (checkFilter == CloseoutCheckFilter.ALL) {
                            "普通提示"
                        } else {
                            null
                        },
                        items = attentionItems,
                        onItemClick = { item ->
                            when (item.id) {
                                "income-configured" -> onOpenIncome()
                                else -> onOpenPending()
                            }
                        },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            IosGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("closeout_lines_toggle")
                        .clickable(
                            role = Role.Button,
                            onClick = { linesExpanded = !linesExpanded },
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "收入明细 ${visibleLines.size} 项",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = IosLabel,
                    )
                    Text(
                        text = if (linesExpanded) "收起" else "查看",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosBlue,
                    )
                }
                if (linesExpanded) {
                    if (visibleLines.isEmpty()) {
                        Text(
                            text = "配置收入后在这里查看本期明细",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                        )
                    } else {
                        visibleLines.forEach { line ->
                            IosDivider(startPadding = 16.dp, endPadding = 16.dp)
                            CloseoutLineRow(line)
                        }
                        IosDivider(startPadding = 16.dp, endPadding = 16.dp)
                        CloseoutTotalRow(
                            totalCents = snapshot?.expectedPayCents
                                ?: visibleLines.signedTotal(),
                        )
                    }
                }
            }

            screen.legacySettlement?.let { legacy ->
                Spacer(Modifier.height(16.dp))
                LegacySettlementCard(legacy)
            }

            if (screen.history.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                IosSectionHeader(text = "版本记录")
                IosGroup {
                    screen.history.sortedByDescending { it.version }
                        .forEachIndexed { index, version ->
                            VersionRow(
                                version = version,
                                current = version.id == snapshot?.id,
                            )
                            if (index < screen.history.lastIndex) {
                                IosDivider(startPadding = 16.dp)
                            }
                        }
                }
            } else {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "结算后可在这里查看历史版本",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(112.dp))
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = ElevatedBackground,
            shadowElevation = 12.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = pagePadding.dp, vertical = 12.dp),
            ) {
                IosPrimaryButton(
                    label = primaryLabel,
                    enabled = primaryEnabled,
                    onClick = {
                        when {
                            screen.uiState == CloseoutUiState.STALE -> showReopen = true
                            screen.uiState == CloseoutUiState.REOPENED -> showConfirm = true
                            snapshot != null -> showActual = true
                            cycleNotEnded -> Unit
                            noRecords -> onOpenDay(firstRecordableDate)
                            noIncome -> onOpenIncome()
                            screen.check.blockers > 0 && firstBlocker != null ->
                                onOpenPendingItem(firstBlocker)
                            screen.check.blockers > 0 -> onOpenPending()
                            else -> showConfirm = true
                        }
                    },
                    modifier = Modifier.testTag("closeout_primary_action"),
                )
            }
        }
    }

    if (showConfirm) {
        val confirmAmountCents = snapshot?.expectedPayCents
            ?: screen.forecast.projectedPayCents
        IosAlertDialog(
            title = "确认结算本周期？",
            message = "本期应发 " +
                (confirmAmountCents?.let(WorkLedgerMath::formatMoney) ?: "未配置收入") +
                "。结算后，本周期的记录与收入设置会冻结为这一版依据。" +
                "之后修改不会改写它，你可以重新打开生成新版本",
            confirmLabel = "确认结算",
            onConfirm = {
                showConfirm = false
                onConfirm()
            },
            onDismiss = { showConfirm = false },
        )
    }
    if (showReopen) {
        IosAlertDialog(
            title = "重新打开结算？",
            message = "当前版本会保留，你可以核对后生成新版本。",
            confirmLabel = "重新打开",
            destructive = true,
            onConfirm = {
                showReopen = false
                onReopen()
            },
            onDismiss = { showReopen = false },
        )
    }
    if (showActual && snapshot != null) {
        ActualPaySheet(
            initialCents = snapshot.actualPayCents
                ?: screen.legacySettlement?.actualPayCents,
            initialDate = snapshot.paidDate
                ?: screen.legacySettlement?.paidDate
                ?: snapshot.cycleEnd,
            initialNote = snapshot.note.ifBlank {
                screen.legacySettlement?.note.orEmpty()
            },
            cycleEnd = snapshot.cycleEnd,
            onDismiss = { showActual = false },
            onSave = { amount, date, note ->
                onRecordActual(amount, date, note)
                showActual = false
            },
        )
    }
}

@Composable
private fun StaleBanner() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = IosOrangeSoft,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(30.dp)
                    .background(IosOrange, CircleShape),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "结算依据已变化",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = IosOrange,
                )
                Text(
                    text = "记录或设置已变化，请重新核对",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
            }
        }
    }
}

private enum class CloseoutCheckFilter(
    val label: String,
    val testTag: String,
) {
    ALL("全部", "closeout_check_filter_all"),
    BLOCKERS("阻断", "closeout_check_filter_blockers"),
    ATTENTION("提示", "closeout_check_filter_attention"),
    ;

    fun matches(item: CloseoutCheckItem): Boolean = when (this) {
        ALL -> true
        BLOCKERS -> item.severity == PendingSeverity.BLOCKER
        ATTENTION -> item.severity != PendingSeverity.BLOCKER
    }
}

@Composable
private fun CloseoutCheckFilterBar(
    selected: CloseoutCheckFilter,
    blockers: Int,
    warnings: Int,
    onSelected: (CloseoutCheckFilter) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CloseoutCheckFilter.entries.forEach { filter ->
            val active = filter == selected
            val count = when (filter) {
                CloseoutCheckFilter.ALL -> blockers + warnings
                CloseoutCheckFilter.BLOCKERS -> blockers
                CloseoutCheckFilter.ATTENTION -> warnings
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag(filter.testTag)
                    .clickable(
                        role = Role.Button,
                        onClick = { onSelected(filter) },
                    ),
                shape = CircleShape,
                color = if (active) IosBlueSoft else ElevatedBackground,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${filter.label} $count",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (active) IosBlue else IosSecondaryLabel,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun CheckoutCheckGroup(
    title: String?,
    items: List<CloseoutCheckItem>,
    onItemClick: (CloseoutCheckItem) -> Unit,
) {
    if (title != null) {
        Text(
            text = title,
            modifier = Modifier.padding(start = 4.dp, bottom = 7.dp),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = IosSecondaryLabel,
        )
    }
    IosGroup {
        items.forEachIndexed { index, item ->
            CheckoutCheckRow(
                item = item,
                actionLabel = when {
                    item.id == "income-configured" -> "去设置"
                    item.id == "backup-status" -> "去备份"
                    item.id == "records-complete" &&
                        item.title.contains("没有记录") -> "批量确认"
                    item.id.startsWith("stale-") -> "去核对"
                    else -> "去处理"
                },
                onClick = { onItemClick(item) },
            )
            if (index < items.lastIndex) {
                IosDivider(startPadding = 48.dp)
            }
        }
    }
}

@Composable
private fun CheckoutCheckRow(
    item: CloseoutCheckItem,
    actionLabel: String,
    onClick: () -> Unit,
) {
    val color = when {
        item.resolved -> IosGreen
        item.severity == PendingSeverity.BLOCKER -> IosRed
        item.severity == PendingSeverity.WARNING -> IosOrange
        else -> IosBlue
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(
                enabled = !item.resolved && item.id != "cycle-ended",
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(22.dp)
                .height(22.dp)
                .background(
                    if (item.resolved) IosGreenSoft else color.copy(alpha = 0.12f),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (item.resolved) "✓" else "!",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = color,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                color = IosLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.detail.isNotBlank()) {
                Text(
                    text = item.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!item.resolved && item.id != "cycle-ended") {
            Text(
                text = "$actionLabel ›",
                style = MaterialTheme.typography.labelMedium,
                color = IosBlue,
            )
        }
    }
}

@Composable
private fun CloseoutLineRow(line: PayrollSettlementLine) {
    val deduction = line.category == PayrollSettlementLineCategory.DEDUCTION
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = line.label,
                style = MaterialTheme.typography.bodyMedium,
                color = IosLabel,
            )
            if (line.detail.isNotBlank()) {
                Text(
                    text = line.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                )
            }
        }
        Text(
            text = (if (deduction) "-" else "") +
                WorkLedgerMath.formatMoney(line.amountCents),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = if (deduction) IosOrange else IosLabel,
        )
    }
}

@Composable
private fun CloseoutTotalRow(totalCents: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "合计",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = IosLabel,
        )
        Text(
            text = WorkLedgerMath.formatMoney(totalCents.coerceAtLeast(0L)),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
            ),
            color = IosGreen,
        )
    }
}

@Composable
private fun LegacySettlementCard(legacy: PayrollSettlement) {
    IosGroup(modifier = Modifier.testTag("closeout_legacy_settlement")) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "旧版工资结算",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = IosLabel,
                )
                Surface(shape = CircleShape, color = IosBlueSoft) {
                    Text(
                        text = "仅作参考",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = IosBlue,
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = "旧记录不会重复计入本周期，可在登记实发时预填",
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(9.dp))
            Text(
                text = "应发 ${WorkLedgerMath.formatMoney(legacy.expectedPayCents)}" +
                    legacy.actualPayCents?.let {
                        " · 实发 ${WorkLedgerMath.formatMoney(it)}"
                    }.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun List<PayrollSettlementLine>.signedTotal(): Long =
    sumOf { line ->
        if (line.category == PayrollSettlementLineCategory.DEDUCTION) {
            -line.amountCents
        } else {
            line.amountCents
        }
    }.coerceAtLeast(0L)

@Composable
private fun VersionRow(
    version: com.workledger.app.domain.CycleCloseout,
    current: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "第 ${version.version} 版${if (current) " · 当前" else ""}",
                style = MaterialTheme.typography.bodyMedium,
                color = IosLabel,
            )
            Text(
                text = "应发 ${WorkLedgerMath.formatMoney(version.expectedPayCents)}" +
                    version.actualPayCents?.let {
                        " · 实发 ${WorkLedgerMath.formatMoney(it)}"
                    }.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(
            shape = CircleShape,
            color = if (current) IosGreenSoft else IosBlueSoft,
        ) {
            Text(
                text = if (current) {
                    "当前"
                } else {
                    when (version.status) {
                        com.workledger.app.domain.CloseoutStatus.CLOSED -> "已结算"
                        com.workledger.app.domain.CloseoutStatus.REOPENED -> "已重开"
                    }
                },
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = if (current) IosGreen else IosBlue,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActualPaySheet(
    initialCents: Long?,
    initialDate: LocalDate,
    initialNote: String,
    cycleEnd: LocalDate,
    onDismiss: () -> Unit,
    onSave: (Long, LocalDate, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var moneyText by rememberSaveable {
        mutableStateOf(
            initialCents?.let { WorkLedgerMath.formatMoney(it).removePrefix("¥") }
                .orEmpty(),
        )
    }
    var paidDate by rememberSaveable { mutableStateOf(initialDate.toString()) }
    var note by rememberSaveable { mutableStateOf(initialNote) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ElevatedBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .testTag("actual_pay_sheet"),
        ) {
            Text(
                text = "登记实发",
                style = MaterialTheme.typography.headlineMedium,
                color = IosLabel,
            )
            Text(
                text = "只记录到账结果，不改写结算应发",
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
            Spacer(Modifier.height(16.dp))
            LedgerTextField(
                value = moneyText,
                onValueChange = {
                    moneyText = it.take(14)
                    error = null
                },
                label = "实发金额",
                placeholder = "0.00",
                prefixText = "¥",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                ),
                isError = error != null,
                supportingText = error.orEmpty(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(
                        role = Role.Button,
                        onClick = { showDatePicker = true },
                    ),
                shape = RoundedCornerShape(12.dp),
                color = androidx.compose.ui.graphics.Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    IosSeparator,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "到账日期",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                    Text(
                        text = paidDate,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IosLabel,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LedgerTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = "备注（选填）",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            IosPrimaryButton(
                label = "保存实发",
                onClick = {
                    val cents = WorkLedgerMath.parseMoneyToCents(
                        moneyText.replace("¥", "").replace(",", ""),
                    )
                    val date = runCatching { LocalDate.parse(paidDate) }.getOrNull()
                    when {
                        cents == null -> error = "实发金额不能为空"
                        date == null -> error = "到账日期格式无效"
                        date.isBefore(cycleEnd) ->
                            error = "到账日期不能早于本周期结束日"
                        else -> onSave(cents.toLong(), date, note.trim())
                    }
                },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "实发日期不能早于本周期结束日",
                style = MaterialTheme.typography.labelSmall,
                color = IosTertiaryLabel,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (showDatePicker) {
        LedgerCalendarDatePickerDialog(
            initialDate = runCatching { LocalDate.parse(paidDate) }
                .getOrDefault(cycleEnd),
            today = LocalDate.now(),
            title = "选择到账日期",
            testTag = "actual_pay_date_picker",
            onDismiss = { showDatePicker = false },
            onConfirm = {
                paidDate = it.toString()
                showDatePicker = false
            },
        )
    }
}

private fun differenceLabel(difference: Long): String = when {
    difference == 0L -> "与应发一致"
    difference < 0L -> "比应发少 ${WorkLedgerMath.formatMoney(-difference)}"
    else -> "比应发多 ${WorkLedgerMath.formatMoney(difference)}"
}
