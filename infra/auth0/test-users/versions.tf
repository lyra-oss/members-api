terraform {
  required_version = ">= 1.11"

  # The organization and project come from TF_CLOUD_ORGANIZATION and TF_CLOUD_PROJECT.
  cloud {
    workspaces {
      name = "auth0-dev-test-users"
    }
  }

  required_providers {
    auth0 = {
      source  = "auth0/auth0"
      version = "~> 1.64"
    }
    random = {
      source  = "hashicorp/random"
      version = "~> 3.9"
    }
  }
}

# AUTH0_DOMAIN, AUTH0_CLIENT_ID and AUTH0_CLIENT_SECRET come from the workspace's variables.
provider "auth0" {}
