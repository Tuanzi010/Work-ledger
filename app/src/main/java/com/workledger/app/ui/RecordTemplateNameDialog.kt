package com.workledger.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosOrange
import com.workledger.app.ui.theme.IosSecondaryLabel

@Composable
fun RecordTemplateNameDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val clean = name.trim()
        error = when {
            clean.isEmpty() -> "请填写模板名称"
            clean.length > 20 -> "模板名称最多 20 个字"
            else -> null
        }
        if (error == null) onConfirm(clean)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "保存记录模板",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(20)
                        error = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("record_template_name"),
                    label = { Text("模板名称") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                )
                error?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = it,
                        style = androidx.compose.material3.MaterialTheme
                            .typography.bodySmall,
                        color = IosOrange,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = ::submit,
                modifier = Modifier.testTag("record_template_name_confirm"),
            ) {
                Text("保存", color = IosBlue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = IosSecondaryLabel)
            }
        },
    )
}
