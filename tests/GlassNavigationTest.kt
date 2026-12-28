package demo.settings

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Scaffold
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
                    destinations = listOf(GlassNavigationItem(icons[0], "资料"), GlassNavigationItem(icons[1], "设置")),
                    selectedIndex = tab,
                    onSelect = { tab = it },
                    actions = listOf(GlassNavigationItem(icons[0], "分享"), GlassNavigationItem(icons[1], "归档")),
                    selecting = selecting,
                    onAction = { actions.add(it); selecting = false },
                    backdrop = null,
                )
            }
        }
        val settings = onNodeWithContentDescription("设置")
        settings.performClick().assertIsSelected()
        runOnIdle { selecting = true }
        mainClock.advanceTimeBy(200)
        settings.assertDoesNotExist()
        onNodeWithText("分享").performClick()
        mainClock.advanceTimeBy(200)
        settings.assertIsSelected()
        onNodeWithText("归档").assertDoesNotExist()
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
                    destinations = listOf(GlassNavigationItem(icons[0], "资料"), GlassNavigationItem(icons[1], "设置")),
                    selectedIndex = 0,
                    onSelect = { error("Press crossed the visibility boundary") },
                    actions = listOf(GlassNavigationItem(icons[1], "归档")),
                    selecting = selecting,
                    onAction = { actions.add(it) },
                    backdrop = null,
                )
            }
        }
        mainClock.advanceTimeBy(500)
        val action = onNodeWithText("归档")
        action.performTouchInput { down(center) }
        mainClock.autoAdvance = false
        runOnIdle { selecting = false }
        mainClock.advanceTimeBy(48)
        onRoot().performTouchInput { up() }
        mainClock.autoAdvance = true
        mainClock.advanceTimeBy(500)
        onNodeWithContentDescription("资料").assertIsSelected()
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
                        title = "提醒方式",
                        backdrop = null,
                        enabled = enabled,
                        entries = listOf(
                            DropdownEntry(items = listOf(
                                DropdownItem(text = "声音", selected = false, onClick = { choices.add("sound") }),
                                DropdownItem(text = "振动", enabled = false, selected = false, onClick = { choices.add("vibration") }),
                            )),
                            DropdownEntry(enabled = false, items = listOf(
                                DropdownItem(text = "闪光", selected = false, onClick = { choices.add("light") }),
                            )),
                            DropdownEntry(items = listOf(
                                DropdownItem(text = "通知栏", selected = false, onClick = { choices.add("bar") }),
                            )),
                        ),
                    )
                }
            }
        }
        val picker = onNodeWithText("提醒方式")
        picker.performClick()
        onNodeWithText("振动").performClick()
        onNodeWithText("闪光").performClick()
        onNodeWithText("声音").performClick()
        onNodeWithText("通知栏").performClick()
        onNodeWithText("声音").assertIsDisplayed()
        assertEquals(listOf("sound", "bar"), choices)
        runOnIdle { enabled = false }
        onNodeWithText("声音").assertDoesNotExist()
        picker.performTouchInput { click() }
        onNodeWithText("通知栏").assertDoesNotExist()
    }

    @Test
    fun draggingPastFirstTabReboundsWithoutSelectingOrMovingBackButton() = runComposeUiTest {
        val tabs = listOf("全部", "工作", "个人", "收藏", "归档", "最近使用")
        var selected by mutableStateOf(0)
        var backs = 0
        setContent {
            SettingsTheme(Settings()) {
                GlassTopAppBar(
                    title = "详情",
                    modifier = Modifier.width(320.dp),
                    isContentScrolled = false,
                    navigationIcon = { GlassBackButton("返回列表", { backs++ }) },
                    bottomContent = { GlassHeaderTabs(tabs, selected, { selected = it }, backdrop = null) },
                )
            }
        }
        val back = onNodeWithContentDescription("返回列表")
        val button = back.getUnclippedBoundsInRoot()
        val first = onNodeWithText("全部")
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
        onNodeWithText("工作").performClick()
        assertEquals(1, selected)
        back.performClick()
        assertEquals(1, backs)
    }
}
