package demo.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavController
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class NotesTab(val id: String) { All("all"), Favorites("favorites") }

@Serializable
private sealed interface NotesRoute : NavKey {
    @Serializable data object ListPage : NotesRoute
}

private object Note {
    @Serializable data class Detail(val id: Long) : NotesRoute
}

private object Attachment {
    @Serializable data class Detail(val id: Long) : NotesRoute
}

@Composable
fun NotesHost(fullScreen: Boolean, modifier: Modifier = Modifier, tab: NotesTab = NotesTab.All) {
    val all = rememberNavController<NotesRoute>(NotesRoute.ListPage)
    val favorites = rememberNavController<NotesRoute>(NotesRoute.ListPage)
    val nav = when (tab) {
        NotesTab.All -> all
        NotesTab.Favorites -> favorites
    }
    val pages = rememberSaveableStateHolder()
    val radius = if (fullScreen) rememberNavSystemCornerRadius() else 0.dp
    val effects = remember(radius) { NavDisplayEffects(cornerClipRadius = radius) }
    val swipe = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        NavSwipeDirection.RightToLeft
    } else {
        NavSwipeDirection.LeftToRight
    }
    pages.SaveableStateProvider(tab.id) {
        // 每个标签只打开一篇笔记。新开时重置，退场尚未结束也不会带回旧状态。
        var expanded by rememberSaveable { mutableStateOf(false) }
        NavDisplay(
            navController = nav,
            modifier = if (fullScreen) modifier else modifier.clipToBounds(),
            effects = effects,
        ) {
            entry<NotesRoute.ListPage> {
                NotePage {
                    TextButton(text = "打开笔记 42", onClick = {
                        if (nav.backStack.last() == NotesRoute.ListPage) {
                            expanded = false
                            nav.push(Note.Detail(42L))
                        }
                    })
                }
            }
            // 两个 Detail(42) 的默认字符串相同，按业务类型区分保存的状态。
            entry<Note.Detail>(contentKey = { "note:${it.id}" }, swipeDismiss = swipe) { note ->
                NotePage {
                    // 退场页仍可收到点击，执行回调时以当前栈顶为准。
                    TextButton(text = if (expanded) "收起附件" else "展开附件", onClick = {
                        if (nav.backStack.last() == note) expanded = !expanded
                    })
                    if (expanded) {
                        TextButton(text = "打开附件 42", onClick = {
                            if (nav.backStack.last() == note) nav.push(Attachment.Detail(42L))
                        })
                    }
                    TextButton(text = "笔记 ${note.id} · 返回列表", onClick = {
                        if (nav.backStack.last() == note) nav.pop()
                    })
                }
            }
            entry<Attachment.Detail>(contentKey = { "attachment:${it.id}" }, swipeDismiss = swipe) { attachment ->
                NotePage {
                    TextButton(text = "附件 ${attachment.id} · 返回笔记", onClick = {
                        if (nav.backStack.last() == attachment) nav.pop()
                    })
                }
            }
        }
    }
}

@Composable
private fun NotePage(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) { content() }
}
