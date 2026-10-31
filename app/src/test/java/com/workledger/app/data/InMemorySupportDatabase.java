package com.workledger.app.data;

import android.database.sqlite.SQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.framework.FrameworkSQLiteDatabase;

/** Java bridge because FrameworkSQLiteDatabase is internal to Kotlin callers. */
final class InMemorySupportDatabase {
    private InMemorySupportDatabase() {
    }

    static SupportSQLiteDatabase open() {
        return new FrameworkSQLiteDatabase(SQLiteDatabase.create(null));
    }
}
