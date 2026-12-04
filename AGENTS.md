# Agent rules for kheniparth/NuvioDesktop

Fork of NuvioMedia/NuvioDesktop (Windows + macOS M1) adding Live TV ported from Nuvio Enhanced.

- **Start here:** read [PROGRESS.md](PROGRESS.md). It is the single progress doc for Desktop fork work
  in this checkout. Cross-repo Nuvio context also lives in `~/nuvio/nuvio-tv/PROGRESS.md` and
  `~/nuvio/nuvio-tv/LIVE_TV_PORT_PLAN.md`. "Continue the project" means: pick up PROGRESS.md "Next steps".
- **End of every interactive work session:** update PROGRESS.md (past, current state, next steps, open
  issues, decisions, gotchas; dates YYYY-MM-DD) and commit and push it through a PR to `Dev`. No secrets:
  name the file a secret lives in, never its value.
- Work in WSL (`~/nuvio/nuvio-desktop`), never Gradle on Windows or on `/mnt/d`.
- Branch from `Dev` as `paperclip/<issue-key>-<short-name>` (e.g. `paperclip/TEC-10-fork-setup`).
- Never open a PR, issue or comment on `NuvioMedia/*`. PRs target `kheniparth/NuvioDesktop`, base `Dev`.
- **Never merge Nuvio Enhanced into this fork** (~1,050 compile errors). Copy Live TV files in.
- One Gradle build at a time on beast (~13 GB of ~23 GB WSL RAM).
- Needs a local (gitignored) `local.properties` with at least `sdk.dir=...` pointing at the
  Android SDK (e.g. `/home/techmuzz/Android/Sdk`). Gradle 9 fails `generateRuntimeConfigs` if it
  is missing.

## Checks (run one at a time)

Set `JAVA_HOME` to a JDK 21 first (`export JAVA_HOME=$HOME/.local/sdk/jdk-21` on beast); the wrapper
exits with `JAVA_HOME is not set` otherwise.

WSL on beast lacks the Linux native player toolchain (`pkg-config`, `libmpv-dev`, gstreamer).
Exclude those tasks or every check fails at CMake before Kotlin runs:

```bash
NATIVE_X=(
  -x :composeMediaPlayer:buildNativeLinux
  -x :composeMediaPlayer:cleanLegacyLinuxNativeResource
  -x :composeApp:buildLinuxPlayerBridge
)
./gradlew :composeApp:desktopTest "${NATIVE_X[@]}"
./gradlew :composeApp:compileKotlinDesktop "${NATIVE_X[@]}"
./gradlew :composeApp:compileAndroidMain "${NATIVE_X[@]}"
```

(`compileDebugKotlinAndroid` does not exist on this project; shared Android/common compile is
`compileAndroidMain`.) Confirm desktop task names with
`./gradlew :composeApp:tasks --all | grep -i desktop` if they drift.

## Upstream sync

From a clean `Dev`: `bash scripts/upstream-sync.sh` creates `sync/upstream-YYYYMMDD`, merges
`upstream/Dev`, runs the checks above (with the native exclusions), and does **not** push.
Open the sync PR yourself.

## Pull requests

Fill the repo's [.github/PULL_REQUEST_TEMPLATE.md](.github/PULL_REQUEST_TEMPLATE.md) sections in every PR
body. The `validate_pr_body` CI job fails a PR whose body lacks them, and the factory handoff block alone
is not enough. Required headings: `Summary`, `PR type`, `Why`, `Desktop scope`, `Issue or approval`,
`UI / behavior impact`, `Policy check`, `Scope boundaries`, `Testing`, `Screenshots / Video`,
`Breaking changes`, `Linked issues`. Check exactly one PR type, at least one UI / behavior impact box, and
every Policy check box. Keep the handoff block in the body as well.

## Live TV sources

- Live TV uses the stalker project's M3U/Xtream proxy only.
- Set the sources with `scripts/desktop-livetv.sh` while Nuvio is closed (reads `/mnt/d/stalker/.env`; see PROGRESS.md).
- Never make a direct Stalker portal connection (portal URL + MAC/token, `new.gprod.co`) in code, scripts, tests or device setup. If a task seems to need one, stop and raise it on the issue instead.

## Windows pre-release (`scripts/release-local.sh`)

Publish **pre-releases only** (no code signing). Run on beast in WSL from `~/nuvio/nuvio-desktop` after a tester has passed the Windows distributable.

**When to run:** After Tester2 (or delegated tester) passes the batch that produced `~/nuvio/apks/nuvio-desktop-windows-YYYYMMDD/`, and `Dev` is clean and synced with `origin/Dev`.

**Tester gate (required):** The dist folder must contain `.tester-pass` (tester creates this on pass), or set `NUVIO_WINDOWS_TEST_PASSED=1` only when repeating a publish of an already-passed build. The script calls `scripts/release-gate-check.sh`; it runs for both real releases and `--dry-run`.

**Prerequisites:**

- `gh` authenticated for `kheniparth/NuvioDesktop` (`GH_TOKEN` or `gh auth login`; never commit tokens).
- `zip` command available on PATH (`apt install zip` on beast WSL if missing).
- Distributable with `Nuvio.exe`, `app/`, and `runtime/` (from `:composeApp:createDistributable` packaging — see PROGRESS.md).
- Optional: `NUVIO_DESKTOP_APKS_DIR` if apks live outside `~/nuvio/apks`.

**Examples:**

```bash
# Dry-run (still enforces tester gate)
bash scripts/release-local.sh --dry-run

# Explicit dist folder
bash scripts/release-local.sh --dry-run --dist-dir ~/nuvio/apks/nuvio-desktop-windows-20261202

# Release gate unit test (no Gradle)
bash .factory/build.sh test
```

**Release notes:** `scripts/release-notes-preamble.md` (SmartScreen / unsigned publisher notice and pre-release lifecycle). GitHub uploads use `--prerelease` only.
