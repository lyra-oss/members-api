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

#### Read replica

`members.database.reader-url` names a read replica, as a JDBC URL, for the queries. It is not set by default, and the
database answers everything. When it is set:

- A read-only transaction, which is what every query of [CQRS](#layers) runs in, asks the replica. Commands, their
  checks and the startup check of the schema ask the database. The replica takes the same user, and on AWS an IAM token
  of its own.
- A replica lags the database, usually by little and without any limit. A `GET` right after a change may not show it,
  and a permission that was just taken away still reads for that long. A command answers with what it wrote.
- The [cache](#cache) has to be off: what a query read from a replica that lags would stay in it as if it were current.
  The application refuses to start with both.

`ReadReplica` and `ReplicaConnectionProvider` do it with a Hibernate connection provider, without Spring JDBC. On AWS,
the variable `database_reader` adds the replica ([docs/infrastructure.md](docs/infrastructure.md)).

### OAuth2

The application is an OAuth2 resource server for JWT access tokens issued by [Auth0](https://auth0.com/), whose tenant
is defined in `infra/auth0` (see [Infrastructure](docs/infrastructure.md)). Configure it with:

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
them as `SCOPE_*` authorities. The use case behind the endpoint requires them again (`Permission`), so that no other
way in can skip them:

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

| Role      | Entitlement                                                                                                                                                                                                                                                                                                                                                         |
|-----------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `admin`   | Full access: anything below, plus creating, changing and deleting schools, appointing directors, administering people and listing parents.                                                                                                                                                                                                                          |
| `parent`  | Can read and change only their own account and their own kids, and register or delete those kids. Only an admin hands a kid over to another parent.                                                                                                                                                                                                                 |
| `teacher` | Can list the kids of the classrooms they teach or tutor (`GET /schools/{schoolId}/classrooms/{classroomId}/kids`). As a classroom's **tutor**, can also update those kids, enroll and remove them, change the classroom and manage its teaching staff. Can read and change only their own teacher account, join a school while they have none, and leave their own. |

`GET /kids` lists the caller's own children, so someone who is both a parent and a teacher finds their pupils through
the classroom, not there. An admin gets every kid.

A scope alone is not enough to register a kid or to use an account at `/parents` or `/teachers`, not even the caller's
own: the application must also have the caller as a parent or as a teacher, whatever the token says. A caller who is not
one yet registers with `POST /parents` or `POST /teachers`, which takes only the permission. Someone who gave a role up
can register for it again; someone who lost it to an admin cannot, and needs an admin to give it back
(`PUT /adults/{id}/parent`, `PUT /adults/{id}/teacher`).

A school may have a **director**: a member of its staff, appointed and removed by an admin
(`PUT /schools/{id}/director/{teacherId}`, `DELETE /schools/{id}/director`). With the permissions of a teacher, the
director runs that school: they take in teachers who have no school, remove its staff, create, manage and delete its
classrooms, and read, enroll and remove its pupils. Only they and an admin create or delete classrooms. They cannot
edit or delete a kid, move a teacher from another school, or change the school itself.

Moving a kid who is already in a classroom takes those rights over both classrooms, so nobody but an admin can take a
pupil from someone else's.

#### Applications that call on their own behalf

A system with no person behind it (a report, a timetable tool) logs in with the client credentials grant. Each one is
a *consumer*: its own Auth0 application, secret and grant, so it can be followed and cut off alone. None exists until
it is listed in the `consumers` input of the deployment (`infra/auth0/deployments.tfdeploy.hcl`):

```hcl
consumers = {
  timetable = {
    description = "The timetable tool"
    permissions = ["classrooms.read", "schools.read"]
    school      = "3f0c1b9e-8d4a-4c6e-9b2f-5a7d1e0c4b21" # the school's id, from GET /schools
  }
}
```

A consumer's token names no person (it has no `https://lyra.edu/id` claim), so it is nobody's administrator, parent or
teacher: policies refuse it, and so does `GET /kids`. It can only be granted what
[`access-model.yaml`](infra/auth0/access-model.yaml) lists under `consumers`, which are reads that no policy guards: its
school, with its classrooms and its teachers, **including the teachers' e-mail addresses**. Terraform refuses any other
permission, and `ConsumerAccessRulesTest` refuses to list one whose use cases write or ask a policy.

**A consumer reads one school, its own.** Terraform writes the school on the application, an Auth0 Action puts it in the
`https://lyra.edu/school` claim of each token (`actions/credentials-exchange.js`), and the services answer only with that
school: another one is not found and is in no list. A token with no such claim reads no school at all. A system that
needs several schools is one consumer for each. `ConsumerAccessRulesTest` fails on a read, open to a consumer, that
does not ask for this limit.

After the apply, give the consumer its client ID (the `consumer_client_ids` output) and the secret, read in the Auth0
dashboard under *Applications*. It asks `https://<tenant>/oauth/token` for the audience
`https://api.lyra.edu/members`, and keeps the token until it expires.

The application records who called: the logs carry `client.id` beside the `user.*` fields, and a row that a consumer
created or changed would name it as `client:<client ID>`.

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
   first, or the migration fails on a table with rows. Write an index on an existing table as
   `create index concurrently`, so that nobody waits to write while it is built. Flyway then runs the file outside a
   transaction: drop the index first (`drop index concurrently if exists`), because a build that failed leaves one
   that is invalid.
4. Push. CI tells whether the migrations give the schema of the entities (`MigrationsMatchEntitiesIT`), whether the
   entities need statements no migration runs (`MigrationDraftIT`), whether every migration works on tables that have
   rows (`MigrationsKeepDataIT`) and whether a database Hibernate built is adopted (`LegacyDatabasesIT`). The
   integration tests migrate their database as a release does before they start the application.
   `scripts/lint-migrations.sh` finds what would stop or break a live version meanwhile
   ([Squawk](https://squawkhq.com/), with the rules of `.squawk.toml`): run it before you push.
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
  default), change the code, and drop once no live version uses it. Then say so in the migration, for
  `scripts/lint-migrations.sh`: the reason in a comment, and under it `-- squawk-ignore ban-drop-column`.
- **A migration that reached `main` or a release never changes.** Flyway stores its checksum and refuses a changed one;
  the `java` job of CI (`scripts/check-applied-migrations.sh`) refuses the edit, and the pre-commit hook an edit of one
  on `main`. Write a new migration.
- **A column with data becomes `NOT NULL` in two migrations.** The first adds the constraint as `NOT VALID`, which takes
  a moment; the second validates it, which reads every row and lets the application work meanwhile. In one migration the
  table would stay locked until the end.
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
AWS it logs in with IAM (see [Infrastructure](docs/infrastructure.md#the-application-on-aws)); anywhere else, give it
one to use it. Several runs at once wait for each other's lock.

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

## Cache

Hibernate's second-level cache, in [Valkey](https://valkey.io/): what was read is not asked of the database again until
somebody writes it. It is **off** unless configured. On AWS Terraform creates the Valkey, in ElastiCache, and turns it
on (`infra/aws/modules/platform/cache.tf`): there is nothing to set up by hand.

| Property                | Description                                                                             |
|-------------------------|-----------------------------------------------------------------------------------------|
| `members.cache.enabled` | `true` turns it on (`MEMBERS_CACHE_ENABLED`). Default `false`.                           |
| `members.cache.address` | `redis://host:port`, or `rediss://` with TLS (`MEMBERS_CACHE_ADDRESS`)                   |
| `members.cache.user`    | The ElastiCache user to log in as with AWS IAM. Blank, the default: no login            |
| `members.cache.name`    | The replication group, which the login is for. With a user only                         |
| `members.cache.ca`      | A CA, as PEM, for a Valkey whose certificate Java does not trust, such as an emulator's |

With a user, the client signs a token with the credentials of the role it runs as (`IamCacheLogin`), for each connection
it opens: nobody keeps a password.

It is the module that [Redisson](https://redisson.org/) has for Hibernate, set up in `application.properties`. It keeps
every entity (`jakarta.persistence.sharedCache.mode=ALL`), the collections marked `@Cache`, and the results of the
queries marked `@CachedQuery`, the counts of pages included. `CacheRulesTest` fails for a collection or query without
its annotation, and for a paged query without its own `countQuery` (Spring Data counts those without the cache).

What keeps it right:

- A write goes to the database and removes what it changed from the cache. A write to a table also discards every cached
  query of that table.
- A transaction that may write does not read the cache (`WritesReadTheDatabase`), so its permission checks and guards
  see what is stored. Only `@Transactional(readOnly = true)` trusts it.
- Versions that are live together share the entries while their entities and Hibernate are the same (`region_prefix`,
  which `CacheShapeTest` watches). Versions that differ keep their own, and don't remove each other's.
- Every entry expires after 5 minutes. A read can be that old after a migration or a change by hand, a write by a version
  with another prefix, a failover to the second node, a write made while Valkey could not be reached, or with clocks
  that differ (below).
- Without Valkey the database answers. Redisson stops asking for a kind of entry after a failure, and pings until Valkey
  is back. Until then it logs an error when its clean-up of a kind of entry fails.
- Hibernate tells by the time of each which came first, an entry or a write, and takes it from the clock of the instance
  (`ValkeyRegionFactory`), not from Valkey: that would cost a call for every session. While the clocks of two instances
  differ by some time, an entry that one of them read less than that before the other wrote can stay until it expires.
- Only the types listed in `CacheRuntimeHints` are read back from Valkey.

The native image needs two things for Netty, which Redisson talks to Valkey with. Without either, a request that reaches
the cache never gets an answer:

- The experimental option `-H:+SharedArenaSupport` (`META-INF/native-image/edu.lyra/valkey-client`), until Netty
  4.2.23 ([netty#18688](https://github.com/netty/netty/pull/18688)).
- Netty's own settings, not the community ones of the build plugin (`native-maven-plugin` in `pom.xml`).

| Test                    | What it keeps right                                                                  |
|-------------------------|--------------------------------------------------------------------------------------|
| `CachedRequestsTest`    | A read sent again asks the database nothing                                          |
| `CachedWritesTest`      | After each write, every read answers as it does from an empty cache                  |
| `CacheConsistencyTest`  | A write, and a transaction that may write, see what is stored                        |
| `CacheUnavailableTest`  | Requests are answered without a Valkey                                               |
| `CacheOutageTest`       | A Valkey that stops answering does not slow requests down, and is used again         |
| `CachedValueTypesTest`  | What an entity holds can be written to the cache by the native image                 |
| `CachedApplicationIT`   | The image or the JAR, with the cache on: only here does the native image's part show |
| `DeployedCacheIT`       | On the emulated AWS, the function logs in to the cache that Terraform created        |

To try it locally:

```shell
docker run --rm -d -p 6379:6379 valkey/valkey:9.2-alpine
MEMBERS_CACHE_ENABLED=true ./mvnw spring-boot:test-run
```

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
| A classroom                  | Take its kids out of it, or move them to another classroom     |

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
| `<module>.application` | `*QueryService` and `*CommandService` use cases, the `*ViewRepository` read model, `*Policy`, `*Command`s and `*View`s |
| `<module>.domain`      | JPA entities and their Spring Data repositories                                                 |

The service layer knows no protocol: it takes commands, returns views and does its own authorization, and each service
call is one transaction. `LayerRulesTest` enforces these boundaries, and Checkstyle's `import-control.xml` rejects a
wrong import already at `./mvnw validate`.

Another protocol, or a message consumer, is one more adapter package calling the same services, so every rule of a
request holds there too, whatever that entry point checks by itself:

- **Permission.** Each use case starts with `AuthenticatedPrincipal.requirePermission`, and asks for exactly what its
  endpoint declares.
- **Input.** A `*Command` declares the same constraints as its request record, its service validates it, and its
  module registers it for reflection, without which the native image would find no constraint to check.
- **Lists.** A page holds 2,000 elements at most, and is sorted only by the fields that the list shows.

`UseCaseRulesTest`, `CommandConstraintsTest` and `service-rules.feature` enforce them. An adapter still translates the
failures (`AccessDeniedException`, `ConstraintViolationException`, `InvalidListRequestException` and the `exceptions`
of the modules) into its own protocol's answers, and authenticates its caller.

Commands and queries are separate ([CQRS](https://martinfowler.com/bliki/CQRS.html)), on one database, with a model for
each:

- A `*CommandService` changes: it loads the entities of `domain`, locks what it must and asks the guards. It answers
  with what it wrote itself.
- A `*QueryService` only reads, in a read-only transaction, and asks a `*ViewRepository`, whose queries select the
  `*View`s straight from the database. It loads no entity, changes nothing and locks nothing, so a read replica can
  answer it.

`CqrsRulesTest`, `CqrsReadModelRulesTest` and `CqrsWebRulesTest` enforce it: a query that writes or locks, a command
that reads the read model, and a `GET` that runs a command each fail the build. A read by id is cached as a query
result, which any write to its table invalidates, and no longer as an entity.

A class is public only if another package uses it (`VisibilityRulesTest`).

A resource's use cases are also split by what they change: `Classroom*Service` manages classrooms and
`ClassroomStaff*Service` their teachers and tutor, `School*Service` and `SchoolStaff*Service` do the same for schools,
`Kid*Service` and `KidAssociations*Service` for kids and their links. Their policies follow (`KidPolicy`,
`KidAssociationsPolicy`), and the endpoints that change a link live in the resource's `*AssociationsController`.

A failure the API reports as a problem extends `ConflictException` (409) or `BusinessRuleException` (422), and
`ProblemDetailsControllerAdvice` maps it; the database's own failures are answered by
`DatabaseProblemsControllerAdvice`. What no controller sees, because Spring Security or Tomcat refuses it first, is a
problem too: `ProblemReportValve` writes it.

The OpenAPI description says exactly what a request can be. One that it does not allow is a 400; one that it allows, but
that breaks a rule it can't express (a birthdate in the future) or names something that does not exist, is a 422. When
two requests change the same data at the same time, one of them can get a 409 (`concurrent-modification`), and may simply
be tried again.

What keeps the description and the application equal:

- `ReadableText` and `MailAddress`, on every text of a request record and of its command.
- `StrictJsonConfiguration`: a value has the type it is declared with, and is never `null` (leave the field out).
- `ListParameters`: a list is sorted by the fields that its elements show, so a `*Model` names them as the entity does
  (`SortFieldRulesTest`).

A list is always in a total order, so no page repeats or skips an element: the one that `sort` asks for, or else the
usual one of its entity (`ORDER`), and then the id. A service gives it to the page before it asks the repository, whose
query has no order of its own (`JpaRepositoryRulesTest`).

The database is asked in JPQL, the language of JPA, or by the name of a repository's method. `JpqlRulesTest` fails for
SQL, and for what only Hibernate's own language (HQL) allows, such as a `limit` or a `select` without a `from`. Two
things stay in SQL: the migrations, since JPA has no language to change a schema, and the tests that need PostgreSQL
without the application (its plans, roles and logs, rows for a migration to find, a change behind the cache).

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

- **Scenarios** - complete, self-checking stories through the API (set up a school, register a teacher, enroll a kid,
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

## Changes of the API that break its clients

The clients of `/v0` count on what its specification says until that version is retired. So CI compares the committed
specification with the one before the change ([oasdiff](https://github.com/oasdiff/oasdiff)), and fails when a client
could stop working: a path that is gone, a field that became required, a response without a field it had.

```shell
./scripts/check-api-compatibility.sh   # compares with origin/main; needs jq
```

If the change is on purpose, say so in one of its commits, as Conventional Commits do: `feat!: ...` or a line
`BREAKING CHANGE: ...`. A new major version (`/v1`) may differ in everything, since the one before stays live.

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
The pre-push hook catches it before (see [Code formatting](#code-formatting)).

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

Line endings are Unix everywhere, on Windows too: `.gitattributes` has Git convert them on commit and on checkout,
whatever your Git settings. A tool that writes to GitHub without Git, as Dependabot does, gets past it: CI fails then
(`scripts/check-line-endings.sh`), and `git add --renormalize .` repairs it.

A pre-commit hook formats the files being committed. Enable the repository's hooks once per clone:

```shell
git config core.hooksPath .githooks
```

The same setting enables a `pre-push` hook, which runs `check-changes.sh --quick` and the check of the
[generated API artifacts](#generated-api-artifacts), and a `commit-msg` hook that requires a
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

## Releases and infrastructure

- [Versions and releases](docs/releases.md): the versions, how to release, fix, deploy and retire one.
- [Infrastructure](docs/infrastructure.md): what Terraform creates in Auth0, GitHub and AWS, and how to set each of them
  up.
- [The release plan](docs/release-plan.md): what was decided about releases, and what is still to come.

## Container image

`./mvnw spring-boot:build-image -Pnative -DskipTests` builds the deliverable, with no Dockerfile. The same image is a
plain HTTP server on port 8080 and an AWS Lambda function: when Lambda runs it, the
[AWS Lambda Web Adapter](https://github.com/aws/aws-lambda-web-adapter) starts next to the application and turns each
event into an HTTP request. Its `AWS_LWA_*` environment variables configure it.

On AWS the adapter compresses the answers (gzip or Brotli) of a caller that sends `Accept-Encoding`
(`AWS_LWA_ENABLE_COMPRESSION`, in [`function.tf`](infra/aws/modules/service/function.tf)). The image run as a plain
HTTP server does not.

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

| Job               | Runs for                                       | What it does                                                                                                                |
|-------------------|------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------|
| `lint`            | workflows, actions, scripts, hooks, buildpacks | actionlint (with shellcheck) and shellcheck                                                                                 |
| `dependency-scan` | `pom.xml`                                      | Grype on the libraries that the application ships                                                                           |
| `java`            | code, scripts, actions, `infra/`, workflows    | format, build, unit tests, contract, coverage, migrations, API artifacts, k6 types, mutation tests, SonarCloud              |
| `native`          | what the image or the tests against it read    | builds the native image, then every integration test and the k6 smoke test against it, as a Lambda function in Floci        |
| `terraform`       | `infra/` and what only Terraform reads         | [`terraform.yml`](.github/workflows/terraform.yml): checks, and on `main` the apply of a planned commit; `terraform-plan`, checks and plan elsewhere |
| `infra-tests`     | `infra/` or other workflows, when no `java`    | the tests tagged `infra`, which read the Terraform files and the workflows                                                  |
| `api-artifacts`   | `postman/` alone                               | the collection's own tests, against the application                                                                         |
| `k6`              | k6's npm files alone                           | the type check                                                                                                              |
| `publish`         | a new image on `main`, a release tag           | [`publish.yml`](.github/workflows/publish.yml): publishes the tested image, and the GitHub release of a tag                 |
| `candidate`       | a push to a release branch                     | [`release-candidate.yml`](.github/workflows/release-candidate.yml): tags the next one, once the checks passed               |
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
([`docs/infrastructure.md`](docs/infrastructure.md#the-merge-app)). An update of a Terraform provider is planned like
any change of Terraform ([`docs/infrastructure.md`](docs/infrastructure.md#no-apply-without-a-plan)).
`dependabot-fix.yml` repairs a failing Maven update or vulnerability fix, and regenerates stale API artifacts on a
branch.

### Before a push

One command runs what CI will run for the files that you changed, committed or not, and ends with a list of the results:

```shell
./scripts/check-changes.sh           # everything this machine can check: some 5 minutes for a change of the code
./scripts/check-changes.sh --quick   # what takes seconds: formatting, workflows, scripts, migrations, the API's clients
```

It asks `plan-ci.sh` which checks the files need. What a machine lacks (Docker, the Postman CLI) shows as `NOT RUN`,
and only CI builds the native image, plans Terraform, and runs CodeQL and SonarCloud. `CheckChangesCoverageTest` fails
when CI gets a check that this command does not have. The pre-push hook runs the quick ones (see
[Code formatting](#code-formatting)), and so does Claude Code before it finishes.

### What fails the build

| Check                                             | It fails when                                                                      |
|---------------------------------------------------|------------------------------------------------------------------------------------|
| Coverage (JaCoCo)                                 | less than 90 % of the lines or branches is covered, overall or in new code         |
| Mutation tests (PIT)                              | a mutant survives                                                                  |
| Null safety (NullAway, in the compiler)           | something that can be null (`@Nullable`) is used as if it could not                |
| Dependencies (Grype)                              | a change brings a vulnerability, of any severity, that was not there before        |
| The image (OSV-Scanner)                           | it has a critical vulnerability (CVSS 9.0) that the distribution has already fixed |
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

## Testing

`./mvnw test` runs the unit, architecture, module, Cucumber and [contract](#contract-test) tests; `./mvnw verify` adds
the integration tests and needs Docker. The tests that read the Terraform files and the access model carry
`@Tag("infra")` (inherited from `InfrastructureFixture`), so `./mvnw test -Dgroups=infra '-Dtest=!RunCucumberTests'`
runs just those, as CI does for a change of the infrastructure or the workflows without any code.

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

### Contract test

`ApiContractTest` compares the application with its own OpenAPI description. It starts the application with a PostgreSQL
database and some data (`src/test/resources/contract/test-data.sql`), and [Schemathesis](https://schemathesis.io) sends
it some 2,800 requests that it generates from the description: right ones, wrong ones, and sequences of them. Every
answer has to be one that the description documents, and an internal error is never one.

```shell
./mvnw test -Dtest=ApiContractTest -Dmaven.build.cache.enabled=false   # about a minute, and only needs Docker
# Other requests, and more of them, to look further than CI does
./mvnw test -Dtest=ApiContractTest -Dmaven.build.cache.enabled=false -Dcontract.seed=7 -Dcontract.examples=200
```

One finding fails it, and comes with the request that repeats it (the whole report is in
`target/contract/schemathesis.log`). Correct the application or its description: no check is off, and nothing is
excluded. It is skipped without Docker, but never in CI. It runs on the JVM; what only the native image can get wrong is
for the scenarios of the Postman collection.

### Database statements

`StatementCountTest` sends a request to every endpoint and counts the statements it makes of the database, permission
checks included. The numbers are in
[`statement-budgets.csv`](src/test/resources/performance/statement-budgets.csv). It fails when a request sends more or
fewer than its line says (a query for each row of a list, a row read twice), and when an endpoint has no line. So add the
line with a new endpoint, and change a number only when you know which statement was added or removed. A list is asked
for a page smaller than what there is, which costs its query and its count.

`IndexUsageTest` sends the same requests to the application on PostgreSQL, with the schema of the migrations (it needs
Docker), and asks how each statement would run with sequential scans off. It fails for one that reads a whole table or
index to find some rows of it: add the index, or write the query so that one can serve it. A list without a filter reads
everything on purpose, and is not a finding, even when it sorts the whole table for each page.

`CachedRequestsTest` sends the same requests with the [cache](#cache) on (it needs Docker): a read sent again must ask
the database nothing.

Neither of the first two tests measures time: a query can be slow because a table has grown. On AWS, the database
[logs the statements that take long](docs/infrastructure.md).

### Coverage and mutation tests

CI requires 90 % line and branch coverage, both overall and of the code a change adds:

```shell
./mvnw test jacoco:report -Dmaven.build.cache.enabled=false
java scripts/CheckCoverage.java   # new code since origin/main; pass another revision if needed
```

Generated code is left out as SonarCloud leaves it out: the files in the pom's `sonar.coverage.exclusions`, and
whatever has no source line, such as the methods Hibernate adds to entities.

SonarCloud analyses the application, the shell scripts, the Terraform files, the workflows and actions, and the `pom.xml`;
the k6 scripts count as test code (the pom's `sonar.sources`, `sonar.tests` and exclusions say which). A pull request
that changes only `infra/` is not analysed by it (the `terraform` job runs `tflint` and Checkov there); the merge
commit is.

CI also fails when a mutant survives, that is, when no test notices that the code was changed:

```shell
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage
./scripts/mutate-changes.sh   # only the classes changed since origin/main, or whose test changed: about a minute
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
