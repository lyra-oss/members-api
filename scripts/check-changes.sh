#!/usr/bin/env bash
# Checks what changed since a base, committed or not, as CI will do once it is pushed. scripts/plan-ci.sh says which
# checks the changed files call for, here and in CI.
#
#   scripts/check-changes.sh [base]          every check that can run on this machine: seconds for a text, some
#                                            5 minutes for a change of the code      (default: origin/main)
#   scripts/check-changes.sh --quick [base]  only those that take seconds: the formatting, secrets, the workflows and
#                                            scripts, the migrations, the clients of the API
#
# A check that fails does not stop the others. The end is a list of them, and the output of each is in target/checks.
# One whose tool is missing is "NOT RUN", which is no failure here, but is not a success either. Only CI can run the
# rest: the native image and the tests against it, Terraform's own tests and plan, CodeQL and SonarCloud.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

quick=false
if [[ ${1:-} == --quick ]]; then quick=true; shift; fi
base=$(git merge-base "${1:-origin/main}" HEAD)
files=$(git diff --name-only "$base"; git ls-files --others --exclude-standard)
if [[ -z $files ]]; then
  echo "Nothing changed since $base"
  exit 0
fi

plan=$(CI_MODE=full ./scripts/plan-ci.sh <<< "$files")
needs() { local job=$1; grep -qx "$job=true" <<< "$plan"; }
rm -rf target/checks
mkdir -p target/checks
summary="" failed=false

available() {
  local tool=$1
  case "$tool" in
    docker) docker info > /dev/null 2>&1 ;;
    *) command -v "$tool" > /dev/null ;;
  esac
}

# check <name> <what it needs on this machine> <command...>
check() {
  local name=$1 tool=$2 log start=$SECONDS outcome=ok
  shift 2
  log=target/checks/${name// /-}.log
  if ! available "$tool"; then
    outcome="NOT RUN: it needs $tool"
  elif ! "$@" > "$log" 2>&1; then
    outcome="FAILED: $log" failed=true
    printf '\n== %s\n' "$name"
    tail -n 40 "$log"
  fi
  summary+=$(printf '%-24s %4ss  %s' "$name" "$((SECONDS - start))" "$outcome")$'\n'
}

maven() { ./mvnw -B -Dmaven.build.cache.enabled=false "$@"; }
workflows() { ./scripts/lint-workflows.sh "$(command -v actionlint || true)"; }
shell_scripts() { shellcheck --severity=warning scripts/*.sh .githooks/* .claude/hooks/*.sh src/buildpacks/*/bin/*; }
unit_tests() { maven test jacoco:report; }
k6_types() { (cd src/test/k6 && npm ci --ignore-scripts && npm run typecheck); }

check "formatting" java maven -q validate editorconfig:check
check "line endings" git ./scripts/check-line-endings.sh
check "secrets" docker ./scripts/scan-secrets.sh
if needs lint; then
  check "workflows" curl workflows
  check "shell scripts" shellcheck shell_scripts
  check "workflow security" docker ./scripts/scan-workflows.sh
fi
if needs terraform; then check "terraform format" terraform terraform fmt -check -recursive infra; fi
if needs java; then
  check "applied migrations" git ./scripts/check-applied-migrations.sh "$base"
  check "migrations" curl ./scripts/lint-migrations.sh
  check "clients of the api" jq ./scripts/check-api-compatibility.sh "$base"
fi

if [[ $quick == false ]]; then
  if needs java; then
    check "unit tests" java unit_tests
    check "coverage" java java scripts/CheckCoverage.java "$base"
  fi
  if needs java || needs api-artifacts; then
    check "api artifacts" npm ./scripts/generate-api-artifacts.sh --check
  fi
  if needs mutation; then check "mutation tests" java ./scripts/mutate-changes.sh "$base"; fi
  if needs java || needs k6; then check "k6 types" npm k6_types; fi
  if needs infra-tests; then check "infrastructure tests" java maven test -Dgroups=infra '-Dtest=!RunCucumberTests'; fi
  if needs terraform; then check "insecure settings" docker ./scripts/scan-infrastructure.sh; fi
  if needs dependency-scan; then check "dependencies" java ./scripts/scan-dependencies.sh "$base"; fi
  if needs java && ! available docker; then summary+="The contract test was skipped: it needs docker"$'\n'; fi
fi

printf '\n%s' "$summary"
if [[ $failed == true ]]; then exit 1; fi
