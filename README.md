[![Deutsch](https://img.shields.io/badge/Sprache-Deutsch-blue)](README.de.md)

# LΞA — Liquid. Elevated. Aesthetic. Android Launcher

**LΞA** is a slim Android launcher: every app lives directly on the home
screen pages — no app drawer — with widgets on their own page on the left.
The home screen is **Liquid Glass**: frosted translucent surfaces, a thin bright
rim, soft shadows and large rounded corners over the wallpaper. Atelier keeps a
warm rim and Material U a cool one, but both sit in that same glass. The dock
floats. The first home page shows a clock, a weather placeholder and today's date.

> Inspired by the [Bliss Launcher](https://doc.e.foundation/os/apps/bliss-launcher/) and the design
> language of classic Apple devices ([iOS 26 / Liquid Glass](https://github.com/QWEA0/Liquid-Glass-Android)).

**Author:** Jonas Adrio · **License:** MIT (see [LICENSE](LICENSE)) · Open Source

## The Story Behind LΞA

LΞA is a personal Android launcher project shaped by curiosity, hands-on tinkering, and the desire to build something that feels right to me.

My main phone is an iPhone, but I also use a second device running GrapheneOS and experiment with Android devices running other custom ROMs. Over the years, I've tried many Android launchers, but none quite gave me the experience I was looking for. I appreciate Apple's straightforward approach: simple to understand, easy to use, without unnecessary clutter — things should just work. With LΞA, I want to bring that same kind of clarity and simplicity to Android, while keeping it flexible enough for the way I use my devices.

My approach to technology has always been practical: repairing phones, tablets, and computers, building and troubleshooting PCs, exploring Linux and different operating systems, and learning by trying things out. I don't claim to have everything figured out. I enjoy understanding how things work, experimenting, making mistakes, fixing them, and gradually turning ideas into something real.

LΞA is part of that process. It's an ongoing personal project, not a finished product or an attempt to create the perfect launcher for everyone. I'll keep testing other launchers, collecting inspiration, and experimenting with new ideas while developing the features and details I want to explore.

### Why the name LΞA?

The name has a personal origin. When I started the project, I didn't have a name in mind and couldn't think of one that felt right. Since my first daughter is named Lea, I eventually decided — quite spontaneously — to name the launcher after her. The meaning of the three letters came afterwards:

**LΞA — Liquid. Elevated. Aesthetic.**

The stylized **Ξ** is intentional: it's part of the project's visual identity, not a spelling mistake.

**Built out of curiosity. Inspired by everyday ideas. Always evolving.**

## Screenshots

| Home page | Widget page |
|:---:|:---:|
| ![Home page](screenshots/lea_home.png) | ![Widget page](screenshots/lea_widgets.png) |
| **4×6 grid** without cards, full-width smoked-glass dock with four favorites, page indicator, folder preview | **Search + suggestions** as real Liquid Glass, widget area |

| Edit mode | Folder |
|:---:|:---:|
| ![Edit mode](screenshots/lea_edit_mode.png) | ![Folder](screenshots/lea_folder.png) |
| **Wiggle animation**, minus badges for uninstalling, "Done" + settings | **Folder overlay** with scrim, solid card and app grid |

| Settings | Custom icons |
|:---:|:---:|
| ![Settings](screenshots/lea_settings.png) | ![Custom icons](screenshots/lea_custom_icons.png) |
| **iOS grouped cards** on the blurred wallpaper: large section headers, dark liquid-glass rows and colored icon chips | **Per-app images** with custom badge, ZIP import/export and reset |

> Screenshots were taken on a Pixel 7a (GrapheneOS) for 1.4.5, before the Atelier
> redesign (floating dock, copper page marks, cream labels). This environment
> has no emulator display, so 1.4.6 was not re-captured.

## Features

- **Bliss-style layout**: widget page at the far left (position 0), followed by the app pages; the
  launcher starts on the first app page.
- **No app drawer**: every installed app sits directly on a home page (4×6).
- **Floating glass dock**: four favorites in a frosted, rounded capsule with a bright rim and a soft shadow, lifted above the navigation bar.
- **Widget page**: search bar, suggestions (recently used apps) and a scrollable area that stacks
  **any number of widgets**; each one can be resized, moved up/down, configured and removed through
  its `⋯` handle. Height and order persist across reboots. Widgets can also live on the
  app pages: move them there from the widget menu (or add them while on an app page) and
  they sit full-width at the top of the first app page.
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
- **Icon packs**: three essentials — **PlagueSur** (integrated set with 1600+ package assignments, GPL-3.0 — see Credits),
  **Android Material U** (the apps' adaptive system icons) and **Android Legacy** (Samsung Android 4.x tiles from 2013 (Galaxy S3/S4/S5) plus shape-true cutouts
  for unmapped apps: no squircle, no frame, no gloss — dark glyphs tinted light
  so they stay readable). The finish follows the theme:
  Liquid Glass adds its glass squircle rim, Material U renders tonal/monochrome-adapted icons
  whose tint can be set under **Settings → Appearance → Material U icon color**: automatic
  dynamic colour derived from the system wallpaper, or a fixed preset.
- **Localization**: English is the default resource language, German ships as a full translation.
  By default the launcher follows the Android system language; a picker under
  **Settings → Language** allows forcing German or English.
- **Custom icon sets**: assign any image to an individual app, reset single icons, or export/import
  a complete set as a ZIP (`<package>.png` per app). Own icons take precedence over icon packs
  and system icons and are stored privately in the app.
- **Settings**: grouped lists on the blurred wallpaper — small copper section labels,
  rounded ink cards, hairline separators and colored icon chips — with language,
  default-launcher status, wallpaper (picker, dim, blur, reset to the system wallpaper), icon
  style, icon pack, grid size (3–8 columns), icon size, animations, layout lock, notification
  badges, hidden apps, backup/restore and an about section with the current version. On
  tablets in landscape the settings use an iPad-style two-pane layout (sidebar + detail);
  portrait and phones show the single list with category screens.
- **Themes**: the default **Atelier** look (saved under the existing `ios` preference so current layouts keep their theme choice), plus an optional **Material U** theme (Google's
  Material You, dark tonal palette: primary #A8C7FA on deep blue-grey surfaces, large rounded
  corners, pill buttons) — switchable under **Settings → Appearance → Theme**. The Material U
  theme pairs with its own flat icon style (tonal container tiles, no glass gloss), also
  Icon artwork comes from one of the three packs above; the theme drives the finish.
  App icons are rendered layer-correctly from their adaptive-icon layers in every theme and
  style: artwork whose background does not bleed to the canvas edge gets the mask filled with
  its own edge colour. In the Material U style every icon is adapted to the theme: the
  monochrome layer (Android 13+) tinted with the theme primary where the app provides one,
  otherwise the adaptive foreground as a tinted silhouette, and legacy/pack/custom artwork
  desaturated and washed into the tonal palette on the container tile. LEA's own launcher
  icon ships as a true adaptive icon with a monochrome layer.
- **Tablet layout** (smallest width ≥ 600dp): the classic iPad home-screen grid — fixed 6×5
  (30 icons per page) in both orientations, so icons keep their positions when rotating — with
  larger iPad-sized icons (76dp). Sheets, settings, folders and the widget page are centred
  within a maximum width, the dock icons cluster in the middle, and tablets may rotate freely
  (phones stay portrait-locked).
- **Edge-to-edge system bars**: status and navigation bars are transparent and show the wallpaper.
- **Haptic feedback** and iOS-like transitions.

## Architecture

```
com.ioslauncher.launcher/   (namespace; shipped as de.jonasadrio.lea)
├── data/                 # AppInfo, FolderInfo, AppRepository, LayoutRepository
├── service/              # Notification listener + badge store
├── ui/
│   ├── main/             # LauncherActivity: paging, icons, dock, folders, drag & drop
│   ├── settings/         # Settings, custom icons, hidden apps, backup/restore
│   └── view/             # Squircle icons and the pre-13 glass rim
├── util/                 # Extensions, haptics, interpolators
└── widget/               # AppWidgetHost integration + widget layout persistence
```

### Key components

- **`LauncherActivity`** — the main surface: `ViewPager2` with the widget page + app pages,
  `GridLayoutManager`, dock, folder overlay, edit mode, persistence.
- **`LiquidGlassView` (external)** — search bar, suggestion card and dock; the backdrop is
  rendered once and invalidated when the wallpaper changes.
- **`SquircleIconDrawable`** — masks every app icon as an iOS squircle and draws the edge
  material/gloss.
- **`IconPackRepository`** — reads ADW/Nova icon packs (`appfilter.xml`) and prefers Liquid Glass
  variants; also resolves the built-in set.
- **`WidgetHost`** — binds system widgets into the widget container.
- **`WidgetLayoutRepository`** — stores widget order and per-widget height (in dp), migrates the
  old single-container ID list.
- **`CustomIconRepository`** — decodes, squares and stores per-app images in `files/custom_icons/`
  and handles ZIP import/export.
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

The current release is
[Releases → v1.4.6](https://github.com/adr-io/LEA/releases/tag/v1.4.6):

```bash
adb install -r LEA-1.4.6-release.apk
```

1.4.6 is signed with a new key, not the keystore used for 1.4.5 and earlier.
Android will refuse it as an update over those installs. Uninstall the previous
LEA first, then install 1.4.6. Versions v1.0-beta and v1.0.0 also used a
different package ID and must be uninstalled before any later build.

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
| Tap `⋯` on a widget | Resize, move, configure or remove that widget |
| Swipe up/down on the widget page | Scroll through all widgets |
| Settings → Custom icons | Assign per-app images or import/export a ZIP set |
| Settings → Language | Follow the system language, or force German/English |

## Permissions

- `QUERY_ALL_PACKAGES` — show all installed apps
- `VIBRATE` — haptic feedback on long-press, edit mode and drag
- `REQUEST_DELETE_PACKAGES` — ask the system to uninstall an app from edit mode
- `READ_EXTERNAL_STORAGE` — dim or blur the system wallpaper. The code requests this
  permission, not `READ_MEDIA_IMAGES`: `WallpaperManager` still checks
  `READ_EXTERNAL_STORAGE` for `getWallpaperFile()`, including on Android 13+.
  The launcher shows the system wallpaper through the transparent window even
  without it. Custom wallpapers never need it.
- `BIND_APPWIDGET` — embed widgets
- `SET_WALLPAPER` / `SET_WALLPAPER_HINTS` — declared for wallpaper changes; LEA does not
  call `WallpaperManager.set` itself
- Notification badges use a `NotificationListenerService`. Android grants that
  access in system settings; it is not a `uses-permission` on the app.

`MANAGE_EXTERNAL_STORAGE`, `SYSTEM_ALERT_WINDOW`, `WRITE_EXTERNAL_STORAGE` and
`RECEIVE_BOOT_COMPLETED` are not requested. Nothing in the app used them.

## Notes

- The system wallpaper is shown through the transparent launcher window, so it always works —
  no storage access needed. To blur or dim it, LΞA asks once for `READ_EXTERNAL_STORAGE`; a custom
  wallpaper can be blurred without it. LΞA never changes the system wallpaper itself.
- The search opens web search; app search filters the installed apps in parallel.
- The built-in icon set covers 171 popular apps; everything else keeps its system icon (masked as
  a squircle). Any ADW/Nova-compatible icon pack can be installed and selected under **Icon pack**
  in the launcher settings.
- Apple's **Icon Composer** is a macOS application; the launcher recreates its design principles
  (squircle, specular highlights, Liquid Glass variants) but cannot bundle the app itself.

## Performance

Profiling results, static hot spots and the pending S10/A02 test checklist live in
[PERFORMANCE.md](PERFORMANCE.md).

## Credits

- Inspired by the [Bliss Launcher](https://doc.e.foundation/os/apps/bliss-launcher/) by /e/OS.
- Liquid Glass rendering: [QWEA0/Liquid-Glass-Android](https://github.com/QWEA0/Liquid-Glass-Android) (MIT).
- Compose implementation used as reference: [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass).
- Built-in icon artwork: [SysAdminDoc/iOSIconPack](https://github.com/SysAdminDoc/iOSIconPack) (MIT).
- Icon Composer 27 material constants: [frontedu/liquid-composer](https://github.com/frontedu/liquid-composer) (MIT).
- Integrated PlagueSur icons: [PlagaMedicum/PlagueSur-icon-theme](https://github.com/PlagaMedicum/PlagueSur-icon-theme)
  (GPL-3.0, converted to PNG; license and authors ship in `app/src/main/assets/plaguesur/`).

- Settings row icons: [Google Material Symbols](https://github.com/google/material-design-icons) (Apache-2.0).

## License

MIT License — free to use, modify and share.
