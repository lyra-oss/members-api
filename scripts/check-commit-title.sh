#!/usr/bin/env bash
# Checks that a commit or pull request title follows Conventional Commits. Shared by .githooks/commit-msg and the
# pull request title workflow, so both apply the same rule.
#
# Usage: scripts/check-commit-title.sh "<title>"
set -euo pipefail

title=${1:-}
types='build|chore|ci|docs|feat|fix|perf|refactor|revert|style|test'
pattern="^($types)(\([^()]+\))?!?: [^ ].*"

if ! [[ "$title" =~ $pattern ]]; then
  echo "Not a Conventional Commits title: $title" >&2
  echo "Expected <type>(<optional scope>): <description>, with type one of: ${types//|/, }." >&2
  exit 1
fi
