# Miuix 应用开发

[English](../../skills/miuix/SKILL.md) · 本文是中文阅读版，安装时使用英文入口 `miuix`。

先明确用户要操作什么、最常做什么，以及预期结果。确定返回目标、状态归属和可用空间，再选组件与材质。示例基于 `0.9.5-rc08`。

优先复用应用已有代码，或按需改写 `assets/` 中的随包示例。示例自定义的辅助函数不是 Miuix API。

除非用户另有要求，用用户的语言回复，保留 API 名称和标识符。模板默认使用英文文案；接入应用时，沿用项目的资源与本地化约定。

## 决策依据

- **产品意图**决定交互结果。改已有应用时，先保留业务数据、资源、导航、回调和无障碍语义，只改变本次要求的行为。
- **API 约束**决定可行方案。检查目标模块、实际解析版本、平台和宿主。遇到版本差异，说明影响，优先给出当前依赖能实现的方案。见[版本核对](references/verify.md#version)和[升级要点](references/verify.md#upgrade)。
- **设计建议**服务于操作。沿用目标工程的主题、布局和同类页面。区分切换组件库、切换整套 OS3 / OS4 样式和只改变一处栏位。推荐入口和示例尺寸属于设计选择。
- **同级页面**：底栏或侧栏切换同级页面时，若需要连续的转场，优先用 `HorizontalPager`。根据当前可见的导航控件选择点击切页动效，单独决定是否开放横滑。保留已有路由和独立返回栈。
- **模板建议**只在产品没有约定时使用。平台按 UI 所在模块选择，含 Android 目标的 KMP 共享模块仍选 `kmp`。样式和布局可从 `os3` 和 `adaptive` 起步；始终需要底栏时选 `compact`。生成时显式传入这三项、包名和输出目录。只询问会改变实现的待定项。

## 按任务选择资料

| 要做什么 | 从哪里开始 |
| --- | --- |
| 新建设置页 | [工程接入](references/setup.md) → [生成器](../../skills/miuix/scripts/starter.py)。Android 先核对[编译 SDK 与返回宿主](references/setup.md#android) |
| 新建其他页面或迁移界面 | 复用已有宿主，按[布局与滚动](references/layout.md)、[组件与材质](references/surfaces.md)组合；运行时换样式见[双样式示例](../../skills/miuix/assets/examples/DualStyle.kt) |
| 改主题、圆角或模糊 | [主题与设备能力](references/theme.md)、[OS3 普通栏](references/blur.md)、[OS4 分层采样](references/surfaces.md#sampling) |
| 改设置行或列表 | [设置行与选择器](references/preferences.md)、[标题与拼接卡片](references/groups.md) |
| 连接同级页面，或排查切页后第一次竖滑无效 | [Pager 布局与手势](references/layout.md#pager)、[点击切页动效与选中状态](references/navigation.md#tabs) |
| 改弹层、输入或搜索 | [模态焦点与返回](references/overlays.md#dialogs)、[搜索入口与转场](references/overlays.md#search)、OS4 示例：[GlassSearch.kt](../../skills/miuix/assets/examples/GlassSearch.kt) 配合 [GroupedSettings.kt](../../skills/miuix/assets/examples/GroupedSettings.kt) |
| 改导航、图标或桌面窗口 | [路由与页面状态](references/navigation.md)、[图标](references/optional.md#symbols)、[顶栏操作按钮间距](references/optional.md#top-bar-actions)、[桌面窗口](references/optional.md#window) |
| 排查或审查 | 沿用户操作核对状态、布局、绘制和退出后的结果，按[验收清单](references/verify.md)报告触发条件、位置、影响和建议 |

## 实现原则

1. **交互决定组件，材质决定表面。** 两代的开关、滑杆、复选、单选、行内输入框和跳转行优先用 `miuix-preference`。OS3 用普通组件。OS4 的栏位、标签栏、Dialog、BottomSheet、Dropdown 和菜单先查目标版本的 Glass 实现，复用满足需求的封装，只组合缺失部分。
2. **每项状态有一个所有者。** 应用保存偏好，导航宿主持有历史，页面持有跨重建草稿，组件处理临时反馈。切换样式或窗口尺寸时保留业务状态。[按保存周期选择](references/setup.md#state)。
3. **同一遮挡只避让一次。** 同一侧从同一原点量起的遮挡取最大值；前一项结束处是后一项的起点时才相加。分别判断导航形式、正文限宽和主从分栏。正文与顶栏共用滚动行为，每个滚动区只接一套[回弹](references/layout.md#overscroll)。
4. **只采样控件背后的内容。** 录制层覆盖实际采样范围，控件自身和遮罩留在源外。平滑圆角与模糊分别保存，按[设备能力](references/theme.md#blur)显示实际效果。
5. **一次操作产生一次业务结果。** 由当前交互层接收输入、焦点和返回。确认、取消、关闭动画各有职责。弹层结束时把焦点交给仍有效的入口或当前页面的替代目标。

按改动编译受影响的目标，实际操作变更路径。交付时区分静态判断、编译通过、交互验证和未覆盖的平台。
