# DroidCode

An AI coding IDE for Android — a chat-first coding agent on top of a private Linux workspace, built natively with Kotlin + Jetpack Compose.

**Package:** `com.droidc` — exactly 10 characters, byte-length parity with `com.termux`. This is the method proven by [Yhoanes/opencode-android](https://github.com/Yhoanes/opencode-android): prebuilt Bionic userspace binaries can ship with a fixed-path prefix swap instead of a full package rebuild, and the agent runs as a local server (`opencode serve --service` style) that the UI talks to over loopback — no PRoot, no glibc shim, no Termux fork.

## Status

UI foundation and core surfaces are implemented against the approved prototype. The agent is mock-scripted until Phase 3 wires the real server backend. The GitHub Actions build workflow is written in the final phase, after all code phases land.

## Phases

| # | Phase | Status |
|---|---|---|
| 1 | Foundation: Gradle skeleton, design system, app shell | Done |
| 2 | Onboarding, chat agent UX, core screens (mock backend) | Done |
| 3 | Agent runtime: backend interface + OpenCode server client (SSE) | Next |
| 4 | Real editor (sora-editor) + file explorer | Planned |
| 5 | Linux runtime: Bionic bootstrap, PTY sessions, headless tasks | Planned |
| 6 | Project wizard + real filesystem | Planned |
| 7 | Preview WebView + console + screenshot-to-AI | Planned |
| 8 | Git panel + GitHub hub | Planned |
| 9 | Remote builds (Actions) + tools/MCP manager | Planned |
| 10 | Polish, states gallery, CI workflow, signed release | Planned |

See [PHASES.md](PHASES.md) for the detailed build log and locked decisions.

## Stack

AGP 8.13.2 · Kotlin 2.3.0 · Compose BOM 2026.12.00 · compileSdk 36 · min/targetSdk 28 (sideload distribution; API 29+ forbids `execve()` inside app home, so 28 is permanent) · JDK 17 · Gradle 8.13.
