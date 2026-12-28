# 自适应布局与安全区

[English](../../../skills/miuix/references/layout.md) · [中文目录](../SKILL.zh-CN.md)

生成器的 `compact` 始终用底栏，`adaptive` 在宽屏换成侧栏和固定顶栏。两者都处理系统安全区、表单限宽和各标签页的状态。主从双栏由应用根据内容和剩余宽度单独实现。

<a id="breakpoints"></a>
## 何时换侧栏

[共享模板](../../../skills/miuix/assets/Settings.kt) 用根 `BoxWithConstraints` 测量桌面标题栏等已占空间之外的可用区域。窗口形态决定是否倾向侧栏，安全区内的宽度决定是否放得下。下表的宽、高指父层给出的尺寸，剩余宽度再扣掉尚未消费的左右安全区。全屏应用若覆盖了 `LocalDensity`，先保存平台密度，用它将 `LocalWindowInfo.current.containerSize` 从 px 换为 dp，再按实际排版宽度判断内容能否放下。

| 条件 | 模板行为 |
| --- | --- |
| `compact` | 始终用底栏，可折叠大标题 |
| `adaptive`：扣除两侧安全区后至少剩 `600.dp`，且满足以下任一条件：宽 `>= 840.dp`、高 `< width × 1.2` | 侧栏，固定顶栏 |
| `adaptive` 的其余窗口 | 底栏，可折叠大标题 |

同样剩 `800.dp` 时，`840 × 1000 dp` 窗口左右共避让 `40.dp`，达到宽屏条件；`800 × 1000 dp` 无水平遮挡，但窗口较窄且偏高，使用底栏。

`adaptive` 模式下，两侧安全区为零时，`600 × 720 dp` 用底栏，`600 × 719 dp` 用侧栏。两套模板都以 `1200.dp` 父级宽度为侧栏展开阈值。OS3 直接跟随阈值，OS4 以此为默认值，允许手动切换。已有项目可沿用自己的断点，或按用户选择保留悬浮底栏。只为实际显示的栏录制背景、预留空间。

<a id="hierarchy"></a>
## 导航层级

以下结构适用于多个同级页面和详情栈。单页可省去栈和同级导航。只用点击切换标签时，可像模板一样让顶底栏共用一个页面 `Scaffold`。

```text
根主题 → Miuix Scaffold（仅承载浮层时 contentWindowInsets = WindowInsets(0)）
├─ 页面区域（OS4 整页采样）
│  ├─ 常驻侧栏：OS3 与内容并排；OS4 叠在内容上方
│  └─ 导航宿主（已有框架或 NavDisplay）
│     ├─ 主页：窄屏底栏 + 当前标签页或 HorizontalPager
│     │  └─ 各页 Scaffold → 顶栏 + 可滚动正文
│     └─ 详情：独立 Scaffold → 返回顶栏 + 正文，默认无主页底栏
└─ 根 popup host（含菜单、弹窗、底部面板和遮罩）
```

