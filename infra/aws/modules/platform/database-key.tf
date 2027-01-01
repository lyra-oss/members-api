# A key of the account's own for what the database writes to disk and for its backups: the account decides who may use
# it, and CloudTrail shows each use.
resource "aws_kms_key" "database" {
  description         = "What the database of ${var.name} writes to disk, and its backups."
  enable_key_rotation = true
  # The shortest that KMS takes. It keeps the older material, so what it encrypted stays readable.
  rotation_period_in_days = 90

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      # As a key has without a policy, written out: IAM decides who of the account may use it.
      {
        Effect    = "Allow"
        Principal = { AWS = "arn:aws:iam::${data.aws_caller_identity.current.account_id}:root" }
        Action    = "kms:*"
        Resource  = "*"
      },
      # Aurora DSQL, for the clusters of this account alone.
      {
        Effect    = "Allow"
        Principal = { Service = "dsql.amazonaws.com" }
        Action = [
          "kms:Decrypt", "kms:DescribeKey", "kms:Encrypt", "kms:GenerateDataKey",
          "kms:ReEncryptFrom", "kms:ReEncryptTo"
        ]
        Resource = "*"
        Condition = {
          ArnLike = { "aws:SourceArn" = join(":", [
            "arn:aws:dsql", data.aws_region.current.region, data.aws_caller_identity.current.account_id, "cluster/*"
          ]) }
        }
      },
    ]
  })
}
