# 弹层、焦点与搜索

[English](../../../skills/miuix/references/overlays.md) · [中文目录](../SKILL.zh-CN.md)

先按任务决定交互范围：短选项用[下拉](preferences.md#dropdown)，需要集中确认用 Dialog，较长的补充内容用 BottomSheet。菜单跟随锚点；模态弹窗与搜索覆盖当前任务。OS4 优先使用[已有 Glass 实现](surfaces.md)，采样范围由表面背后的内容决定。

<a id="dialogs"></a>
## 确认、取消和返回

把对话框、底部面板及其草稿放在能覆盖完整交互周期的最近宿主。惰性行只负责发起操作。菜单依赖锚点，锚点消失时关闭。参考[设置页](../../../skills/miuix/assets/Settings.kt)和[可筛选入口](preferences.md#choices)。Android 需有[返回事件宿主](setup.md#android)。

- **隔离**：将 [DialogFocus](../../../skills/miuix/assets/DialogFocus.kt) 的 `background` 用于整个底页，根 `popupHost` 留在外面。打开时聚焦输入框或已选项，Tab 和 Shift+Tab 在可用控件间循环，Enter 激活按钮，Escape 关闭。触摸遮罩、键盘焦点和读屏语义分别处理。
- **恢复**：页面为每个入口保留一个 `DialogFocus`，在对应行调用 `triggerModifier()`。退场结束后调用 `restore()`，优先回到仍挂载的入口；入口消失或无法获焦时，改用已绑定的 `fallback`。跳转到新页面时由新页面接管焦点。自定义焦点框仅在 `LocalInputModeManager.current.inputMode == InputMode.Keyboard` 时绘制（若控件在触控模式下也会显示焦点态，可将入口的程序化焦点恢复限定在键盘模式），同时在两种模式下保持文本输入弹窗打开时自动聚焦输入框。
- **对话框和面板退场**：用 `show` 控制 Dialog 和 Sheet，关闭时把 `show` 设为 `false`，保留组合直到动画结束。退场期禁用操作，回调也检查最新状态。中途重新打开会取消退场，`onDismissFinished` 仅用于动画确实结束后的清理。
- **菜单退场**：`OverlayListPopup` 和玻璃菜单打开时会拦截外部点击并请求关闭，不触发底页操作。调用方管理 `show` 时，在 `onDismissRequest` 中将其设为 `false`。退场开始后旧菜单停止接收点击，后续触摸可到达底页或再次点开锚点。保留菜单内容、滚动位置和采样源到退场结束；`GlassDropdownPopup` 可在 `onDismissFinished` 清理。
- **材质**：玻璃弹窗负责采样。内部按需使用 `GlassCard`、`GlassTextField` 和 `GlassDialogButton`，设置行继续用 Preference。`WindowDialog` 由平台宿主承载；Android 使用独立窗口，Skiko 按宿主内分层处理，见[桌面窗口](optional.md#window)。
- **草稿**：参考 [NameEditor](../../../skills/miuix/assets/Settings.kt)，在稳定的页面作用域持有 `rememberTextFieldState` 和可恢复的编辑状态。只在主动打开时从已保存值初始化，重建时保留当前输入。取消、遮罩和返回共用放弃逻辑。同步提交先结束编辑再通知调用者；异步提交先锁定操作，成功再关闭，失败保留草稿供重试。
- **短窗口**：弹窗限高，滚动由内容实现。[DialogFocus.Panel](../../../skills/miuix/assets/DialogFocus.kt) 已处理纵向滚动和回弹。窗口较矮、键盘弹出或文本较长时，把正文和操作放在同一滚动区。预览可以截断，草稿保留全文。
- **操作**：按钮通常等宽、间隔 `12.dp`，空间不足时纵排。玻璃按钮的取消操作用默认角色，确认用 `Primary`，破坏性操作用 `Destructive`，文字跟随内容色。
- **底部面板**：`OverlayBottomSheet` 的内容回调无参数，`GlassBottomSheet` 的内容回调接收 `PaddingValues`。后者默认将头部排在正文上方，传入的内距为零。开启 `progressiveBlur` 后头部覆盖正文，把这份内距交给内容根或列表应用一次。底部另用 `WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom)` 避让。
- **Android 键盘避让**：保留 `defaultWindowInsetsPadding = true`，由面板应用 `imePadding()`，正文在剩余空间内滚动。若面板与停靠键盘之间出现间隙，按承载面板的窗口排查：
  - `OverlayBottomSheet` 或 `GlassBottomSheet` 在 Activity 窗口内显示时，先核对[该 Activity 的 `adjustResize` 配置](setup.md#ime)。若仍有间隙，再检查父层是否按键盘高度额外上移了面板。
  - `WindowBottomSheet` 使用独立的对话框窗口。除 Activity 的清单配置外，还要核对该窗口实际收到的 IME 边距。
- **面板滚动**：正文接入[纵向回弹](layout.md#overscroll)。开启渐进模糊时，`GlassBottomSheet` 通过嵌套滚动跟踪正文与标题的重叠；有 Pager 时可用 `scrollOffset` 返回当前页的像素偏移。允许下拉关闭时，保留面板的嵌套滚动与关闭手势。
- **面板头部操作**：`startAction` 和 `endAction` 按代际与[顶栏操作按钮](optional.md#top-bar-actions)保持一致。OS3（`OverlayBottomSheet`、`WindowBottomSheet`）使用 `IconButton` 和 `24.dp` 图标；OS4（`GlassBottomSheet`）使用 `GlassIconButton`，只将内部图标设为 `28.dp` 以保留完整点击范围。两个插槽都是 `Box` 而非 `RowScope`，同一侧放多个按钮时用 `Row` 排列（OS3 `IconButton` 不额外加间距，OS4 `GlassIconButton` 用 `Arrangement.spacedBy(8.dp)`）。`GlassBottomSheet` 开启 `progressiveBlur = true` 时，按钮继承头部的材质和直径，仅在正文滚入头部下方后显示玻璃表面、阴影和描边高光。`progressiveBlur = false` 时头部排在正文上方、不悬浮在滚动内容之上，并提供静止态头部上下文，使 `GlassIconButton` 继承头部按钮尺寸并保持静止态，不显示玻璃表面、阴影和描边高光。
- **返回**：先收起输入法或最上层弹层，再退出详情。

<a id="search"></a>
## 搜索与历史恢复

### 选择搜索入口

沿用应用已有的交互，根据搜索频率和范围选择入口。

| 用户任务 | 推荐入口 |
| --- | --- |
| 以浏览为主，按需搜索当前页面 | 推荐在[顶栏操作区](optional.md#top-bar-actions)放置放大镜。OS3 用 `IconButton`，OS4 用 `GlassIconButton`。图标用 `MiuixIcons.Symbol.Search`，提供本地化的操作名称。 |
| 以搜索为主 | 常驻搜索框。搜索需要独立返回栈或历史记录时，可设为独立目的地。 |
| 从设置分组打开搜索 | 可用 `ArrowPreference` 说明搜索范围，打开同一搜索界面。 |
| 筛选当前列表 | 在列表上方常驻 `InputField`，原地更新列表，保留标题和相关操作。 |
| 编辑显示名称等业务数据 | 行内单行设置用 `TextFieldPreference`，普通表面用 `TextField`，[玻璃弹层](surfaces.md)内用 `GlassTextField`。 |

OS3 展开式搜索把 `InputField` 放进 `SearchBar`，两者共用 `expanded` 和 `onExpandedChange`。输入框自带放大镜和清空操作，搜索栏负责水平留白。独立输入框由页面提供水平留白。

内嵌和独立输入框都通过 `onExpandedChange` 响应点击和焦点变化触发的展开请求。Android API 26–27 上，点击先展开输入框，再获取焦点。

### OS4 示例

将 [GlassSearch.kt](../../../skills/miuix/assets/examples/GlassSearch.kt) 和 [GroupedSettings.kt](../../../skills/miuix/assets/examples/GroupedSettings.kt) 放在同一模块、同一包下。`GlassSearch` 默认使用 `SearchEntry.TopBar`。传入 `entry = SearchEntry.SettingsRow`，可在分组上方用独立卡片显示搜索入口。

每个 `SearchGroup` 使用稳定且唯一的 ID 和本地化标题。`onResult` 只接收行 ID，因此每个 `SearchItem` 的 ID 须稳定且跨组唯一。按行标题和说明匹配，同名项用说明区分。数据变化时传入新列表。

```kotlin
val groups = listOf(
    SearchGroup(
        id = "display",
        title = "Display",
        rows = listOf(SearchItem("dark", "Dark mode"), SearchItem("size", "Text size"))
    ),
    SearchGroup(
        id = "battery",
        title = "Battery",
        rows = listOf(SearchItem("saver", "Power saving mode"), SearchItem("ultra", "Ultra saving mode"))
    )
)
GlassSearch(groups, blurActive, onResult)
```

搜索“mode”时，Display 组保留一行，Battery 组保留两行。浏览列表与结果列表共用[拼接卡片](groups.md#search)。

- **查询**：只做筛选时，直接读取 `GlassSearchOverlay` 内容回调中的查询词。两个重载都可传入外部 `queryState` 读取或设置输入。首次进入组合（含重建）和每次 `expanded` 改变时，组件都会清空输入。需要保留查询时，在关闭前保存。
- **历史**：示例去除首尾空白后再匹配。查询词仍有内容时，关闭搜索会保存输入原文。重开时输入框为空，点“Restore last search”（恢复上次搜索）才填入历史词。清空输入后保持焦点。
- **返回**：取消搜索后恢复浏览位置与入口焦点。选中结果时收起搜索，把 ID 交给调用方，由详情页接管焦点。浏览页离开组合时，由[导航宿主](navigation.md#tabs)按页面 ID 保留浏览位置和历史词。
- **继续搜索**：若要[返回搜索结果](navigation.md#return)，由搜索路由保留当前查询和结果列表位置。`GlassSearchOverlay` 未提供清空完成回调。需要跨重建保留输入、选区或键盘状态时，用受控输入框。

### 协调转场

页面、顶栏与搜索层共用一个 `expanded` 状态。将 `GlassSearchOverlay` 与浏览页的 `Scaffold` 并列，让浏览页淡出时搜索层保持可见。在组合阶段创建动画状态，在图层绘制时读取透明度：

```kotlin
val pageAlpha = rememberGlassSearchBarAlpha(expanded)
val pageModifier = Modifier.graphicsLayer { alpha = pageAlpha.value }
val foreground = Modifier.glassSearchBarTransition(expanded, blurActive) { 1f }
```

浏览页应用 `pageModifier`，`GlassTopAppBar.contentModifier` 接收 `foreground`。页面统一控制透明度，顶栏仅前景缩放和模糊，背景模糊带保持原位。若只淡出顶栏，页面保持不透明，顶栏转场改传 `{ pageAlpha.value }`。搜索层的 `blurEnabled` 与顶栏转场共用 `blurActive`。

- **输入**：焦点、读屏和返回由当前交互层处理。展开时聚焦输入框。外层导航保持挂载，让布局和采样稳定。被覆盖的栏位与底页一起隔离；若导航栏仍显示在搜索层上方，先收起搜索，再执行导航操作。
- **退场**：在搜索层的内容回调中筛选。退场期间，搜索层仍拦截底页触摸，筛选时沿用关闭前的查询词。数据可能变化时，同时保存结果快照。快速重开时取消上次待执行的清理。

### 结果布局

- **材质**：模糊生效时，默认的 `scrollMaterialThreshold = Dp.Unspecified` 让输入框和取消按钮始终呈玻璃态。若希望静止时显示纯色胶囊，可传入有限阈值，例如 `GlassSearchOverlayDefaults.VerticalPadding` 加首项顶距。结果滚入胶囊下方时，两者过渡为玻璃态。
- **边距**：组件自带返回处理和 IME 避让。`horizontalInsetsModifier` 作用于头部，结果列表单独应用相同的水平安全区和侧栏占位。`topInsets` 接收顶部安全区，`searchTopPadding` 接收[折叠胶囊的额外避让](layout.md#top-bar)。列表顶部 `contentPadding` 为这两项之和，加 `GlassSearchOverlayDefaults.BarHeight` 和两倍 `GlassSearchOverlayDefaults.VerticalPadding`。底部按可见栏和安全区预留。
- **滚动**：分别保存浏览列表和结果列表的滚动位置。分组标题与结果行共同决定滚动偏移量。列表为空、仅有一张历史卡片或仅有一条提示时，`scrollOffset` 返回 `0f`。有结果且 `firstVisibleItemIndex == 0` 时，返回 `firstVisibleItemScrollOffset - bouncePx`，其中[回弹位移](layout.md#overscroll)由 `onOffsetChanged` 提供。索引大于零时保持已滚动态，后续标题和行经过搜索栏时材质保持稳定。
- **结果**：查询为空时展示历史、建议或简短提示。示例用独立的 `Card` 展示历史词，提示用纯文本。查询变化时保持输入焦点。示例用 `requestScrollToItem(0)` 回顶，扩大搜索范围后，排在原结果之前的新分组也会显示在顶部。无匹配时保留查询，方便修改或清空。异步搜索提供加载与重试状态，只接收当前查询的响应。
