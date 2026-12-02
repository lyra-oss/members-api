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

## API artifacts (Postman collection and k6 client)

The Postman collection (`postman/collections/`) and the k6 client (`src/test/k6/generated/`) are generated from the
application's OpenAPI description - never edit them by hand. **Any change to an endpoint, a request/response record or
model, a validation rule, a security requirement or scope, an error response, or `OpenApiConfiguration` must be
documented with the OpenAPI annotations, covered in `src/test/resources/postman/scenarios.yaml`, and followed by
`./scripts/generate-api-artifacts.sh`, committing the regenerated files with the change.** Follow the `api-artifacts`
skill for the full procedure, and run `./scripts/generate-api-artifacts.sh --check` before finishing.
