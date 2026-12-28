package demo.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class NotesHostTest {
    @Test
    fun sameNumberedAttachmentReturnsToExpandedNote() = runComposeUiTest {
        setContent { SettingsTheme(Settings()) { NotesHost(fullScreen = false) } }
        onNodeWithText("打开笔记 42").performClick()
        onNodeWithText("展开附件").performClick()
        onNodeWithText("打开附件 42").performClick()
        onNodeWithText("附件 42 · 返回笔记").performClick().assertDoesNotExist()
        onNodeWithText("打开附件 42").assertIsDisplayed()
        onNodeWithText("笔记 42 · 返回列表").performClick()
        onNodeWithText("打开笔记 42").assertIsDisplayed()
    }

    @Test
    fun tabsKeepSeparateHistoryAndExpansionForTheSameNote() = runComposeUiTest {
        var tab by mutableStateOf(NotesTab.All)
        setContent { SettingsTheme(Settings()) { NotesHost(fullScreen = false, tab = tab) } }
        onNodeWithText("打开笔记 42").performClick()
        onNodeWithText("展开附件").performClick()
        runOnIdle { tab = NotesTab.Favorites }
        onNodeWithText("打开笔记 42").performClick()
        onNodeWithText("展开附件").assertIsDisplayed()
        runOnIdle { tab = NotesTab.All }
        onNodeWithText("打开附件 42").assertIsDisplayed()
        onNodeWithText("笔记 42 · 返回列表").performClick()
        runOnIdle { tab = NotesTab.Favorites }
        onNodeWithText("展开附件").assertIsDisplayed()
        runOnIdle { tab = NotesTab.All }
        onNodeWithText("打开笔记 42").assertIsDisplayed()
    }

    @Test
    fun outgoingPageCannotPopItsParentOrOpenAnOrphanAttachment() = runComposeUiTest {
        setContent { SettingsTheme(Settings()) { NotesHost(fullScreen = false) } }
        onNodeWithText("打开笔记 42").performClick()
        onNodeWithText("展开附件").performClick()
        onNodeWithText("打开附件 42").performClick()
        onNodeWithText("附件 42 · 返回笔记").performSemanticsAction(SemanticsActions.OnClick) { back ->
            assertTrue(back())
            assertTrue(back())
        }
        onNodeWithText("打开附件 42").assertIsDisplayed()

        mainClock.autoAdvance = false
        onNodeWithText("笔记 42 · 返回列表").performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(48)
        onNodeWithText("打开附件 42").performSemanticsAction(SemanticsActions.OnClick)
        mainClock.autoAdvance = true
        onNodeWithText("附件 42 · 返回笔记").assertDoesNotExist()
        onNodeWithText("打开笔记 42").assertIsDisplayed()
    }

    @Test
    fun switchingTabsDuringExitDoesNotReviveThePoppedNote() = runComposeUiTest {
        var tab by mutableStateOf(NotesTab.All)
        setContent { SettingsTheme(Settings()) { NotesHost(fullScreen = false, tab = tab) } }
        onNodeWithText("打开笔记 42").performClick()
        onNodeWithText("展开附件").performClick()
        onNodeWithText("打开附件 42").assertIsDisplayed()
        mainClock.autoAdvance = false
        onNodeWithText("笔记 42 · 返回列表").performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(48)
        onNodeWithText("打开附件 42").assertExists()
        runOnIdle { tab = NotesTab.Favorites }
        mainClock.autoAdvance = true
        onNodeWithText("打开附件 42").assertDoesNotExist()
        runOnIdle { tab = NotesTab.All }
        onNodeWithText("打开笔记 42").performClick()
        onNodeWithText("展开附件").assertIsDisplayed()
        onNodeWithText("打开附件 42").assertDoesNotExist()
    }

    @Test
    fun shortSwipeSpringsBackThenLongSwipeReturnsToList() = runComposeUiTest {
        setContent { SettingsTheme(Settings()) { NotesHost(fullScreen = false) } }
        onNodeWithText("打开笔记 42").performClick()
        val detail = onNodeWithText("笔记 42 · 返回列表")
        val start = detail.getUnclippedBoundsInRoot()
        onRoot().performTouchInput {
            down(Offset(width * 0.05f, centerY))
            repeat(6) { moveBy(Offset(width * 0.05f, 0f)) }
            // 停住再松手，避免快甩触发提交。
            repeat(5) { moveBy(Offset.Zero, delayMillis = 100) }
        }
        assertTrue(detail.getUnclippedBoundsInRoot().left > start.left)
        onRoot().performTouchInput { up() }
        assertEquals(start, detail.getUnclippedBoundsInRoot())
        onRoot().performTouchInput {
            down(Offset(width * 0.05f, centerY))
            repeat(6) { moveBy(Offset(width * 0.12f, 0f)) }
            up()
        }
        detail.assertDoesNotExist()
        onNodeWithText("打开笔记 42").assertIsDisplayed()
    }
}
