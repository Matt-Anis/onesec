# Session Handoff Ledger

> Living state file for multi-session agent continuity. Always read this immediately after [`AGENTS.md`](../AGENTS.md).

## Current Snapshot

- **Last Updated**: 2026-12-07
- **Last Feature Merge on `main`**: PR #41 (`fix/overlay-interception-and-limits`)
- **Build Health**: **GREEN** — `./gradlew testDebugUnitTest assembleDebug assembleRelease` passes + verified live on Realme RMX3890 (Android 15) + signed release keystore configured in GitHub Secrets (`v0.4.0` auto-released)
- **Completed Milestones**: M0–M7 + Active Re-Trigger + Room Analytics v3 (Guard + Limits + Phone Unlocks & Screen Time) + Liquid/Ink Pause Screen Customization + App-Blocking Limit Groups + Session Re-check Toggle & Re-open Grace Interval + Persistent Live Usage/Limit Notification
- **Verified Toolchain**:
  - `ANDROID_HOME=/home/matt-anis/Android/Sdk` (platforms: `android-34`, `android-36`, `android-36.1`; build-tools up to `37.0.0`; licenses accepted)
  - `JAVA_HOME=/usr/lib/jvm/java-21-openjdk` (required; system default is OpenJDK 25)
  - Gradle 8.14 wrapper committed (`./gradlew`); AGP `8.9.1`, Kotlin `2.1.20`, KSP `2.1.20-2.0.1`, Room `2.7.0`, Compose BOM `2025.04.01`
  - `gh` CLI authenticated as `Matt-Anis`
  - Verified on user's Realme phone (`RMX3890`) via `adb`

---

## Session Log

