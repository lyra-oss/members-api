# Laid over infra/aws/environment where the integration tests apply it to Floci: the state stays in the container, and
# Terraform has the permissions of the role that HCP Terraform gets for an apply, which come from the same trust.yml.
terraform {
  backend "local" {}
}

provider "aws" {
  region = "eu-west-1"

  default_tags {
    tags = { application = "members-api" }
  }

  assume_role {
    role_arn = "arn:aws:iam::000000000000:role/hcp-terraform-apply"
  }
}
