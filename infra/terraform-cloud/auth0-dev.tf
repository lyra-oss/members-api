data "tfe_project" "this" {
  name = var.project
}

resource "tfe_workspace" "auth0_dev" {
  name       = "lyra-auth0-dev"
  project_id = data.tfe_project.this.id
  # Runs started from this directory upload the whole repository, so the module and security/ are available.
  working_directory = "infra/auth0/envs/dev"
  terraform_version = "1.17.3"

  tags = {
    topic = "auth0"
    env   = "dev"
  }
}

resource "tfe_workspace_settings" "auth0_dev" {
  workspace_id   = tfe_workspace.auth0_dev.id
  execution_mode = "remote"
}

resource "tfe_variable_set" "auth0_dev" {
  name        = "auth0-dev-management"
  description = "Credentials of the Terraform application in the Auth0 dev tenant"
}

resource "tfe_workspace_variable_set" "auth0_dev" {
  workspace_id    = tfe_workspace.auth0_dev.id
  variable_set_id = tfe_variable_set.auth0_dev.id
}

resource "tfe_variable" "auth0_dev" {
  for_each = {
    AUTH0_DOMAIN    = var.auth0_dev_domain
    AUTH0_CLIENT_ID = var.auth0_dev_client_id
  }

  key             = each.key
  value           = each.value
  category        = "env"
  variable_set_id = tfe_variable_set.auth0_dev.id
}

resource "tfe_variable" "auth0_dev_client_secret" {
  key              = "AUTH0_CLIENT_SECRET"
  value_wo         = var.auth0_dev_client_secret
  value_wo_version = var.auth0_dev_secrets_version
  sensitive        = true
  category         = "env"
  variable_set_id  = tfe_variable_set.auth0_dev.id
}

resource "tfe_variable" "management_client_id" {
  key          = "management_client_id"
  value        = var.auth0_dev_client_id
  category     = "terraform"
  workspace_id = tfe_workspace.auth0_dev.id
}

resource "tfe_variable" "test_user_password" {
  key              = "test_user_password"
  value_wo         = var.test_user_password
  value_wo_version = var.auth0_dev_secrets_version
  sensitive        = true
  category         = "terraform"
  workspace_id     = tfe_workspace.auth0_dev.id
}
