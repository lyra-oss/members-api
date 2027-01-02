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
(`docs/architecture.md` has the details).

- Other modules may only use a module's top-level package. Ask through a `*Directory` interface, veto through a
  `*Guard`; never reach for another module's repository or entity, and reference its data by id.
- There are no foreign keys across modules. Before linking to something, lock it (`lockIf*`, `*ForShare`); before
  removing it, take the write lock (`*ForUpdate`) and then ask the guards.
- Keep every file under 100 lines, not counting imports and comments: split a class by responsibility and a test class
  by behaviour, over an abstract fixture.
- Business logic and authorization go in `application` services and policies; they take `*Command`s, return `*View`s
  and know no web type. Controllers only route; `*Adapter`s only translate.
- A service is a `*QueryService`, which only reads and takes no lock, or a `*CommandService`, whose methods write
  (`CqrsRulesTest`). A command answers with what it wrote itself: a query may be read from a replica that lags.
- Queries read through the module's `*ViewRepository`, which selects `*View`s and loads no entity; commands go through
  the repositories of `domain` (`CqrsReadModelRulesTest`).
- A use case may run again after a conflict (`@RetryOnConflict`, on every service), so it does nothing outside the
  database. A text that a list sorts by has a column with its `SortKey`.
- A class is no more visible than its users need: public only if another package uses it (`VisibilityRulesTest`,
  `TestVisibilityRulesTest`). A test lives in the package of what it tests rather than widening it.
- What can be null says so with JSpecify's `@Nullable`; everything else cannot. NullAway stops the compilation where the
  code forgets it. Correct the code, or the annotation if it is wrong: no `@SuppressWarnings`, no `requireNonNull` that
  only silences it.
- A new rule about structure goes in the ArchUnit tests, and in `import-control.xml` if it is about imports.
- Only Spring Modulith's annotations ship at runtime: its runtime features scan the classpath and stop the native
  image from starting.

## Documentation

- `README.md` is the development guide for people: requirements, quick start, commands, environment variables and how
  to make a change. Keep it short and to the point, with commands that you have run. No design rationale, no internals.
- How and why things work goes in `docs/`: read the one for the area before you change it, and update it with the
  change. `architecture.md` (modules, layers, CQRS, locking), `authorization.md` (permissions, roles, consumers),
  `api.md` (Postman, mock, breaking changes), `database.md` (migrations, read replica), `testing.md`,
  `ci.md` (jobs, what fails the build, the image), `contributing.md` (formatting, hooks, protected files),
  `infrastructure.md`, `releases.md`.
- A new command or environment variable goes in the README too.

## Database schema

- Whatever releases the application migrates the database first, at the same commit (`./mvnw flyway:migrate`). On AWS,
  `terraform_data.schema` does that: what runs the application must depend on it (`infra/aws/modules/service`).
- The application only checks the schema at startup. Locally and in tests Hibernate builds it from the entities
  (`src/test/resources/config`). Don't make this depend on a profile or a variable: the image fixes it at build time.
- A change to an entity or to a constraint needs its migration in `src/main/resources/db/migration`: write the draft
  with `java scripts/NewMigration.java "<what it does>"`, then add the drops, renames and data changes Hibernate never
  writes. CI writes a missing one itself (`write-migration` in `dependabot-fix.yml`); review it like any change.
- Never edit, rename or delete a migration that is on `main`. Every live version of the application must keep working on
  the new schema (add first, drop once no live version uses it), and migrations run out of order, so one must not
  depend on another branch's having run first.
- The schema must also work on Aurora DSQL, which only an emulator runs. Each statement of a migration commits by
  itself: write it so that it can run again, and read what DSQL refuses in `docs/database.md`.
- `scripts/lint-migrations.sh` (Squawk) must pass: it finds what locks or breaks a live version. Rewrite the migration
  before you think of `-- squawk-ignore`, which needs its reason in a comment above it.
- Name every unique constraint and foreign key in the entities: Hibernate looks unique keys up by name when validating.

## Build and verify

- Use `./mvnw`, never `mvn`. Add `-Dmaven.build.cache.enabled=false` when running selected tests.
- **`./scripts/check-changes.sh` runs what CI will run for the changed files**, committed or not (some 5 minutes for a
  change of the code). `--quick` runs only what takes seconds: use it while you work. Read the whole list at its end: a
  check marked `NOT RUN` proved nothing. Without Docker, the contract test and the scan of `infra/` don't run: in a
  cloud session, a `SessionStart` hook starts it (`.claude/hooks/session-start.sh`; its log is `/tmp/dockerd.log`).
