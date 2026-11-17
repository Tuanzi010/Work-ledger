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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.workledger.app.domain.AppLockCodec
import com.workledger.app.domain.AppLockConfig
import com.workledger.app.domain.AppLockDelay
import com.workledger.app.domain.AppLockMethod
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
import com.workledger.app.ui.theme.IosTertiaryLabel
import com.workledger.app.ui.theme.SystemBackground
import kotlinx.coroutines.launch

@Composable
fun SecuritySettingsScreen(
    config: AppLockConfig,
    biometricAvailable: Boolean,
    onBack: () -> Unit,
    onSetPin: (String) -> Unit,
    onSetPattern: (String) -> Unit,
    onSelectMethod: (AppLockMethod) -> Unit,
    onEnableLock: () -> Unit,
    onDisableLock: () -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onAutoLockDelayChange: (AppLockDelay) -> Unit,
    onHideInRecentsChange: (Boolean) -> Unit,
    onRegenerateRecoveryCode: () -> Unit,
    onLockNow: () -> Unit,
) {
    var showPinDialog by rememberSaveable { mutableStateOf(false) }
    var showPatternDialog by rememberSaveable { mutableStateOf(false) }
    var changingCredential by rememberSaveable { mutableStateOf(false) }
    var showMethodPicker by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().testTag("security_screen")) {
        WorkLedgerTopBar(
            title = "应用锁",
            subtitle = "PIN、图案与生物识别仅限本机",
            testTag = "security_top_bar",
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
            IosSectionHeader(text = "应用锁")
            IosGroup {
                ToggleRow(
                    symbol = "锁",
                    title = "启动时锁定",
                    subtitle = when {
                        config.isActive ->
                            "已开启 · 返回时需解锁"

                        config.hasPin || config.hasPattern ->
                            "已保存解锁方式 · 开启后沿用"

                        else -> "开启后需要设置 PIN 或九点图案"
                    },
                    checked = config.isActive,
                    testTag = "app_lock_toggle",
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (config.hasPin || config.hasPattern) {
                                onEnableLock()
                            } else {
                                changingCredential = false
                                showMethodPicker = true
                            }
                        } else {
                            onDisableLock()
                        }
                    },
                )
            }

            if (config.isActive) {
                Spacer(Modifier.height(20.dp))
                IosSectionHeader(text = "解锁方式")
                IosGroup {
                    MethodRow(
                        symbol = "PIN",
                        title = "数字 PIN",
                        subtitle = when {
                            !config.hasPin -> "未设置 · 点击设置"
                            config.method == AppLockMethod.PIN ->
                                "当前使用 · 4–6 位数字"

                            else -> "已设置 · 点击切换"
                        },
                        selected = config.method == AppLockMethod.PIN,
                        testTag = "app_lock_pin_method",
                        onClick = {
                            when {
                                config.method == AppLockMethod.PIN && config.hasPin -> {
                                    changingCredential = true
                                    showPinDialog = true
                                }

                                config.hasPin -> onSelectMethod(AppLockMethod.PIN)
                                else -> {
                                    changingCredential = false
                                    showPinDialog = true
                                }
                            }
                        },
                    )
                    IosDivider(startPadding = 58.dp)
                    MethodRow(
                        symbol = "图",
                        title = "九点图案",
                        subtitle = when {
                            !config.hasPattern -> "未设置 · 点击设置"
                            config.method == AppLockMethod.PATTERN ->
                                "当前使用 · 至少连接 4 个点"

                            else -> "已设置 · 点击切换"
                        },
                        selected = config.method == AppLockMethod.PATTERN,
                        testTag = "app_lock_pattern_method",
                        onClick = {
                            when {
                                config.method == AppLockMethod.PATTERN &&
                                    config.hasPattern -> {
                                    changingCredential = true
                                    showPatternDialog = true
                                }

                                config.hasPattern ->
                                    onSelectMethod(AppLockMethod.PATTERN)

                                else -> {
                                    changingCredential = false
                                    showPatternDialog = true
                                }
                            }
                        },
                    )
                }

                Spacer(Modifier.height(20.dp))
                IosSectionHeader(text = "锁定与隐私")
                IosGroup {
                    Column(
                        modifier = Modifier.padding(
                            start = 14.dp,
                            top = 13.dp,
                            end = 14.dp,
                            bottom = 12.dp,
                        ),
                    ) {
                        Text(
                            text = "离开后重新锁定",
                            style = MaterialTheme.typography.bodyLarge,
                            color = IosLabel,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (config.autoLockDelay == AppLockDelay.IMMEDIATE) {
                                "切到后台后立即回到解锁页"
                            } else {
                                "短暂切回应用时保持解锁，超时后重新验证"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = IosSecondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(10.dp))
                        IosSegmentedControl(
                            options = AppLockDelay.entries,
                            selected = config.autoLockDelay,
                            label = AppLockDelay::label,
                            onSelect = onAutoLockDelayChange,
                            modifier = Modifier.testTag("app_lock_delay_control"),
                            optionTag = { delay ->
                                "app_lock_delay_${delay.name.lowercase()}"
                            },
                        )
                    }
                    IosDivider(startPadding = 14.dp)
                    ToggleRow(
                        symbol = "隐",
                        title = "隐藏最近任务预览",
                        subtitle = "系统多任务与截屏时不显示工时内容",
                        checked = config.hideInRecents,
                        testTag = "app_lock_hide_recents_toggle",
                        onCheckedChange = onHideInRecentsChange,
                    )
                }

                Spacer(Modifier.height(20.dp))
                IosSectionHeader(text = "生物识别")
                IosGroup {
                    ToggleRow(
                        symbol = "指",
                        title = "指纹或面容解锁",
                        subtitle = when {
                            !biometricAvailable ->
                                "设备不支持或未设置系统锁屏"

                            config.biometricEnabled ->
                                "已开启 · 启动时优先自动弹出"

                            else -> "开启后仍保留 PIN 或图案作为回退"
                        },
                        checked = config.biometricEnabled && biometricAvailable,
                        enabled = biometricAvailable,
                        testTag = "app_lock_biometric_toggle",
                        onCheckedChange = onBiometricChange,
                    )
                }

                Spacer(Modifier.height(20.dp))
                IosGroup {
                    ActionRow(
                        symbol = "码",
                        title = "生成新的恢复码",
                        subtitle = "旧恢复码立即失效，新码只显示一次",
                        testTag = "app_lock_recovery_regenerate",
                        onClick = onRegenerateRecoveryCode,
                    )
                    IosDivider(startPadding = 58.dp)
                    ActionRow(
                        symbol = "锁",
                        title = "立即锁定",
                        subtitle = "立即遮蔽内容并返回解锁页",
                        testTag = "app_lock_lock_now",
                        onClick = onLockNow,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            IosSectionHeader(text = "加密备份")
            IosGroup {
                InfoRow(
                    symbol = "密",
                    symbolBackground = IosGreenSoft,
                    symbolColor = IosGreen,
                    title = "密码加密 JSON",
                    subtitle = "AES-GCM 加密，可跨设备恢复",
                )
            }

            Spacer(Modifier.height(20.dp))
            IosSectionHeader(text = "说明")
            IosGroup {
                Text(
                    text = "恢复码只存加盐哈希且不写入备份；忘记 PIN 或图案时可一次性重置",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
            }
        }
    }

    if (showMethodPicker) {
        MethodPickerDialog(
            onDismiss = { showMethodPicker = false },
            onChoosePin = {
                showMethodPicker = false
                changingCredential = false
                showPinDialog = true
            },
            onChoosePattern = {
                showMethodPicker = false
                changingCredential = false
                showPatternDialog = true
            },
        )
    }

    if (showPinDialog) {
        PinSetupDialog(
            title = if (changingCredential || config.hasPin) {
                "修改应用锁 PIN"
            } else {
                "设置应用锁 PIN"
            },
            onDismiss = { showPinDialog = false },
            onConfirm = { pin ->
                showPinDialog = false
                onSetPin(pin)
            },
        )
    }

    if (showPatternDialog) {
        PatternSetupDialog(
            title = if (changingCredential || config.hasPattern) {
                "修改应用锁图案"
            } else {
                "设置应用锁图案"
            },
            onDismiss = { showPatternDialog = false },
            onConfirm = { pattern ->
                showPatternDialog = false
                onSetPattern(pattern)
            },
        )
    }
}

@Composable
fun AppLockScreen(
    method: AppLockMethod,
    errorMessage: String?,
    biometricEnabled: Boolean,
    onSubmitPin: (String) -> Unit,
    onSubmitPattern: (String) -> Unit,
    onUseBiometric: () -> Unit,
    modifier: Modifier = Modifier,
    recoveryAvailable: Boolean = false,
    onVerifyRecoveryCode: suspend (String) -> Boolean = { false },
    onResetPinWithRecovery: suspend (String, String) -> String? = { _, _ -> null },
    onRecovered: (String) -> Unit = {},
) {
    var pin by rememberSaveable { mutableStateOf("") }
    var patternPoints by remember { mutableStateOf(emptyList<Int>()) }
    var patternError by remember { mutableStateOf<String?>(null) }
    var showRecoveryEntry by rememberSaveable { mutableStateOf(false) }
    var verifiedRecoveryCode by remember { mutableStateOf<String?>(null) }
    var showRecoveryPin by rememberSaveable { mutableStateOf(false) }
    var recoveryError by remember { mutableStateOf<String?>(null) }
    var recoveryResetError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val canSubmitPin = AppLockCodec.isValidPin(pin)
    val displayError = patternError ?: errorMessage

    LaunchedEffect(method) {
        patternPoints = emptyList()
        patternError = null
        pin = ""
    }
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            patternPoints = emptyList()
            pin = ""
        }
    }
    LaunchedEffect(method) {
        if (method == AppLockMethod.PIN) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SystemBackground)
            .testTag("app_lock_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .background(IosBlueSoft, RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "锁",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IosBlue,
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "记一笔已锁定",
                style = MaterialTheme.typography.headlineMedium,
                color = IosLabel,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = if (method == AppLockMethod.PIN) {
                    "输入 4–6 位 PIN 继续"
                } else {
                    "绘制图案继续 · 至少连接 4 个点"
                },
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
            )
            Spacer(Modifier.height(24.dp))
            if (method == AppLockMethod.PIN) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { value ->
                        pin = value.filter(Char::isDigit)
                            .take(AppLockCodec.MAX_PIN_LENGTH)
                        patternError = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("lock_pin_input"),
                    singleLine = true,
                    placeholder = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (canSubmitPin) {
                                focusManager.clearFocus()
                                onSubmitPin(pin)
                            }
                        },
                    ),
                    isError = displayError != null,
                    supportingText = displayError?.let { message ->
                        {
                            Text(
                                message,
                                color = IosRed,
                                modifier = Modifier.testTag("lock_error"),
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(12.dp))
                IosPrimaryButton(
                    label = "解锁",
                    onClick = {
                        focusManager.clearFocus()
                        onSubmitPin(pin)
                    },
                    enabled = canSubmitPin,
                    modifier = Modifier.testTag("lock_unlock_button"),
                )
            } else {
                PatternLockPad(
                    points = patternPoints,
                    onPointsChange = { updated ->
                        patternPoints = updated
                        if (updated.isNotEmpty()) patternError = null
                    },
                    onFinish = { finished ->
                        patternPoints = finished
                        if (finished.size < AppLockCodec.MIN_PATTERN_POINTS) {
                            patternError = "至少连接 4 个点"
                        } else {
                            patternError = null
                            onSubmitPattern(AppLockCodec.encodePattern(finished))
                        }
                    },
                    testTag = "lock_pattern_pad",
                )
                if (displayError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = displayError,
                        style = MaterialTheme.typography.bodySmall,
                        color = IosRed,
                        modifier = Modifier.testTag("lock_error"),
                    )
                }
            }
            if (biometricEnabled) {
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = onUseBiometric,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("lock_biometric_button"),
                ) {
                    Text(
                        text = "使用指纹或面容解锁",
                        style = MaterialTheme.typography.labelLarge,
                        color = IosBlue,
                    )
                }
            }
            if (recoveryAvailable) {
                TextButton(
                    onClick = {
                        recoveryError = null
                        showRecoveryEntry = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("lock_recovery_button"),
                ) {
                    Text(
                        text = "使用恢复码",
                        style = MaterialTheme.typography.labelLarge,
                        color = IosSecondaryLabel,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "记一笔 · 本地优先",
                style = MaterialTheme.typography.labelSmall,
                color = IosTertiaryLabel,
            )
        }
    }

    if (showRecoveryEntry) {
        RecoveryCodeEntryDialog(
            errorMessage = recoveryError,
            onDismiss = {
                showRecoveryEntry = false
                recoveryError = null
            },
            onConfirm = { code ->
                scope.launch {
                    if (onVerifyRecoveryCode(code)) {
                        verifiedRecoveryCode =
                            AppLockCodec.normalizeRecoveryCode(code)
                        recoveryError = null
                        showRecoveryEntry = false
                        showRecoveryPin = true
                    } else {
                        recoveryError = "恢复码不正确，请检查后重试"
                    }
                }
            },
        )
    }

    if (showRecoveryPin) {
        PinSetupDialog(
            title = "用恢复码设置新 PIN",
            externalError = recoveryResetError,
            onDismiss = {
                showRecoveryPin = false
                verifiedRecoveryCode = null
                recoveryResetError = null
            },
            onConfirm = { newPin ->
                val recovery = verifiedRecoveryCode ?: return@PinSetupDialog
                scope.launch {
                    val newRecovery = onResetPinWithRecovery(recovery, newPin)
                    if (newRecovery != null) {
                        showRecoveryPin = false
                        verifiedRecoveryCode = null
                        recoveryResetError = null
                        onRecovered(newRecovery)
                    } else {
                        recoveryResetError = "恢复码已失效，请重新验证"
                    }
                }
            },
        )
    }
}

