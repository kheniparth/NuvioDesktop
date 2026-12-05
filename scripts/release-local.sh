#!/usr/bin/env bash
# Publish a Windows pre-release build from Dev branch.
# Requires: git on Dev, clean tree, HEAD == origin/Dev, tester-passed Windows dist in apks/
# Usage: release-local.sh [--dry-run] [--dist-dir PATH]

set -euo pipefail

dry_run=false
dist_dir_override=""
while [[ $# -gt 0 ]]; do
    case "$1" in
        --dry-run) dry_run=true; shift ;;
        --dist-dir)
            dist_dir_override=${2:?--dist-dir requires a path}
            shift 2
            ;;
        *)
            echo "Usage: release-local.sh [--dry-run] [--dist-dir PATH]" >&2
            exit 1
            ;;
    esac
done

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(cd "$script_dir/.." && pwd)"
apks_root="${NUVIO_DESKTOP_APKS_DIR:-$HOME/nuvio/apks}"

# Precondition checks
error() {
    echo "Error: $*" >&2
    exit 1
}

# Check branch
current_branch=$(git -C "$repo_root" rev-parse --abbrev-ref HEAD)
if [[ "$current_branch" != "Dev" ]]; then
    error "Must be on 'Dev' branch, currently on '$current_branch'"
fi

# Check clean tree
if ! git -C "$repo_root" diff-index --quiet HEAD --; then
    error "Working tree is not clean"
fi

if [[ -n $(git -C "$repo_root" ls-files --others --exclude-standard) ]]; then
    error "Untracked files present"
fi

# Check HEAD == origin/Dev
local_head=$(git -C "$repo_root" rev-parse HEAD)
origin_head=$(git -C "$repo_root" rev-parse origin/Dev)
if [[ "$local_head" != "$origin_head" ]]; then
    error "HEAD is not synced with origin/Dev"
fi

# Find the latest Windows pre-release tag
latest_tag=$(git -C "$repo_root" tag -l '1.*-beta*' --sort=-version:refname | head -1)

# Determine next version
if [[ -z "$latest_tag" ]]; then
    next_version="1.0.0-beta.1"
else
    # Extract version and beta number from latest tag (e.g., 1.0.0-beta.5 -> 5)
    beta_num="${latest_tag##*-beta.}"
    if [[ "$beta_num" =~ ^[0-9]+$ ]]; then
        next_beta=$((10#$beta_num + 1))
    else
        next_beta=1
    fi
    base_version="${latest_tag%%-beta*}"
    next_version="${base_version}-beta.${next_beta}"
fi

# Find the Windows distributable folder (tester-approved build)
if [[ -n "$dist_dir_override" ]]; then
    build_dir="$dist_dir_override"
else
    build_dir=$(ls -td "$apks_root"/nuvio-desktop-windows-*/ 2>/dev/null | head -1)
    build_dir=${build_dir%/}
fi
if [[ -z "$build_dir" ]] || [[ ! -d "$build_dir" ]]; then
    error "No Windows build found in $apks_root/nuvio-desktop-windows-* (or pass --dist-dir)"
fi

# Tester gate: publish only after acceptance (see scripts/release-gate-check.sh)
bash "$script_dir/release-gate-check.sh" "$build_dir"

# Check required files in the build
required_files=("Nuvio.exe" "app" "runtime")
for file in "${required_files[@]}"; do
    if [[ ! -e "$build_dir/$file" ]]; then
        error "Required file/directory not found: $build_dir/$file"
    fi
done

# Prepare zip file
zip_name="Nuvio-${next_version}.zip"
zip_path="/tmp/$zip_name"

cleanup() {
    local status=$?
    rm -f "$zip_path" 2>/dev/null || true
    exit "$status"
}
trap cleanup EXIT

echo "Version: $next_version"
echo "Build dir: $build_dir"
echo "Zip file: $zip_path"

if [[ "$dry_run" == true ]]; then
    echo ""
    echo "DRY RUN: Would create pre-release '$next_version'"
    echo "Zip contents:"
    echo "  Nuvio.exe"
    echo "  app/"
    echo "  runtime/"
    exit 0
fi

# Create the zip file
echo "Creating zip file..."
(cd "$build_dir" && zip -r "$zip_path" Nuvio.exe app runtime >/dev/null)

# Add the Windows launcher script
zip -j "$zip_path" "$script_dir/windows/run-nuvio.bat" >/dev/null 2>&1 || true

if [[ ! -f "$zip_path" ]]; then
    error "Failed to create zip file at $zip_path"
fi

zip_size=$(du -h "$zip_path" | cut -f1)
echo "Zip created: $zip_size"

# Create annotated tag
echo "Creating tag '$next_version'..."
tag_message="Windows Pre-release $next_version

This is a pre-release build for testing and early access.
SmartScreen warning may appear on first run; code signing is not enabled yet."

git -C "$repo_root" tag -a "$next_version" -m "$tag_message"

# Push tag
echo "Pushing tag..."
git -C "$repo_root" push origin "$next_version"

# Check GitHub CLI and upload as pre-release
echo "Creating pre-release on GitHub..."
if ! command -v gh &> /dev/null; then
    error "GitHub CLI (gh) is not installed or not in PATH"
fi

notes_file="$script_dir/release-notes-preamble.md"
if [[ ! -f "$notes_file" ]]; then
    error "Release notes template missing: $notes_file"
fi

gh release create "$next_version" \
    --title "Windows Pre-release $next_version" \
    --prerelease \
    --notes-file "$notes_file" \
    "$zip_path" \
    -R kheniparth/NuvioDesktop

# Verify release
echo ""
echo "Release verification:"
gh release view "$next_version" --json tagName,isPrerelease,assets -R kheniparth/NuvioDesktop
