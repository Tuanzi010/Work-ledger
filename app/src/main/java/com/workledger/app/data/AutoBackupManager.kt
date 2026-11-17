package com.workledger.app.data

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.workledger.app.BuildConfig
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class AutoBackupResult(
    val success: Boolean,
    val message: String,
    val fileName: String? = null,
)

object AutoBackupFiles {
    const val PREFIX = "记一笔-自动备份-"
    const val EXTENSION = ".json"

    fun fileName(now: LocalDateTime): String =
        PREFIX + now.format(
            DateTimeFormatter.ofPattern(
                listOf("yyyy", "MM", "dd", "-", "HH", "mm", "ss")
                    .joinToString(""),
                Locale.ROOT,
            ),
        ) + EXTENSION

    fun isAutoBackup(name: String?): Boolean =
        name?.startsWith(PREFIX) == true && name.endsWith(EXTENSION)

    /** Returns files that should be deleted after a new backup was written. */
    fun filesToDelete(
        namesOldestFirst: List<AutoBackupFile>,
        retentionCount: Int,
    ): List<AutoBackupFile> {
        val keep = retentionCount.coerceIn(2, 30)
        return namesOldestFirst.dropLast(keep)
    }
}

data class AutoBackupFile(
    val uri: Uri,
    val name: String,
    val modifiedAt: Long,
)

enum class AutoBackupFailureKind {
    DIRECTORY_UNAVAILABLE,
    PERMISSION_DENIED,
    STORAGE_FULL,
    PROVIDER_UNAVAILABLE,
    UNKNOWN,
}

data class AutoBackupFailure(
    val kind: AutoBackupFailureKind,
    val userMessage: String,
)

object AutoBackupFailureClassifier {
    fun classify(error: Throwable): AutoBackupFailure {
        val chain = generateSequence(error) { it.cause }.toList()
        val markers = chain.joinToString(" ") { throwable ->
            "${throwable::class.java.simpleName} ${throwable.message.orEmpty()}"
        }.lowercase(Locale.ROOT)

        return when {
            chain.any { it is SecurityException } ||
                markers.contains("permission denied") ||
                markers.contains("eacces") ||
                markers.contains("eperm") -> AutoBackupFailure(
                kind = AutoBackupFailureKind.PERMISSION_DENIED,
                userMessage = "没有备份目录权限，请重新授权",
            )

            markers.contains("no space left") ||
                markers.contains("enospc") ||
                markers.contains("disk full") ||
                markers.contains("空间不足") -> AutoBackupFailure(
                kind = AutoBackupFailureKind.STORAGE_FULL,
                userMessage = "设备存储空间不足，无法写入备份",
            )

            chain.any { it is FileNotFoundException } ||
                markers.contains("no such document") ||
                markers.contains("document not found") ||
                markers.contains("directory not found") ||
                markers.contains("目录不存在") ||
                markers.contains("invalid uri") ||
                markers.contains("tree document") -> AutoBackupFailure(
                kind = AutoBackupFailureKind.DIRECTORY_UNAVAILABLE,
                userMessage = "备份目录已失效，请重新选择",
            )

            chain.any { it is UnsupportedOperationException } ||
                markers.contains("provider unavailable") ||
                markers.contains("documentsprovider") ||
                markers.contains("remote exception") ||
                markers.contains("service unavailable") -> AutoBackupFailure(
                kind = AutoBackupFailureKind.PROVIDER_UNAVAILABLE,
                userMessage = "文件服务暂时不可用，请稍后重试",
            )

            else -> AutoBackupFailure(
                kind = AutoBackupFailureKind.UNKNOWN,
                userMessage = "无法写入备份目录，请检查后重试",
            )
        }
    }
}

object AutoBackupPolicy {
    /**
     * Only a transition from disabled to enabled, or a directory change while
     * enabled, should create the first backup immediately. Routine interval or
     * retention edits must wait for the normal schedule.
     */
    fun shouldRunImmediately(
        previous: UserSettings?,
        updated: UserSettings,
    ): Boolean {
        if (previous == null) return false
        if (!updated.autoBackupEnabled) return false
        if (updated.autoBackupDirectoryUri.isBlank()) return false
        return !previous.autoBackupEnabled ||
            previous.autoBackupDirectoryUri != updated.autoBackupDirectoryUri
    }
}

/**
 * 本地自动备份使用 SAF 目录授权，不申请网络权限，也不依赖云服务。
 * 任何写入成功后才执行轮换；失败时保留旧备份不动。
 */
