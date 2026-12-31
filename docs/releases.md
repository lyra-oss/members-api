# Versions and releases

`main` and the release branches stay at a snapshot version (`X.Y.Z-SNAPSHOT`). A release candidate is `X.Y.Z-RC1`,
`-RC2`, …, the final version is `X.Y.Z`, and their tags are `v` and the version. The major version is in the path of
the API (`/v0` for `0.x.y`, `/v1` for `1.x.y`).

The [Maven Release Plugin](https://maven.apache.org/maven-release/maven-release-plugin/) sets the version and makes the
tag, on a release branch (`release/vX.Y.x`):

```bash
./mvnw -B release:prepare -DreleaseVersion=0.1.0-RC1 -DdevelopmentVersion=0.1.0-SNAPSHOT
git push origin v0.1.0-RC1 # the tag, and nothing else: this releases it, for good
./mvnw -B release:clean
git reset --hard "@{upstream}" # drops the two commits the plugin made
```

The plugin pushes nothing. The tagged commit sits beside the branch, one commit ahead of it, and differs from it only
in the version lines of the pom, so GitHub notes that the commit is on no branch. `ReleaseSettingsIT` runs these
settings on a copy of the project.

Pushing the tag releases it. Its CI run builds and tests everything, then publishes the image
`ghcr.io/lyra-oss/members-api:<version>`, attests it and, last, creates the GitHub release, a pre-release for a
candidate, with the image's digest, a package of the migrations and its attestation. The run refuses, before anything is
published, a tag that is not the pom's version, or whose commit is not a release branch's with only the pom changed
(`scripts/release/CheckReleaseTag.java`). A release is never published over: its tag, its image and its GitHub release
stay.

```bash
gh attestation verify oci://ghcr.io/lyra-oss/members-api:0.1.0-RC1 --repo lyra-oss/members-api
```

Workflows make the branches and tags, so that the commands above are not needed:

| Step      | How                                                                                 | Does                                                                                          |
|-----------|-------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------|
| Cut       | **Run workflow** on *Cut a release branch*, on `main`                               | creates `release/vX.Y.x`; a pull request moves `main` on                                      |
| Candidate | a push to a release branch whose checks pass                                        | tags the next `vX.Y.Z-RCn`; none if only the version moved since the last release             |
| Final     | **Run workflow** on *Release the final version*, on that branch                     | tags `vX.Y.Z` if the branch is its last candidate; a pull request moves it on                 |
| Bugfix    | **Run workflow** on *Start a bugfix branch*, on `main`, with a ticket and a version | creates `bugfix/{ticket}` from the version's tag, at the next patch version                   |
| Copy      | a push to a release branch                                                          | pull requests bring it to `main` and to the newer release lines                               |
| Retire    | **Run workflow** on *Retire a version*, on `main`, with a version, and approve it   | removes the version and its candidates, AWS included, for good ([below](#retiring-a-version)) |
| Deploy    | every release, or **Run workflow** on *Deploy a release*, on `main`                 | puts it on staging, or on production ([below](#deploying-and-rolling-back))                   |

To ship a fix, open a pull request from its bugfix branch to the release branch of that version (`release/vX.Y.x`):
the merge makes the next candidate. A version that has a later patch release takes no bugfix branch: start from that
one.

A copy takes each commit of the push but those that only move the version, and copies themselves, and keeps the version
and the SCM tag of its target. The end of its title, `(copied from release/vX.Y.x)`, is what marks it as a copy: keep it
when you merge. A change that does not merge, or that touches a workflow, is not copied: the run fails and names the
targets to copy to by hand.

For every step but the last two, the workflows use `GITHUB_TOKEN`, the token of their own run. It may not change a
workflow, and they push no commit to `main` or a release branch with it. GitHub starts no run for what it pushes, so
the workflow that makes a release branch or a tag also starts its *CI* run. **If that run is missing, start it by hand:
Run workflow on *CI*, on the branch or the tag.** It does what a push does.

The pull requests come from the GitHub App for releases ([The GitHub Apps](infrastructure.md#the-github-apps)): the
checks of one that `GITHUB_TOKEN` opens wait until a person approves them. The workflow
[*Open a pull request*](../.github/workflows/open-pull-request.yml) opens them, each in a run of its own on `main`.
**If one is missing, look there.** It alone uses the app's key, so no release branch gets it: anyone who may push can
make such a branch, and choose what runs on it. The app bypasses no ruleset.

Nothing of this runs until the app exists. Its client ID is in the repository variable `RELEASE_APP_CLIENT_ID`, and its
private key in the secret `RELEASE_APP_PRIVATE_KEY` of the environment `staging`. What is still to come is in
[the release plan](release-plan.md).

## Deploying and rolling back

The workflow [*Deploy a release*](../.github/workflows/deploy.yml) deploys one release to one environment. Every
release, candidates included, starts it for staging by itself. A final version starts it for production too, once that
is on, where it waits for an approval; production takes no candidate. **Run workflow** on `main` starts it for any
release. It:

1. applies the registry, verifies with `gh attestation verify` that `publish.yml` published the image from the release's
   tag and commit, and copies it to ECR under `sha-<commit>`;
2. applies the environment with what runs, and this release in place of its major version's. The database is migrated
   first ([the migration step](../README.md#the-migration-step));
3. checks that the health endpoint answers, and that the entry point is found.

One run changes an environment at a time, and the others wait for it. A run that a release starts only moves forward:
it does nothing if the major version already runs a newer release. **To roll back, run the workflow with the older
release.** The database stays as it is, so go back only to a release that works with its schema: not past a migration
that dropped something the older one uses.

What runs is the output `services` of the environment's workspace. A version is recorded there only once its change has
gone through, so after a failed deployment it still shows what ran before, and the next one puts that back.

## Retiring a version

A version that is no longer supported is removed with its candidates: the images and their attestations in the GitHub
registry, the GitHub releases with their migration packages' attestations, and the tags. Branches, migrations and the
database stay. The run first lists what goes, then waits for the approval of the `production` environment. It refuses a
version whose migrations are not all on `main` as they are, and one whose release branch is still at its snapshot. It
cannot be undone: GitHub keeps a deleted package restorable for 30 days, but copies already pulled stay, a version of a
public package with more than 5,000 downloads cannot be deleted, the records in Sigstore's public log stay, and anyone
can build the image again from the public code. The name of a deleted tag cannot be used again.

With [AWS deployment](infrastructure.md#the-aws-accounts) on, it then takes the version out of AWS. **An environment
that runs one of the releases loses the path of that major version** (the list says which, before the approval): to keep
it, deploy a supported release there first. Production is one of them once it is on, and a deployment to it that waits
for an approval holds the run back: approve or reject that one first. The database stays. After that, the images in ECR
are deleted. The role that does it can only list and delete images, and any job on `main` may take it: the approval is
the workflow's, not AWS's.

If GitHub or AWS refuses a deletion, the run stops with its reason. For AWS, which comes last, use **Re-run failed
jobs**: a new run no longer finds the version, whose tags are gone.

It acts as a GitHub App of its own ([The GitHub Apps](infrastructure.md#the-github-apps)) and does nothing without it:
its client ID is in the repository variable `RETIREMENT_APP_CLIENT_ID`, its private key in the secret
`RETIREMENT_APP_PRIVATE_KEY` of the `production` environment, and its app ID in the Terraform variable
`retirement_app_id`, which lets it, and no other bot, delete release tags. The run also stops if the environment has no
required reviewer, which [the GitHub settings](infrastructure.md#github-settings) give it.
