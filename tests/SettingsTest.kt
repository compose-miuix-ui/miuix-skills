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
        fun firstTitleTop() = onNodeWithText("Appearance").getUnclippedBoundsInRoot().top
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
        val heading = onNodeWithText("Appearance")
        val start = heading.getUnclippedBoundsInRoot()
        val row = onNodeWithText("Color mode", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(row.left, start.left)
        assertEquals(8.dp, onNodeWithText("Color mode").getUnclippedBoundsInRoot().top - start.bottom)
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
                    InsetSettingsGroup("Security") { ArrowPreference("Devices", onClick = {}) }
                    InsetSettingsGroup("Appearance") { ArrowPreference("Color", onClick = {}) }
                }
            }
        }
        val heading = onNodeWithText("Appearance").getUnclippedBoundsInRoot()
        val label = onNodeWithText("Color", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(28.dp, heading.left)
        assertEquals(label.left, heading.left)
        assertEquals(8.dp, onNodeWithText("Color").getUnclippedBoundsInRoot().top - heading.bottom)
        assertEquals(12.dp + 8.dp, heading.top - onNodeWithText("Devices").getUnclippedBoundsInRoot().bottom)
    }

    @Test
    fun embeddedBarConsumesOnlyTheRemainingBottomInset() = runComposeUiTest {
        var parentPadding by mutableStateOf(0.dp)
        setContent {
            Box(Modifier.size(390.dp, 720.dp).windowInsetsPadding(WindowInsets(bottom = parentPadding))) {
                SettingsApp(Settings(blurEnabled = false), {}, windowInsets = WindowInsets(bottom = 48.dp))
            }
        }
        val profile = onNode((hasText("Profile") or hasContentDescription("Profile")) and hasClickAction())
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
        val picker = onNodeWithText("Color mode")
        picker.performClick()
        onNodeWithText("Dynamic · Light").performClick()
        onNodeWithText("Dark").assertDoesNotExist()
        runOnIdle { assertEquals(Settings(blurEnabled = false, mode = ColorSchemeMode.MonetLight), value) }
        onNodeWithText("Smooth corners").activate()
        picker.performClick()
        onNodeWithText("Dark").performClick()
        onNodeWithText("Dynamic · Light").assertDoesNotExist()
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
        val blur = onNodeWithText("Background blur")
        val corners = onNodeWithText("Smooth corners")
        blur.assertHasNoClickAction()
        corners.assertHasNoClickAction()
        onAllNodes(isToggleable()).assertCountEquals(2).assertAll(isNotEnabled() and isOff())
        runOnIdle {
            assertEquals(initial, value)
            supported = true
        }

        fun switchFor(title: String) = onNode(isToggleable() and hasAnyAncestor(hasText(title)))
        val blurSwitch = switchFor("Background blur")
        val cornerSwitch = switchFor("Smooth corners")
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
        onNode((hasText("Profile") or hasContentDescription("Profile")) and hasClickAction()).activate()
        val row = onNode(hasText("Display name") and hasClickAction())
        val field = onNode(hasSetTextAction())
        val cancel = onNodeWithText("Cancel")
        val save = onNodeWithText("Save")
        fun tab() = onRoot().performKeyInput { pressKey(Key.Tab) }
        fun backTab() = onRoot().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }

        row.activate()
        field.assertIsFocused().assertTextContains("Guest")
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
        field.assertIsFocused().performTextReplacement("Temporary name")
        field.assertTextContains("Temporary name")
        cancel.activate()
        row.assertIsFocused().assertTextContains("Guest")
        runOnIdle { assertEquals("Guest", value.name) }

        row.activate()
        field.assertIsFocused().assertTextContains("Guest").performTextReplacement("  Robin  ")
        save.activate()
        field.assertDoesNotExist()
        row.assertIsFocused().assertTextContains("Robin")
        runOnIdle { assertEquals("Robin", value.name) }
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
        val profile = onNode((hasText("Profile") or hasContentDescription("Profile")) and hasClickAction())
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
        val profile = onNode((hasText("Profile") or hasContentDescription("Profile")) and hasClickAction())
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
        onNodeWithText("Background blur").activate()
        onNodeWithText("Smooth corners").activate()
        val stored = Settings(name = "Changed elsewhere", mode = ColorSchemeMode.Dark)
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
        onNode((hasText("Profile") or hasContentDescription("Profile")) and hasClickAction()).activate()
        val row = onNode(hasText("Display name") and hasClickAction())
        row.activate()
        val field = onNode(hasSetTextAction())
        field.performTextReplacement("Draft")
        runOnIdle { shown = false }
        field.assertDoesNotExist()
        runOnIdle { shown = true }
        field.assertIsFocused().assertTextContains("Draft")
        onNodeWithText("Cancel").activate()
        row.assertIsFocused().assertTextContains("Guest")
    }

    @Test
    fun regroupingPreservesRowsWithColonsAndRemovesEmptyTitles() = runComposeUiTest {
        var rows by mutableStateOf(listOf("a", "b:c", "d"))
        setContent {
            SettingsTheme(Settings()) {
                LazyColumn {
                    settingsGroup("one", "Devices", rows, { it }) { id ->
                        var enabled by remember { mutableStateOf(false) }
                        ArrowPreference(id, summary = if (enabled) "Selected" else null, onClick = { enabled = true })
                    }
                    settingsGroup("one:b", "Network", listOf("c"), { it }) { ArrowPreference(it, onClick = {}) }
                }
            }
        }
        onNodeWithText("b:c").activate()
        runOnIdle { rows = listOf("b:c", "d") }
        onNodeWithText("b:c").assertTextContains("Selected")
        runOnIdle { rows = emptyList() }
        onNodeWithText("Devices").assertDoesNotExist()
        onNodeWithText("Network").assertIsDisplayed()
        onNodeWithText("c").assertIsDisplayed()
    }

    private fun SemanticsNodeInteraction.activate() = performSemanticsAction(SemanticsActions.OnClick)
}