### Session 1 — 2026-11-30
- **Merged PRs**:
  - **PR #1** (`chore/agent-handoff-system`, `dd74996`): `AGENTS.md`, `docs/HANDOFF.md`, `docs/ROADMAP.md`, `docs/DECISIONS.md`, `README.md`.
  - **PR #2** (`chore/android-scaffold`, `c40fe79`): Native Kotlin + Compose Android scaffold (`com.mattanis.onesec`), Gradle 8.14 wrapper, version catalog, dark theme, launcher `<queries>`.
  - **PR #3** (`feat/design-system`, `69e772b`): Charcoal design system tokens, Instrument Serif & Inter static TTFs, custom non-Material primitives, showcase, unit tests.
  - **PR #4** (`docs/session-1-handoff`, `a9d2d05`): Mid-session handoff update.
  - **PR #5** (`feat/data-layer`, `4c94a53`): Pause/cooldown models, `PauseConfigResolver`, `DataStoreOneSecRepository`, JVM tests.
  - **PR #6** (`feat/app-picker`, `8d42495`): `InstalledAppsProvider`, guarded-first `AppPickerFilter`, searchable `AppPickerScreen` + per-app custom delay overlay.
  - **PR #7** (`feat/interception-service`, `41d2ae2`): `InterceptionEngine`, `OneSecAccessibilityService`, `PermissionStatusProvider`, `InterceptionEngineTest`.
  - **PR #8** (`feat/loading-screen`, `48fd825`): `InterceptionRitual`, `InterceptionScreen`, `InterceptionActivity` (`singleInstance`, `excludeFromRecents`, Back-to-Home guard).
  - **PR #9** (`feat/home-and-onboarding`, `2210045`): Initial `HomeScreen`, `PermissionsScreen`, and `MainActivity` wiring.
  - **PR #10** (`docs/mvp-handoff-update`, `effa081`): Handoff update after M3–M7.
  - **PR #11** (`refactor/minimal-navigation-ux`, `8bcd511`): Decluttered Home screen and extracted `SettingsScreen` + shared `PerAppDelayOverlay`.
  - **PR #12** (`fix/active-session-retrigger`, `78ef07d`): Fixed `InterceptionEngine` cooldown bypass bug and added live foreground session timer in `OneSecAccessibilityService` so continuous usage inside a guarded app automatically re-triggers the pause screen when the grace window expires (+ `1m` preset).
  - **PR #13** (`feat/room-analytics-db`, `0dfe3ef`): Added Room SQLite DB (`OneSecDatabase`, `InterceptionEventEntity`, `InterceptionEventDao`, `RoomAnalyticsRepository`), pure-Kotlin `AnalyticsCalculator` + unit tests, automatic attempt/outcome logging, and **Past 24h / Past 7 Days** attempt awareness strip on the waiting screen.
  - **PR #14** (`feat/nav-analytics-typography`, `558157b`): Restrained Inter-first typography, custom Canvas hairline icons + bespoke bottom nav bar (`Guard` · `Insights` · `Settings`), full `AnalyticsScreen`, and clear-history control.
  - **PR #15** (`feat/liquid-onesec-ritual`, `678574f`): Liquid-filling `onesec` waiting screen with slow-start (`t^2.4`) curve and zero ticking seconds.
  - **PR #16** (`feat/liquid-wordmark-polish`, `8840ce3`): Matte charcoal ghost fill, higher-contrast rising bubbles, and readable attempts line beneath `onesec`.
  - **PR #17** (`feat/pause-screen-customization`, `1e07f05`): Left-to-right `DrawnOnesecWordmark`, pause preferences in DataStore, and `PauseScreenSettingsScreen` with live preview.
  - **PR #18** (`feat/analytics-ranges-hourly-curve`, `ba470a9`): `Day`/`Week`/`Month`/`Avg` selector + continuous 24h cubic spline curve with all-time average overlay.
  - **PR #19** (`feat/analytics-period-stepper`, `89390cb`): Calendar period stepper (`Today`/`Yesterday`/earlier days, weeks, and calendar months) in Insights.
  - **PR #20** (`fix/guard-ux-destructive-remove`, `e64ab7f`): Added `OneSecButtonStyle.Destructive` for removing apps from Guard and anchored `+ Add apps` in a thumb-friendly bottom bar on the Guard tab.
  - **PR #21** (`feat/limit-groups-db-engine`, `5f4d2cc`): Room DB v2 (`MIGRATION_1_2`) adding `limit_groups`, `app_usage_sessions`, and `block_events`, plus pure-Kotlin `LimitEvaluationEngine` (Combined vs Per-App, Hourly vs Daily) and unit tests.
  - **PR #22** (`feat/app-blocking-enforcement`, `31eb55a`): Real-time `ForegroundUsageTracker`, live mid-scroll limit timer in `OneSecAccessibilityService`, and full-screen obsidian `BlockedActivity` with strict `Return home` exit.
  - **PR #23** (`feat/limits-ui-and-stats`, `bd2050b`): Added 4th **Limits** tab, `LimitsScreen`, `LimitGroupEditorScreen`, and **App Limits & Blocks** stats in `Insights`.
  - **PR #24** (`feat/3d-wheel-limit-editor`, `3d1a2f9`): 3D cylindrical `OneSecWheelDurationPicker` and compact `LimitGroupEditorScreen` with dedicated app selector.
  - **PR #25** (`fix/clean-wheel-picker`, `741f8a4`): Removed center strip and hairlines from `OneSecWheelDurationPicker`.
  - **PR #26** (`fix/long-press-delete-group`, `6e483fe`): Removed floating Delete button from `LimitGroupEditorScreen` and moved group deletion to a haptic long-press confirmation sheet on `LimitsScreen` (`OneSecSurface` `onLongClick`).
  - **PR #27** (`feat/phone-usage-unlock-stats`): Upgraded Room DB to v3 (`MIGRATION_2_3` adding `phone_unlocks`), tracked `ACTION_USER_PRESENT` unlocks and launcher-excluded phone screen time in `OneSecAccessibilityService`, built pure-Kotlin `PhoneUsageCalculator` + JVM unit tests, and added the `Guard | Phone` toggle in `Insights` (screen time, unlocks, avg per unlock, apps used, 24h unlock curve, daily/weekday screen-time trend, and most used apps).

