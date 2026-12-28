package demo.settings

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import top.yukonga.miuix.kmp.preference.ArrowPreference
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class GlassSearchTest {
    private val appearance = listOf(SearchItem("corners", "平滑圆角"), SearchItem("blur", "背景模糊"))

    @Test
    fun dismissedQueryCanBeRestoredWithoutFilteringTheNextSession() = runComposeUiTest {
        var result = ""
        setContent {
            SettingsTheme(Settings()) {
                GlassSearch(appearance, blurActive = false, onResult = { result = it })
            }
        }
        val entry = onNodeWithText("搜索设置")
        val input = onNode(hasSetTextAction())
        entry.performClick()
        input.performTextReplacement("圆角")
        onNodeWithText("平滑圆角").assertIsDisplayed()
        onRoot().performKeyInput { pressKey(Key.Escape) }
        input.assertDoesNotExist()
        entry.assertIsFocused().performClick()
        onNodeWithText("平滑圆角").assertDoesNotExist()
        onNodeWithText("恢复上次搜索").performClick()
        input.assertTextContains("圆角")
        onNodeWithText("背景模糊").assertDoesNotExist()
        onNodeWithText("平滑圆角").performClick()
        input.assertDoesNotExist()
        assertEquals("corners", result)
    }

    @Test
    fun searchOwnsFocusSemanticsAndTouchUntilDismissal() = runComposeUiTest {
        val opened = mutableListOf<String>()
        setContent {
            SettingsTheme(Settings()) {
                GlassSearch(appearance, blurActive = false, onResult = { opened.add(it) })
            }
        }
        val row = onNodeWithText("背景模糊")
        val position = row.fetchSemanticsNode().boundsInRoot.center
        val entry = onNodeWithText("搜索设置")
        entry.performClick()
        onNode(hasSetTextAction()).assertIsFocused()
        entry.assertDoesNotExist()
        row.assertDoesNotExist()
        onRoot().performTouchInput { click(position) }
        repeat(4) {
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onAllNodes(isFocused()).assertCountEquals(1)
        }
        onRoot().performKeyInput { pressKey(Key.Escape) }
        entry.assertIsFocused()
        assertEquals(emptyList(), opened)
        row.performClick()
        assertEquals(listOf("blur"), opened)
    }

    @Test
    fun reopeningFromTheKeyboardDuringExitKeepsTheNewInputAndFocus() = runComposeUiTest {
        setContent {
            SettingsTheme(Settings()) {
                GlassSearch(appearance, blurActive = false, onResult = { error("Unexpected result: $it") })
            }
        }
        val entry = onNodeWithText("搜索设置")
        val input = onNode(hasSetTextAction())
        entry.performClick()
        input.performTextReplacement("圆角")
        mainClock.autoAdvance = false
        onRoot().performKeyInput { pressKey(Key.Escape) }
        mainClock.advanceTimeBy(80)
        entry.assertIsFocused()
        onRoot().performKeyInput { pressKey(Key.Enter) }
        mainClock.advanceTimeBy(80)
        input.assertIsFocused()
        onNodeWithText("恢复上次搜索").assertTextContains("圆角")
        input.performTextReplacement("模糊")
        mainClock.autoAdvance = true
        input.assertIsFocused().assertTextContains("模糊")
        onNodeWithText("背景模糊").assertIsDisplayed()
        onNodeWithText("平滑圆角").assertDoesNotExist()
    }

    @Test
    fun sameTitleOpensTheChosenIdAndOnlyHistoryReturnsFromDetails() = runComposeUiTest {
        val entries = listOf(SearchItem("home", "通知", "个人资料"), SearchItem("work", "通知", "工作资料"))
        var detail by mutableStateOf<String?>(null)
        setContent {
            SettingsTheme(Settings()) {
                val pages = rememberSaveableStateHolder()
                if (detail == null) {
                    pages.SaveableStateProvider("settings") {
                        GlassSearch(entries, blurActive = false, onResult = { detail = it })
                    }
                } else {
                    val back = remember { FocusRequester() }
                    ArrowPreference("返回设置", modifier = Modifier.focusRequester(back), onClick = { detail = null })
                    LaunchedEffect(Unit) { back.requestFocus() }
                }
            }
        }
        val entry = onNodeWithText("搜索设置")
        val input = onNode(hasSetTextAction())
        entry.performClick()
        input.performTextReplacement("通")
        onAllNodesWithText("通知").assertCountEquals(2)
        onNodeWithText("工作资料").performClick()
        onNodeWithText("返回设置").assertIsFocused()
        runOnIdle { assertEquals("work", detail) }
        onRoot().performKeyInput { pressKey(Key.Enter) }
        input.assertDoesNotExist()
        entry.performClick()
        onAllNodesWithText("通知").assertCountEquals(0)
        onNodeWithText("恢复上次搜索").assertTextContains("通").performClick()
        input.assertTextContains("通").performTextReplacement("个人")
        onNodeWithText("个人资料").assertIsDisplayed()
        onNodeWithText("工作资料").assertDoesNotExist()
    }
}
