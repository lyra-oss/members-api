# members-api

Lyra OSS - Members API

## Configuration

The following properties must be set for the application to start successfully.

### Database

The application requires a PostgreSQL database. Configure the connection with:

| Property                     | Description                                                                        |
|------------------------------|------------------------------------------------------------------------------------|
| `spring.datasource.url`      | JDBC URL of the PostgreSQL database (e.g. `jdbc:postgresql://localhost:5432/mydb`) |
| `spring.datasource.username` | Database username                                                                  |
| `spring.datasource.password` | Database password                                                                  |

The application never changes the schema (it needs no right to): the release migrates it first, and at startup the
application only checks the result. See [Database schema](#database-schema).

### OAuth2

The application is an OAuth2 resource server for JWT access tokens issued by [Auth0](https://auth0.com/), whose tenant
is defined in `infra/auth0` (see [Infrastructure](#infrastructure)). Configure it with:

| Property                                               | Description                                                              |
|--------------------------------------------------------|--------------------------------------------------------------------------|
| `spring.security.oauth2.resourceserver.jwt.issuer-uri` | The tenant (e.g. `https://dev-ukjpr4q6tsnlrp5h.us.auth0.com/`)           |
| `spring.security.oauth2.resourceserver.jwt.audiences`  | The API's identifier; already set to `https://api.lyra.edu/members`      |

> **Local development:** run `./mvnw spring-boot:test-run` instead of `spring-boot:run`. It starts the application
> from the test classpath with `TestEnvironmentConfiguration` imported, which brings up PostgreSQL as a
> Testcontainers-managed container and accepts the development tenant's tokens — only a running Docker daemon is
> needed.

Tests that log in to the tenant need two environment variables: `AUTH0_TEST_CLIENT_ID` and `AUTH0_TEST_USER_PASSWORDS`,
a JSON object with the password of each test user by e-mail address. Both are outputs of the Terraform workspace of the tenant's test users (`infra/auth0/test-users`), which generates the
passwords; the workflows read them from there. To set them locally, after `terraform login` and with
`TF_CLOUD_ORGANIZATION` and `TF_CLOUD_PROJECT` exported:

```shell
terraform -chdir=infra/auth0/test-users init
export AUTH0_TEST_CLIENT_ID=$(terraform -chdir=infra/auth0/test-users output -raw test_client_id)
export AUTH0_TEST_USER_PASSWORDS=$(terraform -chdir=infra/auth0/test-users output -json test_user_passwords)
```

#### Permissions and roles

The code owns the permissions: the `@OAuthScope` list of `OpenApiSecurityConfiguration` names and describes each one,
and `scripts/generate-api-artifacts.sh` writes them to [`security/permissions.json`](security/permissions.json), which
is protected like the other generated files. Which of them each role holds is in
[`infra/auth0/access-model.yaml`](infra/auth0/access-model.yaml). The tenant is provisioned from both. A user's token carries
the permissions of their roles in its `permissions` claim, whatever the client asks for, and each endpoint requires
them as `SCOPE_*` authorities:

| Resource   | Create              | Read              | Update              | Delete              |
|------------|---------------------|-------------------|---------------------|---------------------|
| Parents    | `parents.create`    | `parents.read`    | `parents.update`    | `parents.delete`    |
| Kids       | `kids.create`       | `kids.read`       | `kids.update`       | `kids.delete`       |
| Schools    | `schools.create`    | `schools.read`    | `schools.update`    | `schools.delete`    |
| Teachers   | `teachers.create`   | `teachers.read`   | `teachers.update`   | `teachers.delete`   |
| Classrooms | `classrooms.create` | `classrooms.read` | `classrooms.update` | `classrooms.delete` |
| Adults     |                     | `adults.read`     | `adults.update`     |                     |

`classrooms.update` also gates the classroom's teaching-staff and roster endpoints (adding and removing teachers and kids,
setting and removing the tutor), `parents.update` gates binding an existing kid to a parent (`PUT /parents/{id}/kids/{kidId}`),
`teachers.update` gates a school's staff (`PUT` and `DELETE /schools/{id}/teachers/{teacherId}`), and `adults.update`
gates granting and revoking the parent and teacher roles. Listing parents takes `parents.read` and `adults.read`.

Beyond permissions, *which* records a caller may read or update depends on who they are. The policies read only one
role from the token, `admin` (its `https://lyra.edu/roles` claim is mapped to `ROLE_*` authorities). Being a parent or a
teacher is the application's own data, read through the caller's id, so no policy trusts the token for it. The Auth0
roles `parent` and `teacher` exist to grant permissions; the sign-up work will keep them in step with the database
(see the `@planned` scenarios in `src/test/resources/edu/lyra/members/api/adult/sign-up.feature`):

| Role      | Entitlement                                                                                                                                                                                                                                                                                                                                   |
|-----------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `admin`   | Full access: anything below, plus creating, changing and deleting schools, appointing directors, administering people and listing parents.                                                                                                                                                                                                    |
| `parent`  | Can read and change only their own account and their own kids, and register or delete those kids. Binding a kid to their own account is limited to one they created and that no other parent has.                                                                                                                                             |
| `teacher` | Can list the kids of the classrooms they teach or tutor (`GET /schools/{schoolId}/classrooms/{classroomId}/kids`). As a classroom's **tutor**, can also update those kids, enrol and remove them, and manage its teaching staff. Can read and change only their own teacher account, join a school while they have none, and leave their own. |

`GET /kids` lists the caller's own children, so someone who is both a parent and a teacher finds their pupils through
the classroom, not there. An admin gets every kid.

A scope alone is not enough to read, register or change a parent or a kid, not even one under the caller's own id:
that also takes the `parent` role, and changing a teacher account takes the `teacher` role. Whatever creates users in
the identity provider must grant them. A caller with neither role can still register as a parent or a teacher.

A school may have a **director**: a member of its staff, appointed and removed by an admin
(`PUT /schools/{id}/director/{teacherId}`, `DELETE /schools/{id}/director`). Signed in with the `teacher` role, the
director runs that school: they take in teachers who have no school, remove its staff, create, manage and delete its
classrooms, and read, enrol and remove its pupils. Only they and an admin create or delete classrooms. They cannot
edit or delete a kid, move a teacher from another school, or change the school itself.

Moving a kid who is already in a classroom takes those rights over both classrooms, so nobody but an admin can take a
pupil from someone else's.

## Database schema

The schema is changed by the migrations in `src/main/resources/db/migration` ([Flyway](https://flywaydb.org/), the
open-source edition), and it is built differently where it runs:

| Where                                   | The schema comes from                                | At startup                                         |
|-----------------------------------------|------------------------------------------------------|----------------------------------------------------|
| The jar and the native image (releases) | the migration step of the release, before deployment | Flyway checks it, then Hibernate validates it      |
| Local runs and tests                    | Hibernate, from the entities (`create-drop`)         | nothing to check; no migration is needed to try a change |

The application never migrates itself, so it can run with an account that owns nothing. It checks that the database has
every migration it knows, and that none changed (`SchemaValidationConfiguration`). Migrations that it does not know are
accepted: a database has them during a rolling update, after a rollback, or once another live version has migrated it.
Then Hibernate validates tables, columns, types, unique keys and indexes. Without its migrations the application does
not start.

Local runs and tests are set apart by `src/test/resources/config/application.properties`, which is not in the jar. Don't
switch this with a profile or a variable instead: the native image fixes Flyway's presence when it is built, so a
setting that adds it at startup is ignored.

### Releasing a schema change

1. Change the entities. Everything local keeps working.
2. Run `java scripts/NewMigration.java "<what it does>"` (it needs Docker). It asks Hibernate for the statements that
   bring the migrated schema up to the entities, and saves them as `V<time>__<what_it_does>.sql`, where the time is
   when it was written, in UTC (`V20270110120000__add_a_column.sql`).
3. Read the file. Hibernate adds tables, columns, indexes and constraints, and changes column types; it never drops,
   renames or copies data, so write those by hand. A new `not null` column needs a default, or a step that fills it
   first, or the migration fails on a table with rows.
4. Push. CI tells whether the migrations give the schema of the entities (`MigrationsMatchEntitiesIT`), whether the
   entities need statements no migration runs (`MigrationDraftIT`), whether every migration works on tables that have
   rows (`MigrationsKeepDataIT`) and whether a database Hibernate built is adopted (`LegacyDatabasesIT`). The
   integration tests migrate their database as a release does before they start the application.
5. Release: the migration step runs on the environment's database, and then the application of the same commit is
   deployed. On AWS, Terraform does both, in that order.

When the schema checks fail on a branch of this repository because the entities changed without their migration, the
job `write-migration` of `dependabot-fix.yml` (it is there because the federation rule that authenticates Claude is
pinned to that file) runs them again and asks Claude to write the migration: Hibernate's draft from
`scripts/NewMigration.java`, completed with what Hibernate cannot write. Claude may only add files to
`src/main/resources/db/migration`; a step checks that, runs `scripts/run-schema-checks.sh` again, and only then is
anything pushed. The push re-runs CI. It makes two attempts per pull request (labels `claude-migration-attempt-<n>`),
then comments and leaves it to a person. The tests cannot tell whether a drop or a rename is what you meant:
**review the generated migration like any other change** (a CODEOWNERS entry for
`src/main/resources/db/migration/` can require it).
It reads the pull request description, so say there when a field is renamed rather than replaced. The workflow runs from
`main`, so a change to it only takes effect once merged.

Rules a migration follows:

- **Every live version keeps working.** Between the step and the deployment, during a rolling update, and for as long
  as an older version stays live, its application runs on the new schema. Add first (a column, nullable or with a
  default), change the code, and drop once no live version uses it.
- **A migration that reached `main` or a release never changes.** Flyway stores its checksum and refuses a changed one;
  the `java` job of CI (`scripts/check-applied-migrations.sh`) refuses the edit, and the pre-commit hook an edit of one
  on `main`. Write a new migration.
- **There is no undo** (it is a paid Flyway feature). To go back, write a migration that does.
- **`CREATE INDEX CONCURRENTLY` goes in a migration of its own**, since it cannot run in a transaction. Each other
  migration runs in one, and is rolled back whole if it fails.
- **A migration does not depend on one written on another branch having run before or after it.** A migration older
  than one the database already has still runs (`outOfOrder`): a database that got a fix of an older version gets the
  earlier migrations of the next one afterwards, while an empty database gets them all in the order of their versions.
  The versions are times, so two branches don't take the same one (`MigrationNamesTest`); `V1` to `V3` are older than
  that rule.
- **A release never drops a migration it had.** Flyway no longer reports one that is missing, since a version does not
  know those of the others: `scripts/check-applied-migrations.sh` is what refuses the removal or the rename.
- **A release has the migrations of the releases before it, candidates included.** The releases that run share one
  database, so the migration of a fix on an older line is copied to a newer line before the next release of that one:
  `scripts/release/CheckReleaseMigrations.java` stops the cut of a release branch, a candidate and a final version until
  then. A patch of an older line needs none of the newer ones.

### The migration step

`./mvnw flyway:migrate` migrates the database that `FLYWAY_URL` (`jdbc:postgresql://<host>:<port>/<database>`),
`FLYWAY_USER` and `FLYWAY_PASSWORD` name; its settings are in the pom, and the Flyway version is the application's. The
user must own the tables, since only an owner changes one, and may create roles: `V3` creates `members_api`, the account
of the application, which can `select`, `insert`, `update` and `delete` rows and change no table. It has no password. On
AWS it logs in with IAM (see [Infrastructure](#infrastructure)); anywhere else, give it one to use it. Several runs at
once wait for each other's lock.

A database that Hibernate built before the migrations existed is adopted by the first run: Flyway finds tables and no
history, takes the schema as version 1, and `V2` names the unique keys and foreign keys as the entities do (Hibernate
looks unique keys up by name). It finds each one by its columns, so the names the database has don't matter, and it
stops, changing nothing, where one is missing. A database from before parents and teachers became role flags on `ADULTS`
(it still has `PARENTS` and `TEACHERS` tables), or where `KIDS` still has a foreign key to `CLASSROOMS`, is not adopted:
recreate it.

On AWS the database has no address outside its network, so CodeBuild runs the step inside it, and Terraform starts it as
part of a release (`infra/aws/modules/service/schema.tf`). Before it migrates, the build:

1. Downloads the release's migration package (the migrations, the pom and the Maven wrapper) and its attestation from
   the GitHub release, and verifies with `gh attestation verify` that `publish.yml` built it from the release's tag and
   commit. It needs no login to GitHub. The commands are held in Terraform
   (`infra/aws/modules/platform/migrations-package.tf`), not in the package that they judge.
2. Stops if the database has applied a migration that is neither on `main` nor in a `v*` tag, candidates included:
   somebody migrated it with other files. From those refs it takes only the `V*.sql` and `R*.sql` files, so the check
   runs no SQL of theirs.

So the step only takes releases, candidates included. The role that releases cannot replace the build's commands
(`infra/aws/trust.yml`). This stops a release from migrating with other files. It does not stop a person with the
database owner's password, or one who may change the CodeBuild project or the variables of a build. And whoever may push
a `v*` tag can make the history check accept a migration by putting it in the tag. The version of `gh` that verifies,
and its checksum, are pinned in `migrations-package.tf`: update them by hand.

No workflow of GitHub holds the login of a database or migrates one itself. For a database that is not on AWS, run the
step from a machine that reaches it, at the commit to release. **A release to such a database must run it before it
deploys.**

## People and their roles

Everyone is an *adult*, identified by the `https://lyra.edu/id` claim of their token. Being a parent or a teacher is a flag on that adult,
and one adult can be both. The flags decide what someone is eligible for: only a parent can have kids, and only a
teacher can work at a school, tutor a classroom or teach in one. Which school a teacher works at (one at most) belongs
to the school, not to the adult.

`/parents` and `/teachers` are views of the adults holding each flag. Deleting a parent or a teacher only removes that
flag: the account and its other role stay. Removal is refused (`409`) while anything still depends on it:

| To remove                    | First                                                          |
|------------------------------|----------------------------------------------------------------|
| The parent role              | Delete their kids, or hand them over to another parent         |
| The teacher role             | Take them out of every classroom, then out of their school     |
| A teacher from their school  | Take them out of every classroom, and end their directorship   |
| A school                     | Delete its classrooms and remove its staff                     |
| A classroom                  | Delete its kids, or move them to another classroom             |

## Architecture

A modular monolith, built with [Spring Modulith](https://spring.io/projects/spring-modulith). Each feature module is
a top-level package that could become a service of its own:

| Module   | Owns                                                                           | May use           |
|----------|--------------------------------------------------------------------------------|-------------------|
| `adult`  | Adults and their parent and teacher roles; `/adults`, `/parents`, `/teachers`  | nothing else      |
| `school` | Schools, their staff and classrooms; `/schools`, `/classrooms`                 | `adult`           |
| `kid`    | Kids, whose they are and where they attend; `/kids` and kid links              | `adult`, `school` |

`config` is the shared kernel and `exceptions` the failures every module may report. `ModularityTest` fails on a cycle,
an undeclared dependency or any use of another module's internals. The running application describes the same
structure at `/actuator/modulith`, to any authenticated caller.

### Layers

Inside a module, dependencies only point downwards:

| Package                | Holds                                                                                           |
|------------------------|-------------------------------------------------------------------------------------------------|
| `<module>`             | The public API: the only types other modules may use                                            |
| `<module>.rest`        | Controllers, request and response types, and the `*Adapter` that translates to and from them    |
| `<module>.application` | `*Service` use cases and their `*Policy` authorization, speaking `*Command` and `*View` records |
| `<module>.domain`      | JPA entities and their Spring Data repositories                                                 |

The service layer knows no protocol: it takes commands, returns views and does its own authorization, and each service
call is one transaction. Another protocol, such as gRPC, is one more adapter package calling the same services.
`LayerRulesTest` enforces these boundaries, and Checkstyle's `import-control.xml` rejects a wrong import already at
`./mvnw validate`.

A resource's use cases are split by what they change: `ClassroomService` manages classrooms and
`ClassroomStaffService` their teachers and tutor, `SchoolService` and `SchoolStaffService` do the same for schools,
`KidService` and `KidAssociationsService` for kids and their links. Their policies follow (`KidPolicy`,
`KidAssociationsPolicy`), and the endpoints that change a link live in the resource's `*AssociationsController`.

A failure the API reports as a problem extends `ConflictException` (409), `BusinessRuleException` (422) or
`UnresolvableReferenceException` (400), and `ProblemDetailsControllerAdvice` maps it; the database's own failures are
answered by `DatabaseProblemsControllerAdvice`.

### Between modules

Modules talk through plain Java interfaces, in the same transaction:

- **Questions**: `AdultDirectory` and `ClassroomDirectory`. Their `lockIf*` methods answer and keep the answer true
  until the transaction ends.
- **Vetoes**: before a role or a classroom is removed, every `RoleRevocationGuard` or `ClassroomDeletionGuard` is asked
  whether something still depends on it. A module that comes to depend on one of them adds its own guard.

References across modules are ids, with no JPA association or foreign key. What a foreign key would have prevented is
prevented by locking: creating a link takes a shared lock on the row it points to, and removing that row (or that role)
takes a write lock before asking its guards, so one waits for the other. `ConcurrencyIT` checks this against
PostgreSQL.

Splitting a module out means implementing its interfaces with a client, and finding another mechanism than row locks
for the references that then cross services.

A module renders only its own resources: where a response points at another module's resource it carries a link
(`parent` and `classroom` on a kid, `tutor` on a classroom, `director` on a school).

## Exploring the API

A [Postman](https://www.postman.com/) collection is the API's live, testable documentation. It lives in Postman's
folder format under `postman/collections/Lyra Members API/` and is published to the team's Postman workspace from
`main` (`.postman/resources.yaml`, `.github/workflows/postman-sync.yml`). It has two parts:

- **Scenarios** - complete, self-checking stories through the API (set up a school, register a teacher, enrol a kid,
  grant and revoke roles, handle errors). Each creates the data it needs, asserts every response and removes what it
  created, so it can be run again right away. They are defined in `src/test/resources/postman/scenarios.yaml`.
- **Endpoints** - every operation, grouped by resource, with its description, required scope, example request body
  and every documented response saved as an example.

To use it, select the `local` environment (`postman/environments/local.environment.yaml`) and set the
identity-provider variables: `tokenUrl`, `grantType`, `clientId` and each persona's (`admin`, `parent`, `teacher`)
`...Username` and `...Password` (the client id and passwords are not committed). A pre-request script fetches the tokens, and nothing in the collection is
specific to one identity provider. To run the scenarios from a terminal:

```shell
postman collection run "postman/collections/Lyra Members API" -i Scenarios -e postman/environments/local.environment.yaml \
    --env-var clientId=$AUTH0_TEST_CLIENT_ID \
    --env-var adminPassword=$(jq -r '.["school.admin@example.com"]' <<< "$AUTH0_TEST_USER_PASSWORDS") \
    --env-var parentPassword=$(jq -r '.["smoke.parent@example.com"]' <<< "$AUTH0_TEST_USER_PASSWORDS") \
    --env-var teacherPassword=$(jq -r '.["smoke.teacher@example.com"]' <<< "$AUTH0_TEST_USER_PASSWORDS")
```

`PostmanCollectionIT` runs exactly that against the containerized deliverable on every build, so the collection cannot
silently drift from the API.

The workspace also gets the API's OpenAPI description (`postman/specs/Lyra Members API/index.json`) and a mock of the
API, which `postman-sync.yml` generates from that description.

### Working against a mock

A mock stands in for the API without Docker, a database or an identity provider. It needs only the
[Postman CLI](https://learning.postman.com/docs/postman-cli/postman-cli-installation/), and is not committed:

```shell
postman mock generate "postman/specs/Lyra Members API/index.json" --mode stateful --output target/mock --force
postman mock run target/mock/config.yaml                           # http://localhost:4500/v<major>
curl -H "Authorization: Bearer anything" "http://localhost:4500/v<major>/schools"
```

It keeps what it is sent until it stops, checks each request against the OpenAPI description and answers `401` without
an `Authorization` header. It knows nothing that the description doesn't say: it accepts any token, ignores scopes and
roles, and lets you delete a parent who still has kids. To get a documented error, ask for it with a header such as
`x-mock-response-code: 409`. So it is for developing a client, never for testing the API: `PostmanCollectionIT` does
that. It answers on every network interface while it runs, so never send it a real token.

## Generated API artifacts

The collection, the specification and the k6 client below are **generated** from the application's own OpenAPI
description (springdoc, exported by `OpenApiExportTest` to `target/openapi.json`), so the API is never defined twice.
Never edit them by hand (edits made in the Postman app are overwritten): document the API with the OpenAPI annotations,
cover it in `src/test/resources/postman/scenarios.yaml`, and regenerate after any API change. The script also writes
the major version into the base URL of the hand-written Postman environment, so a new major version needs no edit:
change the version of the pom in a pull request, and CI regenerates the rest.

```shell
./scripts/generate-api-artifacts.sh           # regenerate; commit the result
./scripts/generate-api-artifacts.sh --check   # verify without writing
```

CI runs the check, and on a same-repository branch where it fails, an autofix job regenerates and pushes the result.
To catch it before pushing, enable the repository's opt-in hooks (including the pre-push check) once per clone:

```shell
git config core.hooksPath .githooks
```

The OpenAPI description itself is never served live (there is no `/v3/api-docs` endpoint) — it exists only as a
build-time artifact (see `OpenApiExportTest`) and as the committed specification.

## Code formatting

[`editorconfig-maven-plugin`](https://github.com/ec4j/editorconfig-maven-plugin) applies the rules in `.editorconfig`:

```shell
./mvnw editorconfig:format   # fix
./mvnw editorconfig:check    # verify without writing
```

It covers the standard EditorConfig properties (charset, line endings, final newline, trailing whitespace, indentation
style and, for XML, indentation size). It ignores IntelliJ's `ij_*` properties and `max_line_length`; Java layout is
still IntelliJ's and Checkstyle's job, so keep the `ij_java_*` settings in `.editorconfig` and `checkstyle.xml` in
agreement. It also fails on a property with an empty value, so remove any that an IDE export adds to `.editorconfig`.

A pre-commit hook formats the files being committed. Enable the repository's hooks once per clone:

```shell
git config core.hooksPath .githooks
```

The same setting enables a `commit-msg` hook that requires a
[Conventional Commits](https://www.conventionalcommits.org/) title (skip it with `SKIP_COMMIT_MSG_CHECK=1 git commit`).
CI applies the same rule to pull request titles, since `main` only allows squash merges.

If a file that needs formatting also has unstaged changes, the commit is rejected rather than mixing them in. Skip the
hook with `SKIP_FORMAT=1 git commit` or `git commit --no-verify`.

Before formatting, it rejects hand edits to files that a tool owns:

| Files                                                | Accepted only when                                          |
|------------------------------------------------------|-------------------------------------------------------------|
| `postman/collections/`, `postman/specs/`, `src/test/k6/generated/` | they match `./scripts/generate-api-artifacts.sh` |
| Vendored skills (`.agents/skills/`) and their lock   | the files and their `skills-lock.json` entry change together |
| `mvnw`, `mvnw.cmd`                                   | `.mvn/wrapper/maven-wrapper.properties` changes too         |
| `src/test/k6/package-lock.json`                      | `src/test/k6/package.json` changes too                      |
| `infra/**/.terraform.lock.hcl`                       | a `.tf` or `.tfcomponent.hcl` file under `infra/` changes too |
| `src/main/resources/db/migration/` (files on `origin/main`) | never: a change is a new migration                    |

The lock files stay protected. For a legitimate exception, where the owning tool changed only the lock file (a
lock-only `npm audit fix`, say), use `SKIP_PROTECTED_FILES_CHECK=1 git commit`. It turns off every rule above, so commit
that change alone and give the reason in the message.

## Versions and releases

`main` and the release branches stay at a snapshot version (`X.Y.Z-SNAPSHOT`). A release candidate is `X.Y.Z-RC1`,
`-RC2`, …, the final version is `X.Y.Z`, and their tags are `v` and the version. The major version is in the path of
the API (`/v0` for `0.x.y`, `/v1` for `1.x.y`).

The [Maven Release Plugin](https://maven.apache.org/maven-release/maven-release-plugin/) sets the version and makes the
tag, on a release branch (`release/vX.Y.x`):

```bash
./mvnw -B release:prepare -DreleaseVersion=0.1.0-RC1 -DdevelopmentVersion=0.1.0-SNAPSHOT
git push origin v0.1.0-RC1 # the tag, and nothing else: this releases it, for good
./mvnw -B release:clean
git reset --hard "@{upstream}" # drops the two commits the plugin made
```

The plugin pushes nothing. The tagged commit sits beside the branch, one commit ahead of it, and differs from it only
in the version lines of the pom, so GitHub notes that the commit is on no branch. `ReleaseSettingsIT` runs these
settings on a copy of the project.

Pushing the tag releases it. Its CI run builds and tests everything, then publishes the image
`ghcr.io/lyra-oss/members-api:<version>`, attests it and, last, creates the GitHub release, a pre-release for a
candidate, with the image's digest, a package of the migrations and its attestation. The run refuses, before anything is
published, a tag that is not the pom's version, or whose commit is not a release branch's with only the pom changed
(`scripts/release/CheckReleaseTag.java`). A release is never published over: its tag, its image and its GitHub release
stay.

```bash
gh attestation verify oci://ghcr.io/lyra-oss/members-api:0.1.0-RC1 --repo lyra-oss/members-api
```

Workflows make the branches and tags, so that the commands above are not needed:

| Step      | How                                                                                 | Does                                                                              |
|-----------|-------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------|
| Cut       | **Run workflow** on *Cut a release branch*, on `main`                               | creates `release/vX.Y.x`; a pull request moves `main` on                          |
| Candidate | a push to a release branch whose checks pass                                        | tags the next `vX.Y.Z-RCn`; none if only the version moved since the last release |
| Final     | **Run workflow** on *Release the final version*, on that branch                     | tags `vX.Y.Z` if the branch is its last candidate; a pull request moves it on     |
| Bugfix    | **Run workflow** on *Start a bugfix branch*, on `main`, with a ticket and a version | creates `bugfix/{ticket}` from the version's tag, at the next patch version       |
| Copy      | a push to a release branch                                                          | pull requests bring it to `main` and to the newer release lines                   |
| Retire    | **Run workflow** on *Retire a version*, on `main`, with a version, and approve it   | removes the version and its candidates, AWS included, for good (below)            |
| Deploy    | every release, or **Run workflow** on *Deploy a release*, on `main`                 | puts it on staging, or on production ([Releasing to AWS](#releasing-to-aws))       |

To ship a fix, open a pull request from its bugfix branch to the release branch of that version (`release/vX.Y.x`):
the merge makes the next candidate. A version that has a later patch release takes no bugfix branch: start from that
one.

A copy takes each commit of the push but those that only move the version, and copies themselves, and keeps the version
and the SCM tag of its target. The end of its title, `(copied from release/vX.Y.x)`, is what marks it as a copy: keep it
when you merge. A change that does not merge, or that touches a workflow, is not copied: the run fails and names the
targets to copy to by hand. So the app needs no permission to change workflows.

They do nothing until a GitHub App for releases exists. It needs the repository permissions *Contents* and *Pull
requests* (read and write), installed on this repository only; its client ID in the repository variable
`RELEASE_APP_CLIENT_ID`; and its private key in the secret `RELEASE_APP_PRIVATE_KEY` of an environment `release` that
only `main` and `release/*` may deploy to. The app bypasses no ruleset and pushes no commit to `main` or a release
branch. The rest of [the release plan](docs/release-plan.md) is to come.

### Retiring a version

A version that is no longer supported is removed with its candidates: the images and their attestations in the GitHub
registry, the GitHub releases with their migration packages' attestations, and the tags. Branches, migrations and the
database stay. The run first lists what goes, then waits for the approval of the `retirement` environment. It refuses a
version whose migrations are not all on `main` as they are, and one whose release branch is still at its snapshot. It
cannot be undone: GitHub keeps a deleted package restorable for 30 days, but copies already pulled stay, a version of a
public package with more than 5,000 downloads cannot be deleted, and the records in Sigstore's public log stay.

With [AWS deployment](#releasing-to-aws) on, it then takes the version out of AWS. **An environment that runs one of the
releases loses the path of that major version** (the list says which, before the approval): to keep it, deploy a
supported release there first. Production is one of them once it is on, and a deployment to it that waits for an
approval holds the run back: approve or reject that one first. The database stays. After that, the images in ECR are
deleted. The role that does it can only list and delete images, and any job on `main` may take it: the approval is the
workflow's, not AWS's.

If GitHub or AWS refuses a deletion, the run stops with its reason. For AWS, which comes last, use **Re-run failed
jobs**: a new run no longer finds the version, whose tags are gone.

It does nothing until a second GitHub App exists, with the repository permission *Contents* (read and write), installed
on this repository only: its client ID in the repository variable `RETIREMENT_APP_CLIENT_ID`, its private key in the
secret `RETIREMENT_APP_PRIVATE_KEY` of the `retirement` environment, and its app ID in the Terraform variable
`retirement_app_id`, which lets it, and no other bot, delete release tags. The run also stops while the environment has
no required reviewer, so apply [the GitHub settings](#github-settings) first.

## GitHub settings

[`infra/github`](infra/github) holds the environments of the releases and the rulesets of the release branches and tags.
The ruleset of `main` stays in GitHub's settings: it has a rule that the Terraform provider can't express. Nothing is
planned or applied until the repository variable `MANAGE_GITHUB_SETTINGS` is `true`. Before that:

1. A GitHub App installed on this repository only, with the repository permissions *Administration* (read and write)
   and *Actions* (read).
2. The HCP Terraform workspace `members-api-github`, in the organization of `TF_CLOUD_DEPLOY_ORGANIZATION`
   ([below](#two-hcp-terraform-organizations)): CLI-driven, with remote execution, Terraform 1.17.3 and the environment
   variables `GITHUB_APP_ID`, `GITHUB_APP_INSTALLATION_ID` and, sensitive, `GITHUB_APP_PEM_FILE` (the key itself, not a
   path).
3. Once the retirement app exists, the workspace's Terraform variable `retirement_app_id`.
4. The first apply, from your computer: CI takes its token from the environment `infrastructure`, which this apply
   creates, open to `main` alone.

   ```shell
   terraform login
   export TF_CLOUD_ORGANIZATION='<the second organization>' TF_CLOUD_PROJECT='<the project>'
   terraform -chdir=infra/github init
   terraform -chdir=infra/github apply
   ```

5. The secrets, by hand, in the environments that the apply made: `TF_DEPLOY_TOKEN` in `infrastructure`, `staging` and
   `production`, and the apps' private keys. Terraform would keep them in its state. Then set `MANAGE_GITHUB_SETTINGS`
   to `true`.

An environment or ruleset of the same name that already exists must be deleted or imported before the first apply.

## Infrastructure

What lives outside the application, starting with the Auth0 tenant, is defined with Terraform under `infra/<topic>/`:
`modules/` holds what is provisioned, and the roles and permissions it grants are in
[`infra/auth0/access-model.yaml`](infra/auth0/access-model.yaml). Runs happen in HCP Terraform: the *Terraform* workflow
(called by `ci.yml`) plans pull requests and applies `main`. A pull request gets a plan of the Auth0 tenant and its test
users only ([Two HCP Terraform organizations](#two-hcp-terraform-organizations)).

The Auth0 tenant is a [Terraform Stack](https://developer.hashicorp.com/terraform/language/stacks), `auth0`, in the
organization's `members-api` project: `infra/auth0/*.tfcomponent.hcl` declare the one component (`modules/tenant`) and
`deployments.tfdeploy.hcl` the tenants it is deployed to, so everything but a tenant's own inputs (its domain and client)
is written once. It sets an environment up and nothing else: no accounts, no test client. To add a tenant, add a
`deployment` there and give it its own variable set.

- The module keeps its two inputs, `security/permissions.json` and `access-model.yaml`, linked into its folder, because
  only what lives in a module is uploaded with the Stack.
- The Auth0 client secret of each tenant is in an HCP variable set, never in the repository: for `dev`, `auth0-dev` in
  the `members-api` project, with `AUTH0_CLIENT_SECRET` (environment variable, sensitive). Its domain and client ID are
  in `deployments.tfdeploy.hcl`. The application is the tenant's machine-to-machine one for the Management API, with
  the `read`, `create`, `update` and `delete` scopes of every resource the module manages (including
  `connections_options` and `client_credentials`; a missing one shows up as a 403, or as a plan that never settles).
- `./scripts/auth0-stack.sh plan` uploads the Stack speculatively and prints what it would change;
  `./scripts/auth0-stack.sh apply` uploads it, approves the rounds Stacks needs and waits for it to converge (it gives
  up after 12 rounds). A Stack hides its sensitive values from HCP's API, so nothing secret is read back from it.
- The Stack's Terraform version is in `infra/auth0/.terraform-version`; the workflows install the same one. What several
  files pin or repeat (that version, the providers' constraints, the API audience, the tenant domain, the connection name)
  is held together by `TerraformPinsConsistencyTest` and `AuthorizationServerConsistencyTest`: change them together.

The development tenant's test accounts and the client the tests log in with are a separate root, `infra/auth0/test-users`
(module `modules/test-users`), applied after the Stack because it finds the tenant's connection and roles by name. Its
workspace, `auth0-dev`, is CLI-driven with remote execution, working directory `infra/auth0/test-users`,
Terraform 1.17.3 and these variables, set by hand. It generates each user's password and outputs them, which is how the
tests read them. A tenant holding real people must never get this root.

| Variable               | Category    | Sensitive | Value                                                       |
|------------------------|-------------|-----------|-------------------------------------------------------------|
| `AUTH0_DOMAIN`         | Environment | No        | The tenant's domain                                         |
| `AUTH0_CLIENT_ID`      | Environment | No        | The machine-to-machine application for the Management API   |
| `AUTH0_CLIENT_SECRET`  | Environment | Yes       | Its secret                                                  |
| `management_client_id` | Terraform   | No        | The same as `AUTH0_CLIENT_ID`                               |

### Two HCP Terraform organizations

The free plan of HCP Terraform has one team, the owners, so every token of an organization can change everything in it.
A token that a pull request can use must therefore reach nothing that matters, and there are two organizations, each
with a project of the same name:

| Organization | Holds                                                               | Token             |
|--------------|---------------------------------------------------------------------|-------------------|
| development  | the Auth0 development tenant and its test users                     | `TF_API_TOKEN`    |
| deployment   | the GitHub settings, the image registry and the environments on AWS | `TF_DEPLOY_TOKEN` |

GitHub Actions needs:

| Name                           | Kind                               | Value                                |
|--------------------------------|------------------------------------|--------------------------------------|
| `TF_CLOUD_ORGANIZATION`        | Variable                           | The development organization         |
| `TF_CLOUD_DEPLOY_ORGANIZATION` | Variable                           | The deployment organization          |
| `TF_CLOUD_PROJECT`             | Variable                           | The project's name, the same in both |
| `TF_API_TOKEN`                 | Secret, also for Dependabot        | A team token of the development one  |
| `TF_DEPLOY_TOKEN`              | Secret of environments, never else | A team token of the deployment one   |

`TF_DEPLOY_TOKEN` is a secret of the environments `infrastructure`, `staging` and `production`, which take `main` alone
(`DeployTokenConsistencyTest`). Never add it to the repository's secrets: a workflow of any branch could then change
production without its approval. The development organization must have *Stacks* enabled (Settings, General).

A tenant that holds real people belongs to the deployment organization, not beside the development one.

### The application on AWS

[`infra/aws`](infra/aws) is everything on AWS: two roots, each applied in an HCP Terraform workspace of its own, over
three modules. No AWS account exists yet, so nothing of it is applied.

| Root          | Workspace                                       | AWS account       | Holds                                          |
|---------------|-------------------------------------------------|-------------------|------------------------------------------------|
| `registry`    | `members-api-registry`                          | the registry's    | the images of every release                    |
| `environment` | `members-api-staging`, `members-api-production` | the environment's | what its live versions share, and each of them |

[`modules/registry`](infra/aws/modules/registry) is the ECR repository of the images, since Lambda only runs an image
from a registry of its own Region, the role with which CI pushes to it, and what lets the environments' accounts pull
from it. An image with a tag stays until its version is [retired](#retiring-a-version): a function whose image is gone
stops working.

[`modules/platform`](infra/aws/modules/platform) is what the live versions of an environment share:

| File                                  | What it creates                                                                   |
|---------------------------------------|-----------------------------------------------------------------------------------|
| `database.tf`                         | a PostgreSQL database in RDS, encrypted, with a week of backups                   |
| `gateway.tf`                          | an API Gateway HTTP API, to which each version adds its path                      |
| `migrations.tf`, `migrations-role.tf` | a CodeBuild project that migrates the database, and the role it runs as           |
| `network.tf`, `firewall.tf`           | the network around them: only the functions and the migrations reach the database |

[`modules/service`](infra/aws/modules/service) is one live version, such as `v0`: a Lambda function made from the
container image, the role it runs as, and the routes that send it the requests for `/v0` and under it.

The `environment` root takes what runs in `services`, for each version the release and its commit, such as
`{ v0 = { release = "0.1.0", commit = "<full hash>" } }`. It has no default: a run that does not say what runs stops.
Terraform starts the [migration step](#the-migration-step) of a version's release inside the network, waits for it, and
only then changes its function. If a migration fails, the run stops there: the function stays as it was, and the next
run tries again. A version left out of `services` is removed, its function and its path, but not the data.

Nobody handles a password:

- **The application** logs in to the database as `members_api` with IAM. The function's role signs a token that RDS takes
  as the password for 15 minutes (`IamDatabaseLogin`). It does so when it runs on AWS (`AWS_REGION` is set) and
  `SPRING_DATASOURCE_PASSWORD` is not.
- **The migrations** log in as the owner of the tables. RDS makes up that password, keeps it in Secrets Manager and
  changes it every week. CodeBuild reads it when a build starts; the application's role cannot.

A function writes its log to CloudWatch (`/aws/lambda/members-api-v0`, kept for 30 days), one line of JSON per entry in
the [Elastic Common Schema](https://www.elastic.co/guide/en/ecs/current/index.html). An entry about a request says who
made it: `user.id`, `user.email` and `user.name`. Anywhere else the application writes plain text, unless
`LOGGING_STRUCTURED_FORMAT_CONSOLE` is `ecs`.

A function reads the token issuer's keys from the internet, and the migrations their source, which takes a NAT gateway
from inside a network: AWS bills it by the hour, also when nobody uses the API.

### Releasing to AWS

There is no AWS account yet. Until then the integration tests apply all of this to an emulator (see
[Testing](#testing)). When there are accounts, one for the registry and one for each environment, do this once:

1. **Let HCP Terraform and GitHub into each account.** Nothing can log in before that, so a person has to do it. Open
   CloudShell in the AWS console of the account, as an administrator, and run this with the deployment organization and
   project of HCP Terraform, and the account's workspace from the table above. It creates no key: AWS trusts the tokens
   the two make for each run and job (`infra/aws/trust.yml`).

   ```shell
   curl -fsSLO https://raw.githubusercontent.com/lyra-oss/members-api/main/infra/aws/trust.yml
   aws cloudformation deploy --stack-name hcp-terraform --template-file trust.yml \
     --capabilities CAPABILITY_NAMED_IAM --parameter-overrides Organization='...' Project='...' Workspace='...'
   aws cloudformation describe-stacks --stack-name hcp-terraform --query 'Stacks[0].Outputs' --output table
   ```

2. **Create the two workspaces** in that organization and project: CLI-driven, with remote execution and Terraform
   1.17.3, and the environment's with the tag `members-api-environment`. Set the working directory of each to its root
   (`infra/aws/registry`, `infra/aws/environment`): without it, HCP Terraform receives the root alone, not the modules
   beside it. Each needs these environment variables, with the roles that the last command above printed in its account.

   | Variable                 | Value                                                                           |
   |--------------------------|---------------------------------------------------------------------------------|
   | `TFC_AWS_PROVIDER_AUTH`  | `true`                                                                          |
   | `TFC_AWS_PLAN_ROLE_ARN`  | `PlanRole`, which can only read: what a plan uses                               |
   | `TFC_AWS_APPLY_ROLE_ARN` | `ApplyRole`: all but identities outside `members-api*`, and no other commands  |

   And these Terraform variables, but for `services`, which a deployment sets:

   | Workspace              | Variable                  | Value                                               |
   |------------------------|---------------------------|-----------------------------------------------------|
   | `members-api-registry` | `environment_account_ids` | The accounts of the environments, as a list         |
   | `members-api-staging`  | `environment`             | `staging`                                           |
   | `members-api-staging`  | `image_repository`        | The registry's output `repository_url`              |

3. **Turn deployment on**: set the repository variable `AWS_DEPLOY` to `true`.

Production is the same once more, later: `trust.yml` in its account and the workspace `members-api-production`, with its
account added to the registry's `environment_account_ids`. Its workspace takes these Terraform variables:

| Variable            | Value                                                                                    |
|---------------------|------------------------------------------------------------------------------------------|
| `environment`       | `production`                                                                             |
| `image_repository`  | The registry's output `repository_url`                                                   |
| `issuer`            | `https://<domain>/` of production's own Auth0 tenant, never the development one          |
| `database_multi_az` | Optional, `false` by default: `true` keeps a standby database in another zone, for money |

Then set the repository variable `AWS_PRODUCTION` to `true`, after [the GitHub settings](#github-settings): without a
required reviewer on the environment `production`, a deployment to it stops.

#### Deploying and rolling back

The workflow [*Deploy a release*](.github/workflows/deploy.yml) deploys one release to one environment. Every release,
candidates included, starts it for staging by itself. A final version starts it for production too, once that is on,
where it waits for an approval; production takes no candidate. **Run workflow** on `main` starts it for any release. It:

1. applies the registry, verifies with `gh attestation verify` that `publish.yml` published the image from the release's
   tag and commit, and copies it to ECR under `sha-<commit>`;
2. applies the environment with what runs, and this release in place of its major version's. The database is migrated
   first ([the migration step](#the-migration-step));
3. checks that the health endpoint answers, and that the entry point is found.

One run changes an environment at a time, and the others wait for it. A run that a release starts only moves forward:
it does nothing if the major version already runs a newer release. **To roll back, run the workflow with the older
release.** The database stays as it is, so go back only to a release that works with its schema: not past a migration
that dropped something the older one uses.

What runs is the output `services` of the environment's workspace. A version is recorded there only once its change has
gone through, so after a failed deployment it still shows what ran before, and the next one puts that back.

## Container image

`./mvnw spring-boot:build-image -Pnative -DskipTests` builds the deliverable, with no Dockerfile. The same image is a
plain HTTP server on port 8080 and an AWS Lambda function: when Lambda runs it, the
[AWS Lambda Web Adapter](https://github.com/aws/aws-lambda-web-adapter) starts next to the application and turns each
event into an HTTP request. Its `AWS_LWA_*` environment variables configure it.

The adapter comes from a small buildpack of our own, [`src/buildpacks/lambda-web-adapter`](src/buildpacks), which the
`native` profile adds to Paketo's. To update it, change the version in its `buildpack.toml` and the two digests in its
`bin/build` together; Dependabot does not know about them. Each digest is the one layer of that architecture's image:

```shell
docker buildx imagetools inspect public.ecr.aws/awsguru/aws-lambda-adapter:1.1.0 --format '{{json .Manifest.Manifests}}'
docker buildx imagetools inspect --raw public.ecr.aws/awsguru/aws-lambda-adapter@<digest of an architecture>
```

## Continuous integration

One workflow, [`ci.yml`](.github/workflows/ci.yml), runs for every push and pull request. Its first job, `changes`,
decides which of the others run: from the event that started it ([`scripts/plan-run.sh`](scripts/plan-run.sh)) and from
the files a change touches. The list of those is [`scripts/plan-ci.sh`](scripts/plan-ci.sh), and `PlanCiScriptTest` holds
it to what the jobs read. A file that script does not know runs everything. Try it on your own change:

```shell
git diff --name-only origin/main...HEAD | CI_MODE=full scripts/plan-ci.sh
```

| Job               | Runs for                                       | What it does                                                                                                         |
|-------------------|------------------------------------------------|----------------------------------------------------------------------------------------------------------------------|
| `lint`            | workflows, actions, scripts, hooks, buildpacks | actionlint (with shellcheck) and shellcheck                                                                          |
| `dependency-scan` | every run but a branch's quick one             | Snyk Open Source on Maven and on the k6 npm project, to code scanning                                                |
| `java`            | code, `infra/aws/`                             | format, build, unit tests, coverage, API artifacts, k6 types, mutation tests, Sonar, Snyk Code                       |
| `native`          | code, `infra/aws/`                             | builds the native image, then every integration test and the k6 smoke test against it, as a Lambda function in Floci |
| `terraform`       | `infra/` and what only Terraform reads         | [`terraform.yml`](.github/workflows/terraform.yml): checks, plan on a pull request, apply on `main`                  |
| `infra-tests`     | `infra/auth0/` or other workflows, no code     | the tests tagged `infra`, which read the Terraform files and the workflows                                           |
| `api-artifacts`   | `postman/` alone                               | the collection's own tests, against the application                                                                  |
| `k6`              | k6's npm files alone                           | the type check                                                                                                       |
| `publish`         | code on `main`, a release tag                  | [`publish.yml`](.github/workflows/publish.yml): publishes the tested image, and the GitHub release of a tag          |
| `candidate`       | a push to a release branch                     | [`release-candidate.yml`](.github/workflows/release-candidate.yml): tags the next one, once the checks passed        |
| `CI result`       | always                                         | passes when every job that was needed passed                                                                         |

The branch ruleset requires `CI result` (and the pull request title check) and nothing else. A job that a change does
not need is skipped, and GitHub counts a skipped job as passed; a path filter on the trigger would leave the required
check pending for ever, so there is none. When you add a job, add it to `needs` of `CI result` and to `plan-ci.sh`.

What runs depends on the event:

- **Pull request (to `main` or a release branch), push to `main`, manual run:** everything the files call for. A new
  push to a pull request replaces its run in progress; every commit of `main` gets its run.
- **Push to a release branch, or of a release tag (`v*`):** everything, whatever the files, and a later push doesn't
  cancel it. A release branch takes direct pushes, so this run is its check. SonarCloud analyses `main` and pull
  requests to it only.
- **Push to another branch with no pull request:** the checks that need no secret (format, build, unit tests,
  coverage, the API artifacts, Terraform's checks, the linters), so a branch gets feedback before it has a pull request.
- **Push to a branch that has a pull request:** nothing; the pull request's run does the work once.
- **Dependabot and Snyk fix branches:** the same pipeline, without the mutation tests, Sonar and Snyk Code.

On `main` and for a release tag, `native` pushes the verified image as `sha-<commit>`; once `java` has passed too,
`publish` adds the version tag to that same image, so what is published is what was tested. The two go to two packages:

- `ghcr.io/lyra-oss/members-api-snapshot`, what `main` publishes. Only the latest image stays, and nothing is published
  when a newer commit has reached `main`.
- `ghcr.io/lyra-oss/members-api`, the releases. Nothing cleans it up.

For a release tag, `publish` then attests the migration package, creates the GitHub release and starts its deployment.
Whoever verifies a release asks for the signature of `publish.yml`, so no other workflow can sign one.

An infrastructure change on `main` is applied before `native` runs against the tenant it produced.

The integration tests run once, against the native image. A GitHub-hosted runner for public repositories is free; to
compile on a larger one, set the repository variable `NATIVE_RUNNER` to its label.

Dependabot proposes the minor and patch updates of an ecosystem together, and waits a week after a release.
`dependabot-fix.yml` repairs a failing Maven or Snyk update, and regenerates stale API artifacts on a branch.

## Testing

`./mvnw test` runs the unit, architecture, module and Cucumber tests; `./mvnw verify` adds the integration tests and
needs Docker. The tests that read the Terraform files and the access model carry `@Tag("infra")` (inherited from
`InfrastructureFixture`), so `./mvnw test -Dgroups=infra` runs just those, as CI does for a change to nothing but
Auth0's Terraform.

Two properties say what the integration tests run against:

| Property      | Default  | Value                                                                                      |
|---------------|----------|--------------------------------------------------------------------------------------------|
| `it.image`    | `jvm`    | `jvm`, the jar on a plain JRE, or the name of an image in the local Docker daemon            |
| `it.platform` | `docker` | `docker`, a container that serves HTTP, or `lambda`, a Lambda function (`it.image` must be an image) |

With `lambda`, as in CI, the tests start [Floci](https://floci.io), an emulator of AWS, and do there what a first
release does: Terraform, in a container and with the permissions `trust.yml` gives it, creates the registry, the image
is pushed to it, and Terraform creates the rest, for which it migrates the database in CodeBuild. Every request then
goes through API Gateway and Lambda to an application that logs in with IAM. It needs no AWS account and no credentials.
Starting takes a few minutes, most of it the database: the AWS provider waits a minute before it first looks whether one
is ready. Terraform downloads that provider on each run, and the API's host name, under `localhost.floci.io`, has to
resolve: it is a public name for `127.0.0.1`. Each run leaves a tag of the image in Docker,
`localhost:<port>/000000000000/eu-west-1/members-api`, which keeps an old image from being pruned until you remove it.

The emulator has everything on one machine, where the network takes no time. So
[Toxiproxy](https://github.com/Shopify/toxiproxy) stands in two places and adds some to each answer, in whole
milliseconds: a number (`5`), or a range (`20-80`) from which it chooses at random each time.

| Property              | Default | Adds the delay between                                                             |
|-----------------------|---------|------------------------------------------------------------------------------------|
| `it.latency.database` | `0-1`   | the function and its database (the default is about what the network takes on AWS) |
| `it.latency.client`   | `0`     | who makes a request (the tests, k6) and API Gateway                                |

A request that asks the database too often then gets slower here too, and the k6 smoke test measures it.

**Push your commit first.** The build in CodeBuild downloads the migrations of the current commit from GitHub, so it
does not find one that is only on your machine, and it does not see changes you have not committed.

```shell
./mvnw spring-boot:build-image -Pnative -DskipTests
./mvnw clean verify -Dit.image=ghcr.io/lyra-oss/members-api:0.1.0-SNAPSHOT -Dit.platform=lambda
# The same, with slow networks
./mvnw clean verify -Dit.image=ghcr.io/lyra-oss/members-api:0.1.0-SNAPSHOT -Dit.platform=lambda \
  -Dit.latency.database=5 -Dit.latency.client=20-80
```

An emulator does not prove everything. Floci lets any traffic through security groups and routes, so whether the
function and the migrations reach what they need only shows on AWS, as do the limits and start-up times of Lambda. It
also does not read a secret for a build, as CodeBuild does, and only HCP Terraform and GitHub can sign the tokens AWS
trusts. The files in `src/test/resources/floci` stand in for that, so the first release to AWS is the first to prove
those logins.

CI requires 90 % line and branch coverage, both overall and of the code a change adds:

```shell
./mvnw test jacoco:report -Dmaven.build.cache.enabled=false
java scripts/CheckCoverage.java   # new code since origin/main; pass another revision if needed
```

Generated code is left out as SonarCloud leaves it out: the files in the pom's `sonar.coverage.exclusions`, and
whatever has no source line, such as the methods Hibernate adds to entities.

SonarCloud analyses the application, the shell scripts, the Terraform files, the workflows and actions, and the `pom.xml`;
the k6 scripts count as test code (the pom's `sonar.sources`, `sonar.tests` and exclusions say which). A pull request
that changes only `infra/` is not analysed by it (the `terraform` job runs `tflint` and Snyk IaC there); the merge
commit is.

CI also requires a mutation score of 90:

```shell
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage -DmutationThreshold=90
```

Mutants are judged only by the tests that don't boot Spring, which keeps the run to a few minutes. Tag a test that does
boot it with `@Tag("spring")`; `TestSuiteRulesTest` insists. Rules belong in unit tests; Cucumber is for how they
behave through the API.

A file stays under 100 lines, not counting imports and comments. A class that outgrows it is split by responsibility;
a test class is split by behaviour into one class per behaviour (`ClassroomTutorServiceTest`,
`KidMovePolicyTest`), over an abstract fixture (`ClassroomServiceFixture`) that holds the shared mocks and setup.

## Performance testing

[k6](https://k6.io/) scripts live under `src/test/k6`. `smoke.ts` runs automatically against every native image
build on a pull request or `main` (`PerformanceSmokeIT`), gating the publication of the image; it's skipped when the
integration tests run against the plain-JRE jar (the default of `./mvnw verify`), since JVM performance figures don't
reflect the native image actually shipped. `load.ts`, `stress.ts` and `soak.ts` back a nightly suite
(`NightlyPerformanceIT`, `nightly-performance.yml`) that isn't scheduled yet - the workflow's schedule trigger is
commented out until it's needed; `workflow_dispatch` still lets you run it by hand.

`src/test/k6/generated/lyraMembersAPI.ts` is a typed client generated from the application's own OpenAPI
description (see [Generated API artifacts](#generated-api-artifacts)), the same source of truth the committed Postman
collection comes from - `support.ts` builds on it for the one scenario every script shares (list
every domain resource), differing only in injection profile and thresholds. It is regenerated together with the
Postman collection.

The easiest way to run a script yourself is through its `*IT` wrapper, the same way CI does: `K6PerformanceSupport`
runs k6 as its own container on the same Docker network as the (already-running, reused) Testcontainers
environment, so you never have to know the API's current version segment or which port this run's application happens
to be on.

```shell
./mvnw -Dit.test=PerformanceSmokeIT verify                        # smoke.ts
./mvnw -Dit.test=NightlyPerformanceIT -Dperf.nightly=true verify  # load.ts / stress.ts / soak.ts
```

`PERF_BASE_URL` and `PERF_TOKEN` have no built-in default on purpose - hardcoding a version segment would silently go
stale, and sharing one access token keeps a run within Auth0's login limits. To point a script at some other,
already-running instance instead, supply both yourself:

```shell
k6 run src/test/k6/smoke.ts \
    -e PERF_BASE_URL="http://localhost:8080/v<major>" \
    -e PERF_TOKEN=<access token>
```
