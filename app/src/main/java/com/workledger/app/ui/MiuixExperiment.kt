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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox as MaterialCheckbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.Slider as MaterialSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch as MaterialSwitch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.workledger.app.ui.theme.ElevatedBackground
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosFill
import com.workledger.app.ui.theme.IosGreen
import com.workledger.app.ui.theme.IosGreenSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosRed
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.LocalLedgerDarkTheme
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerTokens
import top.yukonga.miuix.kmp.basic.Checkbox as MiuixCheckbox
import top.yukonga.miuix.kmp.basic.Slider as MiuixSlider
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

val LocalMiuixExperimentEnabled = staticCompositionLocalOf { false }

/**
 * A single theme boundary for an opt-in settings/form subtree. Controls call
 * the Ledger* adapters below; they never need to know which library renders.
 */
@Composable
fun MiuixExperimentRoot(
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalMiuixExperimentEnabled provides enabled) {
        if (enabled) {
            val dark = LocalLedgerDarkTheme.current
            val colors = if (dark) {
                darkColorScheme(
                    primary = IosBlue,
                    primaryContainer = IosBlueSoft,
                    secondary = IosGreen,
                    secondaryContainer = IosGreenSoft,
                    background = SystemBackground,
                    onBackground = IosLabel,
                    surface = ElevatedBackground,
                    onSurface = IosLabel,
                    surfaceVariant = IosFill,
                    onSurfaceSecondary = IosSecondaryLabel,
                    onSurfaceVariantSummary = IosSecondaryLabel,
                    onSurfaceVariantActions = IosBlue,
                    outline = IosSeparator,
                    dividerLine = IosSeparator,
                )
            } else {
                lightColorScheme(
                    primary = IosBlue,
                    primaryContainer = IosBlueSoft,
                    secondary = IosGreen,
                    secondaryContainer = IosGreenSoft,
                    background = SystemBackground,
                    onBackground = IosLabel,
                    surface = ElevatedBackground,
                    onSurface = IosLabel,
                    surfaceVariant = IosFill,
                    onSurfaceSecondary = IosSecondaryLabel,
                    onSurfaceVariantSummary = IosSecondaryLabel,
                    onSurfaceVariantActions = IosBlue,
                    outline = IosSeparator,
                    dividerLine = IosSeparator,
                )
            }
            MiuixTheme(colors = colors) { content() }
        } else {
            content()
        }
    }
}

@Composable
fun LedgerSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (LocalMiuixExperimentEnabled.current) {
        MiuixSwitch(
            modifier = modifier.heightIn(min = WorkLedgerTokens.TouchTarget),
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    } else {
        MaterialSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier.heightIn(min = WorkLedgerTokens.TouchTarget),
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = IosBlue,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = IosTertiaryLabel.copy(alpha = 0.42f),
            ),
        )
    }
}

@Composable
fun LedgerSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (LocalMiuixExperimentEnabled.current) {
        MiuixSlider(
            modifier = modifier.fillMaxWidth(),
            progress = value,
            minValue = valueRange.start,
            maxValue = valueRange.endInclusive,
            height = 38.dp,
            effect = true,
            enabled = enabled,
            onProgressChange = onValueChange,
        )
    } else {
        MaterialSlider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = WorkLedgerTokens.TouchTarget),
            enabled = enabled,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = IosBlue,
                activeTrackColor = IosBlue,
                inactiveTrackColor = IosFill,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
    }
}

@Composable
fun LedgerCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (LocalMiuixExperimentEnabled.current) {
        MiuixCheckbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier.heightIn(min = WorkLedgerTokens.TouchTarget),
            enabled = enabled,
        )
    } else {
        MaterialCheckbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier.heightIn(min = WorkLedgerTokens.TouchTarget),
            enabled = enabled,
            colors = CheckboxDefaults.colors(
                checkedColor = IosBlue,
                checkmarkColor = Color.White,
                uncheckedColor = IosTertiaryLabel.copy(alpha = 0.55f),
            ),
        )
    }
}

