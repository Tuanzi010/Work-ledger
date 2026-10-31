package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlertDialogResponsiveTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun confirmsAtThreeTwentyDpAndTwoHundredPercentFontWithoutClipping() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = density.density,
                    fontScale = 2f,
                ),
            ) {
                WorkLedgerTheme {
                    IosAlertDialog(
                        title = "删除这天的记录？",
                        message = "10月30日的工时和备注会一起删除，删除后可在底部消息里撤销",
                        confirmLabel = "删除",
                        destructive = true,
                        onConfirm = {},
                        onDismiss = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val card = composeRule.onNodeWithTag("ledger_alert_dialog")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        val maximumWidth = with(composeRule.density) { 280.dp.roundToPx() }
        val minimumTouchTarget = with(composeRule.density) {
            48.dp.roundToPx()
        }
        assertTrue(card.size.width <= maximumWidth)
        composeRule.onNodeWithText("删除这天的记录？").assertIsDisplayed()
        composeRule.onNodeWithText(
            "10月30日的工时和备注会一起删除，删除后可在底部消息里撤销",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("ledger_alert_confirm")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .let { confirm ->
                assertTrue(confirm.size.height >= minimumTouchTarget)
            }
        captureLatestDialog("alert-320dp-200pct.png")
    }

    private fun captureLatestDialog(fileName: String) {
        composeRule.waitForIdle()
        val screenshotDir = File("build/screenshots").apply { mkdirs() }
        val dialog = requireNotNull(ShadowDialog.getLatestDialog())
        val decorView = requireNotNull(dialog.window).decorView
        val bitmap = Bitmap.createBitmap(
            decorView.width,
            decorView.height,
            Bitmap.Config.ARGB_8888,
        )
        composeRule.runOnIdle {
            decorView.draw(Canvas(bitmap))
        }
        FileOutputStream(File(screenshotDir, fileName)).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
    }
}
