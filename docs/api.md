# The API

## Exploring with Postman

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

## Working against a mock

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

The script installs the Postman CLI and `openapi-to-k6` at the versions of `src/test/k6/package-lock.json`, which
Dependabot updates. The `overrides` of its `package.json` force releases with security fixes on what
`openapi-to-k6` depends on. `orval` has none: `openapi-to-k6` 0.4.1 writes no client with `orval` 8, so
the advisories of `orval` 7 stay open until a release of `openapi-to-k6` works with it. Remove an override
once its parent asks for a fixed version itself.

CI runs the check, and on a same-repository branch where it fails, `dependabot-fix.yml` pushes what CI regenerated
([repairs](ci.md#repairs-of-a-failing-branch)). It leaves Dependabot's branches alone: if a new version of a tool changes
the files, regenerate them on that branch. The pre-push hook catches it before (see
[Git hooks](contributing.md#git-hooks)).

The OpenAPI description itself is never served live (there is no `/v3/api-docs` endpoint) — it exists only as a
build-time artifact (see `OpenApiExportTest`) and as the committed specification.
