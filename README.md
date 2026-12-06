<div align="center">
  <img src="docs/assets/icon.svg" alt="onesec logo" width="84" height="84" />
  <h1><em>onesec</em></h1>
  <p><strong>A quiet, minimalist Android app that places a deliberate pause between impulse and mindless scrolling.</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Kotlin-2.1.20-C8B898?style=flat-square&labelColor=171717" alt="Kotlin 2.1.20" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Foundation%20Only-C8B898?style=flat-square&labelColor=171717" alt="Jetpack Compose Foundation Only" />
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-EDEAE4?style=flat-square&labelColor=171717" alt="Android 8.0+ (API 26–35)" />
    <img src="https://img.shields.io/badge/Storage-Room%20SQLite%20%2B%20DataStore-EDEAE4?style=flat-square&labelColor=171717" alt="Room SQLite + DataStore" />
    <img src="https://img.shields.io/badge/Privacy-100%25%20On--Device%20%C2%B7%20Zero%20Internet-C8B898?style=flat-square&labelColor=171717" alt="100% On-Device · Zero Internet" />
  </p>
</div>

---

## Screenshots

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/pause-ritual.png" alt="Pause Ritual" width="240" /><br />
      <strong>Pause Ritual</strong><br />
      <sub>Liquid-fill <em>onesec</em> wait screen with 24h &amp; 7d attempt awareness</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/guard.png" alt="Guard Dashboard" width="240" /><br />
      <strong>Guard</strong><br />
      <sub>Active guarded apps with global or per-app pause durations</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/cooldown.png" alt="30-Second Mindful Cooldown" width="240" /><br />
      <strong>Mindful Cooldown</strong><br />
      <sub>30-second countdown before removing guards or editing limits</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/limits.png" alt="App Limits" width="240" /><br />
      <strong>App Limits</strong><br />
      <sub>Hourly &amp; daily blocking groups (combined or per-app)</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/insights-phone.png" alt="Phone & Guard Insights" width="240" /><br />
      <strong>Insights</strong><br />
      <sub>Daily screen time, unlocks, walk-away rate &amp; 24h spline curves</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/settings.png" alt="Settings" width="240" /><br />
      <strong>Settings</strong><br />
      <sub>Default delay, periodic session re-check &amp; re-open grace</sub>
    </td>
  </tr>
</table>

---

## Options & Capabilities

Every boundary in **onesec** is configurable without cluttering the interface:

| Feature / Option | Controls & Range | Behavior |
| :--- | :--- | :--- |
| **App Guard** | Per-app toggle + searchable launcher picker | Intercepts selected apps immediately on launch with a full-screen pause ritual before offering **Leave** or **Continue**. |
| **Pause Duration** | Global default (`10s`–`60s`, 5s steps) + per-app override | Custom delays override the global default per app; toggling an app off preserves its custom duration if re-enabled. |
| **Pause Screen Style** | `Liquid fill` or `Ink draw` + attempt count & seconds toggles | Slow-start (`t^2.4`) liquid wave or left-to-right ink stroke over the `onesec` wordmark, with optional 24h/7d attempt readout and live full-screen preview. |
| **Periodic Session Re-check** | Toggle (`On` / `Off`) + `1m`, `5m`, `10m`, `15m` presets | When enabled, re-triggers the pause screen automatically while you stay continuously inside a guarded app once the window elapses. |
| **Re-open Grace Interval** | `Always` (`0s`) to `1m` (`60s`) in `5s` steps (default `15s`) | Skips re-pausing if you briefly leave an approved app and return within the grace window. Mindful exits (**Leave**) never grant grace. |
| **Reset on Screen Lock** | Toggle (`On` / `Off`, default `On`) | Clears active approved sessions when the screen turns off so unlocking back into a guarded app pauses again. |
| **App-Blocking Limit Groups** | Named groups · `Per hour` / `Per day` · `Combined` / `Per app` · 3D wheel picker | Hard-blocks apps the second their budget runs out (prioritized ahead of pause delays), even mid-scroll, with a strict **Return home** obsidian block screen. |
| **30s Anti-Bypass Cooldown** | Automatic `30s` countdown overlay | Required before removing a guarded app, lowering a custom pause delay, or editing, pausing, or deleting an active Limit Group. Adding protection stays instant. |
| **Live Status Notification** | Toggle (`On` / `Off`, default `On`) | Silent persistent notification using Android's native chronometer: counts up today's screen time live while using apps, switches to a real-time countdown + progress bar when a limited app is open, and freezes when idle on Home or locked. |
| **Insights (`Guard` \| `Phone`)** | `Day` · `Week` · `Month` · `Avg` + calendar stepper | Local analytics for attempts, walk-away rate, estimated focus saved, blocks, phone screen time (excluding launcher), lock-screen pickups, 24h cubic spline curves with all-time average overlays, and top apps. |

