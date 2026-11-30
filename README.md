# onesec

A quiet, minimalist Android app that places a deliberate pause between impulse and opening distracting apps.

Select installed apps to guard, choose a wait duration (globally or per app), and let a calm charcoal breathing screen interrupt automatic scrolling before you decide whether to continue or walk away.

---

## Design Ethos

- **Charcoal & Alabaster**: `#101010` obsidian canvas, `#171717` charcoal surfaces, `1dp` hairline borders, warm `#EDEAE4` ink.
- **Editorial Typography**: *Instrument Serif Italic* for display and pause rituals paired with *Inter* for clean UI copy.
- **Zero Default Material Chrome**: Hand-crafted Compose primitives focused on whitespace, restraint, and clarity.

---

## Development

### Prerequisites
- **JDK 21** (`/usr/lib/jvm/java-21-openjdk`)
- **Android SDK** (`compileSdk 36`, `minSdk 26`)

### Build & Test
```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME=/home/matt-anis/Android/Sdk

./gradlew testDebugUnitTest
./gradlew assembleDebug
```

---

## Project Governance & Agent Handoff

- [`AGENTS.md`](AGENTS.md) — Architecture, design rules, toolchain, git/PR workflow, and session handoff protocol
- [`docs/HANDOFF.md`](docs/HANDOFF.md) — Live session-to-session relay ledger
- [`docs/ROADMAP.md`](docs/ROADMAP.md) — Feature milestones and branch plan
- [`docs/DECISIONS.md`](docs/DECISIONS.md) — Architecture Decision Records
