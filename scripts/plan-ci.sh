#!/usr/bin/env bash
# Decides which CI jobs a change needs. It reads the paths the change touches (one per line, on standard input; a line
# with just "*" means "unknown, assume everything") and prints one "job=true|false" line per job, ready for
# $GITHUB_OUTPUT. This is the only place that lists which files can affect which job (see
# docs/ci.md), and PlanCiScriptTest holds it to what the jobs read.
#
# A file that is not listed below is application code: it starts the whole pipeline, so a path nobody thought of never
# skips work. Building and verifying the image takes twice as long as the rest, so what neither the image nor the
# tests against it read is listed.
#
# Environment:
#   CI_MODE               full (pull request, push to main, manual run), queue (merge queue: full, without the reports
#                         to SonarCloud and code scanning), quick (push to a branch with no pull request: the checks
#                         that need no secret) or skip (push to a branch that has a pull request: that one's run does
#                         the work)
#   CI_MAIN_PUSH          true for a push to main
#   CI_RELEASE_PUSH       true for a push to a release branch: everything runs, whatever it touches
#   CI_RELEASE_TAG        true for a push of a release tag (v*): everything runs, and the release is published
#   CI_IMAGE_READY        true for a push to main whose image the merge queue has tested: that image is published
#   CI_DEPENDENCY_UPDATE  true for Dependabot and security/fix-* branches, which skip the analyses that need secrets
#                         unless (for SonarCloud) they change code too: making a new version work takes a change that
#                         has to be analysed like any other
#
# Usage: git diff --name-only origin/main...HEAD | scripts/plan-ci.sh
set -euo pipefail

# What the change can break: something the "java" job checks, the image or the tests against it, the logic that the
# mutation tests mutate or the tests that catch the mutants, and what the other jobs are named for.
code=false image=false logic=false infra=false api=false k6deps=false workflows=false dependencies=false
# adapted: the change holds more than what an update of a dependency writes. sources: it holds something that SonarCloud
# analyses (sonar.sources) and that nothing else would build.
adapted=false sources=false
build() { code=true image=true logic=true; }
mode=${CI_MODE:-full}
seen=0

