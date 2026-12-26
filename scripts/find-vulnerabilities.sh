#!/usr/bin/env bash
# Finds the vulnerable libraries that a new version fixes, for snyk-weekly-fix.yml, and writes them to
# vulnerability-findings.json. Grype and Snyk both look, because each knows some that the other does not: Grype's data
# is public, and Snyk has people who add a vulnerability before the public data says which versions have it. Without a
# SNYK_TOKEN, only Grype looks.
#
# Usage: scripts/find-vulnerabilities.sh
set -euo pipefail
scan=$(cd "$(dirname "$0")" && pwd)/scan-dependencies.sh
cd "$(git rev-parse --show-toplevel)"

# A fix that is not released yet (a milestone, a release candidate) is none: it would start the weekly work for nothing.
released='def released: map(select(test("(?i)[-.](m|alpha|beta|rc|snapshot|ea)[-.]?[0-9]*$") | not));'

mkdir -p target
echo '[]' > target/snyk-findings.json
if [[ -n ${SNYK_TOKEN:-} ]]; then
  snyk=$(command -v snyk || ./scripts/install-tool.sh snyk)
  status=0
  "$snyk" test --json-file-output=target/snyk.json || status=$?
  # 1 says that there are vulnerabilities. Anything else is a failure: a bad token, or no network.
  if [[ $status -gt 1 ]]; then
    echo "Snyk failed with exit code $status" >&2
    exit "$status"
  fi
  jq "$released"'
    [if type == "array" then .[] else . end | .vulnerabilities[]?]
    | group_by([.id, .packageName, .version])
    | map({id: .[0].id, title: .[0].title, severity: .[0].severity, package: .[0].packageName, version: .[0].version,
           cves: (.[0].identifiers.CVE // []), fixedIn: (.[0].fixedIn // [] | released),
           paths: (map(.from[1:] | join(" > ")) | unique)})' target/snyk.json > target/snyk-findings.json
else
  echo "::notice::There is no SNYK_TOKEN: only Grype looks for vulnerabilities"
fi

"$scan" HEAD
jq --slurpfile snyk target/snyk-findings.json "$released"'
  [.matches[] | (.artifact.purl | capture("^pkg:maven/(?<group>[^/]+)/(?<name>[^@]+)@")) as $library
   | {id: .vulnerability.id, title: (.vulnerability.description // ""),
      severity: (.vulnerability.severity | ascii_downcase),
      package: "\($library.group):\($library.name)", version: .artifact.version,
      cves: ([.vulnerability.id, .relatedVulnerabilities[]?.id] | map(select(startswith("CVE-"))) | unique),
      fixedIn: (.vulnerability.fix.versions // [] | released), paths: []}] | unique_by([.package, .version, .cves]) as $grype
  | $snyk[0] as $snyk
  | $snyk + [$grype[] | . as $found
             | select(any($snyk[]; .package == $found.package and any(.cves[]; IN($found.cves[]))) | not)]
  | map(select(.fixedIn != []))' target/grype.json > vulnerability-findings.json
echo "Vulnerable libraries that can be fixed: $(jq length vulnerability-findings.json)"
