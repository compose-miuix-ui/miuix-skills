package demo.settings

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerScope
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerInterceptionMode
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.pagerGestureOverride
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private val mailboxTabs = listOf("Inbox", "Archive")

@Composable
internal fun TabPagerHost(
    inbox: List<String>,
    archive: List<String>,
    modifier: Modifier = Modifier,
    crossAxisEnabled: Boolean = true,
    navigationEnabled: Boolean = true,
) {
    val pagerState = rememberPagerState { mailboxTabs.size }
    val scope = rememberCoroutineScope()
    val mode = if (crossAxisEnabled) PagerInterceptionMode.CrossAxis else PagerInterceptionMode.Native

    Column(modifier) {
        TabRow(
            tabs = mailboxTabs,
            selectedTabIndex = pagerState.currentPage,
            onTabSelected = { index ->
                if (navigationEnabled && index != pagerState.targetPage) {
                    scope.launch { pagerState.springAnimateToPage(index) }
                }
            },
        )
        TabPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            mode = mode,
            swipeEnabled = navigationEnabled,
        ) { page ->
            val messages = if (page == 0) inbox else archive
            LazyColumn(modifier = Modifier.fillMaxSize().overScrollVertical(), overscrollEffect = null) {
                items(messages.size) { index ->
                    Text(messages[index], Modifier.fillMaxWidth().padding(16.dp))
                }
            }
        }
    }
}

@Composable
internal fun TabPager(
    state: PagerState,
    modifier: Modifier = Modifier,
    mode: PagerInterceptionMode = PagerInterceptionMode.CrossAxis,
    swipeEnabled: Boolean = true,
    pageContent: @Composable PagerScope.(Int) -> Unit,
) {
    val fling = PagerDefaults.flingBehavior(state = state, snapAnimationSpec = PagerNavigationSpringSpec)

    // Removing a recognizer can cancel a snap between pages. These fixed tabs keep the nearest page.
    LaunchedEffect(state, mode, swipeEnabled) {
        if (state.pageCount > 0 && (state.isScrollInProgress || state.currentPageOffsetFraction != 0f)) {
            state.requestScrollToPage(state.currentPage)
        }
    }

    HorizontalPager(
        state = state,
        modifier = modifier.pagerGestureOverride(state, fling, mode = mode, enabled = swipeEnabled),
        userScrollEnabled = swipeEnabled && mode == PagerInterceptionMode.Native,
        pageNestedScrollConnection = if (mode == PagerInterceptionMode.CrossAxis) {
            PagerGestureNestedScrollConnection
        } else {
            PagerDefaults.pageNestedScrollConnection(state, Orientation.Horizontal)
        },
        flingBehavior = fling,
        beyondViewportPageCount = 1,
        pageContent = pageContent,
    )
}
