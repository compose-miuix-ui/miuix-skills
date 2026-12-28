# 分组标题与拼接卡片

[English](../../../skills/miuix/references/groups.md) · [中文目录](../SKILL.zh-CN.md)

短组或需要整体变换的内容用一个 `Card`。多组设置先按组拆成独立的 `item`。长组需要逐行组合和测量时，再把每行注册为惰性列表项，视觉上拼成一张卡。补色仅适用于拼接段之间的接缝，整卡和有间距的独立卡片可跳过这一步。

<a id="small-title"></a>
## SmallTitle 与边距

- **标题**：把 `SmallTitle` 放在卡外、组前，使用“网络”“外观”等本地化组名。单组页面可用页名代替组名。空组连同标题和间距一起移除。行说明用 `summary`。
- **对齐**：`SmallTitle` 默认用 `subtitle` 和 `onBackgroundVariant`，`insideMargin` 水平 `28.dp`、垂直 `8.dp`。标题按行内文字的实际起点对齐。`CheckboxPreference` 和 `RadioButtonPreference` 默认把控件放在起始侧，即使没有图标也会推移文字。按需调整标题缩进，或将控件移到末尾。
- **间距**：页首有标题时用标题自带的间距；直接从卡片开始时，给首段 `12.dp` 顶距。长组按行拆分时，拼接段之间保持零间距，组底距只给末段，一般为 `12.dp`，紧凑组可用 `6.dp`。页尾已留足空间时末组可用 `0.dp`。

### 父容器已有缩进时

从限宽后的正文起边量到文字起边，父容器的缩进计入总距离。下例使用默认行内距，起始侧没有图标、控件或其他内容：

| 布局 | 标题文字起边 | 行文字起边 |
| --- | --- | --- |
| [共享模板](../../../skills/miuix/assets/Settings.kt)的全宽列表 | `SmallTitle` 默认缩进 `28.dp` | 卡片外距 `12.dp` + 行内距 `16.dp` |
| 左右已留 `12.dp` 的表单 | 父级 `12.dp` + 标题内距 `16.dp` | 父级 `12.dp` + 行内距 `16.dp` |

短组用 [InsetSettingsGroup](../../../skills/miuix/assets/examples/GroupedSettings.kt) 将标题和卡片放进同一个 `Column`。标题使用 `insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp)`。外层 `spacedBy` 只分隔组，标题下缘到卡片顶边仍为 `8.dp`。将 `securityRows()` 和 `appearanceRows()` 换成应用的设置行。

```kotlin
Column(
    modifier = Modifier.padding(horizontal = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    InsetSettingsGroup("Security") { securityRows() }
    InsetSettingsGroup("Appearance") { appearanceRows() }
}
```

## 先保证拼接连续，再按需补色

按排序、筛选后的完整分组确定首尾，滚动视口只决定当前显示哪些行。先检查相邻段是否同色、接缝处无间距、相接的边角为直角。只有降采样可能产生接缝时，才由上一段向下补色一次。下表是示例取值，按实际圆角和渲染条件调整。

| 行 | 顶角 | 底角 | 不透明底边补偿 |
| --- | --- | --- | --- |
| 单行 | 16.dp | 16.dp | 无 |
| 多行首行 | 16.dp | 0.dp | 向下 2px |
| 中间每行 | 0.dp | 0.dp | 向下 2px |
| 末行 | 0.dp | 16.dp | 无 |

将 [GroupedSettings.kt](../../../skills/miuix/assets/examples/GroupedSettings.kt) 放进页面同包。在 `LazyColumn` 里调用 `settingsGroup(group, title, rows, id, row)`，传入本地化标题和已排序、筛选的行。`group` 用全列表唯一的稳定 ID，不用本地化的 `title`。每行的 `id` 在组内稳定且唯一。行键包含 `group` 的长度，因此两种 ID 都可包含冒号。

- **行内容**：分段表面已提供卡片背景。两种样式都优先放入 `SwitchPreference`、`SliderPreference`、`CheckboxPreference` 等[现成设置行](preferences.md#rows)。用稳定业务 ID 作 `key`，按可复用布局设置 `contentType`。位移动画按需用于会重排的行。
- **为什么是 2px**：RenderNode 在 `0.5×` 降采样时，每段边缘独立抗锯齿，接缝可能透出底色。沿同色、不透明的直底边，从内侧 `2px` 画到外侧 `2px`。这里用物理像素，布局和点击范围保持原样。跳过零高段、圆底、末段和半透明 `GlassCard`，半透明层重叠会变深。
- **顺序**：外距 → 补色 → 背景与圆角裁切 → 内距。首尾用 `squircleSurface` 裁住涟漪，中段只画背景。若仍有细线，检查外层裁切或离屏层是否截断补色，将动画裁切移到补色层以内。
- **动态行**：增删、过滤和折叠后重算首尾。有进退动画时，把可隐藏的首尾行与最近的常驻行合为一段，共用圆角。只有一行常驻或全部可隐藏时，整组共用一个表面。行内展开、收起时避免叠加列表项位移动画。整组收起时移除组底距。

每段只应用一次分段修饰符。行组件接受 `modifier` 时可直接传给行的根布局，否则用 `Column` 包裹并在外层应用。随包的 [settingsGroup](../../../skills/miuix/assets/examples/GroupedSettings.kt) 采用后者，`row` 插槽只需提供行内容。

验收时分别切换明暗、模糊与平滑圆角，让接缝缓慢滚过顶栏，再展开、收起，检查组内横线、组外色条和涟漪越界。
