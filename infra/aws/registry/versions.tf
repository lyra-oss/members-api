terraform {
  required_version = ">= 1.14"

  # The organization and project come from TF_CLOUD_ORGANIZATION and TF_CLOUD_PROJECT.
  cloud {
    workspaces {
      name = "members-api-registry"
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
