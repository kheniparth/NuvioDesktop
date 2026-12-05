## Getting Started

1. **Extract the ZIP file completely** to a folder on your computer
2. **Double-click `run-nuvio.bat`** to start the application, or directly run `Nuvio.exe` from the extracted folder
3. **SmartScreen warning**: Windows may warn about the app on first run since code signing is not enabled yet. Click "More info" → "Run anyway" to proceed

**Important**: Do not try to run `Nuvio.exe` directly from within the ZIP file. The app needs the extracted `app/` and `runtime/` folders to load properly.

## Pre-release lifecycle

1. Merge changes to `Dev` and run the desktop checks from `AGENTS.md`.
2. Package the Windows distributable (`:composeApp:createDistributable`) into `~/nuvio/apks/nuvio-desktop-windows-YYYYMMDD/`.
3. Tester runs the acceptance batch on that build; on pass, creates `.tester-pass` in that folder.
4. Promote `Dev` to the release branch policy in use, then run `scripts/release-local.sh` (or `--dry-run` first).
5. GitHub receives an annotated tag and a **pre-release** asset (never `--latest` until stable releases ship).