#!/usr/bin/env bash
# Drives the Auth0 Stack (infra/auth0) in HCP Terraform.
#
#   auth0-stack.sh plan           speculative upload: prints what the deployments would change, changes nothing
#   auth0-stack.sh apply          uploads, approves the rounds the Stack needs and waits until it has converged
#
# Needs TF_CLOUD_ORGANIZATION, TF_CLOUD_PROJECT and TF_TOKEN_app_terraform_io (a token that can manage stacks), plus
# terraform, curl and jq.
set -euo pipefail

: "${TF_CLOUD_ORGANIZATION:?}" "${TF_CLOUD_PROJECT:?}" "${TF_TOKEN_app_terraform_io:?}"
stack=auth0
api=https://app.terraform.io/api/v2
max_rounds=${MAX_ROUNDS:-12}   # plans a run may ask approval for: more means that it never converges
cd "$(dirname "$0")/../infra/auth0"
target=(-organization-name="$TF_CLOUD_ORGANIZATION" -project-name="$TF_CLOUD_PROJECT" -stack-name="$stack")

auth=(-H "Authorization: Bearer $TF_TOKEN_app_terraform_io")
get() { curl -fsS "${auth[@]}" "$api/$1"; }
artifact() { curl -fsSL "${auth[@]}" "$api/stack-deployment-steps/$1/artifacts?name=$2"; }
# What a plan changes, one line per resource.
changes() {
  jq -r '.resource_instances|map(select(.change.actions[0]!="no-op"))|map("  \(.change.actions|join("+")) \(.address)")|.[]'
}
# One run per deployment of a configuration.
runs() {
  for group in $(get "stack-configurations/$1/stack-deployment-groups" | jq -r '.data[].id'); do
    get "stack-deployment-groups/$group/stack-deployment-runs" | jq -r '.data|sort_by(.attributes["created-at"])|last.id'
  done
}
steps() { get "stack-deployment-runs/$1/stack-deployment-steps" | jq -c '[.data[]|{id,type:.attributes["operation-type"],status:.attributes.status}]'; }
fail() { echo "::error::$*" >&2; exit 1; }

upload() {
  terraform stacks init > /dev/null
  terraform stacks configuration upload "${target[@]}" -json "$@" | jq -r 'select(.data.configuration_id).data.configuration_id'
}

wait_for_configuration() {
  until [[ $(get "stack-configurations/$1" | jq -r .data.attributes.status) =~ ^(completed|failed)$ ]]; do sleep 5; done
  if [[ $(get "stack-configurations/$1" | jq -r .data.attributes.status) == failed ]]; then
    terraform stacks diagnostics -id="$1" || true
    fail "The configuration $1 is not valid."
  fi
}

# Waits for the first plan of a run, prints what it changes and fails if it could not be made.
describe_plan() {
  local plan step description
  until step=$(steps "$1" | jq -c 'map(select(.type=="plan"))|first // {}') &&
    [[ $(jq -r '.status // ""' <<< "$step") =~ ^(completed|pending-operator|failed)$ ]]; do sleep 5; done
  plan=$(jq -r .id <<< "$step")
  [[ $(jq -r .status <<< "$step") != failed ]] || { terraform stacks diagnostics -id="$plan" || true; fail "A plan failed."; }
  description=$(artifact "$plan" plan-description)
  jq -r '"\(.resource_instances|length) resources:"' <<< "$description"
  changes <<< "$description"
}

plan() {
  local configuration run
  configuration=$(upload -speculative)
  wait_for_configuration "$configuration"
  for run in $(runs "$configuration"); do describe_plan "$run"; done
}

# Approves the plans a run waits for, until it succeeds. A Stack plans again after what it deferred, and each round
# asks for approval: one that keeps changing the same thing never ends, so after max_rounds it is cancelled.
apply() {
  local configuration run status step pending approved rounds
  configuration=$(upload)
  wait_for_configuration "$configuration"
  for run in $(runs "$configuration"); do
    approved='' rounds=0
    while status=$(get "stack-deployment-runs/$run" | jq -r .data.attributes.status); do
      case $status in
        succeeded) break ;;
        failed | abandoned | canceled)
          step=$(steps "$run" | jq -r 'map(select(.status=="failed"))|first.id // empty')
          [[ -z $step ]] || terraform stacks diagnostics -id="$step" || true
          fail "The run $run ended as $status." ;;
        *pending-operator)
          pending=$(steps "$run" | jq -r 'map(select(.status=="pending-operator"))|first.id // empty')
          if [[ -n $pending && $pending != "$approved" ]]; then
            approve "$run" "$pending" $((++rounds))
            approved=$pending
          fi ;;
      esac
      sleep 10
    done
    echo "Run $run succeeded after $rounds round(s)."
  done
}

approve() {
  local run=$1 step=$2 round=$3 group
  if ((round > max_rounds)); then
    terraform stacks deployment-run cancel "${target[@]}" -deployment-run-id="$run" || true
    fail "The run $run still wants changes after $max_rounds rounds: it does not converge."
  fi
  echo "Round $round of $run:"
  artifact "$step" plan-description | changes
  group=$(get "stack-deployment-runs/$run" | jq -r '.data.relationships["stack-deployment-group"].data.id')
  terraform stacks deployment-group approve-all-plans "${target[@]}" -deployment-group-id="$group" > /dev/null
}

case ${1:-} in
  plan) plan ;;
  apply) apply ;;
  *) echo "usage: $0 plan | apply" >&2; exit 2 ;;
esac
