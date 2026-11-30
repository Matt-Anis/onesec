# OneSec Roadmap

Each milestone maps to a dedicated feature branch, atomic commits, and a merged GitHub PR.

---

## M0 — Agent & Handoff Foundation (`chore/agent-handoff-system`)
- [x] `AGENTS.md` with architecture, aesthetic constraints, toolchain, and git/PR rules
- [x] `docs/HANDOFF.md` multi-session relay ledger
- [x] `docs/ROADMAP.md` structured milestone plan
- [x] `docs/DECISIONS.md` architecture decision records
- [x] Clean project `README.md`

## M1 — Android Project Scaffold (`chore/android-scaffold`) — PR #2
- [x] Gradle Kotlin DSL (`settings.gradle.kts`, root & `app/build.gradle.kts`)
- [x] Gradle Version Catalog (`gradle/libs.versions.toml`)
- [x] Committed Gradle Wrapper (`gradlew`, `gradle/wrapper/*`)
- [x] `AndroidManifest.xml`, `OneSecApp`, edge-to-edge dark `MainActivity`
- [x] JVM unit test setup (`JUnit4` + Kotlin coroutines test)
- [x] Verified `./gradlew testDebugUnitTest assembleDebug`

## M2 — Charcoal Minimalist Design System (`feat/design-system`) — PR #3
- [x] Bundle open-source fonts in `res/font/`: Instrument Serif (Regular, Italic) & Inter (Regular, Medium, SemiBold)
- [x] `OneSecColors`, `OneSecTypography`, `OneSecSpacing`, `OneSecTheme` (zero naked Material 3 styling)
- [x] Bespoke primitives:
  - `OneSecScaffold` (edge-to-edge charcoal canvas, editorial header)
  - `OneSecSurface` & `OneSecHairline` (flat charcoal panels with `1.dp` borders)
  - `OneSecButton` (Primary alabaster, Secondary hairline, Ghost)
  - `OneSecToggle` (minimalist architectural switch — no Material thumb blob)
  - `OneSecDurationSelector` (restrained duration stepper / preset selector)
  - `OneSecProgressLine` (hairline ritual countdown bar)
  - `OneSecSearchField` (minimalist hairline input)
- [x] Preview / showcase screen rendered in `MainActivity` to inspect typography, spacing, and interactions on device
- [x] Unit tests for formatting/duration helper logic

## M3 — Core Domain & Persistence Layer (`feat/data-layer`) — PR #5
- [x] Domain models: `GuardedAppConfig`, `PauseSettings` (global delay, cooldown duration, enabled flag), `InterceptionStats`
- [x] DataStore persistence for settings & guarded app configs (global default + per-app override)
- [x] Repository interface + implementation with reactive `Flow` APIs
- [x] Unit tests for config resolution (per-app override vs global default) & persistence

## M4 — Installed App Picker (`feat/app-picker`) — PR #6
- [x] `InstalledAppsProvider` querying launcher apps via `<queries>` intent filter (excluding OneSec itself)
- [x] Fast LRU icon loading & guarded-first alphabetical sorting
- [x] Clean minimalist App Picker screen with live search, `OneSecToggle`, and per-app delay override overlay

## M5 — App-Launch Interception Engine (`feat/interception-service`) — PR #7
- [x] Pure-Kotlin `InterceptionEngine` state machine (package filtering, debounce, active session cooldown/grace period, screen-off reset) with comprehensive JVM unit tests
- [x] `OneSecAccessibilityService` listening to `TYPE_WINDOW_STATE_CHANGED`
- [x] Permission state monitor (`AccessibilityService` enabled + `SYSTEM_ALERT_WINDOW` granted + battery exemption)
- [x] Reliable launch contract for `InterceptionActivity` over target app

## M6 — Editorial Loading / Breathing Screen (`feat/loading-screen`) — PR #8
- [x] Dedicated full-screen `InterceptionActivity` (`singleInstance`, `excludeFromRecents`, smooth entry)
- [x] Quiet charcoal screen with Instrument Serif Italic prompt and subtle breathing cadence
- [x] Smooth, restrained hairline countdown progress & tabular seconds display
- [x] Post-wait calm choice: **Leave** (returns to home screen) vs **Continue to \<App\>** (grants cooldown session & resumes app)
- [x] Back-button handling (exits to home rather than bypassing into target app)

## M7 — Home Dashboard, Insights Analytics & Multi-Tab Navigation — PR #9, #11, #12, #13, #14
- [x] Active foreground session timer re-triggering pause automatically when allowed window elapses during continuous scrolling (PR #12)
- [x] Local Room (SQLite) analytics database storing per-app attempts & outcomes + 24h & 7-day attempt display on the waiting screen (PR #13)
- [x] Inter-first typography restraint (Instrument Serif Italic strictly for wordmark & ritual centerpiece), bespoke charcoal bottom nav bar with custom hairline icons (`Guard` · `Insights` · `Settings`), and full `AnalyticsScreen` with 7-day chart, peak impulse hours, and per-app breakdown (PR #14)
- [x] Minimalist permission setup flow guiding user through Accessibility Service, Display Over Other Apps, and optional unrestricted battery

## M8 — Polish, Edge Cases & Release Build (`feat/polish-and-release`)
- [x] Screen-off broadcast receiver to reset active cooldowns (implemented in M5)
- [ ] Split-screen / system dialog / Android 13+ restricted-settings UX hardening
- [ ] Custom monochrome adaptive app icon (charcoal + italic monogram)
- [ ] Release build verification (`assembleRelease` with R8/ProGuard) & real-device test checklist
