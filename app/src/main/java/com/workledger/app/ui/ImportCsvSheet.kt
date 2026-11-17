package com.workledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.CsvImportCategory
import com.workledger.app.domain.CsvImportPlanItem
import com.workledger.app.domain.DayStatus
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.SystemBackground
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportCsvSheet(
    preview: CsvImportPreview,
    onDismiss: () -> Unit,
    onConfirm: (Set<LocalDate>) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedOverwriteDates by remember(preview) {
        mutableStateOf(emptySet<LocalDate>())
    }
    var showOverwriteConfirmation by remember(preview) { mutableStateOf(false) }
    val plan = remember(preview.plan, selectedOverwriteDates) {
        preview.plan.withSelectedOverwriteDates(selectedOverwriteDates)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SystemBackground,
        contentColor = IosLabel,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 5.dp)
                    .size(width = 36.dp, height = 5.dp)
                    .background(IosSeparator, CircleShape),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("import_csv_sheet")
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 24.dp),
        ) {
            IosSheetHeader(
                title = "导入 CSV",
                subtitle = "先核对影响，再写入本机",
                actionLabel = "取消",
                onAction = onDismiss,
            )

            Spacer(Modifier.height(18.dp))
            Text(
                text = "导入文件",
                modifier = Modifier.padding(start = 16.dp, bottom = 7.dp),
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
            IosGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(IosGreenSoft, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "CSV",
                            style = MaterialTheme.typography.labelSmall,
                            color = IosGreen,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preview.sourceName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = IosLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${preview.rowCount} 个数据行 · 仅作用于当前档案",
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "导入影响",
                modifier = Modifier.padding(start = 16.dp, bottom = 7.dp),
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
            IosGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("csv_import_summary")
                        .padding(vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CsvFact(
                        modifier = Modifier.weight(1f),
                        label = "新增",
                        value = plan.addCount,
                        tag = "csv_count_add",
                        accent = IosGreen,
                    )
                    ImportDivider()
                    CsvFact(
                        modifier = Modifier.weight(1f),
                        label = "覆盖",
                        value = plan.overwriteCount,
                        tag = "csv_count_overwrite",
                        accent = if (plan.overwriteCount > 0) IosOrange else IosLabel,
                    )
                    ImportDivider()
                    CsvFact(
                        modifier = Modifier.weight(1f),
                        label = "相同",
                        value = plan.sameCount,
                        tag = "csv_count_same",
                    )
                    ImportDivider()
                    CsvFact(
                        modifier = Modifier.weight(1f),
                        label = "跳过",
                        value = plan.skipCount,
                        tag = "csv_count_skip",
                    )
                    ImportDivider()
                    CsvFact(
                        modifier = Modifier.weight(1f),
                        label = "无效",
                        value = plan.invalidCount,
                        tag = "csv_count_invalid",
                        accent = if (plan.invalidCount > 0) IosOrange else IosLabel,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "日期明细",
                modifier = Modifier.padding(start = 16.dp, bottom = 7.dp),
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
            IosGroup {
                plan.items.forEachIndexed { index, item ->
                    if (index > 0) IosDivider(startPadding = 16.dp)
                    CsvPlanRow(
                        item = item,
                        onSelectedChange = { selected ->
                            selectedOverwriteDates = if (selected) {
                                selectedOverwriteDates + item.incoming.date
                            } else {
                                selectedOverwriteDates - item.incoming.date
                            }
                        },
                    )
                }
                if (plan.items.isEmpty()) {
                    CsvReportRow(
                        label = "没有可合并日期",
                        value = "请检查文件内容",
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "字段映射",
                modifier = Modifier.padding(start = 16.dp, bottom = 7.dp),
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
            IosGroup {
                CsvReportRow(
                    label = if (preview.mapping.hasHeader) "表头识别" else "无表头格式",
                    value = "已识别 ${preview.mapping.mappedCount} 个字段",
                    modifier = Modifier.testTag("csv_mapping_summary"),
                )
                if (preview.mapping.missingOptionalFields.isNotEmpty()) {
                    IosDivider(startPadding = 16.dp)
                    CsvReportRow(
                        label = "安全默认值",
                        value = preview.mapping.missingOptionalFields
                            .take(6)
                            .joinToString("、") { it.label },
                    )
                }
                if (preview.mapping.ignoredHeaders.isNotEmpty()) {
                    IosDivider(startPadding = 16.dp)
                    CsvReportRow(
                        label = "忽略未知列",
                        value = preview.mapping.ignoredHeaders.take(4).joinToString("、"),
                    )
                }
            }

            if (preview.duplicateDateDetails.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "重复日期",
                    modifier = Modifier.padding(start = 16.dp, bottom = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = IosSecondaryLabel,
                )
                IosGroup {
                    preview.duplicateDateDetails.take(5).forEachIndexed { index, duplicate ->
                        if (index > 0) IosDivider(startPadding = 16.dp)
                        CsvReportRow(
                            label = duplicate.date.toString(),
                            value = "第 ${duplicate.rowNumbers.joinToString("、")} 行，" +
                                "采用最后一行",
                        )
                    }
                    if (preview.duplicateDateDetails.size > 5) {
                        IosDivider(startPadding = 16.dp)
                        CsvReportRow(
                            label = "其余重复日期",
                            value = "${preview.duplicateDateDetails.size - 5} 个",
                        )
                    }
                }
            }

            if (preview.rowIssues.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "无效行报告",
                    modifier = Modifier.padding(start = 16.dp, bottom = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = IosSecondaryLabel,
                )
                IosGroup {
                    preview.rowIssues.take(6).forEachIndexed { index, issue ->
                        if (index > 0) IosDivider(startPadding = 16.dp)
                        CsvReportRow(
                            label = "第 ${issue.rowNumber} 行",
                            value = issue.reason,
                        )
                    }
                    if (preview.skippedRows > preview.rowIssues.size) {
                        IosDivider(startPadding = 16.dp)
                        CsvReportRow(
                            label = "其余无效行",
                            value = "${preview.skippedRows - preview.rowIssues.size} 行",
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            IosGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IosOrangeSoft.copy(alpha = 0.72f))
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 5.dp)
                            .size(6.dp)
                            .background(IosOrange, CircleShape),
                    )
                    Spacer(Modifier.width(9.dp))
                    Column {
                        Text(
                            text = "已有日期默认跳过，勾选后才会覆盖",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IosLabel,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "写入前自动创建安全点，成功后可在提示条撤销",
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            IosPrimaryButton(
                label = when {
                    !plan.hasWrites -> "请选择要导入的记录"
                    plan.overwriteCount > 0 ->
                        "导入 ${plan.selectedWriteCount} 天 · 覆盖 ${plan.overwriteCount} 天"
                    else -> "导入 ${plan.selectedWriteCount} 天记录"
                },
                onClick = {
                    if (plan.overwriteCount > 0) {
                        showOverwriteConfirmation = true
                    } else {
                        onConfirm(selectedOverwriteDates)
                    }
                },
                enabled = plan.hasWrites,
                modifier = Modifier.testTag("import_csv_confirm"),
            )
            Spacer(Modifier.height(2.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(
                    text = "暂不导入",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosBlue,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "只写入工时记录，不修改设置和工作档案",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
            )
        }
    }

    if (showOverwriteConfirmation) {
        IosAlertDialog(
            title = "确认覆盖已有记录",
            message = "本次会覆盖 ${plan.overwriteCount} 天原有记录。导入前会创建安全点，完成后仍可撤销",
            confirmLabel = "覆盖并导入",
            dismissLabel = "返回检查",
            destructive = true,
            onConfirm = {
                showOverwriteConfirmation = false
                onConfirm(selectedOverwriteDates)
            },
            onDismiss = { showOverwriteConfirmation = false },
        )
    }
}

@Composable
private fun CsvPlanRow(
    item: CsvImportPlanItem,
    onSelectedChange: (Boolean) -> Unit,
) {
    val category = item.category
    val accent = when (category) {
        CsvImportCategory.ADD -> IosGreen
        CsvImportCategory.OVERWRITE -> IosOrange
        CsvImportCategory.SAME -> IosSecondaryLabel
        CsvImportCategory.SKIP -> IosTertiaryLabel
        CsvImportCategory.INVALID -> IosOrange
    }
    val categoryLabel = when (category) {
        CsvImportCategory.ADD -> "新增记录"
        CsvImportCategory.OVERWRITE -> "将覆盖现有记录"
        CsvImportCategory.SAME -> if (item.selected) "写入相同值" else "已有记录，内容相同"
        CsvImportCategory.SKIP -> "已有记录，默认跳过"
        CsvImportCategory.INVALID -> "无效记录"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("csv_import_row_${item.incoming.date}")
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.incoming.date.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosLabel,
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "${statusLabel(item.incoming.status)} · " +
                        formatMinutes(item.incoming.totalMinutes),
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = categoryLabel,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.differenceSummary.isNotEmpty()) {
                Text(
                    text = "差异：${item.differenceSummary}",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (item.canSelect) {
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (item.selected) "写入" else "跳过",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.selected) IosBlue else IosSecondaryLabel,
                )
                LedgerCheckbox(
                    checked = item.selected,
                    onCheckedChange = onSelectedChange,
                    modifier = Modifier.testTag(
                        "csv_import_overwrite_${item.incoming.date}",
                    ),
                )
            }
        } else {
            Text(
                text = "自动",
                style = MaterialTheme.typography.labelSmall,
                color = IosGreen,
            )
        }
    }
}

@Composable
private fun CsvReportRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(0.42f),
            style = MaterialTheme.typography.bodySmall,
            color = IosSecondaryLabel,
        )
        Text(
            text = value,
            modifier = Modifier.weight(0.58f),
            style = MaterialTheme.typography.bodySmall,
            color = IosLabel,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun CsvFact(
    modifier: Modifier,
    label: String,
    value: Int,
    tag: String,
    accent: androidx.compose.ui.graphics.Color = IosLabel,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = value.toString(),
            modifier = Modifier.testTag(tag),
            style = MaterialTheme.typography.titleLarge,
            color = accent,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
            maxLines = 1,
        )
    }
}

private fun statusLabel(status: DayStatus): String = when (status) {
    DayStatus.WORKING -> "上班"
    DayStatus.REST -> "休息"
    DayStatus.LEAVE -> "请假"
}

private fun formatMinutes(minutes: Int): String {
    if (minutes <= 0) return "0 分钟"
    val hours = minutes / 60
    val remaining = minutes % 60
    return when {
        hours == 0 -> "$remaining 分钟"
        remaining == 0 -> "$hours 小时"
        else -> "$hours 小时 $remaining 分"
    }
}

@Composable
private fun ImportDivider() {
    Box(
        modifier = Modifier
            .width(0.5.dp)
            .height(34.dp)
            .background(IosSeparator),
    )
}
