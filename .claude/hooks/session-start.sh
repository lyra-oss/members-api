#!/usr/bin/env bash
# SessionStart hook, for cloud sessions alone: starts Docker, which the contract test and the scan of infra/ need, and
# sets origin/HEAD, which /security-review compares with. What fails is reported and the session goes on.
set -euo pipefail

[ "${CLAUDE_CODE_REMOTE:-}" = true ] || exit 0
cd "${CLAUDE_PROJECT_DIR:?}"

git remote set-head origin main >/dev/null ||
  echo "origin/HEAD is not set: run 'git fetch origin main' and 'git remote set-head origin main'."

docker info >/dev/null 2>&1 && exit 0
# In a session of its own, and with no stream of the hook's, so that it outlives the hook.
setsid nohup dockerd </dev/null >/tmp/dockerd.log 2>&1 &
for _ in $(seq 30); do
  docker info >/dev/null 2>&1 && exit 0
  sleep 1
done
echo "Docker did not start: read /tmp/dockerd.log."
