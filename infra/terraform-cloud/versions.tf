terraform {
  required_version = ">= 1.11"

  # State only: this root runs on your machine (local execution mode), authenticated by `terraform login`.
  cloud {
    workspaces {
      name = "lyra-terraform-cloud"
    }
  }

  required_providers {
    tfe = {
      source  = "hashicorp/tfe"
      version = "~> 0.84"
    }
  }
}

provider "tfe" {
  organization = var.organization
}