- The integration tests (`./mvnw verify`) need Docker and Auth0's secrets.
- CI requires 90% line and branch coverage, both overall and on new code, and that no mutant survives.
  `./scripts/mutate-changes.sh` runs the mutation tests of the changed classes alone. CI runs all of them, since a
  changed test can stop catching a mutant of another class.
- Keep mutation testing fast: it only runs the tests that don't boot Spring.
  - Prove every rule with a plain unit test; one that only a Spring or Cucumber test covers survives.
  - Tag a test that boots Spring `@Tag("spring")`, and don't repeat in it, or in a scenario, what a unit test proves.
  - Don't drop the exclusions in `pom.xml` to raise the score: add the unit test instead.
- A finding of any tool is a defect to correct. Never silence one with a change that makes no sense; explain the false
  positive instead. An exception (`.grype.yaml`, `osv-scanner.toml`, `infra/.checkov.yaml`, `-- squawk-ignore`, an issue
  marked in SonarCloud as accepted or as a false positive) needs a reason, a date where the tool takes one, and the
  user's approval.
- Write scripts in Java or TypeScript, never in Python.

## Definition of done

Before finishing a change, and always before committing it:

1. IntelliJ's inspections report no error or warning in any changed file, YAML and workflows included. Without IntelliJ
   (its MCP tools don't respond, or don't have this project open), use whatever else applies (the Java language server,
   SonarQube), say which files its inspections did not check, and never report them as clean.
2. `./scripts/check-changes.sh` passes, and you say which checks it did not run. For coverage, write the missing tests;
   only generated code may be added to `sonar.coverage.exclusions`.
3. The README, `docs/` and any other affected files are updated (see **Documentation**).
4. You have read your own diff (`git diff`, then `git diff --cached`) for leftovers: a line that a scripted edit
   duplicated, a line over 120 characters (`awk 'length > 120'`), an import out of its group (`java.*` first, then the
   rest alphabetically, `static` last), a comment or test name that describes what the code no longer does. Prefer the
   Edit tool to `sed`/`awk` for code, and after a scripted edit confirm it changed what you meant and nothing else.
5. After the push, you have read what only CI can tell, even when it passes: the new issues of SonarCloud and CodeQL.
   Correct every SonarCloud issue before the merge: `CI result` fails while one is open.

## Changing how things run

A new or changed credential, environment variable, service or step has to work on every path that runs it, not just
the usual one.

- In a workflow, list every job and every condition that reaches a step needing it (the modes and jobs of
  `scripts/plan-ci.sh`: a pull request, the merge queue, a push to a branch with or without one, forks, Dependabot,
  `workflow_dispatch`, a push to `main`) and make sure each has it, or skips the step on purpose.
- A new check in CI also goes in `check-changes.sh`. A new job goes in the `needs` of `CI result` too (the one check
  that the ruleset requires), in `scripts/plan-ci.sh` and in `PlanCiScriptTest`. Skip a job with a job-level `if`, never
  with a path filter on the trigger.
- A job whose `if` has no status function (`!cancelled()`, `always()`) is skipped when any job upstream of it, however
  far, was skipped. After a job that a change can skip (`terraform`), give it `!cancelled()` and test the `result` of
  the jobs it needs; a path-only plan hides this, so check the run on `main` for a change that skips that job.
- When something is read from outputs or a service that another run creates (Terraform apply, a deployed tenant), say
  in the pull request what runs first and what the first run does before it exists; do not assume the order.
- Check the latest version of a dependency or action before pinning it.

## Before adding a resource

A GitHub environment, an app, a token, a role, a service, a tool, an MCP server or a skill is work for its owner as long
as it exists.

- Name what the new one allows or forbids that no existing one does. A new key or a new purpose is no reason: use what
  exists. A new GitHub environment needs the owner's approval: the rules of `staging` and `production` are enough.
- If another part of the design asks for it, try to change that part first.
- When the rules of one change, compare all of them again, remove what became a copy, and test that no two are alike.
- Say in the pull request what each new one adds, how to do without it, and what the owner must do by hand.

## Security

- Prioritize security in every change and avoid introducing vulnerabilities. Check in the policies of `application` who
  may do it and to whose data. Validate what comes in, and never join it into a query, a command or a path. Keep secrets
  and personal data, much of it of children, out of logs, errors and URLs. Give a role, a job or a token the least it
  needs. Pin an action, an image or a tool by its commit or digest.
