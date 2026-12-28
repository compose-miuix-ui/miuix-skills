package demo.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val modes = modeGroups.flatMap { it.keys }
private val modeLabels = modeGroups.flatMap { it.values }

// Both bars draw over the same list, never over a recording of the Scaffold itself.
@Composable
private fun barBackground(source: LayerBackdrop?): Modifier {
    val surface = MiuixTheme.colorScheme.surface
    if (source == null) return Modifier.background(surface)
    val tint = remember(surface) { listOf(BlendColorEntry(surface.copy(alpha = 0.8f))) }
    return Modifier.textureBlur(
        backdrop = source,
        shape = RectangleShape,
        blurRadius = 25f,
        colors = BlurDefaults.blurColors(blendColors = tint),
    )
}

@Composable
internal fun SettingsPage.Os3Shell() {
    val icons = rememberTabIcons()
    val horizontal = safe.only(if (wide) WindowInsetsSides.End else WindowInsetsSides.Horizontal)

    val focus = editor.focus
    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0)) { _ ->
        Row(Modifier.fillMaxSize().then(focus.background)) {
            if (wide) {
                NavigationRail(
                    expanded = expandRail,
                    defaultWindowInsetsPadding = false,
                    color = Color.Transparent,
                    modifier = Modifier.background(MiuixTheme.colorScheme.surface)
                        .windowInsetsPadding(safe.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)),
                ) {
                    tabs.forEachIndexed { index, title ->
                        NavigationRailItem(tab == index, { onSelect(index) }, icons[index], title)
                    }
                }
            }
            val consumed = if (wide) Modifier.consumeWindowInsets(safe.only(WindowInsetsSides.Start)) else Modifier
            Box(Modifier.weight(1f).then(consumed).clipToBounds()) {
                val bars = rememberBodySource(blur)
                val background = barBackground(bars)
                SettingsScaffold(
                    Modifier.windowInsetsPadding(horizontal), bars,
                    topBar = {
                        TopAppBar(
                            title = tabs[tab],
                            expandable = !wide,
                            scrollBehavior = scroll,
                            color = Color.Transparent,
                            defaultWindowInsetsPadding = false,
                            modifier = background.windowInsetsPadding(horizontal)
                                .windowInsetsPadding(safe.only(WindowInsetsSides.Top))
                                .consumeWindowInsets(WindowInsets.systemBars.only(WindowInsetsSides.Top)),
                        )
                    },
                    bottomBar = {
                        if (!wide) {
                            NavigationBar(
                                modifier = background.bottomBarPadding(bottomInsets, floating = false),
                                color = Color.Transparent,
                                defaultWindowInsetsPadding = bottomInsets == null,
                            ) {
                                tabs.forEachIndexed { index, title ->
                                    NavigationBarItem(tab == index, { onSelect(index) }, icons[index], title)
                                }
                            }
                        }
                    },
                ) {
                    OverlayDropdownPreference(
                        title = "Color mode",
                        items = modeLabels,
                        selectedIndex = modes.indexOf(value.mode),
                        onSelectedIndexChange = { index -> onChange { it.copy(mode = modes[index]) } },
                    )
                }
            }
        }
        OverlayDialog(
            show = editor.editing,
            title = "Edit display name",
            onDismissRequest = editor::dismiss,
            onDismissFinished = focus::restore,
        ) {
            focus.Panel(editor.editing, editor::dismiss, lastEnabled = editor.canSave) {
                TextField(
                    state = editor.draft,
                    readOnly = !editor.editing,
                    label = "Display name",
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.focusRequester(focus.first).fillMaxWidth().padding(bottom = 12.dp),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton("Cancel", editor::dismiss, Modifier.weight(1f).focusRequester(focus.cancel), enabled = editor.editing)
                    TextButton(
                        text = "Save",
                        onClick = { editor.save(onChange) },
                        enabled = editor.canSave,
                        modifier = Modifier.weight(1f).focusRequester(focus.last),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }
}
