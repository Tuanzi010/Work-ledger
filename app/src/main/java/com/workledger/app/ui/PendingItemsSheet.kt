package com.workledger.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosFillSecondary
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosRedSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.PrimaryButtonBlue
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

    val maxSheetHeight = (
        LocalConfiguration.current.screenHeightDp * PENDING_SHEET_MAX_HEIGHT_FRACTION
    ).dp.coerceAtLeast(280.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = ElevatedBackground,
        scrimColor = Color.Black.copy(alpha = 0.42f),
        contentColor = IosLabel,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 5.dp)
                    .background(IosSeparator, CircleShape),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 18.dp)
                .testTag("pending_items_sheet"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "本周期待处理",
                            style = MaterialTheme.typography.headlineMedium,
                            color = IosLabel,
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (items.any { it.severity == PendingSeverity.BLOCKER }) {
                                IosRedSoft
                            } else {
                                IosOrangeSoft
                            },
                        ) {
                            Text(
                                text = "${items.size} 项",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (items.any { it.severity == PendingSeverity.BLOCKER }) {
                                    IosRed
                                } else {
                                    IosOrange
                                },
                            )
                        }
                    }
                }
                if (missingDates.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(CircleShape)
                            .testTag("pending_batch_toggle")
                            .clickable(
                                role = Role.Button,
                                onClickLabel = if (selectingMissing) "取消批量确认" else "批量确认",
                                onClick = {
                                    selectingMissing = !selectingMissing
                                    if (!selectingMissing) selectedDates = emptySet()
                                },
                            ),
                        shape = CircleShape,
                        color = if (selectingMissing) IosFill else IosBlueSoft,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (selectingMissing) "取消" else "批量确认",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (selectingMissing) IosSecondaryLabel else IosBlue,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(IosFillSecondary)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "关闭",
                            onClick = onDismiss,
                        )
                        .semantics { contentDescription = "关闭" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "×",
                        style = MaterialTheme.typography.titleLarge,
                        color = IosSecondaryLabel,
                    )
                }
            }

            if (selectingMissing) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = IosFillSecondary,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "已选 ${selectedDates.size} 天",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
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
                                .heightIn(min = 44.dp)
                                .testTag("pending_batch_select_all"),
                        ) {
                            Text(
                                text = if (selectedDates.size == missingDates.size) {
                                    "取消全选"
                                } else {
                                    "全选"
                                },
                                color = IosBlue,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                            cardStyle = true,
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
            }

            if (selectingMissing) {
                Spacer(Modifier.height(12.dp))
                IosPrimaryButton(
                    label = if (selectedDates.isEmpty()) {
                        "请选择缺失日期"
                    } else {
                        "确认所选 ${selectedDates.size} 天没有出勤"
                    },
                    enabled = selectedDates.isNotEmpty(),
                    onClick = { showBatchConfirmation = true },
                    containerColor = PrimaryButtonBlue,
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .testTag("pending_select_${item.id}")
            .clickable(role = Role.Checkbox, onClick = onToggle),
        shape = RoundedCornerShape(18.dp),
        color = if (checked) IosBlueSoft else IosFillSecondary,
        border = if (checked) BorderStroke(1.2.dp, IosBlue.copy(alpha = 0.42f)) else null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggle() },
                modifier = Modifier.testTag("pending_check_${item.id}"),
                colors = CheckboxDefaults.colors(
                    checkedColor = PrimaryButtonBlue,
                    checkmarkColor = Color.White,
                ),
            )
            Spacer(Modifier.width(4.dp))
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
                Spacer(Modifier.height(2.dp))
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
}

private const val PENDING_SHEET_MAX_HEIGHT_FRACTION = 0.52f
