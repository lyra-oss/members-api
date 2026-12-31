<!-- CODEGRAPH_START -->

## CodeGraph

In repositories indexed by CodeGraph (a `.codegraph/` directory exists at the repo root), reach for it BEFORE grep/find
or reading files when you need to understand or locate code:

- **MCP tool** (when available): `codegraph_explore` answers most code questions in one call — the relevant symbols'
  verbatim source plus the call paths between them, including dynamic-dispatch hops grep can't follow. Name a file or
  symbol in the query to read its current line-numbered source. If it's listed but deferred, load it by name via tool
  search.
- **Shell** (always works): `codegraph explore "<symbol names or question>"` prints the same output.

If there is no `.codegraph/` directory, skip CodeGraph entirely — indexing is the user's decision.
<!-- CODEGRAPH_END -->

## Architecture

A Spring Modulith modular monolith: `adult`, `school` and `kid`, each with `rest` -> `application` -> `domain` layers
(the README has the details).

- Other modules may only use a module's top-level package. Ask through a `*Directory` interface, veto through a
  `*Guard`; never reach for another module's repository or entity, and reference its data by id.
- There are no foreign keys across modules. Before linking to something, lock it (`lockIf*`, `*ForShare`); before
  removing it, take the write lock (`*ForUpdate`) and then ask the guards.
- Keep every file under 100 lines, not counting imports and comments: split a class by responsibility and a test class
  by behaviour, over an abstract fixture.
- Business logic and authorization go in `application` services and policies; they take `*Command`s, return `*View`s
  and know no web type. Controllers only route; `*Adapter`s only translate.
- What can be null says so with JSpecify's `@Nullable`; everything else cannot. NullAway stops the compilation where the
  code forgets it. Correct the code, or the annotation if it is wrong: no `@SuppressWarnings`, no `requireNonNull` that
  only silences it.
- A new rule about structure goes in the ArchUnit tests, and in `import-control.xml` if it is about imports.
- Only Spring Modulith's annotations ship at runtime: its runtime features scan the classpath and stop the native
  image from starting.

## Database schema

- The release migrates the schema (`./mvnw flyway:migrate`, on AWS started by Terraform:
  `infra/aws/modules/service/schema.tf`); the application only checks it at startup and never changes it. Locally and in
  tests Hibernate builds it from the entities (`src/test/resources/config`). Don't make this depend on a profile or a
  variable: the native image fixes it at build time.
- A change to an entity or to a constraint needs its migration in `src/main/resources/db/migration`: write the draft
  with `java scripts/NewMigration.java "<what it does>"` (it names it by the time, in UTC), then add the drops, renames
  and data changes Hibernate never writes. Never edit, rename or delete a migration that is on `main`. Every live
  version of the application must keep working on the new schema (add first, drop once no live version uses it), and
  migrations run out of order, so one must not depend on another branch's having run first.
- `scripts/lint-migrations.sh` (Squawk) must pass: it finds what locks or breaks a live version. Rewrite the migration
  before you think of `-- squawk-ignore`, which needs its reason in a comment above it.
- Name every unique constraint and foreign key in the entities: Hibernate looks unique keys up by name when validating.
- CI writes a missing migration itself (`write-migration` in `dependabot-fix.yml`); review it like any change.
- Whatever releases the application migrates the database first, at the same commit. On AWS, `terraform_data.schema`
  does that: what runs the application must depend on it. README, "Database schema".

## Build and verify

- Use `./mvnw`, never `mvn`. Add `-Dmaven.build.cache.enabled=false` when running selected tests.
- **`./scripts/check-changes.sh` runs what CI will run for the changed files**, committed or not (some 5 minutes for a
  change of the code): formatting, linters, unit and contract tests, coverage, mutation tests, migrations, API artifacts
  and clients, insecure settings, vulnerable dependencies. `--quick` runs only what takes seconds: use it while you work.
  Read the whole list at its end: a check marked `NOT RUN` proved nothing. In a cloud session, start Docker first
  (`nohup dockerd > /tmp/dockerd.log 2>&1 &`), or the contract test and the scan of `infra/` don't run.
- The integration tests (`./mvnw verify`) need Docker and Auth0's secrets. CI also requires that no mutant survives, and
  90% line and branch coverage both overall and on new code.
- `./mvnw test -Dtest=ApiContractTest -Dmaven.build.cache.enabled=false` (about a minute, needs Docker) compares the
  application with its OpenAPI description. Run it after any change to the API. A finding is a defect of one of the two:
  correct it, and never exclude a check or an operation.
