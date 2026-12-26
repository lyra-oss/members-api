locals {
  migrations_name  = "${var.name}-migrations"
  owner_secret_arn = aws_db_instance.this.master_user_secret[0].secret_arn
  # What EC2 calls the account and Region this runs in.
  ec2_arn = "arn:aws:ec2:${data.aws_region.current.region}:${data.aws_caller_identity.current.account_id}"
}

data "aws_region" "current" {}
data "aws_caller_identity" "current" {}

resource "aws_cloudwatch_log_group" "migrations" {
  name              = "/aws/codebuild/${local.migrations_name}"
  retention_in_days = 30
}

resource "aws_iam_role" "migrations" {
  name = local.migrations_name
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Action    = "sts:AssumeRole"
      Principal = { Service = "codebuild.amazonaws.com" }
    }]
  })
}

resource "aws_iam_role_policy" "migrations" {
  name = "migrations"
  role = aws_iam_role.migrations.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid      = "ReadTheLoginOfTheOwner"
        Effect   = "Allow"
        Action   = "secretsmanager:GetSecretValue"
        Resource = local.owner_secret_arn
      },
      {
        Sid      = "WriteTheLog"
        Effect   = "Allow"
        Action   = ["logs:CreateLogStream", "logs:PutLogEvents"]
        Resource = "${aws_cloudwatch_log_group.migrations.arn}:*"
      },
      # The rest is what AWS documents for a project that runs in a network, limited to this one.
      {
        Sid    = "LookAtTheNetwork"
        Effect = "Allow"
        Action = [
          "ec2:DescribeDhcpOptions", "ec2:DescribeNetworkInterfaces", "ec2:DescribeSecurityGroups",
          "ec2:DescribeSubnets", "ec2:DescribeVpcs"
        ]
        Resource = "*" # EC2 cannot limit what these show to some resources.
      },
      {
        Sid    = "TakeAnAddressInTheNetwork"
        Effect = "Allow"
        Action = "ec2:CreateNetworkInterface"
        Resource = concat(
          [for subnet in aws_subnet.private : "${local.ec2_arn}:subnet/${subnet.id}"],
          ["${local.ec2_arn}:security-group/${aws_security_group.client["migrations"].id}"],
          ["${local.ec2_arn}:network-interface/*"]
        )
      },
      {
        Sid      = "GiveTheAddressBack"
        Effect   = "Allow"
        Action   = "ec2:DeleteNetworkInterface"
        Resource = "${local.ec2_arn}:network-interface/*"
      },
      {
        Sid      = "LendThatAddressToCodeBuild"
        Effect   = "Allow"
        Action   = "ec2:CreateNetworkInterfacePermission"
        Resource = "${local.ec2_arn}:network-interface/*"
        Condition = {
          StringEquals = { "ec2:AuthorizedService" = "codebuild.amazonaws.com" }
          ArnEquals = {
            "ec2:Subnet" = [for subnet in aws_subnet.private : "${local.ec2_arn}:subnet/${subnet.id}"]
          }
        }
      },
    ]
  })
}
