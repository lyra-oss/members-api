---
name: api-artifacts
description: Keep the committed Postman collection and specification and the k6 performance scripts in sync with the API. Use whenever you add, remove or change an endpoint, a request/response record or model, a validation rule, a security requirement or scope, an error response, or OpenApiConfiguration; whenever you touch the Postman generator (src/test/java/.../postman/, scenarios.yaml) or anything under postman/; and before pushing any such change.
---

# API artifacts: the Postman files and the k6 performance scripts

Two committed outputs are **generated** from the application's own OpenAPI description (springdoc, exported by
`OpenApiExportTest` to `target/openapi.json`) - never edit them by hand, and never define the API twice:

| Output | Where | Built from |
| --- | --- | --- |
| Postman collection (folder format) | `postman/collections/Lyra Members API/` | OpenAPI + `src/test/resources/postman/scenarios.yaml`, by `PostmanCollectionGenerator` (test sources, unit-tested), converted by the Postman CLI |
| Specification | `postman/specs/Lyra Members API/index.json` | OpenAPI, as it is |

The k6 performance scripts (`src/test/k6/`) are written by hand: change them with the API (step 3 below).

`postman/environments/local.environment.yaml` is hand-written (identity-provider variables, personas), but for the
major version in its `baseUrl`, which the generator writes.
`.github/workflows/postman-sync.yml` publishes everything under `postman/` to the Postman workspace on `main`, so
edits made in the Postman app are overwritten the next time the collection is regenerated: change the code or
`scenarios.yaml` instead.

## After any API change

1. **Document it where it is declared**, because the collection's descriptions, examples and saved responses all come
   from the OpenAPI description:
   - `@Operation(summary, description)` on every controller method; `@ApiResponse` only for responses specific to one
     operation (a `409` conflict, a `422`). `201`/`204`, `400`, `401`, `403` and `404` are derived in
     `OpenApiConfiguration` - don't repeat them.
   - `@Schema(description, example)` on every request-record component and model field. Examples use the shared ids in
     `ApiExamples`, so references between examples line up.
   - A new resource also needs its tag in `OpenApiConfiguration`'s `TAGS`, keyed by its controller's name without
     `Controller` or `AssociationsController`, in lower case.
2. **Cover it in `src/test/resources/postman/scenarios.yaml`.** The generator fails unless every operation appears in at least one
   step that expects its success status. Add the step to the scenario that tells its story (or a new scenario), make
   the scenario clean up what it creates so it can be re-run, and mind that `POST /parents`, `/teachers` and `/kids`
   bind to the *caller's* identity (see the file's header for the step options).
3. **Update the performance scripts.** Every change of the API also updates them; only read endpoints are in scope for
   now. A new list endpoint goes in `src/test/k6/support.ts` as a `get()` call with a literal path, or in the map of
   `PerformanceScriptsConsistencyTest` with the reason why no script calls it. A changed or removed read endpoint
   changes or removes its calls and reasons.
4. **Regenerate and commit the result:** `./scripts/generate-api-artifacts.sh`. Review the diff - it should contain
   exactly the change you intended. `./scripts/generate-api-artifacts.sh --check` verifies without writing (the
   opt-in `.githooks/pre-push` hook, CI and the autofix workflow all run it).
5. **Compare the application with its description** (needs Docker):
   `./mvnw test -Dtest=ApiContractTest -Dmaven.build.cache.enabled=false`. It sends requests generated from the
   description and fails when an answer is not one it documents. Correct the side that is wrong; never exclude the
   finding. A new resource needs its rows in `src/test/resources/contract/test-data.sql` and its ids in
   `schemathesis.toml` beside it, or its operations only answer 404.
6. **Run the scenarios against the real deliverable** when you changed behavior, not just documentation:
   `./mvnw -Dtest=NoSuchTest -Dsurefire.failIfNoSpecifiedTests=false -Dit.test=PostmanCollectionIT verify` (needs
   Docker). A failing step means either the code or the scenario is wrong - never weaken an assertion to make it pass.

## Gotchas

- The mock knows only what the OpenAPI description says, so it doesn't follow the business rules (most `409`s) and must
  never replace a test against the application. When it accepts something the API rejects, correct the description.
- Don't commit a generated mock: CodeQL reports the code the Postman CLI writes, which nobody here can correct.
  `postman-sync.yml` generates it from the specification before it publishes the workspace.
- Generation must stay deterministic (same input, same bytes): no random ids, timestamps or `Map.of` with several
  entries in anything that reaches the OpenAPI description or the generator - `--check` is a plain diff.
- The Postman CLI is pinned in `src/test/k6/package-lock.json`, and the generator script installs it from there: never
  `npm install -g` or `npx` another one. Dependabot updates it. If a new release changes the generated files,
  `--check` fails on its pull request: regenerate on that branch and commit.
- Pass `-Dmaven.build.cache.enabled=false` when running `OpenApiExportTest` by hand: the build cache skips the
  executions that set the test JVM's arguments, and the fork then fails to start. The generator script already does.
- Identity-provider details (token URL, grant type, client, usernames, scopes) live only in the environment file; the
  collection's pre-request script is provider-agnostic. Keep it that way when authentication changes.
