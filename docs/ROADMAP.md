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

## M3 — Core Domain & Persistence Layer (`feat/data-layer`)
- [ ] Domain models: `GuardedApp`, `PauseSettings` (global delay, cooldown duration, enabled flag), `InterceptionEvent`
- [ ] DataStore persistence for settings & guarded app configs (global default + per-app override)
- [ ] Repository interface + implementation with reactive `Flow` APIs
- [ ] Unit tests for config resolution (per-app override vs global default)

## M4 — Installed App Picker (`feat/app-picker`)
- [ ] `InstalledAppsRepository` querying launcher apps via `<queries>` intent filter (excluding OneSec itself)
- [ ] Fast icon loading & alphabetical + guarded-first sorting
- [ ] Clean minimalist App Picker screen with live search, `OneSecToggle`, and per-app delay override bottom sheet/drawer

## M5 — App-Launch Interception Engine (`feat/interception-service`)
- [ ] Pure-Kotlin `InterceptionPolicy` state machine (package filtering, debounce, active session cooldown/grace period, screen-off reset) with comprehensive JVM unit tests
- [ ] `OneSecAccessibilityService` listening to `TYPE_WINDOW_STATE_CHANGED`
- [ ] Permission state monitor (`AccessibilityService` enabled + `SYSTEM_ALERT_WINDOW` granted)
- [ ] Reliable launch of `InterceptionActivity` over target app

## M6 — Editorial Loading / Breathing Screen (`feat/loading-screen`)
- [ ] Dedicated full-screen `InterceptionActivity` (`singleInstance`, `excludeFromRecents`, lock-free smooth entry)
- [ ] Quiet charcoal screen with Instrument Serif Italic prompt (e.g., *"Take a breath before Instagram."*)
- [ ] Smooth, restrained hairline countdown progress & tabular seconds display
- [ ] Post-wait calm choice: **Continue to \<App\>** (grants cooldown session & resumes app) vs **Leave** (returns to home screen)
- [ ] Back-button handling (exits to home rather than bypassing into target app)

## M7 — Home Dashboard & Guided Onboarding (`feat/home-and-onboarding`)
- [ ] Editorial Home screen: global default duration control, active cooldown setting, list of guarded apps with quick edit, quiet pause summary (mindful exits vs continues)
- [ ] Minimalist permission setup flow guiding user through Accessibility Service & Display Over Other Apps without clutter
- [ ] Navigation wiring (`Home` ↔ `AppPicker` ↔ `Settings/Permissions`)

## M8 — Polish, Edge Cases & Release Build (`feat/polish-and-release`)
- [ ] Screen-off broadcast receiver to optionally reset active cooldowns
- [ ] Split-screen / system dialog / keyboard exclusion hardening
- [ ] App icon (monochrome charcoal + italic monogram)
- [ ] Release build configuration (`R8`/ProGuard rules) & final verification checklist
