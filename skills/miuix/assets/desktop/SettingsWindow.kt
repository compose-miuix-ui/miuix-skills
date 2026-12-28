package demo.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.*
import top.yukonga.miuix.kmp.window.platform.linux.LinuxWindowBackend

@OptIn(ExperimentalComposeUiApi::class)
fun main() = application {
    val state = rememberWindowState(size = DpSize(980.dp, 720.dp))
    var value by remember { mutableStateOf(Settings()) }
    val systemCaption = System.getProperty("os.name").startsWith("Linux") &&
        LinuxWindowBackend.current == LinuxWindowBackend.FallbackSystem
    SettingsTheme(value) {
        val surface = MiuixTheme.colorScheme.surface
        val dark = surface.luminance() < 0.5f
        MiuixWindow(
            onCloseRequest = ::exitApplication,
            state = state,
            title = "Settings",
            properties = MiuixWindowProperties.default(
                minSize = DpSize(320.dp, 400.dp),
                captionButtonIsDarkTheme = dark,
                backgroundIsDarkTheme = dark,
            ),
        ) {
            val height = LocalMiuixWindowInfo.current.captionBarHeight
            Column(Modifier.fillMaxSize()) {
                if (!systemCaption && state.placement != WindowPlacement.Fullscreen && height > 0.dp) {
                    Box(Modifier.fillMaxWidth().height(height).background(surface)) {
                        WindowDraggableArea()
                        MiuixCaptionBar {
                            Text("Settings", Modifier.align(Alignment.CenterStart).padding(start = 12.dp))
                        }
                    }
                }
                SettingsScreen(value, { edit -> value = edit(value) }, Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}
