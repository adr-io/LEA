# Performance notes

This document records the profiling data collected on the Pixel 7a and the static
hot spots found in the code. The two dedicated test devices (Samsung Galaxy S10
and Galaxy A02) are currently not available, so their section is a reproducible
checklist rather than a finished measurement.

## Measured baseline (Pixel 7a, GrapheneOS, v1.1.0)

| Metric | Value |
|---|---|
| Janky frames | 4,219 of 5,349 (78.87 %) |
| Missed VSync | 3,779 |
| Frame time 50th / 90th / 99th percentile | 77 ms / 150 ms / 150 ms |
| Views in the hierarchy | 213 |
| PSS | 206 MB |
| Native heap | 72 MB |
| GPU memory | 30 MB |
| ANRs / crashes | none |

The launcher is not crash-prone; the problem is frame pacing. A 50th percentile
of 77 ms is roughly 4.6× the 16.7 ms budget of a 60 Hz display.

## Static hot spots (v1.2.0)

1. **`LiquidGlassView` with `enableDynamicBackground`** on the dock, the search
   bar and the suggestion card. Each instance re-renders the backdrop (downscale,
   blur, refraction) every frame while visible. The dock is visible on every page,
   so its cost is paid permanently. Mitigations: render the effect once into a
   bitmap, only re-render when the wallpaper or page changes, and lower the
   refraction resolution while scrolling.
2. **`ViewPager2.offscreenPageLimit = 2`**
   (`LauncherActivity.kt`). This keeps the widget page and both neighbours alive,
   including all their glass views. The launcher only has two page types, so a
   limit of 1 (or the default) is enough to keep swiping smooth and avoids
   inflating an unused third page.
3. **Per-icon `SquircleIconDrawable` drawing.** Every icon re-creates its path and
   paints a rim/gloss on each draw. Icons should be rendered once into a cached
   bitmap at the actual cell size (and re-rendered on icon-style/size changes).
4. **Full `notifyDataSetChanged()` on the pager** after edits (drag & drop,
   uninstall, folder changes). This rebinds and re-inflates whole pages. Prefer
   targeted `notifyItemChanged`/`notifyItemMoved` calls where possible.
5. **Suggestions row refresh** (`notifyDataSetChanged` in `onPageSelected`) can
   run repeatedly on fast swipes; debounce it or diff the list.
6. **Badge updates** rebuild app icons when notification counters change. Batch
   updates and skip apps whose counter did not change.
7. **Widget page** now stacks several `RemoteViews`. Binding many widgets at once
   is inherently expensive; only create host views for widgets near the viewport
   if users stack large numbers (future work).

## Already improved in v1.2.0

- Widgets are no longer drawn on top of each other in one `FrameLayout`; the page
  is a single `NestedScrollView`, so no hidden widget keeps rendering.
- Widget heights are stored instead of re-measuring on every bind.
- The wallpaper blur uses `RenderEffect` (GPU) and is skipped when set to "Off".
- Dimming is a single static overlay view, not a per-frame shader.

## S10 / A02 checklist (pending)

Run on each device with the release build:

1. Install and set LΞA as the home app; let it settle for 2 minutes.
2. Capture a Macrobenchmark or `adb shell dumpsys gfxinfo de.jonasadrio.lea reset`
   followed by 60 s of normal use (page swipes, app launch, folder open/close,
   widget scroll), then `dumpsys gfxinfo de.jonasadrio.lea`.
3. Record janky frames, 50th/90th/99th percentile, missed VSync.
4. Repeat with **Dim wallpaper** and **Blur wallpaper** set to Off to isolate the
   glass cost.
5. Repeat with one widget, three widgets and a scrolled widget page.
6. Check memory with `adb shell dumpsys meminfo de.jonasadrio.lea` after the run.
7. Compare against the Pixel 7a baseline above and file the numbers here.

Targets: < 30 % janky frames on the S10, < 45 % on the A02, 90th percentile
below 32 ms on the S10.
