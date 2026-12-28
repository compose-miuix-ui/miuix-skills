package demo.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.utils.overScrollVertical
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ChoiceRowsTest {
    @Test
    fun syncSelectionIsExclusiveAndReselectingOnlyClosesTheDialog() = runComposeUiTest {
        val page = Choices()
        setContent { page.Screen() }
        val sync = onNode(hasText("Auto-sync") and hasClickAction())
        val radio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
        val wifi = onNode(radio and hasText("Wi-Fi only"))
        val all = onNode(radio and hasText("All networks"))

        sync.activate()
        wifi.assertIsSelected().assertIsFocused()
        all.assertIsNotSelected().assertTextContains("May use mobile data").activate()
        sync.assertIsFocused().assertTextContains("All networks").activate()
        wifi.assertIsNotSelected()
        all.assertIsSelected().assertIsFocused().activate()
        sync.assertIsFocused()
        assertEquals(listOf(false), page.syncWrites)
    }

    @Test
    fun scaleValidatesIntegersAndCommitsEachChangeOnlyOnce() = runComposeUiTest {
        val page = Choices()
        setContent { page.Screen() }
        val scale = onNode(hasText("Page zoom") and hasClickAction())
        val field = onNode(hasSetTextAction())
        val confirm = onNodeWithText("Apply")

        scale.activate()
        field.assertIsFocused().performTextClearance()
        confirm.assertIsNotEnabled()
        for (invalid in listOf("79", "111", "90.5", "2147483743")) {
            field.performTextReplacement(invalid)
            confirm.assertIsNotEnabled()
        }
        field.performTextReplacement("80")
        onNodeWithText("Cancel").activate()
        scale.assertIsFocused().assertTextContains("95%").activate()
        field.assertTextContains("95")
        confirm.activate()
        scale.assertIsFocused()
        assertEquals(emptyList(), page.scaleWrites)

        for (value in listOf(80, 110)) {
            scale.activate()
            field.performTextReplacement(value.toString())
            confirm.assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick) { click ->
                assertTrue(click())
                assertTrue(click())
            }
            scale.assertIsFocused().assertTextContains("$value%")
        }
        assertEquals(listOf(80, 110), page.scaleWrites)
    }

    @Test
    fun filteringOutTheTriggersPreservesTheDialogAndRestoresFocusToThePage() = runComposeUiTest {
        val page = Choices()
        setContent { page.Screen() }
        val scale = onNode(hasText("Page zoom") and hasClickAction())
        val reset = onNodeWithText("Show all")
        val field = onNode(hasSetTextAction())

        scale.activate()
        field.performTextReplacement("102")
        runOnIdle { page.visible = false }
        field.assertIsFocused().assertTextContains("102")
        onNodeWithText("Apply").activate()
        scale.assertDoesNotExist()
        reset.assertIsFocused().activate()
        scale.assertTextContains("102%")

        onNodeWithText("Auto-sync").activate()
        runOnIdle { page.visible = false }
        onNodeWithText("All networks").assertIsNotSelected().activate()
        reset.assertIsFocused().activate()
        onNodeWithText("Auto-sync").assertTextContains("All networks")
        assertEquals(listOf(102), page.scaleWrites)
        assertEquals(listOf(false), page.syncWrites)
    }

    @Test
    fun removingTheSliderMidDragCommitsItsLastPreview() = runComposeUiTest {
        val page = Choices()
        setContent { page.Screen() }
        val slider = onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress), useUnmergedTree = true)
        slider.performTouchInput {
            down(center)
            moveBy(Offset(center.x, 0f))
        }
        onNodeWithText("110%").assertExists()
        runOnIdle {
            assertEquals(emptyList(), page.scaleWrites)
            page.visible = false
        }
        slider.assertDoesNotExist()
        assertEquals(listOf(110), page.scaleWrites)
        onRoot().performTouchInput { up() }
        onNodeWithText("Show all").activate()
        onNodeWithText("Page zoom").assertTextContains("110%")
    }

    private fun SemanticsNodeInteraction.activate() = performSemanticsAction(SemanticsActions.OnClick)

    private class Choices {
        var visible by mutableStateOf(true)
        val scaleWrites = mutableListOf<Int>()
        val syncWrites = mutableListOf<Boolean>()
        private var percent by mutableStateOf(95)
        private var wifiOnly by mutableStateOf(true)

        @Composable
        fun Screen() {
            val fallback = remember { FocusRequester() }
            SettingsTheme(Settings()) {
                Scaffold { padding ->
                    ChoiceRows(
                        percent = percent,
                        wifiOnly = wifiOnly,
                        page = null,
                        onScaleChange = { scaleWrites.add(it); percent = it },
                        onWifiOnlyChange = { syncWrites.add(it); wifiOnly = it },
                        modifier = Modifier.padding(padding),
                        fallback = fallback,
                    ) { scale, sync ->
                        Column {
                            ArrowPreference(
                                title = "Show all",
                                modifier = Modifier.focusRequester(fallback),
                                onClick = { visible = true },
                            )
                            LazyColumn(Modifier.overScrollVertical(), overscrollEffect = null) {
                                if (visible) {
                                    item { scale() }
                                    item { sync() }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
