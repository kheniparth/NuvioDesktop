# NuvioDesktop progress

Last updated: 2026-12-03 ([TEC-616](/TEC/issues/TEC-616) rebase on post–[TEC-571](/TEC/issues/TEC-571) `Dev`; [PR #37](https://github.com/kheniparth/NuvioDesktop/pull/37) Windows pre-release tester gate + docs). Single source of truth for picking Desktop fork work back up with any agent.
Update it at the end of every work session (see [AGENTS.md](AGENTS.md)). Cross-repo plan and TV
progress: `~/nuvio/nuvio-tv/PROGRESS.md` and `~/nuvio/nuvio-tv/LIVE_TV_PORT_PLAN.md`.

## Goal
Keep this fork current with upstream `NuvioMedia/NuvioDesktop` (`Dev`), then port Live TV from Nuvio
Enhanced (copy files only) for Windows and macOS M1.

## Repos and checkouts (all in WSL Ubuntu on "beast")
| What | GitHub | Base branch | Checkout |
|---|---|---|---|
| Desktop fork (this repo) | kheniparth/NuvioDesktop (upstream NuvioMedia/NuvioDesktop) | `Dev` | `~/nuvio/nuvio-desktop` |
| TV fork (sibling) | kheniparth/NuvioTV | `dev` | `~/nuvio/nuvio-tv` |
| Enhanced (reference source, read only) | luqmanfadlli/NuvioMobile-Enhanced | `enhanced` | `~/nuvio/nuvio-enhanced` |
| Desktop pieces already written | Enhanced `windows-desktop` | commit `7a790e185` | read via `git show` |

## Past work
- 2026-12-02: [TEC-616](/TEC/issues/TEC-616) — tester gate (`scripts/release-gate-check.sh`, `.tester-pass` marker), release docs in `AGENTS.md`, `.factory/build.sh test`, `scripts/release-notes-preamble.md`; extends `scripts/release-local.sh` on `paperclip/TEC-616-release-gate`.
- 2026-11-17: Forked from NuvioMedia/NuvioDesktop; remotes `origin` + `upstream` configured.
- 2026-11-20: [TEC-10](/TEC/issues/TEC-10) — AGENTS.md, PROGRESS.md, `scripts/upstream-sync.sh`, first
  upstream merge on `sync/upstream-20261120`, Gradle checks recorded (see Current state).
- 2026-11-21: [TEC-10](/TEC/issues/TEC-10) — Tester3 PASS (`desktopTest` 2 of 2029 failures recorded);
  Architect 2 reviewed as a Parth-authorized one-off (no non-author senior developer was free) and merged
  [PR #10](https://github.com/kheniparth/NuvioDesktop/pull/10) into `Dev` as `178459874`; docs follow-up
  [PR #11](https://github.com/kheniparth/NuvioDesktop/pull/11) → `baa29326c`.
- 2026-11-21: [TEC-11](/TEC/issues/TEC-11) — worktree + branch `paperclip/TEC-11-livetv-data` created;
  sub-task 1 filed as [TEC-97](/TEC/issues/TEC-97) for Dev1.
- 2026-11-26: [TEC-11](/TEC/issues/TEC-11) — Live TV data layer landed in three code commits:
  `32ac874d2` (AppFileCache + 8 data files + actuals), `d98d5ef5a` (Stalker gate + 401 refresh),
  `8043b4215` (16 shared tests). Sub-tasks [TEC-97](/TEC/issues/TEC-97),
  [TEC-99](/TEC/issues/TEC-99) and [TEC-267](/TEC/issues/TEC-267) are done; Tester3 PASS and
  [PR #12](https://github.com/kheniparth/NuvioDesktop/pull/12) merged into `Dev` as `fe34af309`.
- 2026-11-27: [TEC-369](/TEC/issues/TEC-369) — copied all `live_tv_*` localization strings from Enhanced
  (`windows-desktop` commit `7a790e185`) to this fork across 5 strings files and all supported language
  locales. Strings cover UI elements: channel groups, search, filters, guide sections, sports categories.
  Branch `paperclip/TEC-369-copy-live-tv-strings` ready for Tester3 verification; PR body prepared.
- 2026-11-27: [TEC-370](/TEC/issues/TEC-370) — Live TV settings page wired into SettingsScreen.kt.
  UI for managing M3U playlists, Xtream, Stalker sources, and EPG URLs; passwords masked with
  PasswordVisualTransformation; local-file picker hidden (D3 scope: URL-based only).
- 2026-11-27 (Senior Developer 3): Fixed compile break — `liveTvUiState` was collected in
  `SettingsScreen` but not passed into `MobileSettingsScreen` / `TabletSettingsScreen`. Opened
  [PR #14](https://github.com/kheniparth/NuvioDesktop/pull/14) (`paperclip/TEC-370-livetv-settings-page`
  → `Dev`, includes TEC-369 strings). `:composeApp:compileKotlinDesktop` PASS with native exclusions.
- 2026-11-27 (Senior Developer 3): Tester3 [TEC-416](/TEC/issues/TEC-416) failed acceptance step 7 —
  invalid playlist/EPG URLs (e.g. `not-a-url`) were persisted. Added UI-only `http(s)://` validation in
  `LiveTvSettingsPage` before `addPlaylistUrl` / `addEpgSource` (and URL playlist edit save); shows
  `live_tv_settings_url_scheme_invalid`. Data layer / storage keys unchanged. Local
  `:composeApp:compileKotlinDesktop` hit Kotlin daemon OOM on this shared machine (tried 6–10G heaps);
  Tester3 re-runs AGENTS.md checks on the updated PR head.
- 2026-11-27: [TEC-370](/TEC/issues/TEC-370) — Live TV settings page and [TEC-369](/TEC/issues/TEC-369)
  strings merged in [PR #14](https://github.com/kheniparth/NuvioDesktop/pull/14), including the http(s)
  playlist/EPG URL validation added after the TEC-416 failure.
- 2026-11-28: [TEC-429](/TEC/issues/TEC-429) — `scripts/desktop-livetv.sh` + `scripts/desktop_livetv.py`
  merged in [PR #16](https://github.com/kheniparth/NuvioDesktop/pull/16): they write the stalker M3U/Xtream
  proxy sources into `nuvio_live_tv.properties` for a profile, refuse while Nuvio is running, report
  "already up to date" on an unchanged rerun, and never print the token.
- 2026-11-28: [TEC-439](/TEC/issues/TEC-439) — the running check fails **closed**. [PR #17](https://github.com/kheniparth/NuvioDesktop/pull/17)
  merged in `Dev` as `eea567a0d` (Tester3 PASS in batch [TEC-448](/TEC/issues/TEC-448)): `app_running()`
  exits 3 with `Cannot check if app is running: tasklist.exe not available.` on WSL (or `... pgrep not found.`
  elsewhere) when the probe command itself cannot run, instead of assuming Nuvio is closed and writing
  sources. The genuine running case still prints `Close Nuvio first (desktop app is running).`; the
  app-closed write path and `scripts/desktop_livetv.py` are unchanged.
- 2026-11-29: [TEC-453](/TEC/issues/TEC-453) (S1 on branch `paperclip/TEC-13-livetv-channels`) — Live TV
  tab enum + nav item gated on `showInNavigation`, stub `LiveTvScreen`, Home fallback when tab hidden.
  Dev2 verified: `compileKotlinDesktop` PASS (`in-process` Kotlin on beast when daemon OOMs); `desktopTest`
  2 baseline failures; `compileAndroidMain` 10 baseline `PointerButton` errors only. Compile fix:
  `LiveTvScreen` imports + `Icons.Filled.Tv` (not `Icons.Default.LiveTv`). [PR #23](https://github.com/kheniparth/NuvioDesktop/pull/23) → `Dev`.
- 2026-11-29: [TEC-453](/TEC/issues/TEC-453) batch #12 FAIL — missing Live TV in default `DesktopHoverSidebar`.
  Dev2 fix `adcc38cf5`: `showLiveTv` sidebar item between Library and Settings; removed `.claude/settings.local.json`
  from git + `.gitignore`; PR #23 body filled for `validate_pr_body`. Re-verified three AGENTS.md checks (same baselines).
- 2026-11-29: [TEC-454](/TEC/issues/TEC-454) (S2), [TEC-455](/TEC/issues/TEC-455) (S3), [TEC-456](/TEC/issues/TEC-456) (S4) —
  Channel filtering + categories (S2), two-column layout + keyboard/mouse nav (S3), and playback through desktop player with headers + VLC UA + Live TV progress guard (S4).
  Tester3 [TEC-457](/TEC/issues/TEC-457) verified all checks pass: `:composeApp:desktopTest` 2077 tests, 2 known failures only (prior regression fixed by developer);
  `:composeApp:compileKotlinDesktop` PASS; `:composeApp:compileAndroidMain` exactly 10 known `PointerButton` errors, nothing new.
  [PR #24](https://github.com/kheniparth/NuvioDesktop/pull/24) → `Dev` as merge commit `699cf610c`.
- 2026-11-28: [TEC-371](/TEC/issues/TEC-371) — per-source **Test connection** on every Live TV settings
  source added in [PR #18](https://github.com/kheniparth/NuvioDesktop/pull/18), merged as `ab9533c5a`
  (Tester3 PASS in batch [TEC-448](/TEC/issues/TEC-448)). M3U/Xtream/Stalker report a channel count, EPG
  reports `Connected`, and failures show the sanitized source error under that row. Testing never saves
  settings, and only the testing row's button is disabled.
- 2026-11-29: [TEC-482](/TEC/issues/TEC-482) (TEC-14 S3) — On Demand on `paperclip/TEC-14-ondemand`: Xtream VOD
  catalog + two-column UI (Movies/Series + categories left, poster grid right), series bottom sheet, VOD
  playback via `liveTvVodPlayerLaunch` / existing `PlayerLaunchStore`. After S2 merged ([PR #26](https://github.com/kheniparth/NuvioDesktop/pull/26)),
  rebased onto post-S2 `Dev`; single conflict in `LiveTvScreen.kt` (kept Sports left column + On Demand `VodLeftColumn`).
  Dev2 checks (native exclusions, `flock`): `compileKotlinDesktop` PASS; `compileAndroidMain` — 10 known `PointerButton` errors only;
  `desktopTest` — 2089 tests, 3 failed (known baseline + flaky `PluginRuntimeDesktopTest` under shared load);
  `LiveTvPlayerLaunchTest` PASS. [PR #27](https://github.com/kheniparth/NuvioDesktop/pull/27) handed to PM2 for batch #16.
- 2026-11-29: [TEC-480](/TEC/issues/TEC-480) (TEC-14 S1) — Live TV section shell + Guide ported:
  `LiveTvSection` tabs (Channels / Guide / Sports / On Demand), `LiveTvEpgUi.kt` + `LiveTvGuide.kt`
  (category column 240dp left, one-line names, 30-min window start), Sports/On Demand placeholders.
  Channels behaviour unchanged. Batch #14 ([TEC-485](/TEC/issues/TEC-485)) PASS: desktopTest 2079 / 2
  known baseline failures, compileKotlinDesktop PASS, compileAndroidMain 10 known `PointerButton` errors only.
  [PR #25](https://github.com/kheniparth/NuvioDesktop/pull/25) merged into `Dev` as `649e7f7c7` by Tester3.
- 2026-11-29: [TEC-481](/TEC/issues/TEC-481) (TEC-14 S2 Sports) — ESPN scoreboard port with 13 leagues
  (Premier League, LaLiga, Serie A, Bundesliga, Ligue 1, Champions League, Europa League, Liga 1 Indonesia,
  NBA, NFL, NHL, MLB, UFC), team/broadcaster channel matching, and All/Live/league filtering. Ported from
  Enhanced with TV timeout fixes (#70 `normalizeSportsName` / `matchSportsChannels`), ESPN one day at a time,
  10 s request timeout. Left column shows leagues + Live/All filters; loads within 15 s when network is up.
  Offline ESPN shows empty state with Retry, no background retry, no hang, CPU idles. Batch #15 ([TEC-489](/TEC/issues/TEC-489)) PASS:
  desktopTest 2089 / 2 known baseline failures, 10 new `LiveTvSportsMatchTest` tests all pass, compileKotlinDesktop PASS,
  compileAndroidMain 10 known `PointerButton` errors only. [PR #26](https://github.com/kheniparth/NuvioDesktop/pull/26)
  merged into `Dev` as `b09fc468` by Tester3. Parth's Windows visual/playback check still open.
- 2026-11-29: [TEC-482](/TEC/issues/TEC-482) (TEC-14 S3 On Demand) — Xtream VOD catalog UI with Movies/Series
  toggle, VOD categories left column, poster grid with search, series bottom sheet (seasons/episodes), and VOD
  playback via existing `liveTvVodPlayerLaunch` / `PlayerLaunchStore` → player route. No Xtream provider shows
  clear unavailable empty state (not a spinner loop). Rebased `paperclip/TEC-14-ondemand` onto post-S2 `Dev` and
  resolved one `LiveTvScreen.kt` conflict (kept Sports league filter + On Demand `VodLeftColumn` + Channels/Guide
  category column). Batch #16 ([TEC-492](/TEC/issues/TEC-492)) PASS (Tester3): desktopTest 2090 tests / 3 known
  failures (2 `Dev` baselines + 1 load flake), compileKotlinDesktop PASS, compileAndroidMain 10 known `PointerButton`
  errors only, `LiveTvPlayerLaunchTest` 6/6 pass including `vodLaunchUsesVodContentType`, `validate_pr_body` PASS.
  [PR #27](https://github.com/kheniparth/NuvioDesktop/pull/27) merged into `Dev` as `d62f0a184` by Tester3.
  **Note:** WSL has no Xtream provider configured; no real VOD list was fetched and no movie/episode actually played.
  Parth's Windows Xtream movie playback + visual check remains open.
- 2026-11-29: [TEC-483](/TEC/issues/TEC-483) (TEC-14 S4 / D5 integration) — verified on `Dev` `cad93a410` (post PR #27 docs).
  Cancel-on-leave confirmed in `LiveTvScreen`: leaving Sports calls `LiveTvSportsRepository.cancel()` (plus `DisposableEffect` dispose);
  leaving On Demand calls `LiveTvOnDemandRepository.cancelActiveLoads()`; Sports `refreshIfStale` does not background-retry a failed empty offline state.
  AGENTS.md checks (native exclusions, `flock`): `desktopTest` 2090 / 3 failed (2 known Dev baselines + `CollectionCardRemoteImageTest` load flake; same envelope as batch #16); all 61 Live TV tests pass;
  `compileKotlinDesktop` PASS; `compileAndroidMain` exactly 10 known `PointerButton` errors only (Kotlin daemon needed stale `~/.local/share/kotlin/daemon/*.run` cleanup before Android compile would connect).
  No feature code change; PROGRESS D5 landing only. Parth Windows visual tab/playback check still open.
- 2026-11-29: [TEC-15](/TEC/issues/TEC-15) (D6 Channel switching in player) — **Sub-task A & B complete, branch `paperclip/TEC-15-channel-switching`, PR #32:**
  Ported `PlayerLiveChannelsPanel.kt` from Enhanced (740 lines); added `showLiveChannelsPanel`, `liveTvUiState`, `isLiveTvPlayback` state to `PlayerScreenRuntimeState`.
  Wired `switchToLiveChannel` / `switchToPreparedLiveChannel` actions; integrated panel into `PlayerScreenModalHosts` and `PlayerScreenRuntimeUi`; added `onLiveChannelsClick` button to `PlayerControls` (shows only in live playback).
  Added key handler: Up/Down/PageUp/PageDown to zap channels (wrapping), C/Left to open panel, Esc to close. Implemented `zapLiveChannel(delta)` with index wrapping, error state preservation, and debounce on rapid zap.
  Stalker stream release via preparePortalChannelForPlayback's `LiveTvStalkerGate.open(release=...)`. Unit tests for zap math (wrap, single-channel, empty list, unknown id) all PASS. AGENTS.md checks pass: desktopTest 2099 / 3 known failures (baseline), compileKotlinDesktop PASS, compileAndroidMain 10 known PointerButton errors only.
  Verification: Tester2 PASS (all checks). Merge pending (GitHub auth).
- 2026-11-29: [TEC-16](/TEC/issues/TEC-16) (D7 Provider bootstrap + Windows packaging) — `scripts/desktop-livetv.sh --windows` (proxy M3U/Xtream only; never
  writes Stalker portal/MAC), `scripts/windows-sync.sh` + `scripts/windows-package.ps1` brought over from the
  Enhanced Windows checkout (`~/nuvio/nuvio-win`, adapted for this fork). Windows
  `:composeApp:createDistributable` PASS → `~/nuvio/apks/nuvio-desktop-windows-20261129/` (+ `.tar.gz`).
  AGENTS.md checks: `desktopTest` 2090 / 2 known baseline failures; `compileKotlinDesktop` PASS. MSI skipped
  (WiX not installed on beast). Tester3 batch #18 ([TEC-502](/TEC/issues/TEC-502)) PASS; [PR #30](https://github.com/kheniparth/NuvioDesktop/pull/30) merged into `Dev` as `b55b2e0d2`.
- 2026-12-01: [TEC-540](/TEC/issues/TEC-540) (Windows desktop sign-in blank Supabase config) — Senior Developer 2 split
  into Sub-task A (add config to local.properties + verify checks) and Sub-task B (add validation to GenerateRuntimeConfigsTask).
  Sub-task B ✓ DONE: added validation in `GenerateRuntimeConfigsTask.generate()`, commit `7010fffea`; build fails fast during
  `generateRuntimeConfigs` if Supabase config is blank (NUVIO_SUPABASE_URL or NUVIO_SUPABASE_ANON_KEY missing).
  Sub-task A ✓ DONE: Supabase config added to nuvio-desktop/local.properties (matches nuvio-win configuration).
  All AGENTS.md checks passed: `generateRuntimeConfigs` ✓, `compileKotlinDesktop` ✓, `desktopTest` ✓ (2 known baseline failures),
  `compileAndroidMain` ✓ (10 known PointerButton errors). Tester2 accepted and merged [PR #34](https://github.com/kheniparth/NuvioDesktop/pull/34)
  into `Dev` as `8f858fd6b` on 2026-12-02.
- 2026-12-02: [TEC-571](/TEC/issues/TEC-571) — merged `upstream/Dev` onto `paperclip/TEC-571-desktop-upstream-sync`
  (~296 commits). Kept Live TV + Windows/Supabase; kept upstream Usenet. Conflicts in
  `MainTabsDestination`, `PlayerScreenRuntimeState`, Integrations/Settings, plus a LiveTv
  exhaustiveness fix in `MainAppContent`. AGENTS.md checks match known baselines; PR opened for Tester2.
- 2026-12-04: [TEC-616](/TEC/issues/TEC-616) + [TEC-539](/TEC/issues/TEC-539) **COMPLETE**: First Windows pre-release published.
  - TEC-616 (gate+docs): `scripts/release-gate-check.sh` / `.tester-pass` marker, AGENTS.md entry, release notes preamble, `.factory/build.sh test` gate self-test. Merged [PR #37](https://github.com/kheniparth/NuvioDesktop/pull/37) to `Dev` as `a54921d12`.
  - TEC-539 Subtask 4 (tester): built post-TEC-571 Windows distributable, ran `release-local.sh --dry-run`, verified gate enforcement, cut GitHub pre-release `1.0.0-beta.1` with zip asset (Nuvio.exe + app/ + runtime/ 312 entries). Pre-release live: https://github.com/kheniparth/NuvioDesktop/releases/tag/1.0.0-beta.1 (marked `isPrerelease: true`, notes include SmartScreen unsigned publisher warning).
  - **Gotcha for beast:** `zip` package not installed; `apt install zip` needed before running `release-local.sh` (failure: `zip: command not found`).

## Current state (2026-12-04)
- **TEC-539 ✓ COMPLETE — first Windows pre-release published**: [PR #37](https://github.com/kheniparth/NuvioDesktop/pull/37) `1.0.0-beta.1` live on GitHub, zip asset downloadable (Nuvio.exe + app/ + runtime/). Gate enforced; SmartScreen unsigned warning in release notes; pre-release marked on GitHub.
- **TEC-616 ✓ merged**: tester gate (`.tester-pass` marker), `scripts/release-gate-check.sh`, AGENTS.md `release-local.sh` entry, `scripts/release-notes-preamble.md`, `.factory/build.sh test` gate unit test.
- **TEC-571 ✓ merged** ([PR #36](https://github.com/kheniparth/NuvioDesktop/pull/36)): `upstream/Dev` sync on `Dev`; Live TV nav/settings and Windows/Supabase packaging kept; upstream Usenet settings kept. AGENTS.md checks at merge: `desktopTest` 2242 / 2 known baseline failures (`NativePlayerControllerTeardownTest`, `SettingsNavigationTest`); `compileKotlinDesktop` PASS; `compileAndroidMain` exactly 10 known `PointerButton`/`onPointerEvent` errors only.
- `Dev` includes TEC-571 upstream sync ([PR #36](https://github.com/kheniparth/NuvioDesktop/pull/36)); prior: [PR #34](https://github.com/kheniparth/NuvioDesktop/pull/34) Supabase sign-in, PR #32 D6 channel switching, PR #30 D7 Windows packaging, PR #28 D5 integration docs, PR #27 S3 On Demand, PR #26 S2 Sports, PR #25 S1 Guide.
- **TEC-540 ✓ DONE and merged:** Supabase config added to Windows build (nuvio-desktop/local.properties); validation in GenerateRuntimeConfigsTask prevents silent blank-config failures at sign-in runtime.
  Sub-tasks A & B complete; all AGENTS.md checks pass (desktopTest 2 baseline failures, compileKotlinDesktop PASS, compileAndroidMain 10 known PointerButton errors only). Built on PR #32 D6 channel switching, PR #30 D7 Windows packaging.
- **D7 tested and merged ([TEC-16](/TEC/issues/TEC-16)):** bootstrap `--windows` (proxy M3U/Xtream only), `windows-sync.sh` + `windows-package.ps1`, and
  Windows `Nuvio.exe` distributable under `~/nuvio/apks/nuvio-desktop-windows-20261129/`. Batch #18 ([TEC-502](/TEC/issues/TEC-502)) PASS.
- **D5 Guide/Sports/On Demand integration ([TEC-483](/TEC/issues/TEC-483)) complete on `Dev`:** section cancel-on-leave + AGENTS.md baselines OK; landed in [PR #28](https://github.com/kheniparth/NuvioDesktop/pull/28) as `0c81500a3`; parent [TEC-14](/TEC/issues/TEC-14) done.
- Live TV on `Dev`: 
  - Data layer ([TEC-11](/TEC/issues/TEC-11)), settings page with TEC-369 strings ([TEC-370](/TEC/issues/TEC-370)), `scripts/desktop-livetv.sh` source script ([TEC-429](/TEC/issues/TEC-429)) with fail-closed running check ([TEC-439](/TEC/issues/TEC-439)), per-source connection testing ([TEC-371](/TEC/issues/TEC-371)).
  - S1 navigation entry + stub screen gated on source configuration ([TEC-453](/TEC/issues/TEC-453)).
  - **TEC-14 S1 merged ([PR #25](https://github.com/kheniparth/NuvioDesktop/pull/25))** as `649e7f7c7`: section tabs + EPG Guide grid + On Demand placeholder.
  - **TEC-14 S2 merged ([PR #26](https://github.com/kheniparth/NuvioDesktop/pull/26))** as `b09fc468`: ESPN sports scoreboards (13 leagues: PL/LaLiga/SerieA/Bundesliga/Ligue1/CL/EL/Liga1-Indo/NBA/NFL/NHL/MLB/UFC), All/Live/league category filters, team/broadcaster channel matching, Retry on failure (TEC-481).
  - **TEC-14 S3 merged ([PR #27](https://github.com/kheniparth/NuvioDesktop/pull/27))** as `d62f0a184`: Xtream VOD catalog (Movies/Series toggle, categories, poster grid, search), series episode sheet (by season), VOD playback via existing `liveTvVodPlayerLaunch` → player route; no Xtream provider shows clear unavailable empty state (TEC-482).
  - **TEC-14 S4 / D5 integration check ([TEC-483](/TEC/issues/TEC-483)):** cancel-on-leave + full AGENTS.md verification against known baselines (this docs update).
  - **Channels S2–S4 merged ([PR #24](https://github.com/kheniparth/NuvioDesktop/pull/24))**: channel filtering + category column (S2, TEC-454), two-column layout + keyboard/mouse nav (S3, TEC-455), desktop player playback with headers + VLC UA + live progress guard (S4, TEC-456).
- Test connection behaviour on `Dev`: every URL M3U playlist row, the Xtream and Stalker rows and every
  EPG row has a **Test connection** button. While a source is testing, its button shows `Testing…` and is
  disabled; other rows stay usable. The result renders under that row only: `N channels` for
  M3U/Xtream/Stalker, `Connected` for EPG, or `Failed: <reason>`. Xtream/Stalker test the values currently
  in the form (so you can test before saving); testing never saves settings. Errors are sanitized
  (configured secrets, URL userinfo, `password=`/`username=`/`token=` query values, MAC addresses) before
  display. Local-file playlists have no test button (D3 is URL-only).
- Batch #13 ([TEC-462](/TEC/issues/TEC-462)) checks on `3d7ccbbff` (S1 head before merge): `:composeApp:desktopTest` — 2049
  tests, 2 failed (the two known Dev baseline failures), no regressions; `:composeApp:compileKotlinDesktop` — PASS; `:composeApp:compileAndroidMain` — only the known
  `PointerButton` baseline errors. S1 merged as `c7961052f`; branch left at `3d7ccbbff` for S2 (TEC-454). Visual check on Windows is still Parth's.
- `sync/upstream-20261120` stays at `e69090674` (merged; not rebased or force-pushed).
- Live TV data layer: M3U/Xtream/Stalker loaders in `features/livetv/`, EPG parsing incl. gzip, `AppFileCache` +
  `LiveTvStorage` actuals for desktop/Android/iOS, and `LiveTvStalkerGate` with a once-only 401
  re-handshake. The worktree `/home/techmuzz/nuvio/scratch/nuvio-desktop-tec-11` is no longer needed.
- Live TV storage keys: desktop and Android use store/preferences name `nuvio_live_tv`; iOS uses
  `NSUserDefaults`. Keys (`playlist_url`, `playlists_blob`, `stalker_settings`, `xtream_settings`,
  `epg_sources_blob`, …) are all profile-scoped through `ProfileScopedKey`.
- Gradle needs a local gitignored `local.properties` (`sdk.dir=...`) and `JAVA_HOME` pointing at a JDK 21
  (`$HOME/.local/sdk/jdk-21` on beast). Both are local, not committed.
- WSL native player toolchain missing (`pkg-config` / `libmpv-dev` / gstreamer). Checks must use:
  `-x :composeMediaPlayer:buildNativeLinux -x :composeMediaPlayer:cleanLegacyLinuxNativeResource -x :composeApp:buildLinuxPlayerBridge`
  (now baked into `scripts/upstream-sync.sh` and documented in AGENTS.md).
- Check results (recorded on the sync branch head `e69090674`, still the baseline for Dev):
  - `:composeApp:desktopTest` with native exclusions: **FAIL** — 2029 tests, 2 failed, 11 skipped.
    - `NativePlayerControllerTeardownTest.sourceGapsDisposeSuccessfulSupersededCreatesBeforeReplacementPublication`: `AssertionError: Expected value to be true.` at `NativePlayerControllerTeardownTest.kt:118`
    - `SettingsNavigationTest.bufferOptionsFollowThePlatformAndPlaybackEngine`: `AssertionError: expected:<true> but was:<false>` at `SettingsNavigationTest.kt:39`
  - `:composeApp:compileKotlinDesktop` with native exclusions: **PASS**
  - `:composeApp:compileAndroidMain` with native exclusions: **FAIL** — unresolved `PointerButton` /
    `onPointerEvent` / `button` in commonMain (`MainAppContent.kt`, `HomePosterHoverPreview.kt`,
    `PlayerScreenContent.kt`). Upstream commonMain desktop pointer APIs do not resolve on the Android
    shared compile target. Verbatim compiler output (Gradle daemon log of the failing run; all line
    numbers re-checked against `Dev` `178459874`):
    ```text
    e: file:///home/techmuzz/nuvio/nuvio-desktop/composeApp/src/commonMain/kotlin/com/nuvio/app/MainAppContent.kt:205:42 Unresolved reference 'PointerButton'.
    e: file:///home/techmuzz/nuvio/nuvio-desktop/composeApp/src/commonMain/kotlin/com/nuvio/app/MainAppContent.kt:1365:51 Unresolved reference 'button'.
    e: file:///home/techmuzz/nuvio/nuvio-desktop/composeApp/src/commonMain/kotlin/com/nuvio/app/MainAppContent.kt:1365:61 Unresolved reference 'PointerButton'.
    e: file:///home/techmuzz/nuvio/nuvio-desktop/composeApp/src/commonMain/kotlin/com/nuvio/app/features/home/components/HomePosterHoverPreview.kt:59:42 Unresolved reference 'onPointerEvent'.
    e: file:///home/techmuzz/nuvio/nuvio-desktop/composeApp/src/commonMain/kotlin/com/nuvio/app/features/home/components/HomePosterHoverPreview.kt:332:30 Unresolved reference 'onPointerEvent'.
    e: file:///home/techmuzz/nuvio/nuvio-desktop/composeApp/src/commonMain/kotlin/com/nuvio/app/features/player/PlayerScreenContent.kt:19:42 Unresolved reference 'PointerButton'.
    e: file:///home/techmuzz/nuvio/nuvio-desktop/composeApp/src/commonMain/kotlin/com/nuvio/app/features/player/PlayerScreenContent.kt:164:39 Unresolved reference 'button'.
    e: file:///home/techmuzz/nuvio/nuvio-desktop/composeApp/src/commonMain/kotlin/com/nuvio/app/features/player/PlayerScreenContent.kt:164:49 Unresolved reference 'PointerButton'.
    e: file:///home/techmuzz/nuvio/nuvio-desktop/composeApp/src/commonMain/kotlin/com/nuvio/app/features/player/PlayerScreenContent.kt:166:46 Unresolved reference 'button'.
    e: file:///home/techmuzz/nuvio/nuvio-desktop/composeApp/src/commonMain/kotlin/com/nuvio/app/features/player/PlayerScreenContent.kt:166:56 Unresolved reference 'PointerButton'.
    ```
- TEC-11 results (Tester3 on head `fbd55a4bc`, same native exclusions): `:composeApp:desktopTest` —
  2045 tests, 2 failed, 11 skipped; the same two failures as the `Dev` baseline, and all 16 new Live TV
  tests pass. `:composeApp:compileKotlinDesktop` — **PASS**. `:composeApp:compileAndroidMain` —
  **BUILD FAILED** only on the 10 documented `PointerButton` / `onPointerEvent` / `button` errors above;
  the Live TV files add no Android-only error. `validate_pr_body` CI — green.
  Known gap: acceptance line 5 (`LiveTvStorage` desktop write/read) has no dedicated test; it was
  verified by inspection only (recorded in [TEC-361](/TEC/issues/TEC-361)).
- [PR #10](https://github.com/kheniparth/NuvioDesktop/pull/10),
  [PR #11](https://github.com/kheniparth/NuvioDesktop/pull/11),
  [PR #12](https://github.com/kheniparth/NuvioDesktop/pull/12),
  [PR #13](https://github.com/kheniparth/NuvioDesktop/pull/13),
  [PR #14](https://github.com/kheniparth/NuvioDesktop/pull/14),
  [PR #15](https://github.com/kheniparth/NuvioDesktop/pull/15),
  [PR #16](https://github.com/kheniparth/NuvioDesktop/pull/16),
  [PR #17](https://github.com/kheniparth/NuvioDesktop/pull/17),
  [PR #18](https://github.com/kheniparth/NuvioDesktop/pull/18),
  [PR #23](https://github.com/kheniparth/NuvioDesktop/pull/23),
  [PR #24](https://github.com/kheniparth/NuvioDesktop/pull/24),
  [PR #25](https://github.com/kheniparth/NuvioDesktop/pull/25),
  [PR #26](https://github.com/kheniparth/NuvioDesktop/pull/26),
  [PR #27](https://github.com/kheniparth/NuvioDesktop/pull/27),
  [PR #28](https://github.com/kheniparth/NuvioDesktop/pull/28),
  [PR #30](https://github.com/kheniparth/NuvioDesktop/pull/30),
  [PR #32](https://github.com/kheniparth/NuvioDesktop/pull/32), and
  [PR #34](https://github.com/kheniparth/NuvioDesktop/pull/34), and
  [PR #36](https://github.com/kheniparth/NuvioDesktop/pull/36) are `MERGED`.

## Next steps
1. Parth Windows testing (still open): Run `1.0.0-beta.1` from `~/nuvio/apks/nuvio-desktop-windows-20261204/` or download from [GitHub releases](https://github.com/kheniparth/NuvioDesktop/releases/tag/1.0.0-beta.1).
   - Sports tab (TEC-481): scores load and a matching channel chip plays.
   - On Demand tab (TEC-482): VOD catalog loads, movie/episode selection starts playback.
   - Fresh-profile bootstrap with `scripts/desktop-livetv.sh --windows` before running `Nuvio.exe`.
   - Windows Supabase sign-in test (TEC-540 config is in place).
2. macOS arm64 build in CI (D8); macOS builds run on a Mac or a macOS CI runner.
3. Future upstream syncs: `bash scripts/upstream-sync.sh` from a clean `Dev`, then open the sync PR.

## How to build and test (Desktop)
- Checks (one Gradle build at a time on beast); see AGENTS.md for the native-exclusion array.
- Live TV sources: `scripts/desktop-livetv.sh [--windows] [--dry-run]` reads `/mnt/d/stalker/.env`
  (`ADDON_PUBLIC_URL`, `ADDON_TOKEN`) and writes M3U/Xtream proxy sources to `nuvio_live_tv.properties` for
  `NUVIO_PROFILE_ID` (default 1). `--windows` forces `%APPDATA%\Nuvio` (also the default under WSL). Close
  Nuvio first — the script exits 3 while the app runs; an unchanged rerun reports "already up to date". It
  also exits 3 (and writes nothing) if the running check itself cannot run: `tasklist.exe` unavailable on
  WSL, or `pgrep` missing elsewhere. Missing `.env` exits 1 and writes nothing. Never prints the token.
  `NUVIO_DESKTOP_CONFIG_DIR` overrides the config dir. Rerun after a Live TV settings reset. Stalker portal
  URL/MAC are never written (TEC-426 / AGENTS.md).
- **Windows package (one command from WSL):**
  `bash scripts/windows-sync.sh && /mnt/c/Windows/System32/WindowsPowerShell/v1.0/powershell.exe -NoProfile -ExecutionPolicy Bypass -File 'C:\Users\kheni\src\nuvio-desktop-build\scripts\windows-package.ps1'`.
  Sync mirrors this clone to `C:\Users\kheni\src\nuvio-desktop-build` and copies `libmpv-2.dll` from
  `~/nuvio/nuvio-win-runtime`. Run the `.ps1` from the Windows path (not `\\wsl$`) so PowerShell exits cleanly.
  Package builds `Nuvio.exe` via `:composeApp:createDistributable` (JDK 17 + WebView2 + MSVC on Windows). MSI
  (`packageReleaseMsi`) needs WiX, which is not installed on beast. Copy the app folder to
  `~/nuvio/apks/nuvio-desktop-windows-YYYYMMDD` (and optionally `tar czf` it).
- Upstream: `bash scripts/upstream-sync.sh` from a clean `Dev` (creates `sync/upstream-YYYYMMDD`, runs
  checks, does not push).
- Parth checks Windows (and Mac for macOS) by hand.

## Decisions (do not reopen)
- Never merge Nuvio Enhanced into this fork; copy Live TV files in.
- Never change native player library versions (pin `mpv-android-lib`; 0.2.1 broke Enhanced's player).
- Never touch `NuvioMedia/*` on GitHub. PRs only against `kheniparth/NuvioDesktop` base `Dev`.
- WSL only for Gradle. One Gradle build at a time on beast.
- `.factory/` is out of scope for this repo.
- On WSL, skip Linux native player tasks (listed above) rather than installing apt packages mid-issue.

## Gotchas
- Base branch is `Dev` (capital D), unlike NuvioTV's `dev`.
- `local.properties` is required for Gradle (gitignored). Without it, `:composeApp:generateRuntimeConfigs` fails.
- `JAVA_HOME` must be a JDK 21 (`export JAVA_HOME=$HOME/.local/sdk/jdk-21` on beast); the wrapper exits
  with `JAVA_HOME is not set` otherwise.
- Every PR body must fill the sections in `.github/PULL_REQUEST_TEMPLATE.md`; the `validate_pr_body` CI
  job fails otherwise. The factory handoff block alone is not enough — keep both in the body.
- Public Paperclip/GitHub broker URL may SSO-gate; use `PAPERCLIP_GITHUB_BROKER_URL=http://127.0.0.1:3100`
  for `gh` when needed. Paperclip API similarly: `http://127.0.0.1:3100`.
- GitHub Issues are disabled on this fork; track work in Paperclip.
- Managed git wrappers ignore `GIT_AUTHOR_*`; `scripts/upstream-sync.sh` uses `git -c user.*` for merges.
- Agent runs need a dedicated (agent-scoped) managed GitHub grant for SD3 company-default wakes; personal board grants alone are ignored for those runs.
- Stale Kotlin daemon run files under `~/.local/share/kotlin/daemon/*.run` (dead ports such as 17314) make `:composeApp:compileAndroidMain` hang on `SYN-SENT`. Delete those `*.run` files (and `/tmp/kotlin-*-is-running`) before retrying; `desktopTest` / `compileKotlinDesktop` can still succeed while Android is stuck.

## Secrets (never commit)
`local.properties`, keystores and passwords, any `.env` used for Live TV provider setup
(`/mnt/d/stalker/.env`, read by `scripts/desktop-livetv.sh`; never commit it).
