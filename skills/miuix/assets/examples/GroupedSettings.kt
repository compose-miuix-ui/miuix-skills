package demo.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

// Short group: the parent supplies 12.dp on both sides and spacing between groups.
@Composable
internal fun InsetSettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier) {
        SmallTitle(title, insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp))
        Card(content = content)
    }
}

// Long group: the list has no horizontal padding or spacing between items.
internal fun <T> LazyListScope.settingsGroup(
    group: String,
    title: String,
    rows: List<T>,
    id: (T) -> String,
    row: @Composable (T) -> Unit,
) {
    if (rows.isEmpty()) return
    item(key = "title:$group", contentType = "title") {
        SmallTitle(text = title)
    }
    items(
        count = rows.size,
        key = { "row:${group.length}:$group:${id(rows[it])}" },
        contentType = { "setting" },
    ) { index ->
        val colors = MiuixTheme.colorScheme
        val fill = colors.surfaceContainer
        val last = index == rows.lastIndex
        val top = if (index == 0) 16.dp else 0.dp
        val bottom = if (last) 16.dp else 0.dp
        val base = Modifier.fillMaxWidth().padding(
            start = 12.dp, end = 12.dp, bottom = if (last) 12.dp else 0.dp,
        )
        val joined = if (!last && fill.alpha == 1f) {
            base.drawBehind {
                if (size.height <= 0f) return@drawBehind
                val y = (size.height - 2f).coerceAtLeast(0f)
                drawRect(fill, Offset(0f, y), Size(size.width, size.height + 2f - y))
            }
        } else base
        val surface = if (top == 0.dp && bottom == 0.dp) {
            joined.background(fill)
        } else {
            joined.squircleSurface(fill, top, top, bottom, bottom)
        }
        CompositionLocalProvider(LocalContentColor provides colors.onSurfaceContainer) {
            Column(modifier = surface) { row(rows[index]) }
        }
    }
}
