# Project Guide: 叙界 / NovelGameWithAI

AI-driven text RPG platform. Kotlin Multiplatform + Compose Multiplatform targets:
Windows desktop (JVM/Skia), Android, Web (wasmJs/CanvasKit). No Electron/WebView.

## Commands

```bash
gradle :composeApp:run                  # desktop dev
gradle :composeApp:desktopTest          # common unit tests
gradle :composeApp:assembleDebug        # Android APK
gradle :composeApp:wasmJsBrowserDistribution  # web dist
gradle :composeApp:createDistributable  # desktop app image (needs WiX)
```

Use installed Gradle 8.14.5 with JDK 17 (`JAVA_HOME`). Wrapper uses Tencent mirror.
Android SDK is in `local.properties`. npm uses npmmirror; JS toolchain uses system npm
(`kotlin.js.yarn=false`, `kotlin.js.nodejs.download=false`).

Windows packaging requires WiX 3. If GitHub download fails, set `WIX_PATH` to a local
WiX 3 directory and pass `-Pcompose.desktop.application.downloadWix=false`.
Wasm build needs Binaryen; root build.gradle.kts points its download at `ghfast.top`.

## Architecture invariants

- **AI returns compact JSON only**; UI panels are rendered locally. Do not make the AI
  output LaTeX/Markdown panels. Protocol fields: t,s,n,o,d,i,r,c,p,x,m,f,g,e.
- **GameEngine is the only writer of state.** AI responses carry deltas; `GameState` is
  authoritative. Keep clamping, item parsing, condition transitions, and death checks
  inside `GameEngine`.
- **Prompt prefix must stay stable.** System prompt is static per save; dynamic state
  goes in the final user message. History is compact player action + raw JSON.
- **Token economy:** keep `rules` short; put detailed lore in keyword-triggered `lore`.
  Context is last N turns + summary + memories. Character creation/opening are local.
- **World packs are data.** New genres should not require client code changes.
- **Sealed packs stay ciphertext.** `PackSeal` (ChaCha20 + HMAC-SHA256) encrypts exported
  packs; repository, cloud sync and full-data export must keep the raw envelope, never
  re-serialize a decrypted pack to disk or cloud. Decrypt in memory only and mark
  `WorldPack.sealed` so edit/plaintext export paths are blocked. This is client-side
  obfuscation, not DRM; document that limitation.
- **AI provider selection is per save.** `SaveGame.providerId` overrides
  `AppSettings.activeProviderId`; blank follows the default. Changing it mid-save must
  warn about lost prefix cache and higher uncached input cost. Provider configs are listed
  one by one and edited on a detail page, not expanded all at once.
- **Narrative length is per save.** `SaveGame.narrativeLength` feeds the static system
  prompt (`n` sentence/char limit), not the dynamic tail; changing it must warn that the
  prefix cache is rebuilt. New saves default from `AppSettings.defaultNarrativeLength`.
- **Mainlines and deviation are pack data.** `WorldPack.mainlines` (optional, capped at 5
  in prompt), `mainlineDeviation`, and `sublineDeviation` shape AI pacing; NPC
  `personality/background/storyline/deviation` keep supporting characters consistent.
  Deviation 0–100: ≤20 strict, ≤50 moderate, ≤80 loose, >80 free. Keep these in the static
  system prompt, not the dynamic tail.
- **Characters are local state.** `GameState.npcs` tracks met/firstSeen/lastSeen/manual in
  addition to role/location/attitude/note/alive. `k`, relations, and narrative mentions
  mark characters met; the 人物 page can also manually add/remove entries. Never rely on
  the AI to resend the full roster.
- **Token accounting is per-turn and cumulative.** Keep provider cache parsing in the AI
  clients (`cachedTokens`, `cacheInputTokens`); store both on `GameTurn` and aggregate into
  `SaveGame.usage`. Never estimate cache hits when the provider omits them.
- **Appearance is settings-driven.** `themeMode` (system/light/dark), `themeStyle`
  (world/neon/jade/paper/minimal), `fontFamilyId`, `fontSize` all flow through
  `RealmTheme`; screens must read colors from `LocalPalette`, not hardcode them.
- **Platform UI stays in expect/actual.** Safe insets, system-bar icon appearance and
  back handling live in `core/util/PlatformUi.kt`; commonMain gets no Android APIs.
- **HTTP on desktop/Android is OkHttp.** `HttpURLConnection` cannot send WebDAV MKCOL;
  keep `JvmHttp` on OkHttp and cover new methods with MockWebServer tests.
