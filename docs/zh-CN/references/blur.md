# OS3：普通栏的背景模糊

[English](../../../skills/miuix/references/blur.md) · [中文目录](../SKILL.zh-CN.md)

OS3 用 `miuix-blur` 为 `TopAppBar`、`NavigationBar` 或 `FloatingNavigationBar` 绘制模糊背景。OS4 直接使用[玻璃组件内置的采样效果](surfaces.md#sampling)。

## 录制哪一层

- **同页顶底栏**：按[模板](../../../skills/miuix/assets/os3/SettingsShell.kt)在[正文容器](../../../skills/miuix/assets/Settings.kt)挂一次 `layerBackdrop`。顶栏和底栏共用这份 `LayerBackdrop`，自身都在录制范围外。
- **外层底栏 + Pager + 各页顶栏**：底栏采样完整的 Pager 容器，每页顶栏采样各自的正文。预加载页和详情页各用独立源。换成占位侧栏后，移除底栏专用录制，保留顶栏模糊。

正文先铺满窗格、录入背景，再水平避让、按需限宽。`rememberLayerBackdrop(backgroundColor = surface)` 已填底；使用默认空背景源时，才在 `layerBackdrop(source)` 之后加 `background(surface)`。关闭录制时用实色背景。列表视口延伸到栏下，栏高交给 `contentPadding`。

## 普通顶栏和贴底栏

1. [模糊生效](theme.md#blur)时用 `rememberLayerBackdrop(backgroundColor = surface)` 创建采样源。关闭时停止录制，保留页面和滚动状态。恢复前台后图层可能更换，缓存派生对象时将源作为键。
2. 在栏的 `windowInsetsPadding` 之前绘制背景，覆盖缺口与状态栏。用 `textureBlur` 只模糊背景，保持前景文字清晰。模板示例用 `RectangleShape`、`blurRadius = 25f` 和 `surface.copy(alpha = 0.8f)`。这里的半径直接传 dp 数值。
3. 让一层负责背景。模板的 `barBackground` 在模糊和实色 `surface` 之间切换，栏本身的 `color` 始终透明。若用 `Box` 分层，先画 `matchParentSize()` 的模糊背景，再放栏。手动避让时，实色回退也在同一背景层、应用边距前填充 `surface`。栏自行避让时才可直接使用栏的底色。
4. 主题变化时同步更新混色。独立页面可用栏自带的安全区处理；嵌入场景按[剩余边距](layout.md#insets)处理。栏内空白处的点击由栏拦截，防止误触列表。

## 悬浮底栏：只模糊胶囊

将 [FloatingTabs.kt](../../../skills/miuix/assets/examples/FloatingTabs.kt) 放到模板同一模块、同一包。在 [OS3 模板](../../../skills/miuix/assets/os3/SettingsShell.kt) 的 `if (!wide)` 分支中，用 `FloatingTabs(bars, icons, tabs, tab, bottomInsets, onSelect)` 替换整个 `NavigationBar` 调用。`tab` 只读，`onSelect` 通知宿主切换标签。`bottomInsets` 为 `null` 时由组件处理[悬浮底距](layout.md#bottom-bar)，否则由 `FloatingTabs` 的外层容器处理。

用 `rememberSquircleShape` 解析与栏体同半径的 `RoundedCornerShape`，让采样、描边和栏体一起切换平滑圆角。采样源为空时，胶囊恢复实色 `surfaceContainer`。

## 渐进模糊

自定义渐变带时，rc07 的 `ProgressiveBlur` 在幂次映射后使用平滑插值，清晰端平缓过渡。`curve` 取正值，`1f` 为对称过渡；小于 `1f` 时变化集中在强模糊端，大于 `1f` 时集中在清晰端。普通矩形栏继续用 `textureBlur`。OS4 的 `GlassTopAppBar` 和 `GlassBottomSheet` 内置渐进模糊，`progressiveBlur` 默认 `false`。需要该效果时显式开启，并按[面板布局](overlays.md#dialogs)处理头部留白。

<a id="custom"></a>
## 自定义栏：录制和绘制共用一个条件

两种样式都按[栏是否可见和模糊生效值](theme.md#blur)计算 `sampleBar`，例如 `showFloatingBar && blurActive`。将结果同时传给 Pager 和栏。

| 条件 | 背景录制 | 栏的绘制 |
| --- | --- | --- |
| 栏可见且 `sampleBar` 为真 | 挂载专用 `layerBackdrop`，按需录制图标副本 | 采样并模糊背景，仅在设计需要时混色或折射 |
| 栏可见且 `sampleBar` 为假 | 停止专用录制和副本采样 | 用实色填充，保留选中指示器、点击和拖动 |
| 切到其他组件库、侧栏或其他栏型 | 移除原栏专用录制，保留其他控件仍使用的源 | 由当前控件决定效果 |

自定义栏可接收可空的 `Backdrop`，用空值进入实色分支。若组件要求非空源，按[组件契约](surfaces.md#fallback)提供回退。

## 排查

- **背景始终是纯色**：让彩色内容滚过栏下方，检查设备能力、录制顺序、读写双方是否使用同一份源，以及栏色是否透明。
- **残影或错页**：检查自采样、多个写入者、旧源缓存和跨页复用。只在拼接边出现细线时查[逐缝补色](groups.md)。

对照：[SettingsPage.kt](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc07/example/shared/src/commonMain/kotlin/SettingsPage.kt)、[PageUtils.kt](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc07/example/shared/src/commonMain/kotlin/utils/PageUtils.kt)、[AppContent.kt](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc07/example/shared/src/commonMain/kotlin/AppContent.kt)。
