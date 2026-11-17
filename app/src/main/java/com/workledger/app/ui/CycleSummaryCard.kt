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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.CloseoutStatus
import com.workledger.app.domain.CycleForecast
import com.workledger.app.domain.PendingSeverity
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel

@Composable
fun CycleSummaryCard(
    state: LedgerUiState,
    forecast: CycleForecast,
    onOpenIncome: () -> Unit,
    onOpenCloseout: () -> Unit,
    onOpenPending: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snapshot = state.currentCloseout
    val blockers = state.pendingItems.count {
        it.severity == PendingSeverity.BLOCKER
    }
    val cycleEnded = state.today.isAfter(forecast.cycle.end)
    val projected = forecast.projectedPayCents
    val status = when {
        !forecast.hasIncome -> "待配置收入"
        snapshot != null && state.currentCloseoutStale ->
            "结算依据已变化"

        snapshot?.status == CloseoutStatus.CLOSED ->
            snapshot.actualPayCents?.let {
                "已结算 · 实发 ${WorkLedgerMath.formatMoney(it)}"
            } ?: "已结算 · 未登记实发"

        snapshot?.status == CloseoutStatus.REOPENED -> "待重新结算"
        cycleEnded && blockers > 0 -> "$blockers 项待处理"
        cycleEnded -> "可结算"
        else -> "进行中"
    }
    val action = when {
        !forecast.hasIncome -> "去设置"
        snapshot != null && state.currentCloseoutStale -> "重新核对"
        cycleEnded && blockers > 0 && snapshot == null -> "去处理"
        cycleEnded && snapshot == null -> "去结算"
        else -> "查看"
    }
    val accent = when {
        snapshot != null && state.currentCloseoutStale -> IosOrange
        snapshot?.status == CloseoutStatus.CLOSED -> IosGreen
        cycleEnded && blockers > 0 -> IosOrange
        else -> IosBlue
    }
    val accentSoft = when {
        snapshot != null && state.currentCloseoutStale -> IosOrangeSoft
        snapshot?.status == CloseoutStatus.CLOSED -> IosGreenSoft
        cycleEnded && blockers > 0 -> IosOrangeSoft
        else -> IosBlueSoft
    }
    val progress = if (
        projected != null &&
        projected > 0 &&
        forecast.recordedPayCents < projected
    ) {
        (forecast.recordedPayCents.toFloat() / projected.toFloat())
            .coerceIn(0f, 1f)
    } else {
        1f
    }
    val allowance = state.income.fixedAllowanceCents +
        state.income.attendanceBonusCents +
        state.income.mealAllowanceCents +
        state.income.transportAllowanceCents +
        state.income.customAllowanceCents
    val headline = snapshot?.actualPayCents ?: projected
    val headlineLabel = if (snapshot?.actualPayCents != null) {
        "实发"
    } else {
        PayCycleCopy.expectedPayLabel(
            mode = state.settings.incomeMode,
            cycle = forecast.cycle,
        )
    }
    val summary = if (snapshot?.actualPayCents != null) {
        "应发 ${WorkLedgerMath.formatMoney(snapshot.expectedPayCents)} · " +
            snapshot.cycleStart.let { "${it.monthValue}月${cycleRangeEnd(snapshot.cycleEnd)}" }
    } else if (forecast.hasIncome) {
        "已记录 ${WorkLedgerMath.formatMoney(forecast.recordedPayCents)} · " +
            "剩余 ${forecast.remainingPlannedDays} 个计划日"
    } else {
        "配置时薪、月薪或周薪后显示预计应发"
    }
    val semanticsText = "$headlineLabel ${headline?.let(WorkLedgerMath::formatMoney) ?: "未配置"}，" +
        "$summary，工资结算$status"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cycle_summary_card")
            .semantics { contentDescription = semanticsText },
        shape = RoundedCornerShape(20.dp),
        color = com.workledger.app.ui.theme.ElevatedBackground,
    ) {
        Column {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = headlineLabel,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        color = IosSecondaryLabel,
                    )
                    Surface(
                        shape = CircleShape,
                        color = IosBlueSoft,
                    ) {
                        Text(
                            text = "预测",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = IosBlue,
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Box(modifier = Modifier.testTag("cycle_summary_amount")) {
                    Text(
                        text = headline?.let(WorkLedgerMath::formatMoney) ?: "未配置收入",
                        modifier = Modifier.testTag("insights_expected_pay"),
                        style = MaterialTheme.typography.displaySmall,
                        color = if (forecast.hasIncome) IosGreen else IosLabel,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (forecast.hasIncome) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(IosFill, CircleShape),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(6.dp)
                                .background(IosGreen, CircleShape),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CycleMetric(
                            modifier = Modifier.weight(1f),
                            label = "工时",
                            value = WorkLedgerMath.formatHoursWithUnit(
                                forecast.recordedMinutes,
                            ),
                        )
                        CycleMetric(
                            modifier = Modifier.weight(1f),
                            label = "出勤",
                            value = "${state.cycleInsight.summary.workingDays} 天",
                        )
                        CycleMetric(
                            modifier = Modifier.weight(1f),
                            label = "含津贴",
                            value = WorkLedgerMath.formatMoney(allowance),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "按当前排班与收入设置推算 · 不含个税社保",
                        style = MaterialTheme.typography.labelSmall,
                        color = IosTertiaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(IosSeparator.copy(alpha = 0.7f)),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("cycle_summary_closeout_row")
                    .clickable(
                        role = Role.Button,
                        onClickLabel = action,
                        onClick = {
                            when {
                                !forecast.hasIncome -> onOpenIncome()
                                cycleEnded && blockers > 0 && snapshot == null ->
                                    onOpenPending()
                                else -> onOpenCloseout()
                            }
                        },
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "工资结算",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = IosLabel,
                )
                Spacer(Modifier.padding(horizontal = 4.dp))
                Surface(
                    shape = CircleShape,
                    color = accentSoft,
                ) {
                    Text(
                        text = status,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "$action ›",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CycleMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IosSecondaryLabel,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = IosLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun cycleRangeEnd(end: java.time.LocalDate): String =
    "${end.dayOfMonth}日"
