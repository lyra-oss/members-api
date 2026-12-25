terraform {
  required_version = ">= 1.14"

  # The organization and project come from TF_CLOUD_ORGANIZATION and TF_CLOUD_PROJECT.
  cloud {
    workspaces {
      name = "members-api-github"
    }
  }

  required_providers {
    github = {
      source  = "integrations/github"
      version = "~> 6.13"
    }
  }
}

# A GitHub App, never a personal token: the workspace has GITHUB_APP_ID, GITHUB_APP_INSTALLATION_ID and
# GITHUB_APP_PEM_FILE (the key itself) as environment variables. The empty block makes the provider read them.
provider "github" {
  owner = "lyra-oss"

  app_auth {}
}
