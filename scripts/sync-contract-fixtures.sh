#!/usr/bin/env bash
# Mirrors the server's recorded contract fixtures into this repo.
# Run from the app repo root.

# Default: obsolete fixtures are permanently deleted.
# ./scripts/sync-contract-fixtures.sh

# Preserve obsolete and replaced fixtures in contract-archive/.
# ./scripts/sync-contract-fixtures.sh --archive-removed

set -euo pipefail

# 1. Parse synchronization options
#    Default: preserve attributes and permanently delete obsolete fixtures.
#    --archive-removed: preserve obsolete/replaced fixtures in a separate archive.
ARCHIVE_REMOVED=false

for arg in "$@"; do
    case "$arg" in
        --archive-removed)
            ARCHIVE_REMOVED=true
            ;;
        *)
            echo "Error: unknown option: $arg" >&2
            echo "Usage: $0 [--archive-removed]" >&2
            exit 1
            ;;
    esac
done

# 2. Ask for the backend repository path
read -r -p "Path to the backend repository: " SERVER_REPO

if [[ -z "$SERVER_REPO" ]]; then
    echo "Error: backend repository path is required." >&2
    exit 1
fi

# 3. Resolve and validate the backend repository
SERVER_REPO="$(cd "$SERVER_REPO" && pwd)"

if ! git -C "$SERVER_REPO" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
    echo "Error: not a Git repository: $SERVER_REPO" >&2
    exit 1
fi

# 4. Define source, destination, and archive directories
SRC="$SERVER_REPO/src/test/resources/contract/"
DEST="app/src/test/resources/contract/"
ARCHIVE_ROOT="app/src/test/resources/contract-archive"

# 5. Validate directories
if [[ ! -d "$SRC" ]]; then
    echo "Error: no fixtures found at $SRC" >&2
    exit 1
fi

if [[ ! -d "app/src/test" ]]; then
    echo "Error: run this script from the Android repository root." >&2
    exit 1
fi

# 6. Capture the backend commit
SERVER_COMMIT="$(git -C "$SERVER_REPO" rev-parse HEAD)"

# 7. Configure synchronization behavior
#    --archive preserves attributes and copies recursively.
#    --delete removes destination files that no longer exist in the source.
#    --exclude keeps the generated SERVER_COMMIT file out of deletion.
RSYNC_FLAGS=(
    --archive
    --delete
    --exclude=/SERVER_COMMIT
)

if [[ "$ARCHIVE_REMOVED" == true ]]; then
    # --backup preserves files that are deleted or replaced.
    # --backup-dir moves those files into a separate archive directory.
    # Each synchronization gets its own uniquely named directory.
    mkdir -p "$ARCHIVE_ROOT"
    ARCHIVE_RUN_DIR="$(mktemp -d "$ARCHIVE_ROOT/$(date +%Y%m%d-%H%M%S)-XXXXXX")"
    ARCHIVE_RUN_DIR="$(cd "$ARCHIVE_RUN_DIR" && pwd)"

    RSYNC_FLAGS+=(
        --backup
        "--backup-dir=$ARCHIVE_RUN_DIR"
    )
fi

# 8. Synchronize backend contract fixtures
mkdir -p "$DEST"
rsync "${RSYNC_FLAGS[@]}" "$SRC" "$DEST"

# 9. Record the backend commit
printf '%s\n' "$SERVER_COMMIT" > "${DEST}SERVER_COMMIT"

# 10. Remove the archive directory if no files were archived
if [[ "$ARCHIVE_REMOVED" == true ]]; then
    rmdir "$ARCHIVE_RUN_DIR" 2>/dev/null || true
fi

# 11. Display synchronized changes
git status --short -- "$DEST" "$ARCHIVE_ROOT"
