#!/usr/bin/env bash
# Commits a patch that repairs a branch (dependabot-fix.yml), if it changes only what that repair may change. CI made
# the patch with the code of the branch, or Claude after it read what others wrote, and what is committed here is pushed
# with the rights of an app. So the paths are listed: a workflow, an action or a script is in none of the lists.
#
# It applies the patch to the index alone, and runs nothing of the clone.
#
# Usage: scripts/commit-branch-patch.sh <clone of the branch> <fix|migration|artifacts> <patch>
set -euo pipefail

main=$(dirname "$0")/..
clone=$1 kind=$2 patch=$(realpath "$3")

# changes: what may happen to a file (A added, M modified, D deleted). paths: files, or directories with all they hold.
case "$kind" in
  fix)
    message="fix: adapt the code to the new versions of the dependencies"
    changes=AMD paths=(pom.xml src/main src/test) ;;
  migration)
    message="feat(db): write the migration for the entity changes"
    changes=AM paths=(src/main/resources/db/migration) ;;
  artifacts)
    message="chore: regenerate API artifacts"
    changes=AMD
    paths=(postman/collections postman/specs src/test/k6/generated security/permissions.json
      postman/environments/local.environment.yaml) ;;
  *) echo "Unknown kind of patch: $kind" >&2; exit 2 ;;
esac

allowed() {
  local file=$1 path
  if [[ $kind == migration && ! $file =~ /V[0-9]{14}__[a-z0-9_]+\.sql$ ]]; then return 1; fi
  # A migration on main never changes. One that only the branch has, a second attempt may correct.
  if [[ $kind == migration && -e $main/$file ]]; then return 1; fi
  for path in "${paths[@]}"; do
    if [[ $file == "$path" || $file == "$path"/* ]]; then return 0; fi
  done
  return 1
}

git -C "$clone" apply --cached --whitespace=nowarn "$patch"

# ":<mode before> <mode after> <blob before> <blob after> <change>", a tab and the path, which git quotes if it is odd.
entries=$(git -C "$clone" -c core.quotePath=true diff --cached --raw --no-renames HEAD)
if [[ -z $entries ]]; then echo "The patch \"$kind\" changes nothing." >&2; exit 1; fi
refused=""
while IFS=$'\t' read -r entry file; do
  read -r before after _ _ change <<< "$entry"
  # Regular files only: no link, no submodule, nothing that becomes executable.
  if [[ "$before $after" =~ ^:(100644|000000)\ (100644|000000)$ && $changes == *"$change"* ]] && allowed "$file"; then
    continue
  fi
  refused+="  $change $file"$'\n'
done <<< "$entries"

if [[ -n $refused ]]; then
  git -C "$clone" read-tree HEAD # Nothing of it may reach the next commit.
  printf 'The patch "%s" changes what it may not, so nothing is committed:\n%s' "$kind" "$refused" >&2
  exit 1
fi
git -C "$clone" commit --quiet --message "$message"
