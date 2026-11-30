# AGENTS.md — OneSec Android

> **Read this file first in every session**, followed immediately by [`docs/HANDOFF.md`](docs/HANDOFF.md) and [`docs/ROADMAP.md`](docs/ROADMAP.md).

## 1. Product Vision

**OneSec** is an Android app designed to interrupt impulsive scrolling and mindless app launches.
The user selects installed apps to guard and configures a pause duration (global default with optional per-app override, e.g., 10s–60s). Whenever a guarded app is opened, OneSec intercepts it with a quiet, editorial charcoal "loading / breathing" screen. When the timer finishes, the user is calmly offered two choices: **Continue** into the app (starting a configurable cooldown/grace window so quick app-switching does not re-trigger immediately) or **Return** to exit.

---

## 2. Tech Stack & Environment

- **Language**: Kotlin
- **UI**: Jetpack Compose (custom minimalist design system — **zero naked Material 3 look**)
- **Minimum / Target / Compile SDK**: `minSdk = 26` (Android 8.0), `targetSdk = 35`, `compileSdk = 36`
- **Persistence**: Preferences DataStore (settings) + Room or structured DataStore (guarded apps & stats)
- **Interception**: Android `AccessibilityService` (`TYPE_WINDOW_STATE_CHANGED`) + `SYSTEM_ALERT_WINDOW` / dedicated full-screen `InterceptionActivity`
- **Application ID**: `com.mattanis.onesec`

### Critical Local Toolchain Notes
- **JDK**: System default `java` on this machine may be OpenJDK 25, which can break AGP/Gradle. **Always run Gradle with OpenJDK 21**:
  ```bash
  export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
  export ANDROID_HOME=/home/matt-anis/Android/Sdk
  ```
- **Standard Verification Commands**:
  ```bash
  JAVA_HOME=/usr/lib/jvm/java-21-openjdk ANDROID_HOME=/home/matt-anis/Android/Sdk ./gradlew testDebugUnitTest
  JAVA_HOME=/usr/lib/jvm/java-21-openjdk ANDROID_HOME=/home/matt-anis/Android/Sdk ./gradlew assembleDebug
  ```
- Never claim a milestone is complete without running unit tests and assembling a debug APK (once the Android scaffold exists).

---

## 3. Aesthetic & Design System Rules (Non-Negotiable)

The UI must feel like a refined, quiet, editorial object — **never default Material UI**.

1. **No Naked Material 3 Chrome**:
   - Do **not** use stock Material 3 `TopAppBar`, `NavigationBar`, `FloatingActionButton`, `Card`, `ElevatedButton`, `Switch`, or M3 pastel tonal containers.
   - Build all screens exclusively using tokens and primitives from `core/designsystem` (`OneSecTheme`, `OneSecScaffold`, `OneSecSurface`, `OneSecButton`, `OneSecToggle`, `OneSecHairline`, `OneSecText`, etc.).
2. **Charcoal Palette**:
   - Canvas (Obsidian): `#101010`
   - Surface (Charcoal): `#171717`
   - Elevated Surface (Graphite): `#1F1F1E`
   - Subtle Surface Pressed: `#262624`
   - Hairline Border: `#2B2B28` (1dp architectural dividers, never heavy drop shadows)
   - Primary Ink (Warm Alabaster): `#EDEAE4`
   - Secondary Ink (Muted Stone): `#8F8B83`
   - Tertiary Ink (Ash): `#5C5953`
   - Accent (Warm Champagne — used sparingly for active indicators & focus): `#C8B898`
   - Destructive / Muted Rust: `#B86B5E`
3. **Typography**:
   - **Primary UI (Inter)**: Use **Inter** (Regular, Medium, SemiBold with `tnum` tabular figures) for all screen titles, section headers, app lists, analytics KPIs, buttons, controls, and bottom nav labels.
   - **Signature Accent (Instrument Serif Italic — used sparingly)**: Reserve **Instrument Serif Italic** strictly for the `onesec` brand wordmark, the full-screen interception ritual prompt & countdown centerpiece, and rare quiet empty-state reflections. Do **not** apply italic serif to regular UI headings or controls.
   - Avoid playful/goofy curves, bubbly illustrations, or emoji-heavy copy. Tone is calm, understated, and intentional.
