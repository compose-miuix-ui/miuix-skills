# 弹层、焦点与搜索

[English](../../../skills/miuix/references/overlays.md) · [中文目录](../SKILL.zh-CN.md)

先按任务决定交互范围：短选项用[下拉](preferences.md#dropdown)，需要集中确认用 Dialog，较长的补充内容用 BottomSheet。菜单跟随锚点；模态弹窗与搜索覆盖当前任务。OS4 优先使用[已有 Glass 实现](surfaces.md)，采样范围由表面背后的内容决定。

<a id="dialogs"></a>
## 确认、取消和返回

把对话框、底部面板及其草稿放在能覆盖完整交互周期的最近宿主。惰性行只负责发起操作。菜单依赖锚点，锚点消失时关闭。参考[设置页](../../../skills/miuix/assets/Settings.kt)和[可筛选入口](preferences.md#choices)。Android 需有[返回事件宿主](setup.md#android)。

- **隔离**：将 [DialogFocus](../../../skills/miuix/assets/DialogFocus.kt) 的 `background` 用于整个底页，根 `popupHost` 留在外面。打开时聚焦输入框或已选项，Tab 和 Shift+Tab 在可用控件间循环，Enter 激活按钮，Escape 关闭。触摸遮罩、键盘焦点和读屏语义分别处理。
- **恢复**：页面为每个入口保留一个 `DialogFocus`，在对应行调用 `triggerModifier()`。退场结束后调用 `restore()`，优先回到仍挂载的入口；入口消失或无法获焦时，改用已绑定的 `fallback`。跳转到新页面时由新页面接管焦点。将自定义焦点框限定在 `LocalInputModeManager.current.inputMode == InputMode.Keyboard`（若自定义控件无论输入模式都会绘制焦点态，触控关闭后也可跳过对非输入入口的程序化聚焦），同时保持文本输入弹窗打开时在两种模式下均自动聚焦输入框。
- **对话框和面板退场**：用 `show` 控制 Dialog 和 Sheet，关闭时把 `show` 设为 `false`，保留组合直到动画结束。退场期禁用操作，回调也检查最新状态。中途重新打开会取消退场，`onDismissFinished` 仅用于动画确实结束后的清理。
- **菜单退场**：`OverlayListPopup` 和玻璃菜单打开时会拦截外部点击并请求关闭，不触发底页操作。调用方管理 `show` 时，在 `onDismissRequest` 中将其设为 `false`。退场开始后旧菜单停止接收点击，后续触摸可到达底页或再次点开锚点。保留菜单内容、滚动位置和采样源到退场结束；`GlassDropdownPopup` 可在 `onDismissFinished` 清理。
- **材质**：玻璃弹窗负责采样。内部按需使用 `GlassCard`、`GlassTextField` 和 `GlassDialogButton`，设置行继续用 Preference。`WindowDialog` 由平台宿主承载；Android 使用独立窗口，Skiko 按宿主内分层处理，见[桌面窗口](optional.md#window)。
- **草稿**：参考 [NameEditor](../../../skills/miuix/assets/Settings.kt)，在稳定的页面作用域持有 `rememberTextFieldState` 和可恢复的编辑状态。只在主动打开时从已保存值初始化，重建时保留当前输入。取消、遮罩和返回共用放弃逻辑。同步提交先结束编辑再通知调用者；异步提交先锁定操作，成功再关闭，失败保留草稿供重试。
- **短窗口**：弹窗限高，滚动由内容实现。[DialogFocus.Panel](../../../skills/miuix/assets/DialogFocus.kt) 已处理纵向滚动和回弹。窗口较矮、键盘弹出或文本较长时，把正文和操作放在同一滚动区。预览可以截断，草稿保留全文。
- **操作**：按钮通常等宽、间隔 `12.dp`，空间不足时纵排。玻璃按钮的取消操作用默认角色，确认用 `Primary`，破坏性操作用 `Destructive`，文字跟随内容色。
- **底部面板**：`OverlayBottomSheet` 的内容回调无参数，`GlassBottomSheet` 的内容回调接收 `PaddingValues`。后者默认将头部排在正文上方，传入的内距为零。开启 `progressiveBlur` 后头部覆盖正文，把这份内距交给内容根或列表应用一次。默认宿主已处理 IME，底部另用 `WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom)` 避让。
- **面板滚动**：正文接入[纵向回弹](layout.md#overscroll)。开启渐进模糊时，`GlassBottomSheet` 通过嵌套滚动跟踪正文与标题的重叠；有 Pager 时可用 `scrollOffset` 返回当前页的像素偏移。允许下拉关闭时，保留面板的嵌套滚动与关闭手势。
- **面板头部操作**：`startAction` 和 `endAction` 按代际与[顶栏操作按钮](optional.md#top-bar-actions)保持一致。OS3（`OverlayBottomSheet`、`WindowBottomSheet`）使用 `IconButton` 和 `24.dp` 图标；OS4（`GlassBottomSheet`）使用 `GlassIconButton`，只将内部图标设为 `28.dp` 以保留完整点击范围。两个插槽都是 `Box` 而非 `RowScope`，同一侧放多个按钮时用 `Row` 排列（OS3 `IconButton` 不额外加间距，OS4 `GlassIconButton` 用 `Arrangement.spacedBy(8.dp)`）。`GlassBottomSheet` 开启 `progressiveBlur = true` 时，按钮继承头部的材质和直径，仅在正文滚入头部下方后显示玻璃表面、阴影和描边高光。`progressiveBlur = false` 时头部排在正文上方、不悬浮在滚动内容之上，`GlassIconButton` 保持静止态，不显示玻璃表面、阴影和描边高光。rc07 在 `progressiveBlur = false` 时不提供头部上下文；除非工程解析的版本已自动提供静止态头部上下文，否则保持 `backdrop = null` 并传 `surfaceAlpha = 0f`、`stroke = null` 和 `shadow = null`。
- **返回**：先收起输入法或最上层弹层，再退出详情。

<a id="search"></a>
## 搜索与历史恢复

只按输入筛选时，直接使用 `GlassSearchOverlay` 内容回调的 `query`。需要读取输入或点选历史词时，两个重载都可传 `queryState = rememberTextFieldState()`。**外部持有不等于自动恢复**：首次进入组合（包括重建）和每次 `expanded` 改变时，组件都会清空这份 `TextFieldState`。在展开前预填或仅依赖输入框自身保存，都可能丢掉查询。

[GlassSearch.kt](../../../skills/miuix/assets/examples/GlassSearch.kt) 是带 `Scaffold` 的单窗格页面。调用 `GlassSearch(entries, blurActive, onResult)`，传入 `SearchItem(id, title, summary)` 列表。标题与说明用于匹配，稳定且唯一的 `id` 用于列表键和 `onResult`。同名结果用说明区分。数据变化时传入新列表。

示例筛选时去除查询词首尾空白。关闭时，输入含非空白字符才用原文更新历史；空串或纯空白输入保留原有历史。普通关闭后恢复入口焦点；选择结果后把 ID 交给调用方，由详情页接管焦点。再次展开时输入框为空。有历史词时，用户点“Restore last search”（恢复上次搜索）才填入。搜索页离开组合时，由仍在组合中的[导航宿主](navigation.md#tabs)按页面保存历史。

- **编辑中断**：若要恢复尚未提交的输入，清空前在页面或路由状态中另存快照。rc07 没有清空完成回调。要求无缝保留输入、选区或键盘时，沿用受控搜索框并复用玻璃材质。
- **焦点与返回**：只让当前可见页面响应搜索操作和返回。展开时聚焦输入框，底页的点击、焦点和读屏语义都应隔离。全屏搜索覆盖整个页面时，将底栏或侧栏一并纳入隔离范围；若页内搜索让栏位继续可见，点击栏位操作前先收起搜索。展开搜索时不要卸载外层 `GlassNavigationBar` 或 `GlassNavigationRail`，否则会改变安全区占位引发跳动并中断采样。从详情返回时核对焦点和键盘。
- **退场**：搜索层与菜单不同，退场期间仍挡住底页触摸。需要保留旧结果到动画结束时，收起前另存结果，快速重开时取消上次清理。

### 结果布局

- **材质与转场**：`GlassSearchOverlay` 默认重载传 `scrollMaterialThreshold = Dp.Unspecified`，搜索栏与取消按钮在任意滚动位置都保持玻璃态。若希望两者在未滚动时保持实色、无阴影和高光，改传有限的 `scrollMaterialThreshold`（如 `GlassSearchOverlayDefaults.VerticalPadding` 加首项顶距）。外层 `Scaffold` 通过 `Modifier.graphicsLayer { alpha = rememberGlassSearchBarAlpha(expanded).value }` 淡出时，将 `Modifier.glassSearchBarTransition(expanded, blurEnabled) { 1f }` 传给 `GlassTopAppBar.contentModifier`，只对前景内容做缩放和模糊而不缩放背景模糊带，也避免外层与顶栏二次乘以透明度（仅淡出顶栏自身时再传对应的透明度回调）。
- 组件自带返回处理和 IME 避让。`horizontalInsetsModifier` 只作用于头部，结果列表单独应用相同的水平安全区和侧栏占位。
- 将顶部安全区传给 `topInsets`，[折叠胶囊的额外避让](layout.md#top-bar)传给 `searchTopPadding`。内容回调只收到查询字符串。结果列表的顶部 `contentPadding` 为安全顶距 + 胶囊避让 + `GlassSearchOverlayDefaults.BarHeight` + 两倍 `GlassSearchOverlayDefaults.VerticalPadding`，底部按可见栏与安全区预留。
- `scrollOffset` 返回结果列表的像素偏移，无可滚动结果时固定返回 `0f`（防止空页或仅有占位项时向上越界回弹越过 `scrollMaterialThreshold`）。让玻璃效果跟随[越界回弹](layout.md#overscroll)时，用结果列表的 `onOffsetChanged` 更新 `bouncePx`。`firstVisibleItemIndex == 0` 时返回 `firstVisibleItemScrollOffset - bouncePx`；首项滚出后保持已滚动状态。这样每行经过视口顶边时，搜索栏材质都保持稳定。
- 查询变化时结果回顶。分别呈现初始内容、加载、无匹配、错误和结果列表。搜索框和顶栏转场共用[模糊开关](surfaces.md#fallback)。