- **User settings sync without secrets.** `AppSettings.forSync()` strips API keys,
  custom auth headers and cloud credentials; `mergeFromSync()` keeps local secrets.
  Never upload raw `settings.json`.
- **Log through AppLog.** Record navigation, storage mutations, AI latency/usage and
  failures; never log API keys or full request bodies. `AppLog` redacts secrets and
  persists to `logs/app.log`.
- **Density and font scale share LocalDensity.** `RealmTheme` scales dp with `uiScale`
  and sp with `fontSize`; don't reintroduce fixed typography scaling.
- **Version comes from BuildInfo.kt.** Format `major.minor.patch(YYYYMMDDNN)`, e.g.
  `0.8.0(2026121501)`. Keep Android versionName/versionCode, desktop packageVersion,
  logs, About and `release/Xujie-<version>-<build>-*` artifact names in sync.
- **Quests, NPC runtime state, timeline and place discovery live in GameState.** AI only
  sends deltas via q/k/z; GameEngine merges, caps and persists. Never let the AI rewrite
  the full list.
- **History must include player actions.** PromptBuilder alternates user action and
  assistant raw JSON for recent turns; omitting user turns breaks continuity.
- **Keep cacheable prefixes stable.** System prompt is static; prewarm uses the same
  prompt. Cap quests/NPCs/timeline/lore; Anthropic system uses `cache_control`.
- **Updates come from GitHub Releases.** `UpdateService` filters stable/beta, compares
  semver + build code, and optionally prefixes API/page/asset URLs with an accelerator.
  Release assets must keep platform names: `*android*.apk`, `*windows*.zip`, `*web*.zip`.
  In-app install is injected via `AppEnv.installUpdate`: Android downloads APK and opens
  the system installer (FileProvider + REQUEST_INSTALL_PACKAGES); Windows downloads ZIP,
  extracts, and launches a PowerShell replace/restart helper; Web can only download.
- **Charts are local data.** AI emits `h` chart objects only; `ui/components/Charts.kt`
  draws bar/line/pie/progress with Skia. Never let the model output Markdown tables or
  HTML for charts.
- **Terms gate.** `AppSettings.acceptedTermsVersion` must match `Terms.VERSION` before
  the app is usable; bump `Terms.VERSION` only when the terms change. Agreement persists,
  disagreement calls `AppEnv.exitApp`.

## Layout

```
commonMain:
  core/model      WorldPack, GameState, SaveGame, AppSettings
  core/engine     GameEngine
  core/ai         PromptBuilder, ResponseParser, OpenAI/Anthropic/Gemini clients
  core/storage    LocalStore, GameRepository
  core/sync       WebDAV, S3 SigV4, SyncService, SHA-256
  core/util       PlatformUi, CrashHandler, time/JSON helpers
  app/            AppController, GameSession, AppLog
  ui/             all Compose UI, world-pack theme, icons
  data/           bundled world packs (also mirrored in worldpacks/)
jvmMain:          FileStore, JvmHttp (desktop+Android)
desktopMain:      main.kt
androidMain:      MainActivity, manifest, res
wasmJsMain:       main.kt, IndexedDb (IdbStore), fetch (WasmHttp), index.html
commonTest:       parser/engine/crypto/pack tests
```

## Testing / verification

- `desktopTest` (38 tests) covers parser, engine clamps/death/items, quests/NPCs/places/
  timeline, SHA-256 vectors, pack validity, WebDAV auto-MKCOL, OkHttp MKCOL/SSE,
  settings-sync and logging redaction, update selection, cache-usage parsing, sealed-pack
  round-trip/tamper rejection, narrative-length prompts, mainline/deviation prompts, and
  character-met tracking.
- Web needs a local HTTP server with `.wasm` MIME; CORS is required for AI APIs.
- Chinese fonts are Noto Sans SC and Noto Serif SC subsets in `composeResources/font/`;
  keep the OFL license files.

## Gotchas

- Do not use JVM-only APIs (`String.format`, `runBlocking`, `java.*`) in commonMain.
- `wasmJs` StringBuilder uses `deleteRange`, not `delete`.
- `@JsFun` lives in `kotlin` package for Wasm (not `kotlin.js`).
- Custom source set `jvmMain` is shared by Android/desktop; Kotlin's default hierarchy
  warning is expected.
- The web client stores saves in IndexedDB; clearing site data deletes them.
- Android is edge-to-edge; apply `platformSafeInsets()` at the root and resolve system-bar
  icon contrast from the actual (post-theme-mode) dark value. Back is handled by
  `PlatformBackHandler`, and `enableOnBackInvokedCallback` must stay in the manifest.
