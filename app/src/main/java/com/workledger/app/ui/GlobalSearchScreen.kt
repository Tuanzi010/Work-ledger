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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.workledger.app.domain.GlobalSearch
import com.workledger.app.domain.OpenSourceEntry
import com.workledger.app.domain.RecordTemplate
import com.workledger.app.domain.SettingsSearchEntry
import com.workledger.app.domain.SettingsSearchId
import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.WorkLedgerTokens
import java.util.Locale

@Composable
fun GlobalSearchScreen(
    records: List<WorkDay>,
    settings: UserSettings,
    shiftTemplates: List<ShiftTemplate>,
    onBack: () -> Unit,
    onRecordClick: (WorkDay) -> Unit,
    onSettingClick: (SettingsSearchId) -> Unit,
    onRecordTemplateClick: () -> Unit,
    onShiftTemplateClick: () -> Unit,
    onLicenseClick: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(
        query,
        records,
        settings.recordTemplates,
        settings.recordTemplatesEnabled,
        shiftTemplates,
    ) {
        GlobalSearch.search(
            query = query,
            records = records,
            settings = settings,
            shiftTemplates = shiftTemplates,
        )
    }

    MiuixExperimentRoot(enabled = settings.miuixExperimentalEnabled) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("global_search_screen"),
        ) {
            WorkLedgerTopBar(
                title = "全库搜索",
                subtitle = "记录、设置、模板与开源许可",
                testTag = "global_search_top_bar",
                onBack = onBack,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .testTag("global_search_scroll")
                    .padding(horizontal = WorkLedgerTokens.PageHorizontal),
            ) {
                Spacer(Modifier.height(10.dp))
                LedgerSearchField(
                    query = query,
                    onQueryChange = { query = it.take(80) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_field"),
                    placeholder = "搜索日期、备注、设置或模板",
                    contentDescription = "全库搜索",
                )
                Spacer(Modifier.height(16.dp))

                when {
                    query.isBlank() -> GlobalSearchIntro()
                    results.isEmpty -> GlobalSearchEmpty(query)
                    else -> {
                        Text(
                            text = "找到 ${results.totalCount} 条结果",
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("global_search_result_count"),
                            style = MaterialTheme.typography.labelMedium,
                            color = IosSecondaryLabel,
                        )
                        Spacer(Modifier.height(14.dp))
                        if (results.records.isNotEmpty()) {
                            GlobalSearchSection(
                                title = "工时记录",
                                count = results.records.size,
                            ) {
                                results.records.forEachIndexed { index, record ->
                                    GlobalSearchRow(
                                        symbol = record.date.dayOfMonth.toString(),
                                        title = "${record.date} · ${record.status.label}",
                                        subtitle = recordSummary(record),
                                        symbolColor = IosBlue,
                                        symbolBackground = IosBlueSoft,
                                        testTag = "global_search_record_${record.date}",
                                        onClick = { onRecordClick(record) },
                                    )
                                    if (index != results.records.lastIndex) {
                                        IosDivider(startPadding = 58.dp)
                                    }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                        }
                        if (results.settings.isNotEmpty()) {
                            GlobalSearchSection(
                                title = "设置",
                                count = results.settings.size,
                            ) {
                                results.settings.forEachIndexed { index, entry ->
                                    SettingsHitRow(
                                        entry = entry,
                                        onClick = { onSettingClick(entry.id) },
                                    )
                                    if (index != results.settings.lastIndex) {
                                        IosDivider(startPadding = 58.dp)
                                    }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                        }
                        if (results.recordTemplates.isNotEmpty()) {
                            GlobalSearchSection(
                                title = "记录模板",
                                count = results.recordTemplates.size,
                            ) {
                                results.recordTemplates.forEachIndexed { index, template ->
                                    RecordTemplateHitRow(
                                        template = template,
                                        onClick = onRecordTemplateClick,
                                    )
                                    if (index != results.recordTemplates.lastIndex) {
                                        IosDivider(startPadding = 58.dp)
                                    }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                        }
                        if (results.shiftTemplates.isNotEmpty()) {
                            GlobalSearchSection(
                                title = "班次模板",
                                count = results.shiftTemplates.size,
                            ) {
                                results.shiftTemplates.forEachIndexed { index, template ->
                                    ShiftTemplateHitRow(
                                        template = template,
                                        onClick = onShiftTemplateClick,
                                    )
                                    if (index != results.shiftTemplates.lastIndex) {
                                        IosDivider(startPadding = 58.dp)
                                    }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                        }
                        if (results.licenses.isNotEmpty()) {
                            GlobalSearchSection(
                                title = "开源许可",
                                count = results.licenses.size,
                            ) {
                                results.licenses.forEachIndexed { index, entry ->
                                    LicenseHitRow(
                                        entry = entry,
                                        onClick = { onLicenseClick(entry.id) },
                                    )
                                    if (index != results.licenses.lastIndex) {
                                        IosDivider(startPadding = 58.dp)
                                    }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}

@Composable
private fun GlobalSearchIntro() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("global_search_intro")
            .background(IosBlueSoft.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Text(
            text = "一处查找全部本机内容",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = IosLabel,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "支持日期、备注、状态、班次、设置、记录模板、班次模板与第三方许可",
            style = MaterialTheme.typography.bodySmall,
            color = IosSecondaryLabel,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("10月", "加班", "应用锁", "Miuix").forEach { sample ->
                Text(
                    text = sample,
                    modifier = Modifier
                        .background(IosBlueSoft, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = IosBlue,
                )
            }
        }
    }
}

@Composable
private fun GlobalSearchEmpty(query: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("global_search_empty")
            .padding(top = 46.dp, bottom = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(IosBlueSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "搜",
                style = MaterialTheme.typography.titleMedium,
                color = IosBlue,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "没有找到“$query”",
            style = MaterialTheme.typography.titleMedium,
            color = IosLabel,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "试试日期、备注中的一个词或更短的关键词",
            style = MaterialTheme.typography.bodySmall,
            color = IosSecondaryLabel,
        )
    }
}

@Composable
private fun GlobalSearchSection(
    title: String,
    count: Int,
    content: @Composable () -> Unit,
) {
    IosSectionHeader(
        text = title,
        trailing = "$count 条",
    )
    IosGroup {
        content()
    }
}

@Composable
private fun SettingsHitRow(
    entry: SettingsSearchEntry,
    onClick: () -> Unit,
) {
    GlobalSearchRow(
        symbol = "设",
        title = entry.title,
        subtitle = "${entry.section} · ${entry.subtitle}",
        symbolColor = IosGreen,
        symbolBackground = IosGreenSoft,
        testTag = "global_search_setting_${entry.id.name.lowercase()}",
        onClick = onClick,
    )
}

@Composable
private fun RecordTemplateHitRow(
    template: RecordTemplate,
    onClick: () -> Unit,
) {
    GlobalSearchRow(
        symbol = "录",
        title = template.name,
        subtitle = "${template.status.label} · ${template.shift.label} · " +
            WorkLedgerMath.formatHoursWithUnit(template.totalMinutes),
        symbolColor = IosOrange,
        symbolBackground = IosOrangeSoft,
        testTag = "global_search_record_template_${template.id}",
        onClick = onClick,
    )
}

@Composable
private fun ShiftTemplateHitRow(
    template: ShiftTemplate,
    onClick: () -> Unit,
) {
    GlobalSearchRow(
        symbol = template.shortLabel.take(2),
        title = template.name,
        subtitle = "${minutesLabel(template.startMinuteOfDay)}–" +
            "${minutesLabel(template.endMinuteOfDay)} · 休息 ${template.breakMinutes} 分钟",
        symbolColor = IosBlue,
        symbolBackground = IosBlueSoft,
        testTag = "global_search_shift_template_${template.id}",
        onClick = onClick,
    )
}

@Composable
private fun LicenseHitRow(
    entry: OpenSourceEntry,
    onClick: () -> Unit,
) {
    GlobalSearchRow(
        symbol = "©",
        title = entry.name,
        subtitle = "${entry.version} · ${entry.license}",
        symbolColor = IosGreen,
        symbolBackground = IosGreenSoft,
        testTag = "global_search_license_${entry.id}",
        onClick = onClick,
    )
}

@Composable
private fun GlobalSearchRow(
    symbol: String,
    title: String,
    subtitle: String,
    symbolColor: androidx.compose.ui.graphics.Color,
    symbolBackground: androidx.compose.ui.graphics.Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(role = Role.Button, onClickLabel = title, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(symbolBackground, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = symbol,
                style = MaterialTheme.typography.labelLarge,
                color = symbolColor,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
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
            text = "›",
            style = MaterialTheme.typography.titleLarge,
            color = IosTertiaryLabel,
        )
    }
}

private fun recordSummary(record: WorkDay): String = buildString {
    append(WorkLedgerMath.formatHoursWithUnit(record.totalMinutes))
    append(" · ")
    append(record.shift.label)
    if (record.note.isNotBlank()) {
        append(" · ")
        append(record.note)
    }
}

private fun minutesLabel(minuteOfDay: Int): String {
    val normalized = ((minuteOfDay % (24 * 60)) + 24 * 60) % (24 * 60)
    return String.format(Locale.ROOT, "%02d:%02d", normalized / 60, normalized % 60)
}
