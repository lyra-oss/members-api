terraform {
  required_version = ">= 1.14"

  # One workspace for each environment, named in TF_WORKSPACE, such as members-api-staging. The organization and project
  # come from TF_CLOUD_ORGANIZATION and TF_CLOUD_PROJECT.
  cloud {
    workspaces {
      tags = ["members-api-environment"]
    }
  }

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.75"
    }
  }
}

# The login comes from HCP Terraform, which AWS trusts (trust.yml).
provider "aws" {
  region = "eu-west-1"

  default_tags {
    tags = { application = "members-api" }
  }
}