- `./scripts/mutate-changes.sh` runs the mutation tests of the changed classes alone. CI runs all of them, since a
  changed test can stop catching a mutant of another class.
- A check that is added to CI is added to `check-changes.sh` too (`CheckChangesCoverageTest`).
- A finding of any of these tools is a defect to correct. An exception (`.grype.yaml`, `osv-scanner.toml`,
  `infra/.checkov.yaml`, `-- squawk-ignore`) needs a reason, a date where the tool takes one, and the user's approval.
- Keep mutation testing fast: it only runs the tests that don't boot Spring.
  - Prove every rule with a plain unit test; one that only a Spring or Cucumber test covers survives.
  - Tag a test that boots Spring `@Tag("spring")`, and don't repeat in it, or in a scenario, what a unit test proves.
  - Don't drop the exclusions in `pom.xml` to raise the score: add the unit test instead.
- Write scripts in Java or TypeScript, never in Python.

## Definition of done

Before finishing a change, and always before committing it:

1. Check every changed file, including YAML and workflows, for errors and warnings:
   - **With IntelliJ available** (its MCP tools respond and have this project open): its inspections must report none.
   - **Without IntelliJ**: use whatever else applies and is available (Java language server diagnostics, SonarQube
     analysis). Say that IntelliJ's inspections were not run and which files were left unchecked; never report them as
     clean.
2. `./scripts/check-changes.sh` passes, and you say which checks it did not run. For coverage, write the missing tests;
   only generated code may be added to `sonar.coverage.exclusions`.
3. After the push, read what only CI can tell, even when it passes: the new issues of SonarCloud and CodeQL. Correct
   every SonarCloud issue before the merge (`CI result` fails while one is open): marking one as accepted or as a false
   positive needs its reason and the user's approval.
4. The README, `docs/` and any other affected files are updated.
5. Never silence a finding with a change that makes no sense; explain the false positive instead.
6. Read your own diff (`git diff`, then `git diff --cached`) for leftovers before committing: a line a scripted edit
   duplicated, a line over 120 characters, an import added at the top of the file instead of in its group (`java.*`
   first, then the rest alphabetically, `static` last, as IntelliJ lays them out), a comment or test name that describes
   what the code no longer does. Check with `awk 'length > 120'` the Java files you touched. Prefer the Edit tool to
   `sed`/`awk` for code, and after a scripted edit confirm it changed what you meant and nothing else.

## Before adding a resource

A GitHub environment, an app, a token, a workspace or a role is work for its owner as long as it exists.

- Name what the new one allows or forbids that no existing one does. A new key or a new purpose is no reason: use what
  exists. There are two GitHub environments, `staging` and `production`; a third needs the owner's approval.
- If another part of the design asks for it, as release branches that needed a key did, try to change that part first.
- When the rules of one change, compare all of them again, remove what became a copy, and test that no two are alike.
- Say in the pull request what each new one adds, how to do without it, and what the owner must do by hand.

## Changing how things run

A new or changed credential, environment variable, service or step has to work on every path that runs it, not just
the usual one.

- In a workflow, list every job and every condition that reaches a step needing it (the modes and jobs of
  `scripts/plan-ci.sh`: a pull request, the merge queue, a push to a branch with or without one, forks, Dependabot,
  `workflow_dispatch`, a push to `main`) and make sure each has it, or skips the step on purpose.
- A new CI job goes in `ci.yml` (and in the `needs` of its `result` job), in `scripts/plan-ci.sh` and in
  `PlanCiScriptTest`: the one check the ruleset requires, `CI result`, is only as complete as that list. Skip a job
  with a job-level `if`, never a path filter on the trigger.
- A job whose `if` has no status function (`!cancelled()`, `always()`) is skipped when any job upstream of it, however
  far, was skipped. After a job that a change can skip (`terraform`), give it `!cancelled()` and test the `result` of
  the jobs it needs; a path-only plan hides this, so check the run on `main` for a change that skips that job.
- The token that can apply to AWS or to the repository's settings (`TF_DEPLOY_TOKEN`) is a secret of environments that
  take `main` alone: never a repository secret, and never in a job that a pull request runs
  (`docs/infrastructure.md`). A job that logs in to AWS as `main` has no environment, so it takes what it needs from one
  that has.
- When something is read from outputs or a service that another run creates (Terraform apply, a deployed tenant), say
  in the pull request what runs first and what the first run does before it exists; do not assume the order.
- A cached credential must expire: store its expiry and renew it before then.

## Security and identity changes

