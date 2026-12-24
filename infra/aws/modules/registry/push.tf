# Lets CI push images without a key: AWS trusts the token GitHub gives a job (infra/aws/trust.yml), here only that of a
# job that runs on main of this repository.
data "aws_caller_identity" "current" {}

resource "aws_iam_role" "push" {
  name = "${var.name}-push"
  assume_role_policy = jsonencode({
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
          # GitHub names a repository by its name alone, or with its ids too: always for one created, renamed or
          # transferred after 15 July 2026, and for an older one that asks for it.
          "token.actions.githubusercontent.com:sub" = [
            "repo:lyra-oss/members-api:ref:refs/heads/main",
            "repo:lyra-oss@267893628/members-api@1192947122:ref:refs/heads/main",
          ]
        }
      }
    }]
  })
}

resource "aws_iam_role_policy" "push" {
  name = "push"
  role = aws_iam_role.push.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid      = "LogIn"
        Effect   = "Allow"
        Action   = "ecr:GetAuthorizationToken"
        Resource = "*" # It has no resource: the login says who it is for, and the statement below what they may do.
      },
      {
        Sid    = "PushToThisRepository"
        Effect = "Allow"
        Action = [
          "ecr:BatchCheckLayerAvailability", "ecr:BatchGetImage", "ecr:CompleteLayerUpload", "ecr:InitiateLayerUpload",
          "ecr:PutImage", "ecr:UploadLayerPart"
        ]
        Resource = aws_ecr_repository.this.arn
      },
    ]
  })
}
