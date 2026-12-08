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
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.data.summary
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.SystemBackground
import java.time.DayOfWeek
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportBackupSheet(
    preview: BackupImportPreview,
    miuixEnabled: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val backup = preview.backup
    val settings = backup.settings
    val incomeLabel = when (settings.incomeMode) {
        IncomeMode.HOURLY ->
            "时薪 ¥${WorkLedgerMath.formatHourlyRate(settings.hourlyRateCents)}"

        IncomeMode.DAILY ->
            "日薪 ${WorkLedgerMath.formatMoney(settings.dailySalaryCents.toLong())}"

        IncomeMode.MONTHLY ->
            "月薪 ${WorkLedgerMath.formatMoney(settings.monthlySalaryCents.toLong())}"

        IncomeMode.WEEKLY ->
            "周薪 ${WorkLedgerMath.formatMoney(settings.weeklySalaryCents.toLong())} · 每周${
                weekdayLabel(settings.weekStartsOn).removePrefix("周")
            }开始"
    }
    val cycleLabel = if (settings.incomeMode == IncomeMode.WEEKLY) {
        "每周${weekdayLabel(settings.weekStartsOn).removePrefix("周")}开始 · 固定 7 天"
    } else {
        "${settings.payCycleStartDay}–${settings.payCycleEndDay} 日"
    }

    MiuixExperimentRoot(enabled = miuixEnabled) {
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
                .testTag("import_backup_sheet")
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 24.dp),
        ) {
            IosSheetHeader(
                title = if (preview.settingsOnly) "恢复设置备份" else "恢复完整备份",
        subtitle = "文件已校验，确认前不会写入",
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
                            .size(38.dp)
                            .background(IosBlueSoft, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (preview.encrypted) "ENC" else "JSON",
                            style = MaterialTheme.typography.labelSmall,
                            color = IosBlue,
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
                            text = buildString {
                                append("记一笔 v${backup.appVersion}")
                                append(" · ")
                                append(if (preview.settingsOnly) "仅设置" else "完整备份")
                                append(" · ")
                                append(formatByteCount(preview.sourceSizeBytes))
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "备份信息",
                modifier = Modifier.padding(start = 16.dp, bottom = 7.dp),
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
            IosGroup {
                BackupDetailRow(
                    label = "备份范围",
                    value = if (preview.settingsOnly) "仅当前档案设置" else "完整本机数据",
                )
                IosDivider(startPadding = 16.dp)
                BackupDetailRow(
                    label = "文件格式",
                    value = if (preview.encrypted) "AES-GCM 加密 JSON" else "JSON",
                )
                IosDivider(startPadding = 16.dp)
                BackupDetailRow(
                    label = "完整性摘要",
                    value = if (backup.integrity != null) {
                        "数量校验通过"
                    } else {
                        "旧版备份 · 无摘要"
                    },
                )
                IosDivider(startPadding = 16.dp)
                BackupDetailRow(
                    label = "Schema / 生成时间",
                    value = "v${backup.schemaVersion} · ${formatExportTime(backup.exportedAt)}",
                )
                IosDivider(startPadding = 16.dp)
                BackupDetailRow(
                    label = "日期范围",
                    value = preview.dateRange.label,
                )
                IosDivider(startPadding = 16.dp)
                BackupDetailRow(
                    label = "本机对比",
                    value = preview.differences.summary(),
                )
                IosDivider(startPadding = 16.dp)
                BackupDetailRow(
                    label = "设置差异",
                    value = when {
                        !preview.differences.settingsChanged -> "与当前一致"
                        preview.differences.settingsChangeGroups.isEmpty() ->
                            "有设置变化"

                        else -> preview.differences.settingsChangeGroups
                            .joinToString(" · ")
                    },
                )
            }

            if (backup.defaultedFields.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "会被重置为默认值",
                    modifier = Modifier.padding(start = 16.dp, bottom = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = IosOrange,
                )
                IosGroup {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                    ) {
                        Text(
                            text = "这份备份来自较早版本，缺少以下设置。" +
                                "恢复后它们会回到默认值，原备份里没有这些内容，无法找回。",
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = backup.defaultedFields.joinToString("、"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = IosLabel,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "备份内容",
                modifier = Modifier.padding(start = 16.dp, bottom = 7.dp),
                style = MaterialTheme.typography.labelMedium,
                color = IosSecondaryLabel,
            )
            if (!preview.settingsOnly) IosGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                ) {
                    BackupFact(
                        modifier = Modifier.weight(1f),
                        label = "工时记录",
                        value = preview.recordCount.toString(),
                        unit = "天",
                        accent = IosGreen,
                    )
                    BackupFactDivider()
                    BackupFact(
                        modifier = Modifier.weight(1f),
                        label = "班次模板",
                        value = preview.templateCount.toString(),
                        unit = "个",
                        accent = IosBlue,
                    )
                    BackupFactDivider()
                    BackupFact(
                        modifier = Modifier.weight(1f),
                        label = "轮班周期",
                        value = preview.rotationDays.toString(),
                        unit = "天",
                    )
                }
                IosDivider(startPadding = 16.dp)
                BackupDetailRow(
                    label = "收入设置",
                    value = incomeLabel,
                )
                IosDivider(startPadding = 16.dp)
                BackupDetailRow(
                    label = "工资周期",
                    value = cycleLabel,
                )
                IosDivider(startPadding = 16.dp)
                BackupDetailRow(
                    label = "工资结算",
                    value = if (preview.closeoutCount > 0) {
                        "${preview.closeoutCount} 个版本"
                    } else {
                        "无结算记录"
                    },
                )
                IosDivider(startPadding = 16.dp)
                BackupDetailRow(
                    label = "目标",
                    value = buildString {
                        append(
                            if (settings.monthlyIncomeTargetCents > 0) {
                                "收入 ${WorkLedgerMath.formatMoney(
                                    settings.monthlyIncomeTargetCents.toLong(),
                                )}"
                            } else {
                                "收入目标未设置"
                            },
                        )
                        append(" · ")
                        append(
                            if (settings.monthlyTargetMinutes > 0) {
                                "工时 ${WorkLedgerMath.formatHoursWithUnit(
                                    settings.monthlyTargetMinutes,
                                )}"
                            } else {
                                "工时目标未设置"
                            },
                        )
                    },
                )
                IosDivider(startPadding = 16.dp)
                BackupDetailRow(
                    label = "目标周期",
                    value = settings.goalPeriodMode.label,
                )
                IosDivider(startPadding = 16.dp)
                BackupDetailRow(
                    label = "自定义日历",
                    value = buildString {
                        append(
                            if (preview.overrideCount > 0) {
                                "${preview.overrideCount} 条标记"
                            } else {
                                "没有自定义标记"
                            },
                        )
                        append(" · ")
                        append(
                            if (preview.holidayCount > 0) {
                                "节假日 ${preview.holidayCount} 条"
                            } else {
                                "节假日用内置数据"
                            },
                        )
                    },
                )
            }

            if (preview.settingsOnly) {
                IosGroup {
                    BackupDetailRow(
                        label = "收入与工资周期",
                        value = "$incomeLabel · $cycleLabel",
                    )
                    IosDivider(startPadding = 16.dp)
                    BackupDetailRow(
                        label = "目标与提醒",
                        value = reminderBackupSummary(settings),
                    )
                    IosDivider(startPadding = 16.dp)
                    BackupDetailRow(
                        label = "工时记录",
                        value = "不包含，恢复后保持 ${preview.differences.currentRecordCount} 天",
                    )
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
                            .background(IosRed, CircleShape),
                    )
                    Spacer(Modifier.width(9.dp))
                    Column {
                        Text(
                            text = if (preview.settingsOnly) {
                                "只替换当前档案设置"
                            } else {
                                "恢复会替换全部本机数据"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = IosLabel,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (preview.settingsOnly) {
            "收入、工资周期、目标、工时偏好与提醒会替换；工时记录与日历保持不变"
                            } else {
            "当前工时、班次、轮班、收入、目标与日历都会替换，失败时自动回滚"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            IosPrimaryButton(
                label = if (preview.settingsOnly) {
                    "应用设置并保留 ${preview.differences.currentRecordCount} 天记录"
                } else {
                    "替换并恢复 ${preview.recordCount} 天记录"
                },
                onClick = onConfirm,
                modifier = Modifier.testTag("import_backup_confirm"),
            )
            Spacer(Modifier.height(2.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("import_backup_cancel"),
            ) {
                Text(
                    text = "暂不恢复",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosBlue,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "只有确认恢复后才会写入本机；关闭此页不会改动任何数据",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
            )
            }
        }
    }
}

private fun formatByteCount(bytes: Long): String = when {
    bytes <= 0 -> "大小未知"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0))
}

private fun formatExportTime(value: String): String =
    value.replace('T', ' ').substringBefore('.').removeSuffix("Z")

private fun reminderBackupSummary(
    settings: com.workledger.app.domain.UserSettings,
): String {
    val enabled = listOf(
        settings.endOfDayReminderEnabled,
        settings.monthEndReminderEnabled,
        settings.backupReminderEnabled,
    ).count { it }
    return if (enabled == 0) "未启用提醒" else "已启用 $enabled 类提醒"
}

@Composable
private fun BackupFact(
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
private fun BackupFactDivider() {
    Box(
        modifier = Modifier
            .width(0.5.dp)
            .height(34.dp)
            .background(IosSeparator),
    )
}

@Composable
private fun BackupDetailRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = IosLabel,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = IosSecondaryLabel,
            textAlign = TextAlign.End,
        )
    }
}

private fun weekdayLabel(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "周一"
    DayOfWeek.TUESDAY -> "周二"
    DayOfWeek.WEDNESDAY -> "周三"
    DayOfWeek.THURSDAY -> "周四"
    DayOfWeek.FRIDAY -> "周五"
    DayOfWeek.SATURDAY -> "周六"
    DayOfWeek.SUNDAY -> "周日"
}
