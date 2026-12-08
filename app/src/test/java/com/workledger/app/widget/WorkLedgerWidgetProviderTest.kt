package com.workledger.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.workledger.app.R
import com.workledger.app.domain.WidgetSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WorkLedgerWidgetProviderTest {
    @Test
    fun lockedSnapshotHidesEveryWorkAndIncomeNumber() {
        val locked = WidgetSnapshot.locked("夜班兼职")

        assertEquals("夜班兼职", locked.profileName)
        assertEquals("已锁定", locked.todayStatus)
        assertEquals("解锁后查看工时", locked.weekSummary)
        assertEquals("轻触解锁", locked.hint)
        // 目标进度条和标签必须为空，否则桌面仍然会泄露完成度。
        assertEquals(null, locked.targetLabel)
        assertEquals(0, locked.targetProgress)
    }

    @Test
    fun lockedSnapshotRendersWithoutProgressBar() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val view = WorkLedgerWidgetProvider()
            .buildRemoteViews(context, WidgetSnapshot.locked("我的工作"))
            .apply(context, FrameLayout(context))

        assertEquals(
            "已锁定",
            view.findViewById<TextView>(R.id.widget_today_status).text.toString(),
        )
        assertEquals(
            View.GONE,
            view.findViewById<ProgressBar>(R.id.widget_target_progress).visibility,
        )
    }

    @Test
    fun remoteViewsBindTodayWeekAndQuickRecordLabels() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val snapshot = WidgetSnapshot(
            profileName = "夜班兼职",
            todayStatus = "今天 8.5h",
            weekSummary = "本周 32h · 出勤 4 天",
            hint = "已记录，轻触查看或修改",
            targetLabel = "本月 12h / 32h · 38%",
            targetProgress = 38,
        )

        val view = WorkLedgerWidgetProvider()
            .buildRemoteViews(context, snapshot)
            .apply(context, FrameLayout(context))

        assertEquals(
            "夜班兼职",
            view.findViewById<TextView>(R.id.widget_profile).text.toString(),
        )
        assertEquals(
            "今天 8.5h",
            view.findViewById<TextView>(R.id.widget_today_status).text.toString(),
        )
        assertEquals(
            "本周 32h · 出勤 4 天",
            view.findViewById<TextView>(R.id.widget_week_summary).text.toString(),
        )
        assertEquals(
            "＋ 记一笔",
            view.findViewById<TextView>(R.id.widget_quick_record).text.toString(),
        )
        assertEquals(
            "本月 12h / 32h · 38%",
            view.findViewById<TextView>(R.id.widget_hint).text.toString(),
        )
        val progress = view.findViewById<ProgressBar>(R.id.widget_target_progress)
        assertEquals(View.VISIBLE, progress.visibility)
        assertEquals(38, progress.progress)

        savePreview(context, view)
    }

    private fun savePreview(context: Context, view: View) {
        val density = context.resources.displayMetrics.density
        val width = (360 * density).toInt()
        val height = (160 * density).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val screenshotDir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(screenshotDir, "ledger-widget.png")).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
    }
}
