#!/usr/bin/env bash
# Build/verify YTRust on GitHub runners instead of this machine.
#
#   tools/ci-build.sh                 # compile + test the current HEAD
#   tools/ci-build.sh --package       # also build the portable ZIP + setup.exe
#   tools/ci-build.sh --download DIR  # put the artifacts in DIR (default ~/dist)
#
# The working tree is pushed to the throwaway branch ci/check, so no local
# cargo/rustc ever runs and ~10 GB of target/ never lands on this disk.
set -euo pipefail

REPO="${YTRUST_REPO:-zuher5/YTRust}"
WORKFLOW="windows.yml"
BRANCH="ci/check"
PACKAGE=false
DEST="$HOME/dist"

while [ $# -gt 0 ]; do
  case "$1" in
    --package) PACKAGE=true; shift ;;
    --download) DEST="${2:?--download needs a directory}"; shift 2 ;;
    -h|--help) sed -n '2,9p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "unknown argument: $1" >&2; exit 2 ;;
  esac
done

command -v gh >/dev/null || { echo "gh is not installed" >&2; exit 1; }
cd "$(git rev-parse --show-toplevel)"

if ! git diff --quiet || ! git diff --cached --quiet; then
  echo "working tree is dirty; commit first so CI builds exactly what you have" >&2
  exit 1
fi

echo "==> pushing $(git rev-parse --short HEAD) to $BRANCH"
git push --force origin "HEAD:refs/heads/$BRANCH"

echo "==> dispatching $WORKFLOW (package=$PACKAGE)"
# runs queued before this point belong to earlier dispatches, not to us
START=$(date -u +%s)
gh workflow run "$WORKFLOW" --ref "$BRANCH" -R "$REPO" -f package="$PACKAGE"

for _ in $(seq 1 40); do
  RUN=$(gh run list -w "$WORKFLOW" -b "$BRANCH" -L 20 --json databaseId,createdAt -R "$REPO" \
    --jq "[.[] | select((.createdAt|fromdateiso8601) >= $START)] | sort_by(.createdAt) | last | .databaseId" 2>/dev/null || true)
  [ -n "${RUN:-}" ] && [ "$RUN" != null ] && break
  RUN=""
  sleep 3
done
[ -n "${RUN:-}" ] || { echo "the run never appeared; check github.com/$REPO/actions" >&2; exit 1; }

echo "==> watching run $RUN (about 8-10 minutes)"
gh run watch "$RUN" -R "$REPO" --exit-status

if [ "$PACKAGE" = true ]; then
  mkdir -p "$DEST"
  echo "==> downloading windows-x64 to $DEST"
  gh run download "$RUN" -n windows-x64 -D "$DEST" -R "$REPO"
  ls -lh "$DEST"
fi

echo "==> build finished: https://github.com/$REPO/actions/runs/$RUN"
