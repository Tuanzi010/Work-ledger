package com.workledger.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.RoomDatabase.Callback
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WorkDayEntity::class,
        ShiftTemplateEntity::class,
        CalendarOverrideEntity::class,
        HolidayEntryEntity::class,
        WorkProfileEntity::class,
        IncomeAdjustmentEntity::class,
        CycleCloseoutEntity::class,
    ],
    version = 7,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workDayDao(): WorkDayDao
    abstract fun shiftTemplateDao(): ShiftTemplateDao
    abstract fun calendarOverrideDao(): CalendarOverrideDao
    abstract fun holidayEntryDao(): HolidayEntryDao
    abstract fun workProfileDao(): WorkProfileDao
    abstract fun incomeAdjustmentDao(): IncomeAdjustmentDao
    abstract fun cycleCloseoutDao(): CycleCloseoutDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "work-ledger.db",
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                    )
                    .addCallback(SEED_CALLBACK)
                    .build()
                    .also { instance = it }
            }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE work_days ADD COLUMN startMinuteOfDay INTEGER",
                )
                database.execSQL(
                    "ALTER TABLE work_days ADD COLUMN endMinuteOfDay INTEGER",
                )
                database.execSQL(
                    "ALTER TABLE work_days ADD COLUMN breakMinutes INTEGER",
                )
                database.execSQL(
                    "ALTER TABLE work_days ADD COLUMN timeRoundingMinutes INTEGER",
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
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
                database.execSQL("ALTER TABLE work_days ADD COLUMN shiftTemplateId TEXT")
                database.execSQL("ALTER TABLE work_days ADD COLUMN shiftTemplateName TEXT")
                database.execSQL("ALTER TABLE work_days ADD COLUMN shiftShortLabel TEXT")
                database.execSQL("ALTER TABLE work_days ADD COLUMN shiftColorKey TEXT")
                // v3 的 shift_templates 还没有 profileId 列；这里只能使用
                // 历史版插入语句，MIGRATION_4_5 会再把这些行归入默认工作。
                insertLegacyBuiltInTemplates(database)
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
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
                database.execSQL(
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
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS work_profiles (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        colorKey TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    """
                    INSERT OR IGNORE INTO work_profiles (
                        id, name, colorKey, sortOrder, createdAt, updatedAt
                    ) VALUES ('default', '我的工作', 'BLUE', 0, 1, 1)
                    """.trimIndent(),
                )

                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS work_days_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        profileId TEXT NOT NULL DEFAULT 'default',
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
                        shiftTemplateId TEXT,
                        shiftTemplateName TEXT,
                        shiftShortLabel TEXT,
                        shiftColorKey TEXT,
                        note TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    """
                    INSERT INTO work_days_new (
                        id, profileId, date, status, shift, totalMinutes,
                        regularMinutes, overtimeMinutes, startMinuteOfDay,
                        endMinuteOfDay, breakMinutes, timeRoundingMinutes,
                        shiftTemplateId, shiftTemplateName, shiftShortLabel,
                        shiftColorKey, note, createdAt, updatedAt
                    )
                    SELECT
                        id, 'default', date, status, shift, totalMinutes,
                        regularMinutes, overtimeMinutes, startMinuteOfDay,
                        endMinuteOfDay, breakMinutes, timeRoundingMinutes,
                        shiftTemplateId, shiftTemplateName, shiftShortLabel,
                        shiftColorKey, note, createdAt, updatedAt
                    FROM work_days
                    """.trimIndent(),
                )
                database.execSQL("DROP TABLE work_days")
                database.execSQL("ALTER TABLE work_days_new RENAME TO work_days")
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "index_work_days_profileId_date " +
                        "ON work_days(profileId, date)",
                )

                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS shift_templates_new (
                        profileId TEXT NOT NULL DEFAULT 'default',
                        id TEXT NOT NULL,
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
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY (profileId, id)
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    """
                    INSERT INTO shift_templates_new (
                        profileId, id, name, shortLabel, colorKey,
                        startMinuteOfDay, endMinuteOfDay, breakMinutes,
                        timeRoundingMinutes, builtIn, sortOrder,
                        createdAt, updatedAt
                    )
                    SELECT
                        'default', id, name, shortLabel, colorKey,
                        startMinuteOfDay, endMinuteOfDay, breakMinutes,
                        timeRoundingMinutes, builtIn, sortOrder,
                        createdAt, updatedAt
                    FROM shift_templates
                    """.trimIndent(),
                )
                database.execSQL("DROP TABLE shift_templates")
                database.execSQL(
                    "ALTER TABLE shift_templates_new RENAME TO shift_templates",
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE work_days ADD COLUMN leaveType TEXT",
                )
                database.execSQL(
                    "ALTER TABLE work_days ADD COLUMN leavePortion TEXT " +
                        "NOT NULL DEFAULT 'FULL'",
                )
                database.execSQL(
                    "ALTER TABLE work_days ADD COLUMN leavePaid INTEGER " +
                        "NOT NULL DEFAULT 0",
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS income_adjustments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        profileId TEXT NOT NULL,
                        cycleStart TEXT NOT NULL,
                        cycleEnd TEXT NOT NULL,
                        type TEXT NOT NULL,
                        amountCents INTEGER NOT NULL,
                        note TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS " +
                        "index_income_adjustments_profileId_cycleStart " +
                        "ON income_adjustments(profileId, cycleStart)",
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cycle_closeouts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        profileId TEXT NOT NULL,
                        cycleStart TEXT NOT NULL,
                        cycleEnd TEXT NOT NULL,
                        version INTEGER NOT NULL,
                        expectedPayCents INTEGER NOT NULL,
                        actualPayCents INTEGER,
                        paidDate TEXT,
                        note TEXT NOT NULL,
                        linesJson TEXT NOT NULL,
                        checkItemsJson TEXT NOT NULL,
                        sourceHashesJson TEXT NOT NULL,
                        fingerprint TEXT NOT NULL,
                        engineVersion INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        closedAt INTEGER NOT NULL,
                        reopenedAt INTEGER
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "index_cycle_closeouts_profile_cycle_version " +
                        "ON cycle_closeouts(profileId, cycleStart, version)",
                )
            }
        }

        internal val SEED_CALLBACK: Callback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO work_profiles (
                        id, name, colorKey, sortOrder, createdAt, updatedAt
                    ) VALUES ('default', '我的工作', 'BLUE', 0, 1, 1)
                    """.trimIndent(),
                )
                insertBuiltInTemplates(db)
            }
        }

        /** v2 → v3 专用：目标表还没有 profileId 列。 */
        private fun insertLegacyBuiltInTemplates(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                INSERT OR IGNORE INTO shift_templates (
                    id, name, shortLabel, colorKey, startMinuteOfDay,
                    endMinuteOfDay, breakMinutes, timeRoundingMinutes,
                    builtIn, sortOrder, createdAt, updatedAt
                ) VALUES (
                    'builtin-day', '白班', '白', 'GREEN', 540,
                    1080, 60, 5, 1, 0, 1, 1
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO shift_templates (
                    id, name, shortLabel, colorKey, startMinuteOfDay,
                    endMinuteOfDay, breakMinutes, timeRoundingMinutes,
                    builtIn, sortOrder, createdAt, updatedAt
                ) VALUES (
                    'builtin-night', '夜班', '夜', 'INDIGO', 1320,
                    390, 30, 5, 1, 1, 1, 1
                )
                """.trimIndent(),
            )
        }

        private fun insertBuiltInTemplates(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                INSERT OR IGNORE INTO shift_templates (
                    profileId, id, name, shortLabel, colorKey, startMinuteOfDay,
                    endMinuteOfDay, breakMinutes, timeRoundingMinutes,
                    builtIn, sortOrder, createdAt, updatedAt
                ) VALUES (
                    'default', 'builtin-day', '白班', '白', 'GREEN', 540,
                    1080, 60, 5, 1, 0, 1, 1
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO shift_templates (
                    profileId, id, name, shortLabel, colorKey, startMinuteOfDay,
                    endMinuteOfDay, breakMinutes, timeRoundingMinutes,
                    builtIn, sortOrder, createdAt, updatedAt
                ) VALUES (
                    'default', 'builtin-night', '夜班', '夜', 'INDIGO', 1320,
                    390, 30, 5, 1, 1, 1, 1
                )
                """.trimIndent(),
            )
        }
    }
}
