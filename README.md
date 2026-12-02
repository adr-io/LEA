[![Deutsch](https://img.shields.io/badge/Sprache-Deutsch-blue)](README.de.md)

# LΞA — Liquid. Elevated. Aesthetic.

**LΞA** (formerly "iOS Launcher") is a slim Android launcher: every app lives directly on the home
screen pages — no app drawer — with widgets on their own page on the left, combined with modern
**Liquid Glass** effects for search and suggestions.

> Inspired by the [Bliss Launcher](https://doc.e.foundation/os/apps/bliss-launcher/) and the design
> language of classic Apple devices ([iOS 26 / Liquid Glass](https://github.com/QWEA0/Liquid-Glass-Android)).

**Author:** Jonas Adrio · **License:** MIT (see [LICENSE](LICENSE)) · Open Source

## Screenshots

| Home page | Widget page |
|:---:|:---:|
| ![Home page](screenshots/lea_home.png) | ![Widget page](screenshots/lea_widgets.png) |
| **4×6 grid** without cards, floating glass dock with four favorites, page indicator, folder preview | **Search + suggestions** as real Liquid Glass, widget area |

| Edit mode | Folder |
|:---:|:---:|
| ![Edit mode](screenshots/lea_edit_mode.png) | ![Folder](screenshots/lea_folder.png) |
| **Wiggle animation**, minus badges for uninstalling, "Done" + settings | **Folder overlay** with scrim, solid card and app grid |

> Screenshots were taken on a Pixel 7a (GrapheneOS) using the launcher's built-in iOS icon set.

## Features

- **Bliss-style layout**: widget page at the far left (position 0), followed by the app pages; the
  launcher starts on the first app page.
- **No app drawer**: every installed app sits directly on a home page (4×6).
- **iOS-style dock**: four favorites on a floating Liquid Glass pill, visible on all pages.
- **Widget page**: search bar, suggestions (recently used apps) and an `AppWidgetHost` container.
- **Liquid Glass**: search and the suggestion card use the
  [LiquidGlass library](https://github.com/QWEA0/Liquid-Glass-Android) with backdrop blur, edge
  lighting and a dynamic background.
- **Folders**: drop one app onto another to create a folder; 2×2 tile preview, contents shown in an
  overlay, persistence across reboots.
- **Drag & drop**: rearrange apps, drop them into the dock, create folders, pull apps back out.
- **Edit mode**: gentle wiggle, minus badges for uninstallable apps, "Done" button.
- **Notification badges**: counters via a notification listener (must be granted by the user).
- **Unified iOS icons**: every app icon is masked into a superellipse ("squircle") and gets a
  subtle glass edge — inspired by Apple's
  [Icon Composer](https://developer.apple.com/icon-composer/).
- **Built-in icon set**: 171 apps in two styles (iOS 18 "classic" and iOS 26 "Liquid Glass") ship
  with the launcher — no separate icon pack app required. Source:
  [SysAdminDoc/iOSIconPack](https://github.com/SysAdminDoc/iOSIconPack) (MIT license).
- **Icon packs**: additionally, installed ADW/Nova icon packs can be selected in the settings.
- **Icon style**: three surface materials — "Classic (colorful)" with just a thin edge, "Liquid
  Glass (iOS 26)" with Icon Composer 27 edge lighting (white highlights at the top/bottom, dark
  side edges, ported from [liquid-composer](https://github.com/frontedu/liquid-composer), MIT) and
  "Gloss (skeuomorphic)" with a soft iOS 6 sheen.
- **German interface**: strings, settings and arrays are German by default.
- **Settings**: iOS-style grouped lists (rounded cards, sectioned) with grid size (3–6 columns),
  icon pack, icon style, icon size, animations, layout lock, notification badges, hidden apps,
  backup/restore, wallpaper and "Set as default launcher" with live status.
- **Edge-to-edge system bars**: status and navigation bars are transparent and show the wallpaper.
- **Haptic feedback** and iOS-like transitions.

## Architecture

```
com.ioslauncher.launcher/   (namespace; shipped as de.jonasadrio.lea)
├── data/                 # AppInfo, FolderInfo, AppRepository, LayoutRepository
├── receiver/             # SystemEventReceiver (boot, package changes)
├── service/              # Notification listener + badge store
├── ui/
│   ├── main/             # LauncherActivity: paging, icons, dock, folders, drag & drop
│   ├── settings/         # Settings, hidden apps, backup/restore
│   ├── view/             # Own LiquidGlass views (fallback/components)
│   └── widget/           # Widget host and widget picker
├── util/                 # Extensions, haptics, interpolators
└── widget/               # AppWidgetHost integration
```

### Key components

- **`LauncherActivity`** — the main surface: `ViewPager2` with the widget page + app pages,
  `GridLayoutManager`, dock, folder overlay, edit mode, persistence.
- **`LiquidGlassView` (external)** — search bar and suggestion card; renders the backdrop live with
  blur and refraction.
- **`LiquidGlassCard` / `LiquidGlassView` (own)** — lightweight glass components for other views.
- **`SquircleIconDrawable`** — masks every app icon as an iOS squircle and draws the edge
  material/gloss.
- **`IconPackRepository`** — reads ADW/Nova icon packs (`appfilter.xml`) and prefers Liquid Glass
  variants; also resolves the built-in set.
- **`WidgetHost`** — binds system widgets into the widget container.
- **`LayoutRepository`** — stores app order, dock and folders in `SharedPreferences`.

## Building

Requirements:

- Android SDK (compileSdk 34, minSdk 26)
- JDK 17
- Gradle 8.5 via the bundled wrapper (do not use the system Gradle)

```bash
cd LEA
JAVA_HOME=/usr/lib/jvm/java-17-openjdk ./gradlew assembleDebug
```

The APK ends up in `app/build/outputs/apk/debug/app-debug.apk`.

Signed release builds are produced with `./gradlew assembleRelease`; signing credentials live
locally in `keystore.properties` (not part of the repository). Create `keystore.properties` and
`keystore/ioslauncher-release.jks` to sign (format below). The signed APK ends up in
`app/build/outputs/apk/release/app-release.apk`.

### Installing (official build)

The first official release is available at
[Releases → v1.1.0](https://github.com/vgw96s56qq-bit/LEA/releases/tag/v1.1.0):

```bash
adb install -r LEA-1.1.0-release.apk
```

Note: earlier versions (v1.0-beta/v1.0.0) used a different package ID and must be uninstalled
before updating.

To test explicitly, start the launcher with:

```bash
adb shell am start -n de.jonasadrio.lea/com.ioslauncher.launcher.ui.main.LauncherActivity
```

## Usage

| Action | Result |
|---|---|
| Swipe left/right | Switch between the widget page and app pages |
| Tap an app | Launch the app |
| Long-press an app | Edit mode (wiggle, minus badges) |
| Drag an app onto another | Create a folder |
| Drag an app into the dock | Set it as a dock favorite |
| Tap empty space / Home | Leave edit mode |
| Tap the search bar | Open app and web search |
| Tap a folder | Open the folder overlay |

## Permissions

- `QUERY_ALL_PACKAGES` — show all installed apps
- `BIND_APPWIDGET` — embed widgets
- `SET_WALLPAPER` / `SET_WALLPAPER_HINTS` — change the wallpaper
- `RECEIVE_BOOT_COMPLETED` — handle reboots
- `BIND_NOTIFICATION_LISTENER_SERVICE` — notification badges (must be granted in system settings)

## Notes

- On hardened ROMs (e.g. GrapheneOS) reading the system wallpaper may be blocked without storage
  permission. The launcher then falls back to its bundled, colorful default wallpaper.
- The search opens web search; app search filters the installed apps in parallel.
- The built-in icon set covers 171 popular apps; everything else keeps its system icon (masked as
  a squircle). Any ADW/Nova-compatible icon pack can be installed and selected under **Icon pack**
  in the launcher settings.
- Apple's **Icon Composer** is a macOS application; the launcher recreates its design principles
  (squircle, specular highlights, Liquid Glass variants) but cannot bundle the app itself.

## Credits

- Inspired by the [Bliss Launcher](https://doc.e.foundation/os/apps/bliss-launcher/) by /e/OS.
- Liquid Glass rendering: [QWEA0/Liquid-Glass-Android](https://github.com/QWEA0/Liquid-Glass-Android) (MIT).
- Compose implementation used as reference: [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass).
- Built-in icon artwork: [SysAdminDoc/iOSIconPack](https://github.com/SysAdminDoc/iOSIconPack) (MIT).
- Icon Composer 27 material constants: [frontedu/liquid-composer](https://github.com/frontedu/liquid-composer) (MIT).

## License

MIT License — free to use, modify and share.
