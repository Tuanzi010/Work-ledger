package com.workledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.SuggestionSource
import com.workledger.app.domain.TodaySuggestion
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosOrangeSoft
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator

@Composable
fun DaySuggestionBanner(
    suggestion: TodaySuggestion,
    onApply: () -> Unit,
    onIgnore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var conflictExpanded by rememberSaveable(suggestion.date.toString()) {
        mutableStateOf(false)
    }
    val sourceLabel = when (suggestion.source) {
        SuggestionSource.ROTATION -> "轮班"
        SuggestionSource.RECORD_TEMPLATE -> "模板"
        SuggestionSource.HISTORY -> "习惯"
        SuggestionSource.STANDARD -> "标准工时"
    }
    val timeLabel = when {
        suggestion.status == DayStatus.REST -> "休息"
        suggestion.status == DayStatus.LEAVE ->
            suggestion.leaveType?.label?.let { "请假 · $it" } ?: "请假"
        suggestion.startMinuteOfDay != null && suggestion.endMinuteOfDay != null ->
            "${WorkLedgerMath.formatMinuteOfDay(suggestion.startMinuteOfDay)}–" +
                WorkLedgerMath.formatMinuteOfDay(suggestion.endMinuteOfDay)
        else -> WorkLedgerMath.formatHoursWithUnit(suggestion.totalMinutes)
    }
    val detail = buildString {
        append(suggestion.status.label)
        append(" · ")
        append(timeLabel)
        if (suggestion.totalMinutes > 0) {
            append(" · ")
            append(WorkLedgerMath.formatHoursWithUnit(suggestion.totalMinutes))
        }
        if (suggestion.breakMinutes > 0) {
            append(" · 休息 ")
            append(suggestion.breakMinutes)
            append(" 分钟")
        }
    }
    val semanticsLabel = "今日建议，$detail，${suggestion.explanation}，" +
        if (suggestion.conflict == null) "双击填入" else "有冲突"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("day_suggestion_banner")
            .semantics { contentDescription = semanticsLabel },
        shape = RoundedCornerShape(16.dp),
        color = IosBlueSoft,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "今日建议",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = IosLabel,
                )
                Surface(
                    shape = CircleShape,
                    color = IosBlue.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = sourceLabel,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = IosBlue,
                    )
                }
                if (suggestion.conflict != null) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        modifier = Modifier.clickable(
                            role = Role.Button,
                            onClick = { conflictExpanded = !conflictExpanded },
                        ),
                        shape = CircleShape,
                        color = IosOrangeSoft,
                    ) {
                        Text(
                            text = "有冲突",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = IosOrange,
                        )
                    }
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.titleMedium,
                color = IosLabel,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = suggestion.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (conflictExpanded && suggestion.conflict != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = suggestion.conflict,
                    style = MaterialTheme.typography.bodySmall,
                    color = IosOrange,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onIgnore,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("day_suggestion_ignore"),
                ) {
                    Text("忽略", color = IosSecondaryLabel)
                }
                TextButton(
                    onClick = onApply,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("day_suggestion_apply"),
                ) {
                    Text("填入建议", color = IosBlue)
                }
            }
            Text(
                text = "建议只是草稿，保存后才会写入",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = IosSecondaryLabel,
            )
        }
    }
}
