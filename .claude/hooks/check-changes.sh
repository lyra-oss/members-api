#!/usr/bin/env bash
# Stop hook: before Claude finishes with uncommitted changes, runs the checks that take seconds (check-changes.sh
# --quick). A failure is sent back to Claude once; stop_hook_active prevents an endless loop.
set -euo pipefail

input=$(cat)
grep -qE '"stop_hook_active"[[:space:]]*:[[:space:]]*true' <<<"$input" && exit 0
cd "${CLAUDE_PROJECT_DIR:?}"
[ -n "$(git status --porcelain)" ] || exit 0

if ! log=$(./scripts/check-changes.sh --quick 2>&1); then
  echo "scripts/check-changes.sh --quick failed. Fix what your changes caused, or say why you can't:" >&2
  tail -60 <<<"$log" >&2
  exit 2
fi
