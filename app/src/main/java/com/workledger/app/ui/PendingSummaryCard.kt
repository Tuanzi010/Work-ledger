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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.PendingItem
import com.workledger.app.domain.PendingKind
import com.workledger.app.domain.PendingResolution
import com.workledger.app.domain.PendingSeverity
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFillSecondary
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosRedSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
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
                    IosDivider(startPadding = 66.dp, endPadding = 0.dp)
                }
            }
            if (items.size > 2) {
                IosDivider(startPadding = 66.dp, endPadding = 0.dp)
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
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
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
    cardStyle: Boolean = false,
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
    val iconKey = when (item.kind) {
        PendingKind.MISSING_SCHEDULED_DAY -> "历"
        PendingKind.INCOMPLETE_TIMED_ENTRY -> "时"
        PendingKind.CALENDAR_CONFLICT -> "alert"
        PendingKind.INCOME_NOT_CONFIGURED -> "¥"
        PendingKind.CYCLE_NOT_CLOSED -> "备"
        PendingKind.BACKUP_STALE -> "备"
    }

    val containerModifier = if (cardStyle) {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(IosFillSecondary)
            .testTag("pending_item_${item.id}")
    } else {
        modifier
            .fillMaxWidth()
            .testTag("pending_item_${item.id}")
    }

    Column(modifier = containerModifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable(
                    role = Role.Button,
                    onClickLabel = item.actionLabel,
                    onClick = onClick,
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LedgerIconTile(
                symbol = iconKey,
                background = severitySoft,
                tint = severityColor,
                tileSize = 38.dp,
                cornerRadius = 12.dp,
                iconSize = 19.dp,
            )
            Spacer(Modifier.width(12.dp))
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
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = IosSecondaryLabel,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = severitySoft,
            ) {
                Text(
                    text = severityLabel,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = severityColor,
                )
            }
            Spacer(Modifier.width(6.dp))
            LedgerSymbolGlyph(
                symbol = "chevR",
                tint = IosTertiaryLabel,
                size = 16.dp,
            )
        }
        if (onResolution != null && item.resolutions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item.resolutions.forEach { resolution ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .testTag(
                                "pending_resolution_${item.id}_${resolution.name}",
                            )
                            .clickable(
                                role = Role.Button,
                                onClickLabel = resolution.label,
                                onClick = { onResolution(resolution) },
                            ),
                        shape = RoundedCornerShape(12.dp),
                        color = if (cardStyle) ElevatedBackground else IosBlueSoft,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = resolution.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = IosBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