while IFS= read -r file || [[ -n $file ]]; do
  [[ -n $file ]] && seen=$((seen + 1))
  # What an update of a dependency writes, or what is generated: anything else is code that someone changed.
  case "$file" in
    '' | pom.xml | .mvn/* | src/test/k6/package.json | src/test/k6/package-lock.json | src/test/k6/generated/*) ;;
    infra/* | .github/* | postman/* | *.md | .grype.yaml | osv-scanner.toml) ;;
    src/buildpacks/compose.yml | scripts/scanners/compose.yml) ;;
    *) adapted=true ;;
  esac
  case "$file" in
    infra/*.tf | infra/*.js | .github/workflows/*.yml) sources=true ;;
    scripts/auth0-stack.sh | scripts/hcp-stack.sh | scripts/aws-stack.sh | \
      scripts/scan-infrastructure.sh | scripts/scanners/compose.yml) sources=true ;;
    *) ;;
  esac
  # What the scan of the dependencies reads: nothing else can bring a vulnerability.
  case "$file" in
    '*' | pom.xml | .grype.yaml | scripts/scan-dependencies.sh | .github/workflows/ci.yml) dependencies=true ;;
    *) ;;
  esac
  case "$file" in
    '') ;;
    '*') build; infra=true api=true k6deps=true workflows=true ;;
    # They pin what writes the Postman files and the k6 client too.
    src/test/k6/package.json | src/test/k6/package-lock.json) k6deps=true api=true ;;
    src/buildpacks/*) code=true image=true workflows=true ;; # Shell scripts, which "lint" checks.
    src/test/java/*IT.java | src/test/java/*/release/ScratchRepository.java) build ;;
    # It compares the running application with its specification, and catches no mutant.
    src/test/java/*/api/contract/* | src/test/resources/contract/*) code=true ;;
    # The unit tests and what only they use (PlanCiImageTest).
    src/test/java/*Test.java | src/test/java/*Fixture.java | src/test/java/*/api/Workflow.java | \
      src/test/java/*/api/config/web/* | src/test/java/*/api/release/*) code=true logic=true ;;
    .claude/hooks/*.sh) workflows=true ;; # "lint" checks them.
    # Nothing the build, the tests or the application read.
    *.md | LICENSE | .claude/* | .agents/* | .codegraph/* | .mcp.json | skills-lock.json) ;;
    postman/* | .postman/*) api=true ;;
    infra/aws/*/tests/*) infra=true code=true ;;
    infra/aws/*) infra=true code=true image=true ;; # The integration tests deploy the image with it.
    # Read by the tests that hold the Terraform files to the code (they run in the "infra" group), or by nothing.
    infra/* | .terraformignore) infra=true ;;
    osv-scanner.toml) image=true ;; # What the scan of the image accepts.
    .grype.yaml) ;; # Only the scan of the dependencies reads it.
    .gitleaks.toml) ;; # Only the scan for secrets reads it, which runs for every change.
    scripts/auth0-stack.sh | scripts/hcp-stack.sh | scripts/aws-stack.sh | scripts/scan-infrastructure.sh | \
      .github/workflows/terraform.yml | .github/workflows/github-settings.yml) infra=true workflows=true ;;
    security/* | .github/actions/setup-terraform/*) build; infra=true workflows=true ;;
    .github/workflows/ci.yml | .github/workflows/publish.yml) build; workflows=true ;;
    .github/actionlint.yaml | scripts/scanners/compose.yml) workflows=true ;;
    # A test holds its ecosystems to the workflow that merges their updates.
    .github/dependabot.yml) workflows=true ;;
    # Not part of the pipeline itself: actionlint and the tests that read them (in the "infra" group) are their checks.
    .github/workflows/*) workflows=true ;;
    # What "native" runs (PlanCiImageTest).
    .github/actions/setup-java-build/* | .github/actions/setup-postman-cli/* | \
      .github/actions/auth0-test-credentials/* | scripts/comment-performance.sh | scripts/install-tool.sh | \
      scripts/scan-image.sh) build; workflows=true ;;
    .github/actions/* | scripts/*.sh | .githooks/*) code=true workflows=true ;;
    scripts/*.java | .squawk.toml) code=true ;;
    *) build ;;
  esac
done

# Nothing at all (an empty diff) is as unknown as a failed one. A release is built and tested whole, whatever changed.
if [[ $seen -eq 0 || ${CI_RELEASE_PUSH:-false} == true || ${CI_RELEASE_TAG:-false} == true ]]; then
  build; infra=true api=true k6deps=true workflows=true dependencies=true
fi

# The analysis is a step of "java", which has to run for sources that nothing else builds.
if [[ $mode == full && $sources == true && ${CI_DEPENDENCY_UPDATE:-false} != true ]]; then code=true; fi

# On main an infrastructure change is applied first, and the application is then tested against the tenant it made.
image_ready=${CI_IMAGE_READY:-false}
if [[ ${CI_MAIN_PUSH:-false} == true && $infra == true ]]; then code=true image=true image_ready=false; fi

# job: the condition for it to run.
live=$([[ $mode != skip ]] && echo true || echo false)
full=$([[ $mode == full || $mode == queue ]] && echo true || echo false)
reports=$([[ $mode == full ]] && echo true || echo false)
not_dependency_update=$([[ ${CI_DEPENDENCY_UPDATE:-false} == true ]] && echo false || echo true)
neither() { local first=$1 second=$2; [[ $first != true && $second != true ]] && echo true || echo false; }
either() { local first=$1 second=$2; [[ $first == true || $second == true ]] && echo true || echo false; }
both() { local first=$1 second=$2; [[ $first == true && $second == true ]] && echo true || echo false; }
unless() { local reason=$1 job=$2; [[ $reason == true ]] && echo false || echo "$job"; }
without_code() { local job=$1; [[ $code == false ]] && echo "$job" || echo false; }

echo "lint=$(both "$live" "$workflows")"
echo "dependency-scan=$(both "$full" "$dependencies")"
echo "java=$(both "$live" "$code")"
native=$(unless "$image_ready" "$(both "$full" "$image")")
echo "native=$native"
analysis=$(both "$(both "$reports" "$code")" "$(either "$not_dependency_update" "$adapted")")
echo "analysis=$analysis"
# Not on main: the pull request and the queue have run them, and there they could stop nothing.
echo "mutation=$(unless "${CI_MAIN_PUSH:-false}" "$(both "$(both "$full" "$logic")" "$not_dependency_update")")"
# SonarCloud analyses main and pull requests only.
echo "sonar=$(both "$analysis" "$(neither "${CI_RELEASE_PUSH:-false}" "${CI_RELEASE_TAG:-false}")")"
echo "terraform=$(both "$live" "$infra")"
echo "infra-tests=$(both "$live" "$(without_code "$(either "$infra" "$workflows")")")"
echo "api-artifacts=$(both "$full" "$(without_code "$api")")"
echo "k6=$(both "$live" "$(without_code "$k6deps")")"
published=$(either "${CI_MAIN_PUSH:-false}" "${CI_RELEASE_TAG:-false}")
echo "publish=$(both "$(both "$full" "$image")" "$published")"
queued=$([[ $mode == queue ]] && echo true || echo false)
echo "push=$(both "$native" "$(either "$published" "$queued")")"
echo "release=$(both "$full" "${CI_RELEASE_TAG:-false}")"
echo "candidate=$(both "$full" "${CI_RELEASE_PUSH:-false}")"
