# Fixing vulnerable dependencies

Read by the Claude agents of `snyk-weekly-fix.yml` (creates the fix) and `dependabot-fix.yml` (repairs a failing
`snyk/fix-*` pull request). The goal is a **minimal, simple `pom.xml`**: every override we carry is a liability.

## Unattended run: this file wins over `.claude/CLAUDE.md`

You run in CI without a person: nobody answers questions, so never stop to ask or to wait for a confirmation. You still
load `.claude/CLAUDE.md`, which is written for interactive sessions. Where it disagrees with this file, this file wins:

- "Only commit when asked to", "ask before ..." and "ask before skipping": the workflow prompt already asks you to
  commit, push and open the pull request. Do it, and never use `SKIP_PROTECTED_FILES_CHECK` or `--no-verify`.
- "Definition of done": only the *Verification* section below applies. The IntelliJ, SonarQube and language-server
  checks, `CheckCoverage` and the README update are not part of this job (a dependency bump changes none of them). If a
  bump changes the OpenAPI description, run `./scripts/generate-api-artifacts.sh` and commit what it regenerates.
- "Ask before installing or building tools": use only what the runner has (`./mvnw`, `jq`, `git`, `gh`).
- A step that cannot run here (for example, a Docker-based test) does not stop the job: run what can run and list the
  rest as *not run* under *Verification* in the pull request description.

Open the pull request whenever at least one finding is fixed. Skip it only when nothing can be fixed, and then say in
your last message which findings you left and why. Always end with one message: the pull request URL, or the reason
there is none. A run that ends without either is a failure.

## Input

`vulnerability-findings.json` (untracked, written by `./scripts/find-vulnerabilities.sh`; if missing, run it). It has
what Grype and Snyk found and a new version fixes. Each entry has the vulnerable `package` and its `version`, the `id`,
the `cves`, the `severity`, the versions it is `fixedIn` (for every line of the library: take the one of ours) and, when
Snyk found it, the `paths` that lead to it.

## Procedure

For every vulnerable package, pick the **first applicable** option:

1. **Update a version property.** Find which mechanism controls the vulnerable artifact's version and change that
   property to a version that contains the fix (the lowest one that does, unless a newer patch of the same line exists):
   - the Spring Boot parent's managed versions: override with the property Spring Boot's
     `spring-boot-dependencies` BOM uses (e.g. `tomcat.version`, `logback.version`). Look it up in the BOM
     (`~/.m2/repository/org/springframework/boot/spring-boot-dependencies/<version>/*.pom`) - do not guess;
   - an imported BOM whose version is a property (e.g. `jackson-bom.version`, `cucumber.version`);
   - any other `*.version` property already defined in our `pom.xml`.
2. **Otherwise, add an entry to `<dependencyManagement>`** (a `<dependency>` with the fixed `<version>`; a BOM `import`
   if a whole family needs it). Never add a plain `<dependency>` to force a version, and never use `<exclusions>` or
   other tricks to dodge a finding.

If the fix is a *direct* dependency's own newer version, bump that dependency (its property, or the parent
version if the dependency is managed by the Spring Boot parent) instead of forcing its transitive child.

## Transitive dependencies - keep the POM simple

- **Do not force a transitive version if its parent dependency already provides a fixed one.** Prefer bumping the
  parent (via rule 1) and verify with `./mvnw -B dependency:tree -Dverbose` that the resolved transitive version is
  fixed before adding any override for the child.
- **Audit our existing overrides on every run, not just the vulnerable ones.** For each override that exists to pin
  a transitive/managed version (version properties overriding the parent's, `<dependencyManagement>` entries - read
  the comment next to it for the reason), check whether it is now redundant: temporarily remove it and compare the
  resolved version (`./mvnw -B dependency:tree`, `./mvnw -B help:evaluate -Dexpression=<property> -q -DforceStdout`
  against the parent/BOM's value). If what the parent or BOM resolves to is **at least our pinned version** (and
  the scan finds nothing in it), delete the override - property, `<dependencyManagement>` entry and its now-orphaned comment.
  Keep an override only if it is still needed (the parent resolves lower, the artifact isn't managed by the parent
  at all, or its comment states a non-security reason that still holds).
- This also applies in the same run: if bumping a parent fixes a child you had pinned earlier, remove that pin.

## Verification (all must pass before committing)

1. `./scripts/find-vulnerabilities.sh`, run again, leaves nothing in `vulnerability-findings.json` that you meant to
   fix, and does not fail (it fails when the new versions bring other vulnerabilities).
2. `./mvnw -B verify` passes (the `-Dit.image` integration tests need Docker and may be skipped locally; unit tests,
   ArchUnit, checkstyle and JaCoCo checks must pass).

Never move to a pre-release version (milestone, alpha, beta, RC, snapshot) to fix a finding.

If a bump breaks compilation or tests, fix the production/test code minimally and compatibly. If a vulnerability has
no fixed version available, leave it, and list it in the PR description.

## Output

- Edit `pom.xml` (and code only if a bump requires it). Keep the existing formatting (`.editorconfig`).
- **Group every version property that exists because of a vulnerability** (new ones and the ones already there) in a
  single block of the `<properties>` section, introduced by the comment
  `<!-- Dependency versions overridden due to vulnerabilities -->`, placed right after the `<!-- Dependency versions -->`
  block (the same way plugin and dependency versions are already grouped under their own comments). Create the block
  if it doesn't exist; move a property into it when it is bumped for a vulnerability; delete the block when it
  becomes empty. Properties that are ordinary version choices (not security overrides) stay where they are.
  `<dependencyManagement>` entries added for vulnerabilities go under an equivalent comment.
  Add a short per-property comment naming the CVE only when the reason isn't obvious.
- Commit with a message starting `fix(deps):`. Stage explicit paths (never `git add -A`; `vulnerability-findings.json` must
  not be committed).
- **PR description** - a quick summary of the whole dependency review, with these sections:
  1. *Vulnerabilities fixed*: a table of vulnerability (CVE or other id, severity) -> package and old -> new version ->
     action taken (property bumped / `<dependencyManagement>` added / fixed by bumping the parent).
  2. *Overrides removed*: every property or `<dependencyManagement>` entry deleted because the parent/BOM now
     provides an equal or newer version, with the version the parent resolves to.
  3. *Overrides kept*: every existing override the audit examined and kept, with the reason (e.g. "parent resolves
     3.1.8 < our 3.2.4").
  4. *Not fixed*: findings left alone (no fixed version, pre-release only, breaking incompatibility) and why.
  5. *Verification*: the results of `find-vulnerabilities.sh` and `./mvnw -B verify`.

## Hard rules

Never edit anything under `.github/`; never delete, disable or weaken tests, coverage or mutation thresholds; never
touch branches other than your own.