### Session 2 — 2026-12-02
- **Merged PRs**:
  - **PR #28** (`fix/session-recheck-window`, `15b5b54`): Replaced confusing `Always` (`0`) chip under Session Re-check Window with an explicit `Periodic re-check` toggle (`sessionRecheckEnabled`) + `1m`/`5m`/`10m`/`15m` chips, migrated legacy `cooldown_minutes = 0` preferences, fixed `InterceptionEngine` / `OneSecAccessibilityService` to immediately cancel active re-check timers on settings change (`onSettingsChanged`), and fixed `onScreenOff(false)` wiping single-session stays.
  - **PR #29** (`feat/reopen-grace-interval`, `99db09c`): Added configurable **Re-open grace** interval (`reopenGraceSeconds`, default `15s`, range `0s–60s` in 5s steps where `0s = Always check again`), refactored `InterceptionEngine` around `ApprovedSession(recheckExpiresAtMs, leftAtMs)` with full JVM unit tests, and added preset chips + `− 5s` / `+ 5s` stepper in `SettingsScreen`.
  - **PR #30** (`feat/persistent-usage-notification`, `d06724a`): Added live daily screen-time & unlock helpers in `PhoneUsageCalculator`, pure-Kotlin `StatusNotificationFormatter` + unit tests, `StatusNotificationController` (`IMPORTANCE_LOW`, silent, ongoing, auto-reposting on dismiss) with monochrome `ic_notification_onesec` vector icon, live `OneSecAccessibilityService` updates (showing today's screen time or active limited app remaining time + progress bar with screen-aware refresh cadence), `POST_NOTIFICATIONS` permission handling, and Settings/Permissions UI.
  - **PR #31** (`docs/session-2-handoff`, `2e86ddc`): Mid-session handoff update.
  - **PR #32** (`fix/phone-unlock-broadcast-receiver`, `684cfc2`): Split `OneSecAccessibilityService` receivers into `RECEIVER_EXPORTED` for system broadcasts (`ACTION_SCREEN_OFF`, `ACTION_SCREEN_ON`, `ACTION_USER_PRESENT` from `com.android.systemui`) and `RECEIVER_NOT_EXPORTED` for internal dismiss broadcast, fixing phone unlocks staying at `0` on Android 13–15.
  - **PR #33** (`feat/realtime-notification-chronometer`, `5a60ac3`): Upgraded persistent status notification to Android's native chronometer (`setUsesChronometer(true)` + `setChronometerCountDown`) for zero-battery real-time 1-second ticking (counting down active app limit remaining, counting up today's screen time while using an app, freezing cleanly when idle on Home/locked).
  - **PR #34** (`feat/mindful-edit-cooldown`): Added reusable 30-second editorial `OneSecCooldownOverlay` + pure-Kotlin `CooldownCountdown` (with JVM tests) gating Guard app removal (`PerAppDelayOverlay` & `AppPickerScreen`), Guard delay shortening, and Limit Group editing, disabling, and deletion (`LimitsScreen`), while keeping adding new guards/limits instant.
  - **PR #35** (`feat/custom-app-icon`): Added custom adaptive launcher icon (`#101010` obsidian canvas + `#C8B898` champagne foreground + `#FFFFFF` Android 13+ monochrome themed layer) and updated `ic_notification_onesec` + champagne notification tint from `docs/assets/icon.svg`.
  - **PR #36** (`docs/readme-screenshots`, `8f97701`): Captured 6 full-resolution device screenshots into `docs/screenshots/` and added a 3×2 showcase gallery to `README.md`.
  - **PR #37** (`docs/readme-polish-and-icon-path`, `abf98ba`): Moved `icon.svg` to `docs/assets/icon.svg` and expanded `README.md` with charcoal-themed badges, options table, architecture & how-it-works guide, tech stack & permissions tables.
  - **PR #38** (`chore/ci-versioning-and-release`, `23ef7d5`): Added dynamic tag/property SemVer versioning (`version.properties` + `app/build.gradle.kts`), ProGuard rules + verified 1.5 MB R8 `assembleRelease` build, `scripts/compute_next_version.py` (+ `unittest` suite) detecting major/minor/patch/skip from PR labels, Conventional Commit titles & `BREAKING CHANGE:`, `.github/workflows/ci.yml` PR gate, `.github/workflows/release.yml` automated APK release workflow (published initial `v0.2.0`), and enabled `main` branch protection.
  - **PR #39** (`feat/guided-tour-and-help`, `cf7779e`): Added first-launch skippable 6-step editorial Guided Tour (`GuidedTourModel`, `GuidedTourScreen` with `HorizontalPager` & custom Canvas/Compose visuals, `hasCompletedOnboarding` in DataStore with zero-flash nullable state loading) and a **Help & Support** section in `SettingsScreen` (replay Guided tour, Report an issue on GitHub, dynamic app version footer). Auto-released `v0.3.0`; configured permanent release keystore in GitHub Secrets and published release-signed `v0.3.1`.
  - **PR #40** (`feat/usage-stats-foreground-monitor`, `472cffa`): Replaced `AccessibilityService` with `UsageStatsManager` (`PACKAGE_USAGE_STATS`) + `specialUse` foreground `OneSecMonitorService` (reusing live chronometer notification, pausing polling completely on `ACTION_SCREEN_OFF`), pure-Kotlin `ForegroundAppEventResolver` + unit tests, `BootCompletedReceiver` (`BOOT_COMPLETED` / `MY_PACKAGE_REPLACED`), and updated Permissions/Tour/README so sideloaded APKs avoid Android 13–15 Play Protect Accessibility fraud blocks and Restricted Settings locks.
  - **PR #41** (`fix/overlay-interception-and-limits`): Added `OneSecOverlayController` rendering `InterceptionScreen` and `BlockedScreen` directly in full-screen Compose `TYPE_APPLICATION_OVERLAY` windows from `OneSecMonitorService`, fixing silent OEM `BAL_BLOCK` aborts (`BackgroundActivityStartControllerExtImpl` on ColorOS/Realme UI, MIUI/HyperOS, OriginOS) for both app guarding and hourly/daily limits. Verified live on Android 15 Realme RMX3890.