@Composable
fun PinSetupDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    externalError: String? = null,
) {
    var pin by rememberSaveable { mutableStateOf("") }
    var confirmation by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    fun submit() {
        error = when {
            !AppLockCodec.isValidPin(pin) -> "PIN 必须是 4–6 位数字"
            pin != confirmation -> "两次输入的 PIN 不一致"
            else -> null
        }
        if (error == null) {
            focusManager.clearFocus()
            onConfirm(pin)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = ElevatedBackground,
            contentColor = IosLabel,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                )
                Text(
                    text = "PIN 只保存加盐哈希；忘记时可用一次性恢复码重置",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter(Char::isDigit).take(AppLockCodec.MAX_PIN_LENGTH)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_dialog_input"),
                    label = { Text("新 PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    isError = error != null,
                )
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = {
                        confirmation = it.filter(Char::isDigit)
                            .take(AppLockCodec.MAX_PIN_LENGTH)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_dialog_confirm"),
                    label = { Text("再输一次") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    isError = error != null || externalError != null,
                    supportingText = (error ?: externalError)?.let { message ->
                        { Text(message, color = IosRed) }
                    },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("取消", color = IosSecondaryLabel)
                    }
                    TextButton(
                        onClick = ::submit,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pin_dialog_save"),
                    ) {
                        Text("保存", color = IosBlue)
                    }
                }
            }
        }
    }
}