- Moving to another identity provider or token format is not proven by unit tests with hand-built JWTs. Before calling
  it done, name what only a real token can show (the `typ` and `aud` headers and claims, the issuer, how scopes and
  roles arrive), say what was not exercised, and have the first run against the real thing report why it rejects a
  token (for example the `WWW-Authenticate` header) instead of only the status code.
- List what the old setup did that the new one must keep (log fields such as `user.name`, claims, defaults) and decide
  each one on purpose; a dropped behaviour needs a line in the pull request.
- A rule that depends on configuration, such as a permission only an admin holds, gets a test that fails when the
  configuration changes, not just a comment.
- Secrets: one per person or purpose, never shared between roles, but no environment for each: a secret goes in the one
  whose rules it needs. Prefer a value generated by Terraform and read from its outputs to one copied by hand into
  several places.

## Protected files

`scripts/check-protected-files.sh` (run by the pre-commit hook; the README lists the files and rules) rejects hand edits
to files that a tool owns, including both lock files: `skills-lock.json` and `src/test/k6/package-lock.json`.

- When it rejects a commit, fix the cause: run the generator or tool that owns the file.
- Skip it only for a legitimate exception, where the owning tool produced the change on its own: for example
  `npm update` or `npm audit fix` changing only `package-lock.json`, or a skill update changing only its lock entry.
- Skipping turns off every rule for that commit, so commit the exception alone: check
  `git diff --cached --name-status`, run `SKIP_PROTECTED_FILES_CHECK=1 git commit`, and give the reason in the commit
  body.
- Ask before skipping, saying which file and why. Never use `--no-verify` to get past it.

## Third-party skills

The vendored skills (`skills-lock.json`) give general advice: where they disagree with this file or with the project's
conventions, the project wins. In particular, k6 scripts live in `src/test/k6/` (not `k6/scripts/`) and are run through
their `*IT` wrappers (see the README); ask before installing or building tools.

## Dependencies and workflows

- Check the latest version of a dependency or action before pinning it.
- No personal access tokens in workflows.

## API artifacts (Postman files and k6 client)

The Postman collection and specification (`postman/collections/`, `postman/specs/`) and the k6 client
(`src/test/k6/generated/`) are generated from the application's OpenAPI description - never edit them by hand.
**Any change to an endpoint, a request/response record or model, a validation rule, a security requirement or scope, an
error response, or `OpenApiConfiguration` must be documented with the OpenAPI annotations, covered in
`src/test/resources/postman/scenarios.yaml`, and followed by `./scripts/generate-api-artifacts.sh`, committing the
regenerated files with the change.** Follow the `api-artifacts` skill for the full procedure, and run
`./scripts/generate-api-artifacts.sh --check` before finishing.

`scripts/check-api-compatibility.sh` (oasdiff) fails when a change breaks the clients of the same major version. Prefer
a compatible change; if it is on purpose, a commit says it (`feat!: ...` or `BREAKING CHANGE: ...`).

## Branches

- Name a branch `<type>/<short-description>`. The type says what it is for (`feature`, `bugfix`, `docs`, `test`,
  `ci`, `build`, `refactor`, `perf` or `chore`), and the description, short, in lower case and hyphenated, says
  what it intends to do: `feature/improve-http-response-codes`, `bugfix/sonar`.
- Never keep a generated name (`main-jxs5a1`, `claude/...`), even when a session proposes one. The tools' own
  branches (`dependabot/`, `security/fix-`) and those of the release workflows keep theirs.

## Commits

- **Always follow the [Conventional Commits](https://www.conventionalcommits.org/) specification** for commit messages:
  `<type>(<optional scope>): <description>` with a type such as `feat`, `fix`, `docs`, `test`, `ci`, `build`,
  `refactor`, `perf` or `chore`, an imperative lower-case description, and `!` or a `BREAKING CHANGE:` footer for
  breaking changes. Follow the title with a body explaining what is being committed and why, not just which files.
- **Group changes into logical commits** instead of committing many unrelated files at once: one coherent change per
  commit (for example the documented API, then the generator built on it, then its tests, then CI), each leaving the
  build working. Stage by path (`git add <paths>`), never `git add -A`, and check `git diff --cached --name-status`
  before every commit: one path that matches nothing makes `git add` stage none of the others.
- Only commit when asked to.

## Pull requests

- `main` only allows squash merges, so each pull request becomes one commit there: give it a Conventional Commits title,
  and use separate pull requests for changes that must stay separate in `main`'s history.
- Don't add `[skip ci]` to commits that touch code, `pom.xml` or workflows: the squash message collects them all.
