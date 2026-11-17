package com.workledger.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Clock
import java.util.UUID

data class BackupSafetyPoint(
    val id: String,
    val file: File,
    val createdAtEpochMillis: Long,
)

/**
 * Private, bounded recovery points used before a restore can replace user data.
 *
 * The point is written to a temporary file first. It only becomes visible to
 * the restore flow after an atomic move succeeds.
 */
class BackupSafetyStore(
    private val directory: File,
    private val clock: Clock = Clock.systemUTC(),
    maxPoints: Int = DEFAULT_MAX_POINTS,
) {
    private val retention = maxPoints.coerceAtLeast(1)

    suspend fun create(backup: WorkLedgerBackup): BackupSafetyPoint =
        withContext(Dispatchers.IO) {
            ensureDirectory()
            val encoded = BackupCodec.encode(backup)
            val now = clock.millis()
            val id = "$PREFIX$now-${UUID.randomUUID()}$EXTENSION"
            val target = File(directory, id)
            val temporary = File(directory, ".$id.tmp")
            try {
                temporary.writeText(encoded, Charsets.UTF_8)
                try {
                    Files.move(
                        temporary.toPath(),
                        target.toPath(),
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING,
                    )
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(
                        temporary.toPath(),
                        target.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                    )
                }
            } finally {
                temporary.delete()
            }
            val point = BackupSafetyPoint(
                id = id,
                file = target,
                createdAtEpochMillis = now,
            )
            listInternal()
                .drop(retention)
                .forEach { old -> old.file.delete() }
            point
        }

    suspend fun list(): List<BackupSafetyPoint> = withContext(Dispatchers.IO) {
        listInternal()
    }

    suspend fun load(point: BackupSafetyPoint): WorkLedgerBackup =
        withContext(Dispatchers.IO) {
            val safeFile = validatedFile(point)
            check(safeFile.isFile) { "恢复安全点不存在" }
            BackupCodec.decode(safeFile.readText(Charsets.UTF_8))
        }

    private fun ensureDirectory() {
        if (directory.exists()) {
            check(directory.isDirectory) { "恢复安全点目录不可用" }
        } else {
            check(directory.mkdirs()) { "无法创建恢复安全点目录" }
        }
    }

    private fun listInternal(): List<BackupSafetyPoint> {
        if (!directory.isDirectory) return emptyList()
        return directory.listFiles()
            .orEmpty()
            .asSequence()
            .filter { it.isFile && isSafetyFileName(it.name) }
            .map { file ->
                BackupSafetyPoint(
                    id = file.name,
                    file = file,
                    createdAtEpochMillis = createdAtMillis(file),
                )
            }
            .sortedWith(
                compareByDescending<BackupSafetyPoint> { it.createdAtEpochMillis }
                    .thenByDescending { it.id },
            )
            .toList()
    }

    private fun validatedFile(point: BackupSafetyPoint): File {
        check(isSafetyFileName(point.file.name)) { "恢复安全点名称无效" }
        val root = directory.canonicalFile
        val file = point.file.canonicalFile
        check(file.parentFile == root) { "恢复安全点不在私有目录内" }
        return file
    }

    private fun createdAtMillis(file: File): Long =
        file.name
            .removePrefix(PREFIX)
            .substringBefore('-')
            .toLongOrNull()
            ?: file.lastModified()

    private fun isSafetyFileName(name: String): Boolean =
        name.startsWith(PREFIX) && name.endsWith(EXTENSION)

    companion object {
        const val DEFAULT_MAX_POINTS = 3
        private const val PREFIX = "safety-"
        private const val EXTENSION = ".json"

        fun from(context: Context): BackupSafetyStore = BackupSafetyStore(
            directory = File(
                context.applicationContext.filesDir,
                "backup-safety",
            ),
        )
    }
}
