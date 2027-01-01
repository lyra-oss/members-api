#!/usr/bin/env bash
# What a run of ci.yml is for, from the event that started it: the mode, the commit to compare with and the image to
# publish, and then the jobs that the changed files call for (scripts/plan-ci.sh). Prints them as "key=value" lines for
# $GITHUB_OUTPUT, and what it found to the log. It needs the whole history and, for a push to main or a branch, "gh".
#
# Besides GitHub's own variables it takes EVENT, BRANCH (the branch, or the head of the pull request), BASE_REF (the
# base of the pull request) and BEFORE (the commit that a push replaced, or that a group of the merge queue builds on).
set -euo pipefail

mode=full base=origin/main range=""
main_push=false release_push=false release_tag=false dependency_update=false image_ready=false
# Releases and what main publishes are two packages: only the second is ever cleaned up.
image=ghcr.io/lyra-oss/members-api-snapshot

# A force-push, or the first push, leaves BEFORE at a commit that is not fetched.
before_or() { if git cat-file -e "${BEFORE:-}^{commit}" 2>/dev/null; then echo "$BEFORE"; else echo "$1"; fi; }

# If GitHub can't say, assume there is none: a duplicate run is better than no run.
open_pull_requests() {
  gh api -X GET "repos/$GITHUB_REPOSITORY/pulls" -f state=open -f head="$GITHUB_REPOSITORY_OWNER:$BRANCH" \
    --jq '[.[] | .base.ref | select(. == "main" or startswith("release/"))] | length' || echo 0
}

# Whether the merge queue tested the image of this commit, and so pushed it. If GitHub can't say, it is built again.
is_image_ready() {
  gh api "orgs/$GITHUB_REPOSITORY_OWNER/packages/container/${image##*/}/versions?per_page=100" \
    --jq "any(.[].metadata.container.tags[]; . == \"sha-$GITHUB_SHA\")" || echo false
}

if [[ $GITHUB_ACTOR == "dependabot[bot]" || $BRANCH == security/fix-* ]]; then dependency_update=true; fi

# "base" is what coverage and the migrations are compared with, and "range" what the change touches. Without a range,
# everything counts as touched.
case "$EVENT:$GITHUB_REF" in
  pull_request:*) base="origin/$BASE_REF" range="origin/$BASE_REF...HEAD" ;;
  merge_group:*) mode=queue base=$BEFORE range="$BEFORE..$GITHUB_SHA" ;;
  push:refs/heads/main)
    main_push=true image_ready=$(is_image_ready) base=$(before_or "$GITHUB_SHA~1") range="$base..$GITHUB_SHA" ;;
  # What GITHUB_TOKEN pushes starts no run, so the workflow that makes a release branch or tag starts a manual one.
  # A new release branch has nothing before it: its commits are main's.
  push:refs/heads/release/* | workflow_dispatch:refs/heads/release/*)
    release_push=true base=$(before_or "$GITHUB_SHA") ;;
  push:refs/tags/v* | workflow_dispatch:refs/tags/v*)
    release_tag=true base="$GITHUB_SHA~1" image=ghcr.io/lyra-oss/members-api ;;
  push:*)
    range="origin/main...$GITHUB_SHA"
    # The pull request's own run does the work.
    if [[ $(open_pull_requests) -gt 0 ]]; then mode=skip; else mode=quick; fi ;;
  *:refs/heads/main) base="$GITHUB_SHA~1" ;;
  *) ;; # A manual run on another branch: compared with main.
esac

if [[ -z $range ]] || ! files=$(git diff --name-only "$range"); then files='*'; fi
printf 'Mode: %s. Changed files:\n%s\n' "$mode" "$files" >&2

echo "mode=$mode"
echo "dependency-update=$dependency_update"
echo "base=$base"
echo "image=$image"
printf '%s\n' "$files" | CI_MODE=$mode CI_MAIN_PUSH=$main_push CI_RELEASE_PUSH=$release_push \
  CI_RELEASE_TAG=$release_tag CI_DEPENDENCY_UPDATE=$dependency_update CI_IMAGE_READY=$image_ready \
  "$(dirname "$0")/plan-ci.sh"
