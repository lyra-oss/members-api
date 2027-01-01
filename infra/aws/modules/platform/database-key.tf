# A key of the account's own for what the database writes to disk and for its backups: the account decides who may use
# it, and CloudTrail shows each use.
resource "aws_kms_key" "database" {
  description         = "What the database of ${var.name} writes to disk, and its backups."
  enable_key_rotation = true
  # The shortest that KMS takes. It keeps the older material, so what it encrypted stays readable.
  rotation_period_in_days = 90

  # As a key has without a policy, written out: IAM decides who of the account may use it.
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { AWS = "arn:aws:iam::${data.aws_caller_identity.current.account_id}:root" }
      Action    = "kms:*"
      Resource  = "*"
    }]
  })
}
