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

## Phase 2 — Onboarding + chat + core screens (pushed)

- `data/SettingsStore.kt`: DataStore-backed preferences (theme mode, onboarded, provider, key/PAT presence, project).
- `data/MockContent.kt`: scripted story data — sessions, trace steps, logs, diff lines, jobs, terminal output, editor file, preview tasks, console lines.
- `data/ChatEngine.kt`: `ScriptStep` model (Say/Trace/Approval/Blocked/Footnote), approval kinds, the "paginate GET /tasks" story.
- `ui/AppViewModel.kt`: theme + onboarding state over the store.
- `ui/onboarding/OnboardingScreen.kt`: 5 steps (hero, Bionic bootstrap progress, Android permissions, BYOK provider + test connection, GitHub PAT) with animated progress and pager dots.
- `ui/chat/ChatViewModel.kt`: streaming simulation, sequential tool traces, approval gating via channel, reject handling, running counter.
- `ui/chat/ChatScreen.kt`: appbar with agent chip, day divider, user bubble, assistant block with brandmark id, composer (context chip, model chip, mode chip, send).
- `ui/chat/ChatCards.kt`: tool-trace cards (expandable with logs), Tier-2 patch approval with diff view, push consent card, denylist-blocked card, usage footnote.
- `ui/terminal/TerminalScreen.kt`: My sessions / AI tasks segmented views with mock output and job states.
- `ui/preview/PreviewScreen.kt`: light task-board preview card, loopback chips, console block, screenshot-to-AI disabled action.
- `ui/projects/ProjectsScreen.kt`: project list, active badges, new-project FAB with phase dialog.
- `ui/editor/EditorScreen.kt`: file tabs, toolbar, line numbers, mini syntax highlighting, active-line highlight, key strip.
- `ui/settings/SettingsScreen.kt`: appearance theme picker, models (provider, key, test connection), GitHub PAT, security switches, background health with ADB command copy, about.
- `DroidCodeApp.kt` rewritten: onboarding start destination, real screens wired, drawer history from `MockContent`, `MainActivity.kt` now owns `AppViewModel`.
- Removed: `ui/PlaceholderScreens.kt`.

## Phase 3 — Agent runtime (pushed)

- `agent/AgentModels.kt`: protocol types — `AgentSession`, `EngineMode`/`EngineState`/`EngineConnection`, `AgentRequest`, `AgentDecision`, and the `AgentEvent` stream (Phase, Delta, Text, ToolTrace, ApprovalRequest, Blocked, Usage, Rejected, Failed, Done).
- `agent/AgentBackend.kt`: the single seam between the chat UI and any engine — start / send / decide / cancel / stop over StateFlow connection + SharedFlow events.
- `agent/AgentBackends.kt`: backend chooser; starts on the mock, hot-swappable when the engine goes live.
- `agent/MockAgentBackend.kt`: the Phase 2 scripted story (identical timing) delivered as backend events instead of ViewModel orchestration.
- `agent/OpenCodeServerBackend.kt`: real thin client for a local `opencode serve --service` — GET /app probe, POST /session handshake, GET /event SSE loop, POST /session/{id}/message prompts, permission replies, abort; HttpURLConnection + org.json so zero new dependencies; loopback-only host guard enforced in `init`.
- `agent/EngineRuntime.kt` + `agent/EngineSupervisorService.kt`: foreground supervisor (wake lock, MIN-importance notification, 5 s loopback health probe) with the Phase 5 engine launch path (`filesDir/usr/bin/opencode serve --service --port 4096`) already wired; no-op until the Bionic binary ships.
- `ChatViewModel` rewritten as a thin client: renders `AgentEvent`s into the unchanged `ChatUiState`; `ChatScreen` / `ChatCards` untouched.
- Manifest: added INTERNET (needed even for loopback sockets), FOREGROUND_SERVICE, WAKE_LOCK; registered `EngineSupervisorService`; notification strings.

