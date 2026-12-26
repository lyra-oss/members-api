# Release plan

The plan of the automated release process. Each phase is one or more pull requests. What a phase has built is
described in the [README](../README.md); this file holds what is still to come and why.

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

## What starts what

| Stage          | Starts with                                  | Does                                                      |
|----------------|----------------------------------------------|-----------------------------------------------------------|
| Cut            | a button                                     | creates `release/vX.Y.x` and `RC1`; a pull request moves `main` on |
| Candidate      | a push to a release branch that passes CI    | tag `vX.Y.Z-RCn`, attested image, staging                 |
| Final          | a button (close)                             | tag `vX.Y.Z`, the tests, staging, approval, production    |
| Bugfix         | a button with a ticket and a version         | `bugfix/{ticket}` from the tag, at the next patch version |
| Copy of a fix  | a push to a release branch                   | pull requests to `main` and to newer live versions        |
| Retirement     | a button, with approval                      | removes a version (below)                                 |

Close stops if the release branch changed after the last candidate. A copy keeps the version and SCM tag of its
target. A bugfix branch gets its own SCM tag, which the plugin leaves at the released one.

## Retiring a version

For a version that is no longer supported, so that nobody can pull its images:

1. Check that no environment needs it, and that each of its migrations is on `main`.
2. Remove its deployment: a Lambda function stops working once its image is deleted.
3. Delete its images, in the GitHub and AWS registries, and their attestations.
4. Delete its GitHub releases, then its tags.

Branches, migrations and the database stay. A table or column that only it used goes with a later migration.

Built. The AWS part runs after the GitHub part, which does not depend on it: a Lambda function uses the image in ECR.

Limits: a version of a public GitHub package with more than 5,000 downloads cannot be deleted; copies already pulled
stay; the image can be built again from the public code; records in Sigstore's public log stay; GitHub can restore a
deleted package for 30 days; the name of a deleted release tag cannot be used again.

The whole of it is automated. The tags are protected from deletion, so a GitHub App of its own may bypass the tag
ruleset, and nothing else: no other bot bypasses a ruleset. Only this workflow gets the app's key, from an environment
that waits for the owner's approval.

## Migrations from a release only

A check by the migration step stops anyone from migrating with other files through the release. It does not stop a
person who has the database owner's password.

- Attest one package with all that the step runs: the migrations, the pom and the Maven wrapper.
- Verify it before migrating (`gh attestation verify` with the signer workflow, commit and ref), with commands held in
  Terraform and not in the package. It needs no GitHub token in AWS: the release carries the attestation too.
- Deny overriding the CodeBuild buildspec in IAM.
- Stop if the database has a migration that neither a tagged version, candidates included, nor `main` has.
- At each release, check that every migration of each earlier release, candidates included, is on the released branch,
  unchanged. Those of a newer line are not required: nothing copies them back.

## Phases

| Phase | Content                                                                                                       | State |
|-------|---------------------------------------------------------------------------------------------------------------|-------|
| 1     | Migrations that let live versions share a database                                                            | Done  |
| 2     | Maven Release Plugin settings and their test                                                                  | Done  |
| 3     | CI for tags and release branches, the migration check against releases, attested images and migration package | Done  |
| 4     | GitHub settings in Terraform: environments and rulesets. To apply once its app and workspace exist            | Done  |
| 5a    | Workflows: cut, candidate and final. They wait for the release app                                            | Done  |
| 5b    | Workflow: bugfix branch. It waits for the release app                                                         | Done  |
| 5c    | Workflow: copy of a fix. It waits for the release app                                                         | Done  |
| 5d    | Workflow: retirement of a version. It waits for its app                                                       | Done  |
| 6a    | AWS code as registry, platform and service, tested on Floci, not applied                                      | Done  |
| 6b    | Verification of the migration package before migrating, and the database history check                        | Done  |
| 6c    | Workflow: deploy and roll back, started by each release for staging                                           | Done  |
| 6d    | The AWS side of retirement                                                                                    | Done  |
| 7     | Staging                                                                                                       | To do |
| 8     | Production and `1.0.0`                                                                                        | To do |

Of phase 8, the workflows and the Terraform take production already, and the token that can apply is kept from the
branches: none of it is applied. What is left is production's Auth0 tenant in the Stack. The first version, `0.1.0`,
waits for the release app.

Needed from the owner: a GitHub App and an HCP Terraform workspace (phase 4), two more GitHub Apps, one to release and
one to retire (phase 5), a second HCP Terraform organization, AWS accounts (phases 7 and 8), and an Auth0 tenant for
production (the free plan has one tenant). Until then, staging trusts the development tenant: whoever holds the token of
the development organization can get a token that staging accepts, so staging takes no real data.
