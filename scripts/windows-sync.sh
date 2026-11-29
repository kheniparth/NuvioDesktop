#!/usr/bin/env bash
# Mirror this WSL clone to a Windows folder for the MSVC/jpackage build
# (gradlew.bat over \\wsl$ is too slow). Then run windows-package.ps1 on Windows.
set -euo pipefail

SRC="$(cd "$(dirname "$0")/.." && pwd)/"
DST="${NUVIO_WINDOWS_BUILD_DIR:-/mnt/c/Users/kheni/src/nuvio-desktop-build}/"
RUNTIME_DLL="${NUVIO_WINDOWS_LIBMPV:-$HOME/nuvio/nuvio-win-runtime/libmpv-2.dll}"
LOCAL_PROPS_SRC="${NUVIO_LOCAL_PROPERTIES:-$SRC/local.properties}"

mkdir -p "$DST"
# Only module-level build dirs: com/nuvio/app/core/build is a source package.
rsync -a --delete \
  --exclude .git \
  --exclude /build \
  --exclude '/*/build' \
  --exclude .gradle \
  --exclude .kotlin \
  --exclude local.properties \
  --exclude 'composeApp/src/desktopMain/native/windows/runtime/libmpv-2.dll' \
  "$SRC" "$DST"

if [[ ! -f "$RUNTIME_DLL" ]]; then
  echo "Missing libmpv runtime: $RUNTIME_DLL (set NUVIO_WINDOWS_LIBMPV)" >&2
  exit 1
fi
mkdir -p "$DST/composeApp/src/desktopMain/native/windows/runtime"
cp -u "$RUNTIME_DLL" "$DST/composeApp/src/desktopMain/native/windows/runtime/libmpv-2.dll"

if [[ ! -f "$LOCAL_PROPS_SRC" ]]; then
  echo "Missing local.properties at $LOCAL_PROPS_SRC" >&2
  exit 1
fi
# Same app keys as the Linux/WSL build; Windows sdk.dir for any Android bits Gradle probes.
{
  grep -v '^sdk.dir' "$LOCAL_PROPS_SRC" || true
  echo 'sdk.dir=C\:\\Users\\kheni\\AppData\\Local\\Android\\Sdk'
} > "$DST/local.properties"

echo "Synced $SRC -> $DST"
ls -la "$DST/composeApp/src/desktopMain/native/windows/runtime/"
