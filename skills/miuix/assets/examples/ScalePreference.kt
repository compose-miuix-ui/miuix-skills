package demo.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.*
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val scaleRange = 80..110

internal enum class Choice(val title: String) {
    Scale("Page zoom"), Sync("Auto-sync"),
}

// Wrap the page inside Scaffold. The dialog and draft outlive both lazy rows.
@Composable
fun ChoiceRows(
    percent: Int,
    wifiOnly: Boolean,
    page: Backdrop?,
    onScaleChange: (Int) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    fallback: FocusRequester? = null,
    content: @Composable (scale: @Composable () -> Unit, sync: @Composable () -> Unit) -> Unit,
) {
    var preview by remember(percent) { mutableIntStateOf(percent) }
    val draft = rememberTextFieldState()
    val scaleFocus = remember(fallback) { DialogFocus(fallback) }
    val syncFocus = remember(fallback) { DialogFocus(fallback) }
    var choice by rememberSaveable { mutableStateOf(Choice.Scale) }
    var show by rememberSaveable { mutableStateOf(false) }
    // Keep content and focus through exit before allowing another dialog to open.
    var closing by remember { mutableStateOf(false) }
    val focus = if (choice == Choice.Scale) scaleFocus else syncFocus
    val dismiss = {
        closing = true
        show = false
    }

    fun open(row: Choice) {
        if (show || closing) return
        if (row == Choice.Scale) draft.setTextAndPlaceCursorAtEnd(percent.toString())
        choice = row
        show = true
    }

    Box(modifier.then(focus.background)) {
        content(
            {
                SliderPreference(
                    modifier = scaleFocus.triggerModifier(),
                    title = Choice.Scale.title,
                    value = preview.toFloat(),
                    valueText = "$preview%",
                    valueRange = scaleRange.first.toFloat()..scaleRange.last.toFloat(),
                    steps = scaleRange.last - scaleRange.first - 1,
                    onValueChange = { preview = it.roundToInt() },
                    // Commit the last preview even if dragging was interrupted.
                    onValueChangeFinished = { if (preview != percent) onScaleChange(preview) },
                    onClick = { open(Choice.Scale) },
                    holdDownState = show && choice == Choice.Scale,
                )
            },
            {
                SyncPolicy(
                    wifiOnly = wifiOnly,
                    modifier = syncFocus.triggerModifier(),
                    onClick = { open(Choice.Sync) },
                    holdDownState = show && choice == Choice.Sync,
                )
            },
        )
    }
    GlassDialog(
        show = show,
        backdrop = page,
        title = choice.title,
        onDismissRequest = dismiss,
        onDismissFinished = {
            closing = false
            focus.restore()
        },
    ) {
        when (choice) {
            Choice.Scale -> ScaleInput(draft, focus, show, dismiss) { next ->
                if (show) {
                    dismiss()
                    if (next != percent) onScaleChange(next)
                }
            }
            Choice.Sync -> SyncOptions(wifiOnly, focus, show, dismiss) { next ->
                if (show) {
                    dismiss()
                    if (next != wifiOnly) onWifiOnlyChange(next)
                }
            }
        }
    }
}

@Composable
private fun ScaleInput(
    draft: TextFieldState,
    focus: DialogFocus,
    show: Boolean,
    dismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val next = draft.text.toString().toIntOrNull()?.takeIf { it in scaleRange }
    focus.Panel(show, dismiss, lastEnabled = next != null) {
        GlassTextField(
            state = draft,
            readOnly = !show,
            modifier = Modifier.focusRequester(focus.first),
            label = "Whole percent (${scaleRange.first}–${scaleRange.last})",
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassDialogButton(
                onClick = dismiss,
                enabled = show,
                modifier = Modifier.weight(1f).focusRequester(focus.cancel),
            ) {
                Text("Cancel", style = MiuixTheme.textStyles.button)
            }
            GlassDialogButton(
                onClick = { if (next != null) onConfirm(next) },
                enabled = show && next != null,
                modifier = Modifier.weight(1f).focusRequester(focus.last),
                role = GlassDialogButtonRole.Primary,
            ) {
                Text("Apply", style = MiuixTheme.textStyles.button)
            }
        }
    }
}
