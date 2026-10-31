package com.workledger.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.DataHealthIssue
import com.workledger.app.domain.DataHealthReport
import com.workledger.app.domain.DataHealthSeverity
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosRedSoft
import com.workledger.app.ui.theme.IosSecondaryLabel

@Composable
fun DataHealthScreen(
    report: DataHealthReport,
    onBack: () -> Unit,
    onExportDiagnostic: () -> Unit,
) {
    val accent = when (report.highestSeverity) {
        DataHealthSeverity.OK -> IosGreen
        DataHealthSeverity.INFO -> IosBlue
        DataHealthSeverity.WARNING -> IosOrange
        DataHealthSeverity.ERROR -> IosRed
    }
    val soft = when (report.highestSeverity) {
        DataHealthSeverity.OK -> IosGreenSoft
        DataHealthSeverity.INFO -> IosBlueSoft
        DataHealthSeverity.WARNING -> IosOrangeSoft
        DataHealthSeverity.ERROR -> IosRedSoft
    }

    Column(modifier = Modifier.fillMaxSize().testTag("data_health_screen")) {
        WorkLedgerTopBar(
            title = "数据体检",
            subtitle = "检查本机记录、班次引用与备份",
            testTag = "data_health_top_bar",
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 28.dp),
        ) {
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = soft,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(accent, RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (report.highestSeverity == DataHealthSeverity.OK) "✓" else "!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (report.isHealthy) "数据状态良好" else "发现需要检查的项目",
                        style = MaterialTheme.typography.titleLarge,
                        color = IosLabel,
                    )
                    Text(
                        text = "${report.recordCount} 条记录 · ${report.profileCount} 份工作 · ${report.issues.size} 项提示",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "检查日期 ${report.checkedAt}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IosSecondaryLabel,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            IosSectionHeader(text = "检查结果")
            IosGroup {
                if (report.issues.isEmpty()) {
                    Text(
                        text = "没有发现异常，继续正常记录即可",
                        modifier = Modifier.padding(16.dp).testTag("data_health_empty"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = IosSecondaryLabel,
                    )
                } else {
                    report.issues.forEachIndexed { index, issue ->
                        if (index > 0) IosDivider(startPadding = 58.dp)
                        HealthIssueRow(issue)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            IosSectionHeader(text = "诊断摘要")
            IosGroup {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "生成不含备注、金额与设备信息的摘要",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosSecondaryLabel,
                    )
                    Spacer(Modifier.height(12.dp))
                    IosPrimaryButton(
                        label = "生成脱敏诊断摘要",
                        onClick = onExportDiagnostic,
                        modifier = Modifier.testTag("data_health_export"),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "只读取本机数据，不会上传或自动修改",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HealthIssueRow(issue: DataHealthIssue) {
    val (background, color, symbol) = when (issue.severity) {
        DataHealthSeverity.OK -> Triple(IosGreenSoft, IosGreen, "✓")
        DataHealthSeverity.INFO -> Triple(IosBlueSoft, IosBlue, "i")
        DataHealthSeverity.WARNING -> Triple(IosOrangeSoft, IosOrange, "!")
        DataHealthSeverity.ERROR -> Triple(IosRedSoft, IosRed, "×")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .clearAndSetSemantics {
                contentDescription =
                    "${issue.severity.label}：${issue.title}，${issue.detail}"
            },
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(background, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = symbol,
                style = MaterialTheme.typography.labelMedium,
                color = color,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = issue.title,
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
            )
            Text(
                text = issue.detail,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
