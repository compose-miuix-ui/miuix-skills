# 导航、返回与页面恢复

[English](../../../skills/miuix/references/navigation.md) · [中文目录](../SKILL.zh-CN.md)

只换界面时沿用项目的导航。需要 Miuix 转场和返回栈时再引入 `miuix-nav`。先确定[哪些页面共用返回栈](#nav)，再按[宿主边界](#nav-corners)选转场圆角。多个入口见[标签与外部入口](#tabs)。

<a id="nav"></a>
## 从列表进入详情

[NotesHost.kt](../../../skills/miuix/assets/examples/NotesHost.kt) 演示“列表 → 笔记 → 附件”。在主题内调用 `NotesHost(fullScreen = …)`。宿主持有栈，页面通过点击回调打开记录或返回。`NavKey`、`NavDisplay`、控制器都从 Miuix 的 `.nav.core` 包导入，`entry` 是构建器成员。

### 依赖与编译目标

在定义路由的模块应用 `id("org.jetbrains.kotlin.plugin.serialization")`，版本与 Kotlin 一致。在 KMP 的 `commonMain.dependencies` 添加以下依赖。单平台工程放在模块的 `dependencies`，按[平台](setup.md)为 Miuix 模块名加 `-android` 或 `-desktop`。

```kotlin
implementation("top.yukonga.miuix.kmp:miuix-nav:$miuixVersion")
implementation("org.jetbrains.kotlinx:kotlinx-serialization-core:$serializationVersion")
```

rc07 的 `rememberNavController` 和 `entry` 使用 JVM 21 内联字节码。Android 和 Desktop 的 Java、Kotlin 编译目标都要对齐到 21，可用 `kotlin { jvmToolchain(21) }`。仅更换 Gradle 运行时 JDK 不会覆盖显式编译目标。rc07 依赖示例采用 Kotlin `2.5.0` 和 `serializationVersion = "1.13.0"`。Android 返回依赖与配置见[宿主要求](setup.md#android)。

### 路由、页面身份与恢复

- **栈至少保留一页**。`nav.pop()` 在根页返回 `false`。已有 `rememberNavBackStack<NotesRoute>(NotesRoute.ListPage)` 时，直接用 `NavDisplay(backStack = stack)`，手动出栈前检查 `stack.size > 1`。独立详情窗格未选中记录时用空态作根页。
- **恢复**：用 `rememberNavController<NotesRoute>(NotesRoute.ListPage)` 或 `rememberNavBackStack`，显式指定路由父类型。要自动序列化多种路由，用 `sealed interface` 或 `sealed class` 定义封闭层次，父类型与具体路由均标 `@Serializable`。仅从根页推断类型，保存含详情的栈时可能失败。沿用恢复的栈及根页。只需跨重组保留时，用 `remember { navBackStackOf(...) }` 即可。
- **页面身份**：`contentKey` 默认为路由值，须在重建前后保持稳定、在当前栈内唯一。退场清理前重新压入相同的键，会复用原条目及其状态。不同键的 `toString()` 也必须不同，仍在退场的条目也算在内。`Note.Detail(42)` 和 `Attachment.Detail(42)` 都打印为 `Detail(id=42)`，所以示例分别用 `"note:${it.id}"` 和 `"attachment:${it.id}"`。
- **连续点击**：单实例页面只在目标尚未入栈时 `push`。需要全新实例时，将新的可序列化实例 ID 同时纳入路由和键。使用卡片展开转场时，在点击前准备好目标路由，让来源绑定和 `push` 使用同一个值。
- **数据与状态**分开保存。路由只带 ID 等可恢复参数，重建时按 ID 重载数据。小型界面状态用 `rememberSaveable`。在 `entry` 内获取的 ViewModel 随宿主保留到该页出栈清理，覆盖页面仍保留它。退场中的 `entry` 在动画期间仍需可渲染：若出栈立即清空共享数据，敏感字段照常清零，并用不触发重组的普通缓存对象冻结非敏感展示快照且禁用交互，不要直接返回空白帧。参见[状态保存周期](setup.md#state)。

<a id="nav-corners"></a>
## 转场圆角看宿主边界

只有 `NavDisplay` 铺满应用窗口，且窗口铺满屏幕时，页面前缘才需要贴合屏幕圆角。系统栏可以保持可见。看页面背景的实际边界，正文限宽与设备宽度都不能单独决定半径。

| `NavDisplay` 范围 | `NavDisplayEffects.cornerClipRadius` | 布局 |
| --- | --- | --- |
| 全屏单栏，含宽屏单栏 | `rememberNavSystemCornerRadius()` | 让背景延伸到屏幕边缘，在正文内处理[安全区](layout.md#insets) |
| 小窗或系统分屏 | `0.dp` | 以应用窗口为界 |
| 多栏中的独立窗格、常驻侧栏旁的内容区 | `0.dp` | 各窗格用 `clipToBounds()`，防止转场盖住相邻内容 |

**Android**：在 Activity 的 `setContent` 中读取 `LocalConfiguration.current`，让配置变化触发重组，再读取 `isInMultiWindowMode`（API 24 起）。布局已知宿主只占一个窗格时，令 `inPane = true`。

```kotlin
LocalConfiguration.current
NotesHost(fullScreen = !isInMultiWindowMode && !inPane)
```

**共享布局**：Android 宿主把多窗口状态传给共享界面。需要测量时，在 `BoxWithConstraints(Modifier.fillMaxSize())` 内、给正文加边距前，比较 `IntSize(constraints.maxWidth, constraints.maxHeight)` 和 `LocalWindowInfo.current.containerSize`。两者都用像素；相等只表示铺满应用窗口。

**布局切换**：用半径作 `NavDisplayEffects` 的缓存键，保持控制器与 `NavDisplay` 的组合位置稳定。需要换槽位时[移动整个宿主](layout.md#hierarchy)，把常驻侧栏留在外面。把路由转移到另一栈不会带走页面状态。

**裁剪方式**：默认 `enableCornerClip = true`，半径 `0.dp`。普通滑动沿用 `Leading`，仅在移动时裁剪前缘；整页缩放可用 `All` 裁剪四角。`rememberNavSystemCornerRadius()` 在 Android 12 起优先读左下角半径；较早版本或无有效值时查系统资源，最终回退到 `0.dp`。

**卡片展开**：在同一 `NavDisplay` 的 `entry` 内用 `Modifier.navTransitionSource(route)` 绑定目标路由。把它放在来源卡片外边距之后、背景和裁剪之前。挂在 `NavDisplay` 外会抛出异常。列表与详情分属不同宿主时，省略来源修饰符。

**容器色**：`NavTransitions.expansion(containerColor = …)` 优先用显式指定的不透明色，其次用 `NavDisplayEffects.backdropColor`，最后用来源的 `containerColor`。使用 `NavTransitions.Expansion` 预设时，从后两处取色。进入时缺少有效来源或不透明容器色，会回退到 `MiuixDefault`。目标页背景应与容器同色，但不能代替容器色。

**展开裁剪**：转场从来源轮廓插值到目标圆角。开启 `enableCornerClip` 时，目标半径为 `cornerClipRadius`，否则为 `0.dp`。页面停稳后移除转场裁剪。来源的 `cornerRadius` 和 `corners` 跟随[平滑圆角开关](theme.md#corners)。自定义 `shape` 必须是无孔的单轮廓，优先用凸形。凹形须为直边多边形，且从内部某一点可见整个边界。

<a id="tabs"></a>
## 标签与外部入口

**目的地**回答“现在在哪一页”，切换后保留选中项。**操作**回答“现在做什么”，例如分享、归档。即使两者共用[底栏](layout.md#bottom-bar)，执行操作也应保留原目的地。图标按[用途](optional.md#icon-style)选。

- **固定标签**：成员与顺序都固定时，可像[设置模板](../../../skills/miuix/assets/Settings.kt)一样保存下标。
- **可横滑的标签**：[分页容器和标签控件](layout.md#pager)共用一个 `PagerState`。在共同宿主的组合中用 `rememberPagerState` 持有分页状态，用 `val scope = rememberCoroutineScope()` 取得协程作用域。在点击回调中，只有允许导航时才执行 `scope.launch { pagerState.springAnimateToPage(index) }`。由于 `currentPage` 需在翻页越过中点后才更新，直接将其绑给栏位可能导致点按切页时指示器停顿；若需要点击当帧立即移动指示器（例如 `GlassNavigationBar`），单独持有选中索引并在点击时同步更新，程序滚动期间忽略 `currentPage` 变化，滚动停稳或中断后再从 `currentPage` 同步回来。页面停稳并对齐后仍按 `settledPage` 确认选中项。拖动中 `targetPage` 还会变化。不要因预加载页面就压入路由、上报选中事件或启用该页的操作和返回处理。
- **动态标签**：选中项、快捷方式、深链和页面状态都用稳定 ID。底栏、侧栏和 Pager 共用可见列表。渲染时由 ID 查下标，点击或滑动结束后再取回 ID。隐藏前一项时，当前页随 ID 移到新下标；当前项已隐藏时按产品约定回到可见根页或提示用户。列表为空时显示空态。
- **各标签独立返回**：在分支外为每个标签创建独立的控制器，并用 `rememberSaveableStateHolder()` 创建一个共享的状态持有者。只组合当前标签时，用 `pages.SaveableStateProvider(tab.id)` 包住 `NavDisplay`。Android 上的键须稳定、唯一且能存入 Bundle，例如 `String` 或 `Long`。`NotesHost` 的每个标签最多打开一篇笔记，附件展开状态按标签保存：从附件返回时保留，从列表新开笔记时重置。允许同栈多开时按页面实例区分。常驻 ViewModel 由稳定父级持有，或保留各标签宿主。
- **Android 入口**：首次启动处理一次启动 `Intent`，宿主重建时优先恢复已有栈。`LaunchedEffect(Unit)` 随重建再次执行，需另行区分首次启动和恢复。每个新 `Intent` 都按导航约定处理，包括再次打开同一目标。

<a id="back"></a>
## 返回由谁处理

**系统返回**：Android 使用提供 NavigationEvent 分发器的 [ComponentActivity](setup.md#android)。栈深大于 1 时由 `NavDisplay` 处理预测返回。提交时调用 `onBack`，控制器默认 `pop()`；取消时保留原栈。[返回按钮](optional.md#back)共用同一退出逻辑。

**嵌套返回**：转场中也只有实际栈顶且未移除的条目启用内部返回分发器。内栈到根后交还外层。Pager 同时组合多页时，只启用选中标签的返回分发器。

**页面内滑动**与系统返回分别配置和验证。内置转场默认关闭滑动退出。给详情 `entry` 传 `swipeDismiss = NavSwipeDirection.LeftToRight`（`.nav.transition` 包）；方向是物理方向，RTL 用 `RightToLeft`。子控件连续消费位移时由它处理；取得手势的一方处理到所有手指抬起。内外层都能识别本次滑动方向且内容未消费位移时，外层优先。需要内层优先时，把内栈放在外层根页，或给外层宿主路由设 `swipeDismiss = NavSwipeDirection.None`。

**生命周期**：判断是否提交看返回栈。预测返回与页面内滑动在跟手、取消回弹期间最多到 `STARTED`，拖过一半再取消也不会让下层进入 `RESUMED`。提交后新栈顶越过转场中点即可进入 `RESUMED`，此时动画可能还在继续。正在移除的页面最多到 `CREATED`。

**转场交互**：默认情况下，退场页空白区域的点击可到达新栈顶，旧按钮仍可收到点击。打开子页或返回前，在回调中检查 `nav.backStack.last() == route`。`NavDisplayEffects(blockInputDuringTransition = true)` 只拦截转场中页面条目的触摸，不锁定整个窗口。宿主外的常驻控件需单独管理。
