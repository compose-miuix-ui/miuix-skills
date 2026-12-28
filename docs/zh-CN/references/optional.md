# 符号图标与桌面窗口

[English](../../../skills/miuix/references/optional.md) · [中文目录](../SKILL.zh-CN.md)

按需选择[图标样式](#icon-style)、[顶栏操作按钮](#top-bar-actions)、[返回按钮](#back)或[桌面宿主](#window)。[导航与返回栈](navigation.md#nav)可单独接入。

示例使用 `0.9.5-rc07`，`miuixVersion` 与主库同版。下文用 KMP 坐标，纯 Android 和纯 JVM 分别为 Miuix 模块名加 `-android` 和 `-desktop`，见[平台选择](setup.md)。

<a id="symbols"></a>
## miuix-icons-symbol：查找图标并接入栏位

添加 `implementation("top.yukonga.miuix.kmp:miuix-icons-symbol:$miuixVersion")`。在工程实际解析的 `top.yukonga.miuix.kmp.icon.symbol` 包中查找图标名。从 `top.yukonga.miuix.kmp.icon` 导入 `MiuixIcons`，再导入所需图标的扩展属性。例如，导入 `Search` 后即可使用 `VariableSymbol` 类型的 `MiuixIcons.Symbol.Search`。

- `Icon` 默认跟随 `LocalContentColor`，保留原色传 `tint = Color.Unspecified`。RTL 仅镜像返回等方向性图标。独立图标按钮要有本地化操作名称；父控件已有名称或图标纯装饰时才用 `contentDescription = null`。
- 直接绘制用 `.symbol.Symbol`，字重范围为 `150f..700f`。省略 `tint` 时优先使用图标内置色，缺少内置色时回退到黑色。暗色界面显式指定颜色。
- 需要 `ImageVector` 时调用 `toImageVector()`，图标或字重可变时将它们作为 `remember` 的键。连续调整字重时直接用 `Symbol`。

**升级到 rc07**：同步更新导入和使用处：`BankCards` → `BankCardFill`、`BookmarkSelected` → `BookmarkFill`、`SelfieLine1` → `Selfie`、`WeatherForecastPlay` → `StartFill`。`Flashlight` 改为描边，保留原填充效果用 `FlashlightFill`。`FingerprintFacePassword` 已移除，仅涉及指纹的操作用 `Fingerprint`，其他用途按实际含义重新选图标。

<a id="icon-style"></a>
### 按用途选填充或描边

OS3 和 OS4 都先区分[目的地与操作](navigation.md#tabs)。例如“设置”作为底栏或侧栏的常驻入口用 `AppSettings`，作为顶栏操作用 `Settings`。以下是设计建议。

| 用途 | 优先风格 | rc07 示例 |
| --- | --- | --- |
| 底栏、悬浮底栏和侧栏的导航目的地 | 填充（fill） | 首页 `HomeScreen`、资料 `Profile`、笔记 `NotesFill`、设置 `AppSettings` |
| 多选时的底栏操作，以及顶栏、工具栏、设置行、菜单、弹窗和底部面板中的图标 | 描边（outline） | 设置 `Settings`、搜索 `Search`、手动输入 `Edit`、OS4 返回 `ChevronBackward` |

- **同组图标**：先按操作含义选符号，再按实际显示尺寸比较轮廓和字重。`AppSettings` 和 `Keyboard` 都是填充图标。与 `Scan`、`Image` 并列的“手动输入”可用描边的 `Edit`。某项缺少对应变体时，优先保留原意，再为整组选择风格相近的图标。当占满画布的方形外框描边符号（如 `Image`）与相邻开放轮廓图标相比显得偏重时，将其放入统一尺寸的居中槽位并微调绘制尺寸或 `Symbol` 字重做光学平衡。
- **选中状态**：优先用栏组件的指示器和颜色区分选中项。需要用图形表示状态时，为同一操作配对选中和未选中的图标。
- **宽窄切换**：[共享模板](../../../skills/miuix/assets/Settings.kt)给底栏和侧栏提供同一组图标。OS3 将 `ImageVector` 传给各导航项，见 [NavigationIcons.kt](../../../skills/miuix/assets/examples/NavigationIcons.kt)。OS4 用 `GlassNavigationItem`，见 [OS4 模板](../../../skills/miuix/assets/os4/SettingsShell.kt)。

<a id="top-bar-actions"></a>
### 顶栏多个操作按钮的间距

间距由按钮类型决定，不随页面滚动或模糊开关变化。只调整图标尺寸，保留完整的点击范围。

- **OS3**：在 `TopAppBar.actions` 中直接并排放置 `IconButton`。默认按钮没有外轮廓，`24.dp` 图标周围已有留白。见 [NotesActions](../../../skills/miuix/assets/examples/NavigationIcons.kt)。
- **OS4**：在 `GlassTopAppBar.actions` 和 `alternateActions` 中，用 `Row(horizontalArrangement = Arrangement.spacedBy(8.dp))` 排列相邻的 `GlassIconButton`。玻璃表面淡出时仍保留间距。图标尺寸用 `28.dp`。见 [GlassNotesActions](../../../skills/miuix/assets/examples/GlassNavigation.kt)。

两代共用一组操作时，只在玻璃按钮分支加间距。间距只留在按钮之间，剩一个按钮时仍保留顶栏原有的末端边距。[底部面板头部操作](overlays.md#dialogs)沿用同样的分代按钮和图标尺寸：OS3 用 `IconButton` 和 `24.dp` 图标，OS4 用 `GlassIconButton` 和 `28.dp` 图标。

<a id="back"></a>
### 详情页返回按钮

- **OS3**：在 `TopAppBar` 中传 `navigationIcon = { GoBack(onBack) }`。[GoBack](../../../skills/miuix/assets/examples/NavigationIcons.kt) 用 `IconButton` 和 `MiuixIcons.Symbol.Back`。
- **OS4**：在 `GlassTopAppBar` 中传 `navigationIcon = { GlassBackButton("Back", onBack) }`。[GlassBackButton](../../../skills/miuix/assets/examples/GlassNavigation.kt) 用 `GlassIconButton` 继承顶栏材质和按钮直径。只将内部的 `ChevronBackward` 设为 `28.dp`，保留整个按钮的点击范围。
- **方向与语义**：RTL 下水平镜像一次，资源自带镜像时沿用资源行为。操作名称用本地化文本，如“返回”或“取消导入”。按钮和[系统返回](navigation.md#back)共用退出逻辑，根页按导航层级决定是否显示返回按钮。

<a id="window"></a>
## miuix-window：桌面宿主与标题栏

`miuix-window` 仅用于 Desktop JVM（Windows 10/11、macOS、Linux）。使用 JDK 21 可与 [rc07 工具链](setup.md)保持一致。保留 Compose Desktop 当前平台运行时，在 KMP 桌面源集添加 `implementation("top.yukonga.miuix.kmp:miuix-window:$miuixVersion")`。纯 JVM 模块改用 `miuix-window-desktop`。

1. 按[接入步骤](setup.md)准备共享源码、一套样式实现和 [SettingsWindow.kt](../../../skills/miuix/assets/desktop/SettingsWindow.kt)，或用 `--window` 生成。入口局部标注 `@OptIn(ExperimentalComposeUiApi::class)`。已有 `Window` 时用 `MiuixWindow` 替换它。
2. `application` 持有窗口状态。多个窗口共享[主题与圆角偏好](theme.md#corners)，各自管理焦点、边距和导航栈。把主题放在 `MiuixWindow` 外，正文调用 `SettingsScreen`。窗口使用自绘装饰、处于非全屏状态且标题栏高度大于零时才绘制标题栏。
3. 每个 `MiuixWindow` 或 `MiuixDialogWindow` 最多注册一个活跃的 `WindowDraggableArea`。在标题栏的同一个 `Box` 中先放 `WindowDraggableArea()`，再叠放 `MiuixCaptionBar` 和交互控件。拖动区留在页面转场之外。普通 Popup 和 Dialog 继承原注册，重复注册会抛出 `IllegalStateException`。
4. 需要原生材质时，用 `MiuixWindowBackgroundType` 的 `isSupported()` 依次检查 `Vibrancy`、`Mica`，否则用 `None`。`backgroundIsDarkTheme` 控制窗口背景，Compose 的 `surface` 由主题控制。不透明的内容背景会遮住原生材质。

**窗口与弹层**：`MiuixCaptionBar` 已避让系统按钮，用 `Column` 为正文预留标题栏高度。Skiko 的 `WindowDialog` 在宿主内分层，`WindowComponentHost` 已处理窗口边距和圆角裁剪。Linux 使用客户端阴影时，主窗口和对话窗口的阴影、窗口内弹层的裁剪都跟随平滑圆角开关。仅自绘整窗覆盖层时读取 `LocalWindowComponentFrame.current?.insets`。

**独立对话窗口**：在父窗口内容中、父 `Scaffold` 外声明 `MiuixDialogWindow`。各窗口建立自己的根 `Scaffold` 和[采样源](surfaces.md#sampling)。子窗口继承声明位置的组合上下文；若在父 `Scaffold` 内声明，默认弹层可能注册到父窗口。此时保留子窗口的 `popupHost`，对支持的弹层设置 `renderInRootScaffold = false`。

Linux 支持 X11/XWayland 和 JBR 的 WLToolkit。两者都不可用时，`LinuxWindowBackend.current` 为 `FallbackSystem`，此时保留调用方指定的装饰。沿用 `WindowDecoration.SystemDefault` 时，即使报告的标题栏高度大于零也使用系统标题栏。显式指定无装饰时，回退不会补上系统标题栏。若光标或触控需要访问 AWT，在 `compose.desktop.application` 的 `jvmArgs` 中逐项加入：

```text
--add-opens=java.desktop/sun.awt=ALL-UNNAMED
--add-opens=java.desktop/sun.awt.X11=ALL-UNNAMED
--add-opens=java.desktop/java.awt=ALL-UNNAMED
```

**发布版使用 ProGuard 时**：保留 `com.sun.jna.**` 和 `top.yukonga.miuix.kmp.window.**` 中的类及成员。应用自定义的库接口、回调和结构体字段也要保留原名，供 JNA 查找。打包插件已提供的规则可直接复用。启动打包后的应用，验证窗口拖动和窗口控制按钮。需要对照时见 [rc07 打包规则](verify.md#sources)。
