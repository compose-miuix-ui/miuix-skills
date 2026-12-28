package demo.settings

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DualStyleTest {
    @Test
    fun switchingDuringEditingRetainsTheTabAndDraftAndCommitsOnce() = runComposeUiTest {
        var style by mutableStateOf(SettingsStyle.OS3)
        var value by mutableStateOf(Settings(blurEnabled = false))
        val names = mutableListOf<String>()
        setContent {
            DualStyle(value, { edit -> value = edit(value); names.add(value.name) }, style, Modifier.size(390.dp, 720.dp))
        }
        onNode(hasText("资料") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        val row = onNode(hasText("显示名称") and hasClickAction())
        row.performClick()
        val field = onNode(hasSetTextAction())
        field.performTextReplacement("  春雨  ")
        runOnIdle { style = SettingsStyle.OS4 }
        field.assertIsFocused().assertTextContains("  春雨  ")
        onNodeWithText("保存").performSemanticsAction(SemanticsActions.OnClick)
        row.assertIsFocused().assertTextContains("春雨")
        runOnIdle { style = SettingsStyle.OS3 }
        row.assertTextContains("春雨").performClick()
        field.performTextReplacement("放弃")
        mainClock.autoAdvance = false
        onNodeWithText("取消").performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(48)
        runOnIdle { style = SettingsStyle.OS4 }
        mainClock.autoAdvance = true
        field.assertDoesNotExist()
        row.assertTextContains("春雨").performClick()
        field.assertIsFocused().assertTextContains("春雨")
        assertEquals(listOf("春雨"), names)
    }

    @Test
    fun switchingStylesDoesNotResetCollapsedHeaderOrPreferences() = runComposeUiTest {
        var style by mutableStateOf(SettingsStyle.OS4)
        var value by mutableStateOf(Settings(blurEnabled = false))
        setContent {
            DualStyle(value, { edit -> value = edit(value) }, style, Modifier.size(390.dp, 720.dp), WindowInsets(0))
        }
        onNodeWithText("平滑圆角").performSemanticsAction(SemanticsActions.OnClick)
        val heading = onNodeWithText("外观")
        val expanded = heading.getUnclippedBoundsInRoot().top
        onNode(hasScrollToIndexAction()).performTouchInput { swipeUp(startY = centerY, endY = centerY - 160f) }
        val collapsed = heading.getUnclippedBoundsInRoot().top
        assertTrue(collapsed < expanded)
        runOnIdle { style = SettingsStyle.OS3 }
        onNode(isToggleable() and hasAnyAncestor(hasText("平滑圆角"))).assertIsOff()
        runOnIdle { style = SettingsStyle.OS4 }
        assertEquals(collapsed, heading.getUnclippedBoundsInRoot().top)
    }
}
