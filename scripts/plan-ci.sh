#!/usr/bin/env bash
# Decides which CI jobs a change needs. It reads the paths the change touches (one per line, on standard input; a line
# with just "*" means "unknown, assume everything") and prints one "job=true|false" line per job, ready for
# $GITHUB_OUTPUT. This is the only place that lists which files can affect which job (see README, "Continuous
# integration"), and PlanCiScriptTest holds it to what the jobs read.
#
# A file that is not listed below is application code: it starts the whole pipeline, so a path nobody thought of never
# skips work.
#
# Environment:
#   CI_MODE               full (pull request, push to main, manual run), quick (push to a branch with no pull request:
#                         the checks that need no secret) or skip (push to a branch that has a pull request: that
#                         one's run does the work)
#   CI_MAIN_PUSH          true for a push to main
#   CI_RELEASE_PUSH       true for a push to a release branch: everything runs, whatever it touches
#   CI_RELEASE_TAG        true for a push of a release tag (v*): everything runs, and the release is published
#   CI_DEPENDENCY_UPDATE  true for Dependabot and Snyk fix branches, which skip the analyses that need other secrets
#
# Usage: git diff --name-only origin/main...HEAD | scripts/plan-ci.sh
set -euo pipefail

code=false infra=false api=false k6deps=false workflows=false
mode=${CI_MODE:-full}
seen=0

while IFS= read -r file || [[ -n $file ]]; do
  [[ -n $file ]] && seen=$((seen + 1))
  case "$file" in
    '') ;;
    '*') code=true infra=true api=true k6deps=true workflows=true ;;
    src/test/k6/package.json | src/test/k6/package-lock.json) k6deps=true ;;
    src/buildpacks/*) code=true workflows=true ;; # Shell scripts, which "lint" checks.
    src/*) code=true ;;
    # Nothing the build, the tests or the application read.
    *.md | LICENSE | .claude/* | .agents/* | .codegraph/* | .mcp.json | skills-lock.json | .github/dependabot.yml) ;;
    postman/* | .postman/*) api=true ;;
    infra/aws/*) infra=true code=true ;; # The integration tests deploy the image with it.
    # Read by the tests that hold the Terraform files to the code (they run in the "infra" group), or by nothing.
    infra/* | .terraformignore) infra=true ;;
    scripts/auth0-stack.sh | .github/workflows/terraform.yml | .github/workflows/github-settings.yml)
      infra=true workflows=true ;;
    security/* | .github/actions/setup-terraform/*) infra=true code=true workflows=true ;;
    .github/workflows/ci.yml | .github/workflows/publish.yml) code=true workflows=true ;;
    # Not part of the pipeline itself: actionlint and the tests that read them (in the "infra" group) are their checks.
    .github/workflows/*) workflows=true ;;
    .github/actions/* | scripts/*.sh | .githooks/*) code=true workflows=true ;;
    *) code=true ;;
  esac
done

# Nothing at all (an empty diff) is as unknown as a failed one. A release is built and tested whole, whatever changed.
if [[ $seen -eq 0 || ${CI_RELEASE_PUSH:-false} == true || ${CI_RELEASE_TAG:-false} == true ]]; then
  code=true infra=true api=true k6deps=true workflows=true
fi

# On main an infrastructure change is applied first, and the application is then tested against the tenant it made.
if [[ ${CI_MAIN_PUSH:-false} == true && $infra == true ]]; then code=true; fi

# job: the condition for it to run.
live=$([[ $mode != skip ]] && echo true || echo false)
full=$([[ $mode == full ]] && echo true || echo false)
not_dependency_update=$([[ ${CI_DEPENDENCY_UPDATE:-false} == true ]] && echo false || echo true)
neither() { local first=$1 second=$2; [[ $first != true && $second != true ]] && echo true || echo false; }
either() { local first=$1 second=$2; [[ $first == true || $second == true ]] && echo true || echo false; }
both() { local first=$1 second=$2; [[ $first == true && $second == true ]] && echo true || echo false; }
without_code() { local job=$1; [[ $code == false ]] && echo "$job" || echo false; }

echo "lint=$(both "$live" "$workflows")"
echo "dependency-scan=$full"
echo "java=$(both "$live" "$code")"
echo "native=$(both "$full" "$code")"
analysis=$(both "$(both "$full" "$code")" "$not_dependency_update")
echo "analysis=$analysis"
# SonarCloud analyses main and pull requests only.
echo "sonar=$(both "$analysis" "$(neither "${CI_RELEASE_PUSH:-false}" "${CI_RELEASE_TAG:-false}")")"
echo "terraform=$(both "$live" "$infra")"
echo "infra-tests=$(both "$live" "$(without_code "$(either "$infra" "$workflows")")")"
echo "api-artifacts=$(both "$full" "$(without_code "$api")")"
echo "k6=$(both "$live" "$(without_code "$k6deps")")"
published=$(either "${CI_MAIN_PUSH:-false}" "${CI_RELEASE_TAG:-false}")
echo "publish=$(both "$(both "$full" "$code")" "$published")"
echo "release=$(both "$full" "${CI_RELEASE_TAG:-false}")"
echo "candidate=$(both "$full" "${CI_RELEASE_PUSH:-false}")"
