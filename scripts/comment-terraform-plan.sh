#!/usr/bin/env bash
# Says on a pull request what Terraform would change, so that whoever reads it knows that it reaches the
# infrastructure. A plan that changes nothing gets no comment. One comment for each pull request, replaced at each plan
# and deleted once a plan changes nothing; one that failed leaves it as it is.
#
# Usage: scripts/comment-terraform-plan.sh <pull request> <run URL> <commit> <title>:<plan file>...
#
# A plan file is what "terraform plan -no-color" or "auth0-stack.sh plan" printed; one that is not there was not
# planned. It takes the resources alone, not their values. Needs GITHUB_REPOSITORY and "gh" with a token that may
# comment (GH_TOKEN).
set -euo pipefail

usage="Usage: $0 <pull request> <run URL> <commit> <title>:<plan file>..."
pull_request="${1:?$usage}" run_url="${2:?$usage}" commit="${3:?$usage}"
shift 3
: "${GITHUB_REPOSITORY:?}"
marker='<!-- terraform-plan -->'

# A line for each resource that changes, as each of the two tools writes it. What only changes the state (a move, an
# import) or an output changes no infrastructure.
changed='^  # .+ (will be (created|updated|destroyed|replaced)|must be replaced)'
changed+='|^  (create|update|delete)[+a-z]* '

sections=$(mktemp)
for plan in "$@"; do
  title=${plan%%:*} file=${plan#*:}
  [[ -s $file ]] || continue
  resources=$(grep -E "$changed" "$file" || true)
  [[ -n $resources ]] || continue
  total=$(grep -E '^Plan: ' "$file" || true)
  printf '\n**%s**\n```\n%s\n%s\n```\n' "$title" "${resources:0:15000}" "$total" >> "$sections"
done

# "sed" reads it all: "head" would end "gh" before it has written, which fails the pipe.
existing=$(gh api --paginate "repos/$GITHUB_REPOSITORY/issues/$pull_request/comments?per_page=100" \
  --jq ".[] | select(.user.login == \"github-actions[bot]\" and (.body | startswith(\"$marker\"))) | .id" |
  sed -n 1p)

if [[ ! -s $sections ]]; then
  [[ -z $existing ]] || gh api -X DELETE "repos/$GITHUB_REPOSITORY/issues/comments/$existing"
  echo "The plan changes no infrastructure: no comment."
  exit 0
fi

comment=$(mktemp)
{
  echo "$marker"
  echo "### Terraform: this pull request changes the infrastructure ⚠️"
  echo
  echo "\`main\` applies these changes after the merge. Plan of commit $commit."
  cat "$sections"
  echo
  echo "[Full plan]($run_url)"
} > "$comment"

if [[ -n $existing ]]; then
  gh api -X PATCH "repos/$GITHUB_REPOSITORY/issues/comments/$existing" -F "body=@$comment" > /dev/null
else
  gh api -X POST "repos/$GITHUB_REPOSITORY/issues/$pull_request/comments" -F "body=@$comment" > /dev/null
fi
