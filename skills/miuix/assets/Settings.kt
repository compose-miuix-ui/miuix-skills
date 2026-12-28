package demo.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.Profile
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.utils.getRoundedCorner
import top.yukonga.miuix.kmp.utils.overScrollVertical

private const val AdaptiveLayout = true

// Persist these values at the app boundary, not in a page or a dialog.
data class Settings(
    val name: String = "Guest",
    val mode: ColorSchemeMode = ColorSchemeMode.System,
    val smoothCorners: Boolean = true,
    val blurEnabled: Boolean = true,
)

// The owner applies each edit to its latest snapshot, including after an asynchronous write.
typealias SettingsUpdate = (Settings) -> Settings

internal val tabs = listOf("Profile", "Settings")
internal val modeGroups = listOf(
    mapOf(
        ColorSchemeMode.System to "System",
        ColorSchemeMode.Light to "Light",
        ColorSchemeMode.Dark to "Dark",
    ),
    mapOf(
        ColorSchemeMode.MonetSystem to "Dynamic · System",
        ColorSchemeMode.MonetLight to "Dynamic · Light",
        ColorSchemeMode.MonetDark to "Dynamic · Dark",
    ),
)

@Composable
internal fun rememberTabIcons() = remember {
    listOf(MiuixIcons.Symbol.Profile.toImageVector(), MiuixIcons.Symbol.AppSettings.toImageVector())
}

@Composable
fun SettingsTheme(value: Settings, content: @Composable () -> Unit) {
    val controller = remember(value.mode) { ThemeController(colorSchemeMode = value.mode) }
    CompositionLocalProvider(LocalSquircleEnabled provides value.smoothCorners) {
        MiuixTheme(controller = controller, content = content)
    }
}

@Composable
private fun settingsInsets() = WindowInsets.systemBars.union(WindowInsets.captionBar).union(WindowInsets.displayCutout)

@Composable
fun SettingsApp(
    value: Settings,
    onChange: (SettingsUpdate) -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets? = null,
) {
    SettingsTheme(value) { SettingsScreen(value, onChange, modifier, windowInsets) }
}

@Composable
fun SettingsScreen(
    value: Settings,
    onChange: (SettingsUpdate) -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets? = null,
) {
    SettingsHost(value, onChange, modifier, windowInsets)
}

// Retain interaction state above the style boundary. Each shell owns only its visual surfaces.
internal class SettingsPage(
    val value: Settings,
    val onChange: (SettingsUpdate) -> Unit,
    val safe: WindowInsets,
    val bottomInsets: WindowInsets?,
    val wide: Boolean,
    val expandRail: Boolean,
    val runtimeShaderSupported: Boolean,
    val tab: Int,
    val onSelect: (Int) -> Unit,
    val editor: NameEditor,
    val list: LazyListState,
    val scroll: ScrollBehavior,
    val pages: SaveableStateHolder,
) {
    val blur get() = value.blurEnabled && runtimeShaderSupported
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsHost(
    value: Settings,
    onChange: (SettingsUpdate) -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets? = null,
    runtimeShaderSupported: Boolean = isRuntimeShaderSupported(),
    shell: @Composable SettingsPage.() -> Unit = { Os3Shell() },
) {
    val selected = rememberSaveable { mutableIntStateOf(1) }
    val editor = rememberNameEditor()
    val profileList = rememberLazyListState()
    val appearanceList = rememberLazyListState()
    val profileScroll = MiuixScrollBehavior()
    val appearanceScroll = MiuixScrollBehavior()
    val pages = rememberSaveableStateHolder()
    // Supply original insets. Only the breakpoint calculation needs explicit subtraction.
    val safe = windowInsets ?: settingsInsets()
    val consumed = remember { MutableWindowInsets() }
    val onConsumed = remember { { insets: WindowInsets -> consumed.insets = insets } }
    val padding = remember(safe) { safe.exclude(consumed) }.asPaddingValues()
    val direction = LocalLayoutDirection.current
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxSize().onConsumedWindowInsetsChanged(onConsumed)) {
        val usable = maxWidth - padding.calculateLeftPadding(direction) - padding.calculateRightPadding(direction)
        val wide = AdaptiveLayout && usable >= 600.dp && (maxWidth >= 840.dp || maxHeight < maxWidth * 1.2f)
        val profile = selected.intValue == 0
        SettingsPage(
            value = value,
            onChange = onChange,
            safe = safe,
            bottomInsets = if (windowInsets == null && consumed.getBottom(density) == 0) null else safe,
            wide = wide,
            expandRail = maxWidth >= 1200.dp,
            runtimeShaderSupported = runtimeShaderSupported,
            tab = selected.intValue,
            onSelect = { selected.intValue = it },
            editor = editor,
            list = if (profile) profileList else appearanceList,
            scroll = if (profile) profileScroll else appearanceScroll,
            pages = pages,
        ).shell()
    }
}

