package demo.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.NotesFill
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.symbol.toImageVector

@Composable
fun GoBack(onBack: () -> Unit) {
    val layoutDirection = LocalLayoutDirection.current
    IconButton(onClick = onBack) {
        Icon(
            painter = rememberSymbolPainter(MiuixIcons.Symbol.Back),
            contentDescription = "Back",
            modifier = Modifier.graphicsLayer {
                scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
            },
        )
    }
}

@Composable
fun NotesTabs(selected: Int, select: (Int) -> Unit) {
    val home = remember { MiuixIcons.Symbol.HomeScreen.toImageVector() }
    val notes = remember { MiuixIcons.Symbol.NotesFill.toImageVector() }
    NavigationBar {
        NavigationBarItem(selected == 0, { select(0) }, home, "Home")
        NavigationBarItem(selected == 1, { select(1) }, notes, "Notes")
    }
}
