package com.workledger.app

import android.app.Application
import android.content.Context
import android.content.ContentResolver
import com.workledger.app.data.AppDatabase
import com.workledger.app.data.AppLockRepository
import com.workledger.app.data.BackupRepository
import com.workledger.app.data.CalendarRepository
import com.workledger.app.data.IncomeAdjustmentRepository
import com.workledger.app.data.SettingsRepository
import com.workledger.app.data.ShiftTemplateRepository
import com.workledger.app.data.WorkDayRepository
import com.workledger.app.data.WorkProfileRepository

class AppContainer(context: Context) {
    private val database = AppDatabase.getInstance(context)

    val workDayRepository = WorkDayRepository(database.workDayDao())
    val workProfileRepository = WorkProfileRepository(database.workProfileDao())
    val shiftTemplateRepository = ShiftTemplateRepository(database.shiftTemplateDao())
    val incomeAdjustmentRepository =
        IncomeAdjustmentRepository(database.incomeAdjustmentDao())
    val settingsRepository = SettingsRepository(context)
    val appLockRepository = AppLockRepository(context)
    val backupRepository = BackupRepository(database)
    val calendarRepository = CalendarRepository(database)
    val contentResolver: ContentResolver = context.applicationContext.contentResolver
}

class WorkLedgerApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
