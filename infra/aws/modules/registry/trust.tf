# Which jobs of GitHub Actions may take the roles of this module, without a key: AWS trusts the token that GitHub gives
# a job (infra/aws/trust.yml), here only that of a job that runs on main of this repository.
data "aws_caller_identity" "current" {}

locals {
  trust_jobs_of_main = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect = "Allow"
      Action = "sts:AssumeRoleWithWebIdentity"
      Principal = {
        Federated = join("", [
          "arn:aws:iam::", data.aws_caller_identity.current.account_id,
          ":oidc-provider/token.actions.githubusercontent.com"
        ])
      }
      Condition = {
        StringEquals = {
          "token.actions.githubusercontent.com:aud" = "sts.amazonaws.com"
          # How GitHub names such a job: by the repository's name alone, or with the ids too, always for a repository
          # created, renamed or transferred after 15 July 2026, and for an older one that asks for it.
          "token.actions.githubusercontent.com:sub" = [
            "repo:lyra-oss/members-api:ref:refs/heads/main",
            "repo:lyra-oss@267893628/members-api@1192947122:ref:refs/heads/main",
          ]
        }
      }
    }]
  })
}
