#!/usr/bin/env bash
# Fails when a change edits, renames or deletes a migration that its base already has: that one has run, or will run, on
# a database, and a changed copy would leave databases with different schemas under one version (Flyway's checksum only
# catches that on a database that already ran it). The pre-commit hook checks the same on the staged files, but it is
# opt-in and can be skipped, and a change made in the browser never passes it.
#
# Usage: scripts/check-applied-migrations.sh [base]      (default: origin/main)
set -euo pipefail

base=${1:-origin/main}
migrations=src/main/resources/db/migration
failures=()

while IFS=$'\t' read -r status path; do
  if [[ $status != A ]]; then
    failures+=("$path ($status)")
  fi
done < <(git diff --name-status --no-renames "$base...HEAD" -- "$migrations")

if [[ ${#failures[@]} -gt 0 ]]; then
  echo "These migrations are on $base, so they have run: write a new migration instead of changing them." >&2
  printf '  %s\n' "${failures[@]}" >&2
  exit 1
fi
