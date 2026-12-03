## Windows pre-release notice

SmartScreen warning may appear on first run; code signing is not enabled yet.

## Pre-release lifecycle

1. Merge changes to `Dev` and run the desktop checks from `AGENTS.md`.
2. Package the Windows distributable (`:composeApp:createDistributable`) into `~/nuvio/apks/nuvio-desktop-windows-YYYYMMDD/`.
3. Tester runs the acceptance batch on that build; on pass, creates `.tester-pass` in that folder.
4. Promote `Dev` to the release branch policy in use, then run `scripts/release-local.sh` (or `--dry-run` first).
5. GitHub receives an annotated tag and a **pre-release** asset (never `--latest` until stable releases ship).