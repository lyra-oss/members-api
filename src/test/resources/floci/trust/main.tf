# What is done once by hand on AWS, for the integration tests: infra/aws/trust.yml, deployed with CloudFormation.
terraform {
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.75"
    }
  }
}

locals {
  # The emulator is one account, so it gets the roles of every kind of account.
  every_role = replace(file("trust.yml"), "/\\n +Condition: Is(Registry|Environment)\\b/", "")
  # No token says here which operation a run is, so the role of a deployment has what it has in an apply.
  as_an_apply = replace(
    local.every_role, "/\\n +Condition: \\{ StringLike: \\{ 'app.terraform.io:sub': '\\*:operation:apply' \\} \\}/", ""
  )
}

resource "aws_cloudformation_stack" "trust" {
  name         = "hcp-terraform"
  capabilities = ["CAPABILITY_NAMED_IAM"]
  parameters = {
    Organization = "an-organization", Project = "a project", Account = "staging"
  }
  # Floci checks a token as AWS does, with the keys of HCP Terraform, and only HCP Terraform can sign one. So here the
  # account itself may take the roles. What they are allowed to do stays as it is.
  template_body = replace(
    local.as_an_apply,
    "/(?s)Action: sts:AssumeRoleWithWebIdentity.*?:(run_phase:(plan|apply)'|operation:\\*)/",
    "Action: sts:AssumeRole\n            Principal: { AWS: !Sub 'arn:aws:iam::$${AWS::AccountId}:root' }"
  )
}
