package demo.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.utils.PagerInterceptionMode
import top.yukonga.miuix.kmp.utils.overScrollVertical
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class TabPagerTest {
    private val lists = List(2) { LazyListState() }
    private val pager = PagerState { lists.size }
    private var mode by mutableStateOf(PagerInterceptionMode.CrossAxis)
    private var swipeEnabled by mutableStateOf(true)
    private var rebound = 0f

    private fun ComposeUiTest.showTabs() {
        setContent {
            TabPager(pager, Modifier.size(360.dp, 480.dp).testTag("tabs"), mode, swipeEnabled) { page ->
                val observe = remember(page) { { offset: Float -> if (page == 0) rebound = offset } }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().overScrollVertical(onOffsetChanged = observe),
                    state = lists[page],
                    overscrollEffect = null,
                ) {
                    items(60) { Box(Modifier.fillMaxWidth().height(56.dp)) }
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.assertAligned(page: Int) = runOnIdle {
        assertEquals(page, pager.settledPage)
        assertEquals(0f, pager.currentPageOffsetFraction, 0.001f)
    }

    @Test
    fun changingGestureModeKeepsThePageAndBlockingNavigationStopsBothInputs() = runComposeUiTest {
        var crossAxis by mutableStateOf(true)
        var canNavigate by mutableStateOf(true)
        setContent {
            SettingsTheme(Settings()) {
                TabPagerHost(
                    inbox = listOf("New message"),
                    archive = listOf("Saved message"),
                    modifier = Modifier.size(360.dp, 480.dp).testTag("mail"),
                    crossAxisEnabled = crossAxis,
                    navigationEnabled = canNavigate,
                )
            }
        }
        val mail = onNodeWithTag("mail")
        val inbox = onNodeWithText("New message")
        val archive = onNodeWithText("Saved message")
        onNodeWithText("Archive").performClick()
        archive.assertIsDisplayed()
        for (enabled in listOf(true, false)) {
            runOnIdle { crossAxis = enabled }
            archive.assertIsDisplayed()
            runOnIdle { canNavigate = false }
            onNodeWithText("Inbox").performClick()
            archive.assertIsDisplayed()
            mail.performTouchInput { swipeRight() }
            archive.assertIsDisplayed()
            runOnIdle { canNavigate = true }
            mail.performTouchInput { swipeRight() }
            inbox.assertIsDisplayed()
            onNodeWithText("Archive").performClick()
            archive.assertIsDisplayed()
        }
    }

    @Test
    fun firstVerticalDragScrollsTheIncomingListDuringTheSnap() = runComposeUiTest {
        showTabs()
        val tabs = onNodeWithTag("tabs")
        mainClock.autoAdvance = false
        tabs.performTouchInput { swipe(Offset(width * .9f, centerY), Offset(width * .25f, centerY), 200) }
        mainClock.advanceTimeBy(32)
        waitForIdle()
        assertTrue(pager.isScrollInProgress && pager.currentPage == 1 && pager.currentPageOffsetFraction < 0f)
        tabs.performTouchInput {
            down(Offset(width * .8f, height * .75f))
            repeat(4) { moveBy(Offset(0f, -height * .08f), delayMillis = 16) }
        }
        mainClock.advanceTimeByFrame()
        waitForIdle()
        assertTrue(lists[1].firstVisibleItemIndex > 0 || lists[1].firstVisibleItemScrollOffset > 0)
        assertEquals(0, lists[0].firstVisibleItemScrollOffset)
        tabs.performTouchInput { up() }
        mainClock.autoAdvance = true
        assertAligned(1)
    }

    @Test
    fun horizontalSwipeTakesOverDuringVerticalFling() = runComposeUiTest {
        showTabs()
        val tabs = onNodeWithTag("tabs")
        mainClock.autoAdvance = false
        tabs.performTouchInput { swipeUp() }
        mainClock.advanceTimeByFrame()
        waitForIdle()
        assertTrue(lists[0].isScrollInProgress)
        tabs.performTouchInput { swipeLeft() }
        mainClock.autoAdvance = true
        assertAligned(1)
    }

    @Test
    fun horizontalSwipeTakesOverDuringVerticalRebound() = runComposeUiTest {
        showTabs()
        val tabs = onNodeWithTag("tabs")
        mainClock.autoAdvance = false
        tabs.performTouchInput { swipeDown() }
        mainClock.advanceTimeByFrame()
        waitForIdle()
        assertTrue(rebound != 0f)
        tabs.performTouchInput { swipeLeft() }
        mainClock.autoAdvance = true
        assertAligned(1)
    }

    @Test
    fun blockingInputMidSnapRealignsAndRestoresBothModes() = runComposeUiTest {
        showTabs()
        val tabs = onNodeWithTag("tabs")
        for (choice in listOf(PagerInterceptionMode.CrossAxis, PagerInterceptionMode.Native)) {
            runOnIdle { mode = choice }
            waitForIdle()
            mainClock.autoAdvance = false
            tabs.performTouchInput { swipe(Offset(width * .85f, centerY), Offset(width * .6f, centerY), 240) }
            mainClock.advanceTimeBy(32)
            runOnIdle {
                assertTrue(pager.isScrollInProgress && pager.currentPageOffsetFraction > 0f)
                swipeEnabled = false
            }
            mainClock.autoAdvance = true
            assertAligned(0)
            tabs.performTouchInput { swipeLeft() }
            assertAligned(0)
            runOnIdle { swipeEnabled = true }
            tabs.performTouchInput { swipeLeft() }
            assertAligned(1)
            tabs.performTouchInput { swipeRight() }
            assertAligned(0)
        }
    }

    @Test
    fun crossAxisStillExposesAccessibilityPaging() = runComposeUiTest {
        showTabs()
        val tabs = onNodeWithTag("tabs")
        tabs.performSemanticsAction(SemanticsActions.PageRight) { assertTrue(it()) }
        assertAligned(1)
        tabs.performSemanticsAction(SemanticsActions.PageLeft) { assertTrue(it()) }
        assertAligned(0)
    }
}
