# Session Handoff Ledger

> Living state file for multi-session agent continuity. Always read this immediately after [`AGENTS.md`](../AGENTS.md).

## Current Snapshot

- **Last Updated**: 2026-11-30
- **Last Feature Merge on `main`**: `69e772b` — PR #3 (`feat/design-system`)
- **Build Health**: **GREEN** — `./gradlew testDebugUnitTest assembleDebug` passes cleanly (`app/build/outputs/apk/debug/app-debug.apk` built)
- **Completed Milestones**: M0 (`chore/agent-handoff-system`), M1 (`chore/android-scaffold`), M2 (`feat/design-system`)
- **Verified Toolchain**:
  - `ANDROID_HOME=/home/matt-anis/Android/Sdk` (platforms: `android-34`, `android-36`, `android-36.1`; build-tools up to `37.0.0`; licenses accepted)
  - `JAVA_HOME=/usr/lib/jvm/java-21-openjdk` (required; system default is OpenJDK 25)
  - Gradle 8.14 wrapper committed (`./gradlew`); AGP `8.9.1`, Kotlin `2.1.20`, Compose BOM `2025.04.01`
  - `gh` CLI authenticated as `Matt-Anis`

---

## Session Log

### Session 1 — 2026-11-30
- **Merged PRs**:
  - **PR #1** (`chore/agent-handoff-system`, merge `dd74996`): Created `AGENTS.md`, `docs/HANDOFF.md`, `docs/ROADMAP.md`, `docs/DECISIONS.md`, and `README.md`.
  - **PR #2** (`chore/android-scaffold`, merge `c40fe79`): Bootstrapped native Kotlin + Compose Android project (`com.mattanis.onesec`, `minSdk = 26`, `targetSdk = 35`, `compileSdk = 36`, Java 21) with Gradle 8.14 wrapper, `gradle/libs.versions.toml`, dark `#101010` cold-start theme, launcher `<queries>` manifest entry, and unit test baseline. Intentionally omitted Material 3 UI dependencies so screens build strictly on Foundation + custom primitives.
  - **PR #3** (`feat/design-system`, merge `69e772b`): Bundled static TTF fonts (**Instrument Serif** Regular/Italic + **Inter** Regular/Medium/SemiBold), implemented `OneSecTheme` (`OneSecColors`, `OneSecTypography`, `OneSecSpacing`, `OneSecMotion`), built custom non-Material primitives (`OneSecScaffold`, `OneSecSurface`, `OneSecHairline`, `OneSecText`, `OneSecButton`, `OneSecToggle`, `OneSecDurationSelector`, `OneSecProgressLine`, `OneSecSearchField`), wired interactive `DesignSystemShowcaseScreen` into `MainActivity`, and added `DurationFormattingTest`.
- **Verification**:
  - `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ANDROID_HOME=/home/matt-anis/Android/Sdk ./gradlew testDebugUnitTest assembleDebug` — **PASSED**.

---

## Exact Next Task

- **Milestone**: M3 — `feat/data-layer`
- **Branch**: `git checkout -b feat/data-layer`
- **Goal**: Implement the pure-Kotlin domain models and persistent repository for global pause configuration, per-app guarded overrides, cooldown/grace settings, and lightweight interception stats (mindful exits vs continues).
- **Concrete Scope**:
  1. Add `androidx.datastore:datastore-preferences` (and `kotlinx-serialization-json` if serializing structured maps cleanly) to `gradle/libs.versions.toml` and `app/build.gradle.kts`.
  2. Create pure-Kotlin models under `com.mattanis.onesec.core.model`:
     - `GuardedAppConfig(packageName: String, enabled: Boolean, customDelaySeconds: Int? = null)`
     - `PauseSettings(globalDelaySeconds: Int = 30, cooldownMinutes: Int = 5, resetCooldownOnScreenOff: Boolean = true, guardingEnabled: Boolean = true)`
     - `InterceptionStats(mindfulExits: Int = 0, continuedSessions: Int = 0)`
     - Pure helper `resolveEffectiveDelaySeconds(config: GuardedAppConfig, settings: PauseSettings): Int` (clamped via `DurationFormatting.clamp`).
  3. Create `OneSecRepository` interface + `DataStoreOneSecRepository` implementation under `com.mattanis.onesec.core.data`, exposed from `OneSecApp` (keep DI simple/manual unless complexity demands Hilt).
  4. Write comprehensive JVM unit tests for config resolution, serialization round-trips, and repository behavior (using an in-memory/temp-file DataStore or fake).
- **Acceptance Criteria**:
  - `./gradlew testDebugUnitTest assembleDebug` passes cleanly.
  - Atomic Conventional Commits pushed to `feat/data-layer`, PR created and merged with `--merge --delete-branch`.
  - Update `docs/HANDOFF.md` and `docs/ROADMAP.md` before ending session.

---

## Environment Gotchas & Notes

- **Java version**: Always pass `JAVA_HOME=/usr/lib/jvm/java-21-openjdk` when invoking `./gradlew` because `/usr/bin/java` points to OpenJDK 25.
- **No Material 3 dependency**: `app/build.gradle.kts` deliberately uses `androidx.compose.foundation` + `androidx.compose.ui` without `material3`. Keep it that way unless a non-visual utility is strictly needed; never introduce Material chrome.
- **No `QUERY_ALL_PACKAGES` needed**: `<queries>` for `ACTION_MAIN` + `CATEGORY_LAUNCHER` is already declared in `app/src/main/AndroidManifest.xml`.
- **Android 10+ background activity launches**: Launching `InterceptionActivity` from `AccessibilityService` (M5/M6) will require `SYSTEM_ALERT_WINDOW` permission so Android permits bringing the interception screen to the foreground reliably.

---

## Open Decisions / Risks

- **DI approach**: Manual app-container wiring in `OneSecApp` keeps build times fast and avoids KSP/Hilt overhead for a small focused app; revisit only if the dependency graph grows large.
- **OEM battery killers**: M7 onboarding should include a concise, optional battery-unrestricted shortcut for Samsung/Xiaomi/OnePlus devices.
- **Self-interception & launcher loops**: M5 interception state machine must ignore `com.mattanis.onesec`, `com.android.systemui`, active IME packages, and the active default launcher package.
