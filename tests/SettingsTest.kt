package demo.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SettingsTest {
    @Test
    fun headerCollapsesOnScrollAndPinsOnlyAcrossTheAspectRatioBoundary() = runComposeUiTest {
        var height by mutableStateOf(720.dp)
        setContent {
            SettingsApp(Settings(blurEnabled = false), {}, Modifier.size(600.dp, height), WindowInsets(0))
        }
        val list = onNode(hasScrollToIndexAction())
        fun firstTitleTop() = onNodeWithText("外观").getUnclippedBoundsInRoot().top
        val expanded = firstTitleTop()
        list.performTouchInput { swipeUp(startY = centerY, endY = centerY - 160f) }
        val collapsed = firstTitleTop()
        assertTrue(collapsed < expanded)
        list.performTouchInput { swipeDown(startY = centerY, endY = centerY + 160f) }
        assertEquals(expanded, firstTitleTop())

        runOnIdle { height = 719.dp }
        assertEquals(collapsed, firstTitleTop())
        list.performTouchInput { swipeDown(startY = centerY, endY = centerY + 160f) }
        assertEquals(collapsed, firstTitleTop())
        runOnIdle { height = 720.dp }
        assertEquals(expanded, firstTitleTop())
    }

    @Test
    fun pullingPastTheTopMovesShortContentAndReturnsToTheSamePlace() = runComposeUiTest {
        setContent { SettingsApp(Settings(), {}, Modifier.size(390.dp, 720.dp), WindowInsets(0)) }
        val list = onNode(hasScrollToIndexAction())
        val heading = onNodeWithText("外观")
        val start = heading.getUnclippedBoundsInRoot()
        val row = onNodeWithText("颜色模式", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(row.left, start.left)
        assertEquals(8.dp, onNodeWithText("颜色模式").getUnclippedBoundsInRoot().top - start.bottom)
        list.performTouchInput {
            down(center)
            moveBy(Offset(0f, 40f))
            moveBy(Offset(0f, 100f))
        }
        assertTrue(heading.getUnclippedBoundsInRoot().top > start.top)
        list.performTouchInput { up() }
        assertEquals(start, heading.getUnclippedBoundsInRoot())
    }

    @Test
    fun insetFormSpacesGroupsButKeepsEachTitleTogetherWithItsCard() = runComposeUiTest {
        setContent {
            SettingsTheme(Settings()) {
                Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    InsetSettingsGroup("安全") { ArrowPreference("设备", onClick = {}) }
                    InsetSettingsGroup("外观") { ArrowPreference("颜色", onClick = {}) }
                }
            }
        }
        val heading = onNodeWithText("外观").getUnclippedBoundsInRoot()
        val label = onNodeWithText("颜色", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(28.dp, heading.left)
        assertEquals(label.left, heading.left)
        assertEquals(8.dp, onNodeWithText("颜色").getUnclippedBoundsInRoot().top - heading.bottom)
        assertEquals(12.dp + 8.dp, heading.top - onNodeWithText("设备").getUnclippedBoundsInRoot().bottom)
    }

    @Test
    fun embeddedBarConsumesOnlyTheRemainingBottomInset() = runComposeUiTest {
        var parentPadding by mutableStateOf(0.dp)
        setContent {
            Box(Modifier.size(390.dp, 720.dp).windowInsetsPadding(WindowInsets(bottom = parentPadding))) {
                SettingsApp(Settings(blurEnabled = false), {}, windowInsets = WindowInsets(bottom = 48.dp))
            }
        }
        val profile = onNode((hasText("资料") or hasContentDescription("资料")) and hasClickAction())
        val start = profile.getUnclippedBoundsInRoot()
        runOnIdle { parentPadding = 20.dp }
        assertEquals(start, profile.getUnclippedBoundsInRoot())
        runOnIdle { parentPadding = 48.dp }
        assertEquals(start, profile.getUnclippedBoundsInRoot())
    }

    @Test
    fun choosingAcrossColorGroupsClosesTheMenuAndPreservesOtherSettings() = runComposeUiTest {
        var value by mutableStateOf(Settings(blurEnabled = false))
        setContent { SettingsApp(value, { edit -> value = edit(value) }, Modifier.size(390.dp, 720.dp)) }
        val picker = onNodeWithText("颜色模式")
        picker.performClick()
        onNodeWithText("动态色 · 浅色").performClick()
        onNodeWithText("深色").assertDoesNotExist()
        runOnIdle { assertEquals(Settings(blurEnabled = false, mode = ColorSchemeMode.MonetLight), value) }
        onNodeWithText("平滑圆角").activate()
        picker.performClick()
        onNodeWithText("深色").performClick()
        onNodeWithText("动态色 · 浅色").assertDoesNotExist()
        runOnIdle { assertEquals(Settings(mode = ColorSchemeMode.Dark, blurEnabled = false, smoothCorners = false), value) }
    }

    @Test
    fun shaderFallbackPreservesIndependentPreferences() = runComposeUiTest {
        val initial = Settings(blurEnabled = true, smoothCorners = true)
        var value by mutableStateOf(initial)
        var supported by mutableStateOf(false)
        setContent {
            SettingsTheme(value) {
                SettingsHost(value, { edit -> value = edit(value) }, Modifier.size(390.dp, 720.dp), WindowInsets(0), supported)
            }
        }

        // Disabled rows lose their click action; the nested switches expose the effective values.
        val blur = onNodeWithText("背景模糊")
        val corners = onNodeWithText("平滑圆角")
        blur.assertHasNoClickAction()
        corners.assertHasNoClickAction()
        onAllNodes(isToggleable()).assertCountEquals(2).assertAll(isNotEnabled() and isOff())
        runOnIdle {
            assertEquals(initial, value)
            supported = true
        }

        fun switchFor(title: String) = onNode(isToggleable() and hasAnyAncestor(hasText(title)))
        val blurSwitch = switchFor("背景模糊")
        val cornerSwitch = switchFor("平滑圆角")
        blurSwitch.assertIsEnabled().assertIsOn()
        cornerSwitch.assertIsEnabled().assertIsOn()
        blur.activate()
        blurSwitch.assertIsOff()
        cornerSwitch.assertIsOn()
        runOnIdle { assertEquals(initial.copy(blurEnabled = false), value) }

        blur.activate()
        corners.activate()
        blurSwitch.assertIsOn()
        cornerSwitch.assertIsOff()
        runOnIdle { assertEquals(initial.copy(smoothCorners = false), value) }
    }

    @Test
    fun nameEditorCyclesFocusDiscardsDraftsAndSavesTrimmedName() = runComposeUiTest {
        var value by mutableStateOf(Settings())
        setContent { SettingsApp(value, { edit -> value = edit(value) }) }
        onNode((hasText("资料") or hasContentDescription("资料")) and hasClickAction()).activate()
        val row = onNode(hasText("显示名称") and hasClickAction())
        val field = onNode(hasSetTextAction())
        val cancel = onNodeWithText("取消")
        val save = onNodeWithText("保存")
        fun tab() = onRoot().performKeyInput { pressKey(Key.Tab) }
        fun backTab() = onRoot().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }

        row.activate()
        field.assertIsFocused().assertTextContains("访客")
        tab()
        cancel.assertIsFocused()
        tab()
        save.assertIsFocused()
        tab()
        field.assertIsFocused()
        backTab()
        save.assertIsFocused()
        onRoot().performKeyInput { pressKey(Key.Escape) }
        field.assertDoesNotExist()
        row.assertIsFocused()

        row.activate()
        field.assertIsFocused().performTextClearance()
        backTab()
        cancel.assertIsFocused()
        tab()
        field.assertIsFocused().performTextReplacement("临时名称")
        field.assertTextContains("临时名称")
        cancel.activate()
        row.assertIsFocused().assertTextContains("访客")
        runOnIdle { assertEquals("访客", value.name) }

        row.activate()
        field.assertIsFocused().assertTextContains("访客").performTextReplacement("  小林  ")
        save.activate()
        field.assertDoesNotExist()
        row.assertIsFocused().assertTextContains("小林")
        runOnIdle { assertEquals("小林", value.name) }
    }

    @Test
    fun windowShapeAndAvailableSpaceHaveSeparateThresholds() = runSkikoComposeUiTest(size = Size(1280f, 1100f)) {
        var width by mutableStateOf(840.dp)
        var inset by mutableStateOf(40.dp)
        var consumed by mutableStateOf(false)
        setContent {
            val safe = WindowInsets(left = inset)
            Box(Modifier.size(width, 1000.dp).then(if (consumed) Modifier.windowInsetsPadding(safe) else Modifier)) {
                SettingsApp(Settings(blurEnabled = false), {}, windowInsets = safe)
            }
        }
        val profile = onNode((hasText("资料") or hasContentDescription("资料")) and hasClickAction())
        fun atBottom() = profile.getUnclippedBoundsInRoot().top > 850.dp
        assertTrue(!atBottom()) // 840-wide window, 800 usable
        runOnIdle { consumed = true }
        assertTrue(atBottom()) // 800-wide parent, same usable space, taller aspect ratio
        runOnIdle { width = 880.dp }
        assertTrue(!atBottom())
        runOnIdle { consumed = false; width = 840.dp; inset = 241.dp }
        assertTrue(atBottom()) // 599 usable
        runOnIdle { inset = 240.dp }
        assertTrue(!atBottom())
    }

    @Test
    fun defaultAndExplicitInsetsLeaveTheSameBottomGapWithoutObstructions() = runComposeUiTest {
        var insets by mutableStateOf<WindowInsets?>(null)
        setContent { SettingsApp(Settings(blurEnabled = false), {}, Modifier.size(390.dp, 720.dp), insets) }
        val profile = onNode((hasText("资料") or hasContentDescription("资料")) and hasClickAction())
        // The docked bar adjusts its internal label padding in automatic mode.
        val bottom = profile.getUnclippedBoundsInRoot().bottom
        runOnIdle { insets = WindowInsets(0) }
        assertEquals(bottom, profile.getUnclippedBoundsInRoot().bottom)
        runOnIdle { insets = WindowInsets(bottom = 48.dp) }
        // The glass tab is inset inside its capsule. Compare displacement, not the tab and capsule edges.
        val raised = profile.getUnclippedBoundsInRoot().bottom
        assertTrue(raised < bottom && raised <= 720.dp - 48.dp)
        runOnIdle { insets = WindowInsets(bottom = 64.dp) }
        assertEquals(raised - 16.dp, profile.getUnclippedBoundsInRoot().bottom)
    }

    @Test
    fun delayedEditsApplyToTheLatestStoredValue() = runComposeUiTest {
        val edits = mutableListOf<SettingsUpdate>()
        setContent { SettingsApp(Settings(), { edits.add(it) }, Modifier.size(390.dp, 720.dp)) }
        onNodeWithText("背景模糊").activate()
        onNodeWithText("平滑圆角").activate()
        val stored = Settings(name = "外部更新", mode = ColorSchemeMode.Dark)
        assertEquals(stored.copy(blurEnabled = false, smoothCorners = false), edits.fold(stored) { value, edit -> edit(value) })
    }

    @Test
    fun removingAndRestoringThePageKeepsItsDraftButCancelDiscardsIt() = runComposeUiTest {
        var shown by mutableStateOf(true)
        setContent {
            val pages = rememberSaveableStateHolder()
            if (shown) pages.SaveableStateProvider("settings") {
                SettingsApp(Settings(), { error("Unexpected commit") }, Modifier.size(390.dp, 720.dp))
            }
        }
        onNode((hasText("资料") or hasContentDescription("资料")) and hasClickAction()).activate()
        val row = onNode(hasText("显示名称") and hasClickAction())
        row.activate()
        val field = onNode(hasSetTextAction())
        field.performTextReplacement("草稿")
        runOnIdle { shown = false }
        field.assertDoesNotExist()
        runOnIdle { shown = true }
        field.assertIsFocused().assertTextContains("草稿")
        onNodeWithText("取消").activate()
        row.assertIsFocused().assertTextContains("访客")
    }

    @Test
    fun regroupingPreservesRowsWithColonsAndRemovesEmptyTitles() = runComposeUiTest {
        var rows by mutableStateOf(listOf("a", "b:c", "d"))
        setContent {
            SettingsTheme(Settings()) {
                LazyColumn {
                    settingsGroup("one", "设备", rows, { it }) { id ->
                        var enabled by remember { mutableStateOf(false) }
                        ArrowPreference(id, summary = if (enabled) "已选" else null, onClick = { enabled = true })
                    }
                    settingsGroup("one:b", "网络", listOf("c"), { it }) { ArrowPreference(it, onClick = {}) }
                }
            }
        }
        onNodeWithText("b:c").activate()
        runOnIdle { rows = listOf("b:c", "d") }
        onNodeWithText("b:c").assertTextContains("已选")
        runOnIdle { rows = emptyList() }
        onNodeWithText("设备").assertDoesNotExist()
        onNodeWithText("网络").assertIsDisplayed()
        onNodeWithText("c").assertIsDisplayed()
    }

    private fun SemanticsNodeInteraction.activate() = performSemanticsAction(SemanticsActions.OnClick)
}
