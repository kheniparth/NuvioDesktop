#!/usr/bin/env bash
# Self-test for scripts/release-gate-check.sh (no git or gh required).

set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
gate="$script_dir/release-gate-check.sh"

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

mkdir -p "$tmp/dist"
if "$gate" "$tmp/dist" 2>/dev/null; then
    echo "selftest: expected gate failure without marker" >&2
    exit 1
fi

echo "TEC-616" > "$tmp/dist/.tester-pass"
"$gate" "$tmp/dist" >/dev/null

rm -f "$tmp/dist/.tester-pass"
if NUVIO_WINDOWS_TEST_PASSED=1 "$gate" "$tmp/dist" >/dev/null; then
    :
else
    echo "selftest: expected NUVIO_WINDOWS_TEST_PASSED=1 to pass" >&2
    exit 1
fi

echo "release-gate-selftest: PASS"