# Overlays, focus, and search

Choose the scope of the interaction first. Use a [dropdown](preferences.md#dropdown) for short choices, a dialog for focused confirmation, and a bottom sheet for longer supporting content. Menus follow an anchor. Modal dialogs and search cover the current task. On OS4, prefer [existing Glass components](surfaces.md). Sample the content behind the surface.

<a id="dialogs"></a>
## Confirm, cancel, and go back

Keep dialogs, sheets, and drafts in the nearest host that outlives the interaction. Lazy rows only launch them. Close anchored menus when the anchor disappears. See the [settings page](../assets/Settings.kt) and [filterable triggers](preferences.md#choices). Android needs a [back event host](setup.md#android).

- **Isolation:** Apply [DialogFocus](../assets/DialogFocus.kt)'s `background` to the entire underlying page. Keep the root `popupHost` outside it. Focus the field or selected item on open. Tab and Shift+Tab cycle through available controls, Enter activates a button, and Escape dismisses. Handle touch interception, keyboard focus, and screen reader semantics separately.
- **Restoration:** Keep one `DialogFocus` per trigger on the page. Call `triggerModifier()` on the corresponding row. After exit, call `restore()` to focus the trigger if it is still mounted. Use the bound `fallback` if the trigger is gone or cannot take focus. When navigating away, let the new page take focus.
- **Dialog and sheet exit:** Control visibility with `show`. Set it to `false` on dismissal and keep the overlay composed through the exit animation. Disable actions during exit and check current state again in callbacks. Reopening interrupts exit. Use `onDismissFinished` only for cleanup that requires a completed exit.
- **Menu exit:** An open `OverlayListPopup` or Glass menu intercepts an outside tap and requests dismissal without activating the page beneath it. If you own `show`, set it to `false` in `onDismissRequest`. Once exit starts, the old menu stops accepting clicks. Later touches can reach the page or reopen the anchor. Keep menu content, scroll position, and the backdrop until exit completes. `GlassDropdownPopup` can clean up in `onDismissFinished`.
- **Material:** The Glass dialog handles sampling. Use `GlassCard`, `GlassTextField`, and `GlassDialogButton` inside it as needed. Keep Preference components for rows. `WindowDialog` uses a separate Android window or a layer within the Skiko host. See [desktop windows](optional.md#window).
- **Drafts:** As in [NameEditor](../assets/Settings.kt), keep `rememberTextFieldState` and saveable editing state at page scope. Initialize from the saved value only on an explicit open. Preserve current input on recreation. Cancel, scrim taps, and back share one discard path. For synchronous saves, end editing before notifying the caller. For asynchronous saves, lock actions, close on success, and keep the draft for retry on failure.
- **Short windows:** Limit dialog height and let the content scroll. [DialogFocus.Panel](../assets/DialogFocus.kt) handles vertical scrolling and overscroll. Keep the body and actions in one scrollable area when the window is short, the keyboard is open, or text is long. You can truncate a preview, but retain the full draft.
- **Actions:** Usually give buttons equal width and a `12.dp` gap. Stack them if space is tight. On Glass buttons, use the default role for cancel, `Primary` for confirmation, and `Destructive` for destructive actions. Inherit the content color for text.
- **Bottom sheets:** The `OverlayBottomSheet` content callback has no arguments. `GlassBottomSheet` supplies `PaddingValues`. By default the header sits above the body and the padding is zero. With `progressiveBlur` the header overlaps the body. Apply the supplied padding once to the content root or list. The default host handles the IME. Account separately for `WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom)`.
- **Sheet scrolling:** Add [vertical overscroll](layout.md#overscroll) to the body. With progressive blur, `GlassBottomSheet` uses nested scrolling to track overlap with the title. For a pager, `scrollOffset` can return the current page's pixel offset. Preserve nested scrolling and the dismissal gesture when swipe-to-dismiss is enabled.
- **Back:** Dismiss the IME or topmost overlay before leaving a detail page.

<a id="search"></a>
## Search and history

For filtering alone, use `query` from the `GlassSearchOverlay` content callback. To inspect input or restore a historical query, both overloads accept `queryState = rememberTextFieldState()`. **Owning the state does not restore the query.** The component clears this `TextFieldState` on initial composition (including recreation) and whenever `expanded` changes. Prefilling before expansion or relying on the field's own saved state can lose the query.

[GlassSearch.kt](../assets/examples/GlassSearch.kt) is a single-pane page with its own `Scaffold`. Call `GlassSearch(entries, blurActive, onResult)` with a list of `SearchItem(id, title, summary)`. Match against titles and summaries. Use each stable, unique `id` as the list key and pass it to `onResult`. Distinguish duplicate titles with summaries. Supply a new list when the data changes.

The example trims whitespace for matching. On close, it saves the original input if it contains a non-whitespace character. Empty or whitespace-only input leaves the previous history intact. Ordinary dismissal restores focus to the trigger. Selecting a result passes its ID to the caller and lets the detail page take focus. Reopening starts with an empty field. If history exists, fill it only when the user chooses **Restore last search**. When the search page leaves composition, keep history per page in a [navigation host](navigation.md#tabs) that remains composed.

- **Interrupted editing:** To restore unsubmitted input, save a separate snapshot in page or route state before clearing. rc07 has no callback for completion of the clear. For uninterrupted input, selection, or keyboard state, keep a controlled search field and reuse the Glass material.
- **Focus and back:** Only the visible page handles search and back. On expansion, focus the field and isolate the underlying page from clicks, keyboard focus, and screen readers. Include the bottom bar or navigation rail. Check focus and the keyboard after returning from details.
- **Exit:** Unlike a menu, search still blocks touches to the page during exit. To keep old results visible through the animation, snapshot them before collapsing and cancel pending cleanup if search reopens quickly.

### Lay out results

- The component handles back and IME insets. `horizontalInsetsModifier` affects only the header. Apply the same horizontal safe insets and rail clearance separately to the results list.
- Pass the safe top inset to `topInsets` and [extra capsule clearance](layout.md#top-bar) to `searchTopPadding`. The content callback receives only the query string. Set the list's top `contentPadding` to the safe top inset plus capsule clearance, `GlassSearchOverlayDefaults.BarHeight`, and twice `GlassSearchOverlayDefaults.VerticalPadding`. Reserve bottom space for visible bars and safe insets.
- `scrollOffset` returns the list offset in pixels, or `0f` for an empty list. To follow [overscroll](layout.md#overscroll), update `bouncePx` from the list's `onOffsetChanged`. While `firstVisibleItemIndex == 0`, return `firstVisibleItemScrollOffset - bouncePx`. After the first item scrolls out, keep the scrolled state so the material stays stable as each row crosses the top edge.
- Scroll to the top on query changes. Distinguish initial, loading, no-match, error, and results states. Share the [blur setting](surfaces.md#fallback) between search and the top app bar transition.
