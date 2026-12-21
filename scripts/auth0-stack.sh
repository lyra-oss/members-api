#!/usr/bin/env bash
# Drives the Auth0 Stack (infra/auth0) in HCP Terraform.
#
#   auth0-stack.sh plan    speculative upload: prints what the deployments would change, changes nothing
#   auth0-stack.sh apply   uploads, approves the rounds the Stack needs and waits until it has converged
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

# What a plan changes, one line per resource.
changes='.resource_instances | map(select(.change.actions[0] != "no-op"))
         | map("  \(.change.actions | join("+")) \(.address)") | .[]'

fail() { echo "::error::$*" >&2; exit 1; }
# The token goes in a config read from a pipe, not in the arguments, where `ps` would show it.
get() {
  local path=$1
  curl -fsSL --proto '=https' --proto-redir '=https' \
    --config <(printf 'header = "Authorization: Bearer %s"\n' "$TF_TOKEN_app_terraform_io") "$api/$path"
}
artifact() {
  local step=$1 name=$2
  get "stack-deployment-steps/$step/artifacts?name=$name"
}
status_of() {
  local path=$1
  get "$path" | jq -r .data.attributes.status
}
steps() {
  local run=$1
  get "stack-deployment-runs/$run/stack-deployment-steps" |
    jq -c '[.data[] | {id, type: .attributes["operation-type"], status: .attributes.status}]'
}
# The newest run of each deployment group of a configuration, i.e. one per deployment.
runs() {
  local configuration=$1 group
  for group in $(get "stack-configurations/$configuration/stack-deployment-groups" | jq -r '.data[].id'); do
    get "stack-deployment-groups/$group/stack-deployment-runs" |
      jq -r '.data | sort_by(.attributes["created-at"]) | last.id'
  done
}

# Uploads the configuration, waits until HCP has read it and prints its id.
upload() {
  local configuration
  configuration=$(terraform stacks configuration upload "${target[@]}" -json "$@" |
    jq -r 'select(.data.configuration_id).data.configuration_id')
  until [[ $(status_of "stack-configurations/$configuration") =~ ^(completed|failed)$ ]]; do sleep 5; done
  if [[ $(status_of "stack-configurations/$configuration") == failed ]]; then
    terraform stacks diagnostics -id="$configuration" >&2 || true
    fail "The configuration $configuration is not valid."
  fi
  echo "$configuration"
}

# Waits for the first plan of a run and prints what it changes.
describe_plan() {
  local step description
  until step=$(steps "$1" | jq -c 'map(select(.type == "plan")) | first // {}') &&
    [[ $(jq -r '.status // ""' <<< "$step") =~ ^(completed|pending-operator|failed)$ ]]; do sleep 5; done
  if [[ $(jq -r .status <<< "$step") == failed ]]; then
    terraform stacks diagnostics -id="$(jq -r .id <<< "$step")" || true
    fail "A plan failed."
  fi
  description=$(artifact "$(jq -r .id <<< "$step")" plan-description)
  jq -r '"\(.resource_instances | length) resources:"' <<< "$description"
  jq -r "$changes" <<< "$description"
}

# Approves the plan a run is waiting for, or cancels the run if it has asked for too many.
approve() {
  local run=$1 step=$2 round=$3 group
  if ((round > max_rounds)); then
    terraform stacks deployment-run cancel "${target[@]}" -deployment-run-id="$run" || true
    fail "The run $run still wants changes after $max_rounds rounds: it does not converge."
  fi
  echo "Round $round of $run:"
  artifact "$step" plan-description | jq -r "$changes"
  group=$(get "stack-deployment-runs/$run" | jq -r '.data.relationships["stack-deployment-group"].data.id')
  terraform stacks deployment-group approve-all-plans "${target[@]}" -deployment-group-id="$group" > /dev/null
}

# A Stack plans again after what it deferred, and each round asks for approval: a run that keeps changing the same
# thing never ends, so `approve` cancels it after max_rounds.
finish() {
  local run=$1 status pending approved='' rounds=0
  until [[ $(status_of "stack-deployment-runs/$run") == succeeded ]]; do
    status=$(status_of "stack-deployment-runs/$run")
    case $status in
      failed | abandoned | canceled)
        pending=$(steps "$run" | jq -r 'map(select(.status == "failed")) | first.id // empty')
        [[ -z $pending ]] || terraform stacks diagnostics -id="$pending" || true
        fail "The run $run ended as $status." ;;
      *pending-operator)
        pending=$(steps "$run" | jq -r 'map(select(.status == "pending-operator")) | first.id // empty')
        if [[ -n $pending && $pending != "$approved" ]]; then
          approve "$run" "$pending" $((++rounds))
          approved=$pending
        fi ;;
      *) ;;
    esac
    sleep 10
  done
  echo "Run $run succeeded after $rounds round(s)."
}

# Downloads the providers from GitHub, which now and then times out: try a few times before giving up.
init() {
  local attempt
  for attempt in 1 2 3 4; do
    terraform stacks init > /dev/null && return
    echo "terraform stacks init failed (attempt $attempt of 4)" >&2
    sleep $((attempt * 15))
  done
  fail "terraform stacks init kept failing."
}

plan() {
  init
  for run in $(runs "$(upload -speculative)"); do describe_plan "$run"; done
}

apply() {
  init
  for run in $(runs "$(upload)"); do finish "$run"; done
}

case ${1:-} in
  plan) plan ;;
  apply) apply ;;
  *) echo "usage: $0 plan | apply" >&2; exit 2 ;;
esac
