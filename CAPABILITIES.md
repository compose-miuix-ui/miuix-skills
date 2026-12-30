# miuix-skills capabilities and limits

English · [简体中文](CAPABILITIES.zh-CN.md)

Use [`miuix`](skills/miuix/SKILL.md) to build, migrate, or review a Miuix UI in an existing Compose project. See the [README](README.md) for installation and generation commands.

## What you get

| Resource | Provides | Your app supplies |
| --- | --- | --- |
| [Settings generator](skills/miuix/scripts/starter.py) | Kotlin sources for one OS3 or OS4 style, a Gradle snippet, and an optional desktop entry point | Module integration, resources, preference storage, and navigation |
| [Examples](#examples) | Kotlin files and host requirements for individual features | Data, stable IDs, action handlers, and available space |
| Development and review guides | Component choices for the target version and checks for layout, materials, interactions, and restoration | Product decisions and verification on each target platform |

The starter has Profile and Settings tabs, a display name editor, standard and dynamic colors, and separate switches for smooth corners and blur. `compact` keeps the bottom bar. `adaptive` switches between a bar and a rail based on window shape and available width. Add list-detail panes, search, multiple back stacks, or runtime style switching as needed.

## Platforms and options

- **Android Jetpack Compose:** Android-only sources, Activity and mixed View hosts, system bars, the IME, back handling, and [older devices](skills/miuix/references/setup.md#android).
- **Compose Multiplatform:** Shared UI, module dependencies, and platform boundaries. For iOS, macOS Native, JS, and Wasm, check the targets published for each module and verify them in the app.
- **Desktop JVM:** Standalone JVM and KMP desktop targets, [windows and title bars](skills/miuix/references/optional.md#window), keyboard input, and resizing.

Choose `--platform` (`android`, `kmp`, or `jvm`), `--theme` (`os3` or `os4`), and `--layout` (`compact` or `adaptive`). Set `--package` to your package name and `--out` to a new directory. Add `--window` only for `jvm` or a `kmp` project with a desktop JVM target. Only `--platform kmp --window` accepts `--jvm-target` (default: `desktop`). See [setup](skills/miuix/references/setup.md).

## Find a guide

| Task | Decision |
| --- | --- |
| Migrate between OS3 and OS4 | Preserve interactions and business state while changing [visual components](skills/miuix/references/surfaces.md). |
| Apply a theme or fallback | Separate preferences from effective [light, dark, Monet, corner, and blur settings](skills/miuix/references/theme.md). |
| Lay out navigation, forms, or two panes | Use [available space](skills/miuix/references/layout.md) to handle insets, collapsing titles, overscroll on both axes, RTL, and large text. |
| Switch peer pages | The starter shares one [pager](skills/miuix/references/layout.md#pager) between taps and swipes. Taps use a spring except on an expanded OS4 rail, where they switch immediately. Choose swipe behavior separately. |
| Diagnose solid fills, ghosting, or seams | Check [bar blur](skills/miuix/references/blur.md), [glass sampling bounds](skills/miuix/references/surfaces.md#sampling), and [joined card fills](skills/miuix/references/groups.md). |
| Edit preferences | Choose [rows and pickers](skills/miuix/references/preferences.md) for switches, checkboxes, radio buttons, grouped dropdowns, sliders, inline text input, and exact input. |
| Handle overlays and keyboards | Coordinate focus, screen readers, submission, and dismissal for [dialogs, sheets, menus, and search](skills/miuix/references/overlays.md). |
| Manage detail screens, tabs, and gestures | Give each stack and draft its own identity in the [navigation host](skills/miuix/references/navigation.md). Coordinate predictive back, transition corners, and external entry points. |
| Select icons or manage windows | Check [optional modules](skills/miuix/references/optional.md) for icon style, direction, accessible names, and overlay ownership across windows. |

<a id="examples"></a>
## Kotlin examples

Copy the files listed in each guide into the same package. [Runtime switching](skills/miuix/references/surfaces.md#dual-style) needs the shared starter and both styles. The [slider and radio dialogs](skills/miuix/references/preferences.md#choices) share a page host. Localize English labels through the app's resources. Use stable IDs for storage and routing.

| Example | Use it for |
| --- | --- |
| [DualStyle.kt](skills/miuix/assets/examples/DualStyle.kt) | Switch OS3/OS4 at runtime while retaining page state and drafts. |
| [FloatingTabs.kt](skills/miuix/assets/examples/FloatingTabs.kt) | Add an OS3 floating bottom bar with capsule blur and insets. |
| [GlassNavigation.kt](skills/miuix/assets/examples/GlassNavigation.kt) | Switch OS4 navigation and action bars, space top app bar buttons, add a back button, and handle horizontal tab overscroll. |
| [GlassSearch.kt](skills/miuix/assets/examples/GlassSearch.kt) | Use with [GroupedSettings.kt](skills/miuix/assets/examples/GroupedSettings.kt) to search from the top bar or a settings row. Group matches by their original section, coordinate transitions and distinguish duplicate titles. Canceling restores browsing position and focus. Restore the last query on request. |
| [GroupedSettings.kt](skills/miuix/assets/examples/GroupedSettings.kt) | Inset form groups, fill seams in long lists, and animate collapsible rows in joined cards. |
| [MergeEdges.kt](skills/miuix/assets/examples/MergeEdges.kt) | Merge nested insets measured from the same origin. |
| [NavigationIcons.kt](skills/miuix/assets/examples/NavigationIcons.kt) | Arrange OS3 top app bar actions and choose back and navigation icons. |
| [NotesHost.kt](skills/miuix/assets/examples/NotesHost.kt) | Navigate to details, handle back, and clip transitions. |
| [ScalePreference.kt](skills/miuix/assets/examples/ScalePreference.kt) | Preview a percentage and validate exact input before confirmation. |
| [SyncPolicy.kt](skills/miuix/assets/examples/SyncPolicy.kt) | Offer mutually exclusive choices with explanatory text in a dialog. |
| [TabPager.kt](skills/miuix/assets/examples/TabPager.kt) | Use [NavigationPager.kt](skills/miuix/assets/NavigationPager.kt) with a tab row and two lists. Choose tap-only navigation or swipes, switch gesture modes and realign interrupted page changes. |

<a id="checks"></a>
## Local verification

From the repository root, run `python3 tests/check.py` offline. It checks document pairs, anchors, local links, source link versions, and code samples. It also checks generator arguments, source directories, dependencies, and protection against overwriting existing output. Review the meaning of conditions, defaults, and exceptions in both languages separately. The skill package excludes `tests/`.

To verify `0.9.5-rc08`, use JDK 21, Android SDK 37.2, and an existing Gradle 9.9.4 wrapper. Choose a new directory. Dependencies resolve from Google Maven and Maven Central by default. If the target version is only available locally, add the local Maven repository to `dependencyResolutionManagement.repositories` in the generated `settings.gradle.kts` before the second command.

```sh
python3 tests/prepare.py /tmp/miuix-checks
/path/to/gradlew -p /tmp/miuix-checks :os3:desktopTest :os4:desktopTest :jvm:test :androidOs3:assembleDebug :android:assembleDebug
```

- **Automated checks:** Exercise both styles on KMP desktop, test standalone JVM integration, and build both Android APKs with manifest merging. Desktop tests simulate capability changes. Verify actual shader fallback on devices.
- **Native windows:** On a desktop display, pass `--native-windows` to `tests/prepare.py`. `:jvm:test` opens a main window and a separate dialog window to check which window owns each overlay.
- **Device checks:** Install the APKs and follow the [checklist](skills/miuix/references/verify.md) for system back, IME, touch, orientation changes, and fallback on older devices. Verify performance on physical devices and test other KMP targets in their own environments.
- **App integration:** The sample hosts keep settings in memory. Test persistence across restarts, asynchronous writes, and multi-window synchronization with the app's [settings repository](skills/miuix/references/setup.md#state).
