#!/usr/bin/env bash
# Releases a commit to AWS with Terraform (infra/aws). Called by ci.yml, once there is an account to release to.
#
#   aws-release.sh push <image>   pushes the image, from the local Docker daemon, to ECR as the one of the commit
#   aws-release.sh deploy         migrates the database to the commit and then runs its image
#
# Needs GITHUB_SHA (the commit), TF_CLOUD_ORGANIZATION, TF_CLOUD_PROJECT and TF_TOKEN_app_terraform_io, plus terraform.
# "push" also needs docker, aws, curl, jq and a job that may ask GitHub for a token (id-token: write), and writes the
# image's "name" and "digest" to GITHUB_OUTPUT.
set -euo pipefail

: "${GITHUB_SHA:?}"
tf() { terraform -chdir="$(dirname "$0")/../infra/aws" "$@"; }
# Nothing if there is no such output yet. Not "output -raw": without a state it succeeds, with a warning as the value.
output() { local name=$1; tf output -json | jq -r --arg name "$name" '.[$name].value // empty'; }

# A login that ends with the job: AWS trusts what GitHub says about the job (infra/aws/modules/registry/push.tf).
log_in_to() {
  local registry=$1 attempt=1 password
  AWS_ROLE_ARN=$(output push_role_arn)
  AWS_REGION=$(cut -d. -f4 <<<"$registry") # <account>.dkr.ecr.<region>.amazonaws.com
  AWS_WEB_IDENTITY_TOKEN_FILE=$(mktemp)
  export AWS_ROLE_ARN AWS_REGION AWS_WEB_IDENTITY_TOKEN_FILE
  curl -fsS --config <(printf 'header = "Authorization: Bearer %s"\n' "$ACTIONS_ID_TOKEN_REQUEST_TOKEN") \
    "$ACTIONS_ID_TOKEN_REQUEST_URL&audience=sts.amazonaws.com" | jq -r .value >"$AWS_WEB_IDENTITY_TOKEN_FILE"
  # AWS takes some seconds to know a role that has just been created.
  until password=$(aws ecr get-login-password); do
    ((attempt++ < 6)) || return 1
    sleep "${RETRY_SECONDS:-10}"
  done
  docker login --username AWS --password-stdin "$registry" <<<"$password"
}

push() {
  local image=$1 repository target
  tf init
  # Only before the first release: the image needs a registry, and everything else needs the image.
  repository=$(output repository_url)
  if [[ -z $repository ]]; then
    tf apply -auto-approve -target=module.registry -var "commit=$GITHUB_SHA"
    repository=$(output repository_url)
  fi
  target="$repository:sha-$GITHUB_SHA"
  log_in_to "${repository%%/*}"
  # A tag cannot be moved. When a job runs again, the image it pushed the first time, which was tested too, stays.
  if ! docker manifest inspect "$target" >/dev/null; then
    docker tag "$image" "$target"
    docker push "$target"
  fi
  {
    echo "name=$repository"
    echo "digest=$(docker buildx imagetools inspect "$target" --format '{{json .Manifest}}' | jq -r .digest)"
  } >>"$GITHUB_OUTPUT"
}

deploy() {
  tf init
  tf apply -auto-approve -var "commit=$GITHUB_SHA"
}

case ${1:-} in
  push) push "${2:?the image to push}" ;;
  deploy) deploy ;;
  *) echo "usage: $0 push <image> | deploy" >&2; exit 2 ;;
esac
