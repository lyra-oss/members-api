# A root for what a deployment of the Stack creates (infra/aws/components.tfcomponent.hcl), where the integration tests
# apply it to Floci: the state stays in the container, and Terraform has what the deployment's role has in an apply,
# which comes from the same trust.yml.
terraform {
  backend "local" {}

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.75"
    }
  }
}

provider "aws" {
  region = "eu-west-1"

  default_tags {
    tags = { application = "members-api" }
  }

  assume_role {
    role_arn = "arn:aws:iam::000000000000:role/hcp-terraform"
  }
}

variable "image_repository" {
  type = string
}

variable "services" {
  type = map(object({ release = string, commit = string }))
}

module "environment" {
  source = "../modules/environment"

  environment      = "staging"
  image_repository = var.image_repository
  services         = var.services
}

output "endpoint" {
  value = module.environment.endpoint
}

output "database_host" {
  value = module.environment.database_host
}
