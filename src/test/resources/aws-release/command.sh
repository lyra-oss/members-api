#!/usr/bin/env bash
# Stands in for every command scripts/aws-release.sh calls: it writes the call down in $CALLS and answers as the real
# one does. FIRST: there is no registry yet. PUSHED: the image of this commit is already in it.
call="$(basename "$0") $*"
echo "$call" >>"$CALLS"
case "$call" in
  terraform*" output -json")
    if [[ -n ${FIRST:-} ]] && ! grep -q ' apply ' "$CALLS"; then echo '{}'; else
      echo '{"repository_url":{"value":"123456789012.dkr.ecr.eu-west-1.amazonaws.com/members-api"},
             "push_role_arn":{"value":"arn:aws:iam::123456789012:role/members-api-push"}}'
    fi ;;
  curl*) echo '{"value":"a token"}' ;;
  aws*) echo "$AWS_REGION" >>"$CALLS" ;;
  "docker manifest inspect"*) [[ -n ${PUSHED:-} ]] ;;
  "docker buildx imagetools inspect"*) echo '{"digest":"sha256:0123"}' ;;
esac
