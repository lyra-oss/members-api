# Contributing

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

## Git hooks

A pre-commit hook formats the files being committed. Enable the repository's hooks once per clone:

```shell
git config core.hooksPath .githooks
```

The same setting enables a `pre-push` hook, which runs `check-changes.sh --quick` (the
[scan for secrets](ci.md#scans-for-secrets-and-workflows) among them, with Docker) and the check of the
[generated API artifacts](api.md#generated-api-artifacts), and a `commit-msg` hook that requires a
[Conventional Commits](https://www.conventionalcommits.org/) title (skip it with `SKIP_COMMIT_MSG_CHECK=1 git commit`).
CI applies the same rule to pull request titles, since `main` only allows squash merges.

If a file that needs formatting also has unstaged changes, the commit is rejected rather than mixing them in. Skip the
hook with `SKIP_FORMAT=1 git commit` or `git commit --no-verify`.

## Claude Code cloud sessions

The `SessionStart` hook in `.claude/settings.json` runs `.claude/hooks/session-start.sh` when a session starts or
resumes. In a cloud session (`CLAUDE_CODE_REMOTE=true`) it starts Docker, which the contract test and the scan of
`infra/` need, and sets `origin/HEAD`, which `/security-review` compares with. Elsewhere it does nothing.

## Protected files

Before formatting, it rejects hand edits to files that a tool owns:

| Files                                                | Accepted only when                                          |
|------------------------------------------------------|-------------------------------------------------------------|
| `postman/collections/`, `postman/specs/`             | they match `./scripts/generate-api-artifacts.sh`            |
| Vendored skills (`.agents/skills/`) and their lock   | the files and their `skills-lock.json` entry change together |
| `mvnw`, `mvnw.cmd`                                   | `.mvn/wrapper/maven-wrapper.properties` changes too         |
| `src/test/k6/package-lock.json`                      | `src/test/k6/package.json` changes too                      |
| `infra/**/.terraform.lock.hcl`                       | a `.tf` or `.tfcomponent.hcl` file under `infra/` changes too |
| `src/main/resources/db/migration/` (files on `origin/main`) | never: a change is a new migration                    |

`.claude/settings.json` also denies Claude Code's edits of `postman/collections/` and `postman/specs/`. Its
[permission rules](https://code.claude.com/docs/en/permissions) cover its file tools and the shell redirects and file
commands that it recognizes, not a program that writes a file itself: the pre-commit hook and CI catch that.

The lock files stay protected. For a legitimate exception, where the owning tool changed only the lock file (a
lock-only `npm audit fix`, say), use `SKIP_PROTECTED_FILES_CHECK=1 git commit`. It turns off every rule above, so commit
that change alone and give the reason in the message.