@Composable
fun RecoveryCodeDialog(
    code: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        androidx.compose.material3.Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("recovery_code_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = ElevatedBackground,
            contentColor = IosLabel,
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "保存应用恢复码",
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "忘记 PIN 或图案时可使用此码重置并解锁。它只显示这一次，不会写入备份",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                    textAlign = TextAlign.Center,
                )
                SelectionContainer {
                    Text(
                        text = AppLockCodec.formatRecoveryCode(code),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(IosBlueSoft, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 18.dp)
                            .testTag("recovery_code_value"),
                        style = MaterialTheme.typography.titleLarge,
                        color = IosBlue,
                        textAlign = TextAlign.Center,
                    )
                }
                Text(
                    text = "生成新恢复码后，旧码立即失效",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosOrange,
                    textAlign = TextAlign.Center,
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("recovery_code_saved"),
                ) {
                    Text("我已妥善保存", color = IosBlue)
                }
            }
        }
    }
}

@Composable
private fun RecoveryCodeEntryDialog(
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var code by rememberSaveable { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = ElevatedBackground,
            contentColor = IosLabel,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "使用恢复码",
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                )
                Text(
                    text = "输入之前保存的 12 位恢复码，验证后可设置新的 PIN",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { value ->
                        code = value.uppercase()
                            .filter { it.isLetterOrDigit() || it == '-' }
                            .take(14)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recovery_code_input"),
                    label = { Text("恢复码") },
                    placeholder = { Text("ABCD-EFGH-JKLM") },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { message ->
                        { Text(message, color = IosRed) }
                    },
                    shape = RoundedCornerShape(12.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("取消", color = IosSecondaryLabel)
                    }
                    TextButton(
                        onClick = {
                            if (AppLockCodec.isValidRecoveryCode(code)) {
                                onConfirm(code)
                            }
                        },
                        enabled = AppLockCodec.isValidRecoveryCode(code),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("recovery_code_confirm"),
                    ) {
                        Text("继续", color = IosBlue)
                    }
                }
            }
        }
    }
}