@Composable
internal fun rememberBodySource(enabled: Boolean): LayerBackdrop? =
    if (enabled) rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface) else null

@Composable
internal fun Modifier.bottomBarPadding(insets: WindowInsets?, floating: Boolean): Modifier {
    if (insets == null) return this
    val radius = getRoundedCorner()
    val gap = when {
        !floating -> (radius * 0.25f).coerceAtMost(21.dp)
        radius <= 0.dp -> 21.dp
        else -> (radius * 0.38f).coerceIn(12.dp, 28.dp)
    }
    val edges = insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    return windowInsetsPadding(edges.union(WindowInsets(bottom = gap)))
}

// Keep the draft at a stable call site, outside the popup host and its exit animation.
internal class NameEditor(val draft: TextFieldState, visible: MutableState<Boolean>) {
    val focus = DialogFocus()
    var editing by visible
        private set
    val canSave: Boolean get() = editing && draft.text.isNotBlank()

    fun open(name: String) {
        draft.setTextAndPlaceCursorAtEnd(name)
        editing = true
    }

    fun dismiss() { editing = false }

    fun save(onChange: (SettingsUpdate) -> Unit) {
        if (!canSave) return
        val name = draft.text.toString().trim()
        editing = false
        onChange { it.copy(name = name) }
    }
}

@Composable
private fun rememberNameEditor(): NameEditor {
    val draft = rememberTextFieldState()
    val visible = rememberSaveable { mutableStateOf(false) }
    return remember(draft, visible) { NameEditor(draft, visible) }
}

@Composable
internal fun SettingsPage.SettingsScaffold(
    contentInsets: Modifier,
    backdrop: LayerBackdrop?,
    topBar: @Composable () -> Unit,
    bottomBar: @Composable () -> Unit,
    modePicker: @Composable () -> Unit,
) {
    val bar = scroll.state
    val onOverscroll: (Float) -> Unit = remember(bar) { { bar.overscrollOffset = it } }
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = safe.only(WindowInsetsSides.Vertical),
        topBar = topBar,
        bottomBar = bottomBar,
    ) { padding ->
        // The recording already fills its background. Keep horizontal insets inside it.
        val surface = if (backdrop == null) {
            Modifier.background(MiuixTheme.colorScheme.surface)
        } else {
            Modifier.layerBackdrop(backdrop)
        }
        Box(
            Modifier.fillMaxSize().then(surface).then(contentInsets),
            contentAlignment = Alignment.TopCenter,
        ) {
            pages.SaveableStateProvider(tab) {
                LazyColumn(
                    state = list,
                    modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()
                        // The bar handles regular scrolling first. The outer spring takes the remainder.
                        .overScrollVertical(onOffsetChanged = onOverscroll)
                        .nestedScroll(scroll.nestedScrollConnection)
                        .consumeWindowInsets(padding),
                    overscrollEffect = null,
                    contentPadding = padding,
                ) {
                    if (tab == 1) item { SmallTitle("Appearance") }
                    item {
                        val top = if (tab == 0) 12.dp else 0.dp
                        Card(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = top, bottom = 12.dp)) {
                            SettingsRows(modePicker)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPage.SettingsRows(modePicker: @Composable () -> Unit) {
    if (tab == 0) {
        ArrowPreference(
            title = "Display name",
            summary = value.name,
            modifier = editor.focus.triggerModifier(),
            onClick = { editor.open(value.name) },
            holdDownState = editor.editing,
        )
        return
    }
    modePicker()
    val reason = if (runtimeShaderSupported) null else "Not supported on this device"
    SwitchPreference(
        title = "Smooth corners",
        summary = reason,
        enabled = runtimeShaderSupported,
        checked = value.smoothCorners && runtimeShaderSupported,
        onCheckedChange = { checked -> onChange { it.copy(smoothCorners = checked) } },
    )
    SwitchPreference(
        title = "Background blur",
        summary = reason,
        enabled = runtimeShaderSupported,
        checked = value.blurEnabled && runtimeShaderSupported,
        onCheckedChange = { checked -> onChange { it.copy(blurEnabled = checked) } },
    )
}
