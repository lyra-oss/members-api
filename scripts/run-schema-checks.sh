#!/usr/bin/env bash
# Runs the schema checks: the migrations against the entities, what the entities still need, the migrations on
# tables with rows, and what one that fails says. They need Docker. CI runs them with the other integration tests,
# and NewMigration.java runs one of them.
#
# Usage: scripts/run-schema-checks.sh [test classes, separated by commas]      (default: all of them)
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
exec ./mvnw -B -Dmaven.build.cache.enabled=false -Dtest=NONE -Dsurefire.failIfNoSpecifiedTests=false \
  -Dit.test="${1:-MigrationsMatchEntitiesIT,MigrationDraftIT,MigrationsKeepDataIT,MigrationErrorsIT}" \
  -Djacoco.skip=true -Dmaven.javadoc.skip=true -Dcyclonedx.skip=true verify
