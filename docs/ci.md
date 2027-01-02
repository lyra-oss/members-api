# Continuous integration

One workflow, [`ci.yml`](../.github/workflows/ci.yml), runs for every push and pull request. Its first job, `changes`,
decides which of the others run: from the event that started it ([`scripts/plan-run.sh`](../scripts/plan-run.sh)) and from
the files a change touches. The list of those is [`scripts/plan-ci.sh`](../scripts/plan-ci.sh), and `PlanCiScriptTest` holds
it to what the jobs read. A file that script does not know runs everything. Try it on your own change:

```shell
git diff --name-only origin/main...HEAD | CI_MODE=full scripts/plan-ci.sh
```

| Job               | Runs for                                       | What it does                                                                                                                |
|-------------------|------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------|
| `changes`         | every change                                   | plans the run, checks the line endings and [looks for secrets](#scans-for-secrets-and-workflows)                            |
| `lint`            | workflows, actions, scripts, hooks, buildpacks | actionlint (with shellcheck), shellcheck and [zizmor](#scans-for-secrets-and-workflows)                                     |
| `dependency-scan` | `pom.xml`                                      | Grype on the libraries that the application ships                                                                           |
| `java`            | code, scripts, actions, `infra/`, workflows    | format, build, unit tests, contract, coverage, migrations, API artifacts, k6 types, mutation tests, SonarCloud              |
| `native`          | what the image or the tests against it read    | builds the native image, then every integration test and the k6 smoke test against it, as a Lambda function in Floci        |
| `terraform`       | `infra/` and what only Terraform reads         | [`terraform.yml`](../.github/workflows/terraform.yml): checks, and on `main` the apply of a planned commit; `terraform-plan`, checks and plan elsewhere |
| `infra-tests`     | `infra/` or other workflows, when no `java`    | the tests tagged `infra`, which read the Terraform files and the workflows                                                  |
| `api-artifacts`   | `postman/` or k6's npm files alone             | the collection's own tests, against the application                                                                         |
| `k6`              | k6's npm files alone                           | the type check                                                                                                              |
| `publish`         | a new image on `main`, a release tag           | [`publish.yml`](../.github/workflows/publish.yml): publishes the tested image, and the GitHub release of a tag                 |
| `candidate`       | a push to a release branch                     | [`release-candidate.yml`](../.github/workflows/release-candidate.yml): tags the next one, once the checks passed               |
| `CI result`       | always                                         | passes when every job that was needed passed                                                                                |

`native` takes about 13 minutes and `java` 7, almost 3 of them for the mutation tests. So a change to nothing but unit
tests, Terraform tests, the scripts of the release or an action that `native` does not use skips `native`, and only a
change to the code or its unit tests runs the mutation tests. `PlanCiImageTest` holds the list to what `native` runs and
to the classes that the integration tests use.

The branch ruleset requires `CI result` (and the pull request title check) and nothing else, from the pull request and
from the merge queue. A workflow with a required check must run on `merge_group` too: the queue waits an hour for the
check and then gives up. A job that a change does not need is skipped, and GitHub counts a skipped job as passed; a path
filter on the trigger would leave the required check pending for ever, so there is none. When you add a job, add it to
`needs` of `CI result` and to `plan-ci.sh`.

What runs depends on the event:

- **Pull request (to `main` or a release branch), manual run:** everything the files call for. A new push to a pull
  request replaces its run in progress.
- **Merge queue:** what the pull request ran, on the commit that will be `main`: the pull request on top of all that is
  merged or queued before it. So a pull request needs no update when `main` moves. It sends no report to SonarCloud or
  code scanning, which follow branches and pull requests. A pull request whose checks fail there leaves the queue.
- **Push to `main`:** what only `main` can do: apply the infrastructure, publish the image that the queue tested, and
  report to SonarCloud and code scanning, which compare each pull request with that. If the queue tested no image for the
  commit (an administrator may merge without it), or the infrastructure changed, `native` builds and tests one. Every
  commit gets its run.
- **Push to a release branch, or of a release tag (`v*`):** everything, whatever the files, and a later push doesn't
  cancel it. A release branch takes direct pushes, so this run is its check. SonarCloud analyses `main` and pull
  requests to it only.
- **Push to another branch with no pull request:** the checks that need no secret (format, build, unit tests,
  coverage, the API artifacts, Terraform's checks, the linters), so a branch gets feedback before it has a pull request.
- **Push to a branch that has a pull request:** nothing; the pull request's run does the work once.
- **Dependabot and `security/fix-*` branches:** the same pipeline, without the mutation tests and, while the change
  holds only what the update writes (versions, lock files), without SonarCloud. Once it takes a change of the code to
  make the new version work, SonarCloud analyses it like any other.

In the merge queue and for a release tag, `native` pushes the verified image as `sha-<commit>`. The queue's commit becomes
`main`, and `publish` adds the version tag to that same image, so what is published is what was tested. The two go to two
packages:

- `ghcr.io/lyra-oss/members-api-snapshot`, what `main` publishes. Only the latest image and those of the queue stay, and
  nothing is published when a newer commit has reached `main`.
- `ghcr.io/lyra-oss/members-api`, the releases. Nothing cleans it up.

For a release tag, `publish` then attests the migration package, creates the GitHub release and starts its deployment.
Whoever verifies a release asks for the signature of `publish.yml`, so no other workflow can sign one.

An infrastructure change on `main` is applied before `native` runs against the tenant it produced. Anywhere else it is
only planned, and `native` does not wait for that.

The integration tests run once, against the native image. A GitHub-hosted runner for public repositories is free; to
compile on a larger one, set the repository variable `NATIVE_RUNNER` to its label.

Dependabot proposes the minor and patch updates of an ecosystem together, and waits a week after a release. When `CI`
passes, `dependabot-auto-merge.yml` puts them in the merge queue, whatever the ecosystem, and the weekly vulnerability
fixes too. It does so with a GitHub App of its own
([`docs/infrastructure.md`](infrastructure.md#the-merge-app)). An update of a Terraform provider is planned like
any change of Terraform ([`docs/infrastructure.md`](infrastructure.md#no-apply-without-a-plan)).

## Repairs of a failing branch

When `CI` fails on a branch of this repository, `dependabot-fix.yml` tries to repair it and pushes to the same branch,
which runs `CI` again:

| What failed                                   | What `CI` leaves as an artifact                          | Who repairs it                             |
|-----------------------------------------------|----------------------------------------------------------|--------------------------------------------|
| A Maven update or a vulnerability fix         | nothing: its log is enough                               | Claude adapts the code                     |
| The schema checks ([database](database.md))   | `missing-migration`: their reports and Hibernate's draft | Claude writes the migration                |
| The check of the API artifacts                | `stale-api-artifacts`: a patch that updates them         | nobody has to decide: the patch is applied |

Claude gets two attempts for each pull request. What it cannot repair, it explains in a comment there. Another comment
says when a repair does not fit the branch: `CI` makes the patch of the API artifacts on the merge with `main`, so merge
`main` into the branch. A migration that only the linter (Squawk) refuses gets no second attempt: correct it by hand.

The workflow runs with the rights of `main` (`workflow_run`) on code that a branch chose. So it runs nothing of the
branch: what needs a build, `CI` does, with the rights of the branch. It also tests every repair, after the push.

| Jobs                                                  | May                                         |
|-------------------------------------------------------|---------------------------------------------|
| `fix-gate`, `branch-gate`, `migration-gate`, `report` | label and comment on the pull request       |
| `fix`, `write-migration` (Claude)                     | sign in to Claude, read, and upload a patch |
| `push`                                                | push, with the key of the merge app         |

- `id-token: write`, with which Claude signs in, is as good as write access: whoever has it can get a token of Claude's
  GitHub App. So Claude has no shell there, reads no settings of the branch, and edits only the paths of its repair.
- `push` runs [`scripts/commit-branch-patch.sh`](../scripts/commit-branch-patch.sh) of `main`, which refuses a patch
  that leaves the paths of its repair. No workflow, action or script is in them, and no migration that `main` has.

`DependabotFixConsistencyTest` fails when a job runs code of the branch or gets more rights. The workflow runs from
`main`, so a change to it takes effect once merged. It keeps the name of its file, although it repairs more than
Dependabot's updates, because the federation rule that authenticates Claude is pinned to it.

## Pins

A tag or a URL can come to hold something else, so these are pinned by their content. Dependabot updates them, and its
pull requests merge like the others:

| What                                    | Where                                          |
|-----------------------------------------|------------------------------------------------|
| The images of the scanners              | `scripts/scanners/compose.yml`                 |
| Actions                                 | the commit, next to each `uses:`               |
| The Postman CLI                         | `src/test/k6/package-lock.json`                |
| The builder of the image                | `src/buildpacks/compose.yml`                   |
| The image that migrates the database    | `infra/aws/modules/platform/compose.yml`       |
| Maven and its wrapper                   | `.mvn/wrapper/maven-wrapper.properties`        |

The scans run theirs with Compose. Nothing runs the other two Compose files: they are where Dependabot can write a
digest that `ci.yml` and Terraform read. The migrations' image is named as on Docker Hub, where Dependabot looks for new
versions (`public.ecr.aws` refuses it the list of the tags), and CodeBuild takes Amazon's copy, which has the same
digest. The integration tests run it from Docker Hub, so a digest that the copy lacked would fail only in CodeBuild.

Dependabot updates the version of Maven with its SHA-256, which it computes from the ZIP that it downloads. To change
them by hand, change `distributionUrl` and `distributionSha256Sum` together, with the SHA-256 of a ZIP that matches
the `.sha512` that Apache publishes: `./mvnw` refuses any other.

### Java and GraalVM 25

The project stays on 25, and `ImagePinsConsistencyTest` fails when one of these leaves it:

| What chooses the version                          | Where                                      | What Dependabot changes there |
|---------------------------------------------------|--------------------------------------------|-------------------------------|
| The Java that the code is compiled for            | `java.version` in `pom.xml`                | nothing                       |
| The GraalVM of CI's jobs                          | each `actions/setup-java` step             | the action, not its inputs    |
| The Java of the native image                      | `BP_JVM_VERSION` in `pom.xml`              | nothing                       |
| The JDK that migrates the database                | `infra/aws/modules/platform/compose.yml`   | the digest                    |
| The JRE of the integration tests that run the jar | `ApplicationContainer`                     | nothing                       |

The builder of the image brings the build of GraalVM (BellSoft's Liberica Native Image Kit) for the Java that
`BP_JVM_VERSION` names, so an update of the builder changes the build of 25, not the major version.

Dependabot reads the migrations' tag, `3-eclipse-temurin-25`, as one version: `3.25`. A tag with Maven's whole number,
such as `3.10.3-eclipse-temurin-25`, becomes `3.10.3.25`, below `3-eclipse-temurin-27` (`3.27`), and no range of
versions can then tell the JDKs apart. So the tag names only Maven's major version, `dependabot.yml` ignores
`>= 3.26, < 4` and `>= 4.26, < 5`, and a new release of Maven or of the JDK 25 arrives as a new digest of the same tag.
If Dependabot stops proposing new digests of that tag, move the digest by hand.

To move to another Java, change `JAVA` in `ImagePinsConsistencyTest`, then what fails.

## Before a push

One command runs what CI will run for the files that you changed, committed or not, and ends with a list of the results:

```shell
./scripts/check-changes.sh           # everything this machine can check: some 5 minutes for a change of the code
./scripts/check-changes.sh --quick   # what takes seconds: formatting, workflows, scripts, migrations, the API's clients
```

It asks `plan-ci.sh` which checks the files need. What a machine lacks (Docker, the Postman CLI) shows as `NOT RUN`,
and only CI builds the native image, plans Terraform, and runs CodeQL and SonarCloud. `CheckChangesCoverageTest` fails
when CI gets a check that this command does not have. The pre-push hook runs the quick ones (see
[Git hooks](contributing.md#git-hooks)), and so does Claude Code before it finishes.

## What fails the build

| Check                                             | It fails when                                                                      |
|---------------------------------------------------|------------------------------------------------------------------------------------|
| Coverage (JaCoCo)                                 | less than 90 % of the lines or branches is covered, overall or in new code         |
| Mutation tests (PIT)                              | a mutant survives                                                                  |
| Secrets (gitleaks)                                | a commit or a file holds what looks like a secret                                  |
| Workflows (actionlint, zizmor)                    | there is a mistake or a security flaw                                              |
| Null safety (NullAway, in the compiler)           | something that can be null (`@Nullable`) is used as if it could not                |
| Locales (Error Prone, in the compiler)            | a number is formatted, or a text changes case, in the locale of the machine        |
| Dependencies (Grype)                              | a change brings a vulnerability, of any severity, that was not there before        |
| The image (OSV-Scanner)                           | it has a fixed vulnerability of CVSS 7.0 or more (high or critical)                |
| `infra/` (Checkov)                                | there is any insecure setting that `infra/.checkov.yaml` does not leave out        |
| Migrations (Squawk)                               | a new one would lock or break a live version                                       |
| The API (oasdiff)                                 | a change breaks its clients and no commit says so                                  |
| Performance (k6)                                  | the smoke test is over its response times                                          |
| Code (CodeQL)                                     | there is a new error or a high severity finding                                    |
| Code (SonarCloud)                                 | the quality gate fails, or an issue of the pull request is open                    |

CodeQL runs outside `ci.yml`, in GitHub's own setup, and the branch ruleset stops the merge. SonarCloud is a step of
`java`, so it stops the merge through `CI result`, for whatever it analyses: the application, its tests, the scripts,
the Terraform files, the workflows and the `pom.xml`. An issue marked there as accepted or as a false positive (with the
reason) no longer counts. Its free plan analyses pull requests to `main` only, so those to a release branch are not
held to it.

A vulnerability can turn up when nothing changes, which must not stop whoever changes something else. So every Friday
`weekly-vulnerability-fix.yml` looks for them in the dependencies, and opens a pull request with the versions that fix
them. It also scans the published image. (The federation rule that authenticates Claude is pinned to that file.)

To accept a vulnerability for a while, add it to `.grype.yaml` (dependencies) or `osv-scanner.toml` (the image) with a
reason and a date. The results of the scans are in the repository's code scanning alerts. To run them:

```shell
./scripts/scan-dependencies.sh          # compared with origin/main; downloads some 230 MB of data once a day
./scripts/scan-image.sh <reference>     # needs Docker
./scripts/scan-infrastructure.sh        # needs Docker
```

## Scans for secrets and workflows

Both tools run in containers, so they need Docker:

```shell
./scripts/scan-secrets.sh      # every commit that leads to HEAD, and the files as they are now
./scripts/scan-workflows.sh    # the workflows, the actions and dependabot.yml
```

[gitleaks](https://github.com/gitleaks/gitleaks) adds to GitHub's secret scanning and push protection, which stay on:
they know the tokens of the providers that they list, and gitleaks also finds what only looks like a secret, such as
a password or a connection string. A secret that reached a commit of this repository is public: revoke it, whatever
else you do.

[zizmor](https://docs.zizmor.sh) looks for what actionlint does not: injections, credentials that stay behind and
rights that a job does not need. In CI it also asks GitHub about the actions; on your machine it sends nothing.

What a tool flags and is accepted says why, next to the exception, and needs the owner's approval: a
[`.gitleaks.toml`](../.gitleaks.toml) entry, or a `# zizmor: ignore[rule]` comment in a workflow.

Two rules of the workflows follow from zizmor:

- An action or a workflow of this repository is named `$/.github/...`, which takes it from the commit of the workflow
  and not from what a step checked out. actionlint does not read that yet, so
  [`scripts/lint-workflows.sh`](../scripts/lint-workflows.sh) gives it a copy with `./`.
- A called workflow declares the secrets that it takes, and its caller passes each one by name, never
  `secrets: inherit`. A secret of an environment is named too, or it arrives empty, although the caller has no value
  for it.

[OpenSSF Scorecard](https://github.com/ossf/scorecard) rates the repository as a whole, in
[`scorecard.yml`](../.github/workflows/scorecard.yml): on each push to `main` and once a week. Its results are code
scanning alerts. It blocks nothing, and nothing runs it before a push.

The workflow runs the image of `ossf/scorecard-action` from
[`scripts/scanners/compose.yml`](../scripts/scanners/compose.yml), not the action: the action names that image by a
tag, and Dependabot does not update a `docker://` reference. A new version of the image runs first on `main`, after
its merge: check that run. A version can ask for a variable that the Compose file does not pass yet.

## Container image

`./mvnw spring-boot:build-image -Pnative -DskipTests` builds the deliverable, with no Dockerfile. CI adds
`-Dspring-boot.build-image.builder` with the [pinned builder](#pins); without it, Spring Boot takes the latest one. The
run image, the base of the result, is still taken by its tag.

The same image is a plain HTTP server on port 8080 and an AWS Lambda function: when Lambda runs it, the
[AWS Lambda Web Adapter](https://github.com/aws/aws-lambda-web-adapter) starts next to the application and turns each
event into an HTTP request. Its `AWS_LWA_*` environment variables configure it.

On AWS the adapter compresses the answers (gzip or Brotli) of a caller that sends `Accept-Encoding`
(`AWS_LWA_ENABLE_COMPRESSION`, in [`function.tf`](../infra/aws/modules/service/function.tf)). The image run as a plain
HTTP server does not.

The adapter comes from a small buildpack of our own, [`src/buildpacks/lambda-web-adapter`](../src/buildpacks), which the
`native` profile adds to Paketo's. To update it, change the version in its `buildpack.toml` and the two digests in its
`bin/build` together; Dependabot does not know about them. Each digest is the one layer of that architecture's image:

```shell
docker buildx imagetools inspect public.ecr.aws/awsguru/aws-lambda-adapter:1.1.0 --format '{{json .Manifest.Manifests}}'
docker buildx imagetools inspect --raw public.ecr.aws/awsguru/aws-lambda-adapter@<digest of an architecture>
```
