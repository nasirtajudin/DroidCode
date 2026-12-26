# DroidCode — build log & roadmap

Living document, updated at the end of every pushed phase so the next writing session continues exactly where this one stopped.

## Locked decisions

- **Name:** DroidCode (the "Forge" demo branding is retired).
- **applicationId:** `com.droidc` — 10 characters, byte-length parity with `com.termux` (Yhoanes' prefix-swap method from opencode-android).
- **UI:** native Jetpack Compose mirroring the approved HTML prototype: palette bg `#0E1010`, surface `#191B19`, raised `#222421`, line `#343733`, ink `#F3F4F1`, sub `#A8ADA7`, dim `#818780`, accent `#A8BCFF`, primary `#B9C8FF`, on-primary `#141E3A`, bluewash `#232C43`, green `#A0D9B3`, amber `#EBC384`, red `#FFAAA6`, violet `#C0B4FF`, code `#101311`; radii 8/13/19/27 + pills; 12sp mono; light variant `#F2F3EF` family; AMOLED variant black.
- **Navigation (user requirement):** bottom nav = Chat · Terminal · Preview · Menu. Projects / Editor / Settings live in the menu drawer as two-line rows, together with chat history.
- **Agent method adopted from opencode-android:** local agent server on loopback + UI as a thin client over SSE/WS; foreground-service process supervisor; Bionic userspace (no PRoot / glibc shim / Termux fork); 10-char package prefix trick.
- **Distribution:** GitHub Releases / sideload; `targetSdk` stays 28; `minSdk` 28 (Android 9+).
- **Stack:** AGP 8.13.2, Kotlin 2.3.0, Compose BOM 2026.12.00, compileSdk 36, JDK 17, Gradle 8.13.
- **No CI workflow yet** — it is written in the final phase after all code phases are pushed.

## Phase 1 — Foundation & design system (pushed)

- Gradle skeleton: `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `.gitignore`.
- App module: `app/build.gradle.kts` (applicationId `com.droidc`), manifest (cleartext allowed for loopback preview later), `proguard-rules.pro`.
- Resources: strings, `Theme.DroidCode`, adaptive launcher icon with the Forge brandmark vector.
- `core/design/`: `Color.kt` (dark/light/amoled palettes + `color-mix` helpers), `Type.kt`, `Shape.kt` (radii + dim tokens), `Theme.kt` (`ThemeMode` SYSTEM/DARK/LIGHT/AMOLED), `DcIcons.kt` (40 stroke icons ported verbatim from the prototype), `Components.kt` (DcButton/IconButton/Chip/Badge/Spinner/Card/Tile/BrandMark/Row/SectionLabel/Field/SwitchRow/ProgressBar/Empty/AppBar/Seg/Code/Fab).
- Shell: `MainActivity.kt` (edge-to-edge), `DroidCodeApp.kt` (bottom nav + drawer + NavHost), `ui/nav/DcDestinations.kt`, `ui/PlaceholderScreens.kt`.

## Next — Phase 3: Agent runtime

- `agent/AgentBackend` interface: sessions, send(prompt, context), event stream (message deltas, tool calls, approval requests), approvals, cancellation.
- `agent/OpenCodeServerBackend`: client for a local `opencode serve --service` engine (pair handshake, SSE events, loopback-only, cookie session) — the adopted Yhoanes method.
- `agent/MockAgentBackend`: the Phase 2 scripted story refactored behind the same interface so the demo keeps working without the engine.
- Foreground service scaffolding (`EngineSupervisorService`) to host the engine process with wake lock — ground for Phase 5's Bionic runtime.
