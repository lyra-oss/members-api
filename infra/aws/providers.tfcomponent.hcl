required_providers {
  aws = {
    source  = "hashicorp/aws"
    version = "~> 6.75"
  }
  # For "terraform_data" (modules/service/schema.tf).
  terraform = {
    source = "terraform.io/builtin/terraform"
  }
}

# The login comes from HCP Terraform, which each account trusts for its own deployment (trust.yml). No key is made.
provider "aws" "this" {
  config {
    region = "eu-west-1"

    assume_role_with_web_identity {
      role_arn           = "arn:aws:iam::${var.account}:role/hcp-terraform"
      web_identity_token = var.identity_token
    }

    default_tags {
      tags = { application = "members-api" }
    }
  }
}

provider "terraform" "this" {}
