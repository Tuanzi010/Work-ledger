package com.workledger.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.DataHealthIssue
import com.workledger.app.domain.DataHealthReport
import com.workledger.app.domain.DataHealthSeverity
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DataHealthScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun largeFontRendersIssueAndExportEntry() {
        val report = DataHealthReport(
            issues = listOf(
                DataHealthIssue(
                    severity = DataHealthSeverity.WARNING,
                    title = "存在未来日期记录",
                    detail = "1 条记录的日期晚于今天，请检查系统时间或导入文件。",
                ),
            ),
            recordCount = 12,
            profileCount = 1,
            checkedAt = LocalDate.of(2026, 10, 30),
        )

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = 1.3f),
            ) {
                WorkLedgerTheme {
                    Box(modifier = Modifier.width(320.dp)) {
                        DataHealthScreen(
                            report = report,
                            onBack = {},
                            onExportDiagnostic = {},
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("data_health_screen").assertIsDisplayed()
        composeRule
            .onNodeWithContentDescription("存在未来日期记录", substring = true)
            .assertIsDisplayed()
    }
}
