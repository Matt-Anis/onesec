# Architecture Decision Records (ADRs)

Concise log of key technical and product decisions so future sessions understand *why* things are built the way they are.

---

## ADR-001: Native Kotlin + Jetpack Compose
- **Date**: 2026-11-30
- **Status**: Accepted
- **Context**: OneSec must intercept app launches reliably with low latency and low battery drain, while presenting a completely custom, non-Material minimalist UI.
- **Decision**: Build natively with Kotlin and Jetpack Compose rather than Flutter or React Native.
- **Consequences**: Direct access to `AccessibilityService`, `PackageManager`, `WindowManager`, and Activity launch flags without platform-channel overhead; tiny APK; full control over typography and custom Compose drawing primitives.

---

## ADR-002: `AccessibilityService` for App-Launch Interception
- **Date**: 2026-11-30
- **Status**: Accepted
- **Context**: Android offers two main ways to detect foreground app launches: polling `UsageStatsManager` (1–2s lag, higher battery) or `AccessibilityService` receiving `TYPE_WINDOW_STATE_CHANGED` events (instant, event-driven).
- **Decision**: Use a tightly scoped `AccessibilityService` (`accessibilityEventTypes="typeWindowStateChanged"`, `canRetrieveWindowContent="false"`) paired with `SYSTEM_ALERT_WINDOW` permission to allow launching the full-screen `InterceptionActivity` immediately on Android 10+.
- **Consequences**: Near-instant interception with negligible battery use and minimal privacy footprint (no window content reading). Requires a clean guided onboarding flow explaining why the user must enable Accessibility & Overlay permissions.

---

## ADR-003: Custom Charcoal Editorial Design System (Zero Naked Material 3)
- **Date**: 2026-11-30
- **Status**: Accepted
- **Context**: The user explicitly dislikes default "naked Material UI" aesthetics and wants a calm, refined charcoal aesthetic with a classy italic serif font.
- **Decision**: Use a deep charcoal monochrome palette (`#101010` canvas, `#171717` surfaces, `#2B2B28` 1dp hairlines, `#EDEAE4` warm alabaster ink, sparse `#C8B898` champagne accent) paired with **Instrument Serif (Italic + Regular)** for editorial headings/rituals and **Inter** for functional UI text. Compose screens must use custom primitives in `core/designsystem` built directly on `androidx.compose.foundation` (`Box`, `BasicText`, `Canvas`, `clickable`) rather than stock Material 3 components.
- **Consequences**: Visual coherence is guaranteed across every screen; future agents must follow `core/designsystem` instead of importing Material widgets.

---

## ADR-004: Global Default + Per-App Delay Override, Post-Wait Choice & Cooldown
- **Date**: 2026-11-30
- **Status**: Accepted
- **Context**: Impulsive scrolling varies by app (e.g., 30s for Instagram, 15s for YouTube). Auto-opening an app after the timer removes the mindful exit opportunity, while re-triggering on every quick app switch becomes frustrating.
- **Decision**:
  1. Support a global default pause duration (e.g., 30s) with optional per-app override.
  2. After the countdown completes, present a calm choice: **Continue to \<App\>** or **Leave** (returning to Home).
  3. Choosing **Continue** grants a configurable cooldown/grace window (default 5 min, or until screen off) during which returning to that app will not re-trigger the wait.
- **Consequences**: Maximizes impulse friction while keeping intentional usage humane and predictable.

---

## ADR-005: Feature-Branch GitHub PR Workflow & Multi-Session Handoff System
- **Date**: 2026-11-30
- **Status**: Accepted
- **Context**: Development spans multiple agent sessions and requires clean git history structured by feature.
- **Decision**: Every milestone lives on a typed branch (`chore/*`, `feat/*`, `fix/*`), uses Conventional Commits, is pushed to GitHub as a PR, and merged with `--merge --delete-branch`. Session state is tracked in `docs/HANDOFF.md` and `docs/ROADMAP.md` according to `AGENTS.md`.
- **Consequences**: Any agent or human can audit history by feature and resume work cold in under a minute.

---

