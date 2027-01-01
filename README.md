# members-api

REST API for the members of Lyra: schools, classrooms, adults (parents and teachers) and their kids.

Java 25, Spring Boot 4, PostgreSQL, Auth0, and an optional Valkey cache. It ships as one GraalVM native image that runs
as an HTTP server or as an AWS Lambda function.

## Requirements

| Tool                 | Needed for                                                                    |
|----------------------|-------------------------------------------------------------------------------|
| JDK 25               | Everything (CI uses GraalVM). Maven comes with the wrapper, `./mvnw`          |
| Docker               | Running locally, the contract and integration tests, the native image         |
| Node.js and npm      | Generating the API artifacts, type-checking the k6 scripts                    |
| Postman CLI and `jq` | Generating the API artifacts, checking API compatibility (`jq`)               |
| Terraform            | Reading the test users' credentials, working on `infra/`                      |
| ShellCheck           | Checking the shell scripts                                                    |

## Quick start

```shell
git clone https://github.com/lyra-oss/members-api.git && cd members-api
git config core.hooksPath .githooks   # once per clone
./mvnw spring-boot:test-run           # needs Docker
```

This starts PostgreSQL in a container and the application on <http://localhost:8080/v0>. It accepts the tokens of the
Auth0 development tenant. Hibernate builds the schema from the entities.

```shell
curl http://localhost:8080/v0/actuator/health   # no token needed
```

### Call the API

Every other endpoint needs a token. The test users' credentials are Terraform outputs, so you need access to the HCP
Terraform organization. Run `terraform login`, export `TF_CLOUD_ORGANIZATION` and `TF_CLOUD_PROJECT`, then:

```shell
terraform -chdir=infra/auth0/test-users init
export AUTH0_TEST_CLIENT_ID=$(terraform -chdir=infra/auth0/test-users output -raw test_client_id)
export AUTH0_TEST_USER_PASSWORDS=$(terraform -chdir=infra/auth0/test-users output -json test_user_passwords)
```

Log in as `school.admin@example.com` (`smoke.parent@` and `smoke.teacher@example.com` also exist):

```shell
PASSWORD=$(jq -r '.["school.admin@example.com"]' <<< "$AUTH0_TEST_USER_PASSWORDS")
TOKEN=$(curl -s https://dev-ukjpr4q6tsnlrp5h.us.auth0.com/oauth/token -d grant_type=password \
  -d client_id="$AUTH0_TEST_CLIENT_ID" -d audience=https://api.lyra.edu/members \
  -d username=school.admin@example.com --data-urlencode password="$PASSWORD" | jq -r .access_token)
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/v0/schools
```

