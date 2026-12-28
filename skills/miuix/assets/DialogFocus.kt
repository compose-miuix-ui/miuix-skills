package demo.settings

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import top.yukonga.miuix.kmp.utils.overScrollVertical

// The page keeps one instance per trigger, even when the row leaves the list.
internal class DialogFocus(private val fallback: FocusRequester? = null) {
    private var trigger: FocusRequester? = null
    val first = FocusRequester()
    val cancel = FocusRequester()
    val last = FocusRequester()
    private var active by mutableStateOf(false)

    // Only the page goes behind this boundary. The root popup host stays interactive.
    val background: Modifier
        get() = Modifier.focusProperties {
            onEnter = { if (active) cancelFocusChange() }
        }.focusGroup().then(if (active) Modifier.clearAndSetSemantics { } else Modifier)

    // A filtered or recycled row can leave the composition before the panel does.
    @Composable
    fun triggerModifier(): Modifier {
        val requester = remember { FocusRequester() }
        DisposableEffect(this, requester) {
            trigger = requester
            onDispose { if (trigger === requester) trigger = null }
        }
        return Modifier.focusRequester(requester)
    }

    fun restore() {
        active = false
        if (trigger?.requestFocus() != true) fallback?.requestFocus()
    }

    @Composable
    fun Panel(
        show: Boolean,
        onDismiss: () -> Unit,
        modifier: Modifier = Modifier,
        lastEnabled: Boolean = true,
        initial: FocusRequester = first,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        val manager = LocalFocusManager.current
        DisposableEffect(this) {
            onDispose { active = false }
        }
        LaunchedEffect(show) {
            if (show) {
                active = true
                initial.requestFocus()
            }
        }
        // Miuix handles Back while visible. Keep a second Back inside the exiting panel.
        NavigationBackHandler(
            state = rememberNavigationEventState(NavigationEventInfo.None),
            isBackEnabled = !show,
            onBackCompleted = onDismiss,
        )
        Column(
            modifier = modifier
                .onPreviewKeyEvent { event ->
                    if (!show) return@onPreviewKeyEvent true
                    when (event.key) {
                        Key.Escape -> {
                            if (event.type == KeyEventType.KeyUp) onDismiss()
                            true
                        }
                        Key.Tab -> {
                            if (event.type == KeyEventType.KeyDown) {
                                manager.moveFocus(if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next)
                            }
                            true
                        }
                        else -> false
                    }
                }
                .focusProperties {
                    onExit = {
                        if (active) {
                            val target = when (requestedFocusDirection) {
                                FocusDirection.Next -> first
                                FocusDirection.Previous -> if (lastEnabled) last else cancel
                                else -> null
                            }
                            if (target?.requestFocus() != true) cancelFocusChange()
                        }
                    }
                }
                .focusGroup()
                .overScrollVertical()
                .verticalScroll(rememberScrollState(), overscrollEffect = null),
            content = content,
        )
    }
}