## Phase 4 — Real projects & file IO (pushed)

- `project/FileRepository.kt`: pure file-IO seam — list (dot-dir safe), read/write lines, language guess.
- `project/ProjectStore.kt`: scans `filesDir/workspace` for real projects; first run seeds the demo `task-api` (the exact prototype editor files, now on disk) plus `notes-cli`; computed meta (`Python · main · N files`) replaces the scripted triples; branch stays a static label until the Phase 8 git panel.
- `data/SessionStore.kt`: chat sessions persisted as JSON (`sessions.json`), newest first, reusing the `DcSession` display shape; seeded with the demo row on first run.
- `ui/editor/EditorViewModel.kt`: open buffers per path, dirty tracking, real save; opens the seeded demo files or the project's first real files.
- Wiring: `AppViewModel` now owns ProjectStore + SessionStore (`projectList`, `sessionList`, `addSession`); `MainActivity` builds all three stores; `ChatViewModel` persists one session row per completed run via a callback — and is now created through an explicit `viewModel { }` factory (fixes the Phase 3 default-factory crash: a default-param constructor has no no-arg constructor in bytecode).
- Screens on real data, visuals frozen: Projects rows read the workspace scan; drawer history reads SessionStore; editor tabs/content/active-line/save are real (tap = select line, long-press = inline line editor, Save writes to disk, dirty dots on tabs).
- `MockContent` remains only where its phase hasn't landed yet (terminal, preview, settings, scripted logs).

## Phase 5 (a) — Live supervisor, backend swap & real shell (pushed)

The engine binary itself ships in Phase 5 (b) when the Bionic userspace is
built; this phase makes everything around it live and real:

- `agent/AgentBackends.kt`: the chooser now watches `EngineRuntime.health` via `attach()` — probe online swaps in `OpenCodeServerBackend(port)`, probe drop stops it and falls back to the shared mock. The UI cannot tell the difference; both speak `AgentEvent`.
- `ui/chat/ChatViewModel.kt`: rebinds to `AgentBackends.current` (`flatMapLatest` over the backend flow) instead of binding once; captures engine-reported usage (`"1.2k in · 0.8k out · $0.004"` → usage/cost fields) into persisted sessions, replacing the hardcoded zeros.
- `MainActivity`: starts `EngineSupervisorService` at launch — wake lock, MIN notification, and the 5 s loopback probe now run for real.
- `terminal/ShellSession.kt` + `ui/terminal/TerminalViewModel.kt`: real app-scoped shell over process pipes — `sh -c` with persistent cwd (`cd` handled in-session), Bionic dir prepended to PATH, streamed output blocks, abort + new-session; PTY lands with the engine.
- `ui/terminal/TerminalScreen.kt`: "shell" session is now real (composer-style input row, prompt header, streamed output, exit codes, auto-scroll); scripted "server (demo)" session kept next to it until its phase; AI-tasks tab unchanged.
- `ui/settings/SettingsScreen.kt`: Background health shows the live supervisor state (`Engine online/offline`, probe URL, port); About updated to Phase 5.

## Phase 6 — Project wizard & file tree (pushed)

- `project/ProjectStore.kt`: real mutations — `create(name, template)` / `rename` / `delete` returning `ProjectResult(ok, message)`; kebab-case name validation (`^[a-z0-9][a-z0-9-_]{0,31}$`), duplicate guards, last-project guard, canonical-path guard so every mutation stays inside the workspace.
- `ProjectTemplate`: Empty / Python CLI / FastAPI — real starter files (FastAPI includes app, routes, in-memory store, tests, requirements).
- `project/FileTree.kt`: expandable tree builder — dirs first, dot-dirs skipped, depth-capped, file counter.
- `ui/files/FileTreeViewModel.kt` + `FilesScreen.kt`: the Files browser — new drawer row ("Files · Workspace tree") and `DcRoutes.FILES`; expand/collapse on tap, tap a file opens it in the editor via `EditorViewModel.openFile` (buffers reset on project switch, re-open activates the tab); file-count badge in the appbar.
- `ui/projects/ProjectsScreen.kt`: the FAB now opens the real wizard (name field + template Seg + hint + inline errors, auto-switches active on success); each row gains a `More` actions dialog — set active, rename (with validation surfaced), delete with a confirm step; honest notices dialog for failures; "Coming up" card now points at the Phase 8 git panel.
- `data/SettingsStore.kt`: `setProject` — active project is persisted and drives editor/files/terminal targets.
- `ui/AppViewModel.kt`: `createProject` / `renameProject` / `deleteProject` / `setActiveProject` — deleting the active project switches to the first remaining one first.