@Composable
fun LedgerTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    placeholder: String = "",
    prefixText: String? = null,
    suffixText: String? = null,
    supportingText: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    if (LocalMiuixExperimentEnabled.current) {
        val leadingIcon: (@Composable () -> Unit)? = prefixText?.let { text ->
            {
                Text(
                    text = text,
                    modifier = Modifier.padding(start = 14.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosSecondaryLabel,
                )
            }
        }
        val trailingIcon: (@Composable () -> Unit)? = suffixText?.let { text ->
            {
                Text(
                    text = text,
                    modifier = Modifier.padding(end = 14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }
        // Keep the caller's width constraint (for example 96.dp in a form
        // row). Forcing fillMaxWidth here collapses the weighted label beside
        // the field into a one-character-wide column.
        Column {
            if (label.isNotEmpty()) {
                Text(
                    text = label,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) IosRed else IosSecondaryLabel,
                )
            }
            MiuixTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier.heightIn(min = WorkLedgerTokens.TouchTarget),
                backgroundColor = IosFill,
                cornerRadius = 16.dp,
                // Miuix offsets the entered value when its internal floating
                // label is active. Use it only as a centered empty-state hint;
                // real labels stay outside so values remain vertically centered.
                label = placeholder.takeIf {
                    label.isEmpty() && value.isEmpty()
                }.orEmpty(),
                labelColor = if (isError) IosRed else IosSecondaryLabel,
                enabled = enabled,
                readOnly = readOnly,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = IosLabel,
                ),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                visualTransformation = visualTransformation,
            )
            supportingText?.takeIf(String::isNotEmpty)?.let { text ->
                Text(
                    text = text,
                    modifier = Modifier.padding(start = 16.dp, top = 5.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) IosRed else IosSecondaryLabel,
                )
            }
        }
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier.heightIn(min = WorkLedgerTokens.TouchTarget),
            enabled = enabled,
            readOnly = readOnly,
            label = label.takeIf(String::isNotEmpty)?.let { text ->
                { Text(text) }
            },
            placeholder = placeholder.takeIf(String::isNotEmpty)?.let { text ->
                { Text(text) }
            },
            prefix = prefixText?.let { text ->
                { Text(text, color = IosSecondaryLabel) }
            },
            suffix = suffixText?.let { text ->
                { Text(text, color = IosSecondaryLabel) }
            },
            supportingText = supportingText?.takeIf(String::isNotEmpty)?.let { text ->
                {
                    Text(
                        text = text,
                        color = if (isError) IosRed else IosSecondaryLabel,
                    )
                }
            },
            isError = isError,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            shape = RoundedCornerShape(12.dp),
        )
    }
}

@Composable
fun LedgerSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索",
    contentDescription: String? = null,
) {
    LedgerTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.semantics {
            if (contentDescription != null) {
                this.contentDescription = contentDescription
            }
        },
        placeholder = placeholder,
        singleLine = true,
    )
}

@Composable
fun <T> LedgerDropdownField(
    selected: T?,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val miuix = LocalMiuixExperimentEnabled.current
    // The caller may constrain this field inside a row. The dropdown itself
    // still fills that constraint through its own modifier below.
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
        }
        Box {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = WorkLedgerTokens.TouchTarget)
                    .clip(RoundedCornerShape(if (miuix) 16.dp else 12.dp))
                    .background(IosFill)
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClick = { expanded = true },
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selected?.let(optionLabel).orEmpty(),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosLabel,
                )
                Text(
                    text = if (miuix) "⌄" else "▾",
                    style = MaterialTheme.typography.titleMedium,
                    color = IosSecondaryLabel,
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(optionLabel(option)) },
                        onClick = {
                            expanded = false
                            onSelected(option)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun LedgerConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "取消",
    destructive: Boolean = false,
) {
    IosAlertDialog(
        title = title,
        message = message,
        confirmLabel = confirmLabel,
        dismissLabel = dismissLabel,
        destructive = destructive,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}
