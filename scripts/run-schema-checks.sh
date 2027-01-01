#!/usr/bin/env bash
# Runs the schema checks: the migrations against the entities, what the entities still need, and the migrations on
# tables with rows. They need Docker. The migration writer of CI
# (dependabot-fix.yml) and the person writing a migration use the same command, and NewMigration.java runs one of them.
#
# Usage: scripts/run-schema-checks.sh [test classes, separated by commas]      (default: all of them)
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
exec ./mvnw -B -Dmaven.build.cache.enabled=false -Dtest=NONE -Dsurefire.failIfNoSpecifiedTests=false \
  -Dit.test="${1:-MigrationsMatchEntitiesIT,MigrationDraftIT,MigrationsKeepDataIT}" \
  -Djacoco.skip=true -Dmaven.javadoc.skip=true -Dcyclonedx.skip=true verify
