#!/usr/bin/env bash
# Drives the Auth0 Stack (infra/auth0) in HCP Terraform.
#
#   auth0-stack.sh plan    speculative upload: prints what the deployments would change, changes nothing
#   auth0-stack.sh apply   uploads, approves the rounds the Stack needs and waits until it has converged
#
# Needs what scripts/hcp-stack.sh does.
set -euo pipefail

stack=auth0
# shellcheck source=scripts/hcp-stack.sh
source "$(dirname "$0")/hcp-stack.sh"
cd "$(dirname "$0")/../infra/auth0"

# Leaves in `runs` the newest run of each deployment group of the configuration, i.e. one per deployment.
runs_of_the_upload() {
  local groups group run
  groups=$(get "stack-configurations/$configuration/stack-deployment-groups" | jq -r '.data[].id')
  runs=()
  for group in $groups; do
    run=$(latest_run "$group")
    runs+=("$run")
  done
}

# Waits for the first plan of a run and prints what it changes.
describe_plan() {
  local run=$1 plan step status='' description
  until [[ $status =~ ^(completed|pending-operator)$ ]]; do
    plan=$(steps "$run" | jq -r 'map(select(.type == "plan")) | first // {} | "\(.id) \(.status)"')
    read -r step status <<< "$plan"
    if [[ $status == failed ]]; then
      terraform stacks diagnostics -id="$step" || true
      fail "A plan failed."
    fi
    [[ $status =~ ^(completed|pending-operator)$ ]] || sleep 5
  done
  description=$(artifact "$step" plan-description)
  jq -r '"\(.resource_instances | length) resources:"' <<< "$description"
  jq -r "$changes" <<< "$description"
}

plan() {
  init
  upload -speculative
  runs_of_the_upload
  for run in "${runs[@]}"; do describe_plan "$run"; done
}

apply() {
  init
  upload
  runs_of_the_upload
  for run in "${runs[@]}"; do finish "$run"; done
}

case ${1:-} in
  plan) plan ;;
  apply) apply ;;
  *) echo "usage: $0 plan | apply" >&2; exit 2 ;;
esac
