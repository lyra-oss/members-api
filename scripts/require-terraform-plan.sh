#!/usr/bin/env bash
# No Terraform is applied without a plan that already ran well. The merge queue plans the very commit that becomes main
# (terraform.yml), so that commit says whether it did: a commit that did not come through the queue has no such plan.
#
# Needs GITHUB_REPOSITORY, GITHUB_SHA and "gh" with a token that can read checks.
set -euo pipefail

: "${GITHUB_REPOSITORY:?}" "${GITHUB_SHA:?}"

# "all": the run of main skips its own "Plan", which would hide the one of the queue. It is the check of the job "Plan"
# that ci.yml calls "Terraform".
planned=$(gh api -X GET "repos/$GITHUB_REPOSITORY/commits/$GITHUB_SHA/check-runs" \
  -f check_name='Terraform / Plan' -f filter=all \
  --jq '[.check_runs[] | select(.conclusion == "success" and .app.slug == "github-actions")] | length')

if [[ $planned -eq 0 ]]; then
  echo "::error::No plan of Terraform succeeded on $GITHUB_SHA, so nothing is applied. Take the change through a" \
    "pull request and the merge queue, or plan and apply by hand (docs/infrastructure.md)." >&2
  exit 1
fi
echo "The plan of Terraform succeeded on $GITHUB_SHA."
