# miuix-skills 能力与使用边界

[English](CAPABILITIES.md) · 简体中文

[`miuix`](docs/zh-CN/SKILL.zh-CN.md) 帮助编程助手在已有 Compose 工程中开发、迁移和审查 Miuix 界面。安装与生成命令见 [README](README.zh-CN.md)。

## 能直接得到什么

| 形式 | 提供内容 | 应用负责 |
| --- | --- | --- |
| [设置页生成器](skills/miuix/scripts/starter.py) | 一套 OS3 或 OS4 的 Kotlin 源码、Gradle 依赖片段、可选的桌面入口 | 合入现有模块，接入资源、偏好存储和导航 |
| [专题示例](#examples) | 按场景组合的 Kotlin 文件及宿主约定 | 传入业务数据、稳定 ID、操作回调和实际可用区域 |
| 开发与审查指南 | 按目标版本选择组件，排查布局、材质、交互和恢复问题 | 确认产品规则，在目标平台验收 |

生成的页面含 Profile（资料）和 Settings（设置）两个标签，支持编辑显示名称、选择普通或动态配色、平滑圆角和模糊独立开关。`compact` 固定使用底栏，`adaptive` 根据窗口形态和可用宽度换栏。主从分栏、搜索、多栈导航和运行时切换样式按业务需要接入。

## 平台与用法

- **Android Jetpack Compose**：单平台源码、Activity 和混合 View 宿主、系统栏、输入法、返回与[低版本兼容](docs/zh-CN/references/setup.md#android)。
- **Compose Multiplatform**：共享界面、跨模块依赖和平台边界。iOS、macOS Native、JS、Wasm 需核对所选模块的发布目标，并在应用工程验证。
- **Desktop JVM**：纯 JVM 或 KMP 的桌面目标、[窗口与标题栏](docs/zh-CN/references/optional.md#window)、键盘操作及窗口缩放。

`--platform` 选 `android`、`kmp` 或 `jvm`；`--theme` 选 `os3` 或 `os4`；`--layout` 选 `compact` 或 `adaptive`。`--package` 指定包名，`--out` 指向新目录。`--window` 仅用于 `jvm` 或有桌面 JVM 目标的 `kmp` 工程。只有 `--platform kmp --window` 可用 `--jvm-target` 指定目标名（默认 `desktop`）。详见[工程接入](docs/zh-CN/references/setup.md)。

## 按需求查找

| 需求 | 决策与专题 |
| --- | --- |
| OS3 / OS4 迁移 | 保留交互和业务状态，按[组件对照](docs/zh-CN/references/surfaces.md)替换视觉实现 |
| 主题和能力回退 | [明暗、Monet、圆角和模糊](docs/zh-CN/references/theme.md)分别处理用户选择与生效值 |
| 栏位、表单与双栏 | [可用空间](docs/zh-CN/references/layout.md)决定布局，处理安全区、折叠标题、横纵回弹、RTL 与大字体 |
| 切换同级页面 | 模板的点击与横滑共用[分页容器](docs/zh-CN/references/layout.md#pager)。OS4 侧栏展开时点击即时切页，其他栏位点击采用弹簧转场。横滑方式单独选择。 |
| 纯色、重影或接缝 | 核对[普通栏模糊](docs/zh-CN/references/blur.md)、[玻璃采样范围](docs/zh-CN/references/surfaces.md#sampling)和[分组补色](docs/zh-CN/references/groups.md) |
| 设置与输入 | [Preference 与选择器](docs/zh-CN/references/preferences.md)处理开关、复选、单选、分组下拉、滑杆、行内输入与精确输入 |
| 表面层级与键盘 | [弹窗、底部面板、菜单和搜索](docs/zh-CN/references/overlays.md)分别处理焦点、读屏、提交和退出 |
| 详情、多标签与手势 | [导航宿主](docs/zh-CN/references/navigation.md)隔离各栈和草稿，协调预测返回、转场圆角与外部入口 |
| 符号与窗口 | [可选模块](docs/zh-CN/references/optional.md)说明图标风格、方向、操作名称和多窗口弹层归属 |

<a id="examples"></a>
## Kotlin 示例

按专题说明复制所需文件并统一包名。[双样式](docs/zh-CN/references/surfaces.md#dual-style)需要共享模板和两套样式实现；[滑杆与单选弹窗](docs/zh-CN/references/preferences.md#choices)共用一个页面宿主。示例默认使用英文文案，接入后用应用资源本地化。持久化和路由使用稳定的业务 ID。

| 示例 | 可复用场景 |
| --- | --- |
| [DualStyle.kt](skills/miuix/assets/examples/DualStyle.kt) | 运行时切换 OS3 / OS4，共用页面状态和编辑草稿 |
| [FloatingTabs.kt](skills/miuix/assets/examples/FloatingTabs.kt) | OS3 悬浮底栏、胶囊模糊与边距 |
| [GlassNavigation.kt](skills/miuix/assets/examples/GlassNavigation.kt) | OS4 导航与操作栏切换、顶栏按钮间距、返回按钮和横向回弹标签栏 |
| [GlassSearch.kt](skills/miuix/assets/examples/GlassSearch.kt) | 配合 [GroupedSettings.kt](skills/miuix/assets/examples/GroupedSettings.kt)，从顶栏或设置行打开搜索。按原分组展示匹配项，协调转场、区分同名结果。取消搜索后恢复浏览位置和焦点，按需恢复上次查询。 |
| [GroupedSettings.kt](skills/miuix/assets/examples/GroupedSettings.kt) | 缩进表单分组、长列表拼接补色与拼接卡片内的可折叠动态行动画 |
| [MergeEdges.kt](skills/miuix/assets/examples/MergeEdges.kt) | 同一原点的嵌套边距合并 |
| [NavigationIcons.kt](skills/miuix/assets/examples/NavigationIcons.kt) | OS3 顶栏操作排列、返回按钮与导航图标 |
| [NotesHost.kt](skills/miuix/assets/examples/NotesHost.kt) | 详情导航、返回与转场圆角 |
| [ScalePreference.kt](skills/miuix/assets/examples/ScalePreference.kt) | 百分比滑杆、输入校验和确认 |
| [SyncPolicy.kt](skills/miuix/assets/examples/SyncPolicy.kt) | 带说明的单选弹窗 |
| [TabPager.kt](skills/miuix/assets/examples/TabPager.kt) | 配合 [NavigationPager.kt](skills/miuix/assets/NavigationPager.kt) 连接标签栏和两个列表。支持仅点击或同时允许横滑、切换手势模式及中断后重新对齐。 |

<a id="checks"></a>
## 验证与复现

在仓库根目录运行 `python3 tests/check.py`，离线检查双语文档配对、锚点、本地链接、源码链接的版本和代码示例。脚本还检查生成参数、源码目录、依赖和已有输出保护。条件、默认值和例外的含义仍需逐项对照两版审查。`tests/` 位于技能安装包外。

验证 `0.9.5-rc08` 模板时，准备 JDK 21、Android SDK 37.2 和 Gradle 9.9.4。选择一个新目录，使用已有的 Gradle Wrapper。默认从 Google Maven 和 Maven Central 解析依赖；若目标版本仅在本地发布，在生成工程的 `settings.gradle.kts` 中把本地 Maven 仓库加到 `dependencyResolutionManagement.repositories`，再执行第二条命令。

```sh
python3 tests/prepare.py /tmp/miuix-checks
/path/to/gradlew -p /tmp/miuix-checks :os3:desktopTest :os4:desktopTest :jvm:test :androidOs3:assembleDebug :android:assembleDebug
```

- **自动验证**：验证两套样式的 KMP 桌面交互、独立 JVM 模块接入、两套 Android APK 的编译与清单合并。桌面测试使用受控输入和模拟的能力条件；实际着色器回退以设备表现为准。
- **原生窗口**：在可打开桌面窗口的环境中，给 `tests/prepare.py` 加 `--native-windows`。`:jvm:test` 会打开主窗口与独立对话窗口，检查各自的弹层归属。
- **设备验收**：安装 APK 后按[验收清单](docs/zh-CN/references/verify.md)检查系统返回、IME、触摸、横竖屏和低版本回退。真机性能和其他 KMP 目标在对应环境验收。
- **产品集成**：示例宿主使用内存状态。偏好跨重启恢复、异步写入和多窗口同步由应用的[设置仓库](docs/zh-CN/references/setup.md#state)验证。
