# Infrastructure

What lives outside the application, starting with the Auth0 tenant, is defined with Terraform under `infra/<topic>/`:
`modules/` holds what is provisioned, and the roles and permissions it grants are in
[`infra/auth0/access-model.yaml`](../infra/auth0/access-model.yaml). Runs happen in HCP Terraform: the *Terraform*
workflow (called by `ci.yml`) plans pull requests and applies `main`. A pull request gets a plan of the Auth0 tenant and
its test users only ([The HCP Terraform organization](#the-hcp-terraform-organization)).

The Auth0 tenant is a [Terraform Stack](https://developer.hashicorp.com/terraform/language/stacks), `auth0`, in the
organization's `members-api` project: `infra/auth0/*.tfcomponent.hcl` declare the one component (`modules/tenant`) and
`deployments.tfdeploy.hcl` the tenants it is deployed to, so everything but a tenant's own inputs (its domain and
client) is written once. It sets an environment up and nothing else: no accounts, no test client. To add a tenant, add a
`deployment` there and give it its own variable set.

- The module keeps its two inputs, `security/permissions.json` and `access-model.yaml`, linked into its folder, because
  only what lives in a module is uploaded with the Stack.
- The Auth0 client secret of each tenant is in an HCP variable set, never in the repository: for `dev`, `auth0-dev` in
  the `members-api` project, with `AUTH0_CLIENT_SECRET` (environment variable, sensitive). Its domain and client ID are
  in `deployments.tfdeploy.hcl`. The application is the tenant's machine-to-machine one for the Management API, with
  the `read`, `create`, `update` and `delete` scopes of every resource the module manages (including
  `connections_options`, `client_credentials` and `client_grants`; a missing one shows up as a 403, or as a plan that
  never settles). The consumers' grants are only made once a consumer is listed (README, "Applications that call on
  their own behalf").
- `./scripts/auth0-stack.sh plan` uploads the Stack speculatively and prints what it would change;
  `./scripts/auth0-stack.sh apply` uploads it, approves the rounds Stacks needs and waits for it to converge (it gives
  up after 12 rounds). Both fail when HCP Terraform refuses a request for half a minute. A Stack hides its sensitive
  values from HCP's API, so nothing secret is read back from it.
- The Stack's Terraform version is in `infra/auth0/.terraform-version`; the workflows install the same one. What several
  files pin or repeat (that version, the providers' constraints, the API audience, the tenant domain, the connection
  name) is held together by `TerraformPinsConsistencyTest` and `AuthorizationServerConsistencyTest`: change them
  together.

The development tenant's test accounts and the client the tests log in with are a separate root,
`infra/auth0/test-users` (module `modules/test-users`), applied after the Stack because it finds the tenant's connection
and roles by name. Its workspace, `auth0-dev`, is CLI-driven with remote execution, working directory
`infra/auth0/test-users`, Terraform 1.17.3 and these variables, set by hand. It generates each user's password and
outputs them, which is how the tests read them. A tenant holding real people must never get this root.

| Variable               | Category    | Sensitive | Value                                                       |
|------------------------|-------------|-----------|-------------------------------------------------------------|
| `AUTH0_DOMAIN`         | Environment | No        | The tenant's domain                                         |
| `AUTH0_CLIENT_ID`      | Environment | No        | The machine-to-machine application for the Management API   |
| `AUTH0_CLIENT_SECRET`  | Environment | Yes       | Its secret                                                  |
| `management_client_id` | Terraform   | No        | The same as `AUTH0_CLIENT_ID`                               |

## The HCP Terraform organization

Everything is in one organization and one project of HCP Terraform. GitHub Actions needs:

| Name                           | Kind                               | Value                                          |
|--------------------------------|------------------------------------|------------------------------------------------|
| `TF_CLOUD_ORGANIZATION`        | Variable                           | The organization                               |
| `TF_CLOUD_DEPLOY_ORGANIZATION` | Variable                           | The same (see below)                           |
| `TF_CLOUD_PROJECT`             | Variable                           | The project's name                             |
| `TF_API_TOKEN`                 | Secret, also for Dependabot        | A team token, for the Auth0 development tenant |
| `TF_DEPLOY_TOKEN`              | Secret of environments, never else | Another one, for what only `main` changes      |

A run that Dependabot starts reads the Dependabot secrets and none of Actions, and the tests of its pull requests need
`TF_API_TOKEN`: add it in both places (Settings, Secrets and variables, *Actions* and *Dependabot*), and renew both.

The organization must have *Stacks* enabled (Settings, General). `TF_DEPLOY_TOKEN` is a secret of the environments
`infrastructure`, `staging` and `production`, which take `main` alone (`DeployTokenConsistencyTest`). Never add it to
the repository's secrets. Two tokens can be revoked one by one, and the log of HCP Terraform tells them apart.

**An accepted risk (2026-12-27).** The free plan has one team, the owners, so both tokens can change everything in the
organization. The jobs of a pull request use `TF_API_TOKEN`, and they run the new versions of the dependencies. Whoever
gets that token can start a run in the workspace `github` and read the key of its app, and later change production on
AWS without its approval. Decide again before production exists, or a tenant with real people in it. There are two ways
to close it:

- A second organization, which is free, for the GitHub settings and AWS, with a project of the same name. Its name goes
  in `TF_CLOUD_DEPLOY_ORGANIZATION` and a token of its own in `TF_DEPLOY_TOKEN`. The plan of a pull request then needs
  another way to plan `infra/github`, as `TF_API_TOKEN` no longer reaches it.
- The plan *Essentials*, which is paid, with a team for `TF_API_TOKEN` that reaches nothing but the development tenant.
  That takes a project of its own, and a change of the workflows.

## No apply without a plan

The plan is the approval. A change of Terraform is planned in its pull request, and again in the merge queue, on the
commit that becomes `main`: a plan that fails stops the merge. On `main`, each job that applies first asks GitHub
whether that plan succeeded on its commit (`scripts/require-terraform-plan.sh`), and applies nothing otherwise. A commit
that did not come through the queue has no plan: take the change through a pull request, or run `terraform apply` by
hand, which shows its plan and asks. What `main` applies is a new plan of the same commit, so it can differ from the one
of the queue if the tenant or the settings changed in between.

A pull request whose plan changes a resource gets a comment that lists them (`scripts/comment-terraform-plan.sh`), so
that whoever reads it knows that it reaches the infrastructure. It is replaced at each push, and deleted once a plan
changes nothing. Their values are in the run that it links to.

This covers the Auth0 Stack, the test users and `infra/github`. **It does not cover AWS yet**: a deployment and a
retirement apply with nobody having seen a plan ([below](#the-application-on-aws)). Decide how before `AWS_DEPLOY` is
`true`.

## GitHub settings

[`infra/github`](../infra/github) holds the environments of the releases and the rulesets of the release branches and
tags. The ruleset of `main` stays in GitHub's settings: it has a rule that the Terraform provider can't express. Its
merge queue squashes, tests up to three pull requests at a time, merges them one by one and waits an hour for the
checks. It replaces the rule that a branch must be up to date.

CI applies `infra/github` on `main` while the repository variable `MANAGE_GITHUB_SETTINGS` is `true`. To set it up from
nothing:

1. A GitHub App ([The GitHub Apps](#the-github-apps)) with the repository permissions *Administration* (read and
   write) and *Actions* (read).
2. The HCP Terraform workspace `github`, in the organization of `TF_CLOUD_DEPLOY_ORGANIZATION`
   ([above](#the-hcp-terraform-organization)): CLI-driven, with remote execution, no working directory, Terraform 1.17.3
   and the environment variables `GITHUB_APP_ID`, `GITHUB_APP_INSTALLATION_ID` and, sensitive, `GITHUB_APP_PEM_FILE`.
   The last one is the key itself, not a path, in one line with `\n` for each line break. This prints it:

   ```shell
   awk '{printf "%s\\n", $0}' key.pem
   ```

3. Once the retirement app exists, the workspace's Terraform variable `retirement_app_id`.
4. The first apply, from your computer: CI takes its token from the environment `infrastructure`, which this apply
   creates, open to `main` alone.

   ```shell
   terraform login
   export TF_CLOUD_ORGANIZATION='<the organization>' TF_CLOUD_PROJECT='<the project>'
   terraform -chdir=infra/github init
   terraform -chdir=infra/github apply
   ```

5. The secrets, by hand, in the environments that the apply made: `TF_DEPLOY_TOKEN` in `infrastructure`, `staging` and
   `production`, and the apps' private keys. Terraform would keep them in its state. Then set `MANAGE_GITHUB_SETTINGS`
   to `true`.

An environment or ruleset of the same name that already exists must be deleted or imported before the first apply.

## The GitHub Apps

The apps belong to the GitHub organization, so that other repositories can use them too. None has a webhook. Give each
repository that uses an app a private key of its own, so that one can be revoked without the others: any key of an app
reaches every repository that the app is installed on.

| App        | Repository permissions                                | What it does                                       |
|------------|-------------------------------------------------------|----------------------------------------------------|
| Release    | *Contents* and *Pull requests* (read and write)       | [the releases](releases.md)                        |
| Retirement | *Contents* (read and write)                           | [the retirements](releases.md#retiring-a-version)  |
| Settings   | *Administration* (read and write), *Actions* (read)   | [the GitHub settings](#github-settings)            |
| Merge      | *Contents*, *Pull requests*, *Workflows* (write)      | [the dependency updates](#the-merge-app)           |

### The merge app

`dependabot-auto-merge.yml` puts the dependency updates in the merge queue with this app. Its client ID is in the
repository variable `MERGE_APP_CLIENT_ID`, and its private key in the secret `MERGE_APP_PRIVATE_KEY` of the environment
`merge-queue`, which takes `main` alone. It bypasses no ruleset. GitHub starts no workflow for what `GITHUB_TOKEN` does,
so with that token the queue would wait for its checks until it gives up.

## The application on AWS

[`infra/aws`](../infra/aws) is everything on AWS: two roots, each applied in an HCP Terraform workspace of its own, over
three modules. No AWS account exists yet, so nothing of it is applied.

| Root          | Workspace                                       | AWS account       | Holds                                          |
|---------------|-------------------------------------------------|-------------------|------------------------------------------------|
| `registry`    | `members-api-registry`                          | the registry's    | the images of every release                    |
| `environment` | `members-api-staging`, `members-api-production` | the environment's | what its live versions share, and each of them |

[`modules/registry`](../infra/aws/modules/registry) is the ECR repository of the images, since Lambda only runs an image
from a registry of its own Region, the role with which CI pushes to it, and what lets the environments' accounts pull
from it. An image with a tag stays until its version is [retired](releases.md#retiring-a-version): a function whose
image is gone stops working.

[`modules/platform`](../infra/aws/modules/platform) is what the live versions of an environment share:

| File                                  | What it creates                                                                   |
|---------------------------------------|-----------------------------------------------------------------------------------|
| `database.tf`, `database-key.tf`      | an Aurora PostgreSQL cluster, encrypted with its own KMS key, a week of backups   |
| `backup.tf`                           | a daily copy of the database in AWS Backup, kept for five weeks                   |
| `gateway.tf`                          | an API Gateway HTTP API, to which each version adds its path                      |
| `migrations.tf`, `migrations-role.tf` | a CodeBuild project that migrates the database, and the role it runs as           |
| `network.tf`, `firewall.tf`           | the network around them: who reaches the database                                 |

[`modules/service`](../infra/aws/modules/service) is one live version, such as `v0`: a Lambda function made from the
container image, the role it runs as, and the routes that send it the requests for `/v0` and under it.

The `environment` root takes what runs in `services`, for each version the release and its commit, such as `{ v0 = {
release = "0.1.0", commit = "<full hash>" } }`. It has no default: a run that does not say what runs stops. Terraform
starts the [migration step](../README.md#the-migration-step) of a version's release inside the network, waits for it,
and only then changes its function. If a migration fails, the run stops there: the function stays as it was, and the
next run tries again. A version left out of `services` is removed, its function and its path, but not the data.

Nobody handles a password:

- **The application** logs in to the database as `members_api` with IAM. The function's role signs a token that RDS
  takes as the password for 15 minutes (`IamDatabaseLogin`). It does so when it runs on AWS (`AWS_REGION` is set) and
  `SPRING_DATASOURCE_PASSWORD` is not.
- **The migrations** log in as the owner of the tables. RDS makes up that password, keeps it in Secrets Manager and
  changes it every day. CodeBuild reads it when a build starts; the application's role cannot.

Nor can another server take the place of the database to read what they send it. Both connect with
`sslmode=verify-full`: the certificate of the server must be for the name of the database and come from its CA. AWS has
[one CA for each Region](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/UsingWithRDS.SSL.html); its certificate
is beside `database.tf`, which puts it in the URL. To use another CA, change that file and `ca_cert_identifier`.

The database writes to CloudWatch too (`/aws/rds/cluster/members-api/postgresql`), with the settings in
`database.tf`: each statement that takes more than half a second, with its time, which is how a missing index or a table
that has grown shows with real data. The statement has placeholders where its values were, and an error says what failed
without the value (`DatabaseLogPrivacyTest` proves both against PostgreSQL). So a `DETAIL`, which would say which key
was taken or which queries were in a deadlock, is not there either. An error whose message itself quotes what it could
not read still does.

A function writes its log to CloudWatch (`/aws/lambda/members-api-v0`, kept for 30 days), one line of JSON per entry in
the [Elastic Common Schema](https://www.elastic.co/guide/en/ecs/current/index.html). An entry about a request says who
made it: `user.id`, `user.email` and `user.name`. Anywhere else the application writes plain text.

That is one of the settings that the application has only on AWS, at the end of
[`application.properties`](../src/main/resources/application.properties). The application finds out by itself that it
runs on Lambda, so Terraform has nothing to say about them.

The database is [Aurora PostgreSQL](https://docs.aws.amazon.com/AmazonRDS/latest/AuroraUserGuide/CHAP_AuroraOverview.html):
PostgreSQL, whose instances share one storage with copies of the data in three zones. One instance writes. The
environment can have a second one:

- `database_multi_az` adds it in another zone, where it takes over if the first one or its zone fails. AWS says that
  service is usually back in less than 60 seconds, and in less than 10 minutes with one instance alone
  ([high availability](https://docs.aws.amazon.com/AmazonRDS/latest/AuroraUserGuide/Concepts.AuroraHighAvailability.html)).
- `database_reader` sends the application's queries to it, through the cluster's
  [read replica](../README.md#read-replica) address. It is the same instance: with both set there are two, not three.
  The application does not fall back to the writer, so queries can fail while the reader is replaced.

Each instance is billed by the hour, and the storage and each read or write of it apart. In Ireland, with 20 GB,
before those reads and writes (0.22 US dollars a million), estimated from AWS's price list of December 2026
([current prices](https://aws.amazon.com/rds/aurora/pricing/)):

| `database_instance_class`  | Instances | US dollars a month |
|----------------------------|-----------|--------------------|
| `db.t4g.medium`, default   | 1         | 59                 |
| `db.t4g.medium`            | 2         | 116                |
| `db.r8g.large`             | 2         | 446                |

The default is the smallest that Aurora takes. AWS advises the `t` classes
[for development and tests only](https://docs.aws.amazon.com/AmazonRDS/latest/AuroraUserGuide/Concepts.DBInstanceClass.Types.html):
give production `db.r8g.large` or larger.

The database has a [KMS key of its own](https://aws.amazon.com/kms/pricing/), which rotates every 90 days: 1 US dollar a month, up to
3 after the second rotation. Besides the cluster's week of backups,
[AWS Backup](https://aws.amazon.com/backup/pricing/) takes a copy each day and keeps it for 35 days, which stays when
the cluster is deleted and is billed by what it holds. So what is removed from the database can stay in a copy for those
35 days.


A function reads the token issuer's keys from the internet, and the migrations their source, which takes a NAT gateway
from inside a network: AWS bills it by the hour, also when nobody uses the API.

## The AWS accounts

There is no AWS account yet. Until then the integration tests apply all of this to an emulator (see
[Testing](../README.md#testing)). When there are accounts, one for the registry and one for each environment, do this
once:

1. **Let HCP Terraform and GitHub into each account.** Nothing can log in before that, so a person has to do it. Open
   CloudShell in the AWS console of the account, as an administrator, and run this with the organization and project of
   HCP Terraform, and the account's workspace from the table above. It creates no key: AWS trusts the tokens the two
   make for each run and job (`infra/aws/trust.yml`).

   ```shell
   curl -fsSLO https://raw.githubusercontent.com/lyra-oss/members-api/main/infra/aws/trust.yml
   aws cloudformation deploy --stack-name hcp-terraform --template-file trust.yml \
     --capabilities CAPABILITY_NAMED_IAM --parameter-overrides Organization='...' Project='...' Workspace='...'
   aws cloudformation describe-stacks --stack-name hcp-terraform --query 'Stacks[0].Outputs' --output table
   ```

2. **Create the two workspaces** in that organization and project: CLI-driven, with remote execution and Terraform
   1.17.3, and the environment's with the tag `members-api-environment`. Set the working directory of each to its root
   (`infra/aws/registry`, `infra/aws/environment`): without it, HCP Terraform receives the root alone, not the modules
   beside it. Each needs these environment variables, with the roles that the last command above printed in its account.

   | Variable                 | Value                                                                           |
   |--------------------------|---------------------------------------------------------------------------------|
   | `TFC_AWS_PROVIDER_AUTH`  | `true`                                                                          |
   | `TFC_AWS_PLAN_ROLE_ARN`  | `PlanRole`, which can only read: what a plan uses                               |
   | `TFC_AWS_APPLY_ROLE_ARN` | `ApplyRole`: all but identities outside `members-api*`, and no other commands  |

   And these Terraform variables, but for `services`, which a deployment sets:

   | Workspace              | Variable                  | Value                                               |
   |------------------------|---------------------------|-----------------------------------------------------|
   | `members-api-registry` | `environment_account_ids` | The accounts of the environments, as a list         |
   | `members-api-staging`  | `environment`             | `staging`                                           |
   | `members-api-staging`  | `image_repository`        | The registry's output `repository_url`              |

3. **Turn deployment on**: set the repository variable `AWS_DEPLOY` to `true`.

Production is the same once more, later: `trust.yml` in its account and the workspace `members-api-production`, with its
account added to the registry's `environment_account_ids`. Its workspace takes these Terraform variables:

| Variable                  | Value                                                                                   |
|---------------------------|-----------------------------------------------------------------------------------------|
| `environment`             | `production`                                                                            |
| `image_repository`        | The registry's output `repository_url`                                                  |
| `issuer`                  | `https://<domain>/` of production's own Auth0 tenant, never the development one         |
| `database_instance_class` | Optional, but advised: `db.r8g.large` or larger (see above)                             |
| `database_multi_az`       | Optional, `false` by default: `true` adds a standby instance in another zone, for money |
| `database_reader`         | Optional, `false` by default: `true` sends the queries to the second instance           |

Then set the repository variable `AWS_PRODUCTION` to `true`, after [the GitHub settings](#github-settings): without a
required reviewer on the environment `production`, a deployment to it stops.
