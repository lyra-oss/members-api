# Lets the functions of the environments' accounts use the images, and Lambda fetch them again later:
# https://docs.aws.amazon.com/lambda/latest/dg/images-create.html
data "aws_region" "current" {}

locals {
  pull = ["ecr:BatchGetImage", "ecr:GetDownloadUrlForLayer"]
}

resource "aws_ecr_repository_policy" "pull" {
  count = length(var.environment_account_ids) > 0 ? 1 : 0

  repository = aws_ecr_repository.this.name
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "Environments"
        Effect    = "Allow"
        Action    = local.pull
        Principal = { AWS = [for account in var.environment_account_ids : "arn:aws:iam::${account}:root"] }
      },
      {
        Sid       = "TheirFunctions"
        Effect    = "Allow"
        Action    = local.pull
        Principal = { Service = "lambda.amazonaws.com" }
        Condition = {
          ArnLike = {
            "aws:sourceARN" = [
              for account in var.environment_account_ids :
              "arn:aws:lambda:${data.aws_region.current.region}:${account}:function:${var.name}-*"
            ]
          }
        }
      },
    ]
  })
}
