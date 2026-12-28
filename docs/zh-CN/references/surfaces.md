# 组件选型、材质与采样

[English](../../../skills/miuix/references/surfaces.md) · [中文目录](../SKILL.zh-CN.md)

OS3 和 OS4 是两种应用样式，共用 `MiuixTheme`。以下包名都以 `top.yukonga.miuix.kmp` 开头：普通组件见 `.basic`、`.preference`、`.overlay`、`.menu`，玻璃组件见 `.glass`。

## 先决定交互，再选择材质

同级目的地用导航栏，当前页面内的分类用标签栏，针对选中内容的命令用操作栏。设置行与弹层分别选择：标准交互复用 [Preference](preferences.md#rows)，OS4 采样表面先查目标版本的 Glass 封装。现有插槽满足需求时直接复用，特殊内容只组合缺失部分。焦点和退出规则见[弹层指南](overlays.md)。

| 任务 | OS3 | OS4 |
| --- | --- | --- |
| 页面 | `basic.Scaffold` | 同样用 `basic.Scaffold`，按层录制背景 |
| 顶栏 / 返回、[操作](optional.md#top-bar-actions) | `TopAppBar` + 矩形 `textureBlur`，按钮用 `IconButton` | `GlassTopAppBar` / `GlassIconButton`，按钮继承顶栏材质 |
| 窄屏导航 | `NavigationBar` + `NavigationBarItem` 全宽模糊，或 `FloatingNavigationBar` + `FloatingNavigationBarItem` 只模糊胶囊 | `GlassNavigationBar`，用 `List<GlassNavigationItem>`、`selectedIndex` 和 `onSelect` |
| 宽屏导航 | 占位的 `NavigationRail` + `NavigationRailItem`；移除底栏但保留顶栏模糊 | `GlassNavigationRail` 与底栏复用同一份导航数据 |
| 页内分类 / 页面操作 | [TabRowWithContour 或 TabRow](#tabs)、`FloatingActionButton`、`FloatingToolbar` | [GlassSegmentedTabRow、GlassScrollableTabRow 或 GlassTabRow](#tabs)；`GlassFloatingActionButton` 和 `GlassFloatingToolbar` 采样下方内容 |
| 选中内容后的批量操作 | `FloatingToolbar` | [GlassActionBar](../../../skills/miuix/assets/examples/GlassNavigation.kt)，操作完成后回到原导航状态 |
| 页面分组 | `SmallTitle` → `Card` 或拼接卡片 | 正文沿用不透明卡片，玻璃表面内的分组用 `GlassCard` |
| 跳转、开关、复选、单选、滑杆 | `ArrowPreference`、`SwitchPreference`、`CheckboxPreference`、`RadioButtonPreference`、`SliderPreference` | 同样[优先用这些 Preference](preferences.md#rows)，包括玻璃弹层内的设置行 |
| 短文本单选 | `OverlayDropdownPreference` | `GlassDropdownPreference` 自带触发行，传入[菜单采样源](#sampling) |
| 带说明、图标或分组的选择 | `OverlayDropdownPreference` 或 `OverlaySpinnerPreference`，传 `entry` 或 `entries` | [GlassDropdownPreference](preferences.md#dropdown) 同样支持 `entry` 和 `entries`。需要独立确认或自定义布局时用 `GlassDialog` 或 `GlassBottomSheet` |
| 菜单与多级操作 | `OverlayDropdownMenu` 等适配锚点的菜单 | 核对 `BoxScope` 下的 `GlassIconDropdownMenu`、`GlassPopup`、`GlassDropdownPopup`、`GlassTransformPopup`、`GlassSecondaryPopup`，按锚点和内容选 |
| 搜索 | `SearchBar` + 结果列表 | [GlassSearchOverlay](overlays.md#search) + 结果列表，需要外部填词时传 `queryState` |
| 对话框、底部面板 | `OverlayDialog`、`OverlayBottomSheet` | `GlassDialog`、`GlassBottomSheet`，默认用最外层 `Scaffold` 的弹层宿主。[独立窗口各建宿主](optional.md#window) |
| 弹层内的卡片、输入和[操作](overlays.md#dialogs) | `Card`、`TextField`、`Button` / `TextButton`，面板头部和工具图标用 `IconButton` | `GlassCard`、`GlassTextField`、`GlassDialogButton` + `Text`，面板头部和工具图标用 `GlassIconButton` |

**生成单套样式**：[OS3](../../../skills/miuix/assets/os3/SettingsShell.kt) 只为[普通栏模糊](blur.md)录制正文；[OS4](../../../skills/miuix/assets/os4/SettingsShell.kt) 按下表分层录制。两者共用 [Settings.kt](../../../skills/miuix/assets/Settings.kt)。

<a id="dual-style"></a>
### 运行时切换样式

从[单样式模板](setup.md)起步，保留一份 [Settings.kt](../../../skills/miuix/assets/Settings.kt) 和一份 [DialogFocus.kt](../../../skills/miuix/assets/DialogFocus.kt)。将 [DualStyle.kt](../../../skills/miuix/assets/examples/DualStyle.kt) 和两套样式实现放在同一源集、同一包。把 [OS3 文件](../../../skills/miuix/assets/os3/SettingsShell.kt)命名为 `Os3Shell.kt`，[OS4 文件](../../../skills/miuix/assets/os4/SettingsShell.kt)命名为 `Os4Shell.kt`，避免 JVM 文件类重名。合并两套依赖。

- 由模板提供主题时，用 `DualStyle(value, onChange, style)` 代替 `SettingsApp`。
- 宿主已提供主题时（如 [SettingsWindow.kt](../../../skills/miuix/assets/desktop/SettingsWindow.kt)），在共享模块中把示例里的 `SettingsHost` 和 `when (style)` 提取为页面组件。用该组件代替 `SettingsScreen`，透传 `modifier` 和 `windowInsets`，避免再套一层 `SettingsTheme`。

调用方持有 `SettingsStyle.OS3` 或 `SettingsStyle.OS4`、业务数据和导航栈。页面宿主保留当前标签、滚动状态和名称草稿；栏、弹层与采样源随样式重建。

### 导航与上下文操作

[GlassSelectionBars](../../../skills/miuix/assets/examples/GlassNavigation.kt) 演示两种栏如何共享正文采样源。[栏位布局](layout.md#bottom-bar)说明底距和限宽。

切换目的地用 `GlassNavigationBar` 或 `GlassNavigationRail`。选中内容后执行分享、删除等一次性操作，用 `GlassActionBar`。它同样接收 `List<GlassNavigationItem>`，但只在按压时高亮。`onAction` 接收操作索引，用当前操作列表解析，导航选中项保持不变。纯图标项提供 `contentDescription`。

在同一底部槽位用 `visible` 切换导航栏和操作栏，保留两者的组合。操作栏接替底栏时传 `enterDelayMillis = 100L`，独立搭配侧栏或顶部导航时沿用 `0L`。延迟只用于完全隐藏后的入场，退场中重新显示会直接折返。顶栏同步切换时用 `showAlternateButtons`、`alternateNavigationIcon` 和 `alternateActions`，备用插槽传 `null` 沿用原按钮，传 `{}` 隐藏该侧按钮。

`GlassIconButton` 默认采用顶栏尺寸、材质、`GlassTopAppBarDefaults.buttonFill()` 和 `GlassShadows.Regular`，而 `GlassNavigationBar.trailingAction` 在胶囊外自行控制尺寸与表面；为底栏旁放置独立圆形 `trailingAction` 按钮时，应显式传入 `size = GlassNavigationBarDefaults.Height`、底栏的 `backdrop`、`material = GlassNavigationBarDefaults.material()`、`stroke = GlassNavigationBarDefaults.stroke()`、`shadow = GlassShadows.Float`、匹配的回退 `fill` 以及 `28.dp` 内部图标。

<a id="tabs"></a>
### 按层级与样式选择标签栏

两代样式都同时提供“连体轨道次级切换”和用于更宽分类导航的标签栏。

- **OS3 `TabRowWithContour`（次级切换与顶栏头部）**：带外轮廓轨道与滑动指示器。优先用于页内分组切换（如时间粒度或模式切换）以及常驻顶栏 `bottomContent`。
- **OS3 `TabRow`（主级分类）**：基于 `LazyRow` 的开放式横向标签栏，用于页面主级分类或较长的可滚动分类条。
- **OS4 `GlassSegmentedTabRow`（2–4 个固定等宽切换的默认首选）**：对应 OS3 的 `TabRowWithContour`。用于视图、模式或时间粒度等互斥切换，以及 `GlassTopAppBar.bottomContent` 或 `GlassBottomSheet.headerBottomContent` 中的少量固定分类。连体轨道与滑动指示器将选项收束为一体化的连续切换控件。放在玻璃头部时，按滚动状态驱动 `surfaceAlpha`（静止 `0f`，滚动后 `1f`）以继承头部采样源；放在静态正文流中时，传未挂载的 `rememberLayerBackdrop()`、`surfaceAlpha = 0f` 和 `shadow = null`，以平贴正文的 OS4 静止轨道与滑动指示器呈现。
- **OS4 `GlassScrollableTabRow`**：标签较多、动态增减或文案长短不一、需要横向滚动时使用。每个胶囊在最小宽度之上按文案自适应宽度，按[越界回弹](layout.md#overscroll)接入 `overScrollHorizontal()` 和 `LocalOverscrollFactory provides null`。
- **OS4 `GlassTabRow`（适用场景较窄）**：彼此独立的等宽玻璃胶囊。用于需要呈现为独立筛选/排序芯片的 2–4 项固定条件，或明确需要 `GlassTabRowDefaults.primaryColors()`（主题色强调选中）以及更矮的 `GlassTabRowDefaults.NeutralHeight`（`35.dp`）配 `GlassTabRowDefaults.neutralColors()` 的场景。

<a id="sampling"></a>
## OS4：谁读取哪一层

`bars`、`behindRail` 和 `page` 是 [OS4 模板](../../../skills/miuix/assets/os4/SettingsShell.kt)中的采样源变量。录制范围应覆盖控件可能经过的整个区域，包括转场过程。

| 使用方 | 录制内容 | 排除 |
| --- | --- | --- |
| 顶栏、底部导航栏、`GlassActionBar`、工具栏、FAB | `bars`：全宽不透明正文 | 各栏和 FAB 本身，包括正在退场的栏 |
| 悬浮侧栏 | `behindRail`：页面和顶栏，包括转场画面 | 侧栏和窗口弹层 |
| `GlassDialog`、`GlassBottomSheet` | `page`：整页，含所有可见的顶栏、底栏和侧栏 | 弹层宿主、遮罩和弹层自身 |
| `GlassDropdownPreference`、`GlassDropdownPopup`、`GlassPopup` | 首选 `page`。局部源须覆盖菜单弹出、翻转和移动后的完整区域 | 当前弹层宿主及菜单自身 |
| `GlassTransformPopup`、`GlassIconDropdownMenu` | 展开时用含栏位的 `page`。后者已为子菜单合成页面和一级菜单，传入的场景源只录页面 | 两级菜单自身 |
| 单独使用 `GlassSecondaryPopup` | 将页面源与一级菜单的独立录制叠加，保留到子菜单退场结束 | 二级菜单自身 |
| `GlassSearchOverlay` | 组件内部录制搜索内容。按[搜索布局](overlays.md#search)传入模糊开关、边距和滚动偏移 | 搜索栏及其模糊带 |

1. 把 `layerBackdrop(page)` 挂在根 `Scaffold` 的内容容器上，让 `popupHost` 留在录制范围外。`GlassDropdownPreference` 默认 `renderInRootScaffold = true`，菜单可采样 `page`。若改用内层宿主，须将该宿主移出录制范围，或换用不包含它的采样源。
2. [模糊生效](theme.md#blur)时创建采样源。每份源只挂一次 `layerBackdrop`，可供多个控件读取。正文先铺满窗格并填底，再避让侧栏和限宽。模板的 `bars` 用 `backgroundColor = surface`；`page` 和 `behindRail` 已包含完整正文，直接用 `rememberLayerBackdrop()`，宿主 `Scaffold` 设为透明。
3. 底栏在 Pager 外时可单独录制 Pager，各页为自己的顶栏录制正文。遇到纯色或重影，先查录制顺序、采样范围和遮罩层数。横线若随列表接缝移动，查[拼接补色](groups.md)。

<a id="fallback"></a>
### 模糊关闭时的回退（rc07）

用户关闭模糊或设备能力不足时，保留玻璃控件，停止应用负责的对应录制。`material = null` 仍可能采样背景。若只是关闭弹层，采样源保留到退场结束。例如 `GlassDropdownPreference` 在菜单卸载前就会回调 `onExpandedChange(false)`，因此让页面持有采样源。

| 组件 | 回退方式 |
| --- | --- |
| `GlassNavigationBar`、`GlassActionBar` | 显式传 `backdrop = null`，两者均以主题的 `surfaceContainer` 填充。 |
| `GlassNavigationRail`、玻璃 FAB 和工具栏 | 传 `backdrop = null`，使用组件的回退填充。自定义填充要保证图标和文字可读。 |
| `GlassDialog`、`GlassBottomSheet`、`GlassDropdownPreference`、`GlassDropdownPopup`、`GlassPopup` | 传 `backdrop = null`，使用不透明填充。 |
| `GlassTopAppBar` | 传 `backdrop = null` 停止采样。默认渐变遮罩仍随滚动和折叠变化，不会变成整栏不透明填充。推荐 `progressiveBlur = blurActive`；渐进模糊需要 `progressiveBlur = true` 且采样源有效。 |
| `GlassTabRow`、`GlassScrollableTabRow` | 可传 `backdrop = null`。放在玻璃头部时，还要检查从头部继承的采样源。 |
| `GlassSegmentedTabRow` | 要求非空 `Backdrop`。可传 `source ?: rememberLayerBackdrop()`，备用源仅作参数，保持未挂载。关闭时设 `surfaceAlpha = 0f`，保留轨道和选中态，并检查头部继承的源。 |
| `GlassTransformPopup`、`GlassSecondaryPopup` | `null` 可能沿用锚点的源。同步检查按钮和头部继承的源；用 `GlassIconDropdownMenu` 时还要检查显式传入的 `secondaryBackdrop`。 |
| `GlassSearchOverlay` | 显式传 `blurEnabled = blurActive`，使用 `glassSearchBarTransition` 时也传同一个值。两处默认均为 `true`，独立于页面的 `backdrop`。 |

**自定义表面**：rc07 的 `glassPanel` 先按实际形状裁切，再应用 `fallback`。传 `fallback = Modifier.background(fill)` 即可，`fill` 取不透明主题色。已有 `surface: @Composable (Shape) -> Modifier` 插槽时可用 `glassSurface(backdrop, GlassPopupDefaults.visuals())`。
