# Infrastructure

Terraform for everything outside the application, one folder per topic, run through HCP Terraform so that a local run
and a GitHub Actions run behave the same.

```
terraform-cloud/          the workspaces, variable sets and secrets of the other roots
auth0/modules/tenant/     the Auth0 tenant: API, roles, login, claims, test users
auth0/envs/dev/           the dev tenant (workspace lyra-auth0-dev)
```

Roles and permissions are defined in [`security/access-model.yaml`](../security/access-model.yaml).

## Conventions

- A new topic is `infra/<topic>/`, with `modules/` and one root per environment in `envs/<env>/`.
- Each environment root has its own workspace, declared in `terraform-cloud/`, and is listed in the `plan` and
  `apply` matrices of `.github/workflows/terraform.yml`.
- Organization and project are never committed: set `TF_CLOUD_ORGANIZATION` and `TF_CLOUD_PROJECT`.
- Secrets live in HCP Terraform only, as write-only variables, so they are not kept in any state.
- Commit `.terraform.lock.hcl` of each root, for every platform:
  `terraform providers lock -platform=linux_amd64 -platform=linux_arm64 -platform=darwin_arm64`.

## First-time setup

1. In the Auth0 tenant, create a machine-to-machine application authorized for the Management API.
2. In HCP Terraform, create the project, and in it a CLI-driven workspace `lyra-terraform-cloud` with execution mode
   **Local** (it must be local before the first apply).
3. Log in and apply the bootstrap:

   ```shell
   terraform login
   export TF_CLOUD_ORGANIZATION=<organization> TF_CLOUD_PROJECT=<project>
   cd infra/terraform-cloud
   read -rs TF_VAR_auth0_dev_client_secret && export TF_VAR_auth0_dev_client_secret
   read -rs TF_VAR_test_user_password && export TF_VAR_test_user_password
   terraform init
   TF_VAR_organization=$TF_CLOUD_ORGANIZATION TF_VAR_project=$TF_CLOUD_PROJECT terraform apply
   ```

4. In the GitHub repository, add the variables `TF_CLOUD_ORGANIZATION` and `TF_CLOUD_PROJECT` and the secret
   `TF_API_TOKEN` (a team token, not a personal one).
5. Run the *Terraform* workflow on `main`.

6. Add the repository variable `AUTH0_TEST_CLIENT_ID` with the `test_client_id` output of that run, and the secret
   `AUTH0_TEST_USER_PASSWORD` (also as a Dependabot secret) with the value of `TF_VAR_test_user_password`. The
   integration tests need both.

A secret is only sent again when `auth0_dev_secrets_version` is raised.

## Day to day

```shell
terraform fmt -recursive infra
terraform -chdir=infra/auth0/modules/tenant init && terraform -chdir=infra/auth0/modules/tenant test   # offline
terraform -chdir=infra/auth0/envs/dev init && terraform -chdir=infra/auth0/envs/dev plan
```

Pull requests are planned and `main` is applied by the workflow.
