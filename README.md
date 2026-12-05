<div align="center">
  <img src="icon.svg" alt="onesec logo" width="84" height="84" />
  <h1><em>onesec</em></h1>
  <p><strong>A quiet, minimalist Android app that places a deliberate pause between impulse and mindless scrolling.</strong></p>
  <p>
    Native Kotlin &middot; Jetpack Compose &middot; Android 8.0+ (API 26+) &middot; 100% Local &amp; Private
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

## Key Features

- **Editorial Pause Ritual**: Intercepts launches of guarded apps with a calm charcoal liquid-fill or ink-draw `onesec` screen before offering a deliberate **Leave** or **Continue** choice.
- **Session Re-check & Re-open Grace**: Optional periodic mid-session check-ins (`1m`–`15m`) while scrolling continuously, plus a configurable re-open grace interval (`Always`, `15s`–`1m`) so quick app switches never feel annoying.
- **App-Blocking Limit Groups**: Create named groups with **hourly** or **daily** time budgets—shared across the group or enforced per app—with instant mid-scroll blocking.
- **30-Second Anti-Bypass Cooldown**: Removing a guarded app, shortening its delay, or editing, pausing, or deleting a limit group requires waiting through a 30-second countdown.
- **Local-First Insights**: On-device Room SQLite analytics tracking Guard attempts, walk-away rate, estimated focus saved, phone screen time, and daily unlocks across Day, Week, Month, and All-time Average views.
- **Live Status Notification**: Silent persistent notification powered by Android's native chronometer—counting up today's phone screen time in real time and switching to a live countdown whenever a limited app is open.

---

## Design Ethos

- **Charcoal & Alabaster**: `#101010` obsidian canvas, `#171717` charcoal surfaces, `1dp` hairline borders (`#2B2B28`), warm alabaster ink (`#EDEAE4`), and sparse warm champagne accents (`#C8B898`).
- **Editorial Typography**: *Instrument Serif Italic* reserved strictly for the `onesec` wordmark, ritual screens, and countdowns, paired with *Inter* (tabular numerals) for everyday UI clarity.
- **Zero Naked Material 3**: Every component, icon, chart, and wheel picker is hand-crafted directly on `androidx.compose.foundation`.

---

## Development

### Prerequisites
- **JDK 21** (`/usr/lib/jvm/java-21-openjdk`)
- **Android SDK** (`compileSdk 36`, `targetSdk 35`, `minSdk 26`)

### Build & Test
```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME=/home/matt-anis/Android/Sdk

./gradlew testDebugUnitTest
./gradlew assembleDebug
```

---

## Project Governance & Docs

- [`AGENTS.md`](AGENTS.md) — Architecture, design rules, toolchain, git/PR workflow, and session handoff protocol
- [`docs/HANDOFF.md`](docs/HANDOFF.md) — Live session-to-session relay ledger
- [`docs/ROADMAP.md`](docs/ROADMAP.md) — Feature milestones and branch plan
- [`docs/DECISIONS.md`](docs/DECISIONS.md) — Architecture Decision Records
