# 设置行与选择器

[English](../../../skills/miuix/references/preferences.md) · [中文目录](../SKILL.zh-CN.md)

<a id="rows"></a>
## 按用户操作选择组件

两代样式的标准设置行都优先用 `miuix-preference`。视觉表面交给 `Card` 或 `GlassCard`，额外内容优先用行内插槽（`BasicComponent` 和 Preference 行在 `startAction` 后已内置 `8.dp` 间距，自定义前置内容只需补少量尾部留白）。打开新表面时再按[样式与采样](surfaces.md)选择对应组件。

- **只读**：用 `BasicComponent(title = …, summary = …)`，由组件测量长文字和尾部控件。跳转箭头留给可操作的行。
- **开关**：`SwitchPreference` 保留整行点击、滑块拖动和触觉反馈。基础 `Switch` 在 `onCheckedChange = null` 时只展示状态。名称要说清改变的行为。例如，关闭[跨轴拦截](layout.md#pager)后恢复 Compose 原生分页手势，并不禁止横滑切页。
- **复选**：各项独立切换用 `CheckboxPreference`，传 `checked` 和 `onCheckedChange`。图标放 `startAction`，尾部复选框用 `checkboxLocation = CheckboxLocation.End`。单独使用基础 `Checkbox` 时，二态也用 `checked: Boolean` 和 `onCheckedChange`；由父行处理点击时传 `onCheckedChange = null`。需要半选才用 `state: ToggleableState` 和 `onClick`。
- **单选**：互斥选项共用一个选中 ID，父容器加 `Modifier.selectableGroup()`。每项由 `RadioButtonPreference` 统一处理点击和角色，外层只负责布局。再次选择当前项可关弹窗，保持原值。
- **滑杆**：单值用 `SliderPreference`，区间用 `RangeSliderPreference`。用 `valueText` 显示数值，用 `onClick` 打开[精确输入弹窗](#scale)。
- **行内输入**：直接在设置行中编辑简短单行文本时，用 `TextFieldPreference(state = …, title = …, placeholder = …)`。需要多行输入、字段旁校验提示或显式保存/取消确认时，改用包含 `TextField` 或 `GlassTextField` 的弹窗。
- **选项变化**：用同一份可见列表计算 `selectedIndex` 和处理回调。空列表禁用入口并说明原因。旧值失效时提示重选，确认后写回稳定 ID。

### 明确变更何时生效

- **即时设置**：由设置行统一处理手势，一次操作更新一次。关联选项成组展开，保持列表位置。关闭父选项时保留从属项原值。
- **表单**：先编辑草稿，在字段旁显示校验结果。键盘弹出时，保存和取消操作仍应可达。确认后写入。写入失败时保留草稿，说明原因并提供重试。对于耗时较长的编辑，明确返回时如何处理未保存的修改。
- **耗时操作**：总量已知时显示实际进度，总量未知时显示当前阶段和不定进度指示器。批量任务标明当前条目及其序号。完成后展示结果和下一步操作。

<a id="dropdown"></a>
## 下拉选项与分组

OS3 用 `OverlayDropdownPreference`，OS4 用 `GlassDropdownPreference`。两者都管理展开状态，选中值由调用方维护。选项模型从 `.basic` 导入，普通设置行从 `.preference` 导入，玻璃组件从 `.glass` 导入。只有玻璃下拉需要传 `backdrop`，取[整页采样源](surfaces.md#sampling)，关闭模糊时传 `null`。

| 需求 | 构建方式 | 设置行显示与收起 |
| --- | --- | --- |
| 纯文本单选 | `items`、`selectedIndex`、`onSelectedIndexChange` | 选择后菜单收起，调用方按索引更新业务值。索引越界时不显示选中值和勾选。 |
| 说明、图标、逐项禁用 | `entry = DropdownEntry(items = …)`，每项用 `DropdownItem(text = …, summary = …, icon = …, enabled = …, selected = …, onClick = …)` | 取首个选中项的 `text`，即使为空也不继续查找。`collapseOnSelection` 默认 `true`。 |
| 分组或多选 | `entries = listOf(…)`，用稳定 ID 集合派生每项的 `selected`，在 `onClick` 中更新集合 | 逐行显示已选项中非空白的 `text`，不以图标或 `summary` 代替。默认 `collapseOnSelection = entries.size <= 1`，按传入组数计算。连续多选显式传 `false`。 |

- [OS4 设置页](../../../skills/miuix/assets/os4/SettingsShell.kt)把普通配色和动态色分成两组，共用一个 `ColorSchemeMode`，因此显式传 `collapseOnSelection = true`，任一组选定后都收起菜单。
- `DropdownEntry.enabled = false` 禁用整组，`DropdownItem.enabled = false` 只禁用单项。空组跳过，非空组间显示分隔线。`GlassDropdownPreference` 整行禁用或所有组为空时，已展开的菜单也会关闭。
- **自有锚点**：在根 `BoxScope` 中调用 `GlassDropdownPopup`，用 `boundsInWindow()` 取得 `anchorBounds`。调用方维护 `show`，在 `onDismissRequest` 中收起。它和 `GlassIconDropdownMenu` 都支持 `entry`、`entries`，收起规则同上。
- **级联菜单**：将 `GlassIconDropdownMenu` 与 `GlassIconButton` 放在同一个根 `BoxScope`。按钮用 `Modifier.glassPopupAnchor(anchor, cornerRadius)`，菜单传同一个 `anchor`，`anchorContent` 绘制按钮内容。只有一级菜单项的 `children` 非空时才展开子菜单。无子项的一级项和所有二级项直接调用 `DropdownItem.onClick`，不再展开。`collapseOnSelection = true` 时，选择二级项会请求收起两级菜单。非级联下拉忽略 `children`。
- 自绘菜单内容时，`GlassPopupItem(item = item, onClick = …)` 只调用传入的行回调。需要执行选项操作时在回调中调用 `item.onClick?.invoke()`，自行处理收起，并传 `enabled = entry.enabled && item.enabled`。

<a id="choices"></a>
## 弹窗中的单选与输入

将 [ScalePreference.kt](../../../skills/miuix/assets/examples/ScalePreference.kt)、[SyncPolicy.kt](../../../skills/miuix/assets/examples/SyncPolicy.kt) 和 [DialogFocus.kt](../../../skills/miuix/assets/DialogFocus.kt) 放进同一模块、同一包。在页面 `Scaffold` 内、惰性列表外调用 `ChoiceRows`。页面保管弹窗和草稿，列表只决定显示哪些入口。`page` 是[整页采样源](surfaces.md#sampling)。

页面提供当前的 `percent` 和 `wifiOnly`，并通过 `onScaleChange` 和 `onWifiOnlyChange` 更新它们。若筛选会移除入口，将 `fallback` 绑定到页面常驻的可聚焦控件。下例用 `visible` 控制行的显示，`onShowAll` 恢复全部行：

```kotlin
val fallback = remember { FocusRequester() }
ChoiceRows(
    percent = percent,
    wifiOnly = wifiOnly,
    page = page,
    onScaleChange = onScaleChange,
    onWifiOnlyChange = onWifiOnlyChange,
    fallback = fallback
) { scale, sync ->
    Column {
        ArrowPreference(
            title = "Show all",
            modifier = Modifier.focusRequester(fallback),
            onClick = onShowAll
        )

        LazyColumn(
            modifier = Modifier.overScrollVertical(),
            overscrollEffect = null
        ) {
            if (visible) {
                item(key = "scale") {
                    scale()
                }

                item(key = "sync") {
                    sync()
                }
            }
        }
    }
}
```

打开弹窗后移除入口，确认仍可保存或取消，关闭后[焦点回到“Show all”（显示全部）](overlays.md#dialogs)。入口始终可用时可省略 `fallback`。

短说明优先用 `entry`。需要独立对话框时参考 [SyncPolicy.kt](../../../skills/miuix/assets/examples/SyncPolicy.kt)：`ArrowPreference` 打开 `GlassDialog`，`GlassCard` 中放单选组。长列表可改用 `GlassBottomSheet` 和限高的惰性列表。

读屏要能识别整行的角色和选中状态。`RadioButtonPreference` 提供单选角色，示例用同一个布尔值设置 `selected` 和整行的 `Modifier.semantics { selected = checked }`，点击仍由设置行统一处理。

<a id="scale"></a>
## 滑杆与精确输入

[ScalePreference.kt](../../../skills/miuix/assets/examples/ScalePreference.kt) 用 `SliderPreference` 显示百分比。设置 `onClick` 后自带箭头，点击打开输入框，`holdDownState` 保持按压反馈。调用方同步更新 `percent`，`page` 传[整页采样源](surfaces.md#sampling)。OS3 保留滑杆，弹窗、输入框和按钮换用 [普通组件](../../../skills/miuix/assets/os3/SettingsShell.kt)。

| 调节方式 | 参数 |
| --- | --- |
| 连续 | `steps = 0` |
| 等距分步 | `steps` 是两端之间的位置数。80%–110% 每次 1%，用 `steps = 29`。分步优先于磁吸。 |
| 关键点磁吸 | `steps = 0`，配置 `keyPoints` 和 `magnetThreshold`。标记和触觉分别用 `showKeyPoints`、`hapticEffect`。 |

`onValueChange` 更新预览。`onValueChangeFinished` 在拖动结束或取消、点击轨道、辅助功能调值后都可能触发。缩放示例保留最后一次预览，仅在值变化时提交。需要明确确认的设置先更新草稿，由确认按钮提交。

<a id="colors"></a>
## 颜色与数值选择

- `ColorPalette` 默认 7 行、12 个色相列，另含 1 个灰度列。传 `includeGrayColumn = false` 可隐藏灰度列。`180.dp` 高度上限仅适用于色块网格，预览、透明度滑杆和间距另占空间。用 `cornerRadius` 调整网格外角。选中圆环按所选色块尺寸自动缩放，不支持隐藏。精确调色用 `ColorPicker`，颜色滑条支持点击轨道和拖动；轻点滑块应保持原值。
- `NumberPicker` 适合从连续整数中逐项选择。`itemHeight` 表示相邻项的中心间距，默认 `42.dp`。`onValueChange` 会在拖动经过每一项时回调，松手惯性滚动时立即提交预测目标，中途打断时回退到截停项；回调内保持轻量或只更新草稿。调整 `itemHeight` 时同时检查首尾项、选中位置和禁用态文字。