---

## How It Works

**onesec** is intentionally built with **zero internet permission** and **zero Accessibility Service requirement**—keeping sideloaded installs clean and free from Android's Restricted Settings Accessibility lock.

### 1. UsageStatsManager Launch Detection & Foreground Monitor
- `OneSecMonitorService` runs as a lightweight `specialUse` foreground service (reusing your live status notification) and queries `UsageStatsManager.queryEvents()` on `Dispatchers.IO` only while the screen is interactive (`~450ms` interval, `< 0.2%` CPU, completely paused on `ACTION_SCREEN_OFF`).
- `ForegroundAppEventResolver` parses `ACTIVITY_RESUMED` transitions monotonically while filtering out transient system windows (keyboards/IMEs, `SystemUI`, permission controllers), so typing or pulling down the notification shade never interrupts an active session.
- `BootCompletedReceiver` automatically restarts `OneSecMonitorService` after device reboots or in-place app updates.
- On every foreground app transition, the service evaluates rules in priority order:
  1. **Hard App Limits (`LimitEvaluationEngine`)** — Checks all enabled Limit Groups (clamping historical sessions + the live foreground session across clock-hour and midnight boundaries). If exceeded, launches `BlockedActivity` immediately and logs a `block_events` row.
  2. **Pause Guard (`InterceptionEngine`)** — Checks per-app `ApprovedSession(recheckExpiresAtMs, leftAtMs)` against the re-open grace interval and session re-check window. If a pause is required, launches `InterceptionActivity` (`singleInstance`, `excludeFromRecents`, Back-to-Home guarded).
  3. **Foreground Tracking & Live Timers (`ForegroundUsageTracker`)** — Starts tracking active foreground usage (excluding home launchers and OneSec itself), arms exact coroutine timers for mid-scroll limit enforcement and periodic session re-checks, and flushes completed sessions to Room on app switch, interception, or `ACTION_SCREEN_OFF`.

### 2. Zero-Battery Real-Time Notification & Unlock Tracking
- `StatusNotificationController` posts an `IMPORTANCE_LOW`, silent ongoing notification driven by Android's native `setUsesChronometer(true)` / `setChronometerCountDown(...)`, letting SystemUI tick every exact second without waking the app's CPU.
- Lock-screen pickups are captured via a dedicated `RECEIVER_EXPORTED` system broadcast receiver listening to `ACTION_USER_PRESENT` (required on Android 13+ because `USER_PRESENT` is dispatched by `com.android.systemui`), while internal notification-dismiss re-posting stays isolated on a `RECEIVER_NOT_EXPORTED` receiver.

### 3. Pure-Kotlin Domain & Testability
Core state machines and analytics engines (`InterceptionEngine`, `LimitEvaluationEngine`, `AnalyticsCalculator`, `PhoneUsageCalculator`, `LimitStatsCalculator`, `StatusNotificationFormatter`, `CooldownCountdown`, `PauseConfigResolver`) are pure Kotlin with zero Android framework dependencies, enabling fast JVM unit tests via `./gradlew testDebugUnitTest`.

---

## Tech Stack

| Layer | Technology | Notes |
| :--- | :--- | :--- |
| **Language** | Kotlin `2.1.20` | Coroutines & `Flow` reactive state |
| **UI** | Jetpack Compose BOM `2025.04.01` (`foundation` + `ui`) | Deliberately **zero Material 3 dependency**; all components, Canvas icons, spline charts & 3D wheel pickers are bespoke in `core/designsystem` |
| **Structured DB** | Room `2.7.0` (SQLite) + KSP `2.1.20-2.0.1` | Schema v3 (`interception_events`, `limit_groups`, `app_usage_sessions`, `block_events`, `phone_unlocks`) with explicit migrations (`MIGRATION_1_2`, `MIGRATION_2_3`) |
| **Preferences** | Jetpack DataStore Preferences `1.1.4` | Reactive settings, pause style, re-check & re-open grace configs, guarded app map |
| **System Integration** | `UsageStatsManager`, Foreground `Service`, `BroadcastReceiver`, `NotificationCompat` | Zero Accessibility Service, `BOOT_COMPLETED` auto-restart, native chronometer status bar updates, launcher-excluded tracking |
| **Testing** | JUnit 4 (`4.13.2`) + `kotlinx-coroutines-test` (`1.10.2`) | Fast pure-JVM tests for interception, limits, analytics, formatting, cooldown & DataStore |
| **Build** | Gradle `8.14` Wrapper · AGP `8.9.1` · JDK `21` | `minSdk = 26`, `targetSdk = 35`, `compileSdk = 36` |

