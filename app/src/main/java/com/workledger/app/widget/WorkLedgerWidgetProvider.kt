package com.workledger.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.workledger.app.MainActivity
import com.workledger.app.R
import com.workledger.app.data.AppLockRepository
import com.workledger.app.data.AppDatabase
import com.workledger.app.data.SettingsRepository
import com.workledger.app.data.WorkProfileEntity
import com.workledger.app.data.WorkDayEntity
import com.workledger.app.data.toDomain
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.WidgetSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

class WorkLedgerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            try {
                val snapshot = loadSnapshot(context)
                appWidgetIds.forEach { widgetId ->
                    appWidgetManager.updateAppWidget(
                        widgetId,
                        buildRemoteViews(context, snapshot),
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, WorkLedgerWidgetProvider::class.java),
            )
            if (ids.isNotEmpty()) onUpdate(context, manager, ids)
        } else {
            super.onReceive(context, intent)
        }
    }

    internal fun buildRemoteViews(
        context: Context,
        snapshot: WidgetSnapshot,
    ): RemoteViews = RemoteViews(context.packageName, R.layout.widget_work_ledger).apply {
        setTextViewText(R.id.widget_profile, snapshot.profileName)
        setTextViewText(R.id.widget_today_status, snapshot.todayStatus)
        setTextViewText(R.id.widget_week_summary, snapshot.weekSummary)
        setTextViewText(R.id.widget_hint, snapshot.targetLabel ?: snapshot.hint)
        setViewVisibility(
            R.id.widget_target_progress,
            if (snapshot.targetLabel != null) View.VISIBLE else View.GONE,
        )
        setProgressBar(
            R.id.widget_target_progress,
            100,
            snapshot.targetProgress,
            false,
        )
        setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
        setOnClickPendingIntent(R.id.widget_open, openAppIntent(context))
        setOnClickPendingIntent(
            R.id.widget_quick_record,
            quickRecordIntent(context),
        )
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(
            context,
            REQUEST_OPEN,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun quickRecordIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_QUICK_RECORD, true)
        return PendingIntent.getActivity(
            context,
            REQUEST_QUICK,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val ACTION_REFRESH = "com.workledger.app.action.REFRESH_WIDGET"
        internal const val REQUEST_OPEN = 4500
        internal const val REQUEST_QUICK = 4501

        fun requestUpdate(context: Context) {
            context.sendBroadcast(
                Intent(context, WorkLedgerWidgetProvider::class.java)
                    .setAction(ACTION_REFRESH),
            )
        }

        suspend fun loadSnapshot(context: Context): WidgetSnapshot {
            val settingsRepository = SettingsRepository(context)
            val settings = settingsRepository.settings.first()
            val profileId = settingsRepository.activeProfileId.first()
            val database = AppDatabase.getInstance(context)
            val profile = database.workProfileDao().findById(profileId)
                ?.let(WorkProfileEntity::toDomain)
                ?: WorkProfileEntity(
                    id = profileId,
                    name = "我的工作",
                    colorKey = "BLUE",
                    sortOrder = 0,
                    createdAt = 0,
                    updatedAt = 0,
                ).toDomain()
            // 桌面小组件不受 FLAG_SECURE 保护，开启应用锁时必须自己脱敏，
            // 否则拿到解锁手机的人可以直接从桌面读到工时与目标进度。
            // 读取失败按已锁定处理，避免异常路径退化成明文展示。
            val appLockActive = runCatching {
                AppLockRepository(context).config.first().isActive
            }.getOrDefault(true)
            if (appLockActive) return WidgetSnapshot.locked(profile.name)

            val today = LocalDate.now()
            val weekStart = if (settings.incomeMode == IncomeMode.WEEKLY) {
                settings.payCycleContaining(today).start
            } else {
                today.minusDays(
                    (today.dayOfWeek.value - 1).toLong(),
                )
            }
            val monthStart = today.withDayOfMonth(1)
            val goalStart = settings.goalRangeContaining(today).startDate
            // 阈值档的额度按整个工资周期算，周期起点必须在取数范围内，
            // 否则桌面上的「已用额度」会与 App 内对不上。
            val cycleStart = settings.payCycleContaining(today).start
            val rangeStart = listOf(weekStart, monthStart, goalStart, cycleStart).min()
            val records = database.workDayDao()
                .getBetweenForProfile(
                    profileId = profileId,
                    start = rangeStart.toString(),
                    end = today.toString(),
                )
                .map(WorkDayEntity::toDomain)
            return WidgetSnapshot.build(
                today = today,
                records = records,
                settings = settings,
                profileName = profile.name,
                onboardingComplete = settings.onboardingComplete,
                monthRecords = records,
                cycleRecords = records,
            )
        }
    }
}
