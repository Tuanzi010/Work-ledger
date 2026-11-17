package com.workledger.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import com.workledger.app.BuildConfig
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 关于页共享的构建身份，便于确认安装包确实来自当前源码。 */
object BuildIdentity {
    val versionLabel: String = "v${BuildConfig.VERSION_NAME}"

    val compact: String = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"

    val detail: String = listOf(
        BuildConfig.BUILD_TYPE,
        BuildConfig.BUILD_COMMIT_SHORT,
        formatTimestamp(BuildConfig.BUILD_TIMESTAMP_UTC),
    ).joinToString(" · ")

    val copyText: String = "记一笔 $compact · ${BuildConfig.BUILD_TYPE}" +
        " · ${BuildConfig.BUILD_COMMIT_SHORT}" +
        " · ${BuildConfig.BUILD_TIMESTAMP_UTC}"

    fun copy(context: Context) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(
            ClipData.newPlainText("记一笔构建信息", copyText),
        )
        Toast.makeText(context, "构建信息已复制", Toast.LENGTH_SHORT).show()
    }

    private fun formatTimestamp(value: String): String = runCatching {
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm z", Locale.getDefault())
            .withZone(ZoneId.systemDefault())
            .format(Instant.parse(value))
    }.getOrDefault(value)
}
