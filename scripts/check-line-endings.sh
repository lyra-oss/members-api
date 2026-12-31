#!/usr/bin/env bash
# Fails when Git stores a file with Windows line endings. .gitattributes has Git convert them on commit, but a tool that
# writes through GitHub's API, as Dependabot does, gets past it (README, "Code formatting").
set -euo pipefail

stored=$(git ls-files --eol)
if found=$(grep -E '^i/(crlf|mixed)' <<< "$stored"); then
  printf 'Stored with Windows line endings:\n%s\n' "$found" >&2
  echo 'Run "git add --renormalize ." and commit.' >&2
  exit 1
fi
