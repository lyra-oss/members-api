#!/usr/bin/env bash
# Regenerates everything that is derived from the application's own OpenAPI description (target/openapi.json, written
# by OpenApiExportTest) - the single source of truth, so the API is never defined twice:
#
#   * postman/collections/Lyra Members API   the Postman collection, in Postman's folder (v3) format
#   * postman/specs/Lyra Members API         the OpenAPI description itself, for Postman's Spec Hub
#   * postman/mocks/Lyra Members API         a stateful mock of the API, generated from that description
#   * src/test/k6/generated/lyraMembersAPI.ts  the typed client the k6 performance scripts import
#   * security/permissions.json              the permissions and their descriptions, which Terraform grants to roles
#
# The Postman collection is built by PostmanCollectionGenerator (test sources, unit-tested) from the OpenAPI
# description plus src/test/resources/postman/scenarios.yaml (the hand-written stories), then converted to the folder
# format by the Postman CLI.
#
# Usage:
#   scripts/generate-api-artifacts.sh          Regenerate and overwrite the committed files. Run this after changing
#                                               the API (controllers, request/response records, security
#                                               requirements, OpenApiConfiguration) or src/test/resources/postman/scenarios.yaml, and
#                                               commit the result.
#   scripts/generate-api-artifacts.sh --check  Regenerate into a temporary directory and compare, without overwriting
#                                               anything. Fails if the committed files differ. Used by the pre-push
#                                               hook and by CI to catch a forgotten regeneration.
#
# Every generator here is deterministic (same input, same bytes), so --check is a plain diff.
set -euo pipefail
cd "$(dirname "$0")/.."

collection_name="Lyra Members API"
collection_dir="postman/collections/$collection_name"
spec_dir="postman/specs/$collection_name"
mock_dir="postman/mocks/$collection_name"
k6_client=src/test/k6/generated/lyraMembersAPI.ts
permissions=security/permissions.json

check=false
[[ ${1:-} == "--check" ]] && check=true

workdir=$(mktemp -d)
trap 'rm -rf "$workdir"' EXIT

# Export the OpenAPI description (target/openapi.json) and the Postman collection generated from it
# (target/postman/collection.json), unless both are already newer than everything that can change them (CI has just
# produced them by running the whole test suite). The build cache is off because it skips the executions that set the
# test JVM's arguments, which makes the forked JVM fail to start.
if [[ ! -f target/openapi.json || ! -f target/postman/collection.json ]] ||
   [[ -n "$(find src/main src/test/java/edu/lyra/members/api/postman src/test/resources/postman pom.xml \
                -newer target/postman/collection.json -print -quit)" ]]; then
  ./mvnw -q -Dmaven.build.cache.enabled=false -Dcheckstyle.skip=true \
      -Dtest=OpenApiExportTest,PostmanCollectionExportTest test
fi

command -v jq >/dev/null || { echo "jq is needed to extract the specification and the permissions." >&2; exit 1; }

# --- Postman collection -------------------------------------------------------------------------------------------
postman=postman
# No version is pinned: the collection has been byte-identical across CLI releases. CI installs the latest through
# Postman's GitHub Action (.github/actions/setup-postman-cli); locally, any recent release will do.
"$postman" --version >/dev/null 2>&1 || {
  echo "The Postman CLI isn't installed. See https://learning.postman.com/docs/postman-cli/postman-cli-installation/" >&2
  exit 1
}
"$postman" collection migrate target/postman/collection.json -o "$workdir/collections/$collection_name" >/dev/null
"$postman" collection lint "$workdir/collections/$collection_name" >/dev/null

# --- Specification ------------------------------------------------------------------------------------------------
# Laid out as in the repository, because the mock records the relative path of the description it comes from.
mkdir -p "$workdir/$spec_dir" "$workdir/$mock_dir"
jq . target/openapi.json > "$workdir/$spec_dir/index.json"
# Only the syntax: the governance rules need a login and an Enterprise plan.
"$postman" spec lint "$workdir/$spec_dir/index.json" --issueType syntax --report-events=false >/dev/null

