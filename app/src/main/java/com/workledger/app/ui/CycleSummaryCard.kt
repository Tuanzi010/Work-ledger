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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.workledger.app.domain.CloseoutStatus
import com.workledger.app.domain.CycleForecast
import com.workledger.app.domain.IncomeAdjustmentType
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.PendingSeverity
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.AllowanceAccentBar
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosIndigo
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.OvertimeAccentBar
import com.workledger.app.ui.theme.WorkLedgerTokens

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
        shape = RoundedCornerShape(WorkLedgerTokens.CardRadius),
        color = com.workledger.app.ui.theme.ElevatedBackground,
    ) {
        Column {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = headlineLabel,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        color = IosSecondaryLabel,
                    )
                    Surface(
                        shape = CircleShape,
                        color = IosFill,
                    ) {
                        Text(
                            text = formatIncomeModeChip(state.settings),
                            modifier = Modifier
                                .testTag("cycle_summary_mode_chip")
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                            ),
                            color = IosSecondaryLabel,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Box(modifier = Modifier.testTag("cycle_summary_amount")) {
                    // 金额主数值保持高对比中性色，小数位适度降权（对齐 board.html 统计卡）。
                    val amountText = headline?.let(WorkLedgerMath::formatMoney) ?: "未配置收入"
                    val styledAmount = buildAnnotatedString {
                        val dotIndex = amountText.lastIndexOf('.')
                        if (headline != null && dotIndex > 0) {
                            append(amountText.substring(0, dotIndex))
                            withStyle(
                                SpanStyle(
                                    color = IosLabel.copy(alpha = 0.42f),
                                    fontSize = 22.sp,
                                ),
                            ) {
                                append(amountText.substring(dotIndex))
                            }
                        } else {
                            append(amountText)
                        }
                    }
                    Text(
                        text = styledAmount,
                        modifier = Modifier.testTag("insights_expected_pay"),
                        style = MaterialTheme.typography.displaySmall,
                        color = IosLabel,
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
                    val income = state.cycleInsight.income
                    val composition = incomeComposition(income)
                    val regularPay = (income.regularPayCents + income.leavePayCents)
                        .coerceAtLeast(0L)
                    val overtimePay = (
                        income.workdayOvertimePayCents +
                            income.offdayOvertimePayCents +
                            income.holidayOvertimePayCents
                        ).coerceAtLeast(0L)
                    val allowanceAndBonus = (
                        allowance +
                            income.oneTimeBonusCents +
                            income.oneTimeAllowanceCents +
                            income.backPayCents
                        ).coerceAtLeast(0L)
                    val allowanceItemCount = listOf(
                        income.fixedAllowanceCents,
                        income.attendanceBonusCents,
                        income.mealAllowanceCents,
                        income.transportAllowanceCents,
                    ).count { it > 0L } +
                        income.customIncomeAmounts.count {
                            it.type != IncomeAdjustmentType.DEDUCTION && it.amountCents > 0L
                        } +
                        listOf(
                            income.oneTimeBonusCents,
                            income.oneTimeAllowanceCents,
                            income.backPayCents,
                        ).count { it > 0L }
                    val overtimeHours = state.cycleInsight.summary.overtimeMinutes
                    Spacer(Modifier.height(14.dp))
                    if (composition.segments.isNotEmpty() && composition.grossCents > 0L) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .testTag("cycle_composition_bar"),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            composition.segments.forEach { seg ->
                                val weight = (seg.amountCents.toFloat() / composition.grossCents.toFloat())
                                    .coerceAtLeast(0.03f)
                                val segColor = when (seg.kind) {
                                    IncomeCompositionKind.REGULAR -> IosBlue
                                    IncomeCompositionKind.OVERTIME -> OvertimeAccentBar
                                    IncomeCompositionKind.ALLOWANCE -> AllowanceAccentBar
                                    IncomeCompositionKind.ONE_TIME -> IosIndigo
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(weight)
                                        .height(10.dp)
                                        .clip(CircleShape)
                                        .background(segColor),
                                )
                            }
                            if (composition.deductionCents > 0L) {
                                Box(
                                    modifier = Modifier
                                        .width(6.dp)
                                        .height(10.dp)
                                        .clip(CircleShape)
                                        .background(IosRed),
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .background(IosFill, CircleShape),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .height(8.dp)
                                    .background(IosBlue, CircleShape),
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    // 2×2 收入构成图例（对齐 board.html 统计页）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CycleMetric(
                            modifier = Modifier.weight(1f),
                            label = "基本工资",
                            value = WorkLedgerMath.formatMoney(regularPay),
                            dotColor = IosBlue,
                        )
                        CycleMetric(
                            modifier = Modifier.weight(1f),
                            label = if (overtimeHours > 0) {
                                "加班 · ${WorkLedgerMath.formatHoursWithUnit(overtimeHours)}"
                            } else {
                                "加班"
                            },
                            value = WorkLedgerMath.formatMoney(overtimePay),
                            dotColor = OvertimeAccentBar,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CycleMetric(
                            modifier = Modifier.weight(1f),
                            label = if (allowanceItemCount > 0) {
                                "津贴补贴 · $allowanceItemCount 项"
                            } else {
                                "津贴补贴"
                            },
                            value = WorkLedgerMath.formatMoney(allowanceAndBonus),
                            dotColor = AllowanceAccentBar,
                        )
                        CycleMetric(
                            modifier = Modifier.weight(1f),
                            label = "扣款",
                            value = if (composition.deductionCents > 0L) {
                                "−${WorkLedgerMath.formatMoney(composition.deductionCents)}"
                            } else {
                                "¥0.00"
                            },
                            dotColor = IosRed,
                            valueColor = if (composition.deductionCents > 0L) IosRed else IosLabel,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "工时 ${WorkLedgerMath.formatHoursWithUnit(forecast.recordedMinutes)} · " +
                            "出勤 ${state.cycleInsight.summary.workingDays} 天 · 不含个税社保",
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
    dotColor: Color? = null,
    valueColor: Color = IosLabel,
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(dotColor, RoundedCornerShape(3.dp)),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            modifier = Modifier.padding(start = if (dotColor != null) 14.dp else 0.dp),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun cycleRangeEnd(end: java.time.LocalDate): String =
    "${end.dayOfMonth}日"

private fun formatIncomeModeChip(settings: UserSettings): String {
    if (!settings.hasIncomeConfigured) return "未设置薪资"
    return when (settings.incomeMode) {
        IncomeMode.MONTHLY ->
            "月薪 ${trimZeroDecimals(WorkLedgerMath.formatMoney(settings.monthlySalaryCents.toLong()))}"
        IncomeMode.HOURLY ->
            "时薪 ¥${WorkLedgerMath.formatHourlyRate(settings.hourlyRateCents)}"
        IncomeMode.DAILY ->
            "日薪 ${trimZeroDecimals(WorkLedgerMath.formatMoney(settings.dailySalaryCents.toLong()))}"
        IncomeMode.WEEKLY ->
            "周薪 ${trimZeroDecimals(WorkLedgerMath.formatMoney(settings.weeklySalaryCents.toLong()))}"
    }
}

private fun trimZeroDecimals(formattedMoney: String): String =
    formattedMoney.removeSuffix(".00")
