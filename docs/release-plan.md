# Release plan

What was decided about the release process, and what is still to come. How it works is in
[Versions and releases](releases.md).

## Decisions

- **`main`** changes through pull requests only.
- **Release branches** (`release/vX.Y.x`) take pull requests and direct pushes. Their ruleset blocks force pushes and
  deletion and wants signed commits and a linear history. It requires no status check, which would block a direct
  push: code is checked after the push, and nothing is tagged unless it passes.
- **Versions**: `X.Y.Z-SNAPSHOT` on branches, `X.Y.Z-RC1`… for candidates, `X.Y.Z` for the final version, tags
  `vX.Y.Z[-RCn]`. A tag never moves. First version `0.1.0`; `1.0.0` for the first use in production.
- **Live versions**: more than one can run at once, one per major version, on one database.
- **Releases**: the tag's CI run builds, tests and attests the image; the GitHub release is published last, a
  pre-release for a candidate. The final version is built from its own tag: it does not turn a pre-release into a
  release.
- **Environments**: staging and production, each with its AWS account, plus one account for the image registry.
  Floci stands in for AWS locally and in CI. Terraform runs in HCP Terraform, with roles and no access keys.
- **Approval**: the repository owner approves a deployment to production.
- **A fix** reaches `main` and the newer live versions as a pull request, which keeps the version and the SCM tag of its
  target. A bugfix branch gets an SCM tag of its own, which the Maven Release Plugin leaves at the released one.
- **Retirement** removes everything of a version but its branches, its migrations and the data. The tags are protected
  from deletion, so a GitHub App of its own may bypass that ruleset, and no other bot bypasses any. Only the workflow
  gets the app's key, from an environment that waits for the owner's approval.
- **Migrations come from a release only.** The migration step verifies them before it runs them
  ([how](../README.md#the-migration-step)). That does not stop a person who has the database owner's password.

## Still to come

| What            | Waits for                                                                                         |
|-----------------|---------------------------------------------------------------------------------------------------|
| Version `0.1.0` | the GitHub App that releases                                                                      |
| Retirements     | the GitHub App that retires                                                                       |
| GitHub settings | their GitHub App, a second HCP Terraform organization and its workspace                           |
| Staging         | the AWS accounts of the registry and of staging                                                   |
| Production      | its AWS account and an Auth0 tenant of its own, to add to the Stack: the free plan has one tenant |

What each one needs is in [Versions and releases](releases.md) and [Infrastructure](infrastructure.md). All but
production's tenant is built, and none of it has run for real.

Until production has its own tenant, staging trusts the development one: whoever holds the token of the development
organization can get a token that staging accepts, so staging takes no real data.
