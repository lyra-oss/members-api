# Laid over infra/aws/registry where the integration tests apply it to Floci, as ../environment/floci_override.tf.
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
