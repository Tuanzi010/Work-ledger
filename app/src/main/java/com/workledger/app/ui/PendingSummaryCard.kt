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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.PendingItem
import com.workledger.app.domain.PendingResolution
import com.workledger.app.domain.PendingSeverity
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosRedSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel

@Composable
fun PendingSummaryCard(
    items: List<PendingItem>,
    onViewAll: () -> Unit,
    onAction: (PendingItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    IosGroup(modifier = modifier.testTag("pending_summary_card")) {
        Column {
            items.take(2).forEachIndexed { index, item ->
                PendingRow(
                    item = item,
                    onClick = { onAction(item) },
                )
                if (index < minOf(1, items.lastIndex)) {
                    IosDivider(startPadding = 16.dp, endPadding = 16.dp)
                }
            }
            if (items.size > 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = onViewAll)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = "查看全部 ${items.size} 项",
                        style = MaterialTheme.typography.labelMedium,
                        color = IosBlue,
                    )
                }
            }
        }
    }
}

@Composable
fun PendingRow(
    item: PendingItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onResolution: ((PendingResolution) -> Unit)? = null,
) {
    val severityColor = when (item.severity) {
        PendingSeverity.BLOCKER -> IosRed
        PendingSeverity.WARNING -> IosOrange
        PendingSeverity.INFO -> IosBlue
    }
    val severitySoft = when (item.severity) {
        PendingSeverity.BLOCKER -> IosRedSoft
        PendingSeverity.WARNING -> IosOrangeSoft
        PendingSeverity.INFO -> IosBlueSoft
    }
    val severityLabel = when (item.severity) {
        PendingSeverity.BLOCKER -> "阻断"
        PendingSeverity.WARNING -> "提示"
        PendingSeverity.INFO -> "信息"
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pending_item_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(
                    role = Role.Button,
                    onClickLabel = item.actionLabel,
                    onClick = onClick,
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(32.dp)
                    .background(severityColor, CircleShape),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = IosLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                shape = CircleShape,
                color = severitySoft,
            ) {
                Text(
                    text = severityLabel,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = severityColor,
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = "›",
                style = MaterialTheme.typography.titleLarge,
                color = IosTertiaryLabel,
            )
        }
        if (onResolution != null && item.resolutions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 29.dp, end = 12.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item.resolutions.forEach { resolution ->
                    TextButton(
                        onClick = { onResolution(resolution) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(
                                "pending_resolution_${item.id}_${resolution.name}",
                            ),
                    ) {
                        Text(
                            text = resolution.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