## ADR-006: Room SQLite Analytics Store & Active Foreground Session Timer
- **Date**: 2026-11-30
- **Status**: Accepted
- **Context**: Preferences DataStore lifetime counters cannot power 24h / 7-day rolling attempt counts on the waiting screen or rich per-app / time-of-day analytics. In addition, relying solely on `TYPE_WINDOW_STATE_CHANGED` fails to re-interrupt continuous single-activity scrolling (e.g., Reels/TikTok) once a grace window expires.
- **Decision**:
  1. Add a local Room SQLite database (`onesec_analytics.db`, table `interception_events`) via KSP, inserting an attempt row when `InterceptionActivity` opens and updating its outcome (`LEFT` / `CONTINUED`). Keep aggregation pure Kotlin in `AnalyticsCalculator`.
  2. Drive a cancellable coroutine session timer in `OneSecAccessibilityService` from `InterceptionEngine.activeSessionWindow`, re-triggering the pause screen automatically when a timed window expires while the user remains in the guarded app.
- **Consequences**: Accurate 24h/7d attempt tracking directly on the waiting screen, rich local-only Insights dashboard, and reliable interruption of endless scrolling sessions.

---

## ADR-007: Inter-First UI Typography & Bespoke Bottom Navigation Bar
- **Date**: 2026-11-30
- **Status**: Accepted
- **Context**: Applying Instrument Serif Italic across every heading and section label created visual fatigue, and packing all settings onto Home felt crowded.
- **Decision**: Use **Inter** (Regular, Medium, SemiBold, tabular figures) across all standard UI chrome and reserve **Instrument Serif Italic** strictly as a signature editorial accent (`onesec` wordmark, breathing ritual statement & countdown, and rare quiet empty states). Organize top-level views into a bespoke charcoal bottom navigation bar (`Guard` · `Limits` · `Insights` · `Settings`) with custom `Canvas` hairline icons (`1.6.dp` strokes, no Material 3 pill chrome).
- **Consequences**: Cleaner visual hierarchy, calmer everyday scannability, and unmistakable editorial polish on the pause screen.

---

## ADR-008: Named App-Blocking Limit Groups & Live Accessibility Usage Tracking
- **Date**: 2026-11-30
- **Status**: Accepted
- **Context**: Users need firm time limits (per hour or per day) applied either combined across a named group of apps or independently per app, with immediate mid-scroll blocking and historical stats — without requiring flaky `PACKAGE_USAGE_STATS` polling delays.
- **Decision**: Migrate Room to v2 (`MIGRATION_1_2`) with `limit_groups`, `app_usage_sessions`, and `block_events`. Track live foreground sessions directly inside `OneSecAccessibilityService` via `ForegroundUsageTracker` (flushing on app switch, screen lock, or interception), evaluate budgets with pure-Kotlin `LimitEvaluationEngine` (clamping sessions across clock-hour and midnight boundaries), and enforce hard blocks via a live coroutine timer + full-screen `BlockedActivity` (prioritized ahead of pause delays).
- **Consequences**: Zero additional system permissions, exact second-level mid-scroll blocking, and full local block/usage analytics across Day, Week, Month, and Avg views.

---

## ADR-009: Orthogonal Session Re-check Window vs Re-open Grace Interval
- **Date**: 2026-12-02
- **Status**: Accepted
- **Context**: Combining "periodic mid-session check-in" and "grace period after leaving an app" into one `cooldownMinutes` field with an ambiguous `Always` (`0`) chip caused confusion and made disabling mid-session re-checks unreliable.
- **Decision**: Split into two independent controls in `PauseSettings`:
  1. **Session re-check window** (`sessionRecheckEnabled` toggle + `1m`/`5m`/`10m`/`15m` chips, no `Always`): controls whether continuous usage inside a guarded app periodically re-triggers the pause.
  2. **Re-open grace** (`reopenGraceSeconds`, default `15s`, range `0s–60s` in 5s steps where `0s = Always check`): controls how long after leaving an approved app you can return without triggering a new pause. Mindful exits (`onUserLeft`) never grant grace.