---

## Exact Next Task

- **Milestone**: M8 — `feat/polish-and-release`
- **Branch**: `git checkout -b feat/polish-and-release`
- **Goal**: Custom monochrome charcoal app icon, remove obsolete `DesignSystemShowcaseScreen` (or move to debug-only), harden any remaining real-device edge cases, and verify minified `assembleRelease` build.
- **Concrete Scope**:
  1. **Custom Monochrome Adaptive App Icon**: Charcoal `#101010` background + warm alabaster `#EDEAE4` minimal monogram (`mipmap-anydpi-v26` + monochrome layer for Android 13+ themed icons).
  2. **Housekeeping & Polish**: Verify ProGuard/R8 rules for Room & DataStore; run `./gradlew testDebugUnitTest assembleDebug assembleRelease`.
  3. **Optional Future Enhancements** (if user asks): Export analytics CSV/JSON, scheduled quiet hours / strict mode, or per-app daily attempt budgets.

---

## Environment Gotchas & Notes

- **Java version**: Always pass `JAVA_HOME=/usr/lib/jvm/java-21-openjdk` when invoking `./gradlew` because `/usr/bin/java` points to OpenJDK 25.
- **Android 13+ sideloaded Accessibility hint**: On Realme/ColorOS sideloaded APKs, Accessibility toggle requires *App info → ⋮ → Allow restricted settings* first.
- **No Material 3 dependency**: `app/build.gradle.kts` deliberately uses `androidx.compose.foundation` + `androidx.compose.ui` without `material3`. Keep all icons and chrome bespoke in `core/designsystem`.
