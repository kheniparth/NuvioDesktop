# Install an unsigned macOS arm64 DMG (Apple Silicon)

The `macos-arm64-build` GitHub Actions workflow uploads an **unsigned** NuvioDesktop DMG for M1/M2/M3 Macs. Gatekeeper will block a normal double-click until you clear quarantine.

## Download

1. Open the Actions run for **macOS arm64 DMG** (manual `workflow_dispatch` from `Dev`, or any pushed tag).
2. Download the artifact named like `nuvio-desktop-<version>-macos-arm64-<commit>`.
3. Unzip the artifact if needed, then open `Nuvio-macOS-arm64-<version>.dmg`.

## Clear quarantine and open

macOS marks browser/Actions downloads as quarantined. After mounting the DMG and copying `Nuvio.app` to `/Applications` (or another folder), run:

```bash
xattr -dr com.apple.quarantine /Applications/Nuvio.app
```

Then open the app from Finder or:

```bash
open /Applications/Nuvio.app
```

If macOS still warns that the app is from an unidentified developer: **System Settings → Privacy & Security → Open Anyway**, then confirm.

## Notes

- This build is **not** notarized and has **no** Developer ID signature (`codesign --display` on the DMG should report no signature).
- Live TV channel playback still needs provider sources configured (see `scripts/desktop-livetv.sh` / TEC-16).
- Do not use this workflow for Intel Macs; it only produces arm64.