- **Consequences**: Clear mental model, immediate cancellation of active re-check timers when toggled off, and smooth legacy migration from `cooldown_minutes = 0`.

---

## ADR-010: Always-Persistent Live Usage & Active Limit Notification
- **Date**: 2026-12-02
- **Status**: Accepted
- **Context**: Users want ambient, at-a-glance awareness of today's phone screen time and immediate visibility into remaining limit time whenever they open an app governed by a Limit Group.
- **Decision**: Drive a silent `IMPORTANCE_LOW`, ongoing notification (`StatusNotificationController`) directly from `OneSecAccessibilityService` using pure-Kotlin `StatusNotificationFormatter` and live `PhoneUsageCalculator.computeTodayScreenTimeMs`. Use Android's native notification chronometer (`setUsesChronometer(true)` + `setChronometerCountDown`) for zero-battery 1-second real-time ticking: counting down remaining time when a limited app is open, counting up today's screen time while using a non-limited app, and freezing cleanly when idle on launcher or locked. Re-post on `deleteIntent` while enabled so it remains persistent on Android 14+. Register system broadcasts (`ACTION_USER_PRESENT`, `ACTION_SCREEN_ON`, `ACTION_SCREEN_OFF`) with `RECEIVER_EXPORTED` on API 33+ because `ACTION_USER_PRESENT` is dispatched by `com.android.systemui` (non-system UID).
- **Consequences**: Zero extra foreground-service overhead, exact parity with Insights screen-time calculations, negligible battery impact, and graceful opt-in `POST_NOTIFICATIONS` permission flow on Android 13+.

---

## ADR-011: 30-Second Mindful Cooldown Before Weakening Guards or Editing Limits
- **Date**: 2026-12-05
- **Status**: Accepted
- **Context**: In moments of high impulse, users can easily open OneSec and immediately remove a guarded app, shorten its delay, or edit/pause/delete a Limit Group to bypass their own boundaries.
- **Decision**: Introduce a reusable 30-second `OneSecCooldownOverlay` (driven by monotonic `System.nanoTime()` and pure-Kotlin `CooldownCountdown`) that requires waiting 30 seconds before confirming any boundary-weakening action: removing an app from Guard (both via `PerAppDelayOverlay` and toggling off in `AppPickerScreen`), shortening an app's custom Guard delay, or editing, pausing, or deleting an existing Limit Group on `LimitsScreen`. Adding new guards, lengthening pause delays, creating new limit groups, or re-enabling paused limit groups remains instant.
- **Consequences**: Eliminates impulsive one-tap self-bypass across both Guard and Limits without adding friction to setting up healthy boundaries.

---

## ADR-012: PR-Driven SemVer Tagging & Automated GitHub APK Releases
- **Date**: 2026-12-05
- **Status**: Accepted
- **Context**: Pushing commits directly to `main` risks breaking builds, and manually bumping versions and uploading APKs is repetitive and error-prone. Furthermore, automated version-bump commits pushed directly to `main` conflict with strict branch protection rules.
- **Decision**:
  1. Derive release version bumps automatically from merged PR metadata (`scripts/compute_next_version.py` — PR labels take precedence over Conventional Commit PR titles and `BREAKING CHANGE:` body lines; `docs`/`chore`/`ci` skip releases unless explicitly labeled).
  2. Use SemVer git tags (`vX.Y.Z`) as the canonical release version source (with `version.properties` as fallback floor and `versionCode = major * 10000 + minor * 100 + patch`), read automatically by `app/build.gradle.kts` or overridden via `-PversionName`/`-PversionCode`.
  3. Gate all PRs with `.github/workflows/ci.yml` (`testDebugUnitTest`, `assembleDebug`, `assembleRelease`, and SemVer script tests) and publish signed R8-minified APKs (`onesec-vX.Y.Z.apk` + `.sha256`) automatically on PR merge via `.github/workflows/release.yml` (using private keystore secrets when present, falling back cleanly to debug signing so APKs are always installable).
