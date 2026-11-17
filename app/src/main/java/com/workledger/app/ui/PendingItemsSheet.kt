package com.workledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.PendingItem
import com.workledger.app.domain.PendingKind
import com.workledger.app.domain.PendingResolution
import com.workledger.app.domain.PendingSeverity
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosSecondaryLabel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingItemsSheet(
    items: List<PendingItem>,
    onDismiss: () -> Unit,
    onAction: (PendingItem) -> Unit,
    onResolve: (PendingItem, PendingResolution) -> Unit = { item, _ -> onAction(item) },
    onConfirmNoAttendance: (Set<LocalDate>) -> Unit = {},
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingConfirmation by remember {
        mutableStateOf<Pair<PendingItem, PendingResolution>?>(null)
    }
    val missingDates = remember(items) {
        items
            .asSequence()
            .filter { it.kind == PendingKind.MISSING_SCHEDULED_DAY }
            .mapNotNull(PendingItem::date)
            .distinct()
            .sorted()
            .toList()
    }
    var selectingMissing by rememberSaveable { mutableStateOf(false) }
    var showBatchConfirmation by rememberSaveable { mutableStateOf(false) }
    var selectedDates by remember { mutableStateOf(emptySet<LocalDate>()) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = ElevatedBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("pending_items_sheet"),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "本周期待处理",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IosLabel,
                    )
                    Text(
                        text = "${items.size} 项需要核对",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
                if (missingDates.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            selectingMissing = !selectingMissing
                            if (!selectingMissing) selectedDates = emptySet()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pending_batch_toggle"),
                    ) {
                        Text(if (selectingMissing) "取消" else "批量确认")
                    }
                }
            }
            if (selectingMissing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "已选 ${selectedDates.size} 天",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selectedDates.isEmpty()) {
                            IosSecondaryLabel
                        } else {
                            IosBlue
                        },
                    )
                    TextButton(
                        onClick = {
                            selectedDates = if (selectedDates.size == missingDates.size) {
                                emptySet()
                            } else {
                                missingDates.toSet()
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pending_batch_select_all"),
                    ) {
                        Text(
                            if (selectedDates.size == missingDates.size) {
                                "取消全选"
                            } else {
                                "全选"
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            items.forEach { item ->
                val date = item.date
                if (
                    selectingMissing &&
                    item.kind == PendingKind.MISSING_SCHEDULED_DAY &&
                    date != null
                ) {
                    SelectablePendingRow(
                        item = item,
                        checked = date in selectedDates,
                        onToggle = {
                            selectedDates = if (date in selectedDates) {
                                selectedDates - date
                            } else {
                                selectedDates + date
                            }
                        },
                    )
                } else {
                    PendingRow(
                        item = item,
                        onClick = { onAction(item) },
                        onResolution = { resolution ->
                            if (resolution == PendingResolution.EDIT_RECORD) {
                                onResolve(item, resolution)
                            } else {
                                pendingConfirmation = item to resolution
                            }
                        },
                    )
                }
            }
            if (selectingMissing) {
                Spacer(Modifier.height(18.dp))
                IosPrimaryButton(
                    label = if (selectedDates.isEmpty()) {
                        "请选择缺失日期"
                    } else {
                        "确认所选 ${selectedDates.size} 天没有出勤"
                    },
                    enabled = selectedDates.isNotEmpty(),
                    onClick = { showBatchConfirmation = true },
                    modifier = Modifier.testTag("pending_batch_confirm"),
                )
            }
        }
    }

    pendingConfirmation?.let { (item, resolution) ->
        val date = item.date
        val dateLabel = date?.let { "${it.monthValue}月${it.dayOfMonth}日" }
            ?: "所选日期"
        IosAlertDialog(
            title = resolution.label + "？",
            message = when (resolution) {
                PendingResolution.MAKEUP_WORK ->
                    "将把 $dateLabel 标记为调休上班，自定义日历会优先于默认工作日与轮班计划"
                PendingResolution.MARK_REST ->
                    "将把 $dateLabel 标记为休息日，自定义日历会优先于默认工作日与轮班计划"
                PendingResolution.EDIT_RECORD ->
                    "打开这天的记录进行修改"
            },
            confirmLabel = "确认处理",
            onConfirm = {
                pendingConfirmation = null
                onResolve(item, resolution)
            },
            onDismiss = { pendingConfirmation = null },
        )
    }

    if (showBatchConfirmation) {
        IosAlertDialog(
            title = "确认 ${selectedDates.size} 天没有出勤？",
            message = "只会为缺失日期创建休息记录，已有记录的日期会跳过；保存后可在提示条撤销",
            confirmLabel = "确认无出勤",
            onConfirm = {
                val dates = selectedDates
                showBatchConfirmation = false
                selectedDates = emptySet()
                onConfirmNoAttendance(dates)
            },
            onDismiss = { showBatchConfirmation = false },
        )
    }
}

@Composable
private fun SelectablePendingRow(
    item: PendingItem,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val accent = when (item.severity) {
        PendingSeverity.BLOCKER -> IosRed
        PendingSeverity.WARNING -> IosOrange
        PendingSeverity.INFO -> IosBlue
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (checked) IosBlueSoft else ElevatedBackground)
            .heightIn(min = 56.dp)
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("pending_select_${item.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            modifier = Modifier.testTag("pending_check_${item.id}"),
        )
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(30.dp)
                .background(accent, CircleShape),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = IosLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.detail,
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
