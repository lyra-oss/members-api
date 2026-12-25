# What is done once by hand on AWS, for the integration tests: infra/aws/trust.yml, deployed with CloudFormation.
terraform {
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.75"
    }
  }
}

resource "aws_cloudformation_stack" "trust" {
  name         = "hcp-terraform"
  capabilities = ["CAPABILITY_NAMED_IAM"]
  parameters = {
    Organization = "an-organization", Project = "a project", Workspace = "members-api-staging"
  }
  # Floci checks a token as AWS does, with the keys of HCP Terraform, and only HCP Terraform can sign one. So here the
  # account itself may take the roles. What they are allowed to do stays as it is.
  template_body = replace(
    file("trust.yml"),
    "/(?s)Action: sts:AssumeRoleWithWebIdentity.*?:run_phase:(plan|apply)'/",
    "Action: sts:AssumeRole\n            Principal: { AWS: !Sub 'arn:aws:iam::$${AWS::AccountId}:root' }"
  )
}
