package com.workledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.selection.SelectionContainer
import com.workledger.app.domain.OpenSourceCatalog
import com.workledger.app.domain.OpenSourceEntry
import com.workledger.app.domain.OpenSourceGroup
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosTertiaryLabel

@Composable
fun OpenSourceLicensesScreen(
    miuixEnabled: Boolean = false,
    onBack: () -> Unit,
    onOpenEntry: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = OpenSourceCatalog.search(query)

    MiuixExperimentRoot(enabled = miuixEnabled) {
        SettingsSubpage(
            title = "第三方开源库",
            subtitle = "运行时、构建依赖与内置许可证全文",
            testTag = "open_source_screen",
            saveEnabled = true,
            saveTag = null,
            onBack = onBack,
            onSave = null,
        ) {
        OpenSourceThanksCard()
        Spacer(Modifier.height(18.dp))
        OpenSourceSearchField(
            query = query,
            onQueryChange = { query = it },
        )
        Spacer(Modifier.height(20.dp))

        if (filtered.isEmpty()) {
            IosGroup {
                Text(
                    text = "没有匹配的开源库",
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("license_search_empty")
                        .padding(22.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosSecondaryLabel,
                )
            }
        } else {
            OpenSourceGroup.entries.forEach { group ->
                val entries = filtered.filter { it.group == group }
                if (entries.isEmpty()) return@forEach
                IosSectionHeader(
                    text = group.label,
                    trailing = "${entries.size} 项",
                )
                IosGroup {
                    entries.forEachIndexed { index, entry ->
                        OpenSourceEntryRow(
                            entry = entry,
                            onClick = { onOpenEntry(entry.id) },
                        )
                        if (index != entries.lastIndex) {
                            IosDivider(startPadding = 16.dp)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun OpenSourceLicenseDetailScreen(
    entry: OpenSourceEntry,
    miuixEnabled: Boolean = false,
    onBack: () -> Unit,
) {
    val licenseText = rememberLicenseText(entry.licenseTextRes)

    MiuixExperimentRoot(enabled = miuixEnabled) {
        SettingsSubpage(
            title = entry.name,
            subtitle = "${entry.license} · ${entry.version}",
            testTag = "license_detail_screen",
            saveEnabled = true,
            saveTag = null,
            onBack = onBack,
            onSave = null,
        ) {
        IosSectionHeader(text = "项目信息")
        IosGroup {
            LicenseFact("版本", entry.version)
            IosDivider()
            LicenseFact("许可证", entry.license)
            IosDivider()
            LicenseFact("版权", entry.copyright)
            IosDivider()
            Text(
                text = entry.description,
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = IosSecondaryLabel,
            )
            IosDivider()
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "项目地址",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
                Spacer(Modifier.height(4.dp))
                SelectionContainer {
                    Text(
                        text = entry.projectUrl,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IosBlue,
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        IosSectionHeader(
            text = "许可证全文",
            trailing = "APK 内置全文",
        )
        IosGroup {
            SelectionContainer {
                Text(
                    text = licenseText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("license_text")
                        .padding(16.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun OpenSourceThanksCard() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("open_source_thanks"),
        shape = RoundedCornerShape(20.dp),
        color = ElevatedBackground,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            IosBlueSoft.copy(alpha = 0.86f),
                            ElevatedBackground.copy(alpha = 0.96f),
                            IosGreenSoft.copy(alpha = 0.66f),
                        ),
                    ),
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        ElevatedBackground.copy(alpha = 0.82f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "谢",
                    style = MaterialTheme.typography.titleMedium,
                    color = IosGreen,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "感谢这些开源项目",
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                )
                Text(
                    text = "界面、数据与测试所用的开源项目",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }
    }
}

@Composable
private fun OpenSourceSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    LedgerSearchField(
        query = query,
        onQueryChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("open_source_search"),
        placeholder = "搜索项目、许可证或版本",
        contentDescription = "搜索第三方开源库",
    )
}

@Composable
private fun OpenSourceEntryRow(
    entry: OpenSourceEntry,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("license_entry_${entry.id}")
            .clickable(
                role = Role.Button,
                onClickLabel = "查看 ${entry.name} 许可证",
                onClick = onClick,
            )
            .semantics {
                contentDescription = "${entry.name}，${entry.license}，${entry.version}"
            }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(licenseBadgeColor(entry.group), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = entry.name.take(1),
                style = MaterialTheme.typography.labelLarge,
                color = licenseBadgeTextColor(entry.group),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.name,
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = entry.license,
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
private fun LicenseFact(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            modifier = Modifier.width(72.dp),
            style = MaterialTheme.typography.bodySmall,
            color = IosSecondaryLabel,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = IosLabel,
        )
    }
}

@Composable
private fun rememberLicenseText(resourceId: Int): String {
    val context = LocalContext.current
    return androidx.compose.runtime.remember(resourceId) {
        context.resources.openRawResource(resourceId)
            .bufferedReader()
            .use { reader -> reader.readText() }
    }
}

private fun licenseBadgeColor(group: OpenSourceGroup): Color = when (group) {
    OpenSourceGroup.RUNTIME -> IosBlueSoft
    OpenSourceGroup.TEST -> IosGreenSoft
    OpenSourceGroup.BUILD -> IosOrangeSoft
}

private fun licenseBadgeTextColor(group: OpenSourceGroup): Color = when (group) {
    OpenSourceGroup.RUNTIME -> IosBlue
    OpenSourceGroup.TEST -> IosGreen
    OpenSourceGroup.BUILD -> IosOrange
}
