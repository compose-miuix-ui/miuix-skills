# OS3: background blur for plain bars

OS3 uses `miuix-blur` to draw a blurred background for `TopAppBar`, `NavigationBar` or `FloatingNavigationBar`. In OS4, use the [sampling built into glass components](surfaces.md#sampling).

## Which layer to record

- **Top and bottom bars on the same screen:** As in the [starter](../assets/os3/SettingsShell.kt), attach `layerBackdrop` once to the [content container](../assets/Settings.kt). Both bars share this `LayerBackdrop`. Keep both outside the recording.
- **An outer bottom bar, a Pager and a top app bar on each page:** The bottom bar samples the entire Pager container. Each top app bar samples its own page content. Give each preloaded page and detail screen its own backdrop. When switching to a navigation rail that takes up layout space, remove the recording dedicated to the bottom bar but keep the top app bar blur.

Fill the pane and record the background before applying horizontal insets and any width limit. `rememberLayerBackdrop(backgroundColor = surface)` already fills the background. Add `background(surface)` after `layerBackdrop(source)` only if the backdrop uses the default empty background. Use a solid background when recording is off. Extend the list viewport behind the bars and account for their heights in `contentPadding`.

## Plain top app bars and full-width bottom bars

1. When [blur is active](theme.md#blur), create the backdrop with `rememberLayerBackdrop(backgroundColor = surface)`. When blur is off, stop recording but keep the screen and scroll state. The layer can change when the app returns to the foreground, so key any cached derived objects by the backdrop.
2. Draw the background before the bar's `windowInsetsPadding` to cover display cutouts and the status bar. Use `textureBlur` to blur only the background, keeping foreground text sharp. The starter uses `RectangleShape`, `blurRadius = 25f` and `surface.copy(alpha = 0.8f)`. Pass the numeric radius in dp directly here.
3. Give one layer responsibility for the background. The starter's `barBackground` switches between blur and a solid `surface` while the bar's own `color` stays transparent. If you use a `Box` for layering, draw the blurred background with `matchParentSize()` first, then place the bar on top. With manual insets, draw the solid `surface` fallback on the same layer before inset padding. The bar can supply its own solid color if it handles the insets itself.
4. Update the tint when the theme changes. Standalone screens can use the bar's built-in inset handling. For embedded bars, account for the [remaining insets](layout.md#insets). Have the bar intercept taps on empty areas so they don't activate list items underneath.

## Floating bottom bars: blur only the capsule

Place [FloatingTabs.kt](../assets/examples/FloatingTabs.kt) in the same module and package as the starter. In the `if (!wide)` branch of the [OS3 starter](../assets/os3/SettingsShell.kt), replace the entire `NavigationBar` call with `FloatingTabs(bars, icons, tabs, tab, bottomInsets, onSelect)`. `tab` is read-only. `onSelect` tells the host to switch tabs. When `bottomInsets` is `null`, the component handles the [bottom spacing](layout.md#bottom-bar). Otherwise, the outer container of `FloatingTabs` handles it.

Use `rememberSquircleShape` to resolve a `RoundedCornerShape` with the same radius as the bar. This keeps the sampling area, outline and bar in sync when smooth corners change. When the backdrop is null, the capsule returns to a solid `surfaceContainer` fill.

## Progressive blur

For custom gradients, rc07's `ProgressiveBlur` applies smooth interpolation after the power curve to soften the transition at the clear end. Use a positive `curve`. `1f` gives a symmetric transition. Values below `1f` concentrate the change near the most blurred end, and values above `1f` concentrate it near the clear end. Keep using `textureBlur` for plain rectangular bars. OS4's `GlassTopAppBar` and `GlassBottomSheet` have built-in progressive blur, but `progressiveBlur` defaults to `false`. Enable it explicitly when needed and follow the [sheet layout guidance](overlays.md#dialogs) for header spacing.

<a id="custom"></a>
## Custom bars: use one condition for recording and drawing

In both styles, base `sampleBar` on [bar visibility and effective blur](theme.md#blur), for example `showFloatingBar && blurActive`. Pass it to both the Pager and the bar.

| Condition | Background recording | Bar rendering |
| --- | --- | --- |
| Bar visible and `sampleBar` true | Attach a dedicated `layerBackdrop`. Record icon copies only if needed. | Sample and blur the background. Apply tint or refraction only if the design calls for it. |
| Bar visible and `sampleBar` false | Stop the dedicated recording and stop sampling icon copies. | Use a solid fill. Keep the selection indicator, taps and dragging. |
| Switch to another component library, a navigation rail or a different bar type | Remove the old bar's dedicated recording. Keep backdrops still in use by other controls. | Let the current control determine the effect. |

A custom bar can accept a nullable `Backdrop` and use a solid fill for null. If the component requires a non-null backdrop, follow its [fallback contract](surfaces.md#fallback).

## Troubleshooting

- **The background always looks solid:** Scroll colorful content behind the bar. Check device support, recording order, whether the reader and writer share the same backdrop, and whether the bar color is transparent.
- **Ghosting or content from the wrong page:** Check for self-sampling, multiple writers, stale cached backdrops and reuse across pages. For hairlines confined to joins, see [how to fill individual seams](groups.md).

Compare [SettingsPage.kt](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc07/example/shared/src/commonMain/kotlin/SettingsPage.kt), [PageUtils.kt](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc07/example/shared/src/commonMain/kotlin/utils/PageUtils.kt) and [AppContent.kt](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc07/example/shared/src/commonMain/kotlin/AppContent.kt).
