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

## Commits

- **Always follow the [Conventional Commits](https://www.conventionalcommits.org/) specification** for commit messages:
  `<type>(<optional scope>): <description>` with a type such as `feat`, `fix`, `docs`, `test`, `ci`, `build`,
  `refactor`, `perf` or `chore`, an imperative lower-case description, and `!` or a `BREAKING CHANGE:` footer for
  breaking changes. Follow the title with a body explaining what is being committed and why, not just which files.
- **Group changes into logical commits** instead of committing many unrelated files at once: one coherent change per
  commit (for example the documented API, then the generator built on it, then its tests, then CI), each leaving the
  build working. Stage by path (`git add <paths>`), never `git add -A`, and check `git diff --cached --name-status`
  before every commit.
- Only commit when asked to.
