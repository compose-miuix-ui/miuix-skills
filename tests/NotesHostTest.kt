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
        onNodeWithText("Open note 42").performClick()
        onNodeWithText("Show attachments").performClick()
        onNodeWithText("Open attachment 42").performClick()
        onNodeWithText("Attachment 42 · Back to note").performClick().assertDoesNotExist()
        onNodeWithText("Open attachment 42").assertIsDisplayed()
        onNodeWithText("Note 42 · Back to list").performClick()
        onNodeWithText("Open note 42").assertIsDisplayed()
    }

    @Test
    fun tabsKeepSeparateHistoryAndExpansionForTheSameNote() = runComposeUiTest {
        var tab by mutableStateOf(NotesTab.All)
        setContent { SettingsTheme(Settings()) { NotesHost(fullScreen = false, tab = tab) } }
        onNodeWithText("Open note 42").performClick()
        onNodeWithText("Show attachments").performClick()
        runOnIdle { tab = NotesTab.Favorites }
        onNodeWithText("Open note 42").performClick()
        onNodeWithText("Show attachments").assertIsDisplayed()
        runOnIdle { tab = NotesTab.All }
        onNodeWithText("Open attachment 42").assertIsDisplayed()
        onNodeWithText("Note 42 · Back to list").performClick()
        runOnIdle { tab = NotesTab.Favorites }
        onNodeWithText("Show attachments").assertIsDisplayed()
        runOnIdle { tab = NotesTab.All }
        onNodeWithText("Open note 42").assertIsDisplayed()
    }

    @Test
    fun outgoingPageCannotPopItsParentOrOpenAnOrphanAttachment() = runComposeUiTest {
        setContent { SettingsTheme(Settings()) { NotesHost(fullScreen = false) } }
        onNodeWithText("Open note 42").performClick()
        onNodeWithText("Show attachments").performClick()
        onNodeWithText("Open attachment 42").performClick()
        onNodeWithText("Attachment 42 · Back to note").performSemanticsAction(SemanticsActions.OnClick) { back ->
            assertTrue(back())
            assertTrue(back())
        }
        onNodeWithText("Open attachment 42").assertIsDisplayed()

        mainClock.autoAdvance = false
        onNodeWithText("Note 42 · Back to list").performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(48)
        onNodeWithText("Open attachment 42").performSemanticsAction(SemanticsActions.OnClick)
        mainClock.autoAdvance = true
        onNodeWithText("Attachment 42 · Back to note").assertDoesNotExist()
        onNodeWithText("Open note 42").assertIsDisplayed()
    }

    @Test
    fun switchingTabsDuringExitDoesNotReviveThePoppedNote() = runComposeUiTest {
        var tab by mutableStateOf(NotesTab.All)
        setContent { SettingsTheme(Settings()) { NotesHost(fullScreen = false, tab = tab) } }
        onNodeWithText("Open note 42").performClick()
        onNodeWithText("Show attachments").performClick()
        onNodeWithText("Open attachment 42").assertIsDisplayed()
        mainClock.autoAdvance = false
        onNodeWithText("Note 42 · Back to list").performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(48)
        onNodeWithText("Open attachment 42").assertExists()
        runOnIdle { tab = NotesTab.Favorites }
        mainClock.autoAdvance = true
        onNodeWithText("Open attachment 42").assertDoesNotExist()
        runOnIdle { tab = NotesTab.All }
        onNodeWithText("Open note 42").performClick()
        onNodeWithText("Show attachments").assertIsDisplayed()
        onNodeWithText("Open attachment 42").assertDoesNotExist()
    }

    @Test
    fun shortSwipeSpringsBackThenLongSwipeReturnsToList() = runComposeUiTest {
        setContent { SettingsTheme(Settings()) { NotesHost(fullScreen = false) } }
        onNodeWithText("Open note 42").performClick()
        val detail = onNodeWithText("Note 42 · Back to list")
        val start = detail.getUnclippedBoundsInRoot()
        onRoot().performTouchInput {
            down(Offset(width * 0.05f, centerY))
            repeat(6) { moveBy(Offset(width * 0.05f, 0f)) }
            // Pause before releasing so a fling cannot commit the gesture.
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
        onNodeWithText("Open note 42").assertIsDisplayed()
    }
}
