#!/usr/bin/env bash
# Fails when a change edits, renames or deletes a migration that its base already has, or when a migration differs from
# the one of the same name in a release (a v* tag): that one has run, or will run, on a database, and a changed copy
# would leave databases with different schemas under one version (Flyway's checksum only catches that on a database that
# already ran it). The pre-commit hook checks the base's on the staged files, but it is opt-in and can be skipped, and a
# change made in the browser never passes it.
#
# Usage: scripts/check-applied-migrations.sh [base]      (default: origin/main)
set -euo pipefail

base=${1:-origin/main}
migrations=src/main/resources/db/migration
failures=()

# What replaced-migrations.txt names, by content and file name, may change: no database ran it.
while read -r _ _ old _ status path; do
  if [[ $status != A ]] && ! grep -qsxF "$old ${path##*/}" scripts/replaced-migrations.txt; then
    failures+=("$path ($status)")
  fi
done < <(git diff --raw --no-abbrev --no-renames "$base...HEAD" -- "$migrations")

# A release's migrations may not all be on the base yet (a fix on a release branch), so only those that differ count.
while IFS= read -r tag; do
  while IFS= read -r path; do
    failures+=("$path (not as in $tag)")
  done < <(git diff --name-only --no-renames --diff-filter=M "$tag" HEAD -- "$migrations")
done < <(git tag --list 'v*')

if [[ ${#failures[@]} -gt 0 ]]; then
  echo "These migrations are on $base or in a release, so they have run: write a new one instead of changing them." >&2
  printf '  %s\n' "${failures[@]}" >&2
  exit 1
fi
