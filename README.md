<p align="center">
  <img src="assets/icon.svg" width="84" height="84" alt="Offtime icon" />
</p>

<h1 align="center">Offtime</h1>

<p align="center">
  Minimal dark Android widget that shows your longest overnight inactivity and last lock interval.<br />
  No watch, no sensors, no cloud, no background battery drain.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-161619?style=flat-square&labelColor=26262A&color=F2F2F4" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.1-161619?style=flat-square&labelColor=26262A&color=F2F2F4" alt="Kotlin 2.1" />
  <img src="https://img.shields.io/badge/License-MIT-161619?style=flat-square&labelColor=26262A&color=F2F2F4" alt="MIT License" />
</p>

<p align="center">
  <img src="assets/screenshot-widget.png" height="380" alt="Offtime home screen widgets (Compact, Split, and Bar)" />
  &nbsp;&nbsp;&nbsp;
  <img src="assets/screenshot-app.png" height="380" alt="Offtime 24-hour lock interval history screen" />
</p>

---

Most sleep trackers expect you to wear a watch or run microphone/accelerometer services all night. If all you want is a rough, zero-effort look at how long you slept or left your phone alone (e.g., while swimming), Android already records exact lock and unlock timestamps in `UsageStatsManager`.

**Offtime** reads that built-in history directly on demand and puts two numbers on your home screen:

- **Night**: your longest overnight lock interval
- **Last**: the most recent lock interval above your chosen minimum threshold

## Features

- **Zero background drain**: no foreground service, no persistent notification, no night-time polling. Data is read only when updating widgets or opening the app.
- **Trap-free night detection**: uses a midpoint rule: the longest interval whose midpoint falls inside your configurable night window (default `22:00–09:00`). A morning gap like `09:00–12:00` (midpoint `10:30`) is not misclassified as sleep, while late sleep like `02:00–11:00` (midpoint `06:30`) is.
- **Ignores lock-screen wakeups**: pairs `KEYGUARD_SHOWN` → `KEYGUARD_HIDDEN`, so brief screen glances from notifications or checking the clock do not split an interval.
- **Three minimalist dark widgets**: matte `#121214` background, subtle `1dp` border, tabular numerals:
  - **Split** (`3×1` default, resizable): two clean columns with a hairline divider and discreet tap-to-refresh icon
  - **Bar** (`4×1` default, resizable): two horizontal rows with time ranges and discreet tap-to-refresh icon
  - **Compact** (`2×1` default, resizable): durations only for tight spaces
- **Native refresh feedback**: tapping refresh on the widget shows a brief spinning indicator (`500 ms`); tapping refresh in the app spins the icon, pulses the summary card, and updates the second-precision timestamp.
- **24-hour history screen**: tapping any widget opens a compact dark list of lock intervals from the last 24 hours with `Night` / `Last` badges and a settings dialog.
- **Configurable & bilingual**: adjust the minimum *Last* gap (`0m`, `5m`, `10m`, `15m`, `30m`), night window hours, and switch between **English** and **Polish** (all strings isolated in `values/` and `values-pl/`).

## How It Works

1. Queries `UsageStatsManager.queryEvents()` over the last 48 hours (requires the standard Android **Usage access** permission).
2. Pairs `KEYGUARD_SHOWN` with the next `KEYGUARD_HIDDEN`. Repeated lock events without an unlock keep the original lock timestamp.
3. Falls back to `SCREEN_NON_INTERACTIVE` → `SCREEN_INTERACTIVE` only if no keyguard events exist (e.g., devices without a lock screen).
4. Selects **Night** as the longest interval whose midpoint `(start + end) / 2` falls within the configured night window (evening checks before bedtime fall back to the previous night unless tonight's gap is already ≥ 30 minutes).
5. Selects **Last** as the most recent completed interval meeting the minimum threshold.

## Build & Install

Requires JDK 17+ and Android SDK (`compileSdk 36`, `minSdk 26`, `targetSdk 35`).

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Install via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Grant Usage Access

Either open **Offtime** and tap **Grant access** (opens system *Usage access* settings), or grant it directly over ADB:

```bash
adb shell appops set com.offtime.app GET_USAGE_STATS allow
```

## Project Structure

```text
app/src/main/
├── java/com/offtime/app/
│   ├── MainActivity.kt               # Dark 24h history screen & settings dialog
│   ├── IntervalAdapter.kt            # RecyclerView adapter for lock intervals
│   ├── OfftimeApp.kt                 # Dynamic unlock receiver & locale setup
│   ├── Formatters.kt                 # Localized duration & 24h time formatters
│   ├── LocaleHelper.kt               # Runtime EN / PL switching (app + widgets)
│   ├── model/InactivityModels.kt     # LockInterval & OfftimeSummary models
│   ├── data/
│   │   ├── IntervalAnalyzer.kt       # Pure Kotlin pairing & midpoint night logic
│   │   ├── UsageStatsRepository.kt   # UsageStatsManager & AppOps integration
│   │   └── OfftimePrefs.kt           # SharedPreferences wrapper
│   └── widget/
│       ├── BaseOfftimeWidgetProvider.kt
│       ├── OfftimeSplitWidgetProvider.kt
│       ├── OfftimeBarWidgetProvider.kt
│       ├── OfftimeCompactWidgetProvider.kt
│       └── WidgetUpdater.kt
└── res/
    ├── layout/                       # App & widget XML layouts
    ├── drawable/                     # Minimal dark shapes, ripples, vector icons
    ├── values/strings.xml            # English strings (default)
    ├── values-pl/strings.xml         # Polish strings
    └── xml/                          # Widget provider metadata
```

## License

Licensed under the [MIT License](LICENSE).
