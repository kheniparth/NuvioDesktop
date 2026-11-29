#!/usr/bin/env bash
# Proxy M3U + Xtream sources from the stalker .env into nuvio_live_tv.properties (app closed).
set -euo pipefail

usage() {
  cat <<'EOF' >&2
Usage: NUVIO_DESKTOP_CONFIG_DIR=... scripts/desktop-livetv.sh [--windows] [--dry-run]

Writes M3U / Xtream proxy Live TV sources for NUVIO_PROFILE_ID (default 1).
--windows forces %APPDATA%\Nuvio (Windows desktop store) even when auto-detect would
pick another OS path. Refuses with exit 3 while the Nuvio desktop app is running.
Never prints secrets. Missing stalker/enhanced .env exits 1 and writes nothing.
EOF
  exit 2
}

root="$(cd "$(dirname "$0")/.." && pwd)"
dry_run=0
force_windows=0
for arg in "$@"; do
  case "$arg" in
    --dry-run) dry_run=1 ;;
    --windows) force_windows=1 ;;
    *) usage ;;
  esac
done

profile="${NUVIO_PROFILE_ID:-1}"
[[ "$profile" =~ ^[1-9][0-9]*$ ]] || {
  echo "NUVIO_PROFILE_ID must be a positive integer" >&2
  exit 2
}

resolve_windows_config_dir() {
  local appdata
  if ! command -v cmd.exe >/dev/null 2>&1 && [[ ! -x /mnt/c/Windows/System32/cmd.exe ]]; then
    echo "Cannot resolve Windows APPDATA: cmd.exe not available." >&2
    exit 1
  fi
  local cmd_bin
  cmd_bin="$(command -v cmd.exe 2>/dev/null || echo /mnt/c/Windows/System32/cmd.exe)"
  appdata="$(wslpath "$("$cmd_bin" /c 'echo %APPDATA%' | tr -d '\r')" 2>/dev/null | sed 's:/*$::')"
  if [[ -z "$appdata" ]]; then
    echo "Cannot resolve Windows APPDATA." >&2
    exit 1
  fi
  printf '%s/Nuvio' "$appdata"
}

resolve_config_dir() {
  if [[ -n "${NUVIO_DESKTOP_CONFIG_DIR:-}" ]]; then
    printf '%s' "$NUVIO_DESKTOP_CONFIG_DIR"
    return
  fi
  if (( force_windows )); then
    resolve_windows_config_dir
    return
  fi
  if grep -qi microsoft /proc/version 2>/dev/null; then
    resolve_windows_config_dir
    return
  fi
  case "$(uname -s)" in
    Darwin) printf '%s/Library/Application Support/Nuvio' "$HOME" ;;
    *) printf '%s/nuvio' "${XDG_CONFIG_HOME:-$HOME/.config}" ;;
  esac
}

config_dir="$(resolve_config_dir)"
props_file="$config_dir/nuvio_live_tv.properties"

app_running() {
  if [[ -n "${NUVIO_DESKTOP_SIMULATE_RUNNING:-}" ]]; then
    return 0
  fi
  if [[ -n "${NUVIO_DESKTOP_RUNNING_CHECK_PATTERN:-}" ]]; then
    if ! command -v pgrep >/dev/null 2>&1; then
      echo "Cannot check if app is running: pgrep not found." >&2
      exit 3
    fi
    pgrep -f "$NUVIO_DESKTOP_RUNNING_CHECK_PATTERN" >/dev/null 2>&1
    return
  fi
  if (( force_windows )) || grep -qi microsoft /proc/version 2>/dev/null; then
    local tasklist_bin
    tasklist_bin="$(command -v tasklist.exe 2>/dev/null || true)"
    [[ -z "$tasklist_bin" && -x /mnt/c/Windows/System32/tasklist.exe ]] && tasklist_bin=/mnt/c/Windows/System32/tasklist.exe
    if [[ -z "$tasklist_bin" ]]; then
      echo "Cannot check if app is running: tasklist.exe not available." >&2
      exit 3
    fi
    # Avoid grep -q: early close SIGPIPEs tasklist and pipefail yields 141 ("not running").
    "$tasklist_bin" 2>/dev/null | grep -i '^Nuvio\.exe' >/dev/null
    return
  fi
  if ! command -v pgrep >/dev/null 2>&1; then
    echo "Cannot check if app is running: pgrep not found." >&2
    exit 3
  fi
  pgrep -f 'com.nuvio.app.MainKt' >/dev/null 2>&1
}

if app_running; then
  echo "Close Nuvio first (desktop app is running)." >&2
  exit 3
fi

stalker_env="${STALKER_DIR:-/mnt/d/stalker}/.env"
enhanced_env="${NUVIO_ENHANCED_ENV:-$HOME/nuvio/nuvio-enhanced/.env}"

sv() { grep -m1 "^$1=" "$2" 2>/dev/null | cut -d= -f2- | tr -d '\r' || true; }

m3u_url="" xtream_url="" xtream_user="" xtream_password="" mask_token=""

if [[ -f "$stalker_env" ]]; then
  public="$(sv ADDON_PUBLIC_URL "$stalker_env")"
  public="${public%/}"
  token="$(sv ADDON_TOKEN "$stalker_env")"
  if [[ -z "$public" || -z "$token" ]]; then
    echo "$stalker_env is missing ADDON_PUBLIC_URL or ADDON_TOKEN" >&2
    exit 1
  fi
  m3u_url="$public/$token/playlist.m3u"
  xtream_url="$public/$token"
  xtream_user="test"
  xtream_password="test"
  mask_token="$token"
elif [[ -f "$enhanced_env" ]]; then
  m3u_url="$(sv NUVIO_M3U_URL "$enhanced_env")"
  xtream_url="$(sv NUVIO_XTREAM_URL "$enhanced_env")"
  xtream_user="$(sv NUVIO_XTREAM_USERNAME "$enhanced_env")"
  xtream_password="$(sv NUVIO_XTREAM_PASSWORD "$enhanced_env")"
  xtream_user="${xtream_user:-test}"
  xtream_password="${xtream_password:-test}"
  if [[ -z "$m3u_url" && -z "$xtream_url" ]]; then
    echo "$enhanced_env is missing NUVIO_M3U_URL / NUVIO_XTREAM_URL" >&2
    exit 1
  fi
else
  echo "No stalker .env ($stalker_env) or $enhanced_env" >&2
  exit 1
fi

py_args=(
  --config-file "$props_file"
  --profile-id "$profile"
  --m3u-url "$m3u_url"
  --xtream-url "$xtream_url"
  --xtream-user "$xtream_user"
  --xtream-password "$xtream_password"
  --mask-token "$mask_token"
)
(( dry_run )) && py_args+=(--dry-run)

if (( dry_run )); then
  python3 -I "$root/scripts/desktop_livetv.py" "${py_args[@]}"
  echo "# dry-run: no file written ($(date -u +%Y-%m-%dT%H:%M:%SZ))"
  exit 0
fi

rc=0
python3 -I "$root/scripts/desktop_livetv.py" "${py_args[@]}" || rc=$?

case "$rc" in
  0)
    echo "Live TV sources written for profile $profile in $props_file."
    ;;
  3)
    echo "Live TV sources in $props_file are already up to date."
    ;;
  1)
    echo "Could not update $props_file" >&2
    exit 1
    ;;
  *)
    echo "Unexpected error from desktop_livetv.py (exit $rc)" >&2
    exit 1
    ;;
esac