#!/usr/bin/env bash
# Checks the workflows and actions with actionlint, which also runs shellcheck over every "run" script.
#
# actionlint 1.7.12 does not know "$/", GitHub's syntax for an action or a workflow of this repository, and rejects it.
# So it checks a copy of .github where "$/" reads "./", which it knows: it then still checks what each call gives and
# takes. Give actionlint the repository itself once it reads "$/".
#
# Usage: scripts/lint-workflows.sh [actionlint]      (default: the version of scripts/install-tool.sh)
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

actionlint=${1:-$(./scripts/install-tool.sh actionlint)}
copy=$(mktemp -d)
trap 'rm -rf "$copy"' EXIT
cp -R .github "$copy"
# actionlint looks for the root of a repository.
git init --quiet "$copy"
find "$copy/.github" -name '*.yml' -exec sed -i.orig 's#uses: \$/#uses: ./#' {} +
cd "$copy"
"$actionlint" -color