- **标签**：在宽窄分支外持有导航栈和选中 ID。[固定标签模板](../../../skills/miuix/assets/Settings.kt) 用 `rememberSaveable` 保存选中项，每页保留自己的列表和顶栏滚动状态。`SaveableStateProvider` 只包正文；共享 `Scaffold`、底栏和录制层保持挂载，让指示器从原位置过渡。[支持横滑](#pager)时，手势与点击共用一个 `PagerState`。[动态标签按 ID 定位](navigation.md#tabs)。
- **正文**：同一栈始终由同一个 `NavDisplay` 承载。保持正文宿主的调用位置；需要换位时，用 `remember` 持有 `movableContentOf`，移动整个宿主。仅复用同一个 Composable 函数和 `PagerState`，页内列表和草稿仍可能重建。转场中各页独立持有列表、滚动行为和顶栏采样源。
- **侧栏**：首次进入或跨过展开断点时采用默认值。同一区间内优先恢复用户的手动选择。[OS4 模板](../../../skills/miuix/assets/os4/SettingsShell.kt) 保存上一次断点区间，`LaunchedEffect` 只在区间变化时更新展开状态。
- **弹层**：保留根 `popupHost`。支持 `renderInRootScaffold` 的弹层默认由根宿主承载。只有内层弹层都有其他宿主时才可在内层设置 `popupHost = {}`。直接在 `BoxScope` 绘制的菜单放在[采样范围](surfaces.md#sampling)之外，给菜单留出完整显示区域。

<a id="insets"></a>
## 边距只算一次

同一原点的遮挡用 `union` 逐边取最大值，依次占位才相加。`SettingsApp`、`SettingsScreen` 的 `windowInsets` 表示**由页面处理的原始遮挡**。省略时读取整窗安全区。判断每条边时，先看父级是否已经标记消费。

| 父级处理 | 传给页面的值 |
| --- | --- |
| 未预留，或使用 `windowInsetsPadding`、`consumeWindowInsets` | 默认值或原始 Insets。断点测量用 `exclude(consumed)`；布局修饰符和 `Scaffold` 自动扣除已消费部分。 |
| 只用普通 `padding`，尚未标记消费 | 推荐同步使用 `consumeWindowInsets`，走上一行。若无法标记，只对未标记的边手动扣除一次，传余量。 |
| 普通 `padding` 已包办四边且未标记消费 | 传 `WindowInsets(0)`。这表示系统遮挡已处理，组件本身的最小留白仍然生效。 |

例如系统底距 `48.dp`，父层用 `windowInsetsPadding` 处理了 `20.dp`，页面仍接收 `48.dp`，实际再留 `28.dp`。若父层只使用普通 `padding(20.dp)`，则传 `28.dp`。两种路径选其一。

| 位置 | 做法 |
| --- | --- |
| 窗口 | 主页和详情都用 `WindowInsets.systemBars.union(WindowInsets.captionBar).union(WindowInsets.displayCutout)`。`union` 对同侧遮挡取最大值。桌面 `Column` 已预留的标题栏高度计入已占空间。 |
| [OS3 侧栏](../../../skills/miuix/assets/os3/SettingsShell.kt) | `NavigationRail` 在 `Row` 中占宽，处理 start 和上下安全区。`weight(1f)` 的内容消费已占的 start，保留 end。顶栏模糊生效时，录制整个剩余窗格。 |
| [OS4 侧栏](../../../skills/miuix/assets/os4/SettingsShell.kt) | `GlassNavigationRail` 悬浮，背景和录制层保持全宽。先用 `windowInsetsPadding` 避开系统区，再用独立的布局内距在 start 侧留出 `(Margin + ExpandedWidth) * progress`。自定义侧栏时换成实际宽度。 |
| 顶底栏 | 有栏用 `Scaffold` 实测栏高，空槽位保留对应安全区。设 `defaultWindowInsetsPadding = false` 后，两种顶栏仍会处理未消费的顶部 `systemBars`，水平避让由调用方负责。玻璃顶栏还需调用方处理顶部显示缺口、标题栏和 `MinTopInset`。父层已处理的边距要标记为已消费。 |
| 正文 | 模板给页面 `Scaffold` 传 `safe.only(WindowInsetsSides.Vertical)`，内容容器负责水平避让。列表通过 `contentPadding` 应用边距，用 `consumeWindowInsets` 标记已消费的空间。 |

**嵌套 Scaffold**：Pager 铺满窗格，将外层底栏的 `PaddingValues` 传给各页滚动内容。两层都以同一原点返回完整边距时，用 `remember(inner, outer) { mergeEdges(inner, outer) }` 在布局阶段逐边取最大值。见 [MergeEdges.kt](../../../skills/miuix/assets/examples/MergeEdges.kt)。

下拉刷新指示器需要居中时，刷新容器负责水平避让，列表只接收垂直边距。选择底栏或列表中的一层处理 `imePadding()`。

<a id="bottom-bar"></a>
## 贴底导航、悬浮导航与上下文操作

独立页面优先沿用组件的 `defaultWindowInsetsPadding`。Android 和 Desktop 的默认底距取导航栏、显示缺口、标题栏底距及以下最小间距中的最大值。`R` 是 `getRoundedCorner()` 返回的屏幕圆角半径。

| 栏位 | 已知 `R > 0.dp` | 半径为零或未知 |
| --- | --- | --- |
| `NavigationBar` | `(R * 0.25f).coerceAtMost(21.dp)` | `0.dp` |
| `FloatingNavigationBar`、`GlassNavigationBar`、`GlassActionBar` | `(R * 0.38f).coerceIn(12.dp, 28.dp)` | `21.dp` |

贴底栏还会调整标签留白和大底距下的导航项高度。父层已消费底距或调用方显式指定 `windowInsets` 时，模板改用 [bottomBarPadding](../../../skills/miuix/assets/Settings.kt) 处理水平和底部剩余空间，并关闭栏的默认处理。iOS 玻璃底栏有独立的主屏幕指示条适配，整窗场景交给组件处理。

- **切换页面**：`GlassNavigationBar` 拖动时预览，松手后提交，取消后恢复原选择。`capsuleMaxWidth = GlassNavigationBarDefaults.maxWidth(items.size)` 按项数限制胶囊宽度，尾部 `trailingAction` 和间距另算。
- **操作选中内容**：[GlassSelectionBars](../../../skills/miuix/assets/examples/GlassNavigation.kt) 在同一底部槽位用 `visible` 切换导航栏和 `GlassActionBar`，保留两栏的项目与采样源到退场结束。操作索引交给 `onAction`，保持原导航选中项。宽屏已有侧栏时，可单独放操作栏。
- **嵌入操作栏**：示例按整窗处理。若父层已消费部分底距或手动传入安全区，给两栏都设 `defaultWindowInsetsPadding = false`，在共同外层用模板中的 [bottomBarPadding](../../../skills/miuix/assets/Settings.kt) 统一避让：`Modifier.bottomBarPadding(safe, floating = true)`。`safe` 按[父层消费方式](#insets)传入。

<a id="top-bar"></a>
## 顶栏与内容联动

`expandable` 决定顶栏能否展开，`scrollBehavior` 控制滚动时的折叠进度。`adaptive` 模板按[换栏条件](#breakpoints)判断 `wide`。例如，两侧安全区为零时，`700 × 900 dp` 用可折叠大标题，`700 × 780 dp` 和 `840 × 1000 dp` 用固定的紧凑标题。单页应用也可沿用这一判断。

- **滚动**：普通竖屏首次进入时展开大标题。上滑先收起标题，再滚动正文。回到顶部后继续下拉，标题重新展开。内容较短时也保留可滚动的容器。
- **宽窄切换**：每页的列表状态和 `MiuixScrollBehavior()` 放在布局分支外。标题固定时仍跟踪嵌套滚动。切回可折叠标题时，若 `contentOffset < 0f`，标题保持收起。程序化跳转可能绕过嵌套滚动。例如 `scrollToItem(0)` 后，若要在列表顶部展开标题，还要把 `heightOffset` 和 `contentOffset` 重置为 `0f`。
- **顶栏参数**：[OS3](../../../skills/miuix/assets/os3/SettingsShell.kt) 的 `TopAppBar` 和 [OS4](../../../skills/miuix/assets/os4/SettingsShell.kt) 的 `GlassTopAppBar` 都传 `expandable = !wide` 和 `scrollBehavior = scroll`。OS4 另传 `isContentScrolled = list.canScrollBackward`，让按钮材质跟随正文的滚动状态。详情页在 `navigationIcon` 放[返回按钮](optional.md#back)。
- **[操作按钮间距](optional.md#top-bar-actions)**：`actions` 中的 OS3 按钮直接并排，不加额外内边距。OS4 只在相邻玻璃按钮之间留 `8.dp`。顶栏外侧边距保持不变。
- **OS4 侧栏**：通过 `GlassTopAppBar.contentModifier` 移动顶栏内容，正文同步避让，模糊带保持全宽。在 `WindowInsets.getLeft/getRight` 中按布局方向将 `progress` 应用于 start 侧。
- **对齐上下边缘**：顶栏和侧栏共用 `safe.union(WindowInsets(top = GlassNavigationRailDefaults.MinTopInset))`。默认最小顶距 `8.dp`，加上 `CollapsedTop` 后按钮与胶囊距窗顶至少 `12.dp`。展开侧栏的底距取安全底距与 `Margin` 的较大值。手动接管时，组件内部已留 `Margin`，外层用 `exclude(WindowInsets(bottom = GlassNavigationRailDefaults.Margin))` 补差额。
- **折叠胶囊**：显示玻璃侧栏时用 `titleAlpha = { rail.progress }`。收起且 `collapsedWidth > 0.dp` 时给 `centerObstructionStart` 传 `collapsedStart`，否则传 `Dp.Unspecified`。检查返回键、操作按钮和搜索框。
- **搜索避让**：给 `GlassSearchOverlay` 的 `searchTopPadding` 传入计算额外顶距的函数。常量取自 `GlassNavigationRailDefaults`。没有玻璃侧栏时返回 `0.dp`，有侧栏时返回 `(extra + CollapsedTop + CollapsedHeight + 4.dp) * (1f - rail.progress)`，结果列表同步避让。`topInsets` 传原始顶部安全区时，`extra = (MinTopInset - safeTop).coerceAtLeast(0.dp)`；已含最小顶距时，`extra` 为零。

<a id="overscroll"></a>
## 纵向与横向越界回弹

每个滚动区用一套回弹效果。使用 `.utils` 包的 `overScrollVertical` 或 `overScrollHorizontal` 时，给对应的滚动容器传 `overscrollEffect = null`，关闭 Compose 默认效果。

[共享模板](../../../skills/miuix/assets/Settings.kt)中，顶栏与列表共用 `scroll`。把 `overScrollVertical` 写在 `nestedScroll` 前面，让顶栏和列表先处理正常滚动，剩余拖动量交给回弹。下面的 `padding` 来自页面 `Scaffold`，`rows` 是设置行内容。

```kotlin
val list = rememberLazyListState()
val scroll = MiuixScrollBehavior()
val bar = scroll.state
val onOverscroll: (Float) -> Unit = remember(bar) { { bar.overscrollOffset = it } }

LazyColumn(
    state = list,
    modifier = Modifier.fillMaxSize()
        .overScrollVertical(onOffsetChanged = onOverscroll)
        .nestedScroll(scroll.nestedScrollConnection)
        .consumeWindowInsets(padding),
    contentPadding = padding,
    overscrollEffect = null,
) {
    item { SmallTitle("Appearance") }
    item { Card(Modifier.padding(horizontal = 12.dp)) { rows() } }
}
```

`onOffsetChanged` 在拖动和回弹期间以像素报告越界位移，舍入到同一像素的变化会合并。用报告值更新 `overscrollOffset`，让玻璃顶栏跟随回弹。位移与嵌套滚动量 `contentOffset`、标题高度偏移 `heightOffset` 分开维护。复位、卸载或更换回调时，仅当上次报告值非零，才向原回调补发 `0f`。新回调接收最近报告的位移。

| 滚动区 | 接法 |
| --- | --- |
| 带顶栏的表单 | `Column` 在 `nestedScroll` 后接 `.verticalScroll(rememberScrollState(), overscrollEffect = null)`，再给内容应用页面边距。 |
| 独立表单和弹窗 | 用 `.overScrollVertical().verticalScroll(rememberScrollState(), overscrollEffect = null)`。见 [DialogFocus.kt](../../../skills/miuix/assets/DialogFocus.kt)。 |
| 独立惰性列表 | `LazyColumn` 用 `Modifier.overScrollVertical()`，`LazyRow` 用 `Modifier.overScrollHorizontal()`。两者都传 `overscrollEffect = null`。 |
| 横向工具行 | `Row` 用 `.overScrollHorizontal().horizontalScroll(rememberScrollState(), overscrollEffect = null)`，与纵向顶栏各自处理滚动。 |
| 内置滚动的标签栏 | `GlassScrollableTabRow` 已有 `horizontalScroll`。在组件的 `modifier` 上加 `overScrollHorizontal()`，用 `CompositionLocalProvider(LocalOverscrollFactory provides null)` 仅包住该组件。见 [GlassHeaderTabs](../../../skills/miuix/assets/examples/GlassNavigation.kt)。 |
| 拖拽排序列表 | 按常规列表接入越界回弹、嵌套滚动与 `contentPadding`，并传 `MiuixScrollBehavior(canScroll = { !isDragging })`，在拖拽期间锁定顶栏折叠状态。 |
| 搜索结果和底部面板 | 各自持有列表状态，按[搜索层](overlays.md#search)或[底部面板](overlays.md#dialogs)的接口传递偏移。 |

**嵌套手势**：列表使用 `overScrollVertical` 时，按上例在列表上连接顶栏。外层 `PullToRefresh` 不再传 `topAppBarScrollBehavior`，避免回弹被计入正文滚动量。若刷新容器能处理本次下拉，纵向回弹会让路。底部面板仅在 `enableNestedScroll` 和 `allowDismiss` 均开启，且从内容顶部开始下拉时才可接管。一次拖动中途到达顶部，不会转为关闭面板。

验收回弹时按住拖动；用滚轮、键盘或触控板的滚轮事件验证普通滚动。

<a id="pager"></a>
## 横滑切页与跨轴拦截

标签页支持横向切换、页内列表纵向滚动时，优先使用跨轴拦截。列表还在惯性滚动时，可以横滑切页；新页还没停稳时，也能在已露出的区域竖滑列表。按**新一次拖动的方向**决定由哪个组件处理。仅通过点击切换标签的模板不需要 Pager。

### 横向拖动只交给一个手势处理器

`HorizontalPager` 默认使用 Compose 原生手势。添加 `pagerGestureOverride` 后，修饰符默认使用 Miuix 的 `PagerInterceptionMode.CrossAxis` 模式。修饰符、Pager 自身的滚动开关和嵌套滚动连接需要配套配置：

| 交互方式 | 横向手势处理方 | `pageNestedScrollConnection` |
| --- | --- | --- |
| `PagerInterceptionMode.CrossAxis` | 由 Miuix 处理翻页。设 `userScrollEnabled = false`，避免两个手势处理器同时处理同一次拖动。 | `PagerGestureNestedScrollConnection` 将竖向位移和速度留给页内内容，分页吸附期间也能竖滑。 |
| `PagerInterceptionMode.Native` | 修饰符不接管手势。设 `userScrollEnabled = true` 恢复 Compose 原生分页手势。 | `PagerDefaults.pageNestedScrollConnection(state, Orientation.Horizontal)` |
| 任一模式下临时禁止横滑 | 将修饰符的 `enabled` 和 Pager 的 `userScrollEnabled` 同时设为 `false`。 | 保留所选模式对应的连接。 |

修饰符和 Pager 共用同一个 `PagerState` 和同一个 `flingBehavior` 实例。要在竖向回弹时横滑切页，使用 [Miuix 回弹](#overscroll)或 `MiuixOverscrollFactory`。其他效果不保证能在回弹期间接管手势。

### 连接标签栏与列表

将 [TabPager.kt](../../../skills/miuix/assets/examples/TabPager.kt) 复制到已接入 Compose Foundation 和 `miuix-ui` 的模块。在 `MiuixTheme` 内有高度约束的窗格中调用 `TabPagerHost(inbox, archive)`，传入两组消息标题。宿主以 `TabRow` 作主级分类栏，每页各有一个 `LazyColumn`；用于次级切换或 OS4 页面时，按[标签栏选型](surfaces.md#tabs)选用对应组件。已有[标签宿主](navigation.md#tabs)时，复用其状态，直接调用 `TabPager`。两者都不依赖 `miuix-nav` 或 Glass。

示例用 `snapAnimationSpec = PagerNavigationSpringSpec` 创建 `PagerDefaults.flingBehavior`，让分页吸附和点击标签使用相同的弹簧参数。示例还设置 `beyondViewportPageCount = 1`，在可见区域两侧各预布局一页。预布局会增加布局开销，既不是跨轴拦截的必要条件，也不能替代嵌套滚动连接。

- **手势偏好**：示例默认开启跨轴拦截。已有应用沿用自己的默认值和存储策略。若允许用户[切换模式](preferences.md#rows)，[单独保存选择](setup.md#state)，不与模糊、平滑圆角或着色器能力绑定。通过 `crossAxisEnabled` 立即应用选择。关闭后恢复原生分页手势。
- **临时禁用**：[弹层接管输入](overlays.md#dialogs)时传 `navigationEnabled = false`，不改用户偏好。宿主既拦截标签点击，也向分页容器传入 `swipeEnabled = false`。只禁止横滑时，代码仍可发起翻页。
- **切页中断**：移除手势处理器后，即使页码不变，页面也可能停在两页之间。切换模式或交互权限时检查 `isScrollInProgress` 和 `currentPageOffsetFraction`，不必逐帧检查。示例中的标签顺序固定，使用 `requestScrollToPage` 对齐最近的一页。若产品要求撤销未完成的切换，则按 ID 恢复上次确认的标签。

## 按内容决定宽度

- 设置表单、长文在剩余窗格内居中限宽。模板用 `Box(contentAlignment = Alignment.TopCenter)`，子列表先用 `widthIn(max = 840.dp)` 设上限，再用 `fillMaxSize()` 填满限定区域。表单上限与换栏断点独立设置。
- 应用和模块列表可铺满剩余宽度；图标墙、图片和表格按最小单元宽度决定列数。只限制内容，背景和采样源仍铺满窗格。

## 何时拆主从双栏

列表和详情都放得下时再分栏。用窗口宽度减去两侧安全区和侧栏的**目标**占宽，得到 `available`。若父层已按目标值预留这些空间，就直接用剩余宽度。侧栏动画期间按目标占宽判断，避免按逐帧变化的宽度反复切换布局。

下例用[宽屏条件](#breakpoints)判断 `wide`，列表至少需要 `360.dp`，详情至少需要 `400.dp`，分隔线另占 `1.dp`。最小宽度由内容决定，这些数值不是库的固定断点。

```kotlin
val split = wide && available >= 360.dp + 1.dp + 400.dp
val master = (available * 0.36f).coerceIn(360.dp, 400.dp)
```

- `split` 为真时，目录宽度为 `master`，分隔线宽 `1.dp`，详情占剩余空间。仅在整窗坐标系下，给目录加回 start 安全区和侧栏占位，目录内部只处理 start，详情只处理 end。
- 各窗格用 `clipToBounds()`，窗格内导航转场用 `cornerClipRadius = 0.dp`。切回全屏单窗格时恢复[屏幕圆角](navigation.md#nav-corners)。胶囊遮到详情时补顶部空间；铰链遮挡时按两侧实际矩形布局。
- 同一选中 ID 在窄屏打开详情，在宽屏驱动详情窗格。无选择时显示空态，独立详情栈仍须有根页。详情覆盖主页时，点击常驻侧栏先退回对应根页。返回先关弹层，再退详情，最后退出。见[导航与恢复](navigation.md#nav)。