class AutoBackupManager(
    context: Context,
    private val settingsRepository: SettingsRepository,
    private val backupRepository: BackupRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val appContext = context.applicationContext
    private val resolver: ContentResolver = appContext.contentResolver

    suspend fun runNow(): AutoBackupResult = withContext(Dispatchers.IO) {
        val settings = settingsRepository.settings.first()
        val treeUri = settings.autoBackupDirectoryUri
            .takeIf(String::isNotBlank)
            ?.let { runCatching { Uri.parse(it) }.getOrNull() }
        if (treeUri == null) {
            return@withContext fail("请先选择自动备份目录")
        }

        val backup = runCatching { buildBackup() }.getOrElse { error ->
            return@withContext fail(
                error.message?.takeIf(String::isNotBlank)
                    ?: "无法读取本机数据",
            )
        }
        val fileName = AutoBackupFiles.fileName(LocalDateTime.now(clock))
        val content = runCatching { BackupCodec.encode(backup) }.getOrElse { error ->
            return@withContext fail(
                error.message?.takeIf(String::isNotBlank)
                    ?: "备份内容生成失败",
            )
        }

        // Snapshot the old files before writing. Rotation only starts after a
        // successful write, so a failed backup cannot erase the last good copy.
        val oldFiles = runCatching { listAutoBackups(treeUri) }
            .getOrDefault(emptyList())
        val target = runCatching {
            createDocument(treeUri, fileName, content)
        }.getOrElse { error ->
            return@withContext fail(
                AutoBackupFailureClassifier.classify(error).userMessage,
            )
        }

        val latestFiles = runCatching { listAutoBackups(treeUri) }
            .getOrElse { oldFiles + target }
            .sortedWith(
                compareBy<AutoBackupFile> { it.modifiedAt }
                    .thenBy { it.name },
            )
        val retention = settings.autoBackupRetentionCount
        val toDelete = AutoBackupFiles.filesToDelete(latestFiles, retention)
        val cleanupError = toDelete
            .asSequence()
            .mapNotNull { file ->
                runCatching { deleteDocument(file.uri) }
                    .exceptionOrNull()
            }
            .firstOrNull()
        val now = clock.instant().toEpochMilli()
        settingsRepository.recordAutoBackupResult(
            success = true,
            message = if (cleanupError == null) {
                "已创建 $fileName"
            } else {
                "已创建 $fileName，旧备份轮换失败"
            },
            epochMillis = now,
        )
        AutoBackupResult(
            success = true,
            message = if (cleanupError == null) {
                "自动备份已保存 · $fileName"
            } else {
                "自动备份已保存，旧文件轮换失败"
            },
            fileName = fileName,
        )
    }

    private suspend fun buildBackup(): WorkLedgerBackup {
        val stored = backupRepository.snapshot()
        val activeSettings = settingsRepository.settings.first()
        val activeProfileId = settingsRepository.activeProfileId.first()
        val profileSettings = settingsRepository.snapshotProfiles(
            stored.profiles.map(WorkProfile::id),
        )
        return WorkLedgerBackup(
            appVersion = BuildConfig.VERSION_NAME,
            exportedAt = clock.instant().toString(),
            records = stored.records,
            shiftTemplates = stored.shiftTemplates,
            settings = activeSettings,
            calendarOverrides = stored.calendarOverrides,
            holidayEntries = stored.holidayEntries,
            profiles = stored.profiles.map { profile ->
                ProfileBackup(
                    profile = profile,
                    settings = profileSettings[profile.id] ?: activeSettings,
                )
            },
            activeProfileId = activeProfileId,
            incomeAdjustments = stored.incomeAdjustments,
            closeouts = stored.closeouts,
            backupScope = BackupScope.FULL,
        )
    }

    private fun createDocument(
        treeUri: Uri,
        fileName: String,
        content: String,
    ): AutoBackupFile {
        val treeDocumentId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(
            treeUri,
            treeDocumentId,
        )
        val uri = DocumentsContract.createDocument(
            resolver,
            parentUri,
            "application/json",
            fileName,
        ) ?: error("系统未返回备份文件地址")
        try {
            resolver.openOutputStream(uri, "wt")?.use { stream ->
                stream.writer(Charsets.UTF_8).use { writer ->
                    writer.write(content)
                }
            } ?: error("无法写入备份文件")
        } catch (error: Throwable) {
            runCatching { DocumentsContract.deleteDocument(resolver, uri) }
            throw error
        }
        return AutoBackupFile(
            uri = uri,
            name = fileName,
            modifiedAt = System.currentTimeMillis(),
        )
    }

    private fun listAutoBackups(treeUri: Uri): List<AutoBackupFile> {
        val treeDocumentId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            treeDocumentId,
        )
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        val result = mutableListOf<AutoBackupFile>()
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIndex = cursor.getColumnIndex(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            )
            val nameIndex = cursor.getColumnIndex(
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            )
            val modifiedIndex = cursor.getColumnIndex(
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            )
            while (cursor.moveToNext()) {
                val documentId = cursor.getStringOrNull(idIndex) ?: continue
                val name = cursor.getStringOrNull(nameIndex) ?: continue
                if (!AutoBackupFiles.isAutoBackup(name)) continue
                result += AutoBackupFile(
                    uri = DocumentsContract.buildDocumentUriUsingTree(
                        treeUri,
                        documentId,
                    ),
                    name = name,
                    modifiedAt = if (modifiedIndex >= 0) {
                        cursor.getLong(modifiedIndex)
                    } else {
                        0L
                    },
                )
            }
        }
        return result
    }

    private fun deleteDocument(uri: Uri) {
        check(DocumentsContract.deleteDocument(resolver, uri)) {
            "无法删除旧备份"
        }
    }

    private suspend fun fail(message: String): AutoBackupResult {
        settingsRepository.recordAutoBackupResult(
            success = false,
            message = message,
            epochMillis = clock.instant().toEpochMilli(),
        )
        return AutoBackupResult(success = false, message = message)
    }

    private fun android.database.Cursor.getStringOrNull(index: Int): String? =
        if (index >= 0 && !isNull(index)) getString(index) else null
}
