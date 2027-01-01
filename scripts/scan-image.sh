#!/usr/bin/env bash
# Looks for known vulnerabilities in the system packages of an image with OSV-Scanner (https://osv.dev, which has the
# distribution's own data), and fails on a high or critical one (CVSS 7.0 or more) that the distribution has already
# fixed.
# osv-scanner.toml holds what is accepted, and until when. The results also go to target/osv-image.sarif, for GitHub's
# code scanning.
#
# Usage: scripts/scan-image.sh <reference>
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

reference=${1:?Usage: $0 <reference>}
limit=7.0
osv_scanner=$(command -v osv-scanner || ./scripts/install-tool.sh osv-scanner)

# Exit code 1 says that there are vulnerabilities. Whether that is a failure is decided below. The plugin "baseimage"
# asks another service for the name of the base image. It does not know ours, and its failure would be the scan's.
scan() {
  local status=0
  "$osv_scanner" scan image "$reference" --config osv-scanner.toml --x-disable-plugins baseimage "$@" || status=$?
  if [[ $status -gt 1 ]]; then
    echo "OSV-Scanner failed with exit code $status" >&2
    exit "$status"
  fi
}

mkdir -p target
scan # For a person, in the log.
scan --verbosity error --format json > target/osv-image.json
# GitHub only shows a finding that is in a file of the repository: the pom says how the image is built. There, those of
# two packages with one source (libssl and openssl) say the same, and one is enough.
scan --verbosity error --format sarif | jq '
  (.runs[].results[].locations[].physicalLocation.artifactLocation) |= {uri: "pom.xml"}
  | .runs[].results |= unique_by([.ruleId, .message.text])
  | del(.runs[].artifacts)
  | del(.runs[].tool.driver.rules[]?.properties["security-severity"]? | select(. == null or . == ""))' \
  > target/osv-image.sarif

# A later release of the distribution can have a fix that the one of the image does not: that is none.
fixable=$(jq -r --argjson limit "$limit" '
  .results[]?.packages[] | .package as $package | .vulnerabilities as $all
  | .groups[] | select((.max_severity | tonumber? // 0) >= $limit) | .ids as $ids
  | [$all[] | select(.id | IN($ids[])) | .affected[]?
     | select(.package.name == $package.name and (.package.ecosystem | startswith($package.ecosystem)))
     | .ranges[]?.events[]?.fixed // empty] | unique
  | select(length > 0) | "\($package.name) \($package.version): \($ids[0]), fixed in \(join(", "))"' \
  target/osv-image.json | sort -u)
if [[ -n $fixable ]]; then
  printf '::error::The image has high or critical vulnerabilities that are already fixed:\n%s\n' "$fixable"
  exit 1
fi
