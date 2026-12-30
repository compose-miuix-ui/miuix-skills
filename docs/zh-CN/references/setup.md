# 工程接入、宿主与状态

[English](../../../skills/miuix/references/setup.md) · [中文目录](../SKILL.zh-CN.md)

## 选择源码目录和依赖

检查 UI 模块、`settings.gradle.kts` 和版本目录。Miuix 坐标为 `top.yukonga.miuix.kmp:<module>:<version>`，各模块使用同一版本。沿用项目的 Compose 编译器和运行时，确认仓库包含 `google()` 和 `mavenCentral()`。

模板基于 `0.9.5-rc08`，[参考构建](verify.md#sources)使用 Kotlin 2.5.0、Compose Multiplatform 1.13.0 和 JDK 21。按[工程实际解析的版本](verify.md#version)适配模板。含 Android 目标时先查[编译 SDK 与宿主要求](#android)。

| 工程 | 源码目录 | 依赖写在哪里 | 模块示例 |
| --- | --- | --- | --- |
| 纯 Android | `src/main/kotlin` 或 `src/main/java` | 模块 `dependencies` | `miuix-ui-android` |
| KMP 共享 UI | `src/commonMain/kotlin` | `commonMain.dependencies` | `miuix-ui` |
| KMP 的 JVM 窗口 | `src/desktopMain/kotlin` 或 `src/jvmMain/kotlin` | 对应 JVM 源集 | `miuix-window` |
| 纯 JVM Desktop | `src/main/kotlin` | 模块 `dependencies` | `miuix-ui-desktop`、`miuix-window-desktop` |

下文的 Miuix 模块名按 KMP 坐标书写。纯 Android 模块加 `-android`，纯 JVM 模块加 `-desktop`。AndroidX 依赖不加这些后缀。

- 两代都用 `miuix-ui`，它已包含 `miuix-core` 和 `miuix-squircle`。模板导航图标另需 `miuix-icons-symbol`。已有 `ImageVector` 可替换 `rememberTabIcons` 并移除这项直接依赖。
- 两套模板都直接依赖 `miuix-preference` 和 `androidx.navigationevent:navigationevent-compose:1.2.0`。前者提供设置行，后者供 [DialogFocus](../../../skills/miuix/assets/DialogFocus.kt) 在弹窗退场时接管返回。
- OS3 用普通组件。模板为栏位模糊引入 `miuix-blur`（传递导出 `miuix-material`）。若只用实色栏，可先从共享页面和 OS3 样式实现中移除 Blur 相关导入、采样源类型、录制、模糊绘制和开关，再移除 Blur 依赖。
- OS4 加 `miuix-glass`，它传递引入 Blur、Material 和 UI，Preference 仍需单独声明。关闭模糊时保留 Glass 组件。双样式应用合并两套依赖。
- `miuix-ui` 不依赖 `material3-window-size-class`。直接使用该库时自行声明依赖。模板按[窗口形态和可用宽度](layout.md#breakpoints)换栏，无需该库。
- [导航](navigation.md)和[窗口](optional.md#window)按需添加。KMP 共享代码用共享资源；Activity、文件选择、AWT 和存储由平台层提供。iOS、macOS Native、JS、Wasm 先核实模块发布了哪些目标、工程的 Kotlin 工具链是否支持 Kotlin Archive。由 Gradle 从基础坐标解析平台变体。

## 生成与手动接入

在目标工程根目录用 Python 3.9+ 运行已安装的[生成器](../../../skills/miuix/scripts/starter.py)。`--out` 指向尚未创建的目录。以下命令使用项目级 `.agents` 安装路径：

```sh
python3 .agents/skills/miuix/scripts/starter.py --platform android --theme os3 --layout adaptive --package app.example.settings --out generated-settings
```

脚本将源码写入新目录的 `src/`，在终端打印 Gradle Kotlin DSL。

- **平台和样式**：`--platform android|kmp|jvm`，`--theme os3|os4`。`--layout compact` 固定底栏，`adaptive` 按[窗口形态与可用宽度](layout.md#breakpoints)换栏。
- **包名**：`--package` 用点分隔，每段以 ASCII 字母开头，后续仅用 ASCII 字母、数字或下划线。生成器拒绝 Kotlin 硬关键字和 `kotlin` 根包；KMP 和 JVM 还会拒绝 `java` 根包。
- **窗口**：`--window` 为 `jvm` 工程或有桌面 JVM 目标的 `kmp` 工程生成[桌面入口](../../../skills/miuix/assets/desktop/SettingsWindow.kt)。只有 `--platform kmp --window` 可传 `--jvm-target`。默认值 `desktop` 对应 `jvm("desktop")`；`jvm()` 传 `jvm`，`jvm("workstation")` 传 `workstation`。
- **单模块**：合入已有 Compose 模块。KMP 片段放在目标声明之后，窗口依赖只放在对应 JVM 源集。
- **多模块**：共享模块接收 `commonMain` 源码和依赖。`Settings.mode` 公开 `ColorSchemeMode`，用 `api` 导出 `miuix-ui`。桌面启动模块依赖共享模块，接收 [SettingsWindow.kt](../../../skills/miuix/assets/desktop/SettingsWindow.kt)、[窗口依赖](optional.md#window)和 Desktop 运行时。纯 JVM 启动模块用 `src/main/kotlin` 和 `miuix-window-desktop`。仅供模块内部使用的依赖用 `implementation`。

**手动接入**：把 [Settings.kt](../../../skills/miuix/assets/Settings.kt)、[NavigationPager.kt](../../../skills/miuix/assets/NavigationPager.kt)、[DialogFocus.kt](../../../skills/miuix/assets/DialogFocus.kt) 和一份样式实现（[OS3](../../../skills/miuix/assets/os3/SettingsShell.kt) 或 [OS4](../../../skills/miuix/assets/os4/SettingsShell.kt)）放到同一模块、同一包。选 OS4 时把 `SettingsHost` 的默认调用从 `Os3Shell()` 改为 `Os4Shell()`；固定底栏时把 `ADAPTIVE_LAYOUT` 设为 `false`。生成器已按参数完成这两步。需要[运行时切换](surfaces.md#dual-style)时再接入两套样式。

在 Android `setContent` 或已有 Compose 宿主内调用 `SettingsApp`。下面是放在同包中的内存演示，便于先确认能运行：

```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun SettingsDemo() {
    var value by remember { mutableStateOf(Settings()) }
    SettingsApp(
        value = value,
        onChange = { update -> value = update(value) }
    )
}
```

已有根主题时，把 [SettingsTheme 的配色和圆角](theme.md)合入根，页面调用 `SettingsScreen(value, onChange)`。模板和示例默认使用英文文案，接入应用时沿用项目的资源和本地化约定。业务 ID、路由和存储值独立于显示文本。

<a id="state"></a>
## 按保存周期分配状态

| 状态 | 持有者与恢复方式 |
| --- | --- |
| 应用偏好 | 由设置仓库持久化稳定 ID 和用户选择，应用重启后恢复，各窗口共用。 |
| 预览选项 | 材质或栏位样式仅供预览时，在页面内用 `remember` 保存。页面离开组合后预览重置，不改动已保存的偏好。 |
| 临时交互 | 拖动预览用 `remember`。需要跨重建保留的弹窗可见性和草稿放在页面层，用 `rememberSaveable` 和 `rememberTextFieldState` 恢复。需要确认的编辑在用户确认后才写入仓库。 |

**更新旧模板**：`SettingsApp` 和 `SettingsScreen` 的 `onChange` 现在接收 `SettingsUpdate`，即 `(Settings) -> Settings`，而非完整的 `Settings`。内存示例把 `{ value = it }` 改为 `{ update -> value = update(value) }`。这是本仓库的模板变更，与 Miuix 库的版本升级无关。

**一次事件只改目标字段。** 持有者在执行更新时传入最新值。比如先关模糊、再关圆角，第二次更新应保留尚未回显的第一次修改。异步写入时，在仓库的原子更新或串行事务中应用 `update`；已有按字段写入的接口时，直接沿用。

`remember` 演示只在当前组合内保留偏好。恢复编辑草稿、恢复导航栈和应用重启后恢复已保存偏好是三件事，分别由页面、[导航宿主](navigation.md)和设置仓库负责。持久化失败时保留可重试的输入，效果显示见[主题与能力](theme.md#blur)。

<a id="android"></a>
## Android 编译与宿主

Android AAR 要求 **编译 SDK 至少为 37.2**，纯 Android 和 KMP 的 Android 目标都适用。使用 AGP 9.5.3 时，在模块的 `android { … }` 中指定次版本：

```kotlin
compileSdk {
    version = release(37) { minorApiLevel = 2 }
}
```

`targetSdk` 按应用发布计划设置。`minSdk` 决定可安装的系统版本，普通模块从 API 24 起，Blur 从 API 33 起。清单豁免只影响 `minSdk` 合并。

**返回宿主**：模板的名称弹窗会注册 `NavigationBackHandler`。Android 宿主须提供 `NavigationEventDispatcherOwner`，例如使用 `androidx.activity:activity-compose:1.13.1` 的 `ComponentActivity`。混合 View 或自定义宿主先检查 `LocalNavigationEventDispatcherOwner.current` 是否可用，再打开弹窗，用系统返回关闭并重新打开。

**窗口**：Activity 用 `enableEdgeToEdge()` 和 `setContent`。独立页面铺满窗口，嵌入页面按[剩余安全区](layout.md#insets)布局。

<a id="ime"></a>
**键盘避让**：对于含输入框的边到边 Compose 页面，在 `AndroidManifest.xml` 中为每个宿主 `<activity>` 设置 `android:windowSoftInputMode="adjustResize"`，让 Compose 收到 IME 边距。核对合并后的清单，尤其是由独立 Activity 承载设置页时。

**系统栏图标**：应用能独立切换明暗时，由窗口宿主按系统栏背后的实际底色更新图标。以页面 `surface` 铺底为例，在 `SettingsTheme` 内、`SettingsScreen` 外设置：

```kotlin
val bars = remember(window) {
    WindowCompat.getInsetsController(window, window.decorView)
}
val light = MiuixTheme.colorScheme.surface.luminance() >= 0.5f
SideEffect {
    bars.isAppearanceLightStatusBars = light
    bars.isAppearanceLightNavigationBars = light
}
```

这里的 `window` 来自 Activity，导入 `androidx.core.view.WindowCompat` 和 `androidx.compose.ui.graphics.luminance`。验收时让系统保持浅色，应用切到深色，再切回跟随系统。

**启动主题、启动页与多任务**：在 Compose 绘制首帧之前，Android 按清单主题渲染启动窗口和启动页，并按 `ActivityManager.TaskDescription` 与主题色（`android:colorBackground`、`android:colorPrimaryDark`）绘制多任务顶栏与占位表面。

- 提供明暗双套启动主题（`values/themes.xml` 继承 `android:Theme.Material.Light.NoActionBar`，`values-night/themes.xml` 继承 `android:Theme.Material.NoActionBar`）。将 `android:windowBackground`、`android:colorBackground`、`android:colorPrimary` 和 `android:colorPrimaryDark` 指向对应的明暗底色（如 `@android:color/background_light` 与 `@android:color/background_dark`），设置匹配的 `android:windowLightStatusBar`；当 `minSdk` 较低时，将高版本属性放入对应的 `values-v*` 目录（`android:windowLightNavigationBar` API 27+、`android:forceDarkAllowed="false"` API 29+、`android:windowSplashScreenBackground` 与 `android:windowSplashScreenAnimatedIcon` API 31+）。在 `<application>` 下添加 `<meta-data android:name="android.vivo_nightmode_support" android:value="false" />`，以在 OriginOS 上保留 Miuix 配色。
- 在 API 33+ 上，于主题内读取 `MiuixTheme.colorScheme.surface.toArgb()`，并在 `LaunchedEffect(surface)` 中通过 `ActivityManager.TaskDescription.Builder`（`setPrimaryColor`、`setBackgroundColor`、`setStatusBarColor`、`setNavigationBarColor`）更新 `setTaskDescription`，使多任务卡片动态跟随应用内明暗覆盖与 Monet 配色。

让主 Activity 和独立 Activity 共用主题、平滑圆角和模糊偏好。每个 Activity 分别管理自己的窗口边距、焦点和采样源。重建时先恢复页面与草稿，区分[启动 Intent 和新 Intent](navigation.md#tabs)。切换语言若需暂时拦截输入，将标记限定在即将退出的 Activity 实例。

**混合 View 宿主**：`MiuixTheme` 在 API 30+ 默认启用挖孔修正。它会给 `LocalView` 的父 View（否则根 View）设置 Insets 监听器和动画回调，最后一个使用该修正的主题离开组合时清空两项回调。若宿主已在同一 View 上设置其中任一回调，默认修正可能覆盖它。两项回调应由同一方管理。若由宿主接管，在主题外提供 `LocalDisplayCutoutFixEnabled provides false`（`.theme` 包），由宿主处理两项回调。验证横屏缺口和 IME 动画。

该修正仅在当前窗口与最大窗口的边界一致时优先采用窗口指标中的缺口，否则使用系统派发给当前窗口的 `DisplayCutout`。横屏切换分屏和小窗时，检查实际缺口处有避让，窗口外的挖孔不占用正文空间。

### API 24–32 兼容

检查最终依赖中的 Blur，包括 OS3 直接引入、OS4 通过 Glass 引入和 KMP 共享模块带入的版本。Glass 自身的 `minSdk` 为 24，传递引入的 Blur 仍要求 33。若应用覆盖 API 24–32 且引入 Blur，先为每个入口提供能力判断和对应的[无采样回退](surfaces.md#fallback)，再按项目策略合入以下豁免。保留已有 `tools:overrideLibrary` 项。需要其他兼容方案时，先确认依赖选择和最低系统版本。

```xml
<manifest xmlns:tools="http://schemas.android.com/tools">
    <uses-sdk tools:overrideLibrary="top.yukonga.miuix.kmp.blur" />
</manifest>
```

运行时用 `top.yukonga.miuix.kmp.material.isRuntimeShaderSupported()` 判断能力。Android 从 API 33 支持运行时着色器，`isRenderEffectSupported()` 对应的是 API 31 起的另一项能力。