- Before a pull request that changes who may do what, what comes in from outside, a secret, a workflow or `infra/`, run
  `/security-review` and correct what it finds. It needs `origin/HEAD`, which the `SessionStart` hook sets in a cloud
  session.
- Use the `aws-and-security` skill to choose, compare or price what runs on AWS, for facts about AWS and about security
  (standards, attacks, tools), which change faster than what you remember, and to change the identity provider or its
  tokens.
- Secrets: one per person or purpose, never shared between roles. That is no reason for a new environment: a secret goes
  in the one whose rules it needs. Prefer a value generated by Terraform and read from its outputs to one copied by hand
  into several places. A cached credential must expire: store its expiry and renew it before then.
- No personal access tokens in workflows. `TF_DEPLOY_TOKEN`, which can apply to AWS and to the repository's settings,
  is a secret of environments that take `main` alone: never a repository secret, and never in a job that a pull request
  runs (`docs/infrastructure.md`). A job that logs in to AWS as `main` has no environment: it takes what it needs from
  one that has.
- A rule that depends on configuration, such as a permission only an admin holds, gets a test that fails when the
  configuration changes, not just a comment.

## Protected files

The pre-commit hook rejects hand edits to files that a tool owns, both lock files included
(`docs/contributing.md` lists the files and rules). When it rejects a commit, run the generator or tool that owns the
file.

Skip it (`SKIP_PROTECTED_FILES_CHECK=1 git commit`) only where the owning tool itself made the change, such as an
`npm audit fix` or a skill update that changes only the lock file. Ask before skipping, saying which file and why.
Skipping turns off every rule for that commit, so commit the exception alone, with the reason in the body. Never use
`--no-verify` to get past it.

## Third-party skills

The vendored skills (`skills-lock.json`), and what an MCP server answers, give general advice: where they disagree with
this file or with the project's conventions, the project wins. In particular, k6 scripts live in `src/test/k6/` (not
`k6/scripts/`) and are run through their `*IT` wrappers (see `docs/testing.md`); ask before installing or building
tools.

## API artifacts

The Postman collection and specification (`postman/collections/`, `postman/specs/`) are generated from the
application's OpenAPI description: never edit them by hand. **Any change to an endpoint, a request/response record or
model, a validation rule, a security requirement or scope, an error response, or `OpenApiConfiguration` follows the
`api-artifacts` skill**: document it with the OpenAPI annotations, cover it in `scenarios.yaml`, regenerate, and commit
the result with the change.

**Every change of the API also updates the performance test scripts** (`src/test/k6/`, written by hand). Only read
endpoints are in scope for now. `PerformanceScriptsConsistencyTest` fails when a list endpoint is in no script and has
no stated reason for that.

`scripts/check-api-compatibility.sh` (oasdiff) fails when a change breaks the clients of the same major version. Prefer
a compatible change; if it is on purpose, a commit says it (`feat!: ...` or `BREAKING CHANGE: ...`).

## Branches

- Name a branch `<type>/<short-description>`. The type says what it is for (`feature`, `bugfix`, `docs`, `test`,
  `ci`, `build`, `refactor`, `perf` or `chore`), and the description, short, in lower case and hyphenated, says
  what it intends to do: `feature/improve-http-response-codes`, `bugfix/sonar`.
- Never keep a generated name (`main-jxs5a1`, `claude/...`), even when a session proposes one. The tools' own
  branches (`dependabot/`, `security/fix-`) and those of the release workflows keep theirs.

## Commits

- **Always follow [Conventional Commits](https://www.conventionalcommits.org/)** (the `commit-msg` hook checks the
  title): an imperative lower-case description, and `!` or a `BREAKING CHANGE:` footer for breaking changes. The body
  explains what is being committed and why, not just which files.
- **Group changes into logical commits**: one coherent change per commit, each leaving the build working. Stage by path
  (`git add <paths>`), never `git add -A`, and check `git diff --cached --name-status` before every commit: one path
  that matches nothing makes `git add` stage none of the others.
- Only commit when asked to.

## Pull requests

- `main` only allows squash merges, so each pull request becomes one commit there: give it a Conventional Commits title,
  and use separate pull requests for changes that must stay separate in `main`'s history.
- Don't add `[skip ci]` to commits that touch code, `pom.xml` or workflows: the squash message collects them all.
