# Lets the retirement of a version delete its images (.github/workflows/retire.yml), and nothing else. The workflow runs
# this job after the owner's approval: AWS only knows that it runs on main.
resource "aws_iam_role" "retire" {
  name = "${var.name}-retire"
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Action    = "sts:AssumeRoleWithWebIdentity"
      Principal = { Federated = local.github }
      Condition = {
        StringEquals = {
          "token.actions.githubusercontent.com:aud" = "sts.amazonaws.com"
          "token.actions.githubusercontent.com:sub" = local.jobs_of_main
        }
      }
    }]
  })
}

resource "aws_iam_role_policy" "retire" {
  name = "retire"
  role = aws_iam_role.retire.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Sid      = "RemoveFromThisRepository"
      Effect   = "Allow"
      Action   = ["ecr:BatchDeleteImage", "ecr:ListImages"]
      Resource = aws_ecr_repository.this.arn
    }]
  })
}
