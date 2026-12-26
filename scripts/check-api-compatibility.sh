#!/usr/bin/env bash
# Fails when a change of the API breaks the clients of its version (a path that is gone, a field that became required, a
# response without one it had) and no commit says so. It compares the committed specification, which CI holds to the
# application, with the one before the change, using oasdiff.
#
# A change that breaks clients on purpose says it as Conventional Commits do, in one of its commits: "!" after the type
# ("feat!: ...") or a "BREAKING CHANGE: ..." line. A new major version (/v1) breaks nobody: the one before stays live.
#
# Usage: scripts/check-api-compatibility.sh [base]      (default: origin/main)
set -euo pipefail

specification="postman/specs/Lyra Members API/index.json"
base=$(git merge-base "${1:-origin/main}" HEAD)
before=$(mktemp)
trap 'rm -f "$before"' EXIT
git show "$base:$specification" > "$before"

major() { local file=$1; jq -r .info.version "$file"; }
if [[ $(major "$before") != "$(major "$specification")" ]]; then
  echo "A new major version of the API: $(major "$specification")"
  exit 0
fi

oasdiff=$(command -v oasdiff || "$(dirname "$0")/install-tool.sh" oasdiff)
status=0
"$oasdiff" breaking --fail-on ERR "$before" "$specification" || status=$?
# Any other status but 0 is oasdiff's own failure.
if [[ $status -ne 1 ]]; then exit "$status"; fi

# A squash merge lists the titles of the commits as "* title".
declared=$(git log --format='%h %s' --extended-regexp --grep='^(\* )?[a-z]+(\([^)]*\))?!: ' \
  --grep='^BREAKING[ -]CHANGE: ' "$base..HEAD")
if [[ -z $declared ]]; then
  echo "This breaks the clients of $(major "$specification"). If it is on purpose, say so in a commit: 'feat!: ...'" >&2
  exit 1
fi
printf 'Declared as a breaking change by:\n%s\n' "$declared"
