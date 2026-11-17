package com.workledger.app.data

import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Migration tests use an in-memory SQLite database instead of a file-backed
 * Robolectric database. This keeps the test independent of Windows path
 * length and avoids leaving database files behind between runs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppDatabaseMigrationTest {
    @Test
    fun migration1To2_addsTimeColumnsWithoutDroppingRecords() {
        withDatabase { db ->
            createVersion1Schema(db)
            db.execSQL(
                """
                INSERT INTO work_days (
                    date, status, shift, totalMinutes, regularMinutes,
                    overtimeMinutes, note, createdAt, updatedAt
                ) VALUES ('2026-10-29', 'WORKING', 'DAY', 480, NULL, NULL, '', 1, 1)
                """.trimIndent(),
            )

            AppDatabase.MIGRATION_1_2.migrate(db)

            val columns = columnsOf(db, "work_days")
            assertTrue(
                columns.containsAll(
                    setOf(
                        "startMinuteOfDay",
                        "endMinuteOfDay",
                        "breakMinutes",
                        "timeRoundingMinutes",
                    ),
                ),
            )
            assertEquals(1, countOf(db, "work_days"))
        }
    }

    @Test
    fun migration2To3_addsShiftTemplateSnapshotsAndSeedsBuiltIns() {
        withDatabase { db ->
            createVersion2Schema(db)
            db.execSQL(
                """
                INSERT INTO work_days (
                    date, status, shift, totalMinutes, regularMinutes,
                    overtimeMinutes, startMinuteOfDay, endMinuteOfDay,
                    breakMinutes, timeRoundingMinutes, note, createdAt, updatedAt
                ) VALUES (
                    '2026-10-29', 'WORKING', 'NIGHT', 480, NULL,
                    NULL, 1320, 390, 30, 15, '升级前记录', 1, 1
                )
                """.trimIndent(),
            )

            AppDatabase.MIGRATION_2_3.migrate(db)

            val columns = columnsOf(db, "work_days")
            assertTrue(
                columns.containsAll(
                    setOf(
                        "shiftTemplateId",
                        "shiftTemplateName",
                        "shiftShortLabel",
                        "shiftColorKey",
                    ),
                ),
            )

            db.query(
                """
                SELECT totalMinutes, startMinuteOfDay, endMinuteOfDay,
                       breakMinutes, timeRoundingMinutes, note, shiftTemplateId
                FROM work_days WHERE date = '2026-10-29'
                """.trimIndent(),
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(480, cursor.getInt(0))
                assertEquals(1320, cursor.getInt(1))
                assertEquals(390, cursor.getInt(2))
                assertEquals(30, cursor.getInt(3))
                assertEquals(15, cursor.getInt(4))
                assertEquals("升级前记录", cursor.getString(5))
                assertTrue(cursor.isNull(6))
            }

            db.query(
                """
                SELECT id, name, shortLabel, colorKey, startMinuteOfDay,
                       endMinuteOfDay, breakMinutes, builtIn
                FROM shift_templates ORDER BY sortOrder ASC
                """.trimIndent(),
            ).use { cursor ->
                assertEquals(2, cursor.count)
                assertTrue(cursor.moveToFirst())
                assertEquals("builtin-day", cursor.getString(0))
                assertEquals("白班", cursor.getString(1))
                assertEquals("白", cursor.getString(2))
                assertEquals("GREEN", cursor.getString(3))
                assertEquals(540, cursor.getInt(4))
                assertEquals(1080, cursor.getInt(5))
                assertEquals(60, cursor.getInt(6))
                assertEquals(1, cursor.getInt(7))
                assertTrue(cursor.moveToNext())
                assertEquals("builtin-night", cursor.getString(0))
            }
        }
    }

    @Test
    fun migration3To4_addsCalendarTablesWithoutTouchingWorkDays() {
        withDatabase { db ->
            createVersion3Schema(db)
            db.execSQL(
                """
                INSERT INTO work_days (
                    date, status, shift, totalMinutes, regularMinutes,
                    overtimeMinutes, startMinuteOfDay, endMinuteOfDay,
                    breakMinutes, timeRoundingMinutes, note, createdAt, updatedAt
                ) VALUES (
                    '2026-10-30', 'WORKING', 'DAY', 480, NULL, NULL,
                    540, 1020, 60, 5, '升级前记录', 2, 2
                )
                """.trimIndent(),
            )

            AppDatabase.MIGRATION_3_4.migrate(db)

            assertTrue(tableExists(db, "calendar_overrides"))
            assertTrue(tableExists(db, "holiday_entries"))
            assertTrue(
                columnsOf(db, "calendar_overrides").containsAll(
                    setOf("date", "type", "label", "note", "createdAt", "updatedAt"),
                ),
            )
            assertTrue(
                columnsOf(db, "holiday_entries").containsAll(
                    setOf("year", "name", "startDate", "endDate", "makeupDays", "isConfirmed"),
                ),
            )
            assertEquals(1, countOf(db, "work_days"))
            db.query(
                "SELECT note FROM work_days WHERE date = '2026-10-30'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("升级前记录", cursor.getString(0))
            }
        }
    }

    @Test
    fun migration1To4_runsFullChainWithoutLosingLegacyRecords() {
        withDatabase { db ->
            createVersion1Schema(db)
            db.execSQL(
                """
                INSERT INTO work_days (
                    date, status, shift, totalMinutes, regularMinutes,
                    overtimeMinutes, note, createdAt, updatedAt
                ) VALUES ('2026-09-30', 'WORKING', 'DAY', 510, NULL, NULL, 'v1 记录', 1, 1)
                """.trimIndent(),
            )

            AppDatabase.MIGRATION_1_2.migrate(db)
            AppDatabase.MIGRATION_2_3.migrate(db)
            AppDatabase.MIGRATION_3_4.migrate(db)

            assertTrue(
                columnsOf(db, "work_days").containsAll(
                    setOf(
                        "startMinuteOfDay",
                        "endMinuteOfDay",
                        "breakMinutes",
                        "timeRoundingMinutes",
                        "shiftTemplateId",
                        "shiftTemplateName",
                        "shiftShortLabel",
                        "shiftColorKey",
                    ),
                ),
            )
            db.query(
                """
                SELECT totalMinutes, note, shiftTemplateId
                FROM work_days WHERE date = '2026-09-30'
                """.trimIndent(),
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(510, cursor.getInt(0))
                assertEquals("v1 记录", cursor.getString(1))
                assertTrue(cursor.isNull(2))
            }
            assertEquals(2, countOf(db, "shift_templates"))
            assertTrue(tableExists(db, "calendar_overrides"))
            assertTrue(tableExists(db, "holiday_entries"))
        }
    }

    @Test
    fun migration4To5_addsProfilesAndScopesRecordsAndTemplates() {
        withDatabase { db ->
            createVersion4Schema(db)
            db.execSQL(
                """
                INSERT INTO work_days (
                    date, status, shift, totalMinutes, regularMinutes,
                    overtimeMinutes, startMinuteOfDay, endMinuteOfDay,
                    breakMinutes, timeRoundingMinutes, note, createdAt, updatedAt
                ) VALUES (
                    '2026-10-30', 'WORKING', 'DAY', 480, NULL, NULL,
                    540, 1020, 60, 5, '升级前记录', 3, 3
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO shift_templates (
                    id, name, shortLabel, colorKey, startMinuteOfDay,
                    endMinuteOfDay, breakMinutes, timeRoundingMinutes,
                    builtIn, sortOrder, createdAt, updatedAt
                ) VALUES (
                    'builtin-day', '白班', '白', 'GREEN', 540,
                    1080, 60, 5, 1, 0, 1, 1
                )
                """.trimIndent(),
            )

            AppDatabase.MIGRATION_4_5.migrate(db)

            assertTrue(tableExists(db, "work_profiles"))
            assertEquals(1, countOf(db, "work_profiles"))
            db.query("SELECT id, name FROM work_profiles").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("default", cursor.getString(0))
                assertEquals("我的工作", cursor.getString(1))
            }
            assertTrue(columnsOf(db, "work_days").contains("profileId"))
            assertTrue(columnsOf(db, "shift_templates").contains("profileId"))
            db.query(
                "SELECT profileId, note FROM work_days WHERE date = '2026-10-30'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("default", cursor.getString(0))
                assertEquals("升级前记录", cursor.getString(1))
            }
            db.query(
                "SELECT profileId, id FROM shift_templates",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("default", cursor.getString(0))
                assertEquals("builtin-day", cursor.getString(1))
            }
        }
    }

    @Test
    fun migration1To5_runsFullChainAndKeepsLegacyData() {
        withDatabase { db ->
            createVersion1Schema(db)
            db.execSQL(
                """
                INSERT INTO work_days (
                    date, status, shift, totalMinutes, regularMinutes,
                    overtimeMinutes, note, createdAt, updatedAt
                ) VALUES ('2026-09-30', 'WORKING', 'DAY', 510, NULL, NULL, 'v1 记录', 1, 1)
                """.trimIndent(),
            )

            AppDatabase.MIGRATION_1_2.migrate(db)
            AppDatabase.MIGRATION_2_3.migrate(db)
            AppDatabase.MIGRATION_3_4.migrate(db)
            AppDatabase.MIGRATION_4_5.migrate(db)

            assertTrue(tableExists(db, "work_profiles"))
            assertEquals(2, countOf(db, "shift_templates"))
            db.query(
                "SELECT profileId, totalMinutes, note FROM work_days WHERE date = '2026-09-30'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("default", cursor.getString(0))
                assertEquals(510, cursor.getInt(1))
                assertEquals("v1 记录", cursor.getString(2))
            }
        }
    }

    @Test
    fun migration5To6_addsLeaveDefaultsAndIncomeAdjustmentsTable() {
        withDatabase { db ->
            createVersion5Schema(db)
            db.execSQL(
                """
                INSERT INTO work_days (
                    profileId, date, status, shift, totalMinutes, regularMinutes,
                    overtimeMinutes, startMinuteOfDay, endMinuteOfDay,
                    breakMinutes, timeRoundingMinutes, note, createdAt, updatedAt
                ) VALUES (
                    'default', '2026-10-30', 'LEAVE', 'DAY', 0, NULL,
                    NULL, NULL, NULL, NULL, NULL, '升级前请假', 4, 4
                )
                """.trimIndent(),
            )

            AppDatabase.MIGRATION_5_6.migrate(db)

            assertTrue(
                columnsOf(db, "work_days").containsAll(
                    setOf("leaveType", "leavePortion", "leavePaid"),
                ),
            )
            db.query(
                """
                SELECT leaveType, leavePortion, leavePaid, note
                FROM work_days WHERE date = '2026-10-30'
                """.trimIndent(),
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue(cursor.isNull(0))
                assertEquals("FULL", cursor.getString(1))
                assertEquals(0, cursor.getInt(2))
                assertEquals("升级前请假", cursor.getString(3))
            }
            assertTrue(tableExists(db, "income_adjustments"))
            assertTrue(
                columnsOf(db, "income_adjustments").containsAll(
                    setOf(
                        "id",
                        "profileId",
                        "cycleStart",
                        "cycleEnd",
                        "type",
                        "amountCents",
                        "note",
                        "createdAt",
                        "updatedAt",
                    ),
                ),
            )
            db.execSQL(
                """
                INSERT INTO income_adjustments (
                    profileId, cycleStart, cycleEnd, type, amountCents,
                    note, createdAt, updatedAt
                ) VALUES (
                    'default', '2026-10-26', '2026-11-25', 'BONUS', 50000,
                    '迁移后奖金', 5, 5
                )
                """.trimIndent(),
            )
            assertEquals(1, countOf(db, "income_adjustments"))
        }
    }

    @Test
    fun migration1To6_runsFullChainAndKeepsDefaults() {
        withDatabase { db ->
            createVersion1Schema(db)
            db.execSQL(
                """
                INSERT INTO work_days (
                    date, status, shift, totalMinutes, regularMinutes,
                    overtimeMinutes, note, createdAt, updatedAt
                ) VALUES ('2026-09-30', 'LEAVE', 'DAY', 0, NULL, NULL, 'v1 请假', 1, 1)
                """.trimIndent(),
            )

            AppDatabase.MIGRATION_1_2.migrate(db)
            AppDatabase.MIGRATION_2_3.migrate(db)
            AppDatabase.MIGRATION_3_4.migrate(db)
            AppDatabase.MIGRATION_4_5.migrate(db)
            AppDatabase.MIGRATION_5_6.migrate(db)

            db.query(
                """
                SELECT profileId, leaveType, leavePortion, leavePaid, note
                FROM work_days WHERE date = '2026-09-30'
                """.trimIndent(),
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("default", cursor.getString(0))
                assertTrue(cursor.isNull(1))
                assertEquals("FULL", cursor.getString(2))
                assertEquals(0, cursor.getInt(3))
                assertEquals("v1 请假", cursor.getString(4))
            }
            assertTrue(tableExists(db, "income_adjustments"))
        }
    }

    @Test
    fun migration6To7_addsCycleCloseoutsAndUniqueVersionIndex() {
        withDatabase { db ->
            createVersion6Schema(db)
            db.execSQL(
                """
                INSERT INTO work_days (
                    profileId, date, status, shift, totalMinutes, regularMinutes,
                    overtimeMinutes, startMinuteOfDay, endMinuteOfDay,
                    breakMinutes, timeRoundingMinutes, note, createdAt, updatedAt
                ) VALUES (
                    'default', '2026-10-30', 'WORKING', 'DAY', 480, 480,
                    0, 540, 1020, 60, 5, '升级前记录', 6, 6
                )
                """.trimIndent(),
            )

            AppDatabase.MIGRATION_6_7.migrate(db)

            assertTrue(tableExists(db, "cycle_closeouts"))
            assertTrue(
                columnsOf(db, "cycle_closeouts").containsAll(
                    setOf(
                        "id",
                        "profileId",
                        "cycleStart",
                        "cycleEnd",
                        "version",
                        "expectedPayCents",
                        "actualPayCents",
                        "paidDate",
                        "note",
                        "linesJson",
                        "checkItemsJson",
                        "sourceHashesJson",
                        "fingerprint",
                        "engineVersion",
                        "status",
                        "closedAt",
                        "reopenedAt",
                    ),
                ),
            )
            assertTrue(
                uniqueIndexExists(
                    db,
                    "cycle_closeouts",
                    "index_cycle_closeouts_profile_cycle_version",
                ),
            )
            assertEquals(1, countOf(db, "work_days"))

            val insert = """
                INSERT INTO cycle_closeouts (
                    profileId, cycleStart, cycleEnd, version, expectedPayCents,
                    actualPayCents, paidDate, note, linesJson, checkItemsJson,
                    sourceHashesJson, fingerprint, engineVersion, status,
                    closedAt, reopenedAt
                ) VALUES (
                    'default', '2026-10-01', '2026-10-31', 1, 100,
                    NULL, NULL, '', '[]', '[]', '{}', 'fingerprint', 1,
                    'CLOSED', 1, NULL
                )
            """.trimIndent()
            db.execSQL(insert)
            assertTrue(runCatching { db.execSQL(insert) }.isFailure)
        }
    }

    @Test
    fun migration1To7_runsFullChainAndKeepsLegacyData() {
        withDatabase { db ->
            createVersion1Schema(db)
            db.execSQL(
                """
                INSERT INTO work_days (
                    date, status, shift, totalMinutes, regularMinutes,
                    overtimeMinutes, note, createdAt, updatedAt
                ) VALUES ('2026-09-30', 'WORKING', 'DAY', 510, NULL, NULL, 'v1 记录', 1, 1)
                """.trimIndent(),
            )

            AppDatabase.MIGRATION_1_2.migrate(db)
            AppDatabase.MIGRATION_2_3.migrate(db)
            AppDatabase.MIGRATION_3_4.migrate(db)
            AppDatabase.MIGRATION_4_5.migrate(db)
            AppDatabase.MIGRATION_5_6.migrate(db)
            AppDatabase.MIGRATION_6_7.migrate(db)

            db.query(
                "SELECT profileId, totalMinutes, note FROM work_days WHERE date = '2026-09-30'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("default", cursor.getString(0))
                assertEquals(510, cursor.getInt(1))
                assertEquals("v1 记录", cursor.getString(2))
            }
            assertTrue(tableExists(db, "income_adjustments"))
            assertTrue(tableExists(db, "cycle_closeouts"))
        }
    }

    private fun withDatabase(block: (SupportSQLiteDatabase) -> Unit) {
        val db = InMemorySupportDatabase.open()
        try {
            block(db)
        } finally {
            db.close()
        }
    }

    private fun createVersion1Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS work_days (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                date TEXT NOT NULL,
                status TEXT NOT NULL,
                shift TEXT NOT NULL,
                totalMinutes INTEGER NOT NULL,
                regularMinutes INTEGER,
                overtimeMinutes INTEGER,
                note TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_work_days_date ON work_days(date)",
        )
    }

    private fun createVersion2Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS work_days (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                date TEXT NOT NULL,
                status TEXT NOT NULL,
                shift TEXT NOT NULL,
                totalMinutes INTEGER NOT NULL,
                regularMinutes INTEGER,
                overtimeMinutes INTEGER,
                startMinuteOfDay INTEGER,
                endMinuteOfDay INTEGER,
                breakMinutes INTEGER,
                timeRoundingMinutes INTEGER,
                note TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_work_days_date ON work_days(date)",
        )
    }

    private fun createVersion3Schema(db: SupportSQLiteDatabase) {
        createVersion2Schema(db)
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS shift_templates (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                shortLabel TEXT NOT NULL,
                colorKey TEXT NOT NULL,
                startMinuteOfDay INTEGER NOT NULL,
                endMinuteOfDay INTEGER NOT NULL,
                breakMinutes INTEGER NOT NULL,
                timeRoundingMinutes INTEGER NOT NULL,
                builtIn INTEGER NOT NULL,
                sortOrder INTEGER NOT NULL,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("ALTER TABLE work_days ADD COLUMN shiftTemplateId TEXT")
        db.execSQL("ALTER TABLE work_days ADD COLUMN shiftTemplateName TEXT")
        db.execSQL("ALTER TABLE work_days ADD COLUMN shiftShortLabel TEXT")
        db.execSQL("ALTER TABLE work_days ADD COLUMN shiftColorKey TEXT")
    }

    private fun createVersion4Schema(db: SupportSQLiteDatabase) {
        createVersion3Schema(db)
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS calendar_overrides (
                date TEXT NOT NULL PRIMARY KEY,
                type TEXT NOT NULL,
                label TEXT NOT NULL,
                note TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS holiday_entries (
                year INTEGER NOT NULL,
                name TEXT NOT NULL,
                startDate TEXT NOT NULL,
                endDate TEXT NOT NULL,
                makeupDays TEXT NOT NULL,
                isConfirmed INTEGER NOT NULL,
                PRIMARY KEY (year, name, startDate)
            )
            """.trimIndent(),
        )
    }

    private fun createVersion5Schema(db: SupportSQLiteDatabase) {
        createVersion4Schema(db)
        AppDatabase.MIGRATION_4_5.migrate(db)
    }

    private fun createVersion6Schema(db: SupportSQLiteDatabase) {
        createVersion5Schema(db)
        AppDatabase.MIGRATION_5_6.migrate(db)
    }

    private fun columnsOf(db: SupportSQLiteDatabase, table: String): Set<String> {
        val columns = mutableSetOf<String>()
        db.query("PRAGMA table_info($table)").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                columns += cursor.getString(nameIndex)
            }
        }
        return columns
    }

    private fun tableExists(db: SupportSQLiteDatabase, table: String): Boolean {
        var exists = false
        db.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?",
            arrayOf(table),
        ).use { cursor ->
            exists = cursor.moveToFirst()
        }
        return exists
    }

    private fun uniqueIndexExists(
        db: SupportSQLiteDatabase,
        table: String,
        index: String,
    ): Boolean {
        db.query("PRAGMA index_list($table)").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            val uniqueIndex = cursor.getColumnIndex("unique")
            while (cursor.moveToNext()) {
                if (
                    cursor.getString(nameIndex) == index &&
                    cursor.getInt(uniqueIndex) == 1
                ) {
                    return true
                }
            }
        }
        return false
    }

    private fun countOf(db: SupportSQLiteDatabase, table: String): Int {
        db.query("SELECT COUNT(*) FROM $table").use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }
}
