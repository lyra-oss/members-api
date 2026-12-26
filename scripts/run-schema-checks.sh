#!/usr/bin/env bash
# Runs the schema checks: the migrations against the entities, what the entities still need, the migrations on tables
# with rows, and the adoption of a database Hibernate built. They need Docker. The migration writer of CI
# (dependabot-fix.yml) and the person writing a migration use the same command, and NewMigration.java runs one of them.
#
# Usage: scripts/run-schema-checks.sh [test classes, separated by commas]      (default: all of them)
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
exec ./mvnw -B -Dmaven.build.cache.enabled=false -Dtest=NONE -Dsurefire.failIfNoSpecifiedTests=false \
  -Dit.test="${1:-MigrationsMatchEntitiesIT,MigrationDraftIT,MigrationsKeepDataIT,LegacyDatabasesIT}" \
  -Djacoco.skip=true -Dmaven.javadoc.skip=true -Dcyclonedx.skip=true verify
