package demo.settings

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CompactTest {
    @Test
    fun compactKeepsBottomNavigationOnAWideWindow() = runSkikoComposeUiTest(size = Size(1280f, 1100f)) {
        setContent {
            SettingsApp(Settings(blurEnabled = false), {}, Modifier.size(840.dp, 1000.dp), WindowInsets(left = 40.dp))
        }
        val profile = onNode(hasText("Profile") and hasClickAction())
        assertTrue(profile.getUnclippedBoundsInRoot().top > 850.dp)
        profile.performClick()
        onNodeWithText("Display name").assertIsDisplayed()
    }
}
