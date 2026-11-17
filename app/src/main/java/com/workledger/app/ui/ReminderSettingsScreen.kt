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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.workledger.app.domain.ReminderPlanner
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WidgetSnapshot
import com.workledger.app.domain.WorkLedgerMath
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
import java.time.LocalDate
import java.time.ZonedDateTime

@Composable
fun ReminderSettingsScreen(
    settings: UserSettings,
    today: LocalDate,
    widgetSnapshot: WidgetSnapshot,
    notificationsEnabled: Boolean,
    onRequestNotifications: () -> Unit,
    onSendTestNotification: () -> Unit,
    onBack: () -> Unit,
    onSave: (UserSettings) -> Unit,
) {
    var endOfDayEnabled by remember(settings.endOfDayReminderEnabled) {
        mutableStateOf(settings.endOfDayReminderEnabled)
    }
    var endOfDayMinute by remember(settings.endOfDayReminderMinuteOfDay) {
        mutableIntStateOf(settings.endOfDayReminderMinuteOfDay)
    }
    var workdaysOnly by remember(settings.reminderWorkdaysOnly) {
        mutableStateOf(settings.reminderWorkdaysOnly)
    }
    var monthEndEnabled by remember(settings.monthEndReminderEnabled) {
        mutableStateOf(settings.monthEndReminderEnabled)
    }
    var backupEnabled by remember(settings.backupReminderEnabled) {
        mutableStateOf(settings.backupReminderEnabled)
    }
    var backupIntervalDays by remember(settings.backupReminderIntervalDays) {
        mutableIntStateOf(settings.backupReminderIntervalDays)
    }
    var showTimePicker by remember { mutableStateOf(false) }
    var backupAnchorEpochDay by remember(settings.backupReminderAnchorEpochDay) {
        mutableStateOf(settings.backupReminderAnchorEpochDay)
    }

    val updated = settings.copy(
        endOfDayReminderEnabled = endOfDayEnabled,
        endOfDayReminderMinuteOfDay = endOfDayMinute,
        reminderWorkdaysOnly = workdaysOnly,
        monthEndReminderEnabled = monthEndEnabled,
        backupReminderEnabled = backupEnabled,
        backupReminderIntervalDays = backupIntervalDays,
        backupReminderAnchorEpochDay = when {
            !backupEnabled -> null
            backupAnchorEpochDay == null -> today.toEpochDay()
            else -> backupAnchorEpochDay
        },
    )
    val cycleEndSubtitle = remember(
        updated.monthEndReminderEnabled,
        updated.payCycleStartDay,
        updated.payCycleEndDay,
        today,
    ) {
        if (!updated.monthEndReminderEnabled) {
            "已关闭"
        } else {
            ReminderPlanner.nextMonthEnd(updated, ZonedDateTime.now())?.let { next ->
                "下次 ${next.monthValue}月${next.dayOfMonth}日 " +
                    WorkLedgerMath.formatMinuteOfDay(
                        ReminderPlanner.MONTH_END_MINUTE_OF_DAY,
                    )
            } ?: "已关闭"
        }
    }

    MiuixExperimentRoot(enabled = settings.miuixExperimentalEnabled) {
        SettingsSubpage(
            title = "提醒与小组件",
            subtitle = "本地通知、小组件与快捷记一笔",
            testTag = "reminder_settings_screen",
            saveEnabled = true,
            saveTag = "save_reminders",
            onBack = onBack,
            onSave = { onSave(updated) },
        ) {
        IosSectionHeader(text = "通知权限")
        IosGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (notificationsEnabled) IosGreenSoft else IosOrangeSoft,
                            RoundedCornerShape(12.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (notificationsEnabled) "✓" else "!",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (notificationsEnabled) IosGreen else IosOrange,
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (notificationsEnabled) {
                            "系统通知已开启"
                        } else {
                            "系统通知未开启"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = IosLabel,
                    )
                    Text(
                        text = if (notificationsEnabled) {
                "提醒只在本机弹出"
                        } else {
                            "不开通知也可以记录，只是不会收到提醒"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
                if (!notificationsEnabled) {
                    TextButton(
                        onClick = onRequestNotifications,
                        modifier = Modifier.testTag("reminder_notification_permission"),
                    ) {
                        Text("开启", color = IosBlue)
                    }
                }
            }
            if (notificationsEnabled) {
                IosDivider(startPadding = 62.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_test_notification")
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "发送测试提醒",
                            onClick = onSendTestNotification,
                        )
                        .padding(start = 62.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "发送测试提醒",
                        style = MaterialTheme.typography.bodyLarge,
                        color = IosBlue,
                        modifier = Modifier.weight(1f),
                    )
                    Text("›", color = IosTertiaryLabel)
                }
            }
        }

        Spacer(Modifier.height(WorkLedgerTokens.SectionGap))
        IosSectionHeader(text = "提醒")
        IosGroup {
            ReminderSwitchRow(
                title = "下班提醒",
                subtitle = "到点提醒补记今天的工时",
                checked = endOfDayEnabled,
                onCheckedChange = { endOfDayEnabled = it },
                testTag = "reminder_end_of_day_toggle",
            )
            if (endOfDayEnabled) {
                IosDivider(startPadding = 16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_end_of_day_time")
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "选择下班提醒时间",
                        ) { showTimePicker = true }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "提醒时间",
                            style = MaterialTheme.typography.bodyLarge,
                            color = IosLabel,
                        )
                        Text(
                            text = "每天 ${WorkLedgerMath.formatMinuteOfDay(endOfDayMinute)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                        )
                    }
                    Text(
                        text = WorkLedgerMath.formatMinuteOfDay(endOfDayMinute),
                        style = MaterialTheme.typography.titleMedium,
                        color = IosBlue,
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("›", color = IosTertiaryLabel)
                }
                IosDivider(startPadding = 16.dp)
                ReminderSwitchRow(
                    title = "仅工作日提醒",
                subtitle = "按工时与班次中的工作日判断",
                    checked = workdaysOnly,
                    onCheckedChange = { workdaysOnly = it },
                    testTag = "reminder_workdays_only_toggle",
                )
            }
            IosDivider(startPadding = 16.dp)
            ReminderSwitchRow(
                title = "工资周期结束提醒",
                subtitle = cycleEndSubtitle,
                checked = monthEndEnabled,
                onCheckedChange = { monthEndEnabled = it },
                testTag = "reminder_month_end_toggle",
            )
            IosDivider(startPadding = 16.dp)
            ReminderSwitchRow(
                title = "定期备份提醒",
                subtitle = "按间隔提醒导出完整 JSON",
                checked = backupEnabled,
                onCheckedChange = { enabled ->
                    backupEnabled = enabled
                    if (enabled && backupAnchorEpochDay == null) {
                        backupAnchorEpochDay = today.toEpochDay()
                    }
                },
                testTag = "reminder_backup_toggle",
            )
            if (backupEnabled) {
                IosDivider(startPadding = 16.dp)
                Column(modifier = Modifier.padding(WorkLedgerTokens.CardPadding)) {
                    Text(
                        text = "提醒间隔",
                        style = MaterialTheme.typography.bodyLarge,
                        color = IosLabel,
                    )
                    Spacer(Modifier.height(8.dp))
                    IosSegmentedControl(
                        options = listOf(7, 14, 30),
                        selected = backupIntervalDays,
                        label = { days -> "$days 天" },
                        onSelect = { backupIntervalDays = it },
                        optionTag = { days -> "reminder_interval_$days" },
                    )
                    Spacer(Modifier.height(8.dp))
                    val anchor = (backupAnchorEpochDay ?: today.toEpochDay())
                        .let(LocalDate::ofEpochDay)
                    Text(
                        text = "下一次提醒不会早于 ${
                            anchor.plusDays(backupIntervalDays.toLong())
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                }
            }
        }

        Spacer(Modifier.height(WorkLedgerTokens.SectionGap))
        IosSectionHeader(text = "桌面小组件")
        WidgetPreviewCard(snapshot = widgetSnapshot)
        Spacer(Modifier.height(12.dp))
            Text(
            text = "提醒由本地调度，省电模式可能稍晚触发",
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
        }
    }

    if (showTimePicker) {
        LedgerTimePickerDialog(
            title = "下班提醒时间",
            initialMinuteOfDay = endOfDayMinute,
            onDismiss = { showTimePicker = false },
            onConfirm = { minute ->
                endOfDayMinute = minute
                showTimePicker = false
            },
        )
    }
}

@Composable
private fun ReminderSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = WorkLedgerTokens.RowMinHeight)
            .clickable(
                role = Role.Switch,
                onClickLabel = title,
            ) { onCheckedChange(!checked) }
            .semantics {
                toggleableState = if (checked) {
                    ToggleableState.On
                } else {
                    ToggleableState.Off
                }
                stateDescription = toggleStateDescription(checked)
            }
            .padding(horizontal = WorkLedgerTokens.CardPadding, vertical = 10.dp),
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
        Spacer(Modifier.width(8.dp))
        LedgerSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(testTag),
        )
    }
}

@Composable
private fun WidgetPreviewCard(snapshot: WidgetSnapshot) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reminder_widget_preview"),
        shape = RoundedCornerShape(WorkLedgerTokens.CardRadius),
        color = ElevatedBackground,
        border = BorderStroke(0.5.dp, IosSeparator.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(WorkLedgerTokens.CardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(IosBlue, CircleShape),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "记一笔 · 今日",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = IosBlue,
                )
                Text(
                    text = snapshot.profileName,
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = snapshot.todayStatus,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = IosLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = snapshot.weekSummary,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = snapshot.hint,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "＋ 记一笔",
                    modifier = Modifier
                        .clip(RoundedCornerShape(13.dp))
                        .background(IosBlueSoft)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = IosBlue,
                )
            }
            Spacer(Modifier.height(12.dp))
            IosDivider(startPadding = 0.dp)
            Spacer(Modifier.height(10.dp))
            Text(
            text = "长按桌面添加小组件，保存后立即刷新",
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
        }
    }
}
