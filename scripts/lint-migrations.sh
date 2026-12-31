#!/usr/bin/env bash
# Finds what would stop or break the versions of the application that are live while a migration runs: a lock that waits
# for a whole table, a column that they don't know and that is required, a rename. Squawk looks at the statements alone,
# without a database; .squawk.toml says which of its rules count.
#
# A finding that is on purpose (a drop, once no live version uses it) is accepted in the migration, above the statement,
# with the reason on a line of its own:
#   -- v0 is retired, and v1 never had the column.
#   -- squawk-ignore ban-drop-column
#
# Flyway runs a migration in a transaction, unless it builds or drops an index concurrently: such a migration is linted
# as running outside one, so it has to be safe to run again after it failed halfway.
#
# Usage: scripts/lint-migrations.sh
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

squawk=$(command -v squawk || ./scripts/install-tool.sh squawk)
inside=()
outside=()
for migration in src/main/resources/db/migration/*.sql; do
  if grep -qiE '^[^-]*\bindex +concurrently\b' "$migration"; then
    outside+=("$migration")
  else
    inside+=("$migration")
  fi
done

status=0
"$squawk" "${inside[@]}" || status=1
if ((${#outside[@]})); then
  "$squawk" --no-assume-in-transaction "${outside[@]}" || status=1
fi
exit "$status"
