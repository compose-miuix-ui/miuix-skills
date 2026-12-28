package demo.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.*
import top.yukonga.miuix.kmp.theme.MiuixTheme

private fun Modifier.record(source: LayerBackdrop?) = if (source == null) this else layerBackdrop(source)

// Read the animation during layout, and only add it on the logical start edge.
private class RailInsets(private val rail: GlassNavigationRailState) : WindowInsets {
    private fun width(density: Density) = with(density) {
        ((GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * rail.progress).roundToPx()
    }

    override fun getLeft(density: Density, layoutDirection: LayoutDirection) =
        if (layoutDirection == LayoutDirection.Ltr) width(density) else 0

    override fun getRight(density: Density, layoutDirection: LayoutDirection) =
        if (layoutDirection == LayoutDirection.Rtl) width(density) else 0

    override fun getTop(density: Density) = 0
    override fun getBottom(density: Density) = 0
}

@Composable
internal fun SettingsPage.Os4Shell() {
    val icons = rememberTabIcons()
    val items = remember(icons) { tabs.mapIndexed { i, title -> GlassNavigationItem(icons[i], title) } }
    val focus = editor.focus
    // Both enclosing layers already contain the opaque body.
    val page = if (blur) rememberLayerBackdrop() else null
    val behindRail = if (blur && wide) rememberLayerBackdrop() else null
    val rail = rememberGlassNavigationRailState(initialExpanded = expandRail)
    // Only crossing the breakpoint overrides a restored manual choice.
    var previousExpandRail by rememberSaveable { mutableStateOf(expandRail) }
    LaunchedEffect(expandRail) {
        if (previousExpandRail != expandRail) {
            rail.expanded = expandRail
            previousExpandRail = expandRail
        }
    }
    // Match the rail capsule and top buttons even when the window has no status bar.
    val aligned = remember(safe) { safe.union(WindowInsets(top = GlassNavigationRailDefaults.MinTopInset)) }
    val horizontal = safe.only(WindowInsetsSides.Horizontal)
    // A floating rail adds start clearance to the safe area; it does not replace it.
    val clearance = Modifier.windowInsetsPadding(horizontal).then(
        if (wide) Modifier.padding(remember(rail) { RailInsets(rail) }.asPaddingValues()) else Modifier,
    )

    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0)) { _ ->
        Box(Modifier.fillMaxSize().then(focus.background).record(page)) {
            Box(Modifier.fillMaxSize().record(behindRail)) {
                val bars = rememberBodySource(blur)
                SettingsScaffold(
                    clearance, bars,
                    topBar = {
                        GlassTopAppBar(
                            title = tabs[tab],
                            expandable = !wide,
                            isContentScrolled = list.canScrollBackward,
                            scrollBehavior = scroll,
                            backdrop = bars,
                            progressiveBlur = blur,
                            contentModifier = clearance
                                .windowInsetsPadding(aligned.only(WindowInsetsSides.Top))
                                .consumeWindowInsets(WindowInsets.systemBars.only(WindowInsetsSides.Top)),
                            defaultWindowInsetsPadding = false,
                            titleAlpha = { if (wide) rail.progress else 1f },
                            centerObstructionStart = if (wide && !rail.expanded && rail.collapsedWidth > 0.dp) {
                                rail.collapsedStart
                            } else Dp.Unspecified,
                        )
                    },
                    bottomBar = {
                        if (!wide) {
                            GlassNavigationBar(
                                items = items,
                                selectedIndex = tab,
                                onSelect = onSelect,
                                backdrop = bars,
                                capsuleMaxWidth = GlassNavigationBarDefaults.maxWidth(items.size),
                                defaultWindowInsetsPadding = bottomInsets == null,
                                modifier = Modifier.bottomBarPadding(bottomInsets, floating = true)
                                    .padding(horizontal = 24.dp),
                            )
                        }
                    },
                ) {
                    val dispatch by rememberUpdatedState(onChange)
                    val entries = remember(value.mode) {
                        modeGroups.map { group ->
                            DropdownEntry(items = group.map { (mode, label) ->
                                DropdownItem(
                                    text = label,
                                    selected = mode == value.mode,
                                    onClick = { dispatch { it.copy(mode = mode) } },
                                )
                            })
                        }
                    }
                    GlassDropdownPreference(
                        title = "Color mode",
                        entries = entries,
                        collapseOnSelection = true,
                        backdrop = page,
                    )
                }
            }
            if (wide) {
                GlassNavigationRail(
                    items = items,
                    selectedIndex = tab,
                    onSelect = onSelect,
                    state = rail,
                    backdrop = behindRail,
                    // With manual insets the panel already reserves Margin below itself.
                    modifier = Modifier.windowInsetsPadding(
                        aligned.exclude(WindowInsets(bottom = GlassNavigationRailDefaults.Margin)),
                    ),
                    defaultWindowInsetsPadding = false,
                    expandContentDescription = "Expand navigation rail",
                    collapseContentDescription = "Collapse navigation rail",
                )
            }
        }
        GlassDialog(
            show = editor.editing,
            title = "Edit display name",
            backdrop = page,
            onDismissRequest = editor::dismiss,
            onDismissFinished = focus::restore,
        ) {
            focus.Panel(editor.editing, editor::dismiss, lastEnabled = editor.canSave) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    insideMargin = PaddingValues(16.dp),
                ) {
                    Text("Current name: ${value.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                GlassTextField(
                    state = editor.draft,
                    readOnly = !editor.editing,
                    label = "New name",
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.focusRequester(focus.first).fillMaxWidth().padding(bottom = 12.dp),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassDialogButton(
                        onClick = editor::dismiss,
                        enabled = editor.editing,
                        modifier = Modifier.weight(1f).focusRequester(focus.cancel),
                    ) {
                        Text("Cancel", style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = { editor.save(onChange) },
                        enabled = editor.canSave,
                        role = GlassDialogButtonRole.Primary,
                        modifier = Modifier.weight(1f).focusRequester(focus.last),
                    ) {
                        Text("Save", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }
}
