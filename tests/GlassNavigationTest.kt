package demo.settings

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.IconButtonDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.glass.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class GlassNavigationTest {
    @Test
    fun actionsReturnToTheSelectedDestination() = runComposeUiTest {
        var selecting by mutableStateOf(false)
        var tab by mutableStateOf(0)
        val actions = mutableListOf<Int>()
        setContent {
            SettingsTheme(Settings()) {
                val icons = rememberTabIcons()
                GlassSelectionBars(
                    destinations = listOf(GlassNavigationItem(icons[0], "Profile"), GlassNavigationItem(icons[1], "Settings")),
                    selectedIndex = tab,
                    onSelect = { tab = it },
                    actions = listOf(GlassNavigationItem(icons[0], "Share"), GlassNavigationItem(icons[1], "Archive")),
                    selecting = selecting,
                    onAction = { actions.add(it); selecting = false },
                    backdrop = null,
                )
            }
        }
        val settings = onNodeWithContentDescription("Settings")
        settings.performClick().assertIsSelected()
        runOnIdle { selecting = true }
        mainClock.advanceTimeBy(200)
        settings.assertDoesNotExist()
        onNodeWithText("Share").performClick()
        mainClock.advanceTimeBy(200)
        settings.assertIsSelected()
        onNodeWithText("Archive").assertDoesNotExist()
        assertEquals(listOf(0), actions)
    }

    @Test
    fun releasingAnActionAfterLeavingSelectionModeDoesNotCommit() = runComposeUiTest {
        var selecting by mutableStateOf(true)
        val actions = mutableListOf<Int>()
        setContent {
            SettingsTheme(Settings()) {
                val icons = rememberTabIcons()
                GlassSelectionBars(
                    destinations = listOf(GlassNavigationItem(icons[0], "Profile"), GlassNavigationItem(icons[1], "Settings")),
                    selectedIndex = 0,
                    onSelect = { error("Press crossed the visibility boundary") },
                    actions = listOf(GlassNavigationItem(icons[1], "Archive")),
                    selecting = selecting,
                    onAction = { actions.add(it) },
                    backdrop = null,
                )
            }
        }
        mainClock.advanceTimeBy(500)
        val action = onNodeWithText("Archive")
        action.performTouchInput { down(center) }
        mainClock.autoAdvance = false
        runOnIdle { selecting = false }
        mainClock.advanceTimeBy(48)
        onRoot().performTouchInput { up() }
        mainClock.autoAdvance = true
        mainClock.advanceTimeBy(500)
        onNodeWithContentDescription("Profile").assertIsSelected()
        assertEquals(emptyList(), actions)
    }

    @Test
    fun groupedDropdownKeepsIndependentChoicesAndHonorsDisabledGroupsAndItems() = runComposeUiTest {
        val choices = mutableListOf<String>()
        var enabled by mutableStateOf(true)
        setContent {
            SettingsTheme(Settings(blurEnabled = false)) {
                Scaffold { _ ->
                    GlassDropdownPreference(
                        title = "Notification methods",
                        backdrop = null,
                        enabled = enabled,
                        entries = listOf(
                            DropdownEntry(items = listOf(
                                DropdownItem(text = "Sound", selected = false, onClick = { choices.add("sound") }),
                                DropdownItem(text = "Vibration", enabled = false, selected = false, onClick = { choices.add("vibration") }),
                            )),
                            DropdownEntry(enabled = false, items = listOf(
                                DropdownItem(text = "Flash", selected = false, onClick = { choices.add("light") }),
                            )),
                            DropdownEntry(items = listOf(
                                DropdownItem(text = "Notification bar", selected = false, onClick = { choices.add("bar") }),
                            )),
                        ),
                    )
                }
            }
        }
        val picker = onNodeWithText("Notification methods")
        picker.performClick()
        onNodeWithText("Vibration").performClick()
        onNodeWithText("Flash").performClick()
        onNodeWithText("Sound").performClick()
        onNodeWithText("Notification bar").performClick()
        onNodeWithText("Sound").assertIsDisplayed()
        assertEquals(listOf("sound", "bar"), choices)
        runOnIdle { enabled = false }
        onNodeWithText("Sound").assertDoesNotExist()
        picker.performTouchInput { click() }
        onNodeWithText("Notification bar").assertDoesNotExist()
    }

    @Test
    fun topBarActionsKeepTheirTargetsAndEndInsetAsSpacingChanges() = runComposeUiTest {
        val barWidth = 320.dp
        var glass by mutableStateOf(false)
        var scrolled by mutableStateOf(false)
        var showMore by mutableStateOf(true)
        var searches = 0
        setContent {
            SettingsTheme(Settings(blurEnabled = false)) {
                val onSearch: () -> Unit = { searches++ }
                val onMore: (() -> Unit)? = if (showMore) ({ showMore = false }) else null
                if (glass) {
                    GlassTopAppBar(
                        title = "Notes",
                        modifier = Modifier.width(barWidth),
                        isContentScrolled = scrolled,
                        actions = { GlassNotesActions(onSearch, onMore) },
                    )
                } else {
                    TopAppBar(
                        title = "Notes",
                        modifier = Modifier.width(barWidth),
                        actions = { NotesActions(onSearch, onMore) },
                    )
                }
            }
        }
        fun checkActions(gap: Dp, endInset: Dp, iconSize: Dp) {
            val width = if (glass) GlassTopAppBarDefaults.ButtonSize else IconButtonDefaults.MinWidth
            val height = if (glass) GlassTopAppBarDefaults.ButtonSize else IconButtonDefaults.MinHeight
            fun button(label: String): SemanticsNodeInteraction {
                onNodeWithContentDescription(label, useUnmergedTree = true)
                    .assertWidthIsEqualTo(iconSize).assertHeightIsEqualTo(iconSize)
                return onNodeWithContentDescription(label)
                    .assertWidthIsEqualTo(width).assertHeightIsEqualTo(height)
            }

            val search = button("Search")
            val more = button("More options")
            val first = search.getUnclippedBoundsInRoot()
            val last = more.getUnclippedBoundsInRoot()
            assertEquals(gap, last.left - first.right)
            assertEquals(endInset, barWidth - last.right)
            if (glass) {
                runOnIdle { scrolled = true }
                assertEquals(first, search.getUnclippedBoundsInRoot())
                assertEquals(last, more.getUnclippedBoundsInRoot())
            }
            more.performClick()
            more.assertDoesNotExist()
            assertEquals(last, button("Search").getUnclippedBoundsInRoot())
            search.performClick()
        }

        checkActions(0.dp, TopAppBarDefaults.ActionIconPadding, 24.dp)
        runOnIdle {
            glass = true
            showMore = true
        }
        checkActions(8.dp, GlassTopAppBarDefaults.HorizontalPadding, 28.dp)
        assertEquals(2, searches)
    }

    @Test
    fun draggingPastFirstTabReboundsWithoutSelectingOrMovingBackButton() = runComposeUiTest {
        val tabs = listOf("All", "Work", "Personal", "Favorites", "Archive", "Recent")
        var selected by mutableStateOf(0)
        var backs = 0
        setContent {
            SettingsTheme(Settings()) {
                GlassTopAppBar(
                    title = "Details",
                    modifier = Modifier.width(320.dp),
                    isContentScrolled = false,
                    navigationIcon = { GlassBackButton("Back to list", { backs++ }) },
                    bottomContent = { GlassHeaderTabs(tabs, selected, { selected = it }, backdrop = null) },
                )
            }
        }
        val back = onNodeWithContentDescription("Back to list")
        val button = back.getUnclippedBoundsInRoot()
        val first = onNodeWithText("All")
        val start = first.getUnclippedBoundsInRoot()
        first.performTouchInput {
            down(center)
            moveBy(Offset(40f, 0f))
            moveBy(Offset(100f, 0f))
        }
        assertTrue(first.getUnclippedBoundsInRoot().left > start.left)
        assertEquals(button, back.getUnclippedBoundsInRoot())
        first.performTouchInput { up() }
        assertEquals(start, first.getUnclippedBoundsInRoot())
        assertEquals(0, selected)
        onNodeWithText("Work").performClick()
        assertEquals(1, selected)
        back.performClick()
        assertEquals(1, backs)
    }
}
