#!/usr/bin/env bash
# NuvioDesktop factory checks. One Gradle build at a time on beast (shared lock with other Nuvio repos).
# Usage:
#   build.sh test              — release-script gate self-tests (no Gradle)
#   build.sh <worktree> [...]  — desktop compile checks (see AGENTS.md)

set -euo pipefail

here=$(dirname "$(readlink -f "$0")")
repo_root=$(cd "$here/.." && pwd)

if [[ "${1:-}" == "test" ]]; then
    bash "$repo_root/scripts/release-gate-selftest.sh"
    exit $?
fi

src=${1:?usage: build.sh test | build.sh <worktree> [gradle tasks...]}
shift
src=${src//\\//}
[[ $src =~ ^//wsl(\.localhost|\$)/[^/]+(/.*)$ ]] && src=${BASH_REMATCH[2]}

out="$HOME/nuvio/factory/build"
name=$(basename "$src")
dst="$out/$name"
log="$out/$name.log"
mkdir -p "$dst"

exec 9>"$out/.build.lock"
echo "build.sh: waiting for the build lock" >&2
flock 9

rsync -a --delete \
    --exclude .git --exclude /build --exclude '/*/build' --exclude .gradle \
    --exclude .claude --exclude local.properties \
    "$src/" "$dst/"

export JAVA_HOME=${JAVA_HOME:-$HOME/.local/sdk/jdk-21}

native_x=(
    -x :composeMediaPlayer:buildNativeLinux
    -x :composeMediaPlayer:cleanLegacyLinuxNativeResource
    -x :composeApp:buildLinuxPlayerBridge
)
tasks=("$@")
if [ ${#tasks[@]} -eq 0 ]; then
    tasks=(:composeApp:desktopTest "${native_x[@]}")
fi

cd "$dst"
stop_daemons() {
    local status=$?
    ./gradlew --stop >>"$log" 2>&1 || true
    pkill -u "$(id -u)" -f 'org.jetbrains.kotlin.daemon.KotlinCompileDaemon' >/dev/null 2>&1 || true
    exit "$status"
}
trap stop_daemons EXIT

start=$(date +%s)
if ./gradlew --console=plain "${tasks[@]}" >"$log" 2>&1; then
    echo "build.sh: PASS ${tasks[*]} in $(( $(date +%s) - start ))s (log: $log)"
    exit 0
fi
echo "build.sh: FAIL ${tasks[*]} after $(( $(date +%s) - start ))s; log: $log"
grep -E "^e: |error:|What went wrong" -A2 "$log" | head -40
exit 1