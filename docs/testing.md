# Testing

## The test suite

Tests that log in to Auth0 need `AUTH0_TEST_CLIENT_ID` and `AUTH0_TEST_USER_PASSWORDS`, a JSON object with the password
of each test user by e-mail address. Both are outputs of the Terraform workspace of the tenant's test users
(`infra/auth0/test-users`), which generates the passwords; the workflows read them from there. The
[README](../README.md#call-the-api) says how to set them locally.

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
goes through API Gateway and Lambda to an application that logs in to Aurora DSQL with IAM. It needs no AWS account and
no credentials. Starting takes a few minutes. Terraform downloads that provider on each run, and the API's host name,
under `localhost.floci.io`, has to resolve: it is a public name for `127.0.0.1`. Each run leaves a tag of the image in
Docker, `localhost:<port>/000000000000/eu-west-1/members-api`, which keeps an old image from being pruned until you
remove it.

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
function and the migrations reach what they need only shows on AWS, as do the limits and start-up times of Lambda. Its
DSQL is a PostgreSQL that refuses a part of what DSQL refuses, it does not know which VPC a login comes from, and its
certificate does not cover a database's name inside a network. It runs the migration step's script with `sh`, where the
`[[` of the history check fails without stopping it: only `MigrationHistoryCheckTest` runs that check. Only HCP
Terraform and GitHub can sign the tokens AWS trusts. The files in `src/test/resources/floci` stand in for all that, so
the first release to AWS is the first to prove those.

## Contract test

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

## Database statements

`StatementCountTest` sends a request to every endpoint and counts the statements it makes of the database, permission
checks included. The numbers are in
[`statement-budgets.csv`](../src/test/resources/performance/statement-budgets.csv). It fails when a request sends more or
fewer than its line says (a query for each row of a list, a row read twice), and when an endpoint has no line. So add the
line with a new endpoint, and change a number only when you know which statement was added or removed. A list is asked
for a page smaller than what there is, which costs its query and its count.

`IndexUsageTest` sends the same requests to the application on PostgreSQL, with the schema of the migrations (it needs
Docker), and asks how each statement would run with sequential scans off. It fails for one that reads a whole table or
index to find some rows of it: add the index, or write the query so that one can serve it. A list without a filter reads
everything on purpose, and is not a finding, even when it sorts the whole table for each page.

Neither of these tests measures time: a query can be slow because a table has grown. On AWS, the database
[logs the statements that take long](infrastructure.md).

## Coverage and mutation tests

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

`support.ts` holds the one scenario that every script shares: it reads the entry point and lists the schools, parents,
kids, teachers and classrooms with `k6/http`. The scripts differ only in their load profile and thresholds.

Every change of the API also updates these scripts; only read endpoints are in scope for now.
`PerformanceScriptsConsistencyTest` fails when a list endpoint of the
[specification](api.md#generated-api-artifacts) is in no script and the test states no reason for that, and when a
script calls a path that the API does not have. It reads the calls of `get()`, so write each path there as a literal.

**Later work:** replace these requests with scenarios that are closer to what real users do (for example, open a school,
then one of its classrooms, then its kids). The lists that need the id of a record belong there.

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
