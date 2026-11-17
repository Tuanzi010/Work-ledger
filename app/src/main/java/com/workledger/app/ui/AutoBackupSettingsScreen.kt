package com.workledger.app.ui

import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.BackupHealthEvaluator
import com.workledger.app.domain.BackupHealthState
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
import com.workledger.app.ui.theme.WorkLedgerTokens
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AutoBackupSettingsScreen(
    settings: UserSettings,
    running: Boolean,
    onBack: () -> Unit,
    onSelectDirectory: () -> Unit,
    onEnabledChanged: (Boolean) -> Unit,
    onIntervalChanged: (Int) -> Unit,
    onRetentionChanged: (Int) -> Unit,
    onRunNow: () -> Unit,
) {
    MiuixExperimentRoot(enabled = settings.miuixExperimentalEnabled) {
        SettingsSubpage(
            title = "自动备份",
            subtitle = "只写入你选择的本地目录",
            testTag = "auto_backup_screen",
            saveEnabled = false,
            saveTag = null,
            onBack = onBack,
            onSave = null,
        ) {
            AutoBackupHero(settings = settings)
            Spacer(Modifier.height(20.dp))

            IosSectionHeader(text = "本地目录")
            IosGroup {
                AutoBackupActionRow(
                    symbol = "夹",
                    title = if (settings.autoBackupDirectoryUri.isBlank()) {
                        "选择备份目录"
                    } else {
                        "更换备份目录"
                    },
                    subtitle = directoryLabel(settings.autoBackupDirectoryUri),
                    symbolColor = IosBlue,
                    symbolBackground = IosBlueSoft,
                    testTag = "auto_backup_choose_directory",
                    onClick = onSelectDirectory,
                )
                if (settings.autoBackupDirectoryUri.isNotBlank()) {
                    IosDivider(startPadding = 58.dp)
                    AutoBackupSwitchRow(
                        symbol = "启",
                        title = "自动轮换备份",
                        subtitle = if (settings.autoBackupEnabled) {
                            "每 ${settings.autoBackupIntervalDays} 天保留最近 ${
                                settings.autoBackupRetentionCount
                            } 份"
                        } else {
                            "开启后按周期在后台生成本地 JSON"
                        },
                        checked = settings.autoBackupEnabled,
                        testTag = "auto_backup_enabled",
                        onCheckedChange = onEnabledChanged,
                    )
                }
            }

            if (settings.autoBackupDirectoryUri.isNotBlank()) {
                Spacer(Modifier.height(20.dp))
                IosSectionHeader(text = "轮换规则", trailing = "JSON")
                IosGroup {
                    AutoBackupChoiceRow(
                        title = "备份间隔",
                        values = listOf(1, 3, 7, 30),
                        selected = settings.autoBackupIntervalDays,
                        label = { value -> if (value == 1) "每天" else "$value 天" },
                        testTag = "auto_backup_interval",
                        onSelected = onIntervalChanged,
                    )
                    IosDivider(startPadding = 16.dp)
                    AutoBackupChoiceRow(
                        title = "保留数量",
                        values = listOf(3, 7, 14, 30),
                        selected = settings.autoBackupRetentionCount,
                        label = { value -> "$value 份" },
                        testTag = "auto_backup_retention",
                        onSelected = onRetentionChanged,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            IosSectionHeader(text = "运行状态")
            IosGroup {
                AutoBackupStatusRow(settings = settings)
                IosDivider(startPadding = 16.dp)
                AutoBackupActionRow(
                    symbol = "备",
                    title = if (running) "正在创建备份" else "立即创建一份备份",
                    subtitle = if (settings.autoBackupDirectoryUri.isBlank()) {
                        "先选择本地目录"
                    } else {
                        "不等待下一次计划，马上写入所选目录"
                    },
                    symbolColor = IosGreen,
                    symbolBackground = IosGreenSoft,
                    testTag = "auto_backup_run_now",
                    enabled = !running &&
                        settings.autoBackupDirectoryUri.isNotBlank(),
                    onClick = onRunNow,
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "备份文件可直接通过“从 JSON 恢复”导入",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodySmall,
                color = IosTertiaryLabel,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AutoBackupHero(settings: UserSettings) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auto_backup_hero"),
        shape = RoundedCornerShape(20.dp),
        color = IosGreenSoft.copy(alpha = 0.78f),
        border = BorderStroke(0.5.dp, IosGreen.copy(alpha = 0.22f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        ElevatedBackground.copy(alpha = 0.78f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "轮",
                    style = MaterialTheme.typography.titleMedium,
                    color = IosGreen,
                )
            }
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "可回滚的本地副本",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = IosLabel,
                )
                Text(
                    text = if (settings.autoBackupEnabled) {
                        "计划已开启 · 只保留最近 ${settings.autoBackupRetentionCount} 份"
                    } else {
                        "目录选好后可开启计划备份"
                    },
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
private fun AutoBackupSwitchRow(
    symbol: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = WorkLedgerTokens.TouchTarget)
            .clickable(
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AutoBackupSymbol(symbol = symbol, color = IosGreen, background = IosGreenSoft)
        Spacer(Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = IosGreen,
            ),
        )
    }
}

@Composable
private fun AutoBackupActionRow(
    symbol: String,
    title: String,
    subtitle: String,
    symbolColor: Color,
    symbolBackground: Color,
    testTag: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = WorkLedgerTokens.TouchTarget)
            .testTag(testTag)
            .semantics { contentDescription = title }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AutoBackupSymbol(
            symbol = symbol,
            color = if (enabled) symbolColor else IosTertiaryLabel,
            background = if (enabled) symbolBackground else IosBlueSoft,
        )
        Spacer(Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) IosLabel else IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = if (enabled) "›" else "",
            style = MaterialTheme.typography.titleLarge,
            color = IosTertiaryLabel,
        )
    }
}

@Composable
private fun AutoBackupChoiceRow(
    title: String,
    values: List<Int>,
    selected: Int,
    label: (Int) -> String,
    testTag: String,
    onSelected: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = IosLabel,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            values.forEach { value ->
                val isSelected = value == selected
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            role = Role.RadioButton,
                            onClick = { onSelected(value) },
                        )
                        .testTag("${testTag}_$value"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        IosBlueSoft
                    } else {
                        ElevatedBackground.copy(alpha = 0.62f)
                    },
                    border = BorderStroke(
                        0.5.dp,
                        if (isSelected) IosBlue.copy(alpha = 0.28f) else IosSeparator,
                    ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label(value),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) IosBlue else IosSecondaryLabel,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoBackupStatusRow(settings: UserSettings) {
    val health = BackupHealthEvaluator.evaluate(
        settings = settings,
        today = LocalDate.now(),
    )
    val title = when (health.state) {
        BackupHealthState.DISABLED -> "自动备份未开启"
        BackupHealthState.DIRECTORY_MISSING -> health.attentionTitle.orEmpty()
        BackupHealthState.NEVER_SUCCEEDED -> health.attentionTitle.orEmpty()
        BackupHealthState.HEALTHY -> "自动备份正常"
        BackupHealthState.OVERDUE -> health.attentionTitle.orEmpty()
        BackupHealthState.FAILED -> health.attentionTitle.orEmpty()
    }
    val detail = when (health.state) {
        BackupHealthState.DISABLED -> if (settings.autoBackupDirectoryUri.isBlank()) {
            "选择目录后可开启自动轮换"
        } else {
            "开启后按周期在本地生成 JSON"
        }
        BackupHealthState.DIRECTORY_MISSING,
        BackupHealthState.NEVER_SUCCEEDED,
        BackupHealthState.OVERDUE,
        BackupHealthState.FAILED,
        -> health.attentionDetail(
            intervalDays = settings.autoBackupIntervalDays,
            lastError = settings.autoBackupLastError,
        )
        BackupHealthState.HEALTHY -> "上次成功 · ${
            formatBackupTime(settings.autoBackupLastSuccessEpochMillis ?: 0L)
        }"
    }
    val accent = when (health.state) {
        BackupHealthState.HEALTHY -> IosGreen
        BackupHealthState.DISABLED -> IosTertiaryLabel
        BackupHealthState.DIRECTORY_MISSING,
        BackupHealthState.NEVER_SUCCEEDED,
        BackupHealthState.OVERDUE,
        BackupHealthState.FAILED,
        -> IosOrange
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .size(9.dp)
                .background(
                    accent,
                    CircleShape,
                ),
        )
        Spacer(Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                modifier = Modifier.testTag("auto_backup_status_title"),
                style = MaterialTheme.typography.bodyMedium,
                color = if (health.needsAttention) IosOrange else IosLabel,
            )
            Text(
                text = detail,
                modifier = Modifier.testTag("auto_backup_status_detail"),
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AutoBackupSymbol(
    symbol: String,
    color: Color,
    background: Color,
) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .size(32.dp)
            .background(background, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.labelLarge,
            color = color,
        )
    }
}

private fun directoryLabel(uriText: String): String {
    if (uriText.isBlank()) return "未选择 · 点此打开系统目录选择器"
    return runCatching {
        Uri.parse(uriText).lastPathSegment
            ?.substringAfterLast(':')
            ?.takeIf(String::isNotBlank)
            ?: "已选择本地目录"
    }.getOrDefault("已选择本地目录")
}

private fun formatBackupTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("M月d日 HH:mm"))
