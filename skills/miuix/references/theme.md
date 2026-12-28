# App-wide theme and device capabilities

Store user preferences at the app level. Platform capabilities affect only what the app renders, not the saved preferences. The starter provides two independent switches, both on by default at first launch. In an existing app, keep its defaults and storage policy.

<a id="blur"></a>
## Blur preference and effective state

- **When blur is active:** `blurActive = value.blurEnabled && isRuntimeShaderSupported()`. Calculate the effective state of smooth corners separately. On API 24–32, the starter shows both switches as off and disables them, preserving both preferences.
- **Custom bars:** First determine whether the current component library and layout show the bar. Then use one condition for [dedicated recording, drawing and fallback](blur.md#custom), for example `sampleBar = showFloatingBar && blurActive`. If the top and bottom bars share a backdrop, keep recording while either bar still samples it.
- **When blur is off:** Restore a solid background. Keep the controls, selection and interactions. For OS4, follow the [fallback rules for each component](surfaces.md#fallback). A custom `glassPanel` already clips its fallback to the shape but provides no background fill by default. For a solid background, supply a fill via `fallback`. `shadow` and `stroke` control the shadow and outline separately.

<a id="corners"></a>
## Theme and corners

In the root theme, use `remember` to retain the `ThemeController`, keyed by the color parameters. The standard modes are `System`, `Light` and `Dark`. Their dynamic color counterparts are `MonetSystem`, `MonetLight` and `MonetDark`. Preserve the light or dark mode choice when toggling dynamic color. Read `colorScheme` and `textStyles` from `MiuixTheme` on each screen.

### Monet: show the effective color specification (rc07)

When `keyColor` is null, the platform determines the palette. Android 12+ uses the system palette. Earlier Android versions and Skiko use the built-in seed color `0xFF6750A4`. You can hide the style and specification options that apply only to a custom seed color. When you supply `keyColor` explicitly, offer the following options by palette style:

| `ThemePaletteStyle` | Specification selector |
| --- | --- |
| `TonalSpot`, `Neutral`, `Vibrant`, `Expressive` | Offer `Spec2021` or `Spec2025` |
| `Cmf` | Show 2026. The library applies it automatically. |
| All other styles, including `Rainbow` | Show 2021. |

When the specification is fixed, disable the selector but keep the saved preference. For example, if the user selects `Spec2025` and switches to `Rainbow`, show 2021. Switching back to `TonalSpot` restores 2025.

### Smooth corners

Persist `smoothCorners` and `blurEnabled` separately. At each Compose root, wrap the theme, navigation and overlays in `CompositionLocalProvider(LocalSquircleEnabled provides value.smoothCorners)`. `isSquircleEnabled()` returns the effective value after accounting for platform support.

When smooth corners are off or the platform lacks runtime shader support, Miuix components, glass surfaces and smooth corner modifiers all use circular arcs instead. Circles stay circular. Turning off blur alone leaves the corner preference in effect.

- **Plain surfaces:** Use `squircleBackground`, `squircleClip`, `squircleSurface` (clips the background and ripple together) and `squircleBorder` with a matching radius from `.squircle`. Use start/end for RTL support.
- **Glass outlines:** Glass components resolve their shapes automatically. In rc07, `GlassShape` in `.material` replaces `smoothing` with `extension`. This multiplier limits how far the curve extends along a straight edge and ranges from `1f` to `2f`. Use the default `1.1f` for the previous smoothing effect or `1f` to always use circular arcs. Check positional arguments during migration too: `1f` now means circular arcs.
- **Compose clipping, backgrounds and shadows:** In composition, use `rememberSquircleShape(shape)` from `.squircle` to resolve a `RoundedCornerShape`, `AbsoluteRoundedCornerShape` or `GlassShape`. Pass the result to `clip`, `background` or `shadow`. For example, `rememberSquircleShape(GlassCapsule)` works for horizontal and vertical capsules and produces a circle in square bounds. With smoothing on, each corner radius is limited to half the shorter side. Use the original `RoundedCornerShape` directly if one corner needs a larger radius.
- **Custom paths:** `Path.addSquircleRect` can draw smooth corners even on API 24–32 and ignores the global switch. To match the components, read `isSquircleEnabled()` in composition and pass it explicitly to `squircleEnabled`. Specify dimensions and radii in pixels. Include the effective state and dimensions in the cache key for a path or Painter.
