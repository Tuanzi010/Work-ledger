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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.SystemBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportCsvSheet(
    preview: CsvImportPreview,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                title = "恢复备份",
        subtitle = "先核对，再写入本机",
                actionLabel = "取消",
                onAction = onDismiss,
            )

            Spacer(Modifier.height(18.dp))
            Text(
                text = "备份文件",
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
                            text = "${preview.rowCount} 个数据行 · 本机记录按日期合并",
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "导入概览",
                modifier = Modifier.padding(start = 16.dp, bottom = 7.dp),
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
            IosGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                ) {
                    ImportFact(
                        modifier = Modifier.weight(1f),
                        label = "可导入",
                        value = preview.days.size.toString(),
                        unit = "天",
                        accent = IosGreen,
                    )
                    ImportDivider()
                    ImportFact(
                        modifier = Modifier.weight(1f),
                        label = "重复日期",
                        value = preview.duplicateDates.toString(),
                        unit = "条",
                    )
                    ImportDivider()
                    ImportFact(
                        modifier = Modifier.weight(1f),
                        label = "跳过",
                        value = preview.skippedRows.toString(),
                        unit = "行",
                        accent = if (preview.skippedRows > 0) IosOrange else IosLabel,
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
                        label = "使用安全默认值",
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
                    text = "跳过行报告",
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
                            label = "其余跳过行",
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
                            text = "同日期会覆盖，未列出的日期保留",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IosLabel,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
            text = "建议先导出当前数据；格式异常的行不会写入",
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            IosPrimaryButton(
                label = "确认映射并导入 ${preview.days.size} 天记录",
                onClick = onConfirm,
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
                text = "导入不会修改设置、工作日和默认班次",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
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
private fun ImportFact(
    modifier: Modifier,
    label: String,
    value: String,
    unit: String,
    accent: androidx.compose.ui.graphics.Color = IosLabel,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
        )
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
            )
            Text(
                text = unit,
                modifier = Modifier.padding(start = 2.dp, bottom = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
            )
        }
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