@Composable
fun PatternSetupDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var firstPattern by remember { mutableStateOf<List<Int>?>(null) }
    var points by remember { mutableStateOf(emptyList<Int>()) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = ElevatedBackground,
            contentColor = IosLabel,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                )
                Text(
                    text = if (firstPattern == null) {
                        "请连续连接至少 4 个点，松开后进入确认"
                    } else {
                        "再绘制一次相同的图案确认"
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
                PatternLockPad(
                    points = points,
                    onPointsChange = { updated ->
                        points = updated
                        if (updated.isNotEmpty()) error = null
                    },
                    onFinish = { finished ->
                        points = finished
                        when {
                            finished.size < AppLockCodec.MIN_PATTERN_POINTS -> {
                                error = "至少连接 4 个点"
                            }

                            firstPattern == null -> {
                                firstPattern = finished
                                points = emptyList()
                                error = null
                            }

                            finished == firstPattern -> {
                                error = null
                                onConfirm(AppLockCodec.encodePattern(finished))
                            }

                            else -> {
                                firstPattern = null
                                points = emptyList()
                                error = "两次绘制的图案不一致，请重新绘制"
                            }
                        }
                    },
                    testTag = "pattern_setup_pad",
                )
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosRed,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pattern_dialog_cancel"),
                    ) {
                        Text("取消", color = IosSecondaryLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun MethodPickerDialog(
    onDismiss: () -> Unit,
    onChoosePin: () -> Unit,
    onChoosePattern: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = ElevatedBackground,
            contentColor = IosLabel,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "选择解锁方式",
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                )
                Text(
                    text = "可在应用锁中随时切换，两种凭据互不覆盖",
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
                IosPrimaryButton(
                    label = "数字 PIN",
                    onClick = onChoosePin,
                    modifier = Modifier.testTag("choose_pin_method"),
                )
                TextButton(
                    onClick = onChoosePattern,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("choose_pattern_method"),
                ) {
                    Text("九点图案", color = IosBlue)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("取消", color = IosSecondaryLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun MethodRow(
    symbol: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(role = Role.Button, onClickLabel = title, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SecuritySymbol(symbol = symbol)
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = IosLabel,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) IosBlue else IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = if (selected) "✓" else "›",
            style = MaterialTheme.typography.titleMedium,
            color = if (selected) IosBlue else IosTertiaryLabel,
        )
    }
}

@Composable
fun BackupPasswordDialog(
    title: String,
    message: String,
    confirmLabel: String,
    requireConfirmation: Boolean,
    miuixEnabled: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    var confirmation by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    fun submit() {
        error = when {
            password.length < 6 -> "密码至少 6 个字符"
            requireConfirmation && password != confirmation -> "两次输入的密码不一致"
            else -> null
        }
        if (error == null) {
            focusManager.clearFocus()
            onConfirm(password)
        }
    }

    MiuixExperimentRoot(enabled = miuixEnabled) {
        Dialog(onDismissRequest = onDismiss) {
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = ElevatedBackground,
                contentColor = IosLabel,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IosLabel,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = IosSecondaryLabel,
                )
                LedgerTextField(
                    value = password,
                    onValueChange = { password = it.take(128) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_password_input"),
                    label = "备份密码",
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = error != null,
                )
                if (requireConfirmation) {
                    LedgerTextField(
                        value = confirmation,
                        onValueChange = { confirmation = it.take(128) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_password_confirm"),
                        label = "再输一次",
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                        ),
                        isError = error != null,
                        supportingText = error,
                    )
                } else if (error != null) {
                    Text(error!!, color = IosRed, style = MaterialTheme.typography.bodySmall)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("取消", color = IosSecondaryLabel)
                    }
                    TextButton(
                        onClick = ::submit,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("backup_password_save"),
                    ) {
                        Text(confirmLabel, color = IosBlue)
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    symbol: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .semantics {
                toggleableState = if (checked) {
                    ToggleableState.On
                } else {
                    ToggleableState.Off
                }
                stateDescription = toggleStateDescription(checked)
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SecuritySymbol(symbol = symbol, enabled = enabled)
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) IosLabel else IosTertiaryLabel,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = IosSecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        LedgerSwitch(
            checked = checked,
            onCheckedChange = if (enabled) onCheckedChange else null,
            modifier = Modifier.testTag(testTag),
            enabled = enabled,
        )
    }
}

@Composable
private fun ActionRow(
    symbol: String,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(role = Role.Button, onClickLabel = title, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SecuritySymbol(symbol = symbol)
        Spacer(Modifier.width(11.dp))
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
        Text(
            text = "›",
            style = MaterialTheme.typography.titleLarge,
            color = IosTertiaryLabel,
        )
    }
}

@Composable
private fun InfoRow(
    symbol: String,
    symbolBackground: Color,
    symbolColor: Color,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SecuritySymbol(
            symbol = symbol,
            background = symbolBackground,
            color = symbolColor,
        )
        Spacer(Modifier.width(11.dp))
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
    }
}

@Composable
private fun SecuritySymbol(
    symbol: String,
    background: Color = IosBlueSoft,
    color: Color = IosBlue,
    enabled: Boolean = true,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .background(
                if (enabled) background else IosBlueSoft.copy(alpha = 0.5f),
                RoundedCornerShape(10.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) color else IosTertiaryLabel,
            textAlign = TextAlign.Center,
        )
    }
}
