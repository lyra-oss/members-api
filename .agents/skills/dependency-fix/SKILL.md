---
name: dependency-fix
description: Fix vulnerable dependencies or a failing dependency update. Use for findings of scripts/scan-dependencies.sh (Grype), GitHub security alerts about dependencies, vulnerable libraries in pom.xml or the Docker image, and broken Dependabot or security/fix-* pull requests.
---

# Dependency fixes

Follow [`.github/vulnerability-fix-instructions.md`](../../../.github/vulnerability-fix-instructions.md), the same
procedure the CI agents use, so local and automated fixes stay alike. Change that file, not this one, to change the
procedure.

Differences when working in a local session:

- Commit only when asked to.
- Its "never edit anything under `.github/`" rule is meant for the CI agents. Locally, edit it only if asked to.
- For findings that aren't in `pom.xml` (npm packages under `src/test/k6`, GitHub Actions, the Docker image's base
  layers), find what controls the version first and say so if the procedure doesn't cover it.
