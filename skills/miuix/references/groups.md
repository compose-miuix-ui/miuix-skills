# Group headings and joined cards

Use a single `Card` for a short group or content that needs to transform as a unit. For multiple groups of settings, start with a separate `item` for each group. If a long group needs per-row composition and measurement, register each row as a lazy list item and join the rows visually into one card. Only fill seams between adjoining segments. Skip this step for whole cards and separate cards with gaps between them.

<a id="small-title"></a>
## SmallTitle and spacing

- **Title:** Place `SmallTitle` outside the card, before the group. Use a localized group name such as “Network” or “Appearance”. On a page with one group, you can use the page title instead. Remove empty groups along with their titles and spacing. Use `summary` for row descriptions.
- **Alignment:** `SmallTitle` defaults to `subtitle`, `onBackgroundVariant`, and `insideMargin` of `28.dp` horizontally and `8.dp` vertically. Align it with the actual row text. `CheckboxPreference` and `RadioButtonPreference` put their controls at the start by default, shifting the text even without an icon. Adjust the heading inset or move the control to the end if appropriate.
- **Spacing:** If the page starts with a title, use the title’s own spacing. If it starts with a card, leave `12.dp` above the first segment. When splitting a long group into rows, leave no gaps between segments. Apply the group’s bottom spacing only to the last segment, typically `12.dp` or `6.dp` for compact groups. Use `0.dp` for the last group if the page already has enough space at the bottom.

### When the parent already adds padding

Measure from the start edge of the width-constrained content to the start of the text. Count the parent’s padding toward the total. For example, with default row padding and no leading icon, control, or other content:

| Layout | Title text start | Row text start |
| --- | --- | --- |
| Full-width list in the [shared starter](../assets/Settings.kt) | Default `SmallTitle` inset of `28.dp` | `12.dp` card margin + `16.dp` row padding |
| Form with `12.dp` padding on each side | `12.dp` parent padding + `16.dp` title padding | `12.dp` parent padding + `16.dp` row padding |

For short groups, use [InsetSettingsGroup](../assets/examples/GroupedSettings.kt) to put the title and the entire card in one `Column`. Pass `insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp)` to the title. The outer `spacedBy` separates whole groups only, leaving `8.dp` between the bottom of the title text and the top of the card.

```kotlin
Column(
    modifier = Modifier.padding(horizontal = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    InsetSettingsGroup("Security") { securityRows() }
    InsetSettingsGroup("Appearance") { appearanceRows() }
}
```

## Join segments first, then fill seams as needed

Determine the first and last rows from the entire sorted, filtered group. The viewport only determines which rows are visible. Check that adjacent rows share a color, have no margins between them and meet at square corners. If downsampling could expose a seam, extend the upper segment’s color downward once. Adjust these example values for the actual corner radii and rendering conditions.

| Row | Top corners | Bottom corners | Opaque bottom edge extension |
| --- | --- | --- | --- |
| Only row | 16.dp | 16.dp | None |
| First of several rows | 16.dp | 0.dp | 2px down |
| Each middle row | 0.dp | 0.dp | 2px down |
| Last row | 0.dp | 16.dp | None |

Put [GroupedSettings.kt](../assets/examples/GroupedSettings.kt) in the same package as the page. In `LazyColumn`, call `settingsGroup(group, title, rows, id, row)` with a localized title and sorted, filtered rows. Use a stable `group` ID unique across the list, not the localized `title`. Each `id` must be stable and unique within its group. The key encodes the length of `group`, so both IDs can contain colons.

- **Row content:** The segment surface already supplies the card background. For both styles, prefer [built-in preference rows](preferences.md#rows) such as `SwitchPreference`, `SliderPreference` and `CheckboxPreference`. Use a stable domain ID as the `key` and set `contentType` by reusable layout. Add placement animations as needed for rows that change order.
- **Why 2px:** When RenderNode downsamples at `0.5×`, it anti-aliases each segment’s edges independently. The background can show through at the seam. Where two opaque segments of the same color meet along a straight bottom edge, draw from `2px` inside the edge to `2px` outside it. Use physical pixels without changing the layout or hit area. Skip zero-height segments, rounded bottom edges, last segments and translucent `GlassCard` surfaces. Overlapping translucent layers darken the seam.
- **Order:** Outer margin → seam fill → background and corner clipping → inner padding. Use `squircleSurface` on the first and last segments to clip ripples. Draw only the background on middle segments. If a hairline remains, check whether an outer clip or offscreen layer cuts off the fill. Move animation clipping inside the seam fill layer.
- **Dynamic rows:** Recompute the first and last rows after additions, removals, filtering or collapse. For enter and exit animations, combine hideable rows at either end with the nearest always-visible row in a single segment so they share corners. If only one row is always visible or all rows can hide, use one surface for the entire group. Avoid running list item placement animations while content expands or collapses within a row. Remove the group’s bottom spacing when the whole group collapses.

Upstream rc07 includes `component/GroupedCardItems.kt` as sample code. For fixed rows, you can pass the segment modifier directly to the row’s root layout as in the upstream sample. If the row doesn’t accept a `modifier`, wrap it in a `Column` as in this example. `groupedCardItems`, `cardSegmentSurface` and `cardSegmentSeam` are not public library APIs.

To verify the result, switch between light and dark themes and toggle blur and smooth corners independently. Slowly scroll the seams past the top app bar, then expand and collapse the content. Look for horizontal lines within groups, strips of color outside groups and ripples that escape the card.
