# Database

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

## Releasing a schema change

1. Change the entities. Everything local keeps working.
2. Run `java scripts/NewMigration.java "<what it does>"` (it needs Docker). It asks Hibernate for the statements that
   bring the migrated schema up to the entities, and saves them as `V<time>__<what_it_does>.sql`, where the time is
   when it was written, in UTC (`V20270110120000__add_a_column.sql`).
3. Read the file. Hibernate adds tables, columns, indexes and constraints, and changes column types; it never drops,
   renames or copies data, so write those by hand. The tests run PostgreSQL, which accepts what
   [Aurora DSQL does not](#what-aurora-dsql-takes).
4. Push. CI tells whether the migrations give the schema of the entities (`MigrationsMatchEntitiesIT`), whether the
   entities need statements no migration runs (`MigrationDraftIT`) and whether every migration works on tables that
   have rows (`MigrationsKeepDataIT`). The integration tests migrate their database as a release does before they start
   the application. `scripts/lint-migrations.sh` finds what would stop or break a live version meanwhile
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

## Rules a migration follows

- **Every live version keeps working.** Between the step and the deployment, during a rolling update, and for as long
  as an older version stays live, its application runs on the new schema. Add first (a column, nullable or with a
  default), change the code, and drop once no live version uses it. Then say so in the migration, for
  `scripts/lint-migrations.sh`: the reason in a comment, and under it `-- squawk-ignore ban-drop-column`.
- **A migration that reached `main` or a release never changes.** Flyway stores its checksum and refuses a changed one;
  the `java` job of CI (`scripts/check-applied-migrations.sh`) refuses the edit, and the pre-commit hook an edit of one
  on `main`. Write a new migration.
- **A column added to a table stays nullable**, since DSQL cannot set `NOT NULL` later. Where every row needs a
  value, fill the old rows first. Once no live version inserts without the column, add
  `add constraint <name> check (<column> is not null) not valid`, and then
  `alter table ${async} <table> validate constraint <name>`.
- **There is no undo** (it is a paid Flyway feature). To go back, write a migration that does.
- **Each statement commits by itself** (`flyway.executeInTransaction`), since DSQL takes one change of the schema in
  a transaction. A migration that fails keeps what ran before the failure, so write each statement so that it can run
  again (`if not exists`, `if exists`). On DSQL Flyway also records the failure: run `./mvnw flyway:repair` before
  you migrate again.
- **An index is `create index ${async} if not exists`.** The placeholder is empty on PostgreSQL. For DSQL, which
  builds an index apart, the step passes `-Dflyway.placeholders.async=async` and Flyway waits for the index.
  `NewMigration.java` writes it this way.
- **A migration does not depend on one written on another branch having run before or after it.** A migration older
  than one the database already has still runs (`outOfOrder`): a database that got a fix of an older version gets the
  earlier migrations of the next one afterwards, while an empty database gets them all in the order of their versions.
  The versions are times, so two branches don't take the same one (`MigrationNamesTest`); `V1` and `V2` are older than
  that rule.
- **A release never drops a migration it had.** Flyway no longer reports one that is missing, since a version does not
  know those of the others: `scripts/check-applied-migrations.sh` is what refuses the removal or the rename.
- **A release has the migrations of the releases before it, candidates included.** The releases that run share one
  database, so the migration of a fix on an older line is copied to a newer line before the next release of that one:
  `scripts/release/CheckReleaseMigrations.java` stops the cut of a release branch, a candidate and a final version until
  then. A patch of an older line needs none of the newer ones.

## What Aurora DSQL takes

The application runs on PostgreSQL and on [Aurora DSQL](https://docs.aws.amazon.com/aurora-dsql/latest/userguide/),
which speaks PostgreSQL's protocol and a part of its SQL. No test runs DSQL, so check a migration against these:

- [`alter table`](https://docs.aws.amazon.com/aurora-dsql/latest/userguide/alter-table-syntax-support.html) adds a
  column with no constraint and no default, and changes no column type: add a new column and copy.
- A transaction changes at most 3,000 rows
  ([quotas](https://docs.aws.amazon.com/aurora-dsql/latest/userguide/CHAP_quotas.html)): copy data in parts.
- A unique constraint on an existing table comes from an index: `create unique index ${async}`, then
  `add constraint ... unique using index`.

The application meets the other differences like this:

- `DsqlDialect` is Hibernate's dialect for DSQL, on PostgreSQL too: a link locks `for key share`.
- DSQL refuses at the commit a transaction that lost a conflict, and the use case
  [runs again](architecture.md#between-modules).
- DSQL compares text byte by byte, so lists sort names and addresses by a
  [sort key](architecture.md#layers). The tests' PostgreSQL compares text the same way.

## The migration step

`./mvnw flyway:migrate` migrates the database that `FLYWAY_URL` (`jdbc:postgresql://<host>:<port>/<database>`),
`FLYWAY_USER` and `FLYWAY_PASSWORD` name; its settings are in the pom, and the Flyway version is the application's. The
user must own the tables, since only an owner changes one, and may create roles: `V2` creates `members_api`, the account
of the application, which can `select`, `insert`, `update` and `delete` rows and change no table. It has no password. On
AWS it logs in with IAM (see [Infrastructure](infrastructure.md#the-application-on-aws)); anywhere else, give it
one to use it. On PostgreSQL several runs at once wait for each other's lock. DSQL has no such lock: run one at a time.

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

## Read replica

`members.database.reader-url` names a read replica, as a JDBC URL, for the queries. It is not set by default, and the
database answers everything. When it is set:

- A read-only transaction, which is what every query of [CQRS](architecture.md#layers) runs in, asks the replica. Commands, their
  checks and the startup check of the schema ask the database. The replica takes the same user, and on AWS an IAM token
  of its own.
- A replica lags the database, usually by little and without any limit. A `GET` right after a change may not show it,
  and a permission that was just taken away still reads for that long. A command answers with what it wrote.

`ReadReplica` and `ReplicaConnectionProvider` do it with a Hibernate connection provider, without Spring JDBC. On AWS
the database is an Aurora PostgreSQL cluster, and the variable `database_reader` sends the queries to its second
instance ([Infrastructure](infrastructure.md)). AWS says such a reader is usually
[much less than 100 ms behind](https://docs.aws.amazon.com/AmazonRDS/latest/AuroraUserGuide/Aurora.Replication.html).
