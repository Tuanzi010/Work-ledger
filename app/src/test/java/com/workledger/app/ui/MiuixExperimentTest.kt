package com.workledger.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MiuixExperimentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun adaptersKeepHoistedStateWhenTheExperimentIsSwitched() {
        var experiment by mutableStateOf(false)
        var switchChecked by mutableStateOf(false)
        var checkboxChecked by mutableStateOf(false)
        var input by mutableStateOf("")
        var selected by mutableStateOf("A")

        composeRule.setContent {
            WorkLedgerTheme {
                MiuixExperimentRoot(enabled = experiment) {
                    Column {
                        Text(
                            text = if (LocalMiuixExperimentEnabled.current) {
                                "miuix"
                            } else {
                                "material"
                            },
                            modifier = Modifier.testTag("adapter_mode"),
                        )
                        LedgerSwitch(
                            checked = switchChecked,
                            onCheckedChange = { switchChecked = it },
                            modifier = Modifier.testTag("adapter_switch"),
                        )
                        LedgerCheckbox(
                            checked = checkboxChecked,
                            onCheckedChange = { checkboxChecked = it },
                            modifier = Modifier.testTag("adapter_checkbox"),
                        )
                        LedgerTextField(
                            value = input,
                            onValueChange = { input = it },
                            modifier = Modifier.testTag("adapter_input"),
                            label = "输入",
                        )
                        LedgerSearchField(
                            query = input,
                            onQueryChange = { input = it },
                            modifier = Modifier.testTag("adapter_search"),
                            placeholder = "搜索",
                        )
                        LedgerDropdownField(
                            selected = selected,
                            options = listOf("A", "B"),
                            optionLabel = { it },
                            onSelected = { selected = it },
                            modifier = Modifier.testTag("adapter_dropdown"),
                            label = "选项",
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("adapter_mode").assertTextContains("material")
        composeRule.onNodeWithTag("adapter_switch").assertIsOff().performClick()
        composeRule.onNodeWithTag("adapter_checkbox").assertIsOff().performClick()
        composeRule.onNodeWithTag("adapter_input").performTextInput("abc")
        composeRule.onNodeWithTag("adapter_dropdown").performClick()
        composeRule.onNodeWithText("B").performClick()

        composeRule.runOnIdle { experiment = true }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("adapter_mode").assertTextContains("miuix")
        composeRule.onNodeWithTag("adapter_switch").assertIsOn()
        composeRule.onNodeWithTag("adapter_checkbox").assertIsOn()
        composeRule.onNodeWithTag("adapter_input").assertTextContains("abc")
        composeRule.onNodeWithTag("adapter_search").assertIsDisplayed()
        composeRule.onNodeWithText("B").assertIsDisplayed()
        assertEquals("B", selected)
    }

    @Test
    fun narrowFieldsKeepWeightedLabelsReadableInBothRenderers() {
        var experiment by mutableStateOf(false)

        composeRule.setContent {
            WorkLedgerTheme {
                MiuixExperimentRoot(enabled = experiment) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("narrow_field_label"),
                        ) {
                            Text("起始日")
                            Text("发薪月的第一天")
                        }
                        Column {
                            LedgerTextField(
                                value = "26",
                                onValueChange = {},
                                modifier = Modifier
                                    .width(96.dp)
                                    .testTag("narrow_adapter_input"),
                                suffixText = "日",
                            )
                            LedgerDropdownField(
                                selected = "每月",
                                options = listOf("每月", "每周"),
                                optionLabel = { it },
                                onSelected = {},
                                modifier = Modifier
                                    .width(96.dp)
                                    .testTag("narrow_adapter_dropdown"),
                            )
                        }
                    }
                }
            }
        }

        assertNarrowFieldRow()
        composeRule.runOnIdle { experiment = true }
        composeRule.waitForIdle()
        assertNarrowFieldRow()
    }

    @Test
    fun miuixPlaceholderDisappearsWhenTheFieldHasAValue() {
        var value by mutableStateOf("")

        composeRule.setContent {
            WorkLedgerTheme {
                MiuixExperimentRoot(enabled = true) {
                    LedgerTextField(
                        value = value,
                        onValueChange = { value = it },
                        modifier = Modifier.testTag("placeholder_input"),
                        placeholder = "例如 300",
                        prefixText = "¥",
                    )
                }
            }
        }

        composeRule.onNodeWithText("例如 300").assertIsDisplayed()
        composeRule.runOnIdle { value = "300" }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("例如 300").assertDoesNotExist()
        composeRule.onNodeWithText("300").assertIsDisplayed()
    }

    @Test
    fun fullWidthAdaptersFillTheParentInBothRenderers() {
        var experiment by mutableStateOf(false)

        composeRule.setContent {
            WorkLedgerTheme {
                MiuixExperimentRoot(enabled = experiment) {
                    Column(
                        modifier = Modifier
                            .width(320.dp)
                            .testTag("adapter_width_parent"),
                    ) {
                        LedgerTextField(
                            value = "160",
                            onValueChange = {},
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("full_width_input"),
                            label = "工时目标",
                            suffixText = "小时 / 周期",
                        )
                        LedgerDropdownField(
                            selected = "每月",
                            options = listOf("每月", "每周"),
                            optionLabel = { it },
                            onSelected = {},
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("full_width_dropdown"),
                            label = "统计周期",
                        )
                    }
                }
            }
        }

        assertFullWidthAdapters()
        composeRule.runOnIdle { experiment = true }
        composeRule.waitForIdle()
        assertFullWidthAdapters()
    }

    private fun assertNarrowFieldRow() {
        val label = composeRule.onNodeWithTag("narrow_field_label")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        val input = composeRule.onNodeWithTag("narrow_adapter_input")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        val dropdown = composeRule.onNodeWithTag("narrow_adapter_dropdown")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        val density = composeRule.density
        val minimumLabelWidth = with(density) { 120.dp.roundToPx() }
        val expectedFieldWidth = with(density) { 96.dp.toPx() }
        val maximumReadableHeight = with(density) { 100.dp.roundToPx() }

        assertTrue(
            "The weighted label must keep its horizontal space, width=${label.size.width}",
            label.size.width >= minimumLabelWidth,
        )
        assertTrue(
            "The label must not wrap one character per line, height=${label.size.height}",
            label.size.height < maximumReadableHeight,
        )
        listOf(input, dropdown).forEach { field ->
            assertTrue(
                "The adapted field must keep the 96dp caller width, width=${field.size.width}",
                kotlin.math.abs(field.size.width - expectedFieldWidth) <= density.density,
            )
        }
    }

    private fun assertFullWidthAdapters() {
        val parent = composeRule.onNodeWithTag("adapter_width_parent")
            .fetchSemanticsNode()
        listOf("full_width_input", "full_width_dropdown").forEach { tag ->
            val field = composeRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .fetchSemanticsNode()
            assertTrue(
                "$tag should fill the 320dp parent, width=${field.size.width}",
                kotlin.math.abs(field.size.width - parent.size.width) <= 1,
            )
        }
    }
}
