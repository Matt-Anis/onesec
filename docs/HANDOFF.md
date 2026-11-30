# Session Handoff Ledger

> Living state file for multi-session agent continuity. Always read this immediately after [`AGENTS.md`](../AGENTS.md).

## Current Snapshot

- **Last Updated**: 2026-11-30
- **Default Branch (`main`)**: Initializing `chore/agent-handoff-system`
- **Build Health**: Android project not yet scaffolded (next milestone: M1 `chore/android-scaffold`)
- **Verified Toolchain**:
  - `ANDROID_HOME=/home/matt-anis/Android/Sdk` (platforms: `android-34`, `android-36`, `android-36.1`; build-tools up to `37.0.0`; licenses accepted)
  - `JAVA_HOME=/usr/lib/jvm/java-21-openjdk` (required; system default is OpenJDK 25)
  - `gh` CLI authenticated as `Matt-Anis`

---

## Session Log

### Session 1 — 2026-11-30 (In Progress)
- **Goal**: Establish agent handoff system, scaffold Android Kotlin + Compose project, and implement the charcoal + Instrument Serif Italic design system.
- **Planned PRs**:
  1. `chore/agent-handoff-system` — `AGENTS.md`, `docs/HANDOFF.md`, `docs/ROADMAP.md`, `docs/DECISIONS.md`, `README.md`
  2. `chore/android-scaffold` — Gradle Kotlin DSL project, version catalog, Gradle wrapper, JDK 21 configuration, unit test baseline
  3. `feat/design-system` — Bundled Instrument Serif (Regular + Italic) & Inter fonts, charcoal palette tokens, custom non-Material UI primitives, interactive design gallery preview activity

---

## Exact Next Task

- **Milestone**: M1 — `chore/android-scaffold`
- **Goal**: Bootstrap a clean, minimal native Android (Kotlin + Jetpack Compose) project using Gradle Version Catalog (`gradle/libs.versions.toml`) and Gradle Wrapper (`./gradlew`).
- **Acceptance Criteria**:
  - `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ANDROID_HOME=/home/matt-anis/Android/Sdk ./gradlew testDebugUnitTest assembleDebug` passes cleanly.
  - Application ID is `com.mattanis.onesec`, `minSdk = 26`, `targetSdk = 35`, `compileSdk = 36`.
  - Clean `.gitignore` and `local.properties` handling (do not commit `local.properties`).
  - Minimal `MainActivity` booting cleanly with edge-to-edge dark system bars.

---

## Environment Gotchas & Notes

- **Java version**: Always pass `JAVA_HOME=/usr/lib/jvm/java-21-openjdk` when invoking `./gradlew` because `/usr/bin/java` points to OpenJDK 25.
- **No `QUERY_ALL_PACKAGES` needed**: To list user-facing installed apps, declare `<queries><intent><action android:name="android.intent.action.MAIN" /><category android:name="android.intent.category.LAUNCHER" /></intent></queries>` in `AndroidManifest.xml`.
- **Android 10+ background activity launches**: Launching `InterceptionActivity` from an `AccessibilityService` requires `SYSTEM_ALERT_WINDOW` permission (or an overlay window) so Android allows bringing the interception screen to the foreground reliably.

---

## Open Decisions / Risks

- **OEM battery killers**: On Samsung/Xiaomi/OnePlus devices, `AccessibilityService` can be killed aggressively unless battery optimization is exempted; M7 onboarding should include a concise, optional battery-unrestricted shortcut.
- **Self-interception & launcher loops**: The interception state machine (M5) must ignore `com.mattanis.onesec`, system UI (`com.android.systemui`), IME keyboards, and the active launcher package.
