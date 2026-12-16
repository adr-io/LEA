# Performance notes

The numbers below are historical. They are not a current profile of 1.4.6.
No new device trace was captured for this version.

## Measured baseline (Pixel 7a, GrapheneOS, v1.1.0)

Captured on v1.1.0. Later releases changed wallpaper blur, widget layout and
glass rendering, so these figures do not describe the current build.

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

The launcher was not crash-prone in that capture. The problem was frame pacing.
A 50th percentile of 77 ms is roughly 4.6× the 16.7 ms budget of a 60 Hz display.

Release notes for v1.4.1 recorded a separate, shorter gfxinfo sample at 0 %
janky frames on a Pixel 7a. That sample is not the table above and was not
repeated for 1.4.6.

## Static notes, updated for 1.4.6

Reviewed against the 1.2.0 list. Items that the code has since changed are
marked.

1. **`LiquidGlassView` with `enableDynamicBackground`** on the dock, the search
   bar and the suggestion card. The launcher now sets `enableDynamicBackground`
   to false and invalidates those surfaces when the wallpaper changes. The cost
   of a live per-frame refraction pass is no longer paid while the wallpaper
   is still.
2. **`ViewPager2.offscreenPageLimit = 2`** (`LauncherActivity.kt`). Unchanged.
   The widget page stays attached so swiping back to it does not rebuild its
   glass backdrop. That still keeps neighbouring pages alive.
3. **Per-icon `SquircleIconDrawable` drawing.** Unchanged. Every icon still
   builds its path and rim while drawing.
4. **Full `notifyDataSetChanged()` on the pager** after edits (drag and drop,
   uninstall, folder changes). Still used for those structural edits, which
   do change which icons exist. Notification-count updates no longer take this
   path: `observeNotifications` rewrites the badge text on views already on
   screen.
5. **Suggestions row refresh** (`notifyDataSetChanged` in `onPageSelected`).
   Unchanged; binding the widget page still refreshes the suggestion adapter.
6. **Badge updates** previously rebuilt every pager page when a counter
   changed. As of 1.4.6 they update the visible badge views only, including
   the dock, the open folder and the suggestion row.
7. **Widget page** still stacks `RemoteViews` and creates host views when the
   page binds. Binding many widgets at once remains expensive.
8. **Wallpaper decode.** Custom wallpapers, the system wallpaper file and the
   settings preview now decode with `inSampleSize` sized to the screen.
   Settings no longer allocates a full-resolution bitmap just to check that a
   picked image can be decoded.

## Already improved by v1.2.0

- Widgets are no longer drawn on top of each other in one `FrameLayout`; the page
  is a single `NestedScrollView`, so no hidden widget keeps rendering.
- Widget heights are stored instead of re-measuring on every bind.
- The wallpaper blur uses a CPU box blur (the `RenderEffect` path was avoided
  because it turned the wallpaper view black on some devices) and is skipped
  when set to "Off".
- Dimming is a single static overlay view, not a per-frame shader.

## S10 / A02 checklist (still pending)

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
7. Compare against the historical Pixel 7a baseline above and file the numbers here.

Targets from the original checklist, not remeasured: < 30 % janky frames on the
S10, < 45 % on the A02, 90th percentile below 32 ms on the S10.
