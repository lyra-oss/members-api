#!/usr/bin/env bash
# Looks for security flaws in the workflows, the actions and dependabot.yml with zizmor. actionlint checks that they are
# right; this, that they are safe. Needs Docker.
#
# In GitHub Actions, with the token of the job, zizmor also asks GitHub about the actions that they use (is the pinned
# commit one of theirs, and has it a known flaw?). Anywhere else it sends nothing: a token of a person never reaches it.
#
# Usage: scripts/scan-workflows.sh
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

network=none run=(--rm -T) options=(--offline)
if [[ ${GITHUB_ACTIONS:-} == true && -n ${GH_TOKEN:-} ]]; then network=bridge run+=(--env GH_TOKEN) options=(); fi

ZIZMOR_NETWORK=$network docker compose -f scripts/scanners/compose.yml run "${run[@]}" zizmor \
  ${options[@]+"${options[@]}"} .
