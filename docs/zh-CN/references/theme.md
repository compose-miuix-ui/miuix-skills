# 全局主题与设备能力

[English](../../../skills/miuix/references/theme.md) · [中文目录](../SKILL.zh-CN.md)

应用层分别保存模糊和平滑圆角偏好。模板中两项偏好默认开启，开关显示设备上实际生效的状态。已有应用沿用自己的默认值和存储策略。

<a id="blur"></a>
## 模糊偏好与实际效果

- **模糊生效条件**：[模板](../../../skills/miuix/assets/Settings.kt)中的 `value` 表示用户偏好。用 `blurActive = value.blurEnabled && isRuntimeShaderSupported()` 判断模糊是否生效，平滑圆角单独判断。模板在 API 24–32 将两项显示为关闭并禁用，保留各自偏好。
- **自定义栏**：用同一条件控制[录制、绘制与回退](blur.md#custom)。若两个栏共用采样源，只要其中一个还在采样，就保留录制。
- **关闭模糊**：普通栏恢复实色背景。OS4 沿用[各组件的无采样回退](surfaces.md#fallback)。两种样式都保留控件、选中项和交互。自定义 `glassPanel` 在回退时已按形状裁切，默认不填底色。需要实色时显式提供 `fallback` 填充，阴影和描边分别由 `shadow` 和 `stroke` 控制。

<a id="corners"></a>
## 主题和圆角

根主题以配色参数为键，用 `remember` 持有 `ThemeController`。普通模式为 `System`、`Light`、`Dark`，动态色为 `MonetSystem`、`MonetLight`、`MonetDark`。切换动态色时保留明暗选择。页面从 `MiuixTheme` 读取 `colorScheme` 和 `textStyles`。

### Monet：显示生效的色彩规范

`keyColor` 为空时走平台配色：Android 12+ 取系统调色板，较早的 Android 和 Skiko 使用内置种子色 `0xFF6750A4`。此时可收起种子色专用的风格和规范选项。显式传入 `keyColor` 时，按调色板风格提供选项：

| `ThemePaletteStyle` | 规范选择器 |
| --- | --- |
| `TonalSpot`、`Neutral`、`Vibrant`、`Expressive` | 可选 `Spec2021` 或 `Spec2025` |
| `Cmf` | 固定显示 2026，由库自动采用 |
| 其余风格，如 `Rainbow` | 固定显示 2021 |

固定规范时禁用选择器，保留原偏好。例如先选 `Spec2025`，切到 `Rainbow` 显示 2021，切回 `TonalSpot` 恢复 2025。

### 平滑圆角

`smoothCorners` 和 `blurEnabled` 分别持久化。在每个 Compose 根用 `CompositionLocalProvider(LocalSquircleEnabled provides value.smoothCorners)` 覆盖主题、导航和弹层。`isSquircleEnabled()` 返回结合平台能力的生效值。

关闭平滑圆角或平台缺少运行时着色器时，Miuix 组件、玻璃表面和平滑圆角修饰符统一改用普通圆弧，正圆不变。单独关闭模糊时，仍按圆角偏好绘制。

- **普通表面（`.squircle`）**：仅填色或不裁剪的圆角动画用 `squircleBackground`（无离屏层）。静态卡片、列表项和贴边叠层用 `squircleSurface`（裁背景与涟漪）或 `squircleClip`（Android API 33+ 复用离屏缓存且无毛边，Skiko 直接裁剪）。同半径描边用 `squircleBorder`，start/end 支持 RTL。
- **每帧重绘与 Compose `Shape`**：用 `rememberSquircleShape(shape)` 解析 `RoundedCornerShape`、`AbsoluteRoundedCornerShape` 或 `GlassShape`，交给 `clip`、`background` 或 `shadow`——内容每帧重绘（视频、实时画布）时优先用 `clip` 替代 `squircleClip`，避开 Android 离屏缓存失效。`rememberSquircleShape(GlassCapsule)` 适配胶囊与正圆；平滑开启时每角上限为短边一半（更大单角直接用 `RoundedCornerShape`）。
- **玻璃轮廓**：玻璃组件自动解析形状。`.material` 的 `GlassShape` 通过 `extension` 控制延伸倍数（`1f..2f`，默认 `1.1f`，`1f` 为圆弧）。
- **自绘路径**：`Path.addSquircleRect` 支持 API 24–32 且不读全局开关——显式传 `isSquircleEnabled()` 给 `squircleEnabled`，用像素单位，并将两者纳入路径/Painter 缓存键。
- **图标与徽章**：用 `squircleClip` 跟随 `LocalSquircleEnabled` 并匹配周围卡片曲率。仅文字徽章或需要容器的图标填底色，外源或圆形图标保持透明。