# --- Mock ---------------------------------------------------------------------------------------------------------
# A new mock gets a random id, so the committed one is updated, which keeps its id. --force replaces its handler even if
# it was edited by hand, so --check reports the edit.
mock_options=(--mode stateful)
if [[ -f "$mock_dir/config.yaml" ]]; then
  cp "$mock_dir"/* "$workdir/$mock_dir/"
  mock_options+=(--update "$workdir/$mock_dir" --force)
else
  mock_options+=(--name "$collection_name" --output "$workdir/$mock_dir")
fi
# The log holds a warning for each resource without a "create" operation, which the mock answers with its example.
"$postman" mock generate "$workdir/$spec_dir/index.json" "${mock_options[@]}" >"$workdir/mock.log" 2>&1 ||
  { cat "$workdir/mock.log" >&2; exit 1; }
# Without the CLI's version, which would make the file stale on every release of the CLI.
grep -v '^    version: ' "$workdir/$mock_dir/config.yaml" > "$workdir/mock-config.yaml"
mv "$workdir/mock-config.yaml" "$workdir/$mock_dir/config.yaml"

# --- k6 client ----------------------------------------------------------------------------------------------------
# The output directory must not already exist - openapi-to-k6 silently generates nothing (exit 0) otherwise - so it's
# a fresh subdirectory of workdir, never workdir itself.
npx --yes @grafana/openapi-to-k6@0.4.1 target/openapi.json "$workdir/k6" --disable-analytics >/dev/null
# @ts-nocheck: the tool's own output doesn't type-check cleanly against @types/k6 under strict mode (its response
# bodies are typed as the narrow response model, but @types/k6's Response#json() actually returns
# ArrayBuffer | JSONValue) - not something to hand-patch in generated code we don't own. Everything that actually
# imports and calls this client (src/test/k6/support.ts) is still fully type-checked as normal.
{ echo "// @ts-nocheck"; cat "$workdir/k6/lyraMembersAPI.ts"; } > "$workdir/k6-client.ts"

# --- Permissions --------------------------------------------------------------------------------------------------
# The permissions are the scopes of the OpenAPI description, so the code is the only place that names them.
jq -S '.components.securitySchemes.oauth2.flows.password.scopes' target/openapi.json > "$workdir/permissions.json"

# --- Formatting ---------------------------------------------------------------------------------------------------
# The same .editorconfig rules the pre-commit hook applies, so formatting a commit can never make these files stale.
cp pom.xml .editorconfig "$workdir/"
./mvnw -B -q -f "$workdir/pom.xml" editorconfig:format -Deditorconfig.includes='collections/**,k6-client.ts'

if [[ $check == true ]]; then
  stale=false
  diff -ru "$collection_dir" "$workdir/collections/$collection_name" || stale=true
  diff -ru "$spec_dir" "$workdir/$spec_dir" || stale=true
  diff -ru "$mock_dir" "$workdir/$mock_dir" || stale=true
  diff -u "$k6_client" "$workdir/k6-client.ts" || stale=true
  diff -u "$permissions" "$workdir/permissions.json" || stale=true
  if [[ $stale == true ]]; then
    echo "The committed Postman files, k6 client and/or permissions don't match the application's current API." >&2
    echo "Run scripts/generate-api-artifacts.sh and commit the result." >&2
    exit 1
  fi
  echo "The Postman collection, specification and mock, the k6 client and the permissions are up to date."
else
  rm -rf "$collection_dir" "$spec_dir" "$mock_dir"
  mkdir -p "$(dirname "$collection_dir")" "$(dirname "$spec_dir")" "$(dirname "$mock_dir")"
  cp -R "$workdir/collections/$collection_name" "$collection_dir"
  cp -R "$workdir/$spec_dir" "$spec_dir"
  cp -R "$workdir/$mock_dir" "$mock_dir"
  mv "$workdir/k6-client.ts" "$k6_client"
  mv "$workdir/permissions.json" "$permissions"
  echo "Wrote $collection_dir, $spec_dir, $mock_dir, $k6_client and $permissions"
fi
