package demo.settings

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.utils.overScrollVertical

data class SearchItem(val id: String, val title: String, val summary: String? = null)

private data class SearchExit(val query: String, val resultId: String?)

// The overlay blocks touch through its exit. Each layer owns focus and semantics only while active.
private fun Modifier.searchLayer(active: Boolean) = focusProperties {
    onEnter = { if (!active) cancelFocusChange() }
}.focusGroup().then(if (active) Modifier else Modifier.clearAndSetSemantics { })

private fun LazyListScope.searchRows(entries: List<SearchItem>, enabled: Boolean, onResult: (String) -> Unit) {
    items(entries, key = { it.id }) { entry ->
        ArrowPreference(
            title = entry.title,
            summary = entry.summary,
            enabled = enabled,
            onClick = { onResult(entry.id) },
        )
    }
}

@Composable
fun GlassSearch(
    entries: List<SearchItem>,
    blurActive: Boolean,
    onResult: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trigger = remember { FocusRequester() }
    val queryState = remember { TextFieldState() }
    var expanded by remember { mutableStateOf(false) }
    var exit by remember { mutableStateOf<SearchExit?>(null) }
    var recent by rememberSaveable { mutableStateOf("") }

    fun close(resultId: String? = null) {
        if (!expanded) return
        // rc07 clears the field on both transitions. Keep the outgoing results until the next open.
        val query = queryState.text.toString()
        if (query.isNotBlank()) recent = query
        exit = SearchExit(query, resultId)
        expanded = false
    }

    val safe = WindowInsets.systemBars.union(WindowInsets.captionBar).union(WindowInsets.displayCutout)
    val horizontal = Modifier.windowInsetsPadding(safe.only(WindowInsetsSides.Horizontal))
    Scaffold(modifier = modifier, contentWindowInsets = safe) { padding ->
        Column(Modifier.fillMaxSize().searchLayer(!expanded).padding(padding)) {
            ArrowPreference(
                title = "Search settings",
                modifier = Modifier.focusRequester(trigger),
                enabled = !expanded,
                onClick = { exit = null; expanded = true },
            )
            LazyColumn(Modifier.fillMaxSize().overScrollVertical(), overscrollEffect = null) {
                searchRows(entries, enabled = !expanded, onResult = onResult)
            }
        }

        val list = rememberLazyListState()
        var bouncePx by remember { mutableFloatStateOf(0f) }
        GlassSearchOverlay(
            expanded = expanded,
            onDismissRequest = { close() },
            modifier = Modifier.searchLayer(expanded),
            horizontalInsetsModifier = horizontal,
            label = "Setting name or description",
            topInsets = safe.only(WindowInsetsSides.Top),
            blurEnabled = blurActive,
            queryState = queryState,
            scrollOffset = {
                when {
                    list.layoutInfo.totalItemsCount == 0 -> 0f
                    list.firstVisibleItemIndex == 0 -> list.firstVisibleItemScrollOffset - bouncePx
                    else -> Float.MAX_VALUE
                }
            },
        ) { text ->
            val query = (exit?.query ?: text).trim()
            val results = remember(entries, query) {
                if (query.isEmpty()) emptyList() else entries.filter {
                    it.title.contains(query, ignoreCase = true) || it.summary?.contains(query, ignoreCase = true) == true
                }
            }
            LaunchedEffect(query) { list.scrollToItem(0) }
            LazyColumn(
                modifier = Modifier.fillMaxSize().then(horizontal)
                    .windowInsetsPadding(safe.only(WindowInsetsSides.Bottom))
                    .overScrollVertical(onOffsetChanged = { bouncePx = it }),
                state = list,
                overscrollEffect = null,
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding() + GlassSearchOverlayDefaults.BarHeight +
                        GlassSearchOverlayDefaults.VerticalPadding * 2,
                ),
            ) {
                when {
                    query.isEmpty() && recent.isNotEmpty() -> item {
                        ArrowPreference(
                            title = "Restore last search",
                            summary = recent,
                            enabled = expanded,
                            onClick = { queryState.setTextAndPlaceCursorAtEnd(recent) },
                        )
                    }
                    query.isEmpty() -> item { Text("Enter a search term", Modifier.padding(16.dp)) }
                    results.isEmpty() -> item { Text("No matching settings. Try a different term.", Modifier.padding(16.dp)) }
                    else -> searchRows(results, enabled = expanded, onResult = ::close)
                }
            }
        }

        exit?.let { action ->
            LaunchedEffect(action) {
                // Let the overlay release focus and hide the IME before handing off to either page.
                withFrameNanos { }
                if (action.resultId == null) trigger.requestFocus() else onResult(action.resultId)
            }
        }
    }
}
