#!/usr/bin/env bash
# Stop hook: before Claude finishes with uncommitted changes, runs the Maven validate phase (Checkstyle, enforcer) and
# the EditorConfig check. A failure is sent back to Claude once; stop_hook_active prevents an endless loop.
set -euo pipefail

input=$(cat)
grep -qE '"stop_hook_active"[[:space:]]*:[[:space:]]*true' <<<"$input" && exit 0
cd "${CLAUDE_PROJECT_DIR:?}"
[ -n "$(git status --porcelain)" ] || exit 0

if ! log=$(./mvnw -B -q -Dmaven.build.cache.enabled=false validate editorconfig:check 2>&1); then
  echo "./mvnw validate editorconfig:check failed. Fix what your changes caused, or say why you can't:" >&2
  tail -40 <<<"$log" >&2
  exit 2
fi
