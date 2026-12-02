# iOS Launcher - Android Launcher with iOS Layout & Liquid Glass Style

A feature-rich Android launcher inspired by **BlissLauncher** (e/OS) with iOS-style layout and modern liquid glass (frosted glass) UI effects.

## Features

- **Bliss Launcher Style**: Single home screen with widget page (left) + paginated app pages
- **No App Drawer**: All apps directly on home screen pages (4x6 grid per page)
- **Widget Page**: Search bar with web integration + suggestions + widget container
- **Liquid Glass UI**: Custom frosted glass components with blur effects, borders, and animations
- **Edit Mode**: Wiggle animation (iOS-style) + uninstall badges for user apps
- **Notification Badges**: Green badges with count (99+ cap)
- **Folder Support**: Drag & drop to create folders, tap to expand
- **Widget Support**: AppWidgetHost integration for home screen widgets
- **Settings**: Grid size, icon size, animation speed, hidden apps, backup/restore, layout lock
- **Gestures**: Swipe left/right for pages, long-press for edit mode, search bar click for web search
- **Haptic Feedback**: Light/medium/heavy vibrations for interactions

## Screenshots

| App Page (Page 1) | Widget Page (Page 0) | Edit Mode |
|:---:|:---:|:---:|
| ![App Page](screenshots/app_page.png) | ![Widget Page](screenshots/widget_page.png) | ![Edit Mode](screenshots/edit_mode.png) |
| **4×6 app grid** with dock (5 slots), page indicators at bottom, notification badges on apps | **Search bar** (web search), **suggestions** (frequent apps), **widget container** for AppWidgetHost | **Wiggle animation** on all icons, **red uninstall badges** on non-system apps |

### App Page (Page 1)
- 4×6 grid of app icons with liquid glass cards
- Bottom dock with 5 fixed apps
- Page indicator dots (widget page = leftmost)
- Green notification badges with count (99+)
- Swipe left → widget page, swipe right → next app page

### Widget Page (Page 0)
- **Search bar**: "Apps und Web durchsuchen" → opens Murena Qwant web search
- **Suggestions**: Horizontal scrolling "Häufig genutzt" (most used apps)
- **Widget container**: FrameLayout for AppWidgetHost (clock, weather, etc.)

### Edit Mode
- Long-press any app → enter edit mode
- All icons wiggle (rotation animation ±1°)
- Red uninstall badges (✕) on user apps (not system apps)
- Tap uninstall badge → uninstall app
- Drag apps to reorder, move to dock, or create folders
- Tap empty area or back → exit edit mode

## Architecture

```
com.ioslauncher.launcher/
├── data/                 # Data models & repositories
│   ├── AppInfo.kt        # App/Folder/HomeScreen data classes
│   ├── AppRepository.kt  # App loading & search
│   └── LayoutRepository  # Layout persistence
├── receiver/             # System broadcast receivers
│   └── SystemEventReceiver.kt
├── ui/
│   ├── main/             # LauncherActivity (home screen with ViewPager2)
│   ├── drawer/           # AppDrawerActivity (legacy, kept for reference)
│   ├── settings/         # SettingsActivity
│   ├── view/             # Custom LiquidGlass views + WidgetContainer
│   └── widget/           # Widget host & picker
├── util/                 # Extensions, interpolators, haptics
└── widget/               # Widget container & picker
```

## Key Components

### LiquidGlassView / LiquidGlassCard
Custom views implementing the liquid glass effect:
- Semi-transparent frosted glass background
- Subtle gradient overlay
- White border highlights (top/edges)
- Press/touch animations
- Configurable corner radius, alpha, tint

### LauncherActivity (Bliss Style)
Main home screen with **ViewPager2**:
- **Page 0**: Widget page (search + suggestions + widget container)
- **Pages 1..N**: App pages (4×6 grid, 24 apps per page)
- **Dock**: Fixed at bottom, 5 slots, persists across pages
- **Page indicator**: Dots at bottom center
- **Edit mode**: Wiggle animation + uninstall badges
- **Drag & drop**: Reorder, dock, folders
- **Search bar**: Web search intent (Murena Qwant)

### WidgetContainer
Hosts AppWidgetHost views in the widget page.

## Building

### Requirements
- Android SDK (API 26+)
- Gradle 8.5+
- JDK 17+

### Command Line
```bash
cd /home/jonas/IOSLauncher
./gradlew assembleDebug
```

### Install on Device
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Configuration

### Themes
- `Theme.IOSLauncher` - Base theme with solid status/nav bars
- `Theme.IOSLauncher.Settings` - Settings transitions

### Dimensions (res/values/dimens.xml)
- Grid spacing, icon sizes, corner radii
- Animation durations
- Dock dimensions

### Colors (res/values/colors.xml)
- Glass alpha levels (10%-90%)
- Border alphas
- Accent colors (iOS blue, green, red, orange)

## Permissions Required
- `QUERY_ALL_PACKAGES` - App list access
- `BIND_APPWIDGET` - Widget support
- `SET_WALLPAPER` - Wallpaper picker
- `SYSTEM_ALERT_WINDOW` - Overlay permissions
- `RECEIVE_BOOT_COMPLETED` - Auto-start
- `BIND_NOTIFICATION_LISTENER_SERVICE` - Notification badges (needs user grant)

## Customization

### Grid Size
Change in Settings or modify `grid_size` in preferences.xml (3-6 columns)

### Glass Effect Intensity
Adjust `glassAlpha` and `borderAlpha` in LiquidGlassView.kt

### Animation Speeds
Modify `animation_speed` preference (slow/normal/fast/off)

## Bliss Launcher Reference
Based on [BlissLauncher](https://doc.e.foundation/de/os/apps/bliss-launcher/) design principles:
- Single home screen paradigm (no app drawer)
- Widget page on the left
- Paginated app grids
- Clean, minimal UI
- Gesture-driven navigation

## License
MIT License - Feel free to modify and distribute.