## Phase 7 — Real preview & loopback server (pushed)

Android ships no python, so a real uvicorn dev server cannot run on-device
until the Bionic userspace lands (5 b). Phase 7 ships what is fully real
today, with zero new dependencies:

- `preview/LoopbackServer.kt`: a pure-Kotlin HTTP server bound to `127.0.0.1:8123` serving the active project's real files — index.html, assets, directory listings (styled), content-type mapping, request log via callback; canonical-path guard refuses anything outside the project root.
- `ui/preview/PreviewViewModel.kt`: serve / stop lifecycle per active project, real console log (capped at 150 lines), state IDLE/RUNNING/FAILED, cleanup on VM clear and project switch.
- `ui/preview/PreviewScreen.kt`: when running, a real WebView (`AndroidView`) renders `http://127.0.0.1:8123` inside the existing light-card visual; reload button works; the console block streams the server's real log ("GET / → 200 · 412 B", 404s, 403s); idle state keeps the prototype task board with an honest note that static preview runs now and dev servers arrive with Bionic.
- Wiring: `DroidCodeApp` builds `PreviewViewModel` and passes the active project; `usesCleartextTraffic` already allowed the loopback HTTP load.
- Terminal "AI tasks" stays scripted until the engine phase (its runs become real with the engine's tool traces).

## Phase 8 (a) — Real git panel, pure-Kotlin engine (pushed)

- `git/GitObjects.kt`: real git loose-object primitives — SHA-1 hashing (`sha1("blob <len>\0" + content)`), zlib deflate/inflate, object read/write at `.git/objects/<2>/<38>` in stock git's exact format, so repos this app creates are readable by real git.
- `git/GitRepository.kt`: `initAndCommit` / `commitAll` write tree + commit objects and move `refs/heads/<branch>`; reader walks real parent commits for the log, lists branch refs, and computes status as working tree vs HEAD (M / D / ?) by hashing files and flattening the HEAD tree. Staging via `.git/index` is deferred to the engine-era git binary — the phase-8-a commit is whole-tree, stated honestly in the UI.
- Workspace projects are now actual git repositories: `ProjectStore` seeds `task-api` / `notes-cli` with an initial commit and `git init`s every wizard project (`Initial commit — <template>`); editor saves therefore show up as real `M` entries in the panel.
- `ui/git/GitViewModel.kt` + `GitScreen.kt`: the drawer's "Git panel" promotes from Coming-soon to a real Workspace row (`DcRoutes.GIT`) — status rows with M/?/D badges, clean state, branch chips, commit log (sha7 · author · date), commit dialog writing real objects, refresh; honest empty state for non-repos.
- Still open for 8 (b): clone/fetch/push over the network with the GitHub PAT, diffs, staging, packed objects — all via the engine-era git binary.

## Next — Phase 5 (b) & Phase 9

- **5 (b) — Engine binary:** build the Bionic userspace (`opencode` at `filesDir/usr/bin`, static `git` beside it), verify the supervisor launches it and `OpenCodeServerBackend` handshakes end-to-end; terminal gains a true PTY (JNI) and vt100 rendering; the git panel gains clone/push/staging via the real binary.
- **Phase 9 — Remote builds & tools:** GitHub Actions APK workflow (written after all code phases), native tools and MCP servers.
