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
# Squawk reads PostgreSQL's SQL, so it gets each migration as PostgreSQL does: with nothing where ${async} is.
#
# Usage: scripts/lint-migrations.sh
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

squawk=$(realpath "$(command -v squawk || ./scripts/install-tool.sh squawk)")
migrations=src/main/resources/db/migration
copy=$(mktemp -d)
trap 'rm -rf "$copy"' EXIT
mkdir -p "$copy/$migrations"
cp .squawk.toml "$copy"
for migration in "$migrations"/*.sql; do
  sed 's/ ${async}//g' "$migration" >"$copy/$migration"
done

cd "$copy"
"$squawk" "$migrations"/*.sql
