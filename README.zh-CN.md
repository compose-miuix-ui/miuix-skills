# miuix-skills

[English](README.md) · 简体中文

[`miuix`](docs/zh-CN/SKILL.zh-CN.md) 帮助 AI 编程助手用 [Miuix](https://github.com/compose-miuix-ui/miuix) 开发、迁移和审查 Compose 界面，覆盖 Android Jetpack Compose、Compose Multiplatform 和 Desktop JVM。

## 能力与范围

- **工程接入与生成**：按平台生成 HyperOS 3（OS3）或 HyperOS 4（OS4）风格的设置页 Kotlin 源码、Gradle 依赖片段和可选的桌面窗口入口。
- **组件与主题**：标准设置行优先用 `miuix-preference`。OS4 弹窗、底部面板、下拉和菜单优先用目标版本已有的 Glass 组件。覆盖明暗模式、Monet 动态色、平滑圆角、背景模糊和低版本回退。
- **布局与滚动**：适配底栏、侧栏、主从双栏和系统安全区，处理顶栏折叠、分组标题对齐、越界回弹、[页面转场](docs/zh-CN/references/navigation.md#tabs)和[横滑切页时的跨轴拦截](docs/zh-CN/references/layout.md#pager)。
- **导航与交互**：区分页面导航和上下文操作，处理分组下拉、搜索历史、弹窗焦点、系统返回与状态恢复。
- **排查与审查**：按项目实际依赖版本检查组件选型，定位玻璃重影、卡片细线、重复边距和状态丢失等问题。

查看[能力清单与 Kotlin 示例](CAPABILITIES.zh-CN.md)，或直接查阅[接入指南](docs/zh-CN/references/setup.md)、[组件对照](docs/zh-CN/references/surfaces.md)和[验收清单](docs/zh-CN/references/verify.md)。

## 安装

所有语言都安装同一个 `miuix`。以 `skills/miuix` 下的英文指令为准。除非另有要求，助手会用你的语言回复。

### 通过 Skills CLI 安装

在目标应用项目根目录执行：

```sh
npx skills add compose-miuix-ui/miuix-skills --skill miuix --copy
```

已有本地仓库时，将 `compose-miuix-ui/miuix-skills` 换成本地路径，例如 `/path/to/miuix-skills`。

### 通过第三方 Skills 管理器安装

选择「从 GitHub 导入」或「添加 Git 仓库」，按管理器支持的方式填写：

| 导入方式                 | 填写内容                                                                  |
| ------------------------ | ------------------------------------------------------------------------- |
| 扫描整个仓库             | `https://github.com/compose-miuix-ui/miuix-skills`，扫描后选择 `miuix`    |
| 指定仓库子目录           | 在上述仓库中选择分支 `main`，路径填 `skills/miuix`                        |
| 直接粘贴 GitHub 目录链接 | `https://github.com/compose-miuix-ui/miuix-skills/tree/main/skills/miuix` |

### 手动或离线安装

从 GitHub 选择 **Code → Download ZIP** 并解压，或使用已有的本地仓库。将整个 `skills/miuix` 文件夹导入管理器，或复制到目标项目的 `.agents/skills/` 或 `.claude/skills/` 下。

安装后，`miuix/` 目录中应同时包含 `SKILL.md`、`references/`、`assets/` 和 `scripts/`。如果管理器只导入了 `SKILL.md`，请改用完整目录安装，以便访问专题指南、模板和生成器。

## 使用示例

> 用 $miuix 把现有设置页迁移到 OS4 风格，保留偏好存储和返回逻辑。窄窗口用底栏，宽窗口用侧栏。

## 生成设置页

使用 Python 3.9+，按安装位置调整脚本路径。下例适用于桌面 JVM 目标名为 `desktop` 的 KMP 模块。只生成共享界面、不需要桌面入口时，省略 `--window`。

```sh
python3 .agents/skills/miuix/scripts/starter.py --platform kmp --theme os4 --layout adaptive --window --package demo.settings --out miuix-starter
```

将新目录中的源码和终端打印的依赖片段合入已有 Compose 模块。将模板的英文文案替换为项目的本地化资源。

模板基于 [Miuix 0.9.5-rc08](docs/zh-CN/references/verify.md#sources)，Android 需要[编译 SDK 37.2 或更高版本及返回事件宿主](docs/zh-CN/references/setup.md#android)。已有项目可先看[升级要点](docs/zh-CN/references/verify.md#upgrade)。

## 维护指南

在同一次变更中同步更新英文规范和简体中文阅读版。两版都要区分 API 约束、设计建议和模板默认值。翻译时发现歧义，应同时澄清两版。安装包只包含 `skills/miuix`。在各专题直接说明规则，链接到包内示例。仅供核对的源码链接集中放在[验收指南](docs/zh-CN/references/verify.md#sources)，并固定到对应版本。

在本仓库运行 `python3 tests/check.py` 检查双语文档与生成器。桌面交互测试和 Android 构建步骤见[本地验证](CAPABILITIES.zh-CN.md#checks)。
