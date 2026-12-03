---
name: ready
description: Take the current changes through the definition of done, commit them, open a pull request and watch its checks.
disable-model-invocation: true
---

# Ready: from working tree to pull request

Stop and report at the first step that fails and that you can't fix within the scope of the change.

1. Run the **Definition of done** in `.claude/CLAUDE.md`, including its fallback when IntelliJ isn't available.
2. Run `./mvnw verify` (needs Docker; if it can't run, say so).
3. Run `./scripts/generate-api-artifacts.sh --check`. If it fails, follow the `api-artifacts` skill.
4. If on `main`, create a branch. Commit in logical commits, following **Commits** in `.claude/CLAUDE.md`.
5. Push and open a pull request, following **Pull requests** in `.claude/CLAUDE.md`. Describe what changed, why, and
   what was not verified.
6. Watch the workflows, SonarCloud and Snyk. Fix what the change caused; report anything else. Never merge the pull
   request yourself.
