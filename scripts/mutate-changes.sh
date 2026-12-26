#!/usr/bin/env bash
# Runs the mutation tests of the classes that changed, or whose unit test did, committed or not. CI runs those of every
# class: a changed test can also stop catching a mutant of a class that did not change.
#
# Usage: scripts/mutate-changes.sh [base]      (default: origin/main)
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

base=$(git merge-base "${1:-origin/main}" HEAD)
files=$(git diff --name-only --diff-filter=d "$base"; git ls-files --others --exclude-standard)
classes=()
while IFS= read -r file; do
  case "$file" in
    src/main/java/*.java) class=${file#src/main/java/} ;;
    src/test/java/*Test.java) class=${file#src/test/java/} class=${class%Test.java}.java ;;
    *) continue ;;
  esac
  [[ -f src/main/java/$class ]] || continue
  class=${class%.java} class=${class//\//.}
  if [[ " ${classes[*]-} " != *" $class "* ]]; then classes+=("$class" "$class\$*"); fi
done <<< "$files"

if [[ ${#classes[@]} -eq 0 ]]; then
  echo "No class changed since $base, nor the test of one."
  exit 0
fi
# A class can have nothing to mutate: an interface, or one of those that the pom leaves out.
exec ./mvnw -B -Dmaven.build.cache.enabled=false test-compile org.pitest:pitest-maven:mutationCoverage \
  -DfailWhenNoMutations=false \
  "-Dmutation.classes=$(IFS=,; echo "${classes[*]}")"