4. **Layout & Motion**:
   - Generous margins (`24.dp` horizontal screen gutters) and vertical breathing room.
   - Restraint in radius: crisp `2.dp`–`8.dp` architectural corners; hairline `1.dp` borders instead of elevation shadows.
   - Slow, measured animations (400–900ms cubic easing) — never bouncy springs.

---

## 4. Package Architecture

```text
app/src/main/java/com/mattanis/onesec/
├── OneSecApp.kt
├── MainActivity.kt
├── core/
│   ├── analytics/          # Pure-Kotlin analytics aggregation & formatting
│   ├── designsystem/       # Theme, tokens, typography, custom Canvas icons & UI primitives
│   ├── model/              # Pure domain models (GuardedAppConfig, PauseSettings)
│   └── data/               # DataStore preferences, Room SQLite DB, InstalledAppsProvider
├── service/                # AccessibilityService + active session timer & cooldown engine
└── feature/
    ├── home/               # Guard tab (status, guarded apps list, inline delay editor)
    ├── analytics/          # Insights tab (24h/7d KPIs, 7-day chart, peak hours, per-app stats)
    ├── settings/           # Settings tab (protection, default delay, re-check window, system)
    ├── apppicker/          # Search & select installed apps, per-app delay override
    ├── interception/       # Full-screen charcoal breathing/loading InterceptionActivity
    └── onboarding/         # Calm guided permissions setup (Accessibility, Overlay, Battery)
```

Keep domain logic (`core/model`, cooldown/interception state machine) pure Kotlin whenever possible so it is thoroughly unit-testable on the JVM without Robolectric.

---

## 5. Git, Branching & PR Protocol

1. **Never push commits directly to `main`**.
2. **One milestone / cohesive feature per branch**:
   - `chore/<slug>` — tooling, docs, scaffolding, CI
   - `feat/<slug>` — user-facing or core feature slices
   - `fix/<slug>` — bug fixes
   - `refactor/<slug>` — internal structural improvements
3. **Conventional Commits** — keep commits atomic and meaningful:
   - `chore(agents): add AGENTS.md and multi-session handoff ledger`
   - `feat(design-system): add charcoal palette and Instrument Serif typography`
   - `feat(interception): implement cooldown-aware launch detector`
4. **PR & Merge Flow**:
   - Push branch: `git push -u origin <branch>`
   - Open PR with summary + verification notes: `gh pr create --title "..." --body "..."`
   - Merge via merge commit (preserving clean per-feature history) and delete branch: `gh pr merge --merge --delete-branch`
   - Sync local `main`: `git checkout main && git pull --ff-only`

---

## 6. Multi-Session Handoff Protocol

To allow seamless continuation across separate agent sessions:

### Starting a Session
1. Read `AGENTS.md`, `docs/HANDOFF.md`, and `docs/ROADMAP.md`.
2. Run `git status` and `git log -n 5 --oneline` to verify working tree state matches `docs/HANDOFF.md`.
3. Pick up the **Exact Next Task** from `docs/HANDOFF.md` on a fresh feature branch.

### Ending a Session (Mandatory)
Before wrapping up any session, update:
1. [`docs/HANDOFF.md`](docs/HANDOFF.md):
   - Update **Current Snapshot** (date, `main` HEAD commit, last merged PR, build/test status).
   - Append a concise entry to **Session Log** listing branches/PRs merged and key files created.
   - Write an actionable **Exact Next Task** (branch name, concrete acceptance criteria, key files/APIs to implement, gotchas).
2. [`docs/ROADMAP.md`](docs/ROADMAP.md): Check off completed milestones and items.
3. [`docs/DECISIONS.md`](docs/DECISIONS.md): Record any non-obvious technical or product trade-off made during the session.
4. Commit and merge the handoff update cleanly (either as the final commit of the last PR or via a small `docs/handoff-update` PR).
