#!/usr/bin/env bash
# Verify a Windows distributable folder was approved by a tester before publishing.
# Usage: release-gate-check.sh <dist-dir>
# Pass when: <dist-dir>/.tester-pass exists, or NUVIO_WINDOWS_TEST_PASSED=1 (operator override).

set -euo pipefail

dist_dir=${1:?usage: release-gate-check.sh <dist-dir>}

if [[ ! -d "$dist_dir" ]]; then
    echo "Error: dist dir not found: $dist_dir" >&2
    exit 1
fi

marker="$dist_dir/.tester-pass"
if [[ -f "$marker" ]]; then
    echo "Tester gate: PASS ($marker)"
    exit 0
fi

if [[ "${NUVIO_WINDOWS_TEST_PASSED:-}" == "1" ]]; then
    echo "Tester gate: PASS (NUVIO_WINDOWS_TEST_PASSED=1)"
    exit 0
fi

cat >&2 <<EOF
Error: tester gate failed for $dist_dir

The Windows build must pass tester acceptance before a pre-release is published.
- Tester writes a pass marker after batch acceptance:
    touch "$marker"
  (Optional first line: issue id, e.g. echo 'TEC-502' > "$marker")
- Or set NUVIO_WINDOWS_TEST_PASSED=1 only when reproducing a prior tester pass.

Do not publish until Tester2 (or delegated tester) has passed the build.
EOF
exit 1