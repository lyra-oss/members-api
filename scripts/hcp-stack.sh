# shellcheck shell=bash
# How scripts/auth0-stack.sh and scripts/aws-stack.sh drive a Stack in HCP Terraform. The script that sources this one
# sets "stack" to its name, works in its directory, and may replace "guard" below.
#
# Needs TF_CLOUD_ORGANIZATION, TF_CLOUD_PROJECT and TF_TOKEN_app_terraform_io (a token that can manage stacks), plus
# terraform, curl and jq.

: "${TF_CLOUD_ORGANIZATION:?}" "${TF_CLOUD_PROJECT:?}" "${TF_TOKEN_app_terraform_io:?}" "${stack:?}"
api=https://app.terraform.io/api/v2
max_rounds=${MAX_ROUNDS:-12}   # plans a run may ask approval for: more means that it never converges
target=(-organization-name="$TF_CLOUD_ORGANIZATION" -project-name="$TF_CLOUD_PROJECT" -stack-name="$stack")

# What a plan changes, one line per resource.
changes='.resource_instances | map(select(.change.actions[0] != "no-op"))
         | map("  \(.change.actions | join("+")) \(.address)") | .[]'

fail() { echo "::error::$*" >&2; exit 1; }
# The token goes in a config read from a pipe, not in the arguments, where `ps` would show it.
# What fails is tried again for half a minute. Then it ends the script, but only if the request is assigned to a
# variable, by itself and in the main shell: in a condition, in the list of a "for" or inside another $(...), bash goes
# on with an empty text, and a loop that waits for a status never ends.
get() {
  local path=$1
  curl -fsSL --retry 5 --retry-all-errors --max-time 60 --proto '=https' --proto-redir '=https' \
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
latest_run() {
  local group=$1
  get "stack-deployment-groups/$group/stack-deployment-runs" |
    jq -r '.data | sort_by(.attributes["created-at"]) | last.id'
}

# Uploads the configuration and waits until HCP has read it. Leaves its ID in `configuration`.
upload() {
  local answer status=''
  answer=$(terraform stacks configuration upload "${target[@]}" -json "$@") || fail "The upload failed: $answer"
  configuration=$(jq -r 'select(.data.configuration_id).data.configuration_id' <<< "$answer")
  until [[ $status == completed ]]; do
    status=$(status_of "stack-configurations/$configuration")
    if [[ $status == failed ]]; then
      terraform stacks diagnostics -id="$configuration" >&2 || true
      fail "The configuration $configuration is not valid."
    fi
    [[ $status == completed ]] || sleep 5
  done
}

# What a plan must not do, given its step. It ends the script to refuse.
guard() { :; }

# Approves the plan a run is waiting for, or cancels the run if it has asked for too many.
approve() {
  local run=$1 step=$2 round=$3 group
  if ((round > max_rounds)); then
    terraform stacks deployment-run cancel "${target[@]}" -deployment-run-id="$run" || true
    fail "The run $run still wants changes after $max_rounds rounds: it does not converge."
  fi
  guard "$step"
  echo "Round $round of $run:"
  artifact "$step" plan-description | jq -r "$changes"
  group=$(get "stack-deployment-runs/$run" | jq -r '.data.relationships["stack-deployment-group"].data.id')
  terraform stacks deployment-group approve-all-plans "${target[@]}" -deployment-group-id="$group" > /dev/null
}

# A Stack plans again after what it deferred, and each round asks for approval: a run that keeps changing the same
# thing never ends, so `approve` cancels it after max_rounds.
finish() {
  local run=$1 status pending approved='' rounds=0
  while true; do
    status=$(status_of "stack-deployment-runs/$run")
    case $status in
      succeeded) break ;;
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
