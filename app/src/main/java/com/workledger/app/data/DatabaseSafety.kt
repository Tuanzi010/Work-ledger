package com.workledger.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Instant

/**
 * Keep a best-effort copy of the v6 database before Room opens it and
 * performs the v6 -> v7 migration. A copy failure must never prevent app
 * startup, matching the rest of the local-first safety policy.
 */
object DatabaseSafety {
    private const val TAG = "DatabaseSafety"
    private const val DATABASE_NAME = "work-ledger.db"

    fun copyBeforeMigrationIfNeeded(context: Context) {
        runCatching {
            val source = context.getDatabasePath(DATABASE_NAME)
            if (!source.isFile) return
            val version = readUserVersion(source)
            if (version != 6) return
            val directory = File(context.cacheDir, "pre_migration").apply { mkdirs() }
            val stamp = Instant.now().toEpochMilli()
            val target = File(directory, "work-ledger-v6-$stamp.db")
            Files.copy(
                source.toPath(),
                target.toPath(),
                StandardCopyOption.COPY_ATTRIBUTES,
            )
            listOf("-wal", "-shm").forEach { suffix ->
                val sidecar = File(source.path + suffix)
                if (sidecar.isFile) {
                    Files.copy(
                        sidecar.toPath(),
                        File(target.path + suffix).toPath(),
                        StandardCopyOption.COPY_ATTRIBUTES,
                    )
                }
            }
        }.onFailure { error ->
            Log.w(TAG, "Unable to copy the pre-migration database", error)
        }
    }

    private fun readUserVersion(file: File): Int {
        val database = SQLiteDatabase.openDatabase(
            file.path,
            null,
            SQLiteDatabase.OPEN_READONLY,
        )
        return database.use {
            it.rawQuery("PRAGMA user_version", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else -1
            }
        }
    }
}