- **Consequences**: Zero noisy "bump version" commits on `main`, full compatibility with `main` branch protection, and one-click installable APK releases attached to every feature/fix PR merge.

---

## ADR-013: First-Launch Skippable Guided Tour & Settings Help Section
- **Date**: 2026-12-06
- **Status**: Accepted
- **Context**: As OneSec grew to encompass App Guard, liquid/ink pause rituals, periodic session re-checks, re-open grace, App-Blocking Limit Groups, 30s anti-bypass cooldowns, Insights, and a live chronometer notification, first-time users benefit from a calm, concise overview without feeling trapped in mandatory onboarding.
- **Decision**: Add `hasCompletedOnboarding` in DataStore (loaded via nullable `collectAsState(initial = null)` in `MainActivity` to avoid first-frame flashes), auto-opening a 6-step swipeable `GuidedTourScreen` with bespoke charcoal visuals and an always-visible `Skip` / `Close` control. Surface replay access (`Guided tour`) and direct GitHub issue reporting (`https://github.com/Matt-Anis/onesec/issues/new`) plus a dynamic version footer under **Settings → Help & Support**.
- **Consequences**: Immediate feature discoverability on first install, zero friction to skip, and self-serve replay & bug reporting anytime.

---

## ADR-014: Replace `AccessibilityService` with `UsageStatsManager` Foreground Monitor (Supersedes ADR-002)
- **Date**: 2026-12-06
- **Status**: Accepted
- **Context**: On Android 13–15, Google Play Protect's Enhanced Fraud Protection aggressively blocks sideloaded APKs that declare `BIND_ACCESSIBILITY_SERVICE`, and Android locks their Accessibility toggle behind hidden Restricted Settings even after installation.
- **Decision**: Remove `OneSecAccessibilityService` and `BIND_ACCESSIBILITY_SERVICE` completely. Replace with `OneSecMonitorService` (`foregroundServiceType="specialUse"`, reusing the existing live chronometer status notification) polling `UsageStatsManager.queryEvents()` (`ACTIVITY_RESUMED`) on `Dispatchers.IO` via pure-Kotlin `ForegroundAppEventResolver` every `450ms` while interactive (`1000ms` when no rules active) and stopping completely on `ACTION_SCREEN_OFF`. Add `BootCompletedReceiver` (`BOOT_COMPLETED` / `MY_PACKAGE_REPLACED`) for automatic restart.
- **Consequences**: Sideloaded GitHub Release APKs avoid Play Protect's Accessibility fraud shield and Android 13+ Restricted Settings lock; trade-off is ~0.3–0.5s launch detection latency instead of ~50ms, with negligible (<1%) daily battery impact.

### ADR-015: Render Pause & Blocked Screens via WindowManager `TYPE_APPLICATION_OVERLAY`
- **Date**: 2026-12-07
- **Decision**: Render live Guard Pause (`InterceptionScreen`) and Limit-Blocked (`BlockedScreen`) UI directly from `OneSecMonitorService` in a full-screen Compose `WindowManager` overlay (`OneSecOverlayController`, `TYPE_APPLICATION_OVERLAY`) instead of calling `startActivity(InterceptionActivity / BlockedActivity)` from the background service.
- **Rationale**: On Android 14–15 OEM ROMs (verified on Realme/OPPO ColorOS `BackgroundActivityStartControllerExtImpl`, and similarly on MIUI/HyperOS and OriginOS), background `startActivity()` from a non-Accessibility service is silently aborted (`BAL_BLOCK`, result code `102`) even when `SYSTEM_ALERT_WINDOW` is granted — breaking both guarding and limit blocking. Hosting the existing Composables in a `TYPE_APPLICATION_OVERLAY` window uses `SYSTEM_ALERT_WINDOW` directly with zero `ActivityTaskManager` involvement, shows instantaneously, and holds a visible focused window so tapping **Leave** / **Return home** cleanly transitions to the launcher.
- **Consequences**: Guard interception and hourly/daily limit enforcement work reliably across all Android OEMs without proprietary hidden background-popup toggles. `InterceptionActivity` remains for the foreground Settings preview button and as an explicit fallback.
