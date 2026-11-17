package com.workledger.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.RecordTemplate
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel

@Composable
fun RecordTemplatesScreen(
    templates: List<RecordTemplate>,
    miuixEnabled: Boolean,
    onBack: () -> Unit,
    onDelete: (String) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit = { _, _ -> },
    onMove: (String, Int) -> Unit = { _, _ -> },
    onDuplicate: (String) -> Unit = {},
) {
    var pendingDelete by rememberSaveable { mutableStateOf<RecordTemplate?>(null) }
    var expandedTemplateId by rememberSaveable { mutableStateOf<String?>(null) }

    MiuixExperimentRoot(enabled = miuixEnabled) {
        SettingsSubpage(
            title = "记录模板",
            subtitle = "在记一笔面板保存，之后一键恢复完整填写状态",
            testTag = "record_templates_screen",
            saveEnabled = false,
            saveTag = null,
            onBack = onBack,
            onSave = null,
        ) {
            if (templates.isEmpty()) {
                EmptyRecordTemplatesCard()
            } else {
                IosSectionHeader(
                    text = "已保存",
                    trailing = "${templates.size} 个",
                )
                IosGroup {
                    templates.forEachIndexed { index, template ->
                        RecordTemplateRow(
                            index = index,
                            count = templates.size,
                            template = template,
                            expanded = expandedTemplateId == template.id,
                            onToggleExpanded = {
                                expandedTemplateId = if (
                                    expandedTemplateId == template.id
                                ) {
                                    null
                                } else {
                                    template.id
                                }
                            },
                            onToggleEnabled = {
                                onToggleEnabled(template.id, it)
                            },
                            onMoveUp = { onMove(template.id, -1) },
                            onMoveDown = { onMove(template.id, 1) },
                            onDuplicate = { onDuplicate(template.id) },
                            onDelete = { pendingDelete = template },
                        )
                        if (index != templates.lastIndex) {
                            IosDivider(startPadding = 58.dp)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "模板只会保存填写内容，不会改动班次模板或已有记录",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall,
                    color = IosTertiaryLabel,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    pendingDelete?.let { template ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = {
                Text(
                    text = "删除记录模板？",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                Text(
                    text = "“${template.name}”将从本机删除，已有工时记录不受影响",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onDelete(template.id)
                    },
                    modifier = Modifier.testTag("record_template_delete_confirm"),
                ) {
                    Text("删除", color = IosBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("取消", color = IosSecondaryLabel)
                }
            },
        )
    }
}

@Composable
private fun EmptyRecordTemplatesCard() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("record_templates_empty"),
        shape = RoundedCornerShape(20.dp),
        color = ElevatedBackground,
        border = BorderStroke(0.5.dp, IosSeparator.copy(alpha = 0.42f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(IosGreenSoft, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "记",
                    style = MaterialTheme.typography.titleMedium,
                    color = IosGreen,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "还没有记录模板",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = IosLabel,
                )
                Text(
                    text = "打开记一笔，填好后点“保存当前”",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RecordTemplateRow(
    index: Int,
    count: Int,
    template: RecordTemplate,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("record_template_${template.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        if (template.enabled) IosBlueSoft else IosSeparator.copy(
                            alpha = 0.24f,
                        ),
                        RoundedCornerShape(11.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "记",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (template.enabled) IosBlue else IosTertiaryLabel,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = template.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (template.enabled) IosLabel else IosTertiaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (template.enabled) {
                        recordTemplateSummary(template)
                    } else {
                        "已停用 · ${recordTemplateSummary(template)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            LedgerSwitch(
                checked = template.enabled,
                onCheckedChange = onToggleEnabled,
                modifier = Modifier.testTag(
                    "record_template_enabled_${template.id}",
                ),
            )
            TextButton(
                onClick = onToggleExpanded,
                modifier = Modifier.testTag("record_template_manage_${template.id}"),
            ) {
                Text(
                    text = if (expanded) "收起" else "管理",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosBlue,
                )
            }
        }
        if (expanded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 58.dp, end = 8.dp, bottom = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onMoveUp,
                    enabled = index > 0,
                    modifier = Modifier.testTag("record_template_up_${template.id}"),
                ) {
                    Text("上移", color = if (index > 0) IosBlue else IosTertiaryLabel)
                }
                TextButton(
                    onClick = onMoveDown,
                    enabled = index < count - 1,
                    modifier = Modifier.testTag("record_template_down_${template.id}"),
                ) {
                    Text(
                        "下移",
                        color = if (index < count - 1) IosBlue else IosTertiaryLabel,
                    )
                }
                TextButton(
                    onClick = onDuplicate,
                    modifier = Modifier.testTag("record_template_duplicate_${template.id}"),
                ) {
                    Text("复制", color = IosBlue)
                }
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("record_template_delete_${template.id}"),
                ) {
                    Text("删除", color = IosBlue)
                }
            }
        } else {
            Spacer(Modifier.height(10.dp))
        }
    }
}

internal fun recordTemplateSummary(template: RecordTemplate): String = buildList {
    add(template.status.label)
    add(template.shift.label)
    if (template.totalMinutes > 0) {
        add(WorkLedgerMath.formatHoursWithUnit(template.totalMinutes))
    }
    if ((template.overtimeMinutes ?: 0) > 0) {
        add(
            "加班 ${WorkLedgerMath.formatHoursWithUnit(template.overtimeMinutes ?: 0)}",
        )
    }
    template.leaveType?.let { add(it.label) }
}.joinToString(" · ")
