#!/usr/bin/env bash
# Drives the Stack of the environments on AWS (infra/aws) in HCP Terraform, for scripts/release/AwsEnvironment.java.
#
#   aws-stack.sh outputs <deployment>           its outputs after its last run that succeeded, as JSON; {} if none did
#   aws-stack.sh apply <deployment> [major...]  uploads, applies the run of that deployment and cancels those of the
#                                               others. It refuses to delete anything of a live version but the ones
#                                               named, as it approves its own plans.
#
# Needs what scripts/hcp-stack.sh does.
set -euo pipefail

[[ $# -ge 2 && $1 =~ ^(outputs|apply)$ && $2 =~ ^[a-z]+$ ]] ||
  { echo "usage: $0 outputs|apply <deployment> [major...]" >&2; exit 2; }
action=$1 deployment=$2
shift 2
removed=$*
stack=members-api
# shellcheck source=scripts/hcp-stack.sh
source "$(dirname "$0")/hcp-stack.sh"
cd "$(dirname "$0")/../infra/aws"

# Leaves in `listed` all the pages of a list, as one array. Not for use inside $(...), where a request that fails would
# leave a list that is short, and the script would go on (see "get").
list() {
  local path=$1 page=1 answer next
  listed='[]'
  while true; do
    answer=$(get "$path?page%5Bsize%5D=100&page%5Bnumber%5D=$page")
    listed=$(jq -c --argjson all "$listed" '$all + .data' <<< "$answer")
    next=$(jq -r '.meta.pagination["next-page"] // empty' <<< "$answer")
    [[ -n $next ]] || break
    page=$next
  done
}

# The ID of the group of the deployment in a configuration: nothing if the configuration has no such deployment.
group_of() {
  local configuration=$1
  get "stack-configurations/$configuration/stack-deployment-groups" |
    jq -r --arg name "${deployment}_default" '.data[] | select(.attributes.name == $name) | .id'
}

# The outputs after a run: those of its last apply, or of its plan where nothing had to change.
outputs_after() {
  local run=$1 last step kind description
  last=$(get "stack-deployment-runs/$run/stack-deployment-steps" |
    jq -r '.data | sort_by(.attributes["created-at"])
           | (map(select(.attributes["operation-type"] == "apply")) | last) // last
           | "\(.id) \(.attributes["operation-type"])"')
  read -r step kind <<< "$last"
  description=$(artifact "$step" "$kind-description")
  jq -c '.outputs | map_values(.change.after)' <<< "$description"
}

outputs() {
  local id configurations configuration group run
  list "organizations/$TF_CLOUD_ORGANIZATION/stacks"
  id=$(jq -r --arg name "$stack" \
    'map(select(.attributes.name == $name)) | if length == 1 then first.id else empty end' <<< "$listed")
  [[ -n $id ]] || fail "The organization $TF_CLOUD_ORGANIZATION does not have one Stack $stack."
  list "stacks/$id/stack-configuration-summaries"
  configurations=$(jq -r 'sort_by(-.attributes["sequence-number"]) | .[].relationships["stack-configuration"].data.id' \
    <<< "$listed")
  for configuration in $configurations; do
    group=$(group_of "$configuration")
    [[ -n $group ]] || continue
    run=$(get "stack-deployment-groups/$group/stack-deployment-runs" |
      jq -r '.data | map(select(.attributes.status == "succeeded")) | sort_by(.attributes["created-at"])
             | last.id // empty')
    [[ -n $run ]] || continue
    outputs_after "$run"
    return
  done
  echo '{}'
}

guard() {
  local step=$1 description refused
  description=$(artifact "$step" plan-description)
  refused=$(jq -r --arg removed "$removed" '.resource_instances[]
    | select(.change.actions == ["delete"]) | .address
    | . as $address | capture("module\\.service\\[\"(?<major>v[0-9]+)\"\\]")
    | select(.major as $major | $removed | split(" ") | index($major) | not) | "  \($address)"' <<< "$description")
  [[ -z $refused ]] || fail "The plan would delete what nobody asked to remove:
$refused"
}

apply() {
  local groups group run mine=''
  init
  upload
  mine=$(group_of "$configuration")
  [[ -n $mine ]] || fail "There is no deployment $deployment."
  groups=$(get "stack-configurations/$configuration/stack-deployment-groups" | jq -r '.data[].id')
  for group in $groups; do
    [[ $group != "$mine" ]] || continue
    run=$(latest_run "$group")
    # One that had nothing to change has ended by itself, and cannot be cancelled.
    terraform stacks deployment-run cancel "${target[@]}" -deployment-run-id="$run" > /dev/null 2>&1 || true
  done
  run=$(latest_run "$mine")
  finish "$run"
}

"$action"
