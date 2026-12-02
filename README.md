# iOS Launcher - Android Launcher with iOS Layout & Liquid Glass Style

A feature-rich Android launcher inspired by BlissLauncher with iOS-style layout and modern liquid glass (frosted glass) UI effects.

## Features

- **iOS-style Home Screen**: 4x6 app grid with dock (5 apps max)
- **Liquid Glass UI**: Custom frosted glass components with blur effects, borders, and animations
- **App Drawer**: Alphabetical app list with search and fast scrolling
- **Folder Support**: Drag & drop to create folders, tap to expand
- **Widget Support**: AppWidgetHost integration for home screen widgets
- **Settings**: Grid size, icon size, animation speed, hidden apps, backup/restore
- **Gestures**: Double-tap for app drawer, long-press for edit mode
- **Haptic Feedback**: Light/medium/heavy vibrations for interactions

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
│   ├── main/             # LauncherActivity (home screen)
│   ├── drawer/           # AppDrawerActivity
│   ├── settings/         # SettingsActivity
│   ├── view/             # Custom LiquidGlass views
│   └── widget/           # Widget host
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

### LauncherActivity
Main home screen with:
- RecyclerView for app grid (paged horizontally)
- LiquidGlassCard for each app icon
- Dock at bottom (5 slots)
- Search bar at top (opens app drawer)
- Folder overlay with expand animation
- Drag & drop for reorganization

### AppDrawerActivity
Full-screen app library with:
- Search bar with live filtering
- Alphabetical sections
- Fast scroller (alphabet index)
- Long-press context menu (add to home, uninstall, info)

## Building

### Requirements
- Android SDK (API 26+)
- Gradle 8.5+
- JDK 17+

### With Android Studio
1. Open project in Android Studio
2. Sync Gradle
3. Run on device/emulator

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
- `Theme.IOSLauncher` - Base theme with transparent status/nav bars
- `Theme.IOSLauncher.AppDrawer` - App drawer transitions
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

## Customization

### Grid Size
Change in Settings or modify `grid_size` in preferences.xml (3-6 columns)

### Glass Effect Intensity
Adjust `glassAlpha` and `borderAlpha` in LiquidGlassView.kt

### Animation Speeds
Modify `animation_speed` preference (slow/normal/fast/off)

## Similar to BlissLauncher

This launcher takes inspiration from BlissLauncher's:
- Minimal, clean design
- Efficient app loading
- Gesture-based interactions
- Open-source architecture

But adds:
- iOS-style layout (dock, grid, search bar)
- Liquid glass material design
- Folder system with expand animation
- Modern Kotlin + ViewBinding

## License

MIT License - Feel free to modify and distribute.