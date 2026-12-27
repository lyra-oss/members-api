#!/usr/bin/env bash
# Finds the vulnerable libraries that a new version fixes, with Grype (scripts/scan-dependencies.sh), for
# weekly-vulnerability-fix.yml, and writes them to vulnerability-findings.json.
#
# Usage: scripts/find-vulnerabilities.sh
set -euo pipefail
scan=$(cd "$(dirname "$0")" && pwd)/scan-dependencies.sh
cd "$(git rev-parse --show-toplevel)"

"$scan" HEAD
# A fix that is not released yet (a milestone, a release candidate) is none: it would start the weekly work for nothing.
# Grype can have a vulnerability from two sources, and only one of them may know its fix.
jq 'def released: map(select(test("(?i)[-.](m|alpha|beta|rc|snapshot|ea)[-.]?[0-9]*$") | not));
  [.matches[] | (.artifact.purl | capture("^pkg:maven/(?<group>[^/]+)/(?<name>[^@]+)@")) as $library
   | {id: .vulnerability.id, title: (.vulnerability.description // ""),
      severity: (.vulnerability.severity | ascii_downcase),
      package: "\($library.group):\($library.name)", version: .artifact.version,
      cves: ([.vulnerability.id, .relatedVulnerabilities[]?.id] | map(select(startswith("CVE-"))) | unique),
      fixedIn: (.vulnerability.fix.versions // [] | released)}
   | select(.fixedIn != [])] | unique_by([.package, .version, .cves])' target/grype.json > vulnerability-findings.json
echo "Vulnerable libraries that can be fixed: $(jq length vulnerability-findings.json)"
