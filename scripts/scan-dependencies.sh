#!/usr/bin/env bash
# Looks for known vulnerabilities in the libraries that the application ships (the SBOM that Maven writes) with Grype
# (https://github.com/anchore/grype), and fails when the change brings one that was not there before. The others are
# only reported: they are nobody's change, and weekly-vulnerability-fix.yml fixes them. .grype.yaml holds what is
# accepted. The results also go to target/grype.json and, for GitHub's code scanning, to target/grype.sarif.
#
# Usage: scripts/scan-dependencies.sh [base]      (default: origin/main)
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

sbom=target/classes/META-INF/sbom/application.cdx.json
base=$(git merge-base "${1:-origin/main}" HEAD)
grype=$(command -v grype || ./scripts/install-tool.sh grype)

write_sbom() { ./mvnw -B -q generate-resources -Dmaven.build.cache.enabled=false; }

write_sbom
"$grype" "sbom:$sbom" --output table --output json=target/grype.json --output sarif=target/grype.sarif.raw
# GitHub only shows a finding that is in a file of the repository, and refuses a severity that is no number.
jq '(.runs[].results[]?.locations[]?.physicalLocation.artifactLocation) |= {uri: "pom.xml"}
  | del(.runs[].tool.driver.rules[]?.properties["security-severity"]? | select(. == null or . == ""))' \
  target/grype.sarif.raw > target/grype.sarif

if git diff --quiet "$base" -- pom.xml; then
  echo "The dependencies are those of $base"
  exit 0
fi

before=$(mktemp -d)
trap 'git worktree remove --force "$before/base"; rm -rf "$before"' EXIT
git worktree add --quiet --detach "$before/base" "$base"
(cd "$before/base" && write_sbom)
"$grype" --quiet "sbom:$before/base/$sbom" --output json > "$before/grype.json"
new=$(jq -r --slurpfile before "$before/grype.json" '
  def key: "\(.artifact.name) \(.vulnerability.id)";
  ([$before[].matches[] | key] | unique) as $known
  | [.matches[] | select(key | IN($known[]) | not)] | unique_by(key)[]
  | "\(.artifact.name) \(.artifact.version): \(.vulnerability.id) (\(.vulnerability.severity)), "
    + if .vulnerability.fix.state == "fixed" then "fixed in \(.vulnerability.fix.versions | join(", "))"
      else "with no fix" end' target/grype.json)
if [[ -n $new ]]; then
  printf '::error::This change brings vulnerabilities that were not there before:\n%s\n' "$new"
  exit 1
fi
