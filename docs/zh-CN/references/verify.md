# 版本核对与验收

[English](../../../skills/miuix/references/verify.md) · [中文目录](../SKILL.zh-CN.md)

<a id="version"></a>
## 核对实际版本

1. **确认工程解析的制品**。检查 UI 模块与目标构建变体，核对版本目录、锁文件和 `includeBuild` 替换。用 IDE 或同版源码包确认包名、重载、接收者、宿主和回调。
2. **复用应用结构**。先定位应用的主题、导航宿主和边距处理。示例展示如何组合 API，示例应用自定义的辅助函数不是库导出的接口。优先复用应用中的同类实现，或改写专题链接的随包示例。
3. **核对该版本提供的组件**。两代样式的标准设置行都优先用 [Preference 组件](preferences.md#rows)。[OS4 采样表面](surfaces.md#sampling)先查 Glass 封装，只组合缺失的行为。若当前版本缺少所需材质或宿主，说明限制。

新工程选择满足要求的 Miuix 版本，各模块保持一致。升级前核对弃用、模块迁移、平台门槛和本地补丁。仅在需要时查阅[同版源码](#sources)。

<a id="upgrade"></a>
## 升级到 0.9.5-rc08

| 检查项 | 迁移要点 |
| --- | --- |
| 依赖和[符号](optional.md#symbols) | 统一 Miuix 模块版本。直接使用 `material3-window-size-class` 时自行声明依赖。核对改名或移除的 `MiuixIcons.Symbol` 符号（如 `AppSettings` → `SettingsFill`、`HomeScreen` → `HomeFill` 以及已移除的 `Recent`；从 `0.9.5-rc06` 或更早版本升级时，还需处理 `BankCards` → `BankCardFill`、`BookmarkSelected` → `BookmarkFill`、`SelfieLine1` → `Selfie`、`WeatherForecastPlay` → `StartFill`、`Flashlight` → `FlashlightFill`，以及已移除的 `FingerprintFacePassword` 如 `Fingerprint`）。 |
| [平滑圆角](theme.md#corners) | `GlassShape` 使用 `extension` 代替 `smoothing`，同时检查位置参数（`1f` 表示普通圆弧，默认 `1.1f` 为平滑圆角）。自定义 `glassPanel` 回退已裁切，传填色即可。 |
| [顶栏和侧栏](layout.md#top-bar) | 手动布局时共用 `MinTopInset`，让顶部按钮、折叠胶囊和搜索区对齐。展开侧栏的底边距和安全区取最大值。 |
| [底栏](layout.md#bottom-bar) | 独立页面优先用组件默认底距。把当前目的地传给 `GlassNavigationBar`。单独处理 `GlassActionBar` 的操作，保留导航选中项。 |
| [玻璃下拉](preferences.md#dropdown) | `DropdownEntry` 用于分组，`DropdownItem` 提供说明、图标和逐项禁用。多组共用一个选中值时设置 `collapseOnSelection = true`。 |
| [ColorPalette](preferences.md#colors) | 移除 `indicatorRadius` 参数。选中圆环按所选色块尺寸自动缩放，不支持隐藏。 |
| [搜索](overlays.md#search) | 用 `queryState` 读取或填入搜索词。展开会清空输入框。历史词单独保存，由用户点选恢复。 |
| [导航返回](navigation.md#back) | 以实际出栈为返回提交的标志。跟手与取消回弹期间，下层页面的生命周期最多到 `STARTED`。出栈后，新栈顶可在动画结束前进入 `RESUMED`。 |

## 如何判断差异

从用户入口开始。首屏能否辨认主要对象并开始常用任务？沿操作核对状态、录制和绘制，检查操作结果，按需测试取消，再走完返回路径。重建页面后复验。

- **API 约束**：以目标版本的签名和实现为准。例如 `GlassSegmentedTabRow` 要求非空源，按[回退方式](surfaces.md#fallback)检查实际录制和绘制。
- **应用实现**：对照用户可见的承诺。例如开关说明覆盖顶底栏，关闭后自定义底栏仍绘制模糊，就要检查该分支是否读取了偏好。
- **设计选择**：断点、底栏样式和组件组合以项目需求为准。指出具体影响后再判断是否需要修改。

报告写明触发条件、源码位置、影响和建议，区分静态推断与运行时复现。

## 按改动选择检查

按工程说明用 Gradle wrapper 编译受影响的模块和目标。常见任务：Android `:app:compileDebugKotlin`，KMP Desktop `:shared:compileKotlinDesktop`，纯 JVM `:app:compileKotlin`。任务名和变体以工程为准。共享代码改动还要检查实际支持的 Android、iOS、Web 等目标。

| 场景 | 操作与预期 |
| --- | --- |
| 接入 | 用生成的 Gradle 片段验证源集及消费模块访问 `Settings.mode`。两套模板都有 Preference，纯 OS3 仅用普通组件和 Blur。Android 另查 [AAR 编译门槛、合并清单和返回宿主](setup.md#android)。 |
| 选型 | 检查开关、滑杆、复选、单选、行内输入（`TextFieldPreference`）和跳转行是否优先复用 Preference。OS3 中次级或顶栏头部切换使用 `TabRowWithContour`，主级分类条使用 `TabRow`。OS4 的标签栏（`GlassSegmentedTabRow`、`GlassScrollableTabRow` 或 `GlassTabRow`）、下拉、弹窗、面板和菜单均采用目标版本已有的 Glass 封装。双样式切回 OS3 时只创建普通组件；切换中保留选中项、列表位置与输入草稿。 |
| 主题 | 对已接入存储的应用，连续修改两个字段，等异步回写后重启并核对两个值。分别切换模糊和圆角，检查普通表面、自绘和可配置的玻璃形状。仅用于预览的调整不应改动已保存的偏好。 |
| Monet | 核对平台色与显式种子色。用同一种子色从 `TonalSpot` 的 2025 切到 `Rainbow`、`Cmf` 再切回，显示值依次为 2021、2026、2025。 |
| Android 宿主 | 按实际入口打开名称弹窗，系统返回后重开。让应用与系统使用相反的明暗模式，确认系统栏图标清晰。在明暗模式下分别核对冷启动遮罩与多任务卡片（含应用内覆盖主题时），确认启动明暗与多任务表面和当前主题保持一致。切换语言或旋转后，核对偏好、详情栈、草稿、触摸和键盘输入。混合 View 宿主检查 Insets 与 IME 回调。 |
| 宽窄切换 | 改变窗口形态。自适应模式下，分别跨过 `600.dp` 可用宽度、`840.dp` 和 `1200.dp` 父级宽度。最后一个阈值决定侧栏的默认展开状态。检查表单宽度、导航占位和标题避让。保留列表位置、选中项和草稿。同一宽度区间内重建，分别验证 OS4 侧栏能恢复手动展开和收起状态。 |
| 安全区 | 测试横屏缺口与系统栏同侧、父层已消费部分或全部边距。先核对父层给出的宽高和窗口形态，再核对剩余宽度。只改变同一条边的消费层时，实际避让总量保持一致。切换手势/三键、IME、RTL、大字体和长译文，确保末项和保存操作可达。 |
| 底栏与悬浮控件 | 逐一测试默认栏、自定义栏、FAB 和工具栏。滚动时关模糊，检查各组件的回退效果、选中项和手势。在联动 Pager 的底栏上点按切页，确认指示器在点击当帧立即起动；如有 `trailingAction` 玻璃按钮，确认材质和浮层阴影与底栏一致。换组件库或切到侧栏，确认旧栏专用录制和折射停止。重新开启后核对采样范围。 |
| [主页面转场](navigation.md#tabs) | 点击切页后，在动画结束前反向切换。快速短滑松手后，点击仍高亮的标签，确认停留在该页。核对指示器、最终页面和各页滚动位置。聚焦一行，直接翻页，期间保持焦点在导航栏之外。按回车，确认隐藏行未被触发。 |
| 侧栏动效 | 模板的底栏、OS3 普通侧栏和收起的 OS4 侧栏采用弹簧转场。保持窗口宽度，展开 OS4 侧栏后确认即时切页，收起后确认恢复动画。改变窗口大小后复验。 |
| [顶栏操作按钮](optional.md#top-bar-actions) | 按按钮边界而非图标边缘测量间距：OS3 为 `0.dp`，OS4 为 `8.dp`。滚动页面、切换模糊，间距应保持不变。隐藏两个按钮中的末尾按钮，剩余按钮移到原末尾按钮的位置，保留顶栏默认末端边距和完整的点击范围。 |
| 上下文操作 | 选择模式接替底栏时，检查操作栏和已配置的备用顶栏按钮。退出选择模式后仍显示原标签。快速切换时只有当前模式的控件响应。 |
| 分组下拉 | 分别选择普通配色与动态色，确认选中项互斥且菜单收起。独立多选组检查连续选择、禁用项和空组。关闭菜单后立即点击底页，验证新触摸由当前页面处理。 |
| OS3 模糊 | 开启模糊，让长列表滚过顶栏和贴底栏或悬浮栏。文字保持清晰，悬浮栏只模糊胶囊内部，切宽后顶栏仍有模糊效果。 |
| OS4 玻璃 | 靠近栏边打开下拉、二级菜单、Dialog 和 Sheet。核对采样背景，排查重影和重复遮罩。在 `GlassBottomSheet` 中核对头部 `GlassIconButton` 保持 `28.dp` 图标和完整点击范围：`progressiveBlur = true` 时仅在滚动后显示玻璃表面、阴影和描边高光，`progressiveBlur = false` 时保持静止态，不显示玻璃表面、阴影或描边高光。关闭模糊后分段标签和弹层仍可操作，一次返回只关一层。 |
| 设备能力 | 若覆盖 API 24–32，分别在该范围和 33+ 检查圆角与模糊。能力受限时显示禁用原因或隐藏入口，恢复后沿用各自偏好。 |
| [顶栏折叠](layout.md#top-bar) | 普通竖屏首次进入时大标题展开，上滑收起，回到顶部继续下拉展开。分别试短列表和长列表，切换标签后各页保留原位置。 |
| [自适应断点](layout.md#breakpoints) | 两侧安全区为零时，`600 × 720 dp`、`700 × 900 dp` 可展开；`600 × 719 dp`、`700 × 780 dp`、`840 × 1000 dp` 固定紧凑标题。分别在列表顶部和中途切宽再切回，检查标题与正文位置。 |
| [详情返回](optional.md#back) | OS4 的玻璃按钮内显示 `28.dp` 的 `ChevronBackward`。核对操作名称、RTL 方向和点击范围。连续进入两层详情，点一次返回上一级。 |
| [分组标题](groups.md#small-title) | 对照全宽列表和已有 `12.dp` 缩进的表单。使用默认行内距且起始侧没有前置内容时，标题与行文字起边都距正文起边 `28.dp`，标题上下各 `8.dp`。隐藏空组时一并移除组间距。 |
| [纵向越界](layout.md#overscroll) | 在列表首尾继续拖动，按住时观察位移，松手后正文回到原位。短内容也能回弹。反复拖动后检查滚动位置、顶栏材质和单次回弹效果。 |
| 横向与嵌套滚动 | 在横向标签栏和工具行两端拖动，松手后再点选，顶栏高度保持稳定。搜索结果、弹窗和面板回弹时底页保持原位。启用下拉刷新或下拉关闭时检查手势交接。 |
| [跨轴拦截](layout.md#pager) | 分别在列表惯性滚动和 Miuix 竖向回弹时横滑切页。在新页露出的区域立即竖滑。先确认页面还在横向移动，再确认第一次竖滑就让新页列表发生位移。吸附期间反向横滑。另测横向子控件、Shift+滚轮、触控板和无障碍翻页。 |
| [分页模式与中断](layout.md#pager) | 切换到原生分页模式，向两个方向横滑切页。若提供持久化，重启核对选择。两种模式下都在分页吸附期间打开弹层，横滑底页或点击底层标签都不应切页。关闭弹层后，预期标签页对齐且偏移归零，只有该页响应操作，点击和横滑切页均恢复正常。 |
| [搜索入口与返回](overlays.md#search) | 从顶栏或设置行展开，检查输入焦点与底页隔离。清空后继续输入。点选历史词恢复查询，选中同名结果之一并核对 ID。返回时核对[目标页面](navigation.md#return)和列表位置。 |
| 重开搜索 | **键盘**：按 Escape，退场期间确认焦点回到入口，按 Enter 重开。在空输入框中键入新词，确认输入内容和焦点保持稳定。**触摸**：退场期间点击入口，底页保持原位，搜索正常关闭。退场结束后再次点击，搜索重新展开，输入框为空。 |
| [分组搜索结果](groups.md#search) | 分别测试单行匹配、相邻两行匹配和跨组匹配。筛掉首尾行，核对顺序、外圆角和接缝。空组连同标题和间距一起移除。保持查询词不变，增删匹配行并将一行移至另一组。核对分组变化，点击移入的行，确认返回原 ID。 |
| 搜索栏材质 | 模糊生效且 `scrollMaterialThreshold` 有限时，让标题和结果行滚入搜索栏下方。越过阈值后，跨组滚动时胶囊保持玻璃态。仅显示历史卡片或提示时，越界回弹期间胶囊保持纯色。 |
| 搜索结果与转场 | 分别开关模糊，检查页面淡出、顶栏转场、外层导航稳定性及首末项避让。滚动中更换查询，确认结果回顶。在长列表顶部扩大搜索范围，确认新出现的首组位于顶部。测试无匹配，按需覆盖加载、过期响应、失败与重试。 |
| 批量操作与进度 | 选中两项后取消一项，提交前核对数量和受影响的 ID。退出后回到原标签。耗时操作检查当前阶段、可测量的进度以及失败后的恢复路径。 |
| 编辑 | 编辑中重建恢复草稿。分别用取消、遮罩、返回关闭，重开同一项显示已保存值。检查短窗口、IME 和退场中重新打开。 |
| [Android 底部面板与输入法](setup.md#ime) | 切换不同高度的停靠键盘。贴底面板与键盘之间应无间隙，当前输入框保持可见，确认操作可达。收起键盘后，面板应回到原位。 |
| 提交 | 连点保存只提交一次；取消后即使在退场期间点击保存，也保留原值。失败可重试，失效选项待重选后写回。破坏性操作说明后果并使用对应角色。 |
| 交互与无障碍 | 用触控、键盘和读屏核对名称、角色、当前值与禁用状态。开关支持拖动；每次单选只选中一项，复选可独立切换。装饰图标从朗读内容中略去。 |
| 弹窗焦点 | Tab 和 Shift+Tab 循环并跳过禁用按钮。Enter 激活当前按钮，Escape 关闭并还原焦点。触控关闭弹层后，确认非输入触发按钮恢复干净的静止外观，同时文本输入弹窗打开时自动聚焦输入框。退场时再按返回，底页保持原位。过滤或移除原入口后关闭，焦点落到常驻目标。 |
| 滑杆 | 分别验证等距分步、关键点磁吸、拖动中断和辅助功能调值。精确输入覆盖上下限、越界、空值、取消和重建。 |
| 拼接卡片 | 空组连同标题消失。测试单行、双行、多行、过滤首尾和展开收起。组 ID 和行 ID 含冒号时键仍唯一。慢滚过模糊带检查横线、补色外溢和半透明层重叠。 |
| 导航 | 过滤或重排标签后，测试快捷方式与深链目标可见、隐藏及空列表。由快捷方式进入详情再重建，保留详情；再次发送同一入口时响应新请求。快速切换时指示器连续，各页滚动位置独立。 |
| [导航转场圆角](navigation.md#nav-corners) | 打开详情，滑动返回并中途取消，观察页面前缘。手机和宽屏全屏单栏跟随系统圆角，半径为零时保持直角。小窗、分屏和多栏内的独立窗格用直角，转场限制在各自边界内。切回全屏后核对圆角、当前详情和返回路径。 |
| 多栈与退场 | 两个标签打开同一记录，切换后各自恢复。连续点击旧页返回只退一层，退场页不能再打开子页。出栈首帧清空数据的页面，在退场动画期间持续渲染稳定的只读快照并保持交互禁用，按钮外观保持稳定。出栈后立即切换标签，返回并重新打开记录，检查新页面状态。用不同模块的同名路由做同帧替换，核对保存键。 |
| 嵌套返回 | 让外层栈停在根页，隐藏标签停在详情页。当前标签在根页时，系统返回交给外层宿主，隐藏栈保持不变。再在当前标签打开详情，分别测试系统返回和已启用的页内滑动。拖过中点后取消：两栈不变，下层页面最多到 `STARTED`。提交：只有当前栈退一层，新栈顶可交互。 |
| [图标风格](optional.md#icon-style) | 按实际尺寸比较同组图标的轮廓和字重。底栏、侧栏的导航项优先用填充图标，其他操作优先用描边图标。逐项点选，再切换宽窄布局，核对图标与标签是否对应。 |
| 图标与窗口 | 核对图标操作名称、明暗和 RTL。JVM 测试拖动、最大化、全屏；分别从父窗口和独立子窗口打开弹窗和菜单，确认各自承载。使用默认装饰时，Linux 回退后只显示系统标题栏。 |

性能变更用相同数据和操作比较组合、测量与帧耗时。交付时区分编译、渲染、交互和真机结果，列出未覆盖的目标。

<a id="sources"></a>
## 按需核对上游源码

操作步骤和 Kotlin 示例已随技能安装。下列链接指向 Miuix [v0.9.5-rc08](https://github.com/compose-miuix-ui/miuix/tree/v0.9.5-rc08)（[14a5fe7c](https://github.com/compose-miuix-ui/miuix/commit/14a5fe7c8f897f65f3041bc3348b19a1b7fc89cd)），不是包内文件。若应用解析到其他版本，改查对应标签或提交，不以 `main` 为准。

- **构建与兼容性**：[版本目录](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc08/gradle/libs.versions.toml)、[接入指南](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc08/docs/zh_CN/guide/getting-started.md)
- **图标与桌面**：[符号图标](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc08/docs/zh_CN/guide/icons.md)、[窗口接入与 ProGuard](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc08/docs/zh_CN/guide/miuix-window.md)
- **导航与布局**：[导航层级与栏位布局](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc08/example/shared/src/commonMain/kotlin/AppContent.kt)、[边距与顶栏](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc08/example/shared/src/commonMain/kotlin/utils/PageUtils.kt)
- **分页手势**：[模式与输入支持](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc08/docs/zh_CN/guide/utils.md)、[手势接管与嵌套滚动](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc08/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/utils/PagerGestureUtils.kt)
- **材质与列表**：[设置页与模糊](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc08/example/shared/src/commonMain/kotlin/SettingsPage.kt)、[玻璃表面](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc08/example/shared/src/commonMain/kotlin/GlassPage.kt)、[拼接卡片与接缝](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc08/example/shared/src/commonMain/kotlin/component/GroupedCardItems.kt)
