#!/usr/bin/env bash
# Looks for secrets with gitleaks: in every commit that leads to HEAD, and in the files as they are now, committed or
# not (ignored files aside). GitHub's push protection knows the tokens of the providers that it lists. gitleaks also
# finds what only looks like a secret: a password, a key or a connection string. Needs Docker. What it finds is not
# printed: the log of a public repository is public too.
#
# Usage: scripts/scan-secrets.sh
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

# The files of the working tree alone: a directory scan of the repository would read target/ and node_modules too.
tree=$(mktemp -d) log=$(mktemp)
trap 'rm -rf "$tree" "$log"' EXIT
git ls-files -z --cached --others --exclude-standard |
  while IFS= read -r -d '' file; do
    if [[ -f $file && ! -L $file ]]; then printf '%s\0' "$file"; fi
  done |
  tar -cf - --null -T - | tar -xf - -C "$tree"

# In a worktree, ".git" only names the directory that holds the history.
history=()
common=$(cd "$(git rev-parse --git-common-dir)" && pwd)
if [[ $common != "$PWD"/* ]]; then history=(--volume "$common:$common:ro"); fi

# gitleaks ends with success when git fails, having scanned nothing: only its log says so.
scan() {
  docker compose -f scripts/scanners/compose.yml run --rm -T "$@" --redact --verbose --no-banner --no-color 2>&1 |
    tee "$log" && ! grep -q ' ERR ' "$log"
}
status=0
scan ${history[@]+"${history[@]}"} gitleaks git --log-opts=HEAD /repo || status=1
scan --volume "$tree:/tree:ro" --workdir /tree gitleaks dir . || status=1
exit "$status"
