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
        onNode(hasText("Profile") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        val row = onNode(hasText("Display name") and hasClickAction())
        row.performClick()
        val field = onNode(hasSetTextAction())
        field.performTextReplacement("  Rain  ")
        runOnIdle { style = SettingsStyle.OS4 }
        field.assertIsFocused().assertTextContains("  Rain  ")
        onNodeWithText("Save").performSemanticsAction(SemanticsActions.OnClick)
        row.assertIsFocused().assertTextContains("Rain")
        runOnIdle { style = SettingsStyle.OS3 }
        row.assertTextContains("Rain").performClick()
        field.performTextReplacement("Discarded")
        mainClock.autoAdvance = false
        onNodeWithText("Cancel").performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(48)
        runOnIdle { style = SettingsStyle.OS4 }
        mainClock.autoAdvance = true
        field.assertDoesNotExist()
        row.assertTextContains("Rain").performClick()
        field.assertIsFocused().assertTextContains("Rain")
        assertEquals(listOf("Rain"), names)
    }

    @Test
    fun switchingStylesDoesNotResetCollapsedHeaderOrPreferences() = runComposeUiTest {
        var style by mutableStateOf(SettingsStyle.OS4)
        var value by mutableStateOf(Settings(blurEnabled = false))
        setContent {
            DualStyle(value, { edit -> value = edit(value) }, style, Modifier.size(390.dp, 720.dp), WindowInsets(0))
        }
        onNodeWithText("Smooth corners").performSemanticsAction(SemanticsActions.OnClick)
        val heading = onNodeWithText("Appearance")
        val expanded = heading.getUnclippedBoundsInRoot().top
        onNode(hasScrollToIndexAction()).performTouchInput { swipeUp(startY = centerY, endY = centerY - 160f) }
        val collapsed = heading.getUnclippedBoundsInRoot().top
        assertTrue(collapsed < expanded)
        runOnIdle { style = SettingsStyle.OS3 }
        onNode(isToggleable() and hasAnyAncestor(hasText("Smooth corners"))).assertIsOff()
        runOnIdle { style = SettingsStyle.OS4 }
        assertEquals(collapsed, heading.getUnclippedBoundsInRoot().top)
    }
}