The [Postman collection](docs/api.md#exploring-with-postman) does this for you. A
[mock](docs/api.md#working-against-a-mock) needs no Docker, database or token.

## Commands

| Command                                                      | What it does                                           |
|--------------------------------------------------------------|--------------------------------------------------------|
| `./mvnw spring-boot:test-run`                                | Runs the application locally                           |
| `./mvnw validate`                                            | Checks code style and import rules                     |
| `./mvnw test`                                                | Unit, architecture, Cucumber and contract tests        |
| `./mvnw verify`                                              | The above and the integration tests (see below)        |
| `./mvnw test -Dtest=<class> -Dmaven.build.cache.enabled=false` | One test class                                       |
| `./mvnw clean package -DskipTests`                           | Builds the jar                                         |
| `./mvnw spring-boot:build-image -Pnative -DskipTests`        | Builds the native image                                |
| `./mvnw editorconfig:format`                                 | Formats the files                                      |
| `./mvnw flyway:migrate`                                      | Migrates a database                                    |
| `java scripts/NewMigration.java "<what it does>"`            | Writes the draft of a migration                        |
| `./scripts/run-schema-checks.sh`                             | Checks the migrations against the entities             |
| `./scripts/generate-api-artifacts.sh`                        | Regenerates the Postman files, k6 client, permissions  |
| `./scripts/check-changes.sh [--quick]`                       | Runs what CI will run for your changes                 |
| `./scripts/mutate-changes.sh`                                | Mutation tests of the changed classes                  |

## Configuration

Set these as environment variables. Each is also a Spring property (`SPRING_DATASOURCE_URL` is
`spring.datasource.url`).

| Variable                                               | Default                        | Description                                                       |
|--------------------------------------------------------|--------------------------------|-------------------------------------------------------------------|
| `SPRING_DATASOURCE_URL`                                | required                       | `jdbc:postgresql://<host>:<port>/<database>`                      |
| `SPRING_DATASOURCE_USERNAME`                           | required                       | Database user                                                     |
| `SPRING_DATASOURCE_PASSWORD`                           | none                           | Database password. Without one, and with `AWS_REGION`, IAM login  |
| `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI` | required                       | Auth0 tenant, such as `https://<tenant>.us.auth0.com/`            |
| `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_AUDIENCES`  | `https://api.lyra.edu/members` | The API's identifier                                              |
| `MEMBERS_CACHE_ENABLED`                                | `false`                        | Turns the [cache](docs/cache.md) on                               |
| `MEMBERS_CACHE_ADDRESS`                                | `redis://localhost:6379`       | Valkey address, `rediss://` with TLS                              |
| `MEMBERS_CACHE_USER`                                   | none                           | ElastiCache user for IAM login                                    |
| `MEMBERS_CACHE_NAME`                                   | none                           | Replication group, only with a user                               |
| `MEMBERS_CACHE_CA`                                     | none                           | CA in PEM, for a certificate that Java does not trust             |
| `MEMBERS_DATABASE_READER_URL`                          | none                           | [Read replica](docs/database.md#read-replica). Not with the cache |

Other variables:

| Variable                                              | Used by                                            |
|-------------------------------------------------------|----------------------------------------------------|
| `FLYWAY_URL`, `FLYWAY_USER`, `FLYWAY_PASSWORD`        | `./mvnw flyway:migrate` (a user that owns the tables and may create roles) |
| `AUTH0_TEST_CLIENT_ID`, `AUTH0_TEST_USER_PASSWORDS`   | Tests that log in to Auth0                         |
| `AWS_LWA_*`                                           | The [Lambda Web Adapter](docs/ci.md#container-image) |

## Run the jar

The jar never changes the schema: migrate the database first. It does not start on an unmigrated one.

```shell
docker run --rm -d -p 5432:5432 -e POSTGRES_DB=members -e POSTGRES_USER=members -e POSTGRES_PASSWORD=members \
  postgres:18.1
FLYWAY_URL=jdbc:postgresql://localhost:5432/members FLYWAY_USER=members FLYWAY_PASSWORD=members ./mvnw flyway:migrate
./mvnw clean package -DskipTests
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/members \
SPRING_DATASOURCE_USERNAME=members SPRING_DATASOURCE_PASSWORD=members \
SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI=https://dev-ukjpr4q6tsnlrp5h.us.auth0.com/ \
java -jar target/members-api-0.1.0-SNAPSHOT.jar
```

## Integration tests

`./mvnw verify` needs Docker and the two `AUTH0_TEST_*` variables. To run it against the native image as a Lambda
function, as CI does, **push your commit first** (the migration step downloads it from GitHub):

```shell
./mvnw spring-boot:build-image -Pnative -DskipTests
./mvnw clean verify -Dit.image=ghcr.io/lyra-oss/members-api:0.1.0-SNAPSHOT -Dit.platform=lambda
```

More in [Testing](docs/testing.md), including performance tests with k6.

## Making a change

1. Create a branch named `<type>/<short-description>`, such as `feature/school-search`.
2. **Entities or constraints:** write a [migration](docs/database.md#releasing-a-schema-change).
3. **Endpoints, models, validation or scopes:** annotate them for OpenAPI, cover them in
   `src/test/resources/postman/scenarios.yaml` and [regenerate](docs/api.md#generated-api-artifacts).
4. Run `./scripts/check-changes.sh`. CI needs 90 % line and branch coverage and no surviving mutant.
5. Commit with [Conventional Commits](https://www.conventionalcommits.org/) and open a pull request with such a title.
   `main` only takes squash merges.

Don't edit generated files by hand: the pre-commit hook [rejects it](docs/contributing.md#protected-files).

## Project layout

| Path                               | Contents                                                          |
|------------------------------------|-------------------------------------------------------------------|
| `src/main/java/.../adult`, `school`, `kid` | The modules, each with `rest`, `application` and `domain` |
| `src/main/java/.../config`         | Shared security, web, persistence and cache setup                 |
| `src/main/resources/db/migration`  | Flyway migrations                                                 |
| `src/test`                         | Tests, Postman scenarios and k6 scripts (`src/test/k6`)           |
| `infra/`                           | Terraform for Auth0, GitHub and AWS                               |
| `scripts/`                         | Build, check and release scripts                                  |
| `postman/`, `security/`            | Generated from the API: do not edit (but `postman/environments/`) |

## Documentation

| Document                                   | Read it to know                                      |
|--------------------------------------------|------------------------------------------------------|
| [Architecture](docs/architecture.md)       | Modules, layers and the rules that hold them         |
| [Authorization](docs/authorization.md)     | Permissions, roles and client applications           |
| [API](docs/api.md)                         | Postman, mock, breaking changes, generated files     |
| [Database](docs/database.md)               | Schema, migrations and the read replica              |
| [Cache](docs/cache.md)                     | How the Valkey cache stays correct                   |
| [Testing](docs/testing.md)                 | Each kind of test                                    |
| [Contributing](docs/contributing.md)       | Formatting, Git hooks and protected files            |
| [CI](docs/ci.md)                           | Pipeline, what fails the build and the image         |
| [Infrastructure](docs/infrastructure.md)   | What Terraform creates and how to set it up          |
| [Releases](docs/releases.md)               | Versions, releasing, deploying and retiring          |
| [Release plan](docs/release-plan.md)       | Decisions about releases and what is left            |

## Help and license

Report a problem in [GitHub issues](https://github.com/lyra-oss/members-api/issues). Licensed under the
[GNU AGPL v3](LICENSE).
