package com.workledger.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.workledger.app.domain.LiquidGlassIntensity
import com.workledger.app.domain.SettingsSearch
import com.workledger.app.domain.SettingsSearchEntry
import com.workledger.app.domain.SettingsSearchId
import com.workledger.app.domain.SurfaceOpacity
import com.workledger.app.domain.ThemeMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosFillSecondary
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.LocalLedgerDarkTheme
import com.workledger.app.ui.theme.LocalReduceMotion
import com.workledger.app.ui.theme.WorkLedgerMotion
import com.workledger.app.ui.theme.WorkLedgerTokens
import com.workledger.app.ui.theme.motionTween
import kotlin.math.roundToInt

@Composable
fun SettingsCenterScreen(
    settings: UserSettings,
    settingsSaveState: SettingsSaveState = SettingsSaveState(),
    appLockEnabled: Boolean,
    refreshRateLabel: String,
    onBack: () -> Unit,
    onOpenExperimental: () -> Unit,
    onReduceMotionChanged: (Boolean) -> Unit,
    onThemeModeChanged: (ThemeMode) -> Unit = {},
    onDynamicColorChanged: (Boolean) -> Unit = {},
    onRecordTemplatesEnabledChanged: (Boolean) -> Unit = {},
    onShiftTemplateApplyEnabledChanged: (Boolean) -> Unit = {},
    onOpenRecordTemplates: () -> Unit = {},
    onOpenProfiles: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenDataHealth: () -> Unit,
    onOpenAutoBackup: () -> Unit = {},
    onExportBackup: () -> Unit,
    onExportSettingsBackup: () -> Unit,
    onExportEncryptedBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenProjectAbout: () -> Unit,
    onOpenIncome: () -> Unit = {},
    onOpenGlobalSearch: () -> Unit = {},
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showThemeModeDialog by rememberSaveable { mutableStateOf(false) }
    val searchResults = remember(searchQuery) {
        SettingsSearch.search(searchQuery)
    }
    MiuixExperimentRoot(enabled = settings.miuixExperimentalEnabled) {
        SettingsSubpage(
            title = "设置",
            subtitle = "外观、实验、数据与安全，均只存本机",
            testTag = "settings_center_screen",
            saveEnabled = false,
            saveTag = null,
            onBack = onBack,
            onSave = null,
        ) {
        LedgerSearchField(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_search_field"),
            placeholder = "搜索设置、备份、隐私或实验功能",
            contentDescription = "搜索本机设置",
        )
        SettingsSaveStatusRow(settingsSaveState)

        if (searchQuery.isNotBlank()) {
            SettingsSearchResults(
                query = searchQuery,
                results = searchResults,
                settings = settings,
                onReduceMotionChanged = onReduceMotionChanged,
                onOpenThemeMode = { showThemeModeDialog = true },
                onDynamicColorChanged = onDynamicColorChanged,
                onRecordTemplatesEnabledChanged =
                    onRecordTemplatesEnabledChanged,
                onShiftTemplateApplyEnabledChanged =
                    onShiftTemplateApplyEnabledChanged,
                onOpenRecordTemplates = onOpenRecordTemplates,
                onOpenExperimental = onOpenExperimental,
                onOpenProfiles = onOpenProfiles,
                onOpenReminders = onOpenReminders,
                onOpenSecurity = onOpenSecurity,
                onOpenDataHealth = onOpenDataHealth,
                onOpenAutoBackup = onOpenAutoBackup,
                onExportBackup = onExportBackup,
                onExportSettingsBackup = onExportSettingsBackup,
                onExportEncryptedBackup = onExportEncryptedBackup,
                onImportBackup = onImportBackup,
                onExportCsv = onExportCsv,
                onImportCsv = onImportCsv,
                onOpenAbout = onOpenAbout,
                onOpenProjectAbout = onOpenProjectAbout,
                onOpenIncome = onOpenIncome,
                onOpenGlobalSearch = onOpenGlobalSearch,
            )
            Spacer(Modifier.height(24.dp))
        } else {
        SettingsHero()

        Spacer(Modifier.height(16.dp))
        IosSectionHeader(text = "查找")
        IosGroup {
            SettingsNavigationRow(
                symbol = "搜",
                title = "全库搜索",
                subtitle = "记录、设置、模板与开源许可一次查找",
                symbolBackground = IosBlueSoft,
                symbolColor = IosBlue,
                testTag = "settings_global_search",
                onClick = onOpenGlobalSearch,
            )
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "外观与交互")
        IosGroup {
            SettingsSwitchRow(
                symbol = "动",
                title = "减少动态效果",
                subtitle = if (settings.reduceMotion) {
                    "页面切换与展开立即完成"
                } else {
                    "使用轻微弹簧与渐变"
                },
                checked = settings.reduceMotion,
                testTag = "settings_reduce_motion",
                symbolBackground = IosGreenSoft,
                symbolColor = IosGreen,
                onCheckedChange = onReduceMotionChanged,
            )
            IosDivider(startPadding = 58.dp)
            SettingsNavigationRow(
                symbol = "明",
                title = "显示模式",
                subtitle = themeModeLabel(settings.themeMode),
                symbolBackground = IosBlueSoft,
                symbolColor = IosBlue,
                testTag = "settings_theme_mode",
                onClick = { showThemeModeDialog = true },
            )
            IosDivider(startPadding = 58.dp)
            SettingsSwitchRow(
                symbol = "色",
                title = "莫奈动态取色",
                subtitle = if (settings.dynamicColorEnabled) {
                    "已开启 · 跟随系统壁纸与深浅色"
                } else {
                    "使用记一笔蓝绿配色"
                },
                checked = settings.dynamicColorEnabled,
                testTag = "settings_dynamic_color",
                symbolBackground = IosBlueSoft,
                symbolColor = IosBlue,
                onCheckedChange = onDynamicColorChanged,
            )
            IosDivider(startPadding = 58.dp)
            SettingsInfoRow(
                symbol = "帧",
                title = "高刷新率适配",
                subtitle = refreshRateLabel,
                symbolBackground = IosBlueSoft,
                symbolColor = IosBlue,
                testTag = "settings_refresh_rate",
            )
            IosDivider(startPadding = 58.dp)
            SettingsNavigationRow(
                symbol = "验",
                title = "实验功能",
                subtitle = experimentalSubtitle(settings),
                symbolBackground = IosOrangeSoft,
                symbolColor = IosOrange,
                testTag = "settings_experimental",
                onClick = onOpenExperimental,
            )
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(
            text = "快捷录入",
            trailing = if (
                settings.recordTemplatesEnabled ||
                settings.shiftTemplateApplyEnabled
            ) {
                "已启用"
            } else {
                "按需开启"
            },
        )
        IosGroup {
            SettingsSwitchRow(
                symbol = "录",
                title = "记录模板",
                subtitle = if (settings.recordTemplatesEnabled) {
                    "已开启 · 记一笔可保存与套用"
                } else {
                    "开启后在记一笔中显示"
                },
                checked = settings.recordTemplatesEnabled,
                testTag = "settings_record_templates_enabled",
                symbolBackground = IosGreenSoft,
                symbolColor = IosGreen,
                onCheckedChange = onRecordTemplatesEnabledChanged,
            )
            if (settings.recordTemplatesEnabled) {
                IosDivider(startPadding = 58.dp)
                SettingsNavigationRow(
                    symbol = "理",
                    title = "管理记录模板",
                    subtitle = "查看、检查或删除已保存模板",
                    symbolBackground = IosGreenSoft,
                    symbolColor = IosGreen,
                    testTag = "settings_manage_record_templates",
                    onClick = onOpenRecordTemplates,
                )
            }
            IosDivider(startPadding = 58.dp)
            SettingsSwitchRow(
                symbol = "班",
                title = "套用班次",
                subtitle = if (settings.shiftTemplateApplyEnabled) {
                    "已开启 · 记一笔可快速带入时间"
                } else {
                    "开启后在记一笔中显示"
                },
                checked = settings.shiftTemplateApplyEnabled,
                testTag = "settings_shift_template_apply_enabled",
                symbolBackground = IosBlueSoft,
                symbolColor = IosBlue,
                onCheckedChange = onShiftTemplateApplyEnabledChanged,
            )
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "工作与提醒")
        IosGroup {
            SettingsNavigationRow(
                symbol = "工",
                title = "工作档案",
                subtitle = "新建、切换或管理工作配置",
                symbolBackground = IosBlueSoft,
                symbolColor = IosBlue,
                testTag = "settings_profiles",
                onClick = onOpenProfiles,
            )
            IosDivider(startPadding = 58.dp)
            SettingsNavigationRow(
                symbol = "铃",
                title = "提醒与小组件",
                subtitle = reminderSummary(settings),
                symbolBackground = IosOrangeSoft,
                symbolColor = IosOrange,
                testTag = "profile_reminders",
                onClick = onOpenReminders,
            )
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "安全与数据", trailing = "仅本机")
        IosGroup {
            SettingsNavigationRow(
                symbol = "锁",
                title = "应用锁",
                subtitle = if (appLockEnabled) {
                    "已开启 · PIN 与生物识别保护"
                } else {
                    "可选 PIN、图案与生物识别"
                },
                symbolBackground = IosGreenSoft,
                symbolColor = IosGreen,
                testTag = "profile_security",
                onClick = onOpenSecurity,
            )
            IosDivider(startPadding = 58.dp)
            SettingsNavigationRow(
                symbol = "检",
                title = "数据体检",
                subtitle = "检查异常工时、重复日期与备份",
                symbolBackground = IosBlueSoft,
                symbolColor = IosBlue,
                testTag = "profile_data_health",
                onClick = onOpenDataHealth,
            )
            IosDivider(startPadding = 58.dp)
            SettingsNavigationRow(
                symbol = "轮",
                title = "自动备份",
                subtitle = if (settings.autoBackupEnabled) {
                    "已开启 · 每 ${settings.autoBackupIntervalDays} 天轮换"
                } else {
                    "选择本地目录，按计划保留多个 JSON"
                },
                symbolBackground = IosGreenSoft,
                symbolColor = IosGreen,
                testTag = "settings_auto_backup",
                onClick = onOpenAutoBackup,
            )
            IosDivider(startPadding = 58.dp)
            SettingsActionRow(
                symbol = "备",
                title = "完整备份 JSON",
                subtitle = "工时、班次、收入与外观偏好",
                testTag = "export_backup",
                onClick = onExportBackup,
            )
            IosDivider(startPadding = 58.dp)
            SettingsActionRow(
                symbol = "密",
                title = "加密备份 JSON",
                subtitle = "密码加密，可在其它设备恢复",
                symbolBackground = IosGreenSoft,
                symbolColor = IosGreen,
                testTag = "export_encrypted_backup",
                onClick = onExportEncryptedBackup,
            )
            IosDivider(startPadding = 58.dp)
            SettingsActionRow(
                symbol = "设",
                title = "仅设置备份",
                subtitle = "只保存当前档案设置",
                symbolBackground = IosBlueSoft,
                symbolColor = IosBlue,
                testTag = "export_settings_backup",
                onClick = onExportSettingsBackup,
            )
            IosDivider(startPadding = 58.dp)
            SettingsActionRow(
                symbol = "复",
                title = "从 JSON 恢复",
                subtitle = "先校验，再替换全部本机数据",
                symbolBackground = IosOrangeSoft,
                symbolColor = IosOrange,
                testTag = "import_backup",
                onClick = onImportBackup,
            )
            IosDivider(startPadding = 58.dp)
            SettingsActionRow(
                symbol = "↑",
                title = "导出 CSV",
                subtitle = "保存全部工时记录",
                testTag = "export_csv",
                onClick = onExportCsv,
            )
            IosDivider(startPadding = 58.dp)
            SettingsActionRow(
                symbol = "↓",
                title = "导入 CSV",
                subtitle = "按日期合并并覆盖同日记录",
                symbolBackground = IosGreenSoft,
                symbolColor = IosGreen,
                testTag = "import_csv",
                onClick = onImportCsv,
            )
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(text = "关于")
        IosGroup {
            SettingsNavigationRow(
                symbol = "i",
                title = "关于与隐私",
                subtitle = "版本、本地存储与产品说明",
                symbolBackground = IosOrangeSoft,
                symbolColor = IosOrange,
                testTag = "profile_about",
                onClick = onOpenAbout,
            )
            IosDivider(startPadding = 58.dp)
            SettingsNavigationRow(
                symbol = "项",
                title = "关于此项目",
                subtitle = "项目地址、协议与第三方开源库",
                symbolBackground = IosBlueSoft,
                symbolColor = IosBlue,
                testTag = "profile_project_about",
                onClick = onOpenProjectAbout,
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "所有记录与设置都只保存在这台设备",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            style = MaterialTheme.typography.labelSmall,
            color = IosTertiaryLabel,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        }
        if (showThemeModeDialog) {
            ThemeModePickerDialog(
                selected = settings.themeMode,
                onSelect = { mode ->
                    showThemeModeDialog = false
                    onThemeModeChanged(mode)
                },
                onDismiss = { showThemeModeDialog = false },
            )
        }
        }
    }
}

private fun themeModeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "跟随系统 · 自动切换"
    ThemeMode.LIGHT -> "浅色 · 始终使用"
    ThemeMode.DARK -> "深色 · 始终使用"
}

@Composable
private fun ThemeModePickerDialog(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .testTag("theme_mode_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = ElevatedBackground,
            contentColor = IosLabel,
            shadowElevation = 22.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "显示模式",
                    modifier = Modifier.padding(
                        start = 22.dp,
                        top = 20.dp,
                        end = 22.dp,
                        bottom = 12.dp,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                )
                ThemeMode.entries.forEachIndexed { index, mode ->
                    if (index > 0) IosDivider(startPadding = 22.dp)
                    ThemeModeOptionRow(
                        mode = mode,
                        selected = mode == selected,
                        onClick = { onSelect(mode) },
                    )
                }
                IosDivider(startPadding = 0.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("theme_mode_cancel"),
                    ) {
                        Text("取消", color = IosBlue)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeModeOptionRow(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("theme_mode_option_${mode.name.lowercase()}")
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { this.selected = selected }
            .padding(horizontal = 22.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = when (mode) {
                    ThemeMode.SYSTEM -> "跟随系统"
                    ThemeMode.LIGHT -> "浅色"
                    ThemeMode.DARK -> "深色"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
            )
            Text(
                text = when (mode) {
                    ThemeMode.SYSTEM -> "随系统设置自动切换"
                    ThemeMode.LIGHT -> "始终使用浅色界面"
                    ThemeMode.DARK -> "始终使用深色界面"
                },
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = if (selected) "✓" else "",
            style = MaterialTheme.typography.titleMedium,
            color = IosBlue,
        )
    }
}

@Composable
private fun SettingsHero() {
    val darkTheme = LocalLedgerDarkTheme.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_hero"),
        shape = RoundedCornerShape(20.dp),
        color = ElevatedBackground,
        border = BorderStroke(0.5.dp, IosSeparator.copy(alpha = 0.42f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            IosBlueSoft.copy(alpha = 0.84f),
                            ElevatedBackground.copy(alpha = 0.94f),
                            IosOrangeSoft.copy(alpha = 0.48f),
                        ),
                    ),
                )
                .padding(horizontal = 16.dp, vertical = 15.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            ElevatedBackground.copy(
                                alpha = if (darkTheme) 0.62f else 0.82f,
                            ),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "设",
                        style = MaterialTheme.typography.titleLarge,
                        color = IosBlue,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "只属于这台设备",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = IosLabel,
                    )
                    Text(
            text = "按档案保存工作配置，外观与实验全应用共用",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSaveStatusRow(state: SettingsSaveState) {
    if (state.phase == SettingsSavePhase.IDLE) return
    val accent = when (state.phase) {
        SettingsSavePhase.SAVING -> IosOrange
        SettingsSavePhase.SAVED -> IosGreen
        SettingsSavePhase.FAILED -> IosOrange
        SettingsSavePhase.IDLE -> IosSecondaryLabel
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 4.dp, end = 4.dp)
            .testTag("settings_save_status")
            .semantics { stateDescription = state.message },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(accent, CircleShape),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = state.message,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
        )
    }
}

@Composable
private fun SettingsSearchResults(
    query: String,
    results: List<SettingsSearchEntry>,
    settings: UserSettings,
    onReduceMotionChanged: (Boolean) -> Unit,
    onOpenThemeMode: () -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onRecordTemplatesEnabledChanged: (Boolean) -> Unit,
    onShiftTemplateApplyEnabledChanged: (Boolean) -> Unit,
    onOpenRecordTemplates: () -> Unit,
    onOpenExperimental: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenDataHealth: () -> Unit,
    onOpenAutoBackup: () -> Unit,
    onExportBackup: () -> Unit,
    onExportSettingsBackup: () -> Unit,
    onExportEncryptedBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenProjectAbout: () -> Unit,
    onOpenIncome: () -> Unit,
    onOpenGlobalSearch: () -> Unit,
) {
    Spacer(Modifier.height(18.dp))
    IosSectionHeader(
        text = "搜索结果",
        trailing = "${results.size} 项",
    )
    if (results.isEmpty()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_search_empty"),
            shape = RoundedCornerShape(18.dp),
            color = ElevatedBackground,
            border = BorderStroke(0.5.dp, IosSeparator.copy(alpha = 0.42f)),
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 20.dp)) {
                Text(
                    text = "没有匹配“$query”的设置",
                    style = MaterialTheme.typography.bodyLarge,
                    color = IosLabel,
                )
                Spacer(Modifier.height(3.dp))
                Text(
            text = "可搜索备份、应用锁、提醒、CSV 与隐私",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }
        return
    }

    IosGroup {
        results.forEachIndexed { index, entry ->
            SettingsSearchResultRow(
                entry = entry,
                settings = settings,
                onReduceMotionChanged = onReduceMotionChanged,
                onDynamicColorChanged = onDynamicColorChanged,
                onRecordTemplatesEnabledChanged =
                    onRecordTemplatesEnabledChanged,
                onShiftTemplateApplyEnabledChanged =
                    onShiftTemplateApplyEnabledChanged,
                onClick = {
                    when (entry.id) {
                        SettingsSearchId.GLOBAL_SEARCH -> onOpenGlobalSearch()
                        SettingsSearchId.REDUCE_MOTION -> Unit
                        SettingsSearchId.THEME_MODE -> onOpenThemeMode()
                        SettingsSearchId.DYNAMIC_COLOR,
                        SettingsSearchId.REFRESH_RATE,
                        -> Unit
                        SettingsSearchId.RECORD_TEMPLATES -> {
                            if (settings.recordTemplatesEnabled) {
                                onOpenRecordTemplates()
                            }
                        }
                        SettingsSearchId.SHIFT_TEMPLATE_APPLY -> Unit
                        SettingsSearchId.EXPERIMENTAL -> onOpenExperimental()
                        SettingsSearchId.PROFILES -> onOpenProfiles()
                        SettingsSearchId.REMINDERS -> onOpenReminders()
                        SettingsSearchId.SECURITY -> onOpenSecurity()
                        SettingsSearchId.DATA_HEALTH -> onOpenDataHealth()
                        SettingsSearchId.AUTO_BACKUP -> onOpenAutoBackup()
                        SettingsSearchId.BACKUP -> onExportBackup()
                        SettingsSearchId.ENCRYPTED_BACKUP -> onExportEncryptedBackup()
                        SettingsSearchId.SETTINGS_BACKUP -> onExportSettingsBackup()
                        SettingsSearchId.RESTORE_BACKUP -> onImportBackup()
                        SettingsSearchId.EXPORT_CSV -> onExportCsv()
                        SettingsSearchId.IMPORT_CSV -> onImportCsv()
                        SettingsSearchId.ABOUT -> onOpenAbout()
                        SettingsSearchId.PROJECT_ABOUT -> onOpenProjectAbout()
                        SettingsSearchId.INCOME_SETTINGS -> onOpenIncome()
                    }
                },
            )
            if (index != results.lastIndex) {
                IosDivider(startPadding = 58.dp)
            }
        }
    }
}

@Composable
private fun SettingsSearchResultRow(
    entry: SettingsSearchEntry,
    settings: UserSettings,
    onReduceMotionChanged: (Boolean) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onRecordTemplatesEnabledChanged: (Boolean) -> Unit,
    onShiftTemplateApplyEnabledChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val symbol = when (entry.id) {
        SettingsSearchId.GLOBAL_SEARCH -> "搜"
        SettingsSearchId.REDUCE_MOTION -> "动"
        SettingsSearchId.THEME_MODE -> "明"
        SettingsSearchId.DYNAMIC_COLOR -> "色"
        SettingsSearchId.REFRESH_RATE -> "帧"
        SettingsSearchId.EXPERIMENTAL -> "验"
        SettingsSearchId.RECORD_TEMPLATES -> "录"
        SettingsSearchId.SHIFT_TEMPLATE_APPLY -> "班"
        SettingsSearchId.PROFILES -> "工"
        SettingsSearchId.REMINDERS -> "铃"
        SettingsSearchId.SECURITY -> "锁"
        SettingsSearchId.DATA_HEALTH -> "检"
        SettingsSearchId.AUTO_BACKUP -> "轮"
        SettingsSearchId.BACKUP -> "备"
        SettingsSearchId.ENCRYPTED_BACKUP -> "密"
        SettingsSearchId.SETTINGS_BACKUP -> "设"
        SettingsSearchId.RESTORE_BACKUP -> "复"
        SettingsSearchId.EXPORT_CSV -> "↑"
        SettingsSearchId.IMPORT_CSV -> "↓"
        SettingsSearchId.ABOUT -> "i"
        SettingsSearchId.PROJECT_ABOUT -> "项"
        SettingsSearchId.INCOME_SETTINGS -> "薪"
    }
    if (entry.id == SettingsSearchId.REDUCE_MOTION) {
        SettingsSwitchRow(
            symbol = symbol,
            title = entry.title,
            subtitle = entry.subtitle,
            checked = settings.reduceMotion,
            testTag = "settings_reduce_motion",
            symbolBackground = IosGreenSoft,
            symbolColor = IosGreen,
            onCheckedChange = onReduceMotionChanged,
        )
        return
    }
    if (entry.id == SettingsSearchId.DYNAMIC_COLOR) {
        SettingsSwitchRow(
            symbol = symbol,
            title = entry.title,
            subtitle = entry.subtitle,
            checked = settings.dynamicColorEnabled,
            testTag = "settings_dynamic_color",
            symbolBackground = IosBlueSoft,
            symbolColor = IosBlue,
            onCheckedChange = onDynamicColorChanged,
        )
        return
    }
    if (entry.id == SettingsSearchId.RECORD_TEMPLATES) {
        SettingsSwitchRow(
            symbol = symbol,
            title = entry.title,
            subtitle = entry.subtitle,
            checked = settings.recordTemplatesEnabled,
            testTag = "settings_record_templates_enabled",
            symbolBackground = IosGreenSoft,
            symbolColor = IosGreen,
            onCheckedChange = onRecordTemplatesEnabledChanged,
        )
        return
    }
    if (entry.id == SettingsSearchId.SHIFT_TEMPLATE_APPLY) {
        SettingsSwitchRow(
            symbol = symbol,
            title = entry.title,
            subtitle = entry.subtitle,
            checked = settings.shiftTemplateApplyEnabled,
            testTag = "settings_shift_template_apply_enabled",
            symbolBackground = IosBlueSoft,
            symbolColor = IosBlue,
            onCheckedChange = onShiftTemplateApplyEnabledChanged,
        )
        return
    }
    if (entry.id == SettingsSearchId.REFRESH_RATE) {
        SettingsInfoRow(
            symbol = symbol,
            title = entry.title,
            subtitle = "查看当前设备刷新率状态",
            symbolBackground = IosBlueSoft,
            symbolColor = IosBlue,
            testTag = "settings_search_result_refresh_rate",
        )
        return
    }
    if (entry.id == SettingsSearchId.THEME_MODE) {
        SettingsNavigationRow(
            symbol = symbol,
            title = entry.title,
            subtitle = themeModeLabel(settings.themeMode),
            symbolBackground = IosBlueSoft,
            symbolColor = IosBlue,
            testTag = "settings_theme_mode",
            onClick = onClick,
        )
        return
    }
    val isNavigation = entry.id in setOf(
        SettingsSearchId.GLOBAL_SEARCH,
        SettingsSearchId.EXPERIMENTAL,
        SettingsSearchId.PROFILES,
        SettingsSearchId.REMINDERS,
        SettingsSearchId.SECURITY,
        SettingsSearchId.DATA_HEALTH,
        SettingsSearchId.AUTO_BACKUP,
        SettingsSearchId.ABOUT,
        SettingsSearchId.PROJECT_ABOUT,
        SettingsSearchId.INCOME_SETTINGS,
    )
    if (isNavigation) {
        SettingsNavigationRow(
            symbol = symbol,
            title = entry.title,
            subtitle = entry.subtitle,
            symbolBackground = IosBlueSoft,
            symbolColor = IosBlue,
            testTag = "settings_search_result_${entry.id.name.lowercase()}",
            onClick = onClick,
        )
    } else {
        SettingsActionRow(
            symbol = symbol,
            title = entry.title,
            subtitle = entry.subtitle,
            symbolBackground = IosOrangeSoft,
            symbolColor = IosOrange,
            testTag = "settings_search_result_${entry.id.name.lowercase()}",
            onClick = onClick,
        )
    }
}

@Composable
fun ExperimentalSettingsScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onLiquidGlassChanged: (Boolean) -> Unit,
    onBottomBackgroundOpacityChanged: (Int) -> Unit,
    onSheetBackgroundOpacityChanged: (Int) -> Unit,
    onLiquidGlassIntensityChanged: (Int) -> Unit,
    onMiuixExperimentalChanged: (Boolean) -> Unit,
) {
    var glassDetailsExpanded by rememberSaveable { mutableStateOf(false) }
    MiuixExperimentRoot(enabled = settings.miuixExperimentalEnabled) {
        SettingsSubpage(
            title = "实验功能",
            subtitle = "先预览再启用，可随时关闭",
            testTag = "experimental_settings_screen",
            saveEnabled = false,
            saveTag = null,
            onBack = onBack,
            onSave = null,
        ) {
        ExperimentalHero(settings)

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(
            text = "液态玻璃",
            trailing = if (settings.liquidGlassEnabled) "已开启" else "默认关闭",
        )
        IosGroup {
            SettingsSwitchRow(
                symbol = "玻",
                title = "液态玻璃",
                subtitle = if (settings.liquidGlassEnabled) {
                    "顶栏、底栏与面板的半透明层次"
                } else {
                    "可选磨砂高光，不改变数据与布局"
                },
                checked = settings.liquidGlassEnabled,
                testTag = "profile_liquid_glass",
                symbolBackground = IosBlueSoft,
                symbolColor = IosBlue,
                onCheckedChange = onLiquidGlassChanged,
            )
            AnimatedVisibility(
                visible = settings.liquidGlassEnabled,
                enter = fadeIn(
                    motionTween(
                        WorkLedgerMotion.FastMillis,
                        LocalReduceMotion.current,
                    ),
                ) + expandVertically(
                    motionTween(
                        WorkLedgerMotion.StandardMillis,
                        LocalReduceMotion.current,
                    ),
                ),
                exit = fadeOut(
                    motionTween(
                        WorkLedgerMotion.InstantMillis,
                        LocalReduceMotion.current,
                    ),
                ) + shrinkVertically(
                    motionTween(
                        WorkLedgerMotion.StandardMillis,
                        LocalReduceMotion.current,
                    ),
                ),
            ) {
                Column {
                    IosDivider(startPadding = 58.dp)
                    GlassDetailsToggleRow(
                        expanded = glassDetailsExpanded,
                        bottomPercent = settings.bottomBarBackgroundOpacityPercent,
                        sheetPercent = settings.sheetBackgroundOpacityPercent,
                        intensityPercent = settings.liquidGlassIntensityPercent,
                        onToggle = {
                            glassDetailsExpanded = !glassDetailsExpanded
                        },
                    )
                    AnimatedVisibility(
                        visible = glassDetailsExpanded,
                        enter = fadeIn(
                            motionTween(
                                WorkLedgerMotion.FastMillis,
                                LocalReduceMotion.current,
                            ),
                        ) + expandVertically(
                            motionTween(
                                WorkLedgerMotion.StandardMillis,
                                LocalReduceMotion.current,
                            ),
                        ),
                        exit = fadeOut(
                            motionTween(
                                WorkLedgerMotion.InstantMillis,
                                LocalReduceMotion.current,
                            ),
                        ) + shrinkVertically(
                            motionTween(
                                WorkLedgerMotion.StandardMillis,
                                LocalReduceMotion.current,
                            ),
                        ),
                    ) {
                        Column(modifier = Modifier.testTag("glass_details_content")) {
                            IosDivider(startPadding = 16.dp)
                            GlassOpacityControl(
                                title = "底栏背景不透明度",
                                subtitle = "只控制悬浮胶囊底色",
                                value = settings.bottomBarBackgroundOpacityPercent,
                                testTag = "glass_bottom_opacity_slider",
                                minPercent = SurfaceOpacity.MIN_PERCENT,
                                maxPercent = SurfaceOpacity.MAX_PERCENT,
                                presets = liquidGlassPresets,
                                onValueChanged = onBottomBackgroundOpacityChanged,
                            )
                            IosDivider(startPadding = 16.dp)
                            GlassOpacityControl(
                                title = "记一笔面板不透明度",
                                subtitle = "只控制编辑面板底色",
                                value = settings.sheetBackgroundOpacityPercent,
                                testTag = "glass_sheet_opacity_slider",
                                minPercent = SurfaceOpacity.MIN_PERCENT,
                                maxPercent = SurfaceOpacity.MAX_PERCENT,
                                presets = liquidGlassPresets,
                                onValueChanged = onSheetBackgroundOpacityChanged,
                            )
                            IosDivider(startPadding = 16.dp)
                            GlassOpacityControl(
                                title = "液态玻璃透明度",
                                subtitle = "控制高光、渐变与描边",
                                value = settings.liquidGlassIntensityPercent,
                                testTag = "glass_intensity_slider",
                                minPercent = LiquidGlassIntensity.MIN_PERCENT,
                                maxPercent = LiquidGlassIntensity.MAX_PERCENT,
                                presets = liquidGlassIntensityPresets,
                                onValueChanged = onLiquidGlassIntensityChanged,
                            )
                            IosDivider(startPadding = 16.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "底栏与面板控制底色，玻璃控制装饰",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IosSecondaryLabel,
                                )
                                TextButton(
                                    onClick = {
                                        onBottomBackgroundOpacityChanged(
                                            SurfaceOpacity.DEFAULT_BOTTOM_PERCENT,
                                        )
                                        onSheetBackgroundOpacityChanged(
                                            SurfaceOpacity.DEFAULT_SHEET_PERCENT,
                                        )
                                        onLiquidGlassIntensityChanged(
                                            LiquidGlassIntensity.DEFAULT_PERCENT,
                                        )
                                    },
                                    modifier = Modifier.testTag("glass_opacity_reset"),
                                ) {
                                    Text(
                                        text = "恢复默认",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IosBlue,
                                    )
                                }
                            }
                            GlassPreviewCard(settings)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(
            text = "Miuix 组件实验",
            trailing = "v0.2.9",
        )
        IosGroup {
            SettingsSwitchRow(
                symbol = "M",
                title = "Miuix 控件",
                subtitle = if (settings.miuixExperimentalEnabled) {
                    "滑块与预览改用 Miuix 渲染"
                } else {
                    "仅实验区域使用 Miuix 控件"
                },
                checked = settings.miuixExperimentalEnabled,
                testTag = "settings_miuix_experiment",
                symbolBackground = IosBlueSoft,
                symbolColor = IosBlue,
                onCheckedChange = onMiuixExperimentalChanged,
            )
            if (settings.miuixExperimentalEnabled) {
                IosDivider(startPadding = 58.dp)
                MiuixExperimentPreview()
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "默认关闭，出现异常可随时恢复原界面",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            style = MaterialTheme.typography.bodySmall,
            color = IosSecondaryLabel,
        )
        Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ExperimentalHero(settings: UserSettings) {
    val darkTheme = LocalLedgerDarkTheme.current
    val activeCount = listOf(
        settings.liquidGlassEnabled,
        settings.miuixExperimentalEnabled,
    ).count { it }
    val quality = LocalLiquidGlassRenderQuality.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("experimental_hero"),
        shape = RoundedCornerShape(20.dp),
        color = IosOrangeSoft.copy(alpha = 0.62f),
        border = BorderStroke(
            0.5.dp,
            IosOrange.copy(alpha = 0.18f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        ElevatedBackground.copy(
                            alpha = if (darkTheme) 0.62f else 0.78f,
                        ),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "验",
                    style = MaterialTheme.typography.titleMedium,
                    color = IosOrange,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (activeCount == 0) {
                        "实验功能未开启"
                    } else {
                        "已开启 $activeCount 项实验功能"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                )
                Text(
                    text = "渲染档位：${
                        if (quality == LiquidGlassRenderQuality.STANDARD) {
                            "标准"
                        } else {
                            "轻量 · 自动降级"
                        }
                    }",
                    modifier = Modifier.testTag("experimental_render_quality"),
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
private fun GlassDetailsToggleRow(
    expanded: Boolean,
    bottomPercent: Int,
    sheetPercent: Int,
    intensityPercent: Int,
    onToggle: () -> Unit,
) {
    val summary = "底栏 ${SurfaceOpacity.normalize(bottomPercent)}% · " +
        "面板 ${SurfaceOpacity.normalize(sheetPercent)}% · " +
        "玻璃 ${LiquidGlassIntensity.normalize(intensityPercent)}%"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = WorkLedgerTokens.TouchTarget)
            .testTag("glass_details_toggle")
            .clickable(
                role = Role.Button,
                onClickLabel = if (expanded) "收起液态玻璃参数" else "展开液态玻璃参数",
                onClick = onToggle,
            )
            .semantics {
                stateDescription = if (expanded) "已展开" else "已收起"
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(IosBlueSoft, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "调",
                style = MaterialTheme.typography.labelLarge,
                color = IosBlue,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (expanded) "参数已展开" else "参数已收起",
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (expanded) "收起" else "展开",
            style = MaterialTheme.typography.labelMedium,
            color = IosBlue,
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = if (expanded) "⌃" else "⌄",
            style = MaterialTheme.typography.titleMedium,
            color = IosBlue,
        )
    }
}

@Composable
private fun GlassPreviewCard(settings: UserSettings) {
    val bottomOpacity = SurfaceOpacity.normalize(
        settings.bottomBarBackgroundOpacityPercent,
    ) / 100f
    val sheetOpacity = SurfaceOpacity.normalize(
        settings.sheetBackgroundOpacityPercent,
    ) / 100f
    val intensity = LiquidGlassIntensity.normalize(
        settings.liquidGlassIntensityPercent,
    ) / 100f
    val standardGlass = LocalLiquidGlassRenderQuality.current ==
        LiquidGlassRenderQuality.STANDARD
    val darkTheme = LocalLedgerDarkTheme.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("liquid_glass_preview"),
        shape = RoundedCornerShape(16.dp),
        color = IosFill,
        border = BorderStroke(0.5.dp, IosSeparator.copy(alpha = 0.42f)),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        ElevatedBackground.copy(
                            alpha = if (darkTheme) 0.72f else 0.86f,
                        ),
                    )
                    .drawBehind {
                        if (standardGlass) {
                            drawRect(
                                brush = liquidGlassTopBarBrush(
                                    progress = 1f,
                                    intensity = intensity,
                                    dark = darkTheme,
                                ),
                            )
                            drawRect(
                                brush = liquidGlassFrostBrush(
                                    progress = 1f,
                                    intensity = intensity,
                                    dark = darkTheme,
                                ),
                            )
                        }
                    }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "顶栏 · 固定",
                    style = MaterialTheme.typography.labelLarge,
                    color = IosLabel,
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        ElevatedBackground.copy(
                            alpha = effectiveSurfaceOpacity(bottomOpacity, 1f),
                        ),
                    )
                    .drawBehind {
                        if (standardGlass) {
                            drawRect(
                                brush = liquidGlassBottomBarBrush(
                                    progress = 1f,
                                    intensity = intensity,
                                    dark = darkTheme,
                                ),
                            )
                            drawRect(
                                brush = liquidGlassFrostBrush(
                                    progress = 1f,
                                    intensity = intensity,
                                    dark = darkTheme,
                                ),
                            )
                        }
                    }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    listOf("记时", "统计", "我的").forEachIndexed { index, label ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .padding(horizontal = 3.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (index == 0) {
                                        IosBlueSoft.copy(
                                            alpha = 0.18f + 0.77f * bottomOpacity,
                                        )
                                    } else {
                                        Color.Transparent
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (index == 0) IosBlue else IosSecondaryLabel,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        ElevatedBackground.copy(alpha = sheetOpacity),
                    )
                    .drawBehind {
                        if (standardGlass) {
                            drawRect(
                                brush = liquidGlassFrostBrush(
                                    progress = 1f,
                                    intensity = intensity,
                                    dark = darkTheme,
                                ),
                            )
                        }
                    }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "记一笔面板",
                    style = MaterialTheme.typography.labelLarge,
                    color = IosLabel,
                )
            }
            Text(
                text = "预览会随底栏、面板与玻璃参数即时变化",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun GlassOpacityControl(
    title: String,
    subtitle: String,
    value: Int,
    testTag: String,
    minPercent: Int,
    maxPercent: Int,
    presets: List<Int>,
    onValueChanged: (Int) -> Unit,
) {
    var localValue by remember(value) { mutableIntStateOf(value) }
    LaunchedEffect(value) {
        localValue = value
    }
    val normalized = localValue.coerceIn(minPercent, maxPercent)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTag}_control")
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
            Text(
                text = "$normalized%",
                modifier = Modifier
                    .background(IosBlueSoft, CircleShape)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = IosBlue,
            )
        }
        Spacer(Modifier.height(8.dp))
        LedgerSlider(
            value = normalized.toFloat(),
            onValueChange = { progress ->
                val next = progress.roundToInt()
                    .coerceIn(minPercent, maxPercent)
                if (next != localValue) {
                    localValue = next
                    onValueChanged(next)
                }
            },
            valueRange = minPercent.toFloat()..maxPercent.toFloat(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = normalized.toFloat(),
                        range = minPercent.toFloat()..maxPercent.toFloat(),
                    )
                    stateDescription = "$normalized%"
                },
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEach { preset ->
                IosChoiceChip(
                    label = "$preset%",
                    selected = normalized == preset,
                    onClick = {
                        if (localValue != preset) {
                            localValue = preset
                            onValueChanged(preset)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "${testTag}_preset_$preset",
                    selectedColor = IosBlueSoft,
                    selectedContentColor = IosBlue,
                    unselectedColor = IosFillSecondary,
                    unselectedContentColor = IosSecondaryLabel,
                    minHeight = WorkLedgerTokens.TouchTarget,
                    horizontalPadding = 4.dp,
                    textStyle = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun MiuixExperimentPreview() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("miuix_component_preview")
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Miuix 控件预览",
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
            )
            Text(
            text = "开关与滑块使用统一适配层渲染",
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
        }
        Spacer(Modifier.width(12.dp))
        LedgerSwitch(
            checked = true,
            onCheckedChange = null,
        )
    }
}

@Composable
private fun SettingsNavigationRow(
    symbol: String,
    title: String,
    subtitle: String,
    symbolBackground: Color,
    symbolColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(role = Role.Button, onClickLabel = title, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsSymbol(symbol, symbolBackground, symbolColor)
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = "›",
            style = MaterialTheme.typography.titleLarge,
            color = IosTertiaryLabel,
        )
    }
}

@Composable
private fun SettingsActionRow(
    symbol: String,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    symbolBackground: Color = IosBlueSoft,
    symbolColor: Color = IosBlue,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(role = Role.Button, onClickLabel = title, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsSymbol(symbol, symbolBackground, symbolColor)
        Spacer(Modifier.width(11.dp))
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
        Text(
            text = "›",
            style = MaterialTheme.typography.titleLarge,
            color = IosTertiaryLabel,
        )
    }
}

@Composable
private fun SettingsInfoRow(
    symbol: String,
    title: String,
    subtitle: String,
    symbolBackground: Color,
    symbolColor: Color,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsSymbol(symbol, symbolBackground, symbolColor)
        Spacer(Modifier.width(11.dp))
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
        Text(
            text = "自动",
            modifier = Modifier
                .background(IosGreenSoft, CircleShape)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = IosGreen,
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    symbol: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    symbolBackground: Color,
    symbolColor: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .semantics {
                stateDescription = toggleStateDescription(checked)
            }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsSymbol(symbol, symbolBackground, symbolColor)
        Spacer(Modifier.width(11.dp))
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
        Spacer(Modifier.width(8.dp))
        LedgerSwitch(
            checked = checked,
            onCheckedChange = null,
        )
    }
}

@Composable
private fun SettingsSymbol(
    symbol: String,
    background: Color,
    color: Color,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .background(background, RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
            color = color,
        )
    }
}

private fun experimentalSubtitle(settings: UserSettings): String {
    val enabled = buildList {
        if (settings.liquidGlassEnabled) add("液态玻璃")
        if (settings.miuixExperimentalEnabled) add("Miuix")
    }
    return if (enabled.isEmpty()) {
        "液态玻璃、Miuix 与自定义透明度"
    } else {
        "已开启 ${enabled.joinToString("、")}"
    }
}

private fun reminderSummary(settings: UserSettings): String {
    val enabled = buildList {
        if (settings.endOfDayReminderEnabled) add("下班")
        if (settings.monthEndReminderEnabled) add("工资周期")
        if (settings.backupReminderEnabled) add("备份")
    }
    return if (enabled.isEmpty()) {
        "未开启 · 点此设置提醒"
    } else {
        "已开启 ${enabled.joinToString("、")}"
    }
}

private val liquidGlassPresets = listOf(0, 40, 70, 100)
private val liquidGlassIntensityPresets = listOf(0, 40, 82, 100)