---

## Permissions Explained

**onesec** does not declare `INTERNET`—no telemetry, no cloud sync, no ads.

| Permission | Requirement | Purpose |
| :--- | :--- | :--- |
| **Usage access** (`PACKAGE_USAGE_STATS`) | Required | Detects foreground app launches (`ACTIVITY_RESUMED`) to pause guarded apps and track limit budgets without needing Accessibility Service. |
| **Display over other apps** (`SYSTEM_ALERT_WINDOW`) | Required | Allows launching the full-screen `InterceptionActivity` and `BlockedActivity` over a target app on Android 10+. |
| **Notifications** (`POST_NOTIFICATIONS`, Android 13+) | Optional | Displays the persistent live status notification (today's screen time & remaining active limit time). |
| **Unrestricted Battery** | Optional | Prevents aggressive OEM battery savers from stopping the background monitor service. |

---

## Design Ethos

| Token | Hex | Role |
| :--- | :--- | :--- |
| **Canvas (Obsidian)** | `#101010` | Primary screen backdrop & adaptive icon background |
| **Surface (Charcoal)** | `#171717` | Cards, panels, bottom bar |
| **Elevated Surface** | `#1F1F1E` | Modals, cooldown sheets, raised controls |
| **Hairline Border** | `#2B2B28` | `1dp` architectural dividers (no heavy drop shadows) |
| **Primary Ink (Alabaster)** | `#EDEAE4` | Primary typography & high-contrast actions |
| **Secondary / Tertiary Ink** | `#8F8B83` / `#5C5953` | Captions, metadata, subtle labels |
| **Accent (Champagne)** | `#C8B898` | Active indicators, curves, focus borders & brand mark |
| **Destructive (Muted Rust)** | `#B86B5E` | Exceeded limits & removal confirmations |

Typography pairs **Inter** (Regular, Medium, SemiBold with tabular `tnum` numerals) for crisp functional UI with **Instrument Serif Italic** reserved strictly for the `onesec` brand wordmark, pause ritual centerpiece, and cooldown countdowns.

---

## Development

### Prerequisites
- **JDK 21** (`/usr/lib/jvm/java-21-openjdk`)
- **Android SDK** (`compileSdk 36`, `minSdk 26`)

### Build, Test & Install
```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME=/home/matt-anis/Android/Sdk

# Run pure-JVM unit tests
./gradlew testDebugUnitTest

# Assemble debug APK
./gradlew assembleDebug

# Install onto a connected device via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## CI & Automated Releases

Two GitHub Actions workflows automate verification, semantic versioning, and APK releases:

- **CI (`.github/workflows/ci.yml`)**: Runs on every PR targeting `main`—executes Python SemVer tests, JVM unit tests (`testDebugUnitTest`), debug & R8-minified release builds (`assembleDebug assembleRelease`), and prints a **Release Preview** in the PR check summary.
- **Release (`.github/workflows/release.yml`)**: Runs automatically whenever a PR is merged into `main` (or manually via *Actions → Release → Run workflow*). Detects the SemVer bump from the PR's labels and title, builds a signed R8-minified APK (`onesec-vX.Y.Z.apk`) + `.sha256`, pushes git tag `vX.Y.Z`, and publishes a GitHub Release.

| PR Signal (Labels take priority over title) | SemVer Bump | Example |
| :--- | :--- | :--- |
| Label `major` / `breaking`, `!:` in title (`feat!:`), or `BREAKING CHANGE:` in body | **Major** (`X+1.0.0`) | `0.2.3` → `1.0.0` |
| Label `minor` / `feature`, or title starting with `feat:` / `feat(...):` | **Minor** (`X.Y+1.0`) | `0.2.3` → `0.3.0` |
| Label `patch` / `fix` / `bug`, or title starting with `fix`, `perf`, `refactor`, `revert` | **Patch** (`X.Y.Z+1`) | `0.2.3` → `0.2.4` |
| Label `no-release` / `skip-release`, or `docs`, `chore`, `ci`, `test`, `style` | **Skip** | No new release |

> **Release Signing**: Configure `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` in repository secrets to sign release APKs with your private keystore; otherwise CI falls back to debug signing so released APKs remain immediately installable.

---

## Project Governance & Documentation

- [`AGENTS.md`](AGENTS.md) — Architecture, design rules, toolchain, git/PR workflow, and session handoff protocol
- [`docs/HANDOFF.md`](docs/HANDOFF.md) — Live session-to-session relay ledger
- [`docs/ROADMAP.md`](docs/ROADMAP.md) — Feature milestones and branch plan
- [`docs/DECISIONS.md`](docs/DECISIONS.md) — Architecture Decision Records (ADRs)